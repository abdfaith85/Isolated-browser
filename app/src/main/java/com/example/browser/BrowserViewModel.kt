package com.example.browser

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.model.BrowserUiState
import com.example.model.IsolatedTabState
import com.example.model.TabSessionHolder
import com.example.ui.theme.EnvironmentPalette
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.mozilla.geckoview.ContentBlocking
import org.mozilla.geckoview.GeckoResult
import org.mozilla.geckoview.GeckoRuntime
import org.mozilla.geckoview.GeckoSession
import org.mozilla.geckoview.GeckoSessionSettings

sealed interface BrowserMessageEvent {
    data class ShowMessage(val message: String) : BrowserMessageEvent
}

class BrowserViewModel(application: Application) : AndroidViewModel(application) {

    private var runtime: GeckoRuntime? = null
    private val holders = mutableListOf<TabSessionHolder>()
    private var nextTabId = 1

    private val _uiState = MutableStateFlow(BrowserUiState())
    val uiState: StateFlow<BrowserUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<BrowserMessageEvent>(extraBufferCapacity = 8)
    val events: SharedFlow<BrowserMessageEvent> = _events.asSharedFlow()

    init {
        initializeRuntime()
    }

    fun initializeRuntime() {
        runCatching {
            GeckoRuntimeHolder.getOrCreate(getApplication())
        }.onSuccess { geckoviewRuntime ->
            runtime = geckoviewRuntime
            _uiState.update { it.copy(runtimeError = null) }
            if (holders.isEmpty()) {
                createIsolatedTab(IsolatedTabState.DEFAULT_HOME_URL)
            }
        }.onFailure { throwable ->
            _uiState.update {
                it.copy(runtimeError = throwable.localizedMessage ?: throwable.javaClass.simpleName)
            }
        }
    }

    fun createIsolatedTab(startUrl: String = IsolatedTabState.DEFAULT_HOME_URL) {
        val activeRuntime = runtime ?: return
        val id = nextTabId++
        val contextId = "isolated_env_$id"
        val accent = EnvironmentPalette[(id - 1) % EnvironmentPalette.size]
        val envPrefix = getApplication<Application>().getString(R.string.env_prefix)
        val initialState = IsolatedTabState(
            id = id,
            contextId = contextId,
            name = "$envPrefix $id",
            accentColor = accent,
            currentUrl = startUrl,
        )

        val session = buildSession(activeRuntime, id = id, contextId = contextId)
        val holder = TabSessionHolder(state = initialState, session = session)
        holders.add(holder)
        val newIndex = holders.lastIndex

        syncUiState(activeIndex = newIndex)
        session.load(GeckoSession.Loader().uri(startUrl))
    }

    fun switchToTab(index: Int) {
        if (index !in holders.indices) return
        syncUiState(activeIndex = index)
    }

    fun loadUrlInActiveTab(rawInput: String) {
        val input = rawInput.trim()
        if (input.isEmpty()) return

        val url = when {
            input.startsWith("http://", ignoreCase = true) ||
                input.startsWith("https://", ignoreCase = true) -> input
            input.contains(".") && !input.contains(" ") -> "https://$input"
            else -> "https://duckduckgo.com/?q=${Uri.encode(input)}"
        }
        activeHolder()?.session?.load(GeckoSession.Loader().uri(url))
    }

    fun goBack(): Boolean {
        val holder = activeHolder() ?: return false
        return if (holder.state.canGoBack) {
            holder.session.goBack()
            true
        } else {
            false
        }
    }

    fun goForward() {
        val holder = activeHolder() ?: return
        if (holder.state.canGoForward) {
            holder.session.goForward()
        }
    }

    fun reloadOrStop() {
        val holder = activeHolder() ?: return
        if (holder.state.isLoading) {
            holder.session.stop()
        } else {
            holder.session.reload()
        }
    }

    fun wipeCurrentEnvironment() {
        val activeRuntime = runtime ?: return
        val index = _uiState.value.activeTabIndex
        val holder = holders.getOrNull(index) ?: return

        holder.session.close()
        activeRuntime.storageController.clearDataForSessionContext(holder.state.contextId)

        val freshSession = buildSession(
            activeRuntime = activeRuntime,
            id = holder.state.id,
            contextId = holder.state.contextId,
        )
        val resetState = holder.state.copy(
            currentUrl = IsolatedTabState.DEFAULT_HOME_URL,
            pageTitle = "",
            canGoBack = false,
            canGoForward = false,
            isLoading = false,
            progress = 0,
            trackersBlocked = 0,
        )
        holders[index] = TabSessionHolder(state = resetState, session = freshSession)
        syncUiState(activeIndex = index)
        freshSession.load(GeckoSession.Loader().uri(IsolatedTabState.DEFAULT_HOME_URL))

        val msg = getApplication<Application>().getString(R.string.toast_env_wiped, holder.state.name)
        emitMessage(msg)
    }

    fun closeTab(index: Int) {
        val activeRuntime = runtime ?: return
        if (index !in holders.indices) return
        if (holders.size <= 1) {
            wipeCurrentEnvironment()
            return
        }

        val removed = holders.removeAt(index)
        removed.session.close()
        activeRuntime.storageController.clearDataForSessionContext(removed.state.contextId)

        val currentActive = _uiState.value.activeTabIndex
        val nextActive = when {
            index < currentActive -> currentActive - 1
            index == currentActive -> (currentActive - 1).coerceAtLeast(0)
            else -> currentActive
        }.coerceIn(0, holders.lastIndex)

        syncUiState(activeIndex = nextActive)
    }

    fun setUserAgentDesktop(desktop: Boolean) {
        val index = _uiState.value.activeTabIndex
        val holder = holders.getOrNull(index) ?: return
        holder.session.settings.userAgentMode = if (desktop) {
            GeckoSessionSettings.USER_AGENT_MODE_DESKTOP
        } else {
            GeckoSessionSettings.USER_AGENT_MODE_MOBILE
        }
        holders[index] = TabSessionHolder(
            state = holder.state.copy(isDesktopMode = desktop),
            session = holder.session,
        )
        syncUiState(activeIndex = index)
        holder.session.reload()

        val msgRes = if (desktop) R.string.toast_desktop_mode else R.string.toast_mobile_mode
        emitMessage(getApplication<Application>().getString(msgRes))
    }

    fun showOptionsSheet(visible: Boolean) {
        _uiState.update { it.copy(isOptionsSheetVisible = visible) }
    }

    fun showXpiDialog(visible: Boolean) {
        _uiState.update { it.copy(isXpiDialogVisible = visible, isOptionsSheetVisible = false) }
    }

    fun installXpiExtension(rawUri: String) {
        val activeRuntime = runtime ?: return
        val uri = rawUri.trim()
        if (uri.isEmpty()) return

        _uiState.update { it.copy(isInstallingXpi = true) }
        activeRuntime.webExtensionController.install(uri).accept(
            {
                viewModelScope.launch {
                    _uiState.update { it.copy(isInstallingXpi = false, isXpiDialogVisible = false) }
                    emitMessage(getApplication<Application>().getString(R.string.toast_xpi_success))
                }
            },
            { error ->
                viewModelScope.launch {
                    _uiState.update { it.copy(isInstallingXpi = false) }
                    val detail = error?.message ?: "Unknown error"
                    emitMessage(getApplication<Application>().getString(R.string.toast_xpi_error, detail))
                }
            },
        )
    }

    private fun buildSession(
        activeRuntime: GeckoRuntime,
        id: Int,
        contextId: String,
    ): GeckoSession {
        val settings = GeckoSessionSettings.Builder()
            .contextId(contextId)
            .useTrackingProtection(true)
            .build()

        val session = GeckoSession(settings)

        session.navigationDelegate = object : GeckoSession.NavigationDelegate {
            override fun onLocationChange(
                session: GeckoSession,
                url: String?,
                perms: List<GeckoSession.PermissionDelegate.ContentPermission>,
                hasUserGesture: Boolean,
            ) {
                if (!url.isNullOrEmpty()) {
                    updateTabById(id) { it.copy(currentUrl = url) }
                }
            }

            override fun onCanGoBack(session: GeckoSession, canGoBack: Boolean) {
                updateTabById(id) { it.copy(canGoBack = canGoBack) }
            }

            override fun onCanGoForward(session: GeckoSession, canGoForward: Boolean) {
                updateTabById(id) { it.copy(canGoForward = canGoForward) }
            }

            override fun onNewSession(
                session: GeckoSession,
                uri: String,
            ): GeckoResult<GeckoSession>? {
                session.load(GeckoSession.Loader().uri(uri))
                return null
            }
        }

        session.progressDelegate = object : GeckoSession.ProgressDelegate {
            override fun onPageStart(session: GeckoSession, url: String) {
                updateTabById(id) { it.copy(isLoading = true, progress = 10, currentUrl = url) }
            }

            override fun onProgressChange(session: GeckoSession, progress: Int) {
                updateTabById(id) { it.copy(progress = progress) }
            }

            override fun onPageStop(session: GeckoSession, success: Boolean) {
                updateTabById(id) { it.copy(isLoading = false, progress = 100) }
            }
        }

        session.contentDelegate = object : GeckoSession.ContentDelegate {
            override fun onTitleChange(session: GeckoSession, title: String?) {
                if (!title.isNullOrBlank()) {
                    updateTabById(id) { it.copy(pageTitle = title) }
                }
            }
        }

        session.contentBlockingDelegate = object : ContentBlocking.Delegate {
            override fun onContentBlocked(
                session: GeckoSession,
                event: ContentBlocking.BlockEvent,
            ) {
                updateTabById(id) { it.copy(trackersBlocked = it.trackersBlocked + 1) }
            }
        }

        session.open(activeRuntime)
        return session
    }

    private fun updateTabById(id: Int, transform: (IsolatedTabState) -> IsolatedTabState) {
        viewModelScope.launch {
            val idx = holders.indexOfFirst { it.state.id == id }
            if (idx != -1) {
                val existing = holders[idx]
                holders[idx] = TabSessionHolder(
                    state = transform(existing.state),
                    session = existing.session,
                )
                syncUiState(activeIndex = _uiState.value.activeTabIndex)
            }
        }
    }

    private fun syncUiState(activeIndex: Int) {
        val safeIndex = activeIndex.coerceIn(0, (holders.size - 1).coerceAtLeast(0))
        val activeHolder = holders.getOrNull(safeIndex)
        _uiState.update { current ->
            current.copy(
                tabs = holders.map { it.state },
                activeTabIndex = safeIndex,
                activeSession = activeHolder?.session,
            )
        }
    }

    private fun activeHolder(): TabSessionHolder? =
        holders.getOrNull(_uiState.value.activeTabIndex)

    private fun emitMessage(message: String) {
        viewModelScope.launch {
            _events.emit(BrowserMessageEvent.ShowMessage(message))
        }
    }

    override fun onCleared() {
        holders.forEach { it.session.close() }
        holders.clear()
        super.onCleared()
    }
}

package com.example.model

import androidx.compose.ui.graphics.Color
import org.mozilla.geckoview.GeckoSession

data class IsolatedTabState(
    val id: Int,
    val contextId: String,
    val name: String,
    val accentColor: Color,
    val currentUrl: String = DEFAULT_HOME_URL,
    val pageTitle: String = "",
    val canGoBack: Boolean = false,
    val canGoForward: Boolean = false,
    val isLoading: Boolean = false,
    val progress: Int = 0,
    val isDesktopMode: Boolean = false,
    val trackersBlocked: Int = 0,
) {
    companion object {
        const val DEFAULT_HOME_URL = "https://duckduckgo.com"
    }
}

internal class TabSessionHolder(
    val state: IsolatedTabState,
    var session: GeckoSession,
)

data class BrowserUiState(
    val tabs: List<IsolatedTabState> = emptyList(),
    val activeTabIndex: Int = 0,
    val activeSession: GeckoSession? = null,
    val isOptionsSheetVisible: Boolean = false,
    val isXpiDialogVisible: Boolean = false,
    val isInstallingXpi: Boolean = false,
    val runtimeError: String? = null,
) {
    val activeTab: IsolatedTabState?
        get() = tabs.getOrNull(activeTabIndex)
}

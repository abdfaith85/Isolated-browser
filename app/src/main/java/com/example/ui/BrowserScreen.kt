package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.browser.BrowserMessageEvent
import com.example.browser.BrowserViewModel
import com.example.ui.components.BrowserAddressBar
import com.example.ui.components.BrowserBottomBar
import com.example.ui.components.EnvironmentOptionsSheet
import com.example.ui.components.InstallXpiDialog
import com.example.ui.components.IsolatedTabStrip
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import org.mozilla.geckoview.GeckoView

@Composable
fun BrowserScreen(
    viewModel: BrowserViewModel,
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is BrowserMessageEvent.ShowMessage -> {
                    snackbarHostState.showSnackbar(event.message)
                }
            }
        }
    }

    val activeTab = uiState.activeTab
    val activeSession = uiState.activeSession

    BackHandler(enabled = activeTab?.canGoBack == true) {
        viewModel.goBack()
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Scaffold(
            modifier = modifier
                .fillMaxSize()
                .background(ObsidianVoid)
                .imePadding(),
            containerColor = ObsidianVoid,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                IsolatedTabStrip(
                    tabs = uiState.tabs,
                    activeTabIndex = uiState.activeTabIndex,
                    onSelectTab = viewModel::switchToTab,
                    onCloseTab = viewModel::closeTab,
                    onNewTab = { viewModel.createIsolatedTab() },
                )

                BrowserAddressBar(
                    activeTab = activeTab,
                    onSubmitUrl = viewModel::loadUrlInActiveTab,
                    onOpenMenu = { viewModel.showOptionsSheet(true) },
                )

                val runtimeError = uiState.runtimeError
                if (runtimeError != null) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Text(
                                text = stringResource(R.string.runtime_error_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                                textAlign = TextAlign.Center,
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = runtimeError,
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary,
                                textAlign = TextAlign.Center,
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Button(
                                onClick = viewModel::initializeRuntime,
                                modifier = Modifier.testTag("retry_runtime_button"),
                            ) {
                                Text(text = stringResource(R.string.runtime_error_retry))
                            }
                        }
                    }
                } else {
                    AndroidView(
                        factory = { context ->
                            GeckoView(context).apply {
                                setViewBackend(GeckoView.BACKEND_TEXTURE_VIEW)
                                activeSession?.let { setSession(it) }
                            }
                        },
                        update = { geckoView ->
                            if (activeSession != null && geckoView.session !== activeSession) {
                                geckoView.releaseSession()
                                geckoView.setSession(activeSession)
                            }
                        },
                        onRelease = { geckoView ->
                            geckoView.releaseSession()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .testTag("gecko_view"),
                    )
                }

                BrowserBottomBar(
                    canGoBack = activeTab?.canGoBack == true,
                    canGoForward = activeTab?.canGoForward == true,
                    isLoading = activeTab?.isLoading == true,
                    onBack = { viewModel.goBack() },
                    onForward = viewModel::goForward,
                    onReloadOrStop = viewModel::reloadOrStop,
                    onWipeEnvironment = viewModel::wipeCurrentEnvironment,
                )
            }
        }

        if (uiState.isOptionsSheetVisible && activeTab != null) {
            EnvironmentOptionsSheet(
                activeTab = activeTab,
                onDismiss = { viewModel.showOptionsSheet(false) },
                onSwitchDesktopUa = { viewModel.setUserAgentDesktop(true) },
                onSwitchMobileUa = { viewModel.setUserAgentDesktop(false) },
                onOpenInstallXpi = { viewModel.showXpiDialog(true) },
                onWipeEnvironment = viewModel::wipeCurrentEnvironment,
                onCloseEnvironment = { viewModel.closeTab(uiState.activeTabIndex) },
            )
        }

        if (uiState.isXpiDialogVisible) {
            InstallXpiDialog(
                isInstalling = uiState.isInstallingXpi,
                onDismiss = { viewModel.showXpiDialog(false) },
                onInstall = viewModel::installXpiExtension,
            )
        }
    }
}

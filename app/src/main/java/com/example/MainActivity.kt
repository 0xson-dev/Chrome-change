package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.AppScreen
import com.example.data.model.ThemeMode
import com.example.i18n.ProvideAppLanguage
import com.example.ui.BrowserViewModel
import com.example.ui.screens.BookmarksScreen
import com.example.ui.screens.BrowserChromeScreen
import com.example.ui.screens.DownloadsScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.RandomizerDashboardScreen
import com.example.ui.screens.SessionsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StartupRandomizerDialog
import com.example.ui.screens.TabOverviewScreen
import com.example.ui.theme.StealthBrowserTheme

class MainActivity : ComponentActivity() {

    private val viewModel: BrowserViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        if (intent?.action == Intent.ACTION_VIEW) {
            intent.dataString?.let { viewModel.handleIncomingUrl(it) }
        }

        setContent {
            StealthBrowserRoot(viewModel = viewModel)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.action == Intent.ACTION_VIEW) {
            intent.dataString?.let { viewModel.handleIncomingUrl(it) }
        }
    }
}

@Composable
private fun StealthBrowserRoot(viewModel: BrowserViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val bookmarks by viewModel.bookmarks.collectAsStateWithLifecycle()
    val history by viewModel.history.collectAsStateWithLifecycle()
    val downloads by viewModel.downloads.collectAsStateWithLifecycle()

    val darkTheme = when (settings.themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val activeTab = uiState.activeTab
    val activeSession = uiState.activeSession
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.snackbarMessage) {
        val msg = uiState.snackbarMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.consumeSnackbar()
    }

    ProvideAppLanguage(language = settings.language) {
        StealthBrowserTheme(
            darkTheme = darkTheme,
            incognito = activeTab?.isIncognito == true && uiState.currentScreen == AppScreen.BROWSER,
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                Scaffold(
                    snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                ) { _ ->
                    if (activeTab != null && activeSession != null) {
                        AnimatedContent(
                            targetState = uiState.currentScreen,
                            transitionSpec = { fadeIn() togetherWith fadeOut() },
                            label = "screen_transition",
                        ) { screen ->
                            when (screen) {
                                AppScreen.BROWSER -> {
                                    BrowserChromeScreen(
                                        tab = activeTab,
                                        session = activeSession,
                                        tabCount = uiState.tabs.size,
                                        settings = settings,
                                        capabilities = viewModel.capabilities,
                                        bookmarks = bookmarks,
                                        findState = uiState.findState,
                                        darkMode = darkTheme,
                                        webViewPool = viewModel.webViewPool,
                                        onNavigate = viewModel::navigate,
                                        onGoBack = viewModel::goBack,
                                        onGoForward = viewModel::goForward,
                                        onRefreshOrStop = viewModel::refreshOrStop,
                                        onHome = viewModel::goHome,
                                        onOpenScreen = viewModel::navigateTo,
                                        onToggleBookmark = viewModel::toggleBookmarkCurrentPage,
                                        onToggleDesktopMode = viewModel::toggleDesktopMode,
                                        onNewIncognitoTab = { viewModel.openNewTab(incognito = true) },
                                        onQuickRandomize = {
                                            viewModel.createNewRandomizedSession(settings.defaultProfile)
                                        },
                                        onOpenFind = viewModel::openFindInPage,
                                        onCloseFind = viewModel::closeFindInPage,
                                        onFindQueryChange = viewModel::updateFindQuery,
                                        onFindNext = viewModel::findNext,
                                        onNotify = viewModel::postMessage,
                                    )
                                }

                                AppScreen.TABS -> {
                                    TabOverviewScreen(
                                        tabs = uiState.tabs,
                                        sessions = uiState.sessions,
                                        activeTabId = uiState.activeTabId,
                                        showIncognito = uiState.showIncognitoTabFilter,
                                        onSetIncognitoFilter = viewModel::setIncognitoTabFilter,
                                        onSelectTab = viewModel::selectTab,
                                        onCloseTab = viewModel::closeTab,
                                        onCloseAll = viewModel::closeAllTabs,
                                        onNewTab = { inc -> viewModel.openNewTab(incognito = inc) },
                                        onBack = viewModel::navigateBackFromSubscreen,
                                    )
                                }

                                AppScreen.RANDOMIZER -> {
                                    RandomizerDashboardScreen(
                                        session = activeSession,
                                        capabilities = viewModel.capabilities,
                                        onApplyToCurrent = { cfg ->
                                            viewModel.applyPrivacyConfigToActiveSession(cfg)
                                            viewModel.navigateBackFromSubscreen()
                                        },
                                        onCreateIsolated = { type, cfg ->
                                            viewModel.createNewRandomizedSession(type, cfg)
                                        },
                                        onBack = viewModel::navigateBackFromSubscreen,
                                    )
                                }

                                AppScreen.SESSIONS -> {
                                    SessionsScreen(
                                        sessions = uiState.sessions,
                                        tabs = uiState.tabs,
                                        activeSessionId = uiState.activeSessionId,
                                        capabilities = viewModel.capabilities,
                                        defaultProfile = settings.defaultProfile,
                                        onSwitchSession = viewModel::switchSession,
                                        onClearSession = viewModel::clearSessionData,
                                        onDeleteSession = viewModel::deleteSession,
                                        onCreateRandomizedSession = { type ->
                                            viewModel.createNewRandomizedSession(type)
                                        },
                                        onBack = viewModel::navigateBackFromSubscreen,
                                    )
                                }

                                AppScreen.BOOKMARKS -> {
                                    BookmarksScreen(
                                        bookmarks = bookmarks,
                                        onOpenUrl = { url -> viewModel.navigate(url) },
                                        onAddBookmark = viewModel::addBookmark,
                                        onDeleteBookmark = viewModel::deleteBookmark,
                                        onBack = viewModel::navigateBackFromSubscreen,
                                    )
                                }

                                AppScreen.HISTORY -> {
                                    HistoryScreen(
                                        history = history,
                                        onOpenUrl = { url -> viewModel.navigate(url) },
                                        onDeleteItem = viewModel::deleteHistoryItem,
                                        onClearAll = viewModel::clearHistory,
                                        onBack = viewModel::navigateBackFromSubscreen,
                                    )
                                }

                                AppScreen.DOWNLOADS -> {
                                    DownloadsScreen(
                                        downloads = downloads,
                                        onDeleteItem = viewModel::deleteDownload,
                                        onClearAll = viewModel::clearDownloads,
                                        onNotify = viewModel::postMessage,
                                        onBack = viewModel::navigateBackFromSubscreen,
                                    )
                                }

                                AppScreen.SETTINGS -> {
                                    SettingsScreen(
                                        settings = settings,
                                        capabilities = viewModel.capabilities,
                                        onSetSearchEngine = viewModel::setSearchEngine,
                                        onSetHomepageUrl = viewModel::setHomepageUrl,
                                        onSetLanguage = viewModel::setLanguage,
                                        onSetThemeMode = viewModel::setThemeMode,
                                        onSetDefaultProfile = viewModel::setDefaultProfile,
                                        onSetShowStartupPrompt = viewModel::setShowStartupPrompt,
                                        onClearAllData = viewModel::clearAllBrowsingData,
                                        onReopenStartupDialog = viewModel::reopenStartupDialog,
                                        onBack = viewModel::navigateBackFromSubscreen,
                                    )
                                }
                            }
                        }
                    }
                }

                // Mandatory Startup Randomizer Popup
                if (uiState.showStartupDialog) {
                    StartupRandomizerDialog(
                        selectedProfile = uiState.selectedStartupProfile,
                        multiProfileSupported = viewModel.capabilities.supportsMultiProfile,
                        onSelectProfile = viewModel::selectStartupProfile,
                        onRandomize = viewModel::confirmStartupRandomize,
                        onContinueNormal = viewModel::confirmStartupContinueNormal,
                    )
                }
            }
        }
    }
}

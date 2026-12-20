package com.example.ui

import android.app.Application
import android.app.DownloadManager
import android.content.Context
import android.database.Cursor
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.StealthBrowserApp
import com.example.browser.BrowserWebViewCallbacks
import com.example.browser.UrlResolver
import com.example.browser.WebViewPool
import com.example.data.local.BookmarkEntity
import com.example.data.local.DownloadEntity
import com.example.data.local.HistoryEntity
import com.example.data.model.AppLanguage
import com.example.data.model.AppScreen
import com.example.data.model.AppSettings
import com.example.data.model.BrowserSession
import com.example.data.model.BrowserTab
import com.example.data.model.EngineCapabilities
import com.example.data.model.PrivacyConfig
import com.example.data.model.PrivacyProfileType
import com.example.data.model.SearchEngine
import com.example.data.model.ThemeMode
import com.example.privacy.PrivacyRandomizerEngine
import com.example.privacy.SessionIsolationManager
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

data class FindState(
    val isVisible: Boolean = false,
    val query: String = "",
    val activeIndex: Int = 0,
    val totalMatches: Int = 0,
)

data class BrowserUiState(
    val showStartupDialog: Boolean = true,
    val currentScreen: AppScreen = AppScreen.BROWSER,
    val sessions: List<BrowserSession> = emptyList(),
    val activeSessionId: String = "",
    val tabs: List<BrowserTab> = emptyList(),
    val activeTabId: String = "",
    val findState: FindState = FindState(),
    val snackbarMessage: String? = null,
    val showIncognitoTabFilter: Boolean = false,
    val selectedStartupProfile: PrivacyProfileType = PrivacyProfileType.BALANCED,
) {
    val activeSession: BrowserSession?
        get() = sessions.firstOrNull { it.id == activeSessionId } ?: sessions.firstOrNull()

    val activeTab: BrowserTab?
        get() = tabs.firstOrNull { it.id == activeTabId } ?: tabs.firstOrNull()
}

class BrowserViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as StealthBrowserApp
    private val repository = app.repository
    val capabilities: EngineCapabilities = app.engineCapabilities

    private val _uiState = MutableStateFlow(BrowserUiState())
    val uiState: StateFlow<BrowserUiState> = _uiState.asStateFlow()

    val bookmarks: StateFlow<List<BookmarkEntity>> = repository.bookmarks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val history: StateFlow<List<HistoryEntity>> = repository.history
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val downloads: StateFlow<List<DownloadEntity>> = repository.downloads
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val settings: StateFlow<AppSettings> = repository.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppSettings())

    private val webCallbacks = object : BrowserWebViewCallbacks {
        override fun onUrlChanged(tabId: String, url: String) {
            updateTab(tabId) { it.copy(url = url) }
        }

        override fun onTitleChanged(tabId: String, title: String) {
            updateTab(tabId) { it.copy(title = title) }
        }

        override fun onProgressChanged(tabId: String, progress: Int) {
            updateTab(tabId) { it.copy(progress = progress / 100f) }
        }

        override fun onLoadingChanged(tabId: String, loading: Boolean) {
            updateTab(tabId) { it.copy(isLoading = loading, progress = if (loading) it.progress else 1f) }
        }

        override fun onHistoryStateChanged(tabId: String, canGoBack: Boolean, canGoForward: Boolean) {
            updateTab(tabId) { it.copy(canGoBack = canGoBack, canGoForward = canGoForward) }
        }

        override fun onPageCommittedForHistory(tabId: String, title: String, url: String) {
            val tab = _uiState.value.tabs.firstOrNull { it.id == tabId } ?: return
            if (!tab.isIncognito) {
                viewModelScope.launch { repository.recordHistory(title, url) }
            }
        }

        override fun onDownloadRequested(
            fileName: String,
            url: String,
            mimeType: String,
            systemDownloadId: Long,
        ) {
            viewModelScope.launch {
                val status = if (systemDownloadId > 0L) {
                    DownloadEntity.STATUS_DOWNLOADING
                } else {
                    DownloadEntity.STATUS_FAILED
                }
                repository.addDownload(
                    DownloadEntity(
                        systemDownloadId = systemDownloadId,
                        fileName = fileName,
                        url = url,
                        mimeType = mimeType,
                        status = status,
                    ),
                )
                postMessage("Download started: $fileName")
                if (systemDownloadId > 0L) {
                    monitorDownload(systemDownloadId)
                }
            }
        }

        override fun onFindResult(activeIndex: Int, totalMatches: Int) {
            _uiState.update {
                it.copy(findState = it.findState.copy(activeIndex = activeIndex, totalMatches = totalMatches))
            }
        }
    }

    val webViewPool = WebViewPool(capabilities, webCallbacks)

    init {
        val defaultSession = createSessionObject(
            name = "Session #1",
            isIncognito = false,
            config = PrivacyRandomizerEngine.generateNormalConfig(),
        )
        val initialTab = createTabObject(session = defaultSession, url = BrowserTab.NEW_TAB_URL)
        _uiState.value = BrowserUiState(
            showStartupDialog = true,
            currentScreen = AppScreen.BROWSER,
            sessions = listOf(defaultSession),
            activeSessionId = defaultSession.id,
            tabs = listOf(initialTab),
            activeTabId = initialTab.id,
            selectedStartupProfile = PrivacyProfileType.BALANCED,
        )

        viewModelScope.launch {
            repository.seedDefaultBookmarksIfEmpty()
            repository.saveSession(defaultSession)
        }
    }

    fun selectStartupProfile(profile: PrivacyProfileType) {
        _uiState.update { it.copy(selectedStartupProfile = profile) }
    }

    /**
     * Mandatory startup choice: YES — RANDOMIZE.
     * Generates a fresh randomized privacy config, creates an isolated Chromium profile session,
     * applies all supported browser-level privacy settings, and opens a fresh tab.
     */
    fun confirmStartupRandomize() {
        val profileType = _uiState.value.selectedStartupProfile
        val config = PrivacyRandomizerEngine.generateConfig(profileType)
        val sessionNumber = _uiState.value.sessions.size + 1
        val randomizedSession = createSessionObject(
            name = "Stealth #$sessionNumber",
            isIncognito = false,
            config = config,
        )
        val newTab = createTabObject(session = randomizedSession, url = settings.value.homepageUrl)
        _uiState.update { state ->
            state.copy(
                showStartupDialog = false,
                sessions = listOf(randomizedSession) + state.sessions,
                activeSessionId = randomizedSession.id,
                tabs = state.tabs + newTab,
                activeTabId = newTab.id,
                currentScreen = AppScreen.BROWSER,
            )
        }
        viewModelScope.launch {
            repository.saveSession(randomizedSession)
        }
        postMessage(
            if (settings.value.language == AppLanguage.VI) {
                "Đã kích hoạt phiên ngẫu nhiên mới"
            } else {
                "New randomized session active"
            },
        )
    }

    /**
     * Mandatory startup choice: NO — CONTINUE.
     * Keeps normal browser settings and dismisses the prompt.
     */
    fun confirmStartupContinueNormal() {
        val home = settings.value.homepageUrl
        val currentTab = _uiState.value.activeTab
        _uiState.update { it.copy(showStartupDialog = false, currentScreen = AppScreen.BROWSER) }
        if (currentTab != null && home != BrowserTab.NEW_TAB_URL && currentTab.isInternalPage) {
            navigate(home)
        }
    }

    fun reopenStartupDialog() {
        _uiState.update { it.copy(showStartupDialog = true) }
    }

    fun navigateTo(screen: AppScreen) {
        _uiState.update { it.copy(currentScreen = screen) }
    }

    fun navigateBackFromSubscreen() {
        _uiState.update { it.copy(currentScreen = AppScreen.BROWSER) }
    }

    fun handleIncomingUrl(url: String) {
        if (url.isBlank()) return
        val resolved = UrlResolver.resolve(url, settings.value.searchEngine)
        openNewTab(url = resolved, incognito = false)
    }

    fun navigate(rawInput: String) {
        val resolved = UrlResolver.resolve(rawInput, settings.value.searchEngine)
        val tab = _uiState.value.activeTab ?: return
        val session = _uiState.value.activeSession ?: return
        updateTab(tab.id) {
            it.copy(
                url = resolved,
                title = if (resolved == BrowserTab.NEW_TAB_URL) "" else UrlResolver.displayHost(resolved),
                isLoading = resolved != BrowserTab.NEW_TAB_URL,
                progress = if (resolved != BrowserTab.NEW_TAB_URL) 0.1f else 0f,
            )
        }
        val updatedTab = _uiState.value.tabs.firstOrNull { it.id == tab.id } ?: return
        webViewPool.loadUrl(updatedTab, session, resolved)
        _uiState.update { it.copy(currentScreen = AppScreen.BROWSER, findState = FindState()) }
    }

    fun goHome() {
        navigate(settings.value.homepageUrl)
    }

    fun goBack() {
        val tab = _uiState.value.activeTab ?: return
        if (tab.canGoBack) {
            webViewPool.goBack(tab.id)
        } else if (!tab.isInternalPage) {
            navigate(BrowserTab.NEW_TAB_URL)
        }
    }

    fun goForward() {
        val tab = _uiState.value.activeTab ?: return
        webViewPool.goForward(tab.id)
    }

    fun refreshOrStop() {
        val tab = _uiState.value.activeTab ?: return
        if (tab.isLoading) {
            webViewPool.stopLoading(tab.id)
        } else if (!tab.isInternalPage) {
            webViewPool.reload(tab.id)
        }
    }

    fun toggleDesktopMode() {
        val tab = _uiState.value.activeTab ?: return
        val session = _uiState.value.activeSession ?: return
        val next = !tab.isDesktopMode
        updateTab(tab.id) { it.copy(isDesktopMode = next) }
        val updated = _uiState.value.tabs.firstOrNull { it.id == tab.id } ?: return
        webViewPool.updateDesktopMode(updated, session, isDarkModeEffective())
    }

    fun openNewTab(url: String = BrowserTab.NEW_TAB_URL, incognito: Boolean = false) {
        val targetSession = if (incognito) {
            val existingIncognito = _uiState.value.sessions.firstOrNull { it.isIncognito }
            if (existingIncognito != null) {
                existingIncognito
            } else {
                val incSession = createSessionObject(
                    name = "Incognito",
                    isIncognito = true,
                    config = PrivacyRandomizerEngine.generateConfig(PrivacyProfileType.STRICT),
                )
                _uiState.update { it.copy(sessions = it.sessions + incSession) }
                incSession
            }
        } else {
            _uiState.value.sessions.firstOrNull { it.id == _uiState.value.activeSessionId && !it.isIncognito }
                ?: _uiState.value.sessions.firstOrNull { !it.isIncognito }
                ?: createSessionObject(
                    name = "Session #1",
                    isIncognito = false,
                    config = PrivacyRandomizerEngine.generateNormalConfig(),
                ).also { newS ->
                    _uiState.update { it.copy(sessions = it.sessions + newS) }
                    viewModelScope.launch { repository.saveSession(newS) }
                }
        }

        val newTab = createTabObject(session = targetSession, url = url)
        _uiState.update {
            it.copy(
                tabs = it.tabs + newTab,
                activeTabId = newTab.id,
                activeSessionId = targetSession.id,
                currentScreen = AppScreen.BROWSER,
                showIncognitoTabFilter = incognito,
            )
        }
    }

    fun selectTab(tabId: String) {
        val tab = _uiState.value.tabs.firstOrNull { it.id == tabId } ?: return
        _uiState.update {
            it.copy(
                activeTabId = tab.id,
                activeSessionId = tab.sessionId,
                currentScreen = AppScreen.BROWSER,
                findState = FindState(),
            )
        }
    }

    fun closeTab(tabId: String) {
        val tab = _uiState.value.tabs.firstOrNull { it.id == tabId } ?: return
        webViewPool.removeTab(tabId)
        val remaining = _uiState.value.tabs.filterNot { it.id == tabId }

        // If the closed tab was the last tab of an Incognito session, wipe its isolated profile immediately!
        if (tab.isIncognito && remaining.none { it.sessionId == tab.sessionId }) {
            val incSession = _uiState.value.sessions.firstOrNull { it.id == tab.sessionId }
            if (incSession != null) {
                SessionIsolationManager.deleteSessionProfile(incSession.webViewProfileName, capabilities)
                _uiState.update { it.copy(sessions = it.sessions.filterNot { s -> s.id == incSession.id }) }
            }
        }

        if (remaining.isEmpty()) {
            val fallbackSession = _uiState.value.sessions.firstOrNull { !it.isIncognito }
                ?: createSessionObject(
                    name = "Session #1",
                    isIncognito = false,
                    config = PrivacyRandomizerEngine.generateNormalConfig(),
                ).also { created ->
                    _uiState.update { it.copy(sessions = listOf(created)) }
                }
            val freshTab = createTabObject(fallbackSession, BrowserTab.NEW_TAB_URL)
            _uiState.update {
                it.copy(tabs = listOf(freshTab), activeTabId = freshTab.id, activeSessionId = fallbackSession.id)
            }
            return
        }

        val nextActive = if (_uiState.value.activeTabId == tabId) remaining.last() else _uiState.value.activeTab
        _uiState.update {
            it.copy(
                tabs = remaining,
                activeTabId = nextActive?.id ?: remaining.last().id,
                activeSessionId = nextActive?.sessionId ?: remaining.last().sessionId,
            )
        }
    }

    fun closeAllTabs(incognito: Boolean) {
        val toClose = _uiState.value.tabs.filter { it.isIncognito == incognito }.map { it.id }
        toClose.forEach { closeTab(it) }
    }

    fun setIncognitoTabFilter(incognito: Boolean) {
        _uiState.update { it.copy(showIncognitoTabFilter = incognito) }
    }

    // ---- Session Isolation & Privacy Randomizer ----

    fun createNewRandomizedSession(profileType: PrivacyProfileType, customConfig: PrivacyConfig? = null) {
        val config = customConfig ?: PrivacyRandomizerEngine.generateConfig(profileType)
        val count = _uiState.value.sessions.count { !it.isIncognito } + 1
        val newSession = createSessionObject(
            name = "Stealth #$count",
            isIncognito = false,
            config = config,
        )
        val newTab = createTabObject(session = newSession, url = BrowserTab.NEW_TAB_URL)
        _uiState.update {
            it.copy(
                sessions = listOf(newSession) + it.sessions,
                activeSessionId = newSession.id,
                tabs = it.tabs + newTab,
                activeTabId = newTab.id,
                currentScreen = AppScreen.BROWSER,
            )
        }
        viewModelScope.launch { repository.saveSession(newSession) }
        postMessage(
            if (settings.value.language == AppLanguage.VI) {
                "Đã tạo phiên cô lập ${newSession.name}"
            } else {
                "Created isolated session ${newSession.name}"
            },
        )
    }

    fun switchSession(sessionId: String) {
        val target = _uiState.value.sessions.firstOrNull { it.id == sessionId } ?: return
        val existingTab = _uiState.value.tabs.firstOrNull { it.sessionId == sessionId }
        if (existingTab != null) {
            _uiState.update {
                it.copy(
                    activeSessionId = target.id,
                    activeTabId = existingTab.id,
                    currentScreen = AppScreen.BROWSER,
                )
            }
        } else {
            val newTab = createTabObject(session = target, url = BrowserTab.NEW_TAB_URL)
            _uiState.update {
                it.copy(
                    activeSessionId = target.id,
                    tabs = it.tabs + newTab,
                    activeTabId = newTab.id,
                    currentScreen = AppScreen.BROWSER,
                )
            }
        }
    }

    fun applyPrivacyConfigToActiveSession(config: PrivacyConfig) {
        val current = _uiState.value.activeSession ?: return
        val updated = current.copy(config = config)
        _uiState.update { state ->
            state.copy(sessions = state.sessions.map { if (it.id == updated.id) updated else it })
        }
        webViewPool.applyConfigToSession(
            session = updated,
            tabs = _uiState.value.tabs,
            darkMode = isDarkModeEffective(),
            reloadPages = true,
        )
        viewModelScope.launch { repository.saveSession(updated) }
        postMessage(
            if (settings.value.language == AppLanguage.VI) {
                "Đã áp dụng cấu hình cho ${updated.name}"
            } else {
                "Applied configuration to ${updated.name}"
            },
        )
    }

    fun clearSessionData(sessionId: String) {
        val session = _uiState.value.sessions.firstOrNull { it.id == sessionId } ?: return
        val sessionTabId = _uiState.value.tabs.firstOrNull { it.sessionId == sessionId }?.id
        val webView = sessionTabId?.let { webViewPool.get(it) }
        SessionIsolationManager.clearSessionData(session.webViewProfileName, capabilities, webView)
        postMessage(
            if (settings.value.language == AppLanguage.VI) {
                "Đã xóa cookie và dữ liệu phiên ${session.name}"
            } else {
                "Cleared cookies & storage for ${session.name}"
            },
        )
    }

    fun deleteSession(sessionId: String) {
        val session = _uiState.value.sessions.firstOrNull { it.id == sessionId } ?: return
        if (_uiState.value.sessions.size <= 1) {
            clearSessionData(sessionId)
            return
        }
        webViewPool.destroySessionTabs(sessionId)
        SessionIsolationManager.deleteSessionProfile(session.webViewProfileName, capabilities)
        viewModelScope.launch { repository.deleteSession(sessionId) }

        val remainingSessions = _uiState.value.sessions.filterNot { it.id == sessionId }
        val remainingTabs = _uiState.value.tabs.filterNot { it.sessionId == sessionId }
        val nextSession = remainingSessions.first()
        val nextTabs = if (remainingTabs.isEmpty()) {
            listOf(createTabObject(nextSession, BrowserTab.NEW_TAB_URL))
        } else {
            remainingTabs
        }
        _uiState.update {
            it.copy(
                sessions = remainingSessions,
                activeSessionId = nextSession.id,
                tabs = nextTabs,
                activeTabId = nextTabs.firstOrNull { t -> t.sessionId == nextSession.id }?.id
                    ?: nextTabs.first().id,
            )
        }
    }

    fun clearAllBrowsingData() {
        _uiState.value.sessions.forEach { session ->
            SessionIsolationManager.clearSessionData(session.webViewProfileName, capabilities)
        }
        viewModelScope.launch {
            repository.clearHistory()
        }
        postMessage(
            if (settings.value.language == AppLanguage.VI) {
                "Đã dọn sạch toàn bộ cookie, bộ nhớ đệm và lịch sử"
            } else {
                "Cleared all cookies, cache, storage, and history"
            },
        )
    }

    // ---- Bookmarks / History / Downloads ----

    fun toggleBookmarkCurrentPage() {
        val tab = _uiState.value.activeTab ?: return
        if (tab.isInternalPage) return
        viewModelScope.launch {
            val added = repository.toggleBookmark(tab.title.ifBlank { UrlResolver.displayHost(tab.url) }, tab.url)
            postMessage(
                if (settings.value.language == AppLanguage.VI) {
                    if (added) "Đã lưu dấu trang" else "Đã xóa dấu trang"
                } else {
                    if (added) "Bookmark saved" else "Bookmark removed"
                },
            )
        }
    }

    fun addBookmark(title: String, url: String) {
        val resolved = UrlResolver.resolve(url, settings.value.searchEngine)
        if (resolved == BrowserTab.NEW_TAB_URL) return
        viewModelScope.launch {
            repository.addBookmark(title.ifBlank { UrlResolver.displayHost(resolved) }, resolved)
        }
    }

    fun deleteBookmark(id: Long) {
        viewModelScope.launch { repository.deleteBookmark(id) }
    }

    fun deleteHistoryItem(id: Long) {
        viewModelScope.launch { repository.deleteHistoryItem(id) }
    }

    fun clearHistory() {
        viewModelScope.launch { repository.clearHistory() }
    }

    fun deleteDownload(id: Long) {
        viewModelScope.launch { repository.deleteDownload(id) }
    }

    fun clearDownloads() {
        viewModelScope.launch { repository.clearDownloads() }
    }

    // ---- Find in Page ----

    fun openFindInPage() {
        _uiState.update { it.copy(findState = FindState(isVisible = true)) }
    }

    fun closeFindInPage() {
        _uiState.value.activeTab?.let { webViewPool.clearFind(it.id) }
        _uiState.update { it.copy(findState = FindState(isVisible = false)) }
    }

    fun updateFindQuery(query: String) {
        _uiState.update { it.copy(findState = it.findState.copy(query = query)) }
        _uiState.value.activeTab?.let { webViewPool.findAll(it.id, query) }
    }

    fun findNext(forward: Boolean) {
        _uiState.value.activeTab?.let { webViewPool.findNext(it.id, forward) }
    }

    // ---- Settings ----

    fun setSearchEngine(engine: SearchEngine) {
        viewModelScope.launch { repository.setSearchEngine(engine) }
    }

    fun setHomepageUrl(url: String) {
        viewModelScope.launch { repository.setHomepageUrl(url) }
    }

    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch { repository.setLanguage(language) }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { repository.setThemeMode(mode) }
        val dark = mode == ThemeMode.DARK
        webViewPool.applyDarkModeAll(_uiState.value.tabs, dark)
    }

    fun setShowStartupPrompt(show: Boolean) {
        viewModelScope.launch { repository.setShowStartupPrompt(show) }
    }

    fun setDefaultProfile(profile: PrivacyProfileType) {
        viewModelScope.launch { repository.setDefaultProfile(profile) }
    }

    fun consumeSnackbar() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }

    fun postMessage(message: String) {
        _uiState.update { it.copy(snackbarMessage = message) }
    }

    private fun isDarkModeEffective(): Boolean = settings.value.themeMode == ThemeMode.DARK

    private fun updateTab(tabId: String, transform: (BrowserTab) -> BrowserTab) {
        _uiState.update { state ->
            state.copy(tabs = state.tabs.map { if (it.id == tabId) transform(it) else it })
        }
    }

    private fun createSessionObject(
        name: String,
        isIncognito: Boolean,
        config: PrivacyConfig,
    ): BrowserSession {
        val id = UUID.randomUUID().toString()
        val prefix = if (isIncognito) "inc" else "ses"
        val profileName = "${prefix}_${id.take(12).replace("-", "")}"
        return BrowserSession(
            id = id,
            name = name,
            webViewProfileName = profileName,
            isIncognito = isIncognito,
            config = config,
        )
    }

    private fun createTabObject(session: BrowserSession, url: String): BrowserTab {
        return BrowserTab(
            id = UUID.randomUUID().toString(),
            sessionId = session.id,
            url = url,
            isIncognito = session.isIncognito,
        )
    }

    private fun monitorDownload(systemId: Long) {
        viewModelScope.launch {
            val dm = app.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
            repeat(30) {
                delay(1500)
                val query = DownloadManager.Query().setFilterById(systemId)
                var cursor: Cursor? = null
                try {
                    cursor = dm.query(query)
                    if (cursor != null && cursor.moveToFirst()) {
                        val statusIdx = cursor.getColumnIndex(DownloadManager.COLUMN_STATUS)
                        val uriIdx = cursor.getColumnIndex(DownloadManager.COLUMN_LOCAL_URI)
                        val sizeIdx = cursor.getColumnIndex(DownloadManager.COLUMN_TOTAL_SIZE_BYTES)
                        val status = if (statusIdx >= 0) cursor.getInt(statusIdx) else -1
                        val localUri = if (uriIdx >= 0) cursor.getString(uriIdx) ?: "" else ""
                        val size = if (sizeIdx >= 0) cursor.getLong(sizeIdx) else 0L
                        when (status) {
                            DownloadManager.STATUS_SUCCESSFUL -> {
                                repository.updateDownloadStatus(
                                    systemId,
                                    DownloadEntity.STATUS_COMPLETED,
                                    localUri,
                                    size,
                                )
                                return@launch
                            }
                            DownloadManager.STATUS_FAILED -> {
                                repository.updateDownloadStatus(
                                    systemId,
                                    DownloadEntity.STATUS_FAILED,
                                    localUri,
                                    size,
                                )
                                return@launch
                            }
                        }
                    }
                } finally {
                    cursor?.close()
                }
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        webViewPool.destroyAll()
    }
}

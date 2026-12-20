package com.example.data

import com.example.data.local.AppDatabase
import com.example.data.local.BookmarkEntity
import com.example.data.local.DownloadEntity
import com.example.data.local.HistoryEntity
import com.example.data.local.SessionEntity
import com.example.data.local.SettingsDataStore
import com.example.data.model.AppLanguage
import com.example.data.model.AppSettings
import com.example.data.model.BrowserSession
import com.example.data.model.PrivacyProfileType
import com.example.data.model.SearchEngine
import com.example.data.model.ThemeMode
import com.example.privacy.PrivacyConfigSerializer
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class BrowserRepository(
    database: AppDatabase,
    private val settingsStore: SettingsDataStore,
) {
    private val bookmarkDao = database.bookmarkDao()
    private val historyDao = database.historyDao()
    private val downloadDao = database.downloadDao()
    private val sessionDao = database.sessionDao()

    val bookmarks: Flow<List<BookmarkEntity>> = bookmarkDao.observeAll()
    val history: Flow<List<HistoryEntity>> = historyDao.observeAll()
    val downloads: Flow<List<DownloadEntity>> = downloadDao.observeAll()
    val settings: Flow<AppSettings> = settingsStore.settingsFlow

    val persistentSessions: Flow<List<BrowserSession>> = sessionDao.observePersistentSessions().map { list ->
        list.map { entity ->
            BrowserSession(
                id = entity.id,
                name = entity.name,
                webViewProfileName = entity.webViewProfileName,
                isIncognito = entity.isIncognito,
                createdAt = entity.createdAt,
                config = PrivacyConfigSerializer.fromJson(entity.configJson),
            )
        }
    }

    suspend fun seedDefaultBookmarksIfEmpty() {
        if (bookmarkDao.count() == 0) {
            bookmarkDao.insert(BookmarkEntity(title = "DuckDuckGo", url = "https://duckduckgo.com"))
            bookmarkDao.insert(BookmarkEntity(title = "EFF Cover Your Tracks", url = "https://coveryourtracks.eff.org"))
            bookmarkDao.insert(BookmarkEntity(title = "BrowserLeaks", url = "https://browserleaks.com"))
            bookmarkDao.insert(BookmarkEntity(title = "Wikipedia", url = "https://www.wikipedia.org"))
        }
    }

    suspend fun toggleBookmark(title: String, url: String): Boolean {
        val existing = bookmarkDao.findByUrl(url)
        return if (existing != null) {
            bookmarkDao.deleteByUrl(url)
            false
        } else {
            bookmarkDao.insert(BookmarkEntity(title = title.ifBlank { url }, url = url))
            true
        }
    }

    suspend fun addBookmark(title: String, url: String) {
        bookmarkDao.insert(BookmarkEntity(title = title.ifBlank { url }, url = url))
    }

    suspend fun deleteBookmark(id: Long) = bookmarkDao.deleteById(id)

    suspend fun recordHistory(title: String, url: String) {
        if (url.startsWith("http://") || url.startsWith("https://")) {
            historyDao.insert(HistoryEntity(title = title.ifBlank { url }, url = url))
        }
    }

    suspend fun deleteHistoryItem(id: Long) = historyDao.deleteById(id)
    suspend fun clearHistory() = historyDao.clearAll()

    suspend fun addDownload(entry: DownloadEntity): Long = downloadDao.insert(entry)
    suspend fun updateDownloadStatus(systemId: Long, status: String, localUri: String, sizeBytes: Long) =
        downloadDao.updateStatusBySystemId(systemId, status, localUri, sizeBytes)

    suspend fun deleteDownload(id: Long) = downloadDao.deleteById(id)
    suspend fun clearDownloads() = downloadDao.clearAll()

    suspend fun saveSession(session: BrowserSession) {
        if (session.isIncognito) return
        sessionDao.upsert(
            SessionEntity(
                id = session.id,
                name = session.name,
                webViewProfileName = session.webViewProfileName,
                isIncognito = false,
                createdAt = session.createdAt,
                configJson = PrivacyConfigSerializer.toJson(session.config),
            ),
        )
    }

    suspend fun deleteSession(id: String) = sessionDao.deleteById(id)
    suspend fun clearAllSessions() = sessionDao.clearAllPersistent()

    suspend fun setSearchEngine(engine: SearchEngine) = settingsStore.setSearchEngine(engine)
    suspend fun setHomepageUrl(url: String) = settingsStore.setHomepageUrl(url)
    suspend fun setLanguage(language: AppLanguage) = settingsStore.setLanguage(language)
    suspend fun setThemeMode(mode: ThemeMode) = settingsStore.setThemeMode(mode)
    suspend fun setShowStartupPrompt(show: Boolean) = settingsStore.setShowStartupPrompt(show)
    suspend fun setDefaultProfile(profile: PrivacyProfileType) = settingsStore.setDefaultProfile(profile)
}

package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AppLanguage
import com.example.data.model.AppSettings
import com.example.data.model.BrowserTab
import com.example.data.model.PrivacyProfileType
import com.example.data.model.SearchEngine
import com.example.data.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.browserPrefsStore: DataStore<Preferences> by preferencesDataStore(
    name = "stealth_browser_settings",
)

class SettingsDataStore(private val context: Context) {

    private object Keys {
        val SEARCH_ENGINE = stringPreferencesKey("search_engine")
        val HOMEPAGE_URL = stringPreferencesKey("homepage_url")
        val LANGUAGE = stringPreferencesKey("app_language")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val SHOW_STARTUP_PROMPT = booleanPreferencesKey("show_startup_prompt")
        val DEFAULT_PROFILE = stringPreferencesKey("default_profile")
    }

    val settingsFlow: Flow<AppSettings> = context.browserPrefsStore.data.map { prefs ->
        AppSettings(
            searchEngine = prefs[Keys.SEARCH_ENGINE]
                ?.let { name -> SearchEngine.entries.firstOrNull { it.name == name } }
                ?: SearchEngine.DUCKDUCKGO,
            homepageUrl = prefs[Keys.HOMEPAGE_URL]?.takeIf { it.isNotBlank() }
                ?: BrowserTab.NEW_TAB_URL,
            language = prefs[Keys.LANGUAGE]
                ?.let { name -> AppLanguage.entries.firstOrNull { it.name == name } }
                ?: AppLanguage.VI,
            themeMode = prefs[Keys.THEME_MODE]
                ?.let { name -> ThemeMode.entries.firstOrNull { it.name == name } }
                ?: ThemeMode.DARK,
            showStartupPrompt = prefs[Keys.SHOW_STARTUP_PROMPT] ?: true,
            defaultProfile = prefs[Keys.DEFAULT_PROFILE]
                ?.let { name ->
                    PrivacyProfileType.entries.firstOrNull {
                        it.name == name && it != PrivacyProfileType.NORMAL
                    }
                } ?: PrivacyProfileType.BALANCED,
        )
    }

    suspend fun setSearchEngine(engine: SearchEngine) {
        context.browserPrefsStore.edit { it[Keys.SEARCH_ENGINE] = engine.name }
    }

    suspend fun setHomepageUrl(url: String) {
        context.browserPrefsStore.edit {
            it[Keys.HOMEPAGE_URL] = url.trim().ifBlank { BrowserTab.NEW_TAB_URL }
        }
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.browserPrefsStore.edit { it[Keys.LANGUAGE] = language.name }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.browserPrefsStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setShowStartupPrompt(show: Boolean) {
        context.browserPrefsStore.edit { it[Keys.SHOW_STARTUP_PROMPT] = show }
    }

    suspend fun setDefaultProfile(profile: PrivacyProfileType) {
        context.browserPrefsStore.edit { it[Keys.DEFAULT_PROFILE] = profile.name }
    }
}

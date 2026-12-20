package com.example.data.model

import androidx.compose.runtime.Immutable

enum class PrivacyProfileType {
    NORMAL,
    BALANCED,
    STRICT,
    MINIMAL,
    CUSTOM,
}

enum class WebRtcPolicy {
    DEFAULT,
    RESTRICT_CANDIDATES,
    BLOCK_ALL,
}

enum class ColorSchemePref {
    SYSTEM,
    LIGHT,
    DARK,
}

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK,
}

enum class AppLanguage(val tag: String) {
    EN("en"),
    VI("vi"),
}

enum class SearchEngine(
    val displayName: String,
    val searchUrlTemplate: String,
    val homeUrl: String,
) {
    DUCKDUCKGO("DuckDuckGo", "https://duckduckgo.com/?q=%s", "https://duckduckgo.com"),
    GOOGLE("Google", "https://www.google.com/search?q=%s", "https://www.google.com"),
    BRAVE("Brave Search", "https://search.brave.com/search?q=%s", "https://search.brave.com"),
    STARTPAGE("Startpage", "https://www.startpage.com/do/search?query=%s", "https://www.startpage.com"),
    BING("Bing", "https://www.bing.com/search?q=%s", "https://www.bing.com"),
}

@Immutable
data class PrivacyConfig(
    val profileType: PrivacyProfileType = PrivacyProfileType.NORMAL,
    val isRandomized: Boolean = false,
    val userAgent: String = "",
    val desktopUserAgent: String = "",
    val userAgentLabel: String = "Default System WebView",
    val acceptLanguage: String = "en-US,en;q=0.9",
    val primaryLanguage: String = "en-US",
    val languages: List<String> = listOf("en-US", "en"),
    val timezoneId: String = "",
    val timezoneOffsetMinutes: Int = 0, // JS Date.getTimezoneOffset() convention
    val viewportWidth: Int = 0, // 0 = natural device viewport
    val viewportHeight: Int = 0,
    val colorScheme: ColorSchemePref = ColorSchemePref.SYSTEM,
    val doNotTrack: Boolean = false,
    val globalPrivacyControl: Boolean = false,
    val webRtcPolicy: WebRtcPolicy = WebRtcPolicy.DEFAULT,
    val blockThirdPartyCookies: Boolean = true,
    val blockGeolocation: Boolean = false,
    val hardwareConcurrency: Int = 0, // 0 = natural
    val deviceMemoryGb: Int = 0, // 0 = natural
    val canvasNoiseEnabled: Boolean = false,
    val canvasNoiseSeed: Int = 0,
    val javaScriptEnabled: Boolean = true,
    val stripReferrer: Boolean = false,
)

@Immutable
data class BrowserSession(
    val id: String,
    val name: String,
    val webViewProfileName: String,
    val isIncognito: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val config: PrivacyConfig = PrivacyConfig(),
)

@Immutable
data class BrowserTab(
    val id: String,
    val sessionId: String,
    val url: String = NEW_TAB_URL,
    val title: String = "",
    val isIncognito: Boolean = false,
    val isDesktopMode: Boolean = false,
    val isLoading: Boolean = false,
    val progress: Float = 0f,
    val canGoBack: Boolean = false,
    val canGoForward: Boolean = false,
    val lastActiveAt: Long = System.currentTimeMillis(),
) {
    val isInternalPage: Boolean
        get() = url.isBlank() || url == NEW_TAB_URL

    companion object {
        const val NEW_TAB_URL = "stealth://newtab"
    }
}

@Immutable
data class EngineCapabilities(
    val webViewVersion: String = "Android WebView",
    val webViewPackage: String = "com.google.android.webview",
    val supportsMultiProfile: Boolean = false,
    val supportsDocumentStartScript: Boolean = false,
    val supportsAlgorithmicDarkening: Boolean = false,
    val supportsSafeBrowsing: Boolean = false,
)

@Immutable
data class AppSettings(
    val searchEngine: SearchEngine = SearchEngine.DUCKDUCKGO,
    val homepageUrl: String = BrowserTab.NEW_TAB_URL,
    val language: AppLanguage = AppLanguage.VI,
    val themeMode: ThemeMode = ThemeMode.DARK,
    val showStartupPrompt: Boolean = true,
    val defaultProfile: PrivacyProfileType = PrivacyProfileType.BALANCED,
)

sealed interface UiEvent {
    data class ShowMessage(val message: String) : UiEvent
    data class OpenUrlInNewTab(val url: String, val incognito: Boolean = false) : UiEvent
}

enum class AppScreen {
    BROWSER,
    TABS,
    RANDOMIZER,
    SESSIONS,
    BOOKMARKS,
    HISTORY,
    DOWNLOADS,
    SETTINGS,
}

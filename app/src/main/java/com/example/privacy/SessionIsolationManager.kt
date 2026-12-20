package com.example.privacy

import android.content.Context
import android.webkit.CookieManager
import android.webkit.GeolocationPermissions
import android.webkit.WebStorage
import android.webkit.WebView
import androidx.webkit.ProfileStore
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature
import com.example.data.model.EngineCapabilities

/**
 * Manages real Chromium WebView profile isolation using androidx.webkit ProfileStore
 * when MULTI_PROFILE is supported by the installed Chromium WebView package.
 *
 * When MULTI_PROFILE is unavailable on older WebView builds, cleanly falls back to
 * partitioning/wiping default cookies & WebStorage on session switch and surfaces
 * that exact limitation in EngineCapabilities.
 */
object SessionIsolationManager {

    private var lastFallbackSessionId: String? = null

    fun detectCapabilities(context: Context): EngineCapabilities {
        val pkgInfo = runCatching { WebViewCompat.getCurrentWebViewPackage(context) }.getOrNull()
        return EngineCapabilities(
            webViewVersion = pkgInfo?.versionName ?: "System WebView",
            webViewPackage = pkgInfo?.packageName ?: "android.webkit",
            supportsMultiProfile = runCatching {
                WebViewFeature.isFeatureSupported(WebViewFeature.MULTI_PROFILE)
            }.getOrDefault(false),
            supportsDocumentStartScript = runCatching {
                WebViewFeature.isFeatureSupported(WebViewFeature.DOCUMENT_START_SCRIPT)
            }.getOrDefault(false),
            supportsAlgorithmicDarkening = runCatching {
                WebViewFeature.isFeatureSupported(WebViewFeature.ALGORITHMIC_DARKENING)
            }.getOrDefault(false),
            supportsSafeBrowsing = runCatching {
                WebViewFeature.isFeatureSupported(WebViewFeature.SAFE_BROWSING_ENABLE)
            }.getOrDefault(false),
        )
    }

    /**
     * Attaches the WebView to an isolated Chromium profile before its first navigation.
     * Returns true if hardware/engine-backed multi-profile isolation succeeded.
     */
    fun attachProfile(
        webView: WebView,
        profileName: String,
        sessionId: String,
        capabilities: EngineCapabilities,
    ): Boolean {
        val safeName = sanitizeProfileName(profileName)
        if (capabilities.supportsMultiProfile) {
            return runCatching {
                ProfileStore.getInstance().getOrCreateProfile(safeName)
                WebViewCompat.setProfile(webView, safeName)
                true
            }.getOrDefault(false)
        }

        // Single-profile fallback: clear cookie & storage state when crossing session boundaries.
        if (lastFallbackSessionId != null && lastFallbackSessionId != sessionId) {
            clearDefaultStorage(webView)
        }
        lastFallbackSessionId = sessionId
        return false
    }

    fun getCookieManagerFor(profileName: String, capabilities: EngineCapabilities): CookieManager {
        if (capabilities.supportsMultiProfile) {
            val safeName = sanitizeProfileName(profileName)
            val profile = runCatching { ProfileStore.getInstance().getOrCreateProfile(safeName) }.getOrNull()
            if (profile != null) {
                return profile.cookieManager
            }
        }
        return CookieManager.getInstance()
    }

    fun clearSessionData(profileName: String, capabilities: EngineCapabilities, activeWebView: WebView? = null) {
        if (capabilities.supportsMultiProfile) {
            runCatching {
                val safeName = sanitizeProfileName(profileName)
                val store = ProfileStore.getInstance()
                val profile = store.getProfile(safeName)
                if (profile != null) {
                    profile.cookieManager.removeAllCookies(null)
                    profile.cookieManager.flush()
                    profile.webStorage.deleteAllData()
                    profile.geolocationPermissions.clearAll()
                }
            }
        } else {
            clearDefaultStorage(activeWebView)
        }
        activeWebView?.let {
            it.clearCache(true)
            it.clearFormData()
            it.clearHistory()
        }
    }

    fun deleteSessionProfile(profileName: String, capabilities: EngineCapabilities) {
        clearSessionData(profileName, capabilities)
        if (capabilities.supportsMultiProfile) {
            runCatching {
                val safeName = sanitizeProfileName(profileName)
                ProfileStore.getInstance().deleteProfile(safeName)
            }
        }
    }

    private fun clearDefaultStorage(webView: WebView?) {
        runCatching {
            CookieManager.getInstance().removeAllCookies(null)
            CookieManager.getInstance().flush()
            WebStorage.getInstance().deleteAllData()
            GeolocationPermissions.getInstance().clearAll()
            webView?.clearCache(true)
            webView?.clearFormData()
        }
    }

    fun sanitizeProfileName(raw: String): String {
        val cleaned = raw.lowercase().replace(Regex("[^a-z0-9_-]"), "_")
        return if (cleaned.isBlank() || cleaned == "default") "stealth_default" else cleaned.take(40)
    }
}

package com.example.browser

import android.annotation.SuppressLint
import android.app.DownloadManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.GeolocationPermissions
import android.webkit.RenderProcessGoneDetail
import android.webkit.URLUtil
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.webkit.ScriptHandler
import androidx.webkit.WebSettingsCompat
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature
import com.example.data.model.BrowserSession
import com.example.data.model.BrowserTab
import com.example.data.model.EngineCapabilities
import com.example.privacy.PrivacyRandomizerEngine
import com.example.privacy.SessionIsolationManager

interface BrowserWebViewCallbacks {
    fun onUrlChanged(tabId: String, url: String)
    fun onTitleChanged(tabId: String, title: String)
    fun onProgressChanged(tabId: String, progress: Int)
    fun onLoadingChanged(tabId: String, loading: Boolean)
    fun onHistoryStateChanged(tabId: String, canGoBack: Boolean, canGoForward: Boolean)
    fun onPageCommittedForHistory(tabId: String, title: String, url: String)
    fun onDownloadRequested(
        fileName: String,
        url: String,
        mimeType: String,
        systemDownloadId: Long,
    )
    fun onFindResult(activeIndex: Int, totalMatches: Int)
}

private class ManagedWebView(
    val webView: WebView,
    var sessionId: String,
    var profileName: String,
    var scriptHandler: ScriptHandler? = null,
    var privacyScript: String = "",
)

/**
 * Manages dedicated Chromium WebView instances per tab, ensuring real profile isolation,
 * document-start JS privacy injection, Find-in-Page, Desktop mode, Algorithmic Darkening,
 * and Android DownloadManager integration.
 */
class WebViewPool(
    private val capabilities: EngineCapabilities,
    private val callbacks: BrowserWebViewCallbacks,
) {
    private val pool = HashMap<String, ManagedWebView>()

    fun getOrCreate(
        context: Context,
        tab: BrowserTab,
        session: BrowserSession,
        darkMode: Boolean,
    ): WebView {
        val existing = pool[tab.id]
        if (existing != null &&
            existing.sessionId == session.id &&
            existing.profileName == session.webViewProfileName
        ) {
            (existing.webView.parent as? ViewGroup)?.removeView(existing.webView)
            existing.webView.onResume()
            return existing.webView
        }
        // Destroy old instance if session/profile changed so setProfile() stays strictly valid.
        if (existing != null) {
            destroyWebView(existing)
            pool.remove(tab.id)
        }

        val webView = WebView(context).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
            )
            setBackgroundColor(if (darkMode) Color.parseColor("#0D1520") else Color.WHITE)
        }
        val managed = ManagedWebView(
            webView = webView,
            sessionId = session.id,
            profileName = session.webViewProfileName,
        )

        // Attach isolated Chromium profile BEFORE configuring or loading any URL.
        SessionIsolationManager.attachProfile(
            webView = webView,
            profileName = session.webViewProfileName,
            sessionId = session.id,
            capabilities = capabilities,
        )

        configureWebView(context, managed, tab, session, darkMode)
        pool[tab.id] = managed

        if (!tab.isInternalPage) {
            val headers = PrivacyRandomizerEngine.buildRequestHeaders(session.config)
            webView.loadUrl(tab.url, headers)
        }
        return webView
    }

    fun get(tabId: String): WebView? = pool[tabId]?.webView

    fun loadUrl(tab: BrowserTab, session: BrowserSession, url: String) {
        val managed = pool[tab.id] ?: return
        applyPrivacyConfig(managed, tab, session, darkMode = null)
        if (url == BrowserTab.NEW_TAB_URL) {
            managed.webView.stopLoading()
            managed.webView.loadUrl("about:blank")
            return
        }
        val headers = PrivacyRandomizerEngine.buildRequestHeaders(session.config)
        managed.webView.loadUrl(url, headers)
    }

    fun applyConfigToSession(
        session: BrowserSession,
        tabs: List<BrowserTab>,
        darkMode: Boolean,
        reloadPages: Boolean = false,
    ) {
        val tabsById = tabs.associateBy { it.id }
        pool.values.filter { it.sessionId == session.id }.forEach { managed ->
            val tabId = pool.entries.firstOrNull { it.value === managed }?.key ?: return@forEach
            val tab = tabsById[tabId] ?: return@forEach
            applyPrivacyConfig(managed, tab, session, darkMode)
            if (reloadPages && !tab.isInternalPage) {
                managed.webView.reload()
            }
        }
    }

    fun applyDarkModeAll(tabs: List<BrowserTab>, darkMode: Boolean) {
        val tabsById = tabs.associateBy { it.id }
        pool.forEach { (tabId, managed) ->
            managed.webView.setBackgroundColor(if (darkMode) Color.parseColor("#0D1520") else Color.WHITE)
            if (capabilities.supportsAlgorithmicDarkening) {
                runCatching {
                    WebSettingsCompat.setAlgorithmicDarkeningAllowed(managed.webView.settings, darkMode)
                }
            }
            tabsById[tabId]?.let { /* keep synced */ }
        }
    }

    fun updateDesktopMode(tab: BrowserTab, session: BrowserSession, darkMode: Boolean) {
        val managed = pool[tab.id] ?: return
        applyPrivacyConfig(managed, tab, session, darkMode)
        if (!tab.isInternalPage) {
            managed.webView.reload()
        }
    }

    fun goBack(tabId: String) {
        pool[tabId]?.webView?.let { if (it.canGoBack()) it.goBack() }
    }

    fun goForward(tabId: String) {
        pool[tabId]?.webView?.let { if (it.canGoForward()) it.goForward() }
    }

    fun reload(tabId: String) {
        pool[tabId]?.webView?.reload()
    }

    fun stopLoading(tabId: String) {
        pool[tabId]?.webView?.stopLoading()
    }

    fun findAll(tabId: String, query: String) {
        val webView = pool[tabId]?.webView ?: return
        if (query.isBlank()) {
            webView.clearMatches()
            callbacks.onFindResult(0, 0)
        } else {
            webView.findAllAsync(query)
        }
    }

    fun findNext(tabId: String, forward: Boolean) {
        pool[tabId]?.webView?.findNext(forward)
    }

    fun clearFind(tabId: String) {
        pool[tabId]?.webView?.clearMatches()
        callbacks.onFindResult(0, 0)
    }

    fun removeTab(tabId: String) {
        pool.remove(tabId)?.let { destroyWebView(it) }
    }

    fun destroySessionTabs(sessionId: String) {
        val toRemove = pool.filterValues { it.sessionId == sessionId }.keys.toList()
        toRemove.forEach { removeTab(it) }
    }

    fun destroyAll() {
        pool.values.forEach { destroyWebView(it) }
        pool.clear()
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun configureWebView(
        context: Context,
        managed: ManagedWebView,
        tab: BrowserTab,
        session: BrowserSession,
        darkMode: Boolean,
    ) {
        val webView = managed.webView
        val settings = webView.settings
        settings.domStorageEnabled = true
        settings.databaseEnabled = true
        settings.useWideViewPort = true
        settings.loadWithOverviewMode = true
        settings.builtInZoomControls = true
        settings.displayZoomControls = false
        settings.setSupportZoom(true)
        settings.allowFileAccess = false
        settings.allowContentAccess = false
        settings.mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
        settings.mediaPlaybackRequiresUserGesture = true
        settings.cacheMode = if (session.isIncognito) WebSettings.LOAD_NO_CACHE else WebSettings.LOAD_DEFAULT
        settings.setSupportMultipleWindows(false)
        settings.javaScriptCanOpenWindowsAutomatically = true

        if (capabilities.supportsSafeBrowsing) {
            runCatching { WebSettingsCompat.setSafeBrowsingEnabled(settings, true) }
        }

        applyPrivacyConfig(managed, tab, session, darkMode)

        webView.setFindListener { activeOrdinal, numberOfMatches, _ ->
            val current = if (numberOfMatches > 0) activeOrdinal + 1 else 0
            callbacks.onFindResult(current, numberOfMatches)
        }

        webView.setDownloadListener { url, userAgent, contentDisposition, mimeType, _ ->
            if (url.isNullOrBlank() || (!url.startsWith("http://") && !url.startsWith("https://"))) {
                return@setDownloadListener
            }
            val safeName = URLUtil.guessFileName(url, contentDisposition, mimeType)
            val resolvedMime = mimeType?.takeIf { it.isNotBlank() } ?: "application/octet-stream"
            val systemId = runCatching {
                val request = DownloadManager.Request(Uri.parse(url)).apply {
                    setMimeType(resolvedMime)
                    addRequestHeader("User-Agent", userAgent ?: settings.userAgentString)
                    val cookie = SessionIsolationManager
                        .getCookieManagerFor(session.webViewProfileName, capabilities)
                        .getCookie(url)
                    if (!cookie.isNullOrBlank()) {
                        addRequestHeader("Cookie", cookie)
                    }
                    setTitle(safeName)
                    setDescription(url)
                    setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                    setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, safeName)
                }
                val dm = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
                dm.enqueue(request)
            }.getOrDefault(-1L)

            callbacks.onDownloadRequested(safeName, url, resolvedMime, systemId)
        }

        webView.webChromeClient = object : WebChromeClient() {
            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                callbacks.onProgressChanged(tab.id, newProgress)
            }

            override fun onReceivedTitle(view: WebView?, title: String?) {
                if (!title.isNullOrBlank() && title != "about:blank") {
                    callbacks.onTitleChanged(tab.id, title)
                }
            }

            override fun onGeolocationPermissionsShowPrompt(
                origin: String?,
                callback: GeolocationPermissions.Callback?,
            ) {
                // Always deny when geolocation blocking is active or in incognito sessions.
                callback?.invoke(origin, false, false)
            }
        }

        webView.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(
                view: WebView?,
                request: WebResourceRequest?,
            ): Boolean {
                val uri = request?.url ?: return false
                val scheme = uri.scheme?.lowercase() ?: return false
                if (scheme == "http" || scheme == "https" || scheme == "about") {
                    return false
                }
                // External schemes like mailto/tel hand off safely to OS handlers.
                if (scheme == "mailto" || scheme == "tel" || scheme == "sms") {
                    runCatching {
                        val intent = Intent(Intent.ACTION_VIEW, uri).apply {
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                        context.startActivity(intent)
                    }
                }
                return true
            }

            override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                super.onPageStarted(view, url, favicon)
                if (!url.isNullOrBlank() && url != "about:blank") {
                    callbacks.onUrlChanged(tab.id, url)
                }
                callbacks.onLoadingChanged(tab.id, true)
                callbacks.onHistoryStateChanged(
                    tab.id,
                    view?.canGoBack() ?: false,
                    view?.canGoForward() ?: false,
                )
                // Fallback injection for older WebView engines without DOCUMENT_START_SCRIPT.
                if (!capabilities.supportsDocumentStartScript && managed.privacyScript.isNotBlank()) {
                    view?.evaluateJavascript(managed.privacyScript, null)
                }
            }

            override fun onPageFinished(view: WebView?, url: String?) {
                super.onPageFinished(view, url)
                callbacks.onLoadingChanged(tab.id, false)
                callbacks.onHistoryStateChanged(
                    tab.id,
                    view?.canGoBack() ?: false,
                    view?.canGoForward() ?: false,
                )
                val finalUrl = url ?: return
                if (finalUrl.startsWith("http://") || finalUrl.startsWith("https://")) {
                    callbacks.onUrlChanged(tab.id, finalUrl)
                    val title = view?.title?.takeIf { it.isNotBlank() } ?: UrlResolver.displayHost(finalUrl)
                    callbacks.onTitleChanged(tab.id, title)
                    callbacks.onPageCommittedForHistory(tab.id, title, finalUrl)
                }
            }

            override fun onReceivedError(
                view: WebView?,
                request: WebResourceRequest?,
                error: WebResourceError?,
            ) {
                super.onReceivedError(view, request, error)
                if (request?.isForMainFrame != true) return
                val failedUrl = request.url?.toString().orEmpty()
                val description = error?.description?.toString().orEmpty()
                val bg = if (darkMode) "#0D1520" else "#F4F7FA"
                val card = if (darkMode) "#152030" else "#FFFFFF"
                val fg = if (darkMode) "#E8F0F8" else "#102030"
                val muted = if (darkMode) "#8DA2B8" else "#53677C"
                val safeUrl = htmlEscape(failedUrl)
                val safeDesc = htmlEscape(description.ifBlank { "Unable to load page" })
                val html = """
                    <!DOCTYPE html><html><head><meta name="viewport" content="width=device-width,initial-scale=1"/>
                    <style>body{margin:0;padding:24px;font-family:sans-serif;background:$bg;color:$fg;display:flex;align-items:center;justify-content:center;min-height:80vh;box-sizing:border-box}
                    .card{background:$card;border-radius:16px;padding:24px;max-width:420px;width:100%;box-sizing:border-box}
                    h2{margin:0 0 8px;font-size:18px}p{margin:0 0 12px;color:$muted;font-size:14px;word-break:break-all}
                    a{display:inline-block;background:#00BFA5;color:#08121A;text-decoration:none;font-weight:600;padding:10px 18px;border-radius:10px}</style>
                    </head><body><div class="card"><h2>Page could not be loaded</h2><p>$safeDesc</p><p>$safeUrl</p>
                    <a href="$safeUrl">Retry</a></div></body></html>
                """.trimIndent()
                view?.loadDataWithBaseURL(failedUrl.ifBlank { null }, html, "text/html", "UTF-8", failedUrl.ifBlank { null })
            }

            override fun onRenderProcessGone(
                view: WebView?,
                detail: RenderProcessGoneDetail?,
            ): Boolean {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    val crashed = pool[tab.id]
                    if (crashed != null && crashed.webView === view) {
                        pool.remove(tab.id)
                        destroyWebView(crashed)
                    }
                    callbacks.onLoadingChanged(tab.id, false)
                    return true
                }
                return super.onRenderProcessGone(view, detail)
            }
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun applyPrivacyConfig(
        managed: ManagedWebView,
        tab: BrowserTab,
        session: BrowserSession,
        darkMode: Boolean?,
    ) {
        val webView = managed.webView
        val settings = webView.settings
        val config = session.config

        settings.javaScriptEnabled = config.javaScriptEnabled

        val defaultUa = runCatching { WebSettings.getDefaultUserAgent(webView.context) }.getOrDefault("")
        val effectiveUa = when {
            tab.isDesktopMode && config.desktopUserAgent.isNotBlank() -> config.desktopUserAgent
            tab.isDesktopMode -> PrivacyRandomizerEngine.userAgentPresets.first().desktopUa
            config.isRandomized && config.userAgent.isNotBlank() -> config.userAgent
            else -> defaultUa
        }
        if (effectiveUa.isNotBlank()) {
            settings.userAgentString = effectiveUa
        }

        settings.useWideViewPort = true
        settings.loadWithOverviewMode = true
        if (tab.isDesktopMode) {
            settings.textZoom = 85
        } else {
            settings.textZoom = 100
        }

        if (darkMode != null && capabilities.supportsAlgorithmicDarkening) {
            runCatching { WebSettingsCompat.setAlgorithmicDarkeningAllowed(settings, darkMode) }
        }

        // Apply third-party cookie isolation using the session's dedicated CookieManager.
        runCatching {
            val cookieManager: CookieManager = SessionIsolationManager.getCookieManagerFor(
                session.webViewProfileName,
                capabilities,
            )
            cookieManager.setAcceptCookie(true)
            cookieManager.setAcceptThirdPartyCookies(webView, !config.blockThirdPartyCookies)
        }

        // Update document-start privacy hardening script.
        val script = PrivacyRandomizerEngine.buildPrivacyScript(config, tab.isDesktopMode)
        managed.privacyScript = script
        if (capabilities.supportsDocumentStartScript) {
            runCatching {
                managed.scriptHandler?.remove()
                managed.scriptHandler = if (script.isNotBlank()) {
                    WebViewCompat.addDocumentStartJavaScript(webView, script, setOf("*"))
                } else {
                    null
                }
            }
        }
    }

    private fun destroyWebView(managed: ManagedWebView) {
        runCatching {
            managed.scriptHandler?.remove()
            managed.webView.stopLoading()
            managed.webView.loadUrl("about:blank")
            managed.webView.clearHistory()
            managed.webView.removeAllViews()
            managed.webView.destroy()
        }
    }

    private fun htmlEscape(raw: String): String {
        return raw
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&#39;")
    }
}

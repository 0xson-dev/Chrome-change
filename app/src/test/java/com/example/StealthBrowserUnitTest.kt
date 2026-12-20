package com.example

import com.example.browser.UrlResolver
import com.example.data.model.BrowserTab
import com.example.data.model.PrivacyProfileType
import com.example.data.model.SearchEngine
import com.example.data.model.WebRtcPolicy
import com.example.privacy.PrivacyRandomizerEngine
import com.example.privacy.SessionIsolationManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class StealthBrowserUnitTest {

    @Test
    fun `normal profile keeps randomization disabled`() {
        val cfg = PrivacyRandomizerEngine.generateNormalConfig()
        assertEquals(PrivacyProfileType.NORMAL, cfg.profileType)
        assertFalse(cfg.isRandomized)
        assertFalse(cfg.doNotTrack)
        assertEquals(WebRtcPolicy.DEFAULT, cfg.webRtcPolicy)
    }

    @Test
    fun `balanced profile enables core privacy hardening`() {
        val cfg = PrivacyRandomizerEngine.generateConfig(PrivacyProfileType.BALANCED, Random(42))
        assertTrue(cfg.isRandomized)
        assertTrue(cfg.doNotTrack)
        assertTrue(cfg.globalPrivacyControl)
        assertEquals(WebRtcPolicy.RESTRICT_CANDIDATES, cfg.webRtcPolicy)
        assertTrue(cfg.userAgent.isNotBlank())
        assertTrue(cfg.desktopUserAgent.isNotBlank())

        val headers = PrivacyRandomizerEngine.buildRequestHeaders(cfg)
        assertEquals("1", headers["DNT"])
        assertEquals("1", headers["Sec-GPC"])
        assertEquals(cfg.acceptLanguage, headers["Accept-Language"])
        assertFalse(headers.containsKey("Referrer-Policy"))

        val script = PrivacyRandomizerEngine.buildPrivacyScript(cfg)
        assertTrue(script.contains("navigator,'doNotTrack','1'"))
        assertTrue(script.contains("RTCPeerConnection"))
        assertTrue(script.contains(cfg.timezoneId))
        assertFalse(script.contains("Object.assign(Object.create("))
        assertTrue(script.contains("Object.defineProperties(p,{"))
    }

    @Test
    fun `strict profile blocks WebRTC, geolocation, and adds canvas jitter`() {
        val cfg = PrivacyRandomizerEngine.generateConfig(PrivacyProfileType.STRICT, Random(7))
        assertTrue(cfg.isRandomized)
        assertEquals(WebRtcPolicy.BLOCK_ALL, cfg.webRtcPolicy)
        assertTrue(cfg.blockGeolocation)
        assertTrue(cfg.canvasNoiseEnabled)
        assertTrue(cfg.canvasNoiseSeed > 0)

        val script = PrivacyRandomizerEngine.buildPrivacyScript(cfg)
        assertTrue(script.contains("WebRTC disabled by Stealth Browser"))
        assertTrue(script.contains("Geolocation blocked by Stealth Browser"))
        assertTrue(script.contains("getImageData"))
    }

    @Test
    fun `url resolver handles domains, localhost, and search queries`() {
        assertEquals(BrowserTab.NEW_TAB_URL, UrlResolver.resolve("", SearchEngine.DUCKDUCKGO))
        assertEquals("https://example.com", UrlResolver.resolve("example.com", SearchEngine.DUCKDUCKGO))
        assertEquals("http://localhost:8080/test", UrlResolver.resolve("localhost:8080/test", SearchEngine.GOOGLE))
        assertEquals(
            "https://duckduckgo.com/?q=privacy+browser",
            UrlResolver.resolve("privacy browser", SearchEngine.DUCKDUCKGO),
        )
        assertEquals(
            "https://www.google.com/search?q=stealth",
            UrlResolver.resolve("stealth", SearchEngine.GOOGLE),
        )
        assertEquals("eff.org", UrlResolver.displayHost("https://www.eff.org/pages"))
        assertTrue(UrlResolver.isSecureHttps("https://browserleaks.com"))
        assertFalse(UrlResolver.isSecureHttps("http://example.com"))
    }

    @Test
    fun `session profile names are safely sanitized`() {
        assertEquals("stealth_default", SessionIsolationManager.sanitizeProfileName("default"))
        assertEquals("ses_abc_123", SessionIsolationManager.sanitizeProfileName("SES/abc 123"))
    }
}

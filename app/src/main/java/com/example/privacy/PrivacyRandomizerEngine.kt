package com.example.privacy

import com.example.data.model.ColorSchemePref
import com.example.data.model.PrivacyConfig
import com.example.data.model.PrivacyProfileType
import com.example.data.model.WebRtcPolicy
import java.security.SecureRandom
import kotlin.random.Random

/**
 * Browser-level privacy configuration generator and document-start JS hardening engine.
 *
 * Honest scope: only modifies properties exposed at the browser / WebView layer
 * (User-Agent, Accept-Language, navigator.*, Intl/Date timezone presentation,
 * prefers-color-scheme, DNT/GPC, WebRTC PeerConnection API, Geolocation API,
 * third-party cookies, referrer policy, and optional subtle Canvas readback jitter).
 * Does NOT alter hardware identifiers, MAC, IMEI, GPU silicon, or kernel sockets.
 */
object PrivacyRandomizerEngine {

    data class UserAgentPreset(
        val label: String,
        val mobileUa: String,
        val desktopUa: String,
    )

    data class LanguagePreset(
        val acceptLanguage: String,
        val primary: String,
        val list: List<String>,
    )

    data class TimezonePreset(
        val id: String,
        val jsOffsetMinutes: Int, // Positive behind UTC (e.g., America/New_York = 300)
    )

    data class ViewportPreset(
        val width: Int,
        val height: Int,
    )

    val userAgentPresets = listOf(
        UserAgentPreset(
            label = "Chrome 134 · Android 14 (Pixel)",
            mobileUa = "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/134.0.6998.135 Mobile Safari/537.36",
            desktopUa = "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/134.0.6998.135 Safari/537.36",
        ),
        UserAgentPreset(
            label = "Chrome 133 · Android 15 (Generic)",
            mobileUa = "Mozilla/5.0 (Linux; Android 15; K) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/133.0.6943.137 Mobile Safari/537.36",
            desktopUa = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/133.0.6943.137 Safari/537.36",
        ),
        UserAgentPreset(
            label = "Chrome 132 · Android 13 (Galaxy)",
            mobileUa = "Mozilla/5.0 (Linux; Android 13; SM-S911B) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/132.0.6834.163 Mobile Safari/537.36",
            desktopUa = "Mozilla/5.0 (Macintosh; Intel Mac OS X 10_15_7) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/132.0.6834.163 Safari/537.36",
        ),
        UserAgentPreset(
            label = "Chrome 135 · Android 14 (Reduced)",
            mobileUa = "Mozilla/5.0 (Linux; Android 10; K) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/135.0.0.0 Mobile Safari/537.36",
            desktopUa = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/135.0.0.0 Safari/537.36",
        ),
        UserAgentPreset(
            label = "Edge 134 · Android 14",
            mobileUa = "Mozilla/5.0 (Linux; Android 14; K) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/134.0.0.0 Mobile Safari/537.36 EdgA/134.0.3124.83",
            desktopUa = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/134.0.0.0 Safari/537.36 Edg/134.0.3124.83",
        ),
    )

    val languagePresets = listOf(
        LanguagePreset("en-US,en;q=0.9", "en-US", listOf("en-US", "en")),
        LanguagePreset("en-GB,en;q=0.9", "en-GB", listOf("en-GB", "en")),
        LanguagePreset("vi-VN,vi;q=0.9,en-US;q=0.8,en;q=0.7", "vi-VN", listOf("vi-VN", "vi", "en-US", "en")),
        LanguagePreset("fr-FR,fr;q=0.9,en;q=0.8", "fr-FR", listOf("fr-FR", "fr", "en")),
        LanguagePreset("de-DE,de;q=0.9,en;q=0.8", "de-DE", listOf("de-DE", "de", "en")),
        LanguagePreset("ja-JP,ja;q=0.9,en;q=0.8", "ja-JP", listOf("ja-JP", "ja", "en")),
        LanguagePreset("ko-KR,ko;q=0.9,en;q=0.8", "ko-KR", listOf("ko-KR", "ko", "en")),
        LanguagePreset("es-ES,es;q=0.9,en;q=0.8", "es-ES", listOf("es-ES", "es", "en")),
    )

    val timezonePresets = listOf(
        TimezonePreset("UTC", 0),
        TimezonePreset("America/New_York", 300),
        TimezonePreset("America/Los_Angeles", 480),
        TimezonePreset("Europe/London", 0),
        TimezonePreset("Europe/Berlin", -60),
        TimezonePreset("Asia/Singapore", -480),
        TimezonePreset("Asia/Ho_Chi_Minh", -420),
        TimezonePreset("Asia/Tokyo", -540),
        TimezonePreset("Australia/Sydney", -600),
    )

    val viewportPresets = listOf(
        ViewportPreset(390, 844),
        ViewportPreset(412, 915),
        ViewportPreset(393, 873),
        ViewportPreset(360, 800),
        ViewportPreset(430, 932),
    )

    private val hardwareConcurrencyPool = listOf(4, 6, 8)
    private val deviceMemoryPool = listOf(4, 8)

    private val secureRandom = SecureRandom()

    fun generateNormalConfig(): PrivacyConfig = PrivacyConfig(
        profileType = PrivacyProfileType.NORMAL,
        isRandomized = false,
        userAgentLabel = "Default System WebView",
        blockThirdPartyCookies = true,
        javaScriptEnabled = true,
    )

    fun generateConfig(
        profileType: PrivacyProfileType,
        random: Random = Random(secureRandom.nextLong()),
    ): PrivacyConfig {
        return when (profileType) {
            PrivacyProfileType.NORMAL -> generateNormalConfig()
            PrivacyProfileType.MINIMAL -> {
                val ua = userAgentPresets.random(random)
                PrivacyConfig(
                    profileType = PrivacyProfileType.MINIMAL,
                    isRandomized = true,
                    userAgent = ua.mobileUa,
                    desktopUserAgent = ua.desktopUa,
                    userAgentLabel = ua.label,
                    acceptLanguage = "en-US,en;q=0.9",
                    primaryLanguage = "en-US",
                    languages = listOf("en-US", "en"),
                    timezoneId = "",
                    colorScheme = ColorSchemePref.SYSTEM,
                    doNotTrack = true,
                    globalPrivacyControl = false,
                    webRtcPolicy = WebRtcPolicy.DEFAULT,
                    blockThirdPartyCookies = true,
                    blockGeolocation = false,
                    hardwareConcurrency = 0,
                    deviceMemoryGb = 0,
                    canvasNoiseEnabled = false,
                    canvasNoiseSeed = 0,
                    javaScriptEnabled = true,
                    stripReferrer = false,
                )
            }
            PrivacyProfileType.BALANCED -> {
                val ua = userAgentPresets.random(random)
                val lang = languagePresets.random(random)
                val tz = timezonePresets.random(random)
                val vp = viewportPresets.random(random)
                val scheme = listOf(ColorSchemePref.DARK, ColorSchemePref.LIGHT).random(random)
                PrivacyConfig(
                    profileType = PrivacyProfileType.BALANCED,
                    isRandomized = true,
                    userAgent = ua.mobileUa,
                    desktopUserAgent = ua.desktopUa,
                    userAgentLabel = ua.label,
                    acceptLanguage = lang.acceptLanguage,
                    primaryLanguage = lang.primary,
                    languages = lang.list,
                    timezoneId = tz.id,
                    timezoneOffsetMinutes = tz.jsOffsetMinutes,
                    viewportWidth = vp.width,
                    viewportHeight = vp.height,
                    colorScheme = scheme,
                    doNotTrack = true,
                    globalPrivacyControl = true,
                    webRtcPolicy = WebRtcPolicy.RESTRICT_CANDIDATES,
                    blockThirdPartyCookies = true,
                    blockGeolocation = false,
                    hardwareConcurrency = hardwareConcurrencyPool.random(random),
                    deviceMemoryGb = deviceMemoryPool.random(random),
                    canvasNoiseEnabled = false,
                    canvasNoiseSeed = random.nextInt(1, 999_999),
                    javaScriptEnabled = true,
                    stripReferrer = true,
                )
            }
            PrivacyProfileType.STRICT -> {
                val ua = userAgentPresets.random(random)
                val lang = LanguagePreset("en-US,en;q=0.9", "en-US", listOf("en-US", "en"))
                val tz = if (random.nextBoolean()) {
                    TimezonePreset("UTC", 0)
                } else {
                    timezonePresets.random(random)
                }
                val vp = viewportPresets.random(random)
                val scheme = listOf(ColorSchemePref.LIGHT, ColorSchemePref.DARK).random(random)
                PrivacyConfig(
                    profileType = PrivacyProfileType.STRICT,
                    isRandomized = true,
                    userAgent = ua.mobileUa,
                    desktopUserAgent = ua.desktopUa,
                    userAgentLabel = ua.label,
                    acceptLanguage = lang.acceptLanguage,
                    primaryLanguage = lang.primary,
                    languages = lang.list,
                    timezoneId = tz.id,
                    timezoneOffsetMinutes = tz.jsOffsetMinutes,
                    viewportWidth = vp.width,
                    viewportHeight = vp.height,
                    colorScheme = scheme,
                    doNotTrack = true,
                    globalPrivacyControl = true,
                    webRtcPolicy = WebRtcPolicy.BLOCK_ALL,
                    blockThirdPartyCookies = true,
                    blockGeolocation = true,
                    hardwareConcurrency = 4,
                    deviceMemoryGb = 4,
                    canvasNoiseEnabled = true,
                    canvasNoiseSeed = random.nextInt(1, 999_999),
                    javaScriptEnabled = true,
                    stripReferrer = true,
                )
            }
            PrivacyProfileType.CUSTOM -> generateConfig(PrivacyProfileType.BALANCED, random).copy(
                profileType = PrivacyProfileType.CUSTOM,
            )
        }
    }

    /**
     * Builds HTTP headers attached to top-level page requests via WebView.loadUrl(url, headers).
     */
    fun buildRequestHeaders(config: PrivacyConfig): Map<String, String> {
        val headers = LinkedHashMap<String, String>()
        if (config.isRandomized && config.acceptLanguage.isNotBlank()) {
            headers["Accept-Language"] = config.acceptLanguage
        }
        if (config.doNotTrack) {
            headers["DNT"] = "1"
        }
        if (config.globalPrivacyControl) {
            headers["Sec-GPC"] = "1"
        }
        return headers
    }

    /**
     * Generates a self-contained document-start JavaScript hardening snippet implementing
     * browser-level privacy overrides safely without breaking normal page scripts.
     */
    fun buildPrivacyScript(config: PrivacyConfig, desktopMode: Boolean = false): String {
        if (!config.isRandomized && !config.doNotTrack && !config.globalPrivacyControl &&
            config.webRtcPolicy == WebRtcPolicy.DEFAULT && !config.blockGeolocation
        ) {
            return ""
        }

        val effectiveUa = if (desktopMode && config.desktopUserAgent.isNotBlank()) {
            config.desktopUserAgent
        } else {
            config.userAgent
        }
        val escapedUa = jsEscape(effectiveUa)
        val escapedLang = jsEscape(config.primaryLanguage)
        val langsJson = config.languages.joinToString(",") { "\"${jsEscape(it)}\"" }
        val escapedTz = jsEscape(config.timezoneId)
        val colorSchemeStr = when (config.colorScheme) {
            ColorSchemePref.LIGHT -> "light"
            ColorSchemePref.DARK -> "dark"
            ColorSchemePref.SYSTEM -> ""
        }

        return buildString {
            append("(function(){'use strict';")
            append("if(window.__stealthApplied)return;window.__stealthApplied=true;")
            append("const def=(obj,prop,val)=>{try{Object.defineProperty(obj,prop,{get:()=>val,enumerable:true,configurable:true});}catch(e){}};")

            if (effectiveUa.isNotBlank()) {
                append("def(navigator,'userAgent','$escapedUa');")
            }
            if (config.isRandomized && config.primaryLanguage.isNotBlank()) {
                append("def(navigator,'language','$escapedLang');")
                append("def(navigator,'languages',Object.freeze([$langsJson]));")
            }
            if (config.doNotTrack) {
                append("def(navigator,'doNotTrack','1');")
                append("def(window,'doNotTrack','1');")
            }
            if (config.globalPrivacyControl) {
                append("def(navigator,'globalPrivacyControl',true);")
            }
            if (config.hardwareConcurrency > 0) {
                append("def(navigator,'hardwareConcurrency',${config.hardwareConcurrency});")
            }
            if (config.deviceMemoryGb > 0) {
                append("def(navigator,'deviceMemory',${config.deviceMemoryGb});")
            }
            if (config.timezoneId.isNotBlank()) {
                append("try{const _origResolved=Intl.DateTimeFormat.prototype.resolvedOptions;")
                append("Intl.DateTimeFormat.prototype.resolvedOptions=function(){const r=_origResolved.apply(this,arguments);try{if(r&&typeof r==='object')r.timeZone='$escapedTz';}catch(e){}return r;};")
                append("Date.prototype.getTimezoneOffset=function(){return ${config.timezoneOffsetMinutes};};}catch(e){}")
            }
            if (config.viewportWidth > 0 && config.viewportHeight > 0 && !desktopMode) {
                append("try{def(window.screen,'width',${config.viewportWidth});def(window.screen,'height',${config.viewportHeight});")
                append("def(window.screen,'availWidth',${config.viewportWidth});def(window.screen,'availHeight',${config.viewportHeight});}catch(e){}")
            }
            if (colorSchemeStr.isNotEmpty()) {
                append("try{const _origMM=window.matchMedia.bind(window);")
                append("window.matchMedia=function(q){const m=_origMM(q);try{if(typeof q==='string'&&q.indexOf('prefers-color-scheme')!==-1){")
                append("const isDark=('$colorSchemeStr'==='dark');let matches=m.matches;")
                append("if(q.indexOf('dark')!==-1)matches=isDark;else if(q.indexOf('light')!==-1)matches=!isDark;else if(q.indexOf('no-preference')!==-1)matches=false;")
                append("const p=Object.create(Object.getPrototypeOf(m));")
                append("Object.defineProperties(p,{")
                append("media:{get:()=>q,enumerable:true,configurable:true},")
                append("matches:{get:()=>matches,enumerable:true,configurable:true},")
                append("onchange:{value:null,writable:true,enumerable:true,configurable:true},")
                append("addListener:{value:()=>{},configurable:true},")
                append("removeListener:{value:()=>{},configurable:true},")
                append("addEventListener:{value:()=>{},configurable:true},")
                append("removeEventListener:{value:()=>{},configurable:true},")
                append("dispatchEvent:{value:()=>false,configurable:true}")
                append("});return p;}}catch(e){}return m;};}catch(e){}")
            }
            when (config.webRtcPolicy) {
                WebRtcPolicy.BLOCK_ALL -> {
                    append("try{const blockRtc=function(){throw new DOMException('WebRTC disabled by Stealth Browser privacy policy','SecurityError');};")
                    append("def(window,'RTCPeerConnection',blockRtc);def(window,'webkitRTCPeerConnection',blockRtc);")
                    append("if(navigator.mediaDevices){def(navigator.mediaDevices,'getUserMedia',()=>Promise.reject(new DOMException('Blocked by privacy policy','NotAllowedError')));}}catch(e){}")
                }
                WebRtcPolicy.RESTRICT_CANDIDATES -> {
                    append("try{const _OrigPC=window.RTCPeerConnection||window.webkitRTCPeerConnection;")
                    append("if(_OrigPC){const PatchedPC=function(cfg,cons){const next=Object.assign({},cfg||{});next.iceServers=[];next.iceTransportPolicy='relay';return new _OrigPC(next,cons);};")
                    append("PatchedPC.prototype=_OrigPC.prototype;try{Object.setPrototypeOf(PatchedPC,_OrigPC);}catch(e){}")
                    append("def(window,'RTCPeerConnection',PatchedPC);def(window,'webkitRTCPeerConnection',PatchedPC);}}catch(e){}")
                }
                WebRtcPolicy.DEFAULT -> Unit
            }
            if (config.blockGeolocation) {
                append("try{if(navigator.geolocation){const deny=(s,e)=>{if(typeof e==='function')e({code:1,message:'Geolocation blocked by Stealth Browser',PERMISSION_DENIED:1});};")
                append("navigator.geolocation.getCurrentPosition=deny;navigator.geolocation.watchPosition=(s,e)=>{deny(s,e);return 0;};}}catch(e){}")
            }
            if (config.canvasNoiseEnabled && config.canvasNoiseSeed != 0) {
                append("try{const seed=${config.canvasNoiseSeed};const jitter=(x)=>((x^seed)&1);")
                append("const _origGetImageData=CanvasRenderingContext2D.prototype.getImageData;")
                append("CanvasRenderingContext2D.prototype.getImageData=function(x,y,w,h){const img=_origGetImageData.call(this,x,y,w,h);")
                append("try{const d=img&&img.data;if(d&&d.length){const step=Math.max(4,Math.floor(d.length/64)*4);")
                append("for(let i=0;i<d.length;i+=step){d[i]=Math.min(255,Math.max(0,d[i]+(jitter(i)?1:-1)));}}}catch(e){}return img;};}catch(e){}")
            }
            append("})();")
        }
    }

    private fun jsEscape(value: String): String {
        return value
            .replace("\\", "\\\\")
            .replace("'", "\\'")
            .replace("\"", "\\\"")
            .replace("\n", "")
            .replace("\r", "")
    }
}

package com.example.privacy

import com.example.data.model.ColorSchemePref
import com.example.data.model.PrivacyConfig
import com.example.data.model.PrivacyProfileType
import com.example.data.model.WebRtcPolicy
import org.json.JSONArray
import org.json.JSONObject

object PrivacyConfigSerializer {

    fun toJson(config: PrivacyConfig): String {
        return JSONObject().apply {
            put("profileType", config.profileType.name)
            put("isRandomized", config.isRandomized)
            put("userAgent", config.userAgent)
            put("desktopUserAgent", config.desktopUserAgent)
            put("userAgentLabel", config.userAgentLabel)
            put("acceptLanguage", config.acceptLanguage)
            put("primaryLanguage", config.primaryLanguage)
            put("languages", JSONArray(config.languages))
            put("timezoneId", config.timezoneId)
            put("timezoneOffsetMinutes", config.timezoneOffsetMinutes)
            put("viewportWidth", config.viewportWidth)
            put("viewportHeight", config.viewportHeight)
            put("colorScheme", config.colorScheme.name)
            put("doNotTrack", config.doNotTrack)
            put("globalPrivacyControl", config.globalPrivacyControl)
            put("webRtcPolicy", config.webRtcPolicy.name)
            put("blockThirdPartyCookies", config.blockThirdPartyCookies)
            put("blockGeolocation", config.blockGeolocation)
            put("hardwareConcurrency", config.hardwareConcurrency)
            put("deviceMemoryGb", config.deviceMemoryGb)
            put("canvasNoiseEnabled", config.canvasNoiseEnabled)
            put("canvasNoiseSeed", config.canvasNoiseSeed)
            put("javaScriptEnabled", config.javaScriptEnabled)
            put("stripReferrer", config.stripReferrer)
        }.toString()
    }

    fun fromJson(raw: String): PrivacyConfig {
        return runCatching {
            val obj = JSONObject(raw)
            val langArray = obj.optJSONArray("languages")
            val langs = buildList {
                if (langArray != null) {
                    for (i in 0 until langArray.length()) {
                        add(langArray.optString(i))
                    }
                }
            }.filter { it.isNotBlank() }.ifEmpty { listOf("en-US", "en") }

            PrivacyConfig(
                profileType = enumOrDefault(obj.optString("profileType"), PrivacyProfileType.NORMAL),
                isRandomized = obj.optBoolean("isRandomized", false),
                userAgent = obj.optString("userAgent", ""),
                desktopUserAgent = obj.optString("desktopUserAgent", ""),
                userAgentLabel = obj.optString("userAgentLabel", "Default System WebView"),
                acceptLanguage = obj.optString("acceptLanguage", "en-US,en;q=0.9"),
                primaryLanguage = obj.optString("primaryLanguage", "en-US"),
                languages = langs,
                timezoneId = obj.optString("timezoneId", ""),
                timezoneOffsetMinutes = obj.optInt("timezoneOffsetMinutes", 0),
                viewportWidth = obj.optInt("viewportWidth", 0),
                viewportHeight = obj.optInt("viewportHeight", 0),
                colorScheme = enumOrDefault(obj.optString("colorScheme"), ColorSchemePref.SYSTEM),
                doNotTrack = obj.optBoolean("doNotTrack", false),
                globalPrivacyControl = obj.optBoolean("globalPrivacyControl", false),
                webRtcPolicy = enumOrDefault(obj.optString("webRtcPolicy"), WebRtcPolicy.DEFAULT),
                blockThirdPartyCookies = obj.optBoolean("blockThirdPartyCookies", true),
                blockGeolocation = obj.optBoolean("blockGeolocation", false),
                hardwareConcurrency = obj.optInt("hardwareConcurrency", 0),
                deviceMemoryGb = obj.optInt("deviceMemoryGb", 0),
                canvasNoiseEnabled = obj.optBoolean("canvasNoiseEnabled", false),
                canvasNoiseSeed = obj.optInt("canvasNoiseSeed", 0),
                javaScriptEnabled = obj.optBoolean("javaScriptEnabled", true),
                stripReferrer = obj.optBoolean("stripReferrer", false),
            )
        }.getOrElse { PrivacyConfig() }
    }

    private inline fun <reified T : Enum<T>> enumOrDefault(value: String, default: T): T {
        return enumValues<T>().firstOrNull { it.name == value } ?: default
    }
}

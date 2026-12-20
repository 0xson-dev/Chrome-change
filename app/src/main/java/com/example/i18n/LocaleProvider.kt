package com.example.i18n

import android.content.Context
import android.content.res.Configuration
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import com.example.data.model.AppLanguage
import java.util.Locale

val LocalLocalizedContext = staticCompositionLocalOf<Context> {
    error("LocalLocalizedContext not provided")
}

/**
 * Wraps content with a localized Context for instant Vietnamese / English switching
 * using real Android resource folders (res/values/strings.xml & res/values-vi/strings.xml).
 */
@Composable
fun ProvideAppLanguage(language: AppLanguage, content: @Composable () -> Unit) {
    val baseContext = LocalContext.current
    val localizedContext = remember(baseContext, language) {
        val locale = Locale.forLanguageTag(language.tag)
        val config = Configuration(baseContext.resources.configuration)
        config.setLocale(locale)
        baseContext.createConfigurationContext(config)
    }
    CompositionLocalProvider(LocalLocalizedContext provides localizedContext) {
        content()
    }
}

@Composable
fun appString(resId: Int): String = LocalLocalizedContext.current.getString(resId)

@Composable
fun appString(resId: Int, vararg formatArgs: Any): String =
    LocalLocalizedContext.current.getString(resId, *formatArgs)

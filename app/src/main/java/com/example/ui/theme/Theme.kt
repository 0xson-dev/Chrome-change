package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

private val StealthDarkScheme = darkColorScheme(
    primary = StealthTeal,
    onPrimary = Color(0xFF042F2E),
    primaryContainer = StealthTealContainer,
    onPrimaryContainer = StealthOnTealContainer,
    secondary = StealthIndigo,
    onSecondary = Color(0xFF141738),
    secondaryContainer = StealthIndigoContainer,
    onSecondaryContainer = StealthOnIndigoContainer,
    tertiary = StealthAmber,
    onTertiary = Color(0xFF2B1B03),
    tertiaryContainer = StealthAmberContainer,
    onTertiaryContainer = Color(0xFFFDE68A),
    background = StealthObsidian,
    onBackground = StealthTextPrimaryDark,
    surface = StealthSurfaceDark,
    onSurface = StealthTextPrimaryDark,
    surfaceVariant = StealthSurfaceElevated,
    onSurfaceVariant = StealthTextSecondaryDark,
    surfaceContainerLowest = StealthObsidian,
    surfaceContainerLow = StealthSurfaceDark,
    surfaceContainer = StealthSurfaceElevated,
    surfaceContainerHigh = StealthSurfaceHigh,
    surfaceContainerHighest = Color(0xFF28374F),
    outline = StealthBorderDark,
    outlineVariant = Color(0xFF1C2738),
    error = StealthCoral,
    onError = Color(0xFF3E0A14),
    errorContainer = StealthCoralContainer,
    onErrorContainer = Color(0xFFFECDD3),
)

private val StealthIncognitoScheme = StealthDarkScheme.copy(
    primary = StealthIndigo,
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = StealthIndigoContainer,
    onPrimaryContainer = StealthOnIndigoContainer,
    background = IncognitoBg,
    surface = IncognitoBar,
    surfaceVariant = IncognitoPill,
    surfaceContainerLowest = IncognitoBg,
    surfaceContainerLow = IncognitoBar,
    surfaceContainer = IncognitoPill,
    surfaceContainerHigh = Color(0xFF2F2F52),
    outline = Color(0xFF3A3A66),
)

private val StealthLightScheme = lightColorScheme(
    primary = StealthTealLight,
    onPrimary = Color.White,
    primaryContainer = StealthTealContainerLight,
    onPrimaryContainer = StealthOnTealContainerLight,
    secondary = StealthIndigoLight,
    onSecondary = Color.White,
    secondaryContainer = StealthIndigoContainerLight,
    onSecondaryContainer = StealthOnIndigoContainerLight,
    tertiary = Color(0xFFB45309),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFEF3C7),
    onTertiaryContainer = Color(0xFF451A03),
    background = StealthPaper,
    onBackground = StealthTextPrimaryLight,
    surface = StealthSurfaceLight,
    onSurface = StealthTextPrimaryLight,
    surfaceVariant = StealthSurfaceSubtle,
    onSurfaceVariant = StealthTextSecondaryLight,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF8FAFC),
    surfaceContainer = StealthSurfaceSubtle,
    surfaceContainerHigh = StealthSurfaceVariantLight,
    surfaceContainerHighest = Color(0xFFCFDAE8),
    outline = StealthBorderLight,
    outlineVariant = Color(0xFFDDE6F0),
    error = Color(0xFFE11D48),
    onError = Color.White,
    errorContainer = Color(0xFFFFE4E6),
    onErrorContainer = Color(0xFF4C0519),
)

val StealthShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(26.dp),
)

@Composable
fun StealthBrowserTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    incognito: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colorScheme = when {
        incognito -> StealthIncognitoScheme
        darkTheme -> StealthDarkScheme
        else -> StealthLightScheme
    }
    val useLightBars = !darkTheme && !incognito

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = useLightBars
            controller.isAppearanceLightNavigationBars = useLightBars
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = StealthTypography,
        shapes = StealthShapes,
        content = content,
    )
}

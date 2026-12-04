package com.gai.assistant.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import com.gai.assistant.data.AppSettings
import com.gai.assistant.ui.components.LocalMotion
import com.gai.assistant.data.DesignStyle
import com.gai.assistant.data.ThemeMode
import kotlinx.coroutines.delay
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

// Brand palette taken from the Aurora logo (blue → violet → pink).
val BrandLight = lightColorScheme(
    primary = Color(0xFF4F5BD5),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE0E0FF),
    onPrimaryContainer = Color(0xFF0B1066),
    secondary = Color(0xFF7C4DDB),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFEDE4FF),
    onSecondaryContainer = Color(0xFF2B0A66),
    tertiary = Color(0xFFD03A7E),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFFD9E6),
    onTertiaryContainer = Color(0xFF3E001A),
    background = Color(0xFFF8F8FC),
    onBackground = Color(0xFF1A1B22),
    surface = Color(0xFFF8F8FC),
    onSurface = Color(0xFF1A1B22),
    surfaceVariant = Color(0xFFE3E1EC),
    onSurfaceVariant = Color(0xFF46464F),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF3F2FA),
    surfaceContainer = Color(0xFFEDECF4),
    surfaceContainerHigh = Color(0xFFE8E7EF),
    surfaceContainerHighest = Color(0xFFE2E1E9),
    outline = Color(0xFF777680),
    outlineVariant = Color(0xFFC7C5D0),
)

val BrandDark = darkColorScheme(
    primary = Color(0xFFBFC2FF),
    onPrimary = Color(0xFF1A2178),
    primaryContainer = Color(0xFF343DB9),
    onPrimaryContainer = Color(0xFFE0E0FF),
    secondary = Color(0xFFD2BCFF),
    onSecondary = Color(0xFF3F1A8A),
    secondaryContainer = Color(0xFF5733B0),
    onSecondaryContainer = Color(0xFFEDE4FF),
    tertiary = Color(0xFFFFB0CB),
    onTertiary = Color(0xFF5E1134),
    tertiaryContainer = Color(0xFF8E2A57),
    onTertiaryContainer = Color(0xFFFFD9E6),
    background = Color(0xFF0E0F17),
    onBackground = Color(0xFFE4E1EC),
    surface = Color(0xFF0E0F17),
    onSurface = Color(0xFFE4E1EC),
    surfaceVariant = Color(0xFF46464F),
    onSurfaceVariant = Color(0xFFC7C5D0),
    surfaceContainerLowest = Color(0xFF09090F),
    surfaceContainerLow = Color(0xFF16171F),
    surfaceContainer = Color(0xFF1B1B24),
    surfaceContainerHigh = Color(0xFF25252E),
    surfaceContainerHighest = Color(0xFF303039),
    outline = Color(0xFF91909A),
    outlineVariant = Color(0xFF46464F),
)

/** Time-based theme: dark from [DARK_FROM]:00 until [DARK_UNTIL]:00. */
object AutoTheme {
    const val DARK_FROM = 20
    const val DARK_UNTIL = 7
    fun isNight(hour: Int = LocalTime.now().hour) = hour >= DARK_FROM || hour < DARK_UNTIL
    fun label(hour: Int): String =
        LocalTime.of(hour, 0).format(DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT))
}

@Composable
private fun rememberAutoDark(enabled: Boolean): Boolean {
    var night by remember { mutableStateOf(AutoTheme.isNight()) }
    if (enabled) {
        LaunchedEffect(Unit) {
            while (true) {
                night = AutoTheme.isNight()
                delay(30_000)
            }
        }
    }
    return night
}

private fun ColorScheme.toOled() = copy(
    background = Color.Black,
    surface = Color.Black,
    surfaceDim = Color.Black,
    surfaceBright = Color(0xFF242424),
    surfaceContainerLowest = Color.Black,
    surfaceContainerLow = Color(0xFF0A0A0A),
    surfaceContainer = Color(0xFF111111),
    surfaceContainerHigh = Color(0xFF181818),
    surfaceContainerHighest = Color(0xFF202020),
    surfaceVariant = Color(0xFF1C1C1C),
)

/** Minimal: monochrome accents on the same neutrals. */
private fun ColorScheme.toMinimal() = copy(
    primary = onSurface,
    onPrimary = surface,
    primaryContainer = surfaceContainerHighest,
    onPrimaryContainer = onSurface,
    secondary = onSurfaceVariant,
    onSecondary = surface,
    secondaryContainer = surfaceContainerHigh,
    onSecondaryContainer = onSurface,
    tertiary = onSurfaceVariant,
    onTertiary = surface,
)

/** Brand scheme re-tinted with a single accent (used for the Windows accent color). */
fun accentScheme(accent: Color, dark: Boolean): ColorScheme {
    val base = if (dark) BrandDark else BrandLight
    return if (dark) base.copy(
        primary = lerp(accent, Color.White, 0.45f),
        onPrimary = lerp(accent, Color.Black, 0.75f),
        primaryContainer = lerp(accent, Color.Black, 0.45f),
        onPrimaryContainer = lerp(accent, Color.White, 0.85f),
    ) else base.copy(
        primary = accent,
        onPrimary = Color.White,
        primaryContainer = lerp(accent, Color.White, 0.82f),
        onPrimaryContainer = lerp(accent, Color.Black, 0.6f),
    )
}

/**
 * Theme shared by Android and desktop. [platformScheme] may return a dynamic scheme
 * (wallpaper colors on Android, accent color on Windows) or null for the brand palette.
 */
@Composable
fun GAiThemeCore(
    settings: AppSettings,
    platformScheme: (dark: Boolean) -> ColorScheme?,
    content: @Composable (dark: Boolean) -> Unit,
) {
    val autoDark = rememberAutoDark(settings.themeMode == ThemeMode.AUTO)
    val systemDark = isSystemInDarkTheme()
    val dark = when (settings.themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK, ThemeMode.OLED -> true
        ThemeMode.AUTO -> autoDark
    }
    val oled = settings.themeMode == ThemeMode.OLED ||
        (dark && settings.pureBlack && (settings.themeMode == ThemeMode.SYSTEM || settings.themeMode == ThemeMode.AUTO))

    var scheme = platformScheme(dark) ?: if (dark) BrandDark else BrandLight
    if (oled) scheme = scheme.toOled()
    val brand = listOf(scheme.primary, scheme.secondary, scheme.tertiary)
    if (settings.designStyle == DesignStyle.MINIMAL) scheme = scheme.toMinimal()

    val tokens = designTokens(settings.designStyle, dark, oled, brand)
    MaterialTheme(colorScheme = scheme) {
        // MaterialTheme does NOT set LocalContentColor, whose default is pure black. Any Text/Icon
        // without an explicit colour (title, chips, icons over the glass background or inside a
        // transparent Scaffold) would then render black-on-dark. Provide the theme colour here.
        CompositionLocalProvider(
            LocalDesign provides tokens,
            LocalContentColor provides scheme.onBackground,
            LocalMotion provides settings.motion,
        ) { content(dark) }
    }
}

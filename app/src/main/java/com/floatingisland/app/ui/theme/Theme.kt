package com.floatingisland.app.ui.theme

import android.os.Build
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import com.floatingisland.app.FloatingIslandApp
import com.floatingisland.app.data.AccentPalette
import com.floatingisland.app.data.IslandSettings
import com.floatingisland.app.i18n.AppLanguages
import com.floatingisland.app.i18n.LocalAppLanguage
import kotlinx.coroutines.flow.flowOf

/** Brand + island palette. Card-level colours live next to each card component. */
object IslandColors {
    val Capsule = Color(0xFF050609)
    /** Flat, pure-black background of compact pills (no gloss, sheen or reflection). */
    val CapsulePill = Color(0xFF000000)
    val CapsuleSoft = Color(0xFF0C0D12)
    val TextPrimary = Color(0xFFF7F8FA)
    val TextSecondary = Color(0xB8FFFFFF)
    val TextTertiary = Color(0x73FFFFFF)

    val Mint = Color(0xFFA9E8C6)
    val MintBright = Color(0xFFCBF8E0)
    val MintDeep = Color(0xFF56C596)
    val MintInk = Color(0xFF06251A)

    val Amber = Color(0xFFFFC26B)
    val AmberDeep = Color(0xFFFF9A45)
    val AmberInk = Color(0xFF2B1602)

    val Coral = Color(0xFFFF8E86)
    val Red = Color(0xFFFF5A66)
    val Blue = Color(0xFF8FC7FF)
    val Violet = Color(0xFFC7B8FF)
    val Pink = Color(0xFFFFB3D1)
    val Sky = Color(0xFF7FE3F0)

    val DockTop = Color(0xFF1B1B2B)
    val DockBottom = Color(0xFF0A0A14)
}

/**
 * Accent roles consumed by the custom dock controls (DockButton, GlassSwitch, ToggleChip). When Material
 * You dynamic color is active the values come from the dynamic scheme; otherwise from [paletteFor].
 */
data class IslandPalette(
    val primary: Color,
    val onPrimary: Color,
    val secondary: Color,
    val secondaryBase: Color,
    val onSecondary: Color,
    val tertiary: Color,
    val onTertiary: Color,
    val primaryContainer: Color,
    val secondaryContainer: Color,
    val tertiaryContainer: Color,
) {
    companion object {
        /** Exact original look: MintBright buttons on MintInk text + amber secondary. */
        val Default = IslandPalette(
            primary = IslandColors.MintBright,
            onPrimary = IslandColors.MintInk,
            secondary = Color(0xFFFFD38C),
            secondaryBase = IslandColors.Amber,
            onSecondary = IslandColors.AmberInk,
            tertiary = IslandColors.Violet,
            onTertiary = Color(0xFF20134A),
            primaryContainer = Color(0xFF1E3A2E),
            secondaryContainer = Color(0xFF3A2A16),
            tertiaryContainer = Color(0xFF2E2755),
        )
    }
}

fun paletteFor(accent: AccentPalette): IslandPalette = when (accent) {
    AccentPalette.Default -> IslandPalette.Default
    AccentPalette.Mint -> IslandPalette(
        primary = Color(0xFFA9E8C6), onPrimary = Color(0xFF06251A),
        secondary = Color(0xFF8FE8D0), secondaryBase = Color(0xFF56C596), onSecondary = Color(0xFF04241A),
        tertiary = Color(0xFFB8F0E0), onTertiary = Color(0xFF062A24),
        primaryContainer = Color(0xFF183A2C), secondaryContainer = Color(0xFF12352B), tertiaryContainer = Color(0xFF133B36),
    )
    AccentPalette.Amber -> IslandPalette(
        primary = Color(0xFFFFE0A6), onPrimary = Color(0xFF2B1602),
        secondary = Color(0xFFFFC26B), secondaryBase = Color(0xFFFF9A45), onSecondary = Color(0xFF2B1602),
        tertiary = Color(0xFFFFD1A1), onTertiary = Color(0xFF3A1E05),
        primaryContainer = Color(0xFF3A2A16), secondaryContainer = Color(0xFF3D2412), tertiaryContainer = Color(0xFF3E2C16),
    )
    AccentPalette.Sky -> IslandPalette(
        primary = Color(0xFFBFE4FF), onPrimary = Color(0xFF062033),
        secondary = Color(0xFF8FC7FF), secondaryBase = Color(0xFF5FA8FF), onSecondary = Color(0xFF061C2E),
        tertiary = Color(0xFF9FE8F0), onTertiary = Color(0xFF04252B),
        primaryContainer = Color(0xFF143247), secondaryContainer = Color(0xFF10293D), tertiaryContainer = Color(0xFF123238),
    )
    AccentPalette.Violet -> IslandPalette(
        primary = Color(0xFFD9CEFF), onPrimary = Color(0xFF20134A),
        secondary = Color(0xFFC7B8FF), secondaryBase = Color(0xFFA48BFF), onSecondary = Color(0xFF1D1245),
        tertiary = Color(0xFFFFB3D1), onTertiary = Color(0xFF3A0B22),
        primaryContainer = Color(0xFF2E2755), secondaryContainer = Color(0xFF2A2350), tertiaryContainer = Color(0xFF3C1E36),
    )
    AccentPalette.Coral -> IslandPalette(
        primary = Color(0xFFFFC1BC), onPrimary = Color(0xFF3A0B0B),
        secondary = Color(0xFFFF8E86), secondaryBase = Color(0xFFFF6B5E), onSecondary = Color(0xFF3A0B0B),
        tertiary = Color(0xFFFFD0B0), onTertiary = Color(0xFF3A1A05),
        primaryContainer = Color(0xFF43201F), secondaryContainer = Color(0xFF40201A), tertiaryContainer = Color(0xFF3F2A1A),
    )
}

val LocalIslandPalette = compositionLocalOf { IslandPalette.Default }
val LocalIslandSettings = compositionLocalOf { IslandSettings.DEFAULTS }

private fun buildDarkScheme(p: IslandPalette) = darkColorScheme(
    primary = p.primary,
    onPrimary = p.onPrimary,
    primaryContainer = p.primaryContainer,
    onPrimaryContainer = p.primary,
    secondary = p.secondaryBase,
    onSecondary = p.onSecondary,
    secondaryContainer = p.secondaryContainer,
    onSecondaryContainer = p.secondary,
    tertiary = p.tertiary,
    onTertiary = p.onTertiary,
    tertiaryContainer = p.tertiaryContainer,
    onTertiaryContainer = p.tertiary,
    background = Color(0xFF0A0912),
    onBackground = IslandColors.TextPrimary,
    surface = Color(0xFF101019),
    onSurface = IslandColors.TextPrimary,
    surfaceVariant = Color(0xFF1A1A28),
    onSurfaceVariant = Color(0xFFC3C4D4),
    outline = Color(0xFF8A8CA3),
    outlineVariant = Color(0xFF2B2C3E),
    error = Color(0xFFFF8A80),
    onError = Color(0xFF3A0000),
    surfaceContainer = Color(0xFF12131D),
    surfaceContainerHigh = Color(0xFF181A26),
    surfaceContainerHighest = Color(0xFF1E2030),
    surfaceContainerLow = Color(0xFF0E0F18),
    surfaceContainerLowest = Color(0xFF090A10),
)

private fun paletteFromScheme(scheme: androidx.compose.material3.ColorScheme): IslandPalette = IslandPalette(
    primary = scheme.primary,
    onPrimary = scheme.onPrimary,
    secondary = scheme.secondary,
    secondaryBase = scheme.secondary,
    onSecondary = scheme.onSecondary,
    tertiary = scheme.tertiary,
    onTertiary = scheme.onTertiary,
    primaryContainer = scheme.primaryContainer,
    secondaryContainer = scheme.secondaryContainer,
    tertiaryContainer = scheme.tertiaryContainer,
)

/**
 * Island palette for [settings] (Material You dynamic colour on Android 12+ when enabled, otherwise the
 * selected accent palette). Used by the full app theme and by the overlay stage, so ticks, accents and
 * entrance effects drawn over other apps always match the user's theme.
 */
@Composable
fun islandPaletteFor(settings: IslandSettings): IslandPalette {
    val context = LocalContext.current
    val dynamicAvailable = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    return if (settings.dynamicColor && dynamicAvailable) {
        paletteFromScheme(dynamicDarkColorScheme(context))
    } else {
        paletteFor(settings.accentPalette)
    }
}

@Composable
fun FloatingIslandTheme(content: @Composable () -> Unit) {
    val context = LocalContext.current
    val graph = remember(context) { (context.applicationContext as? FloatingIslandApp)?.graph }
    val observed by (graph?.settings ?: flowOf(IslandSettings.DEFAULTS)).collectAsState(
        initial = graph?.settings?.value ?: IslandSettings.DEFAULTS
    )
    val dynamicAvailable = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val useDynamic = observed.dynamicColor && dynamicAvailable
    val scheme = if (useDynamic) dynamicDarkColorScheme(context) else buildDarkScheme(paletteFor(observed.accentPalette))
    val palette = if (useDynamic) paletteFromScheme(scheme) else paletteFor(observed.accentPalette)
    val configuration = LocalConfiguration.current
    val language = AppLanguages.resolve(configuration.locales[0].language)
    CompositionLocalProvider(
        LocalIslandPalette provides palette,
        LocalIslandSettings provides observed,
        LocalAppLanguage provides language,
    ) {
        MaterialTheme(colorScheme = scheme, content = content)
    }
}

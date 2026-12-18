package dev.freeteaspoon.textmenucleaner.ui

import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import dev.freeteaspoon.textmenucleaner.data.AccentColor
import dev.freeteaspoon.textmenucleaner.data.AppPreferences
import dev.freeteaspoon.textmenucleaner.data.PaletteStyle
import dev.freeteaspoon.textmenucleaner.data.ThemeMode
import dev.freeteaspoon.textmenucleaner.data.normalizedInterfaceScale
import top.yukonga.miuix.kmp.basic.LocalPlainTextMotion
import top.yukonga.miuix.kmp.material.DefaultRuntimeShaderCache
import top.yukonga.miuix.kmp.material.LocalRuntimeShaderCache
import top.yukonga.miuix.kmp.theme.ColorSchemeMode
import top.yukonga.miuix.kmp.theme.Colors
import top.yukonga.miuix.kmp.theme.LocalContentColor
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.ThemeColorSpec
import top.yukonga.miuix.kmp.theme.ThemeController
import top.yukonga.miuix.kmp.theme.ThemePaletteStyle

val LocalBlurEnabled = staticCompositionLocalOf { true }
internal val LocalMotionBlurEnabled = compositionLocalOf { true }
val LocalPlatformDensity = staticCompositionLocalOf<Density?> { null }
val LocalDarkMode = staticCompositionLocalOf { false }

@Composable
fun TextMenuCleanerTheme(
    preferences: AppPreferences,
    content: @Composable () -> Unit,
) {
    val shaderCache = remember { DefaultRuntimeShaderCache() }
    val isDark = when (preferences.themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val mode = when {
        preferences.monetColors && preferences.themeMode == ThemeMode.SYSTEM -> ColorSchemeMode.MonetSystem
        preferences.monetColors && preferences.themeMode == ThemeMode.LIGHT -> ColorSchemeMode.MonetLight
        preferences.monetColors -> ColorSchemeMode.MonetDark
        preferences.themeMode == ThemeMode.LIGHT -> ColorSchemeMode.Light
        preferences.themeMode == ThemeMode.DARK -> ColorSchemeMode.Dark
        else -> ColorSchemeMode.System
    }
    val keyColor = when {
        !preferences.monetColors -> null
        preferences.accentColor == AccentColor.SYSTEM -> null
        else -> preferences.accentColor.seedColor
    }
    val controller = remember(mode, keyColor, preferences.paletteStyle) {
        ThemeController(
            colorSchemeMode = mode,
            keyColor = keyColor,
            colorSpec = ThemeColorSpec.Spec2025,
            paletteStyle = preferences.paletteStyle.miuix,
        )
    }
    val generatedColors = controller.currentColors()
    val targetColors = remember(generatedColors, preferences.monetColors, preferences.pureBlack, isDark) {
        if (preferences.monetColors && preferences.pureBlack && isDark) {
            generatedColors.copy(surface = Color.Black)
        } else {
            generatedColors
        }
    }
    val interfaceScale by animateFloatAsState(
        targetValue = normalizedInterfaceScale(preferences.interfaceScale),
        animationSpec = tween(150),
        label = "Interface scale",
    )

    AnimatedPaletteTheme(controller = controller, colors = targetColors) {
        val platformDensity = LocalDensity.current
        val scaledDensity = remember(platformDensity, interfaceScale) {
            Density(
                density = platformDensity.density * interfaceScale,
                fontScale = platformDensity.fontScale,
            )
        }
        CompositionLocalProvider(
            LocalRuntimeShaderCache provides shaderCache,
            LocalBlurEnabled provides preferences.blurEffects,
            LocalMotionBlurEnabled provides preferences.blurEffects,
            LocalDarkMode provides isDark,
            LocalPlatformDensity provides platformDensity,
            LocalDensity provides scaledDensity,
            LocalContentColor provides MiuixTheme.colorScheme.onSurface,
            LocalPlainTextMotion provides { text, modifier, textAlign, render ->
                PreferenceTextMotion(text, modifier, textAlign, render)
            },
            content = content,
        )
    }
}

@Composable
private fun AnimatedPaletteTheme(
    controller: ThemeController,
    colors: Colors,
    content: @Composable () -> Unit,
) {
    var displayColors by remember { mutableStateOf(colors) }
    LaunchedEffect(colors) {
        val from = displayColors
        if (from !== colors) {
            animate(0f, 1f, animationSpec = tween(180)) { fraction, _ ->
                displayColors = interpolatePalette(from, colors, fraction)
            }
            displayColors = colors
        }
    }
    MiuixTheme(controller = controller) {
        MiuixTheme(colors = displayColors, content = content)
    }
}

private fun interpolatePalette(from: Colors, to: Colors, fraction: Float): Colors = to.copy(
    primary = lerp(from.primary, to.primary, fraction),
    onPrimary = lerp(from.onPrimary, to.onPrimary, fraction),
    primaryVariant = lerp(from.primaryVariant, to.primaryVariant, fraction),
    onPrimaryVariant = lerp(from.onPrimaryVariant, to.onPrimaryVariant, fraction),
    error = lerp(from.error, to.error, fraction),
    onError = lerp(from.onError, to.onError, fraction),
    errorContainer = lerp(from.errorContainer, to.errorContainer, fraction),
    onErrorContainer = lerp(from.onErrorContainer, to.onErrorContainer, fraction),
    disabledPrimary = lerp(from.disabledPrimary, to.disabledPrimary, fraction),
    disabledOnPrimary = lerp(from.disabledOnPrimary, to.disabledOnPrimary, fraction),
    disabledPrimaryButton = lerp(from.disabledPrimaryButton, to.disabledPrimaryButton, fraction),
    disabledOnPrimaryButton = lerp(from.disabledOnPrimaryButton, to.disabledOnPrimaryButton, fraction),
    disabledPrimarySlider = lerp(from.disabledPrimarySlider, to.disabledPrimarySlider, fraction),
    primaryContainer = lerp(from.primaryContainer, to.primaryContainer, fraction),
    onPrimaryContainer = lerp(from.onPrimaryContainer, to.onPrimaryContainer, fraction),
    secondary = lerp(from.secondary, to.secondary, fraction),
    onSecondary = lerp(from.onSecondary, to.onSecondary, fraction),
    secondaryVariant = lerp(from.secondaryVariant, to.secondaryVariant, fraction),
    onSecondaryVariant = lerp(from.onSecondaryVariant, to.onSecondaryVariant, fraction),
    disabledSecondary = lerp(from.disabledSecondary, to.disabledSecondary, fraction),
    disabledOnSecondary = lerp(from.disabledOnSecondary, to.disabledOnSecondary, fraction),
    disabledSecondaryVariant = lerp(from.disabledSecondaryVariant, to.disabledSecondaryVariant, fraction),
    disabledOnSecondaryVariant = lerp(from.disabledOnSecondaryVariant, to.disabledOnSecondaryVariant, fraction),
    secondaryContainer = lerp(from.secondaryContainer, to.secondaryContainer, fraction),
    onSecondaryContainer = lerp(from.onSecondaryContainer, to.onSecondaryContainer, fraction),
    secondaryContainerVariant = lerp(from.secondaryContainerVariant, to.secondaryContainerVariant, fraction),
    onSecondaryContainerVariant = lerp(from.onSecondaryContainerVariant, to.onSecondaryContainerVariant, fraction),
    tertiaryContainer = lerp(from.tertiaryContainer, to.tertiaryContainer, fraction),
    onTertiaryContainer = lerp(from.onTertiaryContainer, to.onTertiaryContainer, fraction),
    tertiaryContainerVariant = lerp(from.tertiaryContainerVariant, to.tertiaryContainerVariant, fraction),
    background = lerp(from.background, to.background, fraction),
    onBackground = lerp(from.onBackground, to.onBackground, fraction),
    onBackgroundVariant = lerp(from.onBackgroundVariant, to.onBackgroundVariant, fraction),
    surface = lerp(from.surface, to.surface, fraction),
    onSurface = lerp(from.onSurface, to.onSurface, fraction),
    surfaceVariant = lerp(from.surfaceVariant, to.surfaceVariant, fraction),
    onSurfaceSecondary = lerp(from.onSurfaceSecondary, to.onSurfaceSecondary, fraction),
    onSurfaceVariantSummary = lerp(from.onSurfaceVariantSummary, to.onSurfaceVariantSummary, fraction),
    onSurfaceVariantActions = lerp(from.onSurfaceVariantActions, to.onSurfaceVariantActions, fraction),
    disabledOnSurface = lerp(from.disabledOnSurface, to.disabledOnSurface, fraction),
    surfaceContainer = lerp(from.surfaceContainer, to.surfaceContainer, fraction),
    onSurfaceContainer = lerp(from.onSurfaceContainer, to.onSurfaceContainer, fraction),
    onSurfaceContainerVariant = lerp(from.onSurfaceContainerVariant, to.onSurfaceContainerVariant, fraction),
    surfaceContainerHigh = lerp(from.surfaceContainerHigh, to.surfaceContainerHigh, fraction),
    onSurfaceContainerHigh = lerp(from.onSurfaceContainerHigh, to.onSurfaceContainerHigh, fraction),
    surfaceContainerHighest = lerp(from.surfaceContainerHighest, to.surfaceContainerHighest, fraction),
    onSurfaceContainerHighest = lerp(from.onSurfaceContainerHighest, to.onSurfaceContainerHighest, fraction),
    outline = lerp(from.outline, to.outline, fraction),
    dividerLine = lerp(from.dividerLine, to.dividerLine, fraction),
    windowDimming = lerp(from.windowDimming, to.windowDimming, fraction),
    sliderKeyPoint = lerp(from.sliderKeyPoint, to.sliderKeyPoint, fraction),
    sliderKeyPointForeground = lerp(from.sliderKeyPointForeground, to.sliderKeyPointForeground, fraction),
    sliderBackground = lerp(from.sliderBackground, to.sliderBackground, fraction),
)

private val AccentColor.seedColor: Color?
    get() = when (this) {
        AccentColor.SYSTEM -> null
        AccentColor.BLUE -> Color(0xFF3482FF)
        AccentColor.PURPLE -> Color(0xFF6750A4)
        AccentColor.PINK -> Color(0xFFB0006D)
        AccentColor.RED -> Color(0xFFBA1A1A)
        AccentColor.ORANGE -> Color(0xFFB65D00)
        AccentColor.YELLOW -> Color(0xFF7D5700)
        AccentColor.GREEN -> Color(0xFF006D3B)
        AccentColor.TEAL -> Color(0xFF006A6A)
    }

private val PaletteStyle.miuix: ThemePaletteStyle
    get() = when (this) {
        PaletteStyle.TONAL_SPOT -> ThemePaletteStyle.TonalSpot
        PaletteStyle.NEUTRAL -> ThemePaletteStyle.Neutral
        PaletteStyle.VIBRANT -> ThemePaletteStyle.Vibrant
        PaletteStyle.EXPRESSIVE -> ThemePaletteStyle.Expressive
        PaletteStyle.RAINBOW -> ThemePaletteStyle.Rainbow
        PaletteStyle.FRUIT_SALAD -> ThemePaletteStyle.FruitSalad
        PaletteStyle.MONOCHROME -> ThemePaletteStyle.Monochrome
        PaletteStyle.FIDELITY -> ThemePaletteStyle.Fidelity
        PaletteStyle.CONTENT -> ThemePaletteStyle.Content
    }

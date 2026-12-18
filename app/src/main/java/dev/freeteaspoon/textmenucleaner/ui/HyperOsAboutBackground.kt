package dev.freeteaspoon.textmenucleaner.ui

import android.os.Build
import android.provider.Settings
import androidx.annotation.RequiresApi
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LifecycleStartEffect
import dev.freeteaspoon.textmenucleaner.ui.hyperos.BgEffectConfig
import dev.freeteaspoon.textmenucleaner.ui.hyperos.BgEffectPainter
import dev.freeteaspoon.textmenucleaner.ui.hyperos.DeviceType
import dev.freeteaspoon.textmenucleaner.ui.hyperos.bgEffectDraw
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import top.yukonga.miuix.kmp.material.LocalRuntimeShaderCache
import top.yukonga.miuix.kmp.material.isRenderEffectSupported
import top.yukonga.miuix.kmp.material.isRuntimeShaderSupported
import top.yukonga.miuix.kmp.theme.MiuixTheme
import kotlin.math.floor

@Composable
fun HyperOsAboutBackground(
    modifier: Modifier = Modifier,
    backdropModifier: Modifier = Modifier,
    dynamicBackground: Boolean = true,
    alpha: () -> Float = { 1f },
    content: @Composable BoxScope.() -> Unit,
) {
    val shadersSupported = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        isRuntimeShaderSupported() &&
        isRenderEffectSupported()
    if (!shadersSupported) {
        Box(modifier = modifier, content = content)
        return
    }
    Box(modifier = modifier) {
        Os3ShaderBackground(
            dynamicBackground = dynamicBackground,
            backdropModifier = backdropModifier,
            alpha = alpha,
        )
        content()
    }
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
@Composable
private fun Os3ShaderBackground(
    dynamicBackground: Boolean,
    backdropModifier: Modifier,
    alpha: () -> Float,
) {
    val context = LocalContext.current
    var started by remember { mutableStateOf(true) }
    LifecycleStartEffect(Unit) {
        started = true
        onStopOrDispose { started = false }
    }
    val animationsEnabled = remember(context, started) {
        runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f,
            ) > 0f
        }.getOrDefault(true)
    }
    val currentAlpha by rememberUpdatedState(alpha)
    val visible by remember { derivedStateOf { currentAlpha() > 0f } }
    val playing = dynamicBackground && started && animationsEnabled && visible

    val isDark = LocalDarkMode.current
    val surface = MiuixTheme.colorScheme.surface
    val shaderCache = LocalRuntimeShaderCache.current
    val painter = remember(shaderCache) { BgEffectPainter(shaderCache = shaderCache, isOs3 = true) }
    val preset = remember(isDark) {
        BgEffectConfig.get(DeviceType.PHONE, isDark = isDark, isOs3 = true)
    }
    val colorStage = remember { Animatable(0f) }

    LaunchedEffect(playing, preset) {
        if (!playing) return@LaunchedEffect
        var targetStage = floor(colorStage.value) + 1f
        while (isActive) {
            delay((preset.colorInterpPeriod * 500).toLong())
            colorStage.animateTo(
                targetValue = targetStage,
                animationSpec = spring(dampingRatio = 0.9f, stiffness = 35f),
            )
            targetStage += 1f
        }
    }

    Spacer(
        modifier = Modifier
            .fillMaxSize()
            .then(backdropModifier)
            .bgEffectDraw(
                painter = painter,
                preset = preset,
                deviceType = DeviceType.PHONE,
                isDarkTheme = isDark,
                surface = surface,
                effectBackground = dynamicBackground,
                isFullSize = true,
                playing = playing,
                colorStage = { colorStage.value },
                alpha = alpha,
            ),
    )
}

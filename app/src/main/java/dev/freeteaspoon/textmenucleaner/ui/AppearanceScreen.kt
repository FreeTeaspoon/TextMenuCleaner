package dev.freeteaspoon.textmenucleaner.ui

import android.os.Build
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.maxLengthReject
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import dev.freeteaspoon.textmenucleaner.R
import dev.freeteaspoon.textmenucleaner.data.AccentColor
import dev.freeteaspoon.textmenucleaner.data.AppPreferences
import dev.freeteaspoon.textmenucleaner.data.MAX_INTERFACE_SCALE
import dev.freeteaspoon.textmenucleaner.data.MIN_INTERFACE_SCALE
import dev.freeteaspoon.textmenucleaner.data.PaletteStyle
import dev.freeteaspoon.textmenucleaner.data.PreferencesRepository
import dev.freeteaspoon.textmenucleaner.data.ThemeMode
import dev.freeteaspoon.textmenucleaner.data.normalizedInterfaceScale
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Slider
import top.yukonga.miuix.kmp.basic.SliderDefaults
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.glass.GlassDialogButtonRole
import top.yukonga.miuix.kmp.glass.GlassTextField
import top.yukonga.miuix.kmp.material.isRenderEffectSupported
import top.yukonga.miuix.kmp.material.isRuntimeShaderSupported
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.preference.SwitchPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme
import kotlin.math.roundToInt

@Composable
fun AppearanceScreen(
    preferences: AppPreferences,
    repository: PreferencesRepository,
    onBack: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val themeItems = listOf(
        stringResource(R.string.follow_system),
        stringResource(R.string.light),
        stringResource(R.string.dark),
    )
    val paletteItems = listOf(
        stringResource(R.string.tonal_spot),
        stringResource(R.string.neutral),
        stringResource(R.string.vibrant),
        stringResource(R.string.expressive),
        stringResource(R.string.rainbow),
        stringResource(R.string.fruit_salad),
        stringResource(R.string.monochrome),
        stringResource(R.string.fidelity),
        stringResource(R.string.content),
    )
    val accentItems = listOf(
        stringResource(R.string.system_color),
        stringResource(R.string.blue),
        stringResource(R.string.purple),
        stringResource(R.string.pink),
        stringResource(R.string.red),
        stringResource(R.string.orange),
        stringResource(R.string.yellow),
        stringResource(R.string.green),
        stringResource(R.string.teal),
    )
    val blurSupported = isRuntimeShaderSupported() && isRenderEffectSupported()
    val predictiveBackSupported = Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE
    var densityDraft by rememberSaveable {
        mutableFloatStateOf(normalizedInterfaceScale(preferences.interfaceScale) * 100f)
    }
    var showDensityDialog by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(preferences.interfaceScale) {
        densityDraft = normalizedInterfaceScale(preferences.interfaceScale) * 100f
    }

    fun updateDensity(percent: Float) {
        val normalized = normalizedInterfaceScale(percent.roundToInt() / 100f)
        densityDraft = normalized * 100f
        scope.launch { repository.setInterfaceScale(normalized) }
    }

    DetailScaffold(
        title = stringResource(R.string.appearance_and_theme),
        onBack = onBack,
        startsWithHeading = true,
        fullWidth = true,
    ) {
        sectionTitle(R.string.color_and_theme, "theme")
        item(key = "theme-group") {
            GroupCard {
                Os4DropdownPreference(
                    title = stringResource(R.string.theme_mode),
                    items = themeItems,
                    selectedIndex = preferences.themeMode.ordinal,
                    onSelectedIndexChange = {
                        scope.launch { repository.setThemeMode(ThemeMode.entries[it]) }
                    },
                )
                SwitchPreference(
                    checked = preferences.monetColors,
                    onCheckedChange = { scope.launch { repository.setMonetColors(it) } },
                    title = stringResource(R.string.monet_colors),
                    summary = stringResource(R.string.monet_summary),
                )
                PreferenceReveal(visible = preferences.monetColors, blur = true) {
                    Os4DropdownPreference(
                        title = stringResource(R.string.palette_style),
                        items = paletteItems,
                        selectedIndex = preferences.paletteStyle.ordinal,
                        onSelectedIndexChange = {
                            scope.launch {
                                repository.setPaletteStyle(PaletteStyle.entries[it])
                            }
                        },
                    )
                    Os4DropdownPreference(
                        title = stringResource(R.string.accent_color),
                        items = accentItems,
                        selectedIndex = preferences.accentColor.ordinal,
                        onSelectedIndexChange = {
                            scope.launch {
                                repository.setAccentColor(AccentColor.entries[it])
                            }
                        },
                    )
                    SwitchPreference(
                        checked = preferences.pureBlack,
                        onCheckedChange = { scope.launch { repository.setPureBlack(it) } },
                        title = stringResource(R.string.pure_black_background),
                        summary = stringResource(R.string.pure_black_summary),
                    )
                }
            }
        }

        sectionTitle(R.string.interface_and_effects, "effects")
        item(key = "effects-group") {
            GroupCard {
                SwitchPreference(
                    checked = preferences.blurEffects && blurSupported,
                    onCheckedChange = { scope.launch { repository.setBlurEffects(it) } },
                    title = stringResource(R.string.blur_effects),
                    summary = stringResource(R.string.blur_summary),
                    enabled = blurSupported,
                )
                if (predictiveBackSupported) {
                    SwitchPreference(
                        checked = preferences.predictiveBack,
                        onCheckedChange = { enabled ->
                            scope.launch { repository.setPredictiveBack(enabled) }
                        },
                        title = stringResource(R.string.predictive_back),
                        summary = stringResource(R.string.predictive_back_summary),
                    )
                }
                ArrowPreference(
                    title = stringResource(R.string.interface_scale),
                    summary = stringResource(R.string.interface_scale_summary),
                    endActions = {
                        WithoutTextMotion {
                            Text(
                                text = "${densityDraft.roundToInt()}%",
                                fontSize = MiuixTheme.textStyles.body2.fontSize,
                                color = MiuixTheme.colorScheme.onSurfaceVariantActions,
                            )
                        }
                    },
                    bottomAction = {
                        Slider(
                            value = densityDraft.coerceIn(
                                MIN_INTERFACE_SCALE * 100f,
                                MAX_INTERFACE_SCALE * 100f,
                            ),
                            onValueChange = { densityDraft = it },
                            modifier = Modifier.fillMaxWidth(),
                            valueRange =
                                (MIN_INTERFACE_SCALE * 100f)..(MAX_INTERFACE_SCALE * 100f),
                            onValueChangeFinished = { updateDensity(densityDraft) },
                            showKeyPoints = true,
                            keyPoints = listOf(80f, 90f, 100f, 110f),
                            magnetThreshold = 0.01f,
                            hapticEffect = SliderDefaults.SliderHapticEffect.Step,
                        )
                    },
                    onClick = { showDensityDialog = true },
                    holdDownState = showDensityDialog,
                )
            }
        }
    }

    InterfaceScaleDialog(
        show = showDensityDialog,
        initialPercent = densityDraft.roundToInt(),
        onDismiss = { showDensityDialog = false },
        onConfirm = { percent ->
            updateDensity(percent.toFloat())
            showDensityDialog = false
        },
    )
}

@Composable
private fun InterfaceScaleDialog(
    show: Boolean,
    initialPercent: Int,
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit,
) {
    val invalidErrorText = stringResource(R.string.interface_scale_invalid)
    Os4Dialog(
        show = show,
        title = stringResource(R.string.interface_scale),
        summary = stringResource(R.string.interface_scale_summary),
        onDismissRequest = onDismiss,
    ) {
        val state = rememberTextFieldState(initialText = initialPercent.toString())
        var submitted by remember { mutableStateOf(false) }
        val focusRequester = remember { FocusRequester() }
        val keyboard = LocalSoftwareKeyboardController.current
        val haptic = LocalHapticFeedback.current

        LaunchedEffect(show, initialPercent) {
            if (show) {
                submitted = false
                state.setTextAndPlaceCursorAtEnd(initialPercent.toString())
                focusRequester.requestFocus()
                keyboard?.show()
            }
        }

        val text = state.text.toString()
        val parsed = text.toIntOrNull()
        val minPercent = (MIN_INTERFACE_SCALE * 100f).roundToInt()
        val maxPercent = (MAX_INTERFACE_SCALE * 100f).roundToInt()
        val validationError = when {
            text.isEmpty() -> null
            parsed == null || parsed !in minPercent..maxPercent -> invalidErrorText
            else -> null
        }
        val canConfirm = show && !submitted && parsed != null && parsed in minPercent..maxPercent

        fun submit() {
            val value = parsed ?: return
            if (!canConfirm) return
            submitted = true
            onConfirm(value)
        }

        GlassTextField(
            state = state,
            inputTransformation = DensityDigitsOnlyTransformation.maxLengthReject(3),
            modifier = Modifier
                .fillMaxWidth()
                .focusRequester(focusRequester),
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Number,
                imeAction = ImeAction.Done,
            ),
            onKeyboardAction = {
                if (canConfirm) {
                    haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                    submit()
                }
            },
            lineLimits = TextFieldLineLimits.SingleLine,
            trailingIcon = {
                Text(
                    text = "%",
                    modifier = Modifier.padding(horizontal = 16.dp),
                    color = MiuixTheme.colorScheme.onSurfaceVariantActions,
                )
            },
        )
        MutationContent(validationError, contentKey = { it != null }) { message ->
            if (message != null) {
                WithoutTextMotion {
                    Text(
                        text = message,
                        style = MiuixTheme.textStyles.footnote1,
                        color = MiuixTheme.colorScheme.error,
                        modifier = Modifier
                            .padding(top = 8.dp)
                            .semantics {
                                error(message)
                                liveRegion = LiveRegionMode.Polite
                            },
                    )
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Os4DialogButton(
                text = stringResource(R.string.cancel),
                onClick = onDismiss,
                active = show && !submitted,
                modifier = Modifier.weight(1f),
                role = GlassDialogButtonRole.Normal,
            )
            Os4DialogButton(
                text = stringResource(R.string.confirm),
                onClick = ::submit,
                enabled = canConfirm,
                active = canConfirm,
                modifier = Modifier.weight(1f),
                role = GlassDialogButtonRole.Primary,
            )
        }
    }
}

private val DensityDigitsOnlyTransformation = InputTransformation {
    if (!asCharSequence().all { it.isDigit() }) revertAllChanges()
}

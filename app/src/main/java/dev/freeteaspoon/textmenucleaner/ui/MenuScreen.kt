package dev.freeteaspoon.textmenucleaner.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.LifecycleResumeEffect
import dev.freeteaspoon.textmenucleaner.R
import dev.freeteaspoon.textmenucleaner.data.MenuActionId
import dev.freeteaspoon.textmenucleaner.data.ModulePresence
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.preference.SwitchPreference

@Composable
fun MenuScreen(
    state: MenuUiState,
    onRefresh: (Boolean) -> Unit,
    onToggle: (MenuActionId, Boolean) -> Unit,
    onAppearance: () -> Unit,
    onAbout: () -> Unit,
) {
    LifecycleResumeEffect(Unit) {
        onRefresh(false)
        onPauseOrDispose {}
    }

    // Never dim switches while an apply write runs; only disable when root/module is unavailable.
    val controlsEnabled = state.loaded &&
        state.status.hasRoot &&
        state.status.presence == ModulePresence.PRESENT

    DetailScaffold(
        title = stringResource(R.string.app_name),
        startsWithHeading = false,
        isRefreshing = state.loaded && state.refreshing,
        refreshEnabled = state.loaded,
        onRefresh = { onRefresh(true) },
    ) {
        item(key = "module-status") {
            ModuleStatusCard(state = state)
        }
        sectionTitle(R.string.section_actions, "actions")
        item(key = "actions") {
            GroupCard {
                MenuActionId.entries.forEach { id ->
                    SwitchPreference(
                        checked = state.status.selection.isHidden(id),
                        onCheckedChange = { onToggle(id, it) },
                        title = stringResource(id.titleRes()),
                        summary = stringResource(id.summaryRes()),
                        enabled = controlsEnabled,
                    )
                }
            }
        }
        sectionTitle(R.string.section_app, "app")
        item(key = "app") {
            GroupCard {
                ArrowPreference(
                    title = stringResource(R.string.appearance_and_theme),
                    summary = stringResource(R.string.appearance_summary),
                    onClick = onAppearance,
                )
                ArrowPreference(
                    title = stringResource(R.string.about),
                    summary = stringResource(R.string.about_summary),
                    onClick = onAbout,
                )
            }
        }
    }
}

private fun MenuActionId.titleRes(): Int = when (this) {
    MenuActionId.SEARCH -> R.string.action_search
    MenuActionId.TRANSLATE -> R.string.action_translate
    MenuActionId.ASK -> R.string.action_ask
    MenuActionId.AI_REWRITE -> R.string.action_ai_rewrite
    MenuActionId.PHRASES -> R.string.action_phrases
}

private fun MenuActionId.summaryRes(): Int = when (this) {
    MenuActionId.SEARCH -> R.string.action_search_summary
    MenuActionId.TRANSLATE -> R.string.action_translate_summary
    MenuActionId.ASK -> R.string.action_ask_summary
    MenuActionId.AI_REWRITE -> R.string.action_ai_rewrite_summary
    MenuActionId.PHRASES -> R.string.action_phrases_summary
}

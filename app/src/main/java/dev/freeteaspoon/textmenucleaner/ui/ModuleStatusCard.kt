package dev.freeteaspoon.textmenucleaner.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.freeteaspoon.textmenucleaner.R
import dev.freeteaspoon.textmenucleaner.data.MenuActionId
import dev.freeteaspoon.textmenucleaner.data.ModuleApplyState
import dev.freeteaspoon.textmenucleaner.data.ModulePresence
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.PressFeedbackType

enum class ModuleCardStatus {
    CHECKING,
    ACTIVE,
    FEATURES_OFF,
    PENDING,
    SAVE_FAILED,
    INACTIVE,
    NO_ROOT,
    MODULE_MISSING,
    UNKNOWN,
}

fun deriveModuleCardStatus(state: MenuUiState): ModuleCardStatus = when {
    !state.loaded && state.refreshing -> ModuleCardStatus.CHECKING
    !state.status.hasRoot -> ModuleCardStatus.NO_ROOT
    state.status.presence != ModulePresence.PRESENT -> ModuleCardStatus.MODULE_MISSING
    state.applying -> ModuleCardStatus.PENDING
    state.saveFailed -> ModuleCardStatus.SAVE_FAILED
    state.status.applyState == ModuleApplyState.SKIPPED -> ModuleCardStatus.INACTIVE
    state.status.applyState == ModuleApplyState.ACTIVE && state.status.selection.hiddenCount() == 0 ->
        ModuleCardStatus.FEATURES_OFF
    state.status.applyState == ModuleApplyState.ACTIVE -> ModuleCardStatus.ACTIVE
    else -> ModuleCardStatus.UNKNOWN
}

/** InstallerX Home status-card geometry paired with CC Declutter status artwork and Tilt feedback. */
@Composable
fun ModuleStatusCard(
    state: MenuUiState,
    modifier: Modifier = Modifier,
) {
    val cardStatus = deriveModuleCardStatus(state)
    val dark = LocalDarkMode.current
    val totalActions = MenuActionId.entries.size
    val hiddenCount = state.status.selection.hiddenCount()

    val title = stringResource(
        when (cardStatus) {
            ModuleCardStatus.CHECKING -> R.string.module_status_checking
            ModuleCardStatus.ACTIVE -> R.string.module_status_active
            ModuleCardStatus.FEATURES_OFF -> R.string.module_status_features_off
            ModuleCardStatus.PENDING -> R.string.module_status_pending
            ModuleCardStatus.SAVE_FAILED -> R.string.module_status_save_failed
            ModuleCardStatus.INACTIVE -> R.string.module_status_inactive
            ModuleCardStatus.NO_ROOT -> R.string.module_status_no_root
            ModuleCardStatus.MODULE_MISSING -> R.string.module_status_missing
            ModuleCardStatus.UNKNOWN -> R.string.module_status_unknown
        },
    )

    val summary = when (cardStatus) {
        ModuleCardStatus.CHECKING -> stringResource(R.string.module_status_checking_summary)
        ModuleCardStatus.ACTIVE, ModuleCardStatus.FEATURES_OFF ->
            stringResource(R.string.module_status_applied_summary)
        ModuleCardStatus.PENDING -> stringResource(R.string.module_status_pending_summary)
        ModuleCardStatus.SAVE_FAILED -> stringResource(R.string.module_status_save_failed_summary)
        ModuleCardStatus.INACTIVE -> {
            val reason = state.status.detail.removePrefix("SKIPPED:").trim()
            reason.ifBlank { stringResource(R.string.module_status_inactive_summary) }
        }
        ModuleCardStatus.NO_ROOT -> stringResource(R.string.module_status_no_root_summary)
        ModuleCardStatus.MODULE_MISSING -> stringResource(R.string.module_status_missing_summary)
        ModuleCardStatus.UNKNOWN -> stringResource(R.string.module_status_unknown_summary)
    }

    val details = when (cardStatus) {
        ModuleCardStatus.CHECKING -> stringResource(R.string.status_no_report)
        ModuleCardStatus.NO_ROOT -> stringResource(R.string.status_no_root_detail)
        ModuleCardStatus.MODULE_MISSING -> stringResource(R.string.status_missing_detail)
        ModuleCardStatus.UNKNOWN -> stringResource(R.string.status_no_report)
        ModuleCardStatus.SAVE_FAILED -> state.lastError.ifBlank {
            stringResource(R.string.status_hidden_count, hiddenCount, totalActions)
        }
        else -> stringResource(R.string.status_hidden_count, hiddenCount, totalActions)
    }

    val background = when (cardStatus) {
        ModuleCardStatus.ACTIVE -> if (dark) Color(0xFF1A3825) else Color(0xFFDFFAE4)
        ModuleCardStatus.SAVE_FAILED,
        ModuleCardStatus.INACTIVE,
        ModuleCardStatus.NO_ROOT,
        ModuleCardStatus.MODULE_MISSING,
        -> if (dark) Color(0xFF381A1A) else Color(0xFFFAEEEE)
        ModuleCardStatus.PENDING -> if (dark) Color(0xFF3B3019) else Color(0xFFFFF3D6)
        ModuleCardStatus.CHECKING,
        ModuleCardStatus.FEATURES_OFF,
        ModuleCardStatus.UNKNOWN,
        -> MiuixTheme.colorScheme.surfaceContainer
    }

    val iconTint = when (cardStatus) {
        ModuleCardStatus.ACTIVE -> Color(0xFF36D167)
        ModuleCardStatus.SAVE_FAILED,
        ModuleCardStatus.INACTIVE,
        ModuleCardStatus.NO_ROOT,
        ModuleCardStatus.MODULE_MISSING,
        -> Color(0xFFD13636)
        ModuleCardStatus.PENDING -> if (dark) Color(0xFFE5AE43) else Color(0xFFB78119)
        ModuleCardStatus.CHECKING,
        ModuleCardStatus.FEATURES_OFF,
        ModuleCardStatus.UNKNOWN,
        -> MiuixTheme.colorScheme.onSurfaceVariantSummary.copy(alpha = 0.45f)
    }

    val iconRes = when (cardStatus) {
        ModuleCardStatus.ACTIVE -> R.drawable.ic_status_success
        ModuleCardStatus.FEATURES_OFF -> R.drawable.ic_status_off
        ModuleCardStatus.PENDING -> R.drawable.ic_status_restart
        ModuleCardStatus.SAVE_FAILED,
        ModuleCardStatus.INACTIVE,
        ModuleCardStatus.NO_ROOT,
        ModuleCardStatus.MODULE_MISSING,
        -> R.drawable.ic_status_attention
        ModuleCardStatus.CHECKING,
        ModuleCardStatus.UNKNOWN,
        -> R.drawable.ic_status_unknown
    }

    val textColor = MiuixTheme.colorScheme.onSurface
    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = AppTokens.OuterMargin)
            .padding(bottom = AppTokens.PageItemBottomSpacing),
        cornerRadius = AppTokens.CardCorner,
        colors = CardDefaults.defaultColors(color = background),
        pressFeedbackType = PressFeedbackType.Tilt,
    ) {
        Box(Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .offset(x = 50.dp, y = 38.dp),
                contentAlignment = Alignment.BottomEnd,
            ) {
                Icon(
                    painter = painterResource(iconRes),
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(170.dp),
                )
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
            ) {
                Text(
                    text = title,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = textColor,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = summary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = textColor.copy(alpha = 0.8f),
                )
                Spacer(Modifier.height(36.dp))
                Text(
                    text = details,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = textColor.copy(alpha = 0.8f),
                )
            }
        }
    }
}

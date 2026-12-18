package dev.freeteaspoon.textmenucleaner.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.freeteaspoon.textmenucleaner.R
import dev.freeteaspoon.textmenucleaner.data.AppPreferences
import dev.freeteaspoon.textmenucleaner.data.PreferencesRepository
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Snackbar
import top.yukonga.miuix.kmp.basic.SnackbarDuration
import top.yukonga.miuix.kmp.basic.SnackbarHost
import top.yukonga.miuix.kmp.basic.SnackbarHostState
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.nav.core.NavCornerClipMode
import top.yukonga.miuix.kmp.nav.core.NavDisplay
import top.yukonga.miuix.kmp.nav.core.NavDisplayEffects
import top.yukonga.miuix.kmp.nav.core.NavKey
import top.yukonga.miuix.kmp.nav.core.rememberNavBackStack
import top.yukonga.miuix.kmp.nav.core.rememberNavSystemCornerRadius
import top.yukonga.miuix.kmp.nav.transition.NavSwipeDirection
import top.yukonga.miuix.kmp.nav.transition.NavTransitions
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Serializable
sealed interface AppRoute : NavKey {
    @Serializable data object Main : AppRoute
    @Serializable data object Appearance : AppRoute
    @Serializable data object About : AppRoute
}

@Composable
fun TextMenuCleanerApp(
    viewModel: TextMenuCleanerViewModel,
    preferences: AppPreferences,
    preferencesRepository: PreferencesRepository,
) {
    val backStack = rememberNavBackStack<AppRoute>(AppRoute.Main)
    val wide = rememberIsWideWindow()
    val navCornerRadius = if (wide) 0.dp else rememberNavSystemCornerRadius()
    val swipeBackDirection = when (LocalLayoutDirection.current) {
        LayoutDirection.Rtl -> NavSwipeDirection.RightToLeft
        else -> NavSwipeDirection.LeftToRight
    }
    val snackbarHostState = remember { SnackbarHostState() }
    val appliedMessage = stringResource(R.string.applied_restart_apps)
    val needRootMessage = stringResource(R.string.need_root)
    val needModuleMessage = stringResource(R.string.need_module)

    LaunchedEffect(viewModel) {
        viewModel.messages.collect { message ->
            val text = when (message) {
                MenuMessage.Applied -> appliedMessage
                MenuMessage.NeedRoot -> needRootMessage
                MenuMessage.NeedModule -> needModuleMessage
                is MenuMessage.Failed -> message.detail.ifBlank { needModuleMessage }
            }
            launch {
                snackbarHostState.showSnackbar(text, duration = SnackbarDuration.Long)
            }
        }
    }

    fun push(route: AppRoute) {
        if (route !in backStack) {
            backStack.add(route)
        }
    }

    fun popIfTop(route: AppRoute) {
        if (backStack.size > 1 && backStack.lastOrNull() == route) {
            backStack.removeLastOrNull()
        }
    }

    val dialogBackdrop = rememberOptionalBackdrop()
    CompositionLocalProvider(LocalDialogBackdrop provides dialogBackdrop) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = {
                SnackbarHost(
                    state = snackbarHostState,
                    modifier = Modifier.fillMaxWidth(),
                    content = { data ->
                        Snackbar(data, modifier = Modifier.fillMaxWidth())
                    },
                )
            },
        ) { _ ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .then(if (dialogBackdrop != null) Modifier.layerBackdrop(dialogBackdrop) else Modifier),
            ) {
                NavDisplay(
                    backStack = backStack,
                    onBack = { if (backStack.size > 1) backStack.removeLastOrNull() },
                    transition = NavTransitions.MiuixDefault,
                    effects = NavDisplayEffects(
                        enableCornerClip = true,
                        cornerClipRadius = navCornerRadius,
                        cornerClipMode = NavCornerClipMode.Leading,
                        dimAmount = 0.5f,
                        blockInputDuringTransition = false,
                        backdropColor = MiuixTheme.colorScheme.surface,
                    ),
                    enablePredictiveBack = preferences.predictiveBack,
                ) {
                    entry<AppRoute.Main> {
                        val menu by viewModel.menu.collectAsStateWithLifecycle()
                        MenuScreen(
                            state = menu,
                            onRefresh = viewModel::refresh,
                            onToggle = viewModel::setHidden,
                            onAppearance = { push(AppRoute.Appearance) },
                            onAbout = { push(AppRoute.About) },
                        )
                    }
                    entry<AppRoute.Appearance>(swipeDismiss = swipeBackDirection) {
                        AppearanceScreen(
                            preferences = preferences,
                            repository = preferencesRepository,
                            onBack = { popIfTop(AppRoute.Appearance) },
                        )
                    }
                    entry<AppRoute.About>(swipeDismiss = swipeBackDirection) {
                        AboutScreen(
                            onBack = { popIfTop(AppRoute.About) },
                        )
                    }
                }
            }
        }
    }
}

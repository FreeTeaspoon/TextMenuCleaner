@file:OptIn(top.yukonga.miuix.kmp.interfaces.ExperimentalScrollBarApi::class)

package dev.freeteaspoon.textmenucleaner.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import dev.freeteaspoon.textmenucleaner.R
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.PullToRefresh
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.ScrollBehavior
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.VerticalScrollBar
import top.yukonga.miuix.kmp.basic.rememberPullToRefreshState
import top.yukonga.miuix.kmp.blur.LayerBackdrop
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.glass.GlassDialog
import top.yukonga.miuix.kmp.glass.GlassDialogButton
import top.yukonga.miuix.kmp.glass.GlassDialogButtonRole
import top.yukonga.miuix.kmp.glass.GlassDropdownPreference
import top.yukonga.miuix.kmp.glass.GlassIconButton
import top.yukonga.miuix.kmp.glass.GlassTopAppBar
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.ChevronBackward
import top.yukonga.miuix.kmp.material.isRenderEffectSupported
import top.yukonga.miuix.kmp.material.isRuntimeShaderSupported
import top.yukonga.miuix.kmp.symbol.rememberSymbolPainter
import top.yukonga.miuix.kmp.theme.LocalContentColor
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.PressFeedbackType
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic

object AppTokens {
    val OuterMargin = 12.dp
    val CardCorner = 16.dp
    val PageItemBottomSpacing = 6.dp
    val MaxContentWidth = 880.dp
    val WideWindowThreshold = 600.dp
}

/** Finished page backdrop outside the root Scaffold overlay host. */
val LocalDialogBackdrop = staticCompositionLocalOf<LayerBackdrop?> { null }

@Composable
fun rememberIsWideWindow(): Boolean {
    val size = LocalWindowInfo.current.containerSize
    val density = LocalPlatformDensity.current ?: LocalDensity.current
    return with(density) { size.width.toDp() >= AppTokens.WideWindowThreshold }
}

@Composable
fun rememberOptionalBackdrop(): LayerBackdrop? {
    if (
        !LocalBlurEnabled.current ||
        !isRenderEffectSupported() ||
        !isRuntimeShaderSupported()
    ) return null
    return rememberLayerBackdrop(backgroundColor = MiuixTheme.colorScheme.surface)
}

@Composable
fun rememberContentBackdrop(): LayerBackdrop? {
    if (
        !LocalBlurEnabled.current ||
        !isRenderEffectSupported() ||
        !isRuntimeShaderSupported()
    ) return null
    return rememberLayerBackdrop()
}

@Composable
fun Os4BackIcon(
    contentDescription: String = stringResource(R.string.back),
    tint: Color = LocalContentColor.current,
) {
    val layoutDirection = LocalLayoutDirection.current
    Icon(
        painter = rememberSymbolPainter(MiuixIcons.Symbol.ChevronBackward),
        contentDescription = contentDescription,
        tint = tint,
        modifier = Modifier
            .size(28.dp)
            .graphicsLayer {
                scaleX = if (layoutDirection == LayoutDirection.Rtl) -1f else 1f
            },
    )
}

@Composable
fun Os4TopAppBar(
    title: String,
    backdrop: LayerBackdrop?,
    scrollBehavior: ScrollBehavior,
    isContentScrolled: Boolean,
    modifier: Modifier = Modifier,
    fixed: Boolean = false,
    titleAlpha: () -> Float = { 1f },
    artworkFallbackAlpha: (() -> Float)? = null,
    defaultWindowInsetsPadding: Boolean = true,
    navigationIcon: @Composable () -> Unit = {},
    actions: @Composable RowScope.() -> Unit = {},
) {
    val wide = rememberIsWideWindow()
    val expandable = !wide && !fixed && title.isNotBlank()
    GlassTopAppBar(
        title = title,
        largeTitle = title,
        modifier = modifier,
        expandable = expandable,
        progressiveBlur = backdrop != null,
        backdrop = backdrop,
        isContentScrolled = isContentScrolled,
        scrollBehavior = scrollBehavior,
        titleAlpha = titleAlpha,
        backgroundAlpha = { if (backdrop == null) artworkFallbackAlpha?.invoke() ?: 1f else 1f },
        defaultWindowInsetsPadding = defaultWindowInsetsPadding,
        navigationIcon = navigationIcon,
        actions = actions,
    )
}

@Composable
fun Os4DropdownPreference(
    items: List<String>,
    selectedIndex: Int,
    title: String,
    onSelectedIndexChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    summary: String? = null,
    enabled: Boolean = true,
    showValue: Boolean = true,
) {
    GlassDropdownPreference(
        items = items,
        selectedIndex = selectedIndex,
        title = title,
        backdrop = LocalDialogBackdrop.current,
        onSelectedIndexChange = onSelectedIndexChange,
        modifier = modifier,
        summary = summary?.takeUnless { showValue && it == items.getOrNull(selectedIndex) },
        enabled = enabled,
        showValue = showValue,
    )
}

@Composable
fun Os4Dialog(
    show: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    title: String? = null,
    summary: String? = null,
    onDismissFinished: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    GlassDialog(
        show = show,
        onDismissRequest = onDismissRequest,
        backdrop = LocalDialogBackdrop.current,
        modifier = modifier,
        title = title,
        summary = summary,
        onDismissFinished = onDismissFinished,
        content = content,
    )
}

@Composable
fun Os4DialogButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    active: Boolean = true,
    role: GlassDialogButtonRole = GlassDialogButtonRole.Normal,
) {
    val haptic = LocalHapticFeedback.current
    GlassDialogButton(
        onClick = {
            if (!active) return@GlassDialogButton
            haptic.performHapticFeedback(HapticFeedbackType.Confirm)
            onClick()
        },
        modifier = modifier,
        enabled = enabled,
        role = role,
    ) {
        Text(text, style = MiuixTheme.textStyles.button)
    }
}

@Composable
fun GroupCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = AppTokens.OuterMargin)
            .padding(bottom = AppTokens.PageItemBottomSpacing),
        cornerRadius = AppTokens.CardCorner,
        insideMargin = PaddingValues(0.dp),
        pressFeedbackType = if (onClick != null) PressFeedbackType.Sink else PressFeedbackType.None,
        onClick = onClick,
        content = content,
    )
}

@Composable
fun SectionHeading(
    text: String,
    modifier: Modifier = Modifier,
) {
    SmallTitle(
        text = text,
        modifier = modifier.semantics { heading() },
    )
}

fun LazyListScope.sectionTitle(@StringRes text: Int, key: String) {
    item(key = "section-$key") {
        SectionHeading(text = stringResource(text))
    }
}

private data class ListViewportSnapshot(
    val isScrollInProgress: Boolean,
    val itemOffsets: Map<Any, Int>,
)

@Composable
fun DetailScaffold(
    title: String,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
    startsWithHeading: Boolean = false,
    fullWidth: Boolean = false,
    isRefreshing: Boolean = false,
    refreshEnabled: Boolean = true,
    onRefresh: (() -> Unit)? = null,
    listState: LazyListState = rememberLazyListState(),
    content: LazyListScope.() -> Unit,
) {
    val wide = rememberIsWideWindow()
    val scrollBehavior = MiuixScrollBehavior()
    val backdrop = rememberOptionalBackdrop()
    val scrollBarAdapter = rememberMeasuredScrollBarAdapter(listState)
    val layoutDirection = LocalLayoutDirection.current
    val density = LocalDensity.current
    val horizontalSafeInsets = WindowInsets.displayCutout
        .union(WindowInsets.navigationBars)
        .only(WindowInsetsSides.Horizontal)
        .asPaddingValues()

    LaunchedEffect(listState, scrollBehavior) {
        var previousSnapshot: ListViewportSnapshot? = null
        snapshotFlow {
            ListViewportSnapshot(
                isScrollInProgress = listState.isScrollInProgress,
                itemOffsets = listState.layoutInfo.visibleItemsInfo.associate { item ->
                    item.key to item.offset
                },
            )
        }.collect { snapshot ->
            val previous = previousSnapshot
            if (previous != null && !previous.isScrollInProgress && !snapshot.isScrollInProgress) {
                val anchorKey = snapshot.itemOffsets.keys.firstOrNull(previous.itemOffsets::containsKey)
                if (anchorKey != null) {
                    val displacement = snapshot.itemOffsets.getValue(anchorKey) - previous.itemOffsets.getValue(anchorKey)
                    if (displacement != 0) {
                        scrollBehavior.state.contentOffset += displacement
                    }
                }
            }
            previousSnapshot = snapshot
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MiuixTheme.colorScheme.surface,
        topBar = {
            Os4TopAppBar(
                title = title,
                backdrop = backdrop,
                scrollBehavior = scrollBehavior,
                isContentScrolled = listState.canScrollBackward,
                navigationIcon = {
                    if (onBack != null) {
                        GlassIconButton(onClick = onBack) {
                            Os4BackIcon(tint = MiuixTheme.colorScheme.onSurface)
                        }
                    }
                },
                actions = actions,
            )
        },
    ) { innerPadding ->
        val topInset = innerPadding.calculateTopPadding()
        val imeBottom = with(density) { WindowInsets.ime.getBottom(this).toDp() }
        val bottomSafe = maxOf(innerPadding.calculateBottomPadding(), imeBottom)
        val startCutout = horizontalSafeInsets.calculateStartPadding(layoutDirection)
        val endCutout = horizontalSafeInsets.calculateEndPadding(layoutDirection)

        // Full-bleed layerBackdrop outside width centering and horizontal cutout padding.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(if (backdrop != null) Modifier.layerBackdrop(backdrop) else Modifier),
        ) {
            val listHost: @Composable (Modifier) -> Unit = { hostModifier ->
                BoxWithConstraints(hostModifier.fillMaxSize()) {
                    val available = (maxWidth - startCutout - endCutout).coerceAtLeast(0.dp)
                    val sideCenterPadding: Dp = if (wide && !fullWidth) {
                        ((available - AppTokens.MaxContentWidth) / 2).coerceAtLeast(0.dp)
                    } else {
                        0.dp
                    }
                    val listNestedScroll = if (onRefresh == null) {
                        Modifier.nestedScroll(scrollBehavior.nestedScrollConnection)
                    } else {
                        Modifier
                    }
                    Box(Modifier.fillMaxSize()) {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier
                                .fillMaxSize()
                                .scrollEndHaptic()
                                .then(listNestedScroll),
                            contentPadding = PaddingValues(
                                start = startCutout + sideCenterPadding,
                                end = endCutout + sideCenterPadding,
                                top = topInset + if (startsWithHeading) 0.dp else 12.dp,
                                bottom = bottomSafe + 24.dp,
                            ),
                            overscrollEffect = null,
                            content = content,
                        )
                        VerticalScrollBar(
                            adapter = scrollBarAdapter,
                            modifier = Modifier
                                .align(Alignment.CenterEnd)
                                .fillMaxHeight(),
                            trackPadding = PaddingValues(
                                top = topInset,
                                bottom = innerPadding.calculateBottomPadding(),
                            ),
                            topAppBarScrollBehavior = scrollBehavior,
                        )
                    }
                }
            }

            val viewportModifier = Modifier
                .fillMaxSize()
                .overScrollVertical(
                    onOffsetChanged = { scrollBehavior.state.overscrollOffset = it },
                )

            if (onRefresh != null) {
                val refreshState = rememberPullToRefreshState()
                PullToRefresh(
                    isRefreshing = isRefreshing,
                    onRefresh = onRefresh,
                    enabled = refreshEnabled,
                    pullToRefreshState = refreshState,
                    modifier = viewportModifier,
                    contentPadding = PaddingValues(top = topInset + 12.dp),
                    topAppBarScrollBehavior = scrollBehavior,
                    showSuccessOnCompletion = false,
                ) {
                    listHost(Modifier.fillMaxSize())
                }
            } else {
                listHost(viewportModifier)
            }
        }
    }
}

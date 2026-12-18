@file:OptIn(top.yukonga.miuix.kmp.interfaces.ExperimentalScrollBarApi::class)

package dev.freeteaspoon.textmenucleaner.ui

import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.lazy.LazyListLayoutInfo
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import top.yukonga.miuix.kmp.basic.ScrollBarAdapter
import kotlin.math.abs

@Composable
internal fun rememberMeasuredScrollBarAdapter(
    listState: LazyListState,
    reverseLayout: Boolean = false,
): ScrollBarAdapter = remember(listState, reverseLayout) {
    MeasuredLazyListScrollBarAdapter(listState, reverseLayout)
}

private data class MeasuredItemSnapshot(
    val index: Int,
    val key: Any,
    val size: Int,
)

private data class MeasuredListSnapshot(
    val totalItemsCount: Int,
    val firstVisibleItemIndex: Int,
    val firstVisibleItemScrollOffset: Int,
    val viewportSize: Int,
    val beforeContentPadding: Int,
    val afterContentPadding: Int,
    val mainAxisItemSpacing: Int,
    val reverseLayout: Boolean,
    val visibleItems: List<MeasuredItemSnapshot>,
)

private data class ListScrollTarget(
    val index: Int,
    val scrollOffset: Int,
)

private class MeasuredListScrollMetrics {
    private val sizeByKey = HashMap<Any, Int>()
    private val keyByIndex = HashMap<Int, Any>()
    private var lastTotalItemsCount = -1

    fun viewportSize(snapshot: MeasuredListSnapshot): Double =
        snapshot.viewportSize.toDouble().coerceAtLeast(0.0)

    fun contentSize(snapshot: MeasuredListSnapshot): Double {
        if (snapshot.totalItemsCount <= 0 || snapshot.visibleItems.isEmpty()) return 0.0
        val fallback = syncAndFallbackSize(snapshot)
        return computeTotalSize(snapshot, fallback)
    }

    fun scrollOffset(snapshot: MeasuredListSnapshot): Double {
        if (snapshot.totalItemsCount <= 0 || snapshot.visibleItems.isEmpty()) return 0.0
        val fallback = syncAndFallbackSize(snapshot)
        val viewport = viewportSize(snapshot)
        val total = computeTotalSize(snapshot, fallback)
        val max = (total - viewport).coerceAtLeast(0.0)
        if (max <= 0.0) return 0.0

        val spacing = snapshot.mainAxisItemSpacing
        val firstIndex = snapshot.firstVisibleItemIndex.coerceIn(0, snapshot.totalItemsCount - 1)
        var beforeFirst = 0.0
        for (i in 0 until firstIndex) {
            beforeFirst += estimatedSizeAt(i, fallback) + spacing
        }
        val logical = (beforeFirst + snapshot.firstVisibleItemScrollOffset.coerceAtLeast(0))
            .coerceIn(0.0, max)
        return if (snapshot.reverseLayout) (max - logical).coerceIn(0.0, max) else logical
    }

    fun resolveTarget(snapshot: MeasuredListSnapshot, visualTargetOffset: Double): ListScrollTarget {
        val totalItems = snapshot.totalItemsCount
        if (totalItems <= 0 || snapshot.visibleItems.isEmpty()) return ListScrollTarget(0, 0)
        val fallback = syncAndFallbackSize(snapshot)
        val total = computeTotalSize(snapshot, fallback)
        val max = (total - viewportSize(snapshot)).coerceAtLeast(0.0)
        if (max <= 0.0) return ListScrollTarget(0, 0)

        val clampedVisual = visualTargetOffset.coerceIn(0.0, max)
        val logicalTarget = if (snapshot.reverseLayout) max - clampedVisual else clampedVisual
        val spacing = snapshot.mainAxisItemSpacing

        var accumulated = 0.0
        for (i in 0 until totalItems) {
            val size = estimatedSizeAt(i, fallback)
            val span = size + if (i < totalItems - 1) spacing else 0
            if (logicalTarget < accumulated + span || i == totalItems - 1) {
                val itemOffset = (logicalTarget - accumulated).toInt().coerceIn(0, size.coerceAtLeast(0))
                return ListScrollTarget(index = i, scrollOffset = itemOffset)
            }
            accumulated += span
        }
        return ListScrollTarget(totalItems - 1, 0)
    }

    private fun syncAndFallbackSize(snapshot: MeasuredListSnapshot): Int {
        if (snapshot.totalItemsCount != lastTotalItemsCount) {
            keyByIndex.clear()
            lastTotalItemsCount = snapshot.totalItemsCount
        } else {
            var shifted = false
            for (item in snapshot.visibleItems) {
                val previousKey = keyByIndex[item.index]
                if (previousKey != null && previousKey != item.key) {
                    shifted = true
                    break
                }
            }
            if (shifted) keyByIndex.clear()
        }

        for (item in snapshot.visibleItems) {
            keyByIndex[item.index] = item.key
            sizeByKey[item.key] = item.size
        }

        if (sizeByKey.size > MAX_CACHED_KEYS) {
            val activeKeys = keyByIndex.values.toHashSet()
            sizeByKey.keys.retainAll(activeKeys)
        }

        val knownSizes = ArrayList<Int>(keyByIndex.size.coerceAtLeast(snapshot.visibleItems.size))
        for ((index, key) in keyByIndex) {
            if (index in 0 until snapshot.totalItemsCount) {
                val size = sizeByKey[key]
                if (size != null && size > 0) knownSizes.add(size)
            }
        }
        if (knownSizes.isEmpty()) {
            for (item in snapshot.visibleItems) {
                if (item.size > 0) knownSizes.add(item.size)
            }
        }
        if (knownSizes.isEmpty()) return 0
        if (knownSizes.size < 3) {
            return (knownSizes.sum().toDouble() / knownSizes.size).toInt().coerceAtLeast(1)
        }
        knownSizes.sort()
        return knownSizes[knownSizes.size / 2]
    }

    private fun estimatedSizeAt(index: Int, fallback: Int): Int {
        val key = keyByIndex[index]
        return if (key != null) sizeByKey[key] ?: fallback else fallback
    }

    private fun computeTotalSize(snapshot: MeasuredListSnapshot, fallback: Int): Double {
        val totalItems = snapshot.totalItemsCount
        var total = snapshot.beforeContentPadding.toDouble() + snapshot.afterContentPadding.toDouble()
        for (i in 0 until totalItems) {
            total += estimatedSizeAt(i, fallback)
        }
        total += snapshot.mainAxisItemSpacing.toDouble() * (totalItems - 1).coerceAtLeast(0)
        return total.coerceAtLeast(0.0)
    }

    private companion object {
        private const val MAX_CACHED_KEYS = 4096
    }
}

private class MeasuredLazyListScrollBarAdapter(
    private val listState: LazyListState,
    private val reverseLayout: Boolean,
) : ScrollBarAdapter {
    private val metrics = MeasuredListScrollMetrics()

    private fun snapshot(): MeasuredListSnapshot {
        val info: LazyListLayoutInfo = listState.layoutInfo
        return MeasuredListSnapshot(
            totalItemsCount = info.totalItemsCount,
            firstVisibleItemIndex = listState.firstVisibleItemIndex,
            firstVisibleItemScrollOffset = listState.firstVisibleItemScrollOffset,
            viewportSize = (info.viewportEndOffset - info.viewportStartOffset).coerceAtLeast(0),
            beforeContentPadding = info.beforeContentPadding,
            afterContentPadding = info.afterContentPadding,
            mainAxisItemSpacing = info.mainAxisItemSpacing,
            reverseLayout = info.reverseLayout || reverseLayout,
            visibleItems = info.visibleItemsInfo.map { item ->
                MeasuredItemSnapshot(index = item.index, key = item.key, size = item.size)
            },
        )
    }

    override val viewportSize: Double
        get() = metrics.viewportSize(snapshot())

    override val contentSize: Double
        get() = metrics.contentSize(snapshot())

    override val scrollOffset: Double
        get() = metrics.scrollOffset(snapshot())

    override suspend fun scrollTo(scrollOffset: Double) {
        val current = snapshot()
        val viewport = metrics.viewportSize(current)
        val total = metrics.contentSize(current)
        val max = (total - viewport).coerceAtLeast(0.0)
        if (max <= 0.0) return

        val clampedTarget = scrollOffset.coerceIn(0.0, max)
        val visualDelta = clampedTarget - metrics.scrollOffset(current)
        val logicalDelta = if (current.reverseLayout) -visualDelta else visualDelta
        if (abs(logicalDelta) <= viewport) {
            listState.scrollBy(logicalDelta.toFloat())
            return
        }
        val target = metrics.resolveTarget(current, clampedTarget)
        listState.scrollToItem(target.index, target.scrollOffset)
    }
}

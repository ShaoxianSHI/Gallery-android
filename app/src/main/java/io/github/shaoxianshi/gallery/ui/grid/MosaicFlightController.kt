package io.github.shaoxianshi.gallery.ui.grid

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/**
 * 马赛克缩放过渡：和普通网格的切档一致，切换期间隐藏真实网格，
 * 用旧/新两套马赛克几何逐帧插值，触摸即落位。
 */
@Stable
class MosaicFlightController(
    private val gridState: LazyGridState,
    private val entries: List<GridEntry>,
    private val headerHeightPx: Float,
    private val paddingPx: Float,
    private val spacingPx: Float,
    private val spanCount: Int,
    private val scope: CoroutineScope,
) {
    var flight by mutableStateOf<GridFlight?>(null)
        private set
    var hidden by mutableStateOf(false)
        private set
    var animating by mutableStateOf(false)
        private set

    val progress = Animatable(1f)

    private var job: Job? = null
    private var generation = 0

    private data class LayoutKey(val columns: Int, val viewportWidth: Int)

    private var layoutKey: LayoutKey? = null
    private var layoutCache: MosaicLayout? = null

    private data class Snapshot(
        val layout: MosaicLayout,
        val actual: Map<Any, GridRect>,
        val origin: Offset,
        val viewportHeight: Float,
        val fraction: Float,
    )

    private fun layoutFor(columns: Int, viewportWidth: Int): MosaicLayout {
        val key = LayoutKey(columns, viewportWidth)
        if (key == layoutKey) layoutCache?.let { return it }
        val contentWidth = viewportWidth.toFloat() - paddingPx * 2f
        val targetTile = gridPhotoCell(viewportWidth, columns, spacingPx, paddingPx)
        val layout = buildMosaicLayout(
            entries = entries,
            targetTilePx = targetTile,
            contentWidthPx = contentWidth,
            spacingPx = spacingPx,
            paddingPx = paddingPx,
            headerHeightPx = headerHeightPx,
            spanCount = spanCount,
        )
        layoutKey = key
        layoutCache = layout
        return layout
    }

    private fun snapshot(
        columns: Int,
        viewportWidth: Int,
        viewportHeight: Int,
    ): Snapshot {
        val layout = layoutFor(columns, viewportWidth)
        val actual = gridState.layoutInfo.visibleItemsInfo.associate { item ->
            val key = item.key ?: item.index
            val visual = layout.positions[key]
            key to GridRect(
                x = item.offset.x.toFloat(),
                y = item.offset.y.toFloat(),
                // 网格条目占的是含行尾间隙的槽位；过渡层按照片真实可见宽度画。
                width = visual?.width ?: item.size.width.toFloat(),
                height = visual?.height ?: item.size.height.toFloat(),
            )
        }
        val origin = actual.entries.firstNotNullOfOrNull { (key, rect) ->
            layout.positions[key]?.let { position ->
                Offset(rect.x - position.x, rect.y - position.y)
            }
        } ?: Offset.Zero
        val viewport = viewportHeight.toFloat().coerceAtLeast(1f)
        val maxScroll = (layout.contentHeightPx - viewport).coerceAtLeast(0f)
        val scroll = (-paddingPx - origin.y).coerceAtLeast(0f)
        val fraction = if (maxScroll > 0f) {
            (scroll / maxScroll).coerceIn(0f, 1f)
        } else {
            0f
        }
        return Snapshot(layout, actual, origin, viewport, fraction)
    }

    private fun buildFlight(
        old: Snapshot,
        new: Snapshot,
        thumbnailEdge: Int,
    ): GridFlight {
        val viewport = new.viewportHeight
        val margin = viewport
        val items = entries.mapNotNull { entry ->
            val oldPosition = old.layout.positions[entry.key] ?: return@mapNotNull null
            val newPosition = new.layout.positions[entry.key] ?: return@mapNotNull null
            val oldRect = (old.actual[entry.key]
                ?: oldPosition.offsetBy(old.origin.x, old.origin.y))
                .offsetBy(paddingPx, paddingPx)
            val newRect = (new.actual[entry.key]
                ?: newPosition.offsetBy(new.origin.x, new.origin.y))
                .offsetBy(paddingPx, paddingPx)
            if (
                !oldRect.intersectsViewport(viewport, margin) &&
                !newRect.intersectsViewport(viewport, margin)
            ) {
                return@mapNotNull null
            }
            GridFlightItem(entry, oldRect, newRect)
        }
        return GridFlight(
            items = items,
            oldFraction = old.fraction,
            newFraction = new.fraction,
            oldContentHeight = old.layout.contentHeightPx,
            newContentHeight = new.layout.contentHeightPx,
            thumbnailEdge = thumbnailEdge,
        )
    }

    fun start(
        columns: Int,
        targetColumns: Int,
        thumbnailEdge: Int,
        onColumnsChange: (Int) -> Unit,
        durationMs: Int = 160,
    ) {
        if (animating || columns == targetColumns || targetColumns !in 2..6) return
        val info = gridState.layoutInfo
        if (info.visibleItemsInfo.isEmpty()) return
        val old = snapshot(columns, info.viewportSize.width, info.viewportSize.height)
        flight = buildFlight(old, old, thumbnailEdge)
        hidden = true
        animating = true
        onColumnsChange(targetColumns)
        val oldSignature = info.visibleItemsInfo.map {
            Triple(it.key, it.offset, it.size)
        }
        val run = ++generation
        job?.cancel()
        job = scope.launch {
            try {
                val nextInfo = withTimeoutOrNull(600L) {
                    snapshotFlow {
                        gridState.layoutInfo.visibleItemsInfo.map {
                            Triple(it.key, it.offset, it.size)
                        }
                    }.first { signature ->
                        signature.isNotEmpty() && signature != oldSignature
                    }
                    gridState.layoutInfo
                } ?: gridState.layoutInfo
                withFrameNanos { }
                if (run != generation || nextInfo.visibleItemsInfo.isEmpty()) return@launch
                val new = snapshot(
                    columns = targetColumns,
                    viewportWidth = nextInfo.viewportSize.width,
                    viewportHeight = nextInfo.viewportSize.height,
                )
                progress.snapTo(0f)
                flight = buildFlight(old, new, thumbnailEdge)
                progress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(
                        durationMillis = durationMs,
                        easing = CubicBezierEasing(0.65f, 0f, 0.35f, 1f),
                    ),
                )
            } finally {
                if (run == generation) {
                    hidden = false
                    flight = null
                    animating = false
                    job = null
                }
            }
        }
    }

    fun cancel() {
        generation++
        job?.cancel()
        job = null
        hidden = false
        flight = null
        animating = false
    }

    fun currentProgress(columns: Int): Float {
        val current = flight
        if (current != null) {
            val t = progress.value
            return current.oldFraction + (current.newFraction - current.oldFraction) * t
        }
        val info = gridState.layoutInfo
        if (info.visibleItemsInfo.isEmpty()) return 0f
        return snapshot(
            columns = columns,
            viewportWidth = info.viewportSize.width,
            viewportHeight = info.viewportSize.height,
        ).fraction
    }

    fun currentContentHeight(columns: Int): Float {
        val current = flight
        if (current != null) {
            val t = progress.value
            return current.oldContentHeight +
                (current.newContentHeight - current.oldContentHeight) * t
        }
        val info = gridState.layoutInfo
        if (info.visibleItemsInfo.isEmpty()) return 0f
        return layoutFor(
            columns = columns,
            viewportWidth = info.viewportSize.width,
        ).contentHeightPx
    }
}

@Composable
fun rememberMosaicFlightController(
    gridState: LazyGridState,
    entries: List<GridEntry>,
    headerHeightPx: Float,
    paddingPx: Float,
    spacingPx: Float,
    spanCount: Int,
): MosaicFlightController {
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val controller = remember(
        gridState,
        entries,
        headerHeightPx,
        paddingPx,
        spacingPx,
        spanCount,
        density,
    ) {
        MosaicFlightController(
            gridState = gridState,
            entries = entries,
            headerHeightPx = headerHeightPx,
            paddingPx = paddingPx,
            spacingPx = spacingPx,
            spanCount = spanCount,
            scope = scope,
        )
    }
    DisposableEffect(controller) {
        onDispose { controller.cancel() }
    }
    return controller
}

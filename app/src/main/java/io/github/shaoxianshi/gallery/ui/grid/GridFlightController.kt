package io.github.shaoxianshi.gallery.ui.grid

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.flow.first
import kotlin.math.roundToInt

/**
 * 切档过渡的状态机。对应桌面端 `TransitionMixin`：
 * 逻辑几何立即切到新列数，画面由 overlay 按旧/新两套布局逐帧插值。
 *
 * **只做状态与数学，不画东西**；画面在 [GridFlightOverlay]。
 */
@Stable
class GridFlightController(
    private val gridState: LazyGridState,
    private val density: Density,
    private val scope: CoroutineScope,
) {
    var flight by mutableStateOf<GridFlight?>(null)
        private set
    var hidden by mutableStateOf(false)
        private set
    var animating by mutableStateOf(false)
        private set

    val progress = Animatable(1f)

    private val spacingPx = with(density) { 4.dp.toPx() }
    private val paddingPx = with(density) { 12.dp.toPx() }
    private val fallbackHeaderPx = with(density) { 36.dp.toPx() }

    private data class LayoutKey(
        val entriesId: Int,
        val columns: Int,
        val cell: Int,
        val header: Int,
        val viewportWidth: Int,
    )

    private var layoutKey: LayoutKey? = null
    private var layoutCache: GridLayoutModel? = null

    private data class Snapshot(
        val layout: GridLayoutModel,
        val actual: Map<Any, GridRect>,
        val origin: Offset,
        val viewportHeight: Float,
        val fraction: Float,
    )

    private fun layoutFor(
        entries: List<GridEntry>,
        columns: Int,
        viewportWidth: Int,
        viewportHeight: Int,
    ): GridLayoutModel {
        val info = gridState.layoutInfo
        val cell = info.visibleItemsInfo
            .firstOrNull { !gridIsHeaderKey(it.key) }
            ?.size?.width?.toFloat()
            ?.takeIf { it > 0f }
            ?: gridPhotoCell(viewportWidth, columns, spacingPx, paddingPx)
        val header = info.visibleItemsInfo
            .firstOrNull { gridIsHeaderKey(it.key) }
            ?.size?.height?.toFloat()
            ?: if (entries.any { it.photo == null }) fallbackHeaderPx else 0f
        val key = LayoutKey(
            entriesId = System.identityHashCode(entries),
            columns = columns,
            cell = cell.roundToInt(),
            header = header.roundToInt(),
            viewportWidth = viewportWidth,
        )
        if (key == layoutKey) {
            layoutCache?.let { return it }
        }
        val layout = buildGridLayout(
            entries = entries,
            columns = columns,
            cell = cell,
            header = header,
            spacing = spacingPx,
            padding = paddingPx,
            contentWidth = viewportWidth - paddingPx * 2f,
        )
        layoutKey = key
        layoutCache = layout
        return layout
    }

    private fun snapshot(
        entries: List<GridEntry>,
        columns: Int,
        viewportWidth: Int,
        viewportHeight: Int,
    ): Snapshot {
        val layout = layoutFor(entries, columns, viewportWidth, viewportHeight)
        val actual = gridState.layoutInfo.visibleItemsInfo.associate { item ->
            (item.key ?: item.index) to GridRect(
                x = item.offset.x.toFloat(),
                y = item.offset.y.toFloat(),
                width = item.size.width.toFloat(),
                height = item.size.height.toFloat(),
            )
        }
        val origin = actual.entries.firstNotNullOfOrNull { (key, rect) ->
            layout.positions[key]?.let { position ->
                Offset(rect.x - position.x, rect.y - position.y)
            }
        } ?: Offset.Zero
        val viewport = viewportHeight.toFloat().coerceAtLeast(1f)
        val maxScroll = (layout.contentHeight - viewport).coerceAtLeast(0f)
        val scroll = (-paddingPx - origin.y).coerceAtLeast(0f)
        val fraction = if (maxScroll > 0f) {
            (scroll / maxScroll).coerceIn(0f, 1f)
        } else {
            0f
        }
        return Snapshot(layout, actual, origin, viewport, fraction)
    }

    private fun buildFlight(
        entries: List<GridEntry>,
        old: Snapshot,
        new: Snapshot,
    ): GridFlight {
        val viewport = new.viewportHeight
        val margin = viewport
        val items = entries.mapNotNull { entry ->
            val oldPosition = old.layout.positions[entry.key] ?: return@mapNotNull null
            val newPosition = new.layout.positions[entry.key] ?: return@mapNotNull null
            // LazyGrid 的 item offset 从内容区左上角算起，不含 contentPadding；
            // overlay 画在网格 Box 里，要把 12dp 的 padding 加回去。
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
            oldContentHeight = old.layout.contentHeight,
            newContentHeight = new.layout.contentHeight,
        )
    }

    fun start(
        entries: List<GridEntry>,
        columns: Int,
        targetColumns: Int,
        onColumnsChange: (Int) -> Unit,
        durationMs: Int = 160,
    ) {
        if (animating || columns == targetColumns || targetColumns !in 2..6) return
        val info = gridState.layoutInfo
        if (info.visibleItemsInfo.isEmpty()) return
        val old = snapshot(
            entries = entries,
            columns = columns,
            viewportWidth = info.viewportSize.width,
            viewportHeight = info.viewportSize.height,
        )
        // 先在旧布局上占住画面：列数还没改，overlay 已经盖住网格，第一帧不会闪到新位置。
        hidden = true
        animating = true
        flight = buildFlight(entries, old, old)
        onColumnsChange(targetColumns)
        val oldSignature = info.visibleItemsInfo.map {
            Triple(it.key, it.offset, it.size)
        }
        scope.launch {
            // 只等一帧不够：列数变化后的 layoutInfo 可能还是旧的一帧。等到可见项
            // 的 key/offset/size 真的变了，再拿新几何；否则 overlay 会拿旧格子尺寸去算新位置。
            val nextInfo = withTimeoutOrNull(600L) {
                snapshotFlow {
                    val current = gridState.layoutInfo
                    current.visibleItemsInfo.map { Triple(it.key, it.offset, it.size) }
                }.first { signature ->
                    signature.isNotEmpty() && signature != oldSignature
                }
                gridState.layoutInfo
            } ?: gridState.layoutInfo
            withFrameNanos { }
            if (nextInfo.visibleItemsInfo.isEmpty()) {
                flight = null
                hidden = false
                animating = false
                return@launch
            }
            val new = snapshot(
                entries = entries,
                columns = targetColumns,
                viewportWidth = nextInfo.viewportSize.width,
                viewportHeight = nextInfo.viewportSize.height,
            )
            val full = buildFlight(entries, old, new)
            progress.snapTo(0f)
            flight = full
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = durationMs,
                    easing = CubicBezierEasing(0.65f, 0f, 0.35f, 1f),
                ),
            )
            flight = null
            hidden = false
            animating = false
        }
    }

    fun cancel() {
        flight = null
        hidden = false
        animating = false
    }

    fun currentProgress(entries: List<GridEntry>, columns: Int): Float {
        val current = flight
        if (current != null) {
            val t = progress.value
            return current.oldFraction + (current.newFraction - current.oldFraction) * t
        }
        val info = gridState.layoutInfo
        if (info.visibleItemsInfo.isEmpty()) return 0f
        return snapshot(
            entries = entries,
            columns = columns,
            viewportWidth = info.viewportSize.width,
            viewportHeight = info.viewportSize.height,
        ).fraction
    }

    fun currentContentHeight(entries: List<GridEntry>, columns: Int): Float {
        val current = flight
        if (current != null) {
            val t = progress.value
            return current.oldContentHeight +
                (current.newContentHeight - current.oldContentHeight) * t
        }
        val info = gridState.layoutInfo
        if (info.visibleItemsInfo.isEmpty()) return 0f
        return layoutFor(
            entries = entries,
            columns = columns,
            viewportWidth = info.viewportSize.width,
            viewportHeight = info.viewportSize.height,
        ).contentHeight
    }
}

@Composable
fun rememberGridFlightController(gridState: LazyGridState): GridFlightController {
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    return remember(gridState, density) {
        GridFlightController(gridState, density, scope)
    }
}

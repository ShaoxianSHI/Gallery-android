package io.github.shaoxianshi.gallery.ui.grid

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput

/**
 * 双指捏合切列数的通用手势层。
 *
 * 照片网格与分组卡片网格共用同一套识别与消费逻辑：
 * - 第一次用 10% 缩放、之后每档 20% 的阈值由 [GridPinchController] 负责；
 * - **一旦识别为捏合，到整组手势结束的所有指针位移都消费掉**。
 *   只消费“两指同时按下且 zoom 变化”的帧不够：先抬起一根手指后，剩下那根
 *   会被 LazyGrid 当成拖动并甩出 fling，滚动条就会跟着跳一下。
 */
@Composable
internal fun rememberGridPinchGesture(
    minColumns: Int,
    maxColumns: Int,
    columns: () -> Int,
    onStep: (Int) -> Unit,
    canStep: () -> Boolean = { true },
    active: () -> Boolean = { true },
): Modifier {
    val currentColumns by rememberUpdatedState(columns)
    val currentOnStep by rememberUpdatedState(onStep)
    val currentCanStep by rememberUpdatedState(canStep)
    val currentActive by rememberUpdatedState(active)
    val controller = remember(minColumns, maxColumns) {
        GridPinchController(minColumns, maxColumns)
    }
    return Modifier.pointerInput(controller) {
        awaitEachGesture {
            awaitFirstDown(requireUnconsumed = false)
            controller.begin()
            var pinchActive = false
            do {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                if (event.changes.count { it.pressed } >= 2 && currentActive()) {
                    pinchActive = true
                    val zoom = event.calculateZoom()
                    if (zoom != 1f) {
                        val next = controller.next(
                            currentColumns = currentColumns(),
                            zoom = zoom,
                            canStep = currentCanStep(),
                        )
                        if (next != null) currentOnStep(next)
                    }
                }
                if (pinchActive) {
                    event.changes.forEach { it.consume() }
                }
            } while (event.changes.any { it.pressed })
        }
    }
}

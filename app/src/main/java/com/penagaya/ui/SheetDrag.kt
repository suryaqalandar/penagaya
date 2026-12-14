package com.penagaya.ui

import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.Velocity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * Geser-tutup panel bawah yang mengikuti jari secara langsung.
 *
 * Panel hanya digeser (translationY), tingginya tidak diubah, sehingga tidak ada efek mantul.
 * Saat jari dilepas: bila sudah turun ≥ 25% atau diusap cepat ke bawah → panel meluncur turun lalu
 * ditutup; selain itu kembali ke atas dengan pegas tanpa pantulan.
 * Bisa digeser dari area atas panel ([handle]) maupun dari isi yang sudah tergulir ke paling atas.
 */
@Stable
class SheetDragController internal constructor(
    private val scope: CoroutineScope,
    private val onDismiss: () -> Unit
) {
    var offset by mutableFloatStateOf(0f)
        private set
    private var heightPx by mutableFloatStateOf(0f)
    private var job: Job? = null
    private var closing = false

    /** 0 = terbuka penuh, 1 = tertutup (untuk meredupkan latar). */
    val progress: Float get() = if (heightPx <= 0f) 0f else (offset / heightPx).coerceIn(0f, 1f)

    fun dragBy(delta: Float) {
        if (closing) return
        job?.cancel()
        offset = (offset + delta).coerceAtLeast(0f)
    }

    fun settle(velocity: Float) {
        if (closing) return
        val fastDown = velocity > FLING_CLOSE_VELOCITY
        val farEnough = offset > heightPx * CLOSE_FRACTION && velocity > -FLING_CLOSE_VELOCITY
        job?.cancel()
        if (offset == 0f && !fastDown) return
        if (fastDown || farEnough) {
            closing = true
            job = scope.launch {
                val target = heightPx.coerceAtLeast(offset + 1f)
                val remaining = ((target - offset) / target).coerceIn(0f, 1f)
                animate(offset, target, animationSpec = tween((90 + 160 * remaining).toInt(), easing = FastOutLinearInEasing)) { v, _ -> offset = v }
                onDismiss()
            }
        } else {
            job = scope.launch {
                animate(
                    offset, 0f, velocity,
                    spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow)
                ) { v, _ -> offset = v }
            }
        }
    }

    internal fun onHeight(h: Int) { heightPx = h.toFloat() }

    /** Isi panel: geser ke bawah saat isi sudah di paling atas ikut menurunkan panel. */
    val nestedScrollConnection = object : NestedScrollConnection {
        override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
            if (available.y < 0f && offset > 0f) {
                val used = maxOf(available.y, -offset)
                dragBy(used)
                return Offset(0f, used)
            }
            return Offset.Zero
        }

        override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
            if (available.y > 0f && source == NestedScrollSource.UserInput) {
                dragBy(available.y)
                return Offset(0f, available.y)
            }
            return Offset.Zero
        }

        override suspend fun onPreFling(available: Velocity): Velocity {
            if (offset > 0f) {
                settle(available.y)
                return available
            }
            return Velocity.Zero
        }
    }

    companion object {
        private const val CLOSE_FRACTION = 0.25f
        private const val FLING_CLOSE_VELOCITY = 1800f // px/detik
    }
}

@Composable
fun rememberSheetDragController(onDismiss: () -> Unit): SheetDragController {
    val scope = rememberCoroutineScope()
    val dismiss by rememberUpdatedState(onDismiss)
    return remember { SheetDragController(scope) { dismiss() } }
}

/** Dipasang pada wadah panel: menggeser panel mengikuti jari dan menangkap geseran dari isinya. */
fun Modifier.sheetDragContainer(controller: SheetDragController): Modifier = this
    .onSizeChanged { controller.onHeight(it.height) }
    .graphicsLayer { translationY = controller.offset }
    .nestedScroll(controller.nestedScrollConnection)

/** Area pegangan (atas panel): langsung mengikuti jari tanpa menunggu ambang sentuh panjang. */
@Composable
fun Modifier.sheetDragHandle(controller: SheetDragController): Modifier = this.draggable(
    state = rememberDraggableState { controller.dragBy(it) },
    orientation = Orientation.Vertical,
    onDragStopped = { velocity -> controller.settle(velocity) }
)

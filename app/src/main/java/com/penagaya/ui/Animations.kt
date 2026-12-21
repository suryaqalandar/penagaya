package com.penagaya.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Velocity
import kotlinx.coroutines.launch

enum class ButtonState { Pressed, Idle }

/**
 * Modifier kustom untuk memberikan efek pantulan (spring bounce) halus saat tombol ditekan.
 * Dapat dipasang pada komponen apa pun (Button, IconButton, Card, Box) tanpa mengganggu aksi onClick.
 */
fun Modifier.bouncePress(
    scaleDown: Float = 0.93f,
    enabled: Boolean = true
): Modifier = composed {
    if (!enabled) return@composed this

    var isPressed by remember { mutableStateOf(false) }

    val scale by animateFloatAsState(
        targetValue = if (isPressed) scaleDown else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "BouncePressScale"
    )

    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .pointerInput(enabled) {
            if (!enabled) return@pointerInput
            awaitPointerEventScope {
                while (true) {
                    awaitFirstDown(requireUnconsumed = false)
                    isPressed = true
                    waitForUpOrCancellation()
                    isPressed = false
                }
            }
        }
}

/**
 * Modifier kustom kombinasi efek pantulan (spring bounce) dan penanganan klik (onClick).
 * Sangat cocok untuk komponen Box, Row, Surface, atau Icon kustom.
 */
fun Modifier.bounceClick(
    enabled: Boolean = true,
    scaleDown: Float = 0.93f,
    shape: Shape? = null,
    onClick: () -> Unit
): Modifier = composed {
    val indication = LocalIndication.current
    // Urutan penting: skala dulu, baru bentuk (clip) dan efek sentuh, sehingga latar,
    // garis tepi, bayangan dan sorotan sentuh mengecil bersama dan sudutnya tetap pas.
    // Pasang bounceClick SEBELUM background/border/shadow pada rantai modifier.
    this
        .bouncePress(scaleDown = scaleDown, enabled = enabled)
        .then(if (shape != null) Modifier.clip(shape) else Modifier)
        .clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = indication,
            enabled = enabled,
            onClick = onClick
        )
}

/**
 * Modifier kustom untuk memberikan efek pantulan elastis (spring bounce overscroll)
 * saat container di-scroll ke atas dan ke bawah melewati batas.
 */
fun Modifier.bounceOverscroll(
    maxBounce: Float = 140f,
    dampingRatio: Float = Spring.DampingRatioMediumBouncy,
    stiffness: Float = Spring.StiffnessLow
): Modifier = composed {
    val coroutineScope = rememberCoroutineScope()
    val overscrollOffset = remember { Animatable(0f) }

    val nestedScrollConnection = remember {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                val current = overscrollOffset.value
                if (current > 0f && available.y < 0f) {
                    val toConsume = available.y.coerceAtLeast(-current)
                    coroutineScope.launch {
                        overscrollOffset.snapTo(current + toConsume)
                    }
                    return Offset(0f, toConsume)
                } else if (current < 0f && available.y > 0f) {
                    val toConsume = available.y.coerceAtMost(-current)
                    coroutineScope.launch {
                        overscrollOffset.snapTo(current + toConsume)
                    }
                    return Offset(0f, toConsume)
                }
                return Offset.Zero
            }

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                if (available.y != 0f) {
                    val resistance = 0.35f
                    val newOffset = (overscrollOffset.value + available.y * resistance)
                        .coerceIn(-maxBounce, maxBounce)
                    coroutineScope.launch {
                        overscrollOffset.snapTo(newOffset)
                    }
                    return Offset(0f, available.y)
                }
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (overscrollOffset.value != 0f) {
                    overscrollOffset.animateTo(
                        targetValue = 0f,
                        animationSpec = spring(
                            dampingRatio = dampingRatio,
                            stiffness = stiffness
                        )
                    )
                }
                return Velocity.Zero
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                if (overscrollOffset.value != 0f) {
                    overscrollOffset.animateTo(
                        targetValue = 0f,
                        animationSpec = spring(
                            dampingRatio = dampingRatio,
                            stiffness = stiffness
                        )
                    )
                }
                return Velocity.Zero
            }
        }
    }

    this
        .nestedScroll(nestedScrollConnection)
        .graphicsLayer {
            translationY = overscrollOffset.value
        }
        .pointerInput(Unit) {
            awaitPointerEventScope {
                while (true) {
                    awaitFirstDown(requireUnconsumed = false)
                    waitForUpOrCancellation()
                    if (overscrollOffset.value != 0f) {
                        coroutineScope.launch {
                            overscrollOffset.animateTo(
                                0f,
                                spring(dampingRatio = dampingRatio, stiffness = stiffness)
                            )
                        }
                    }
                }
            }
        }
}

/**
 * Memudarkan tepi atas konten yang digulir: isi daftar tampak menghilang perlahan (kabur)
 * sebelum menyentuh elemen diam di atasnya. Hanya aktif bila daftar sudah tergulir.
 */
fun Modifier.fadingTopEdge(
    enabled: Boolean,
    fadeHeight: androidx.compose.ui.unit.Dp = 14.dp
): Modifier = composed {
    val alpha by animateFloatAsState(if (enabled) 1f else 0f, label = "FadingTopEdge")
    this
        .graphicsLayer { compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.Offscreen }
        .drawWithContent {
            drawContent()
            if (alpha > 0f) {
                val h = fadeHeight.toPx().coerceAtMost(size.height)
                drawRect(
                    brush = androidx.compose.ui.graphics.Brush.verticalGradient(
                        0f to androidx.compose.ui.graphics.Color.Black.copy(alpha = 1f - alpha),
                        1f to androidx.compose.ui.graphics.Color.Black,
                        startY = 0f,
                        endY = h
                    ),
                    size = androidx.compose.ui.geometry.Size(size.width, h),
                    blendMode = androidx.compose.ui.graphics.BlendMode.DstIn
                )
            }
        }
}

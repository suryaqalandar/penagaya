package com.penagaya.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.IndicationNodeFactory
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.node.DrawModifierNode
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * A lightweight touch-following glow for Compose click targets.
 * The glow is brief and translucent so labels and icons remain legible.
 */
data class NeonTouchIndication(
    private val color: Color
) : IndicationNodeFactory {
    override fun create(interactionSource: InteractionSource): Modifier.Node =
        NeonTouchNode(color, interactionSource)
}

private class NeonTouchNode(
    private val color: Color,
    private val interactionSource: InteractionSource
) : Modifier.Node(), DrawModifierNode {
    private var pressPosition = Offset.Zero
    private val progress = Animatable(0f)
    private val glowAlpha = Animatable(0f)
    private var pressAnimation: Job? = null
    private var releaseAnimation: Job? = null

    override fun onAttach() {
        coroutineScope.launch {
            interactionSource.interactions.collect { interaction ->
                when (interaction) {
                    is PressInteraction.Press -> animatePress(interaction.pressPosition)
                    is PressInteraction.Release,
                    is PressInteraction.Cancel -> animateRelease()
                }
            }
        }
    }

    private fun animatePress(position: Offset) {
        pressAnimation?.cancel()
        releaseAnimation?.cancel()
        pressAnimation = coroutineScope.launch {
            pressPosition = position
            progress.snapTo(0f)
            glowAlpha.snapTo(1f)
            progress.animateTo(1f, animationSpec = tween(durationMillis = 360))
        }
    }

    private fun animateRelease() {
        releaseAnimation?.cancel()
        releaseAnimation = coroutineScope.launch {
            pressAnimation?.join()
            glowAlpha.animateTo(0f, animationSpec = tween(durationMillis = 220))
            progress.snapTo(0f)
        }
    }

    override fun ContentDrawScope.draw() {
        drawContent()
        val alpha = glowAlpha.value
        if (alpha <= 0f || size.minDimension <= 0f) return

        val radius = size.minDimension * (0.35f + progress.value * 1.15f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    color.copy(alpha = 0.28f * alpha),
                    color.copy(alpha = 0.12f * alpha),
                    Color.Transparent
                ),
                center = pressPosition,
                radius = radius
            ),
            radius = radius,
            center = pressPosition
        )
    }
}

package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.sin

private data class BarHarmonics(
    val k1: Int,
    val phase1: Float,
    val k2: Int,
    val phase2: Float,
    val restScale: Float
)

private val DEFAULT_HARMONICS = listOf(
    BarHarmonics(k1 = 2, phase1 = 0.2f, k2 = 5, phase2 = 1.1f, restScale = 0.26f),
    BarHarmonics(k1 = 3, phase1 = 1.4f, k2 = 4, phase2 = 0.5f, restScale = 0.36f),
    BarHarmonics(k1 = 2, phase1 = 2.6f, k2 = 6, phase2 = 0.9f, restScale = 0.30f),
    BarHarmonics(k1 = 4, phase1 = 0.8f, k2 = 3, phase2 = 2.1f, restScale = 0.38f),
    BarHarmonics(k1 = 2, phase1 = 3.9f, k2 = 5, phase2 = 2.7f, restScale = 0.24f)
)

@Composable
fun WaveformAnimation(
    isPlaying: Boolean,
    modifier: Modifier = Modifier,
    barCount: Int = 5,
    barWidth: Dp = 2.5.dp,
    barSpacing: Dp = 2.dp,
    maxHeight: Dp = 15.dp,
    barColor: Color = Color(0xFFFA586A)
) {
    val safeCount = barCount.coerceAtLeast(1)
    val totalWidth = (barWidth * safeCount) + (barSpacing * (safeCount - 1).coerceAtLeast(0))

    // Smoothly eases equalizer activity between active playback (1f) and paused resting bars (0f)
    val activityState: State<Float> = animateFloatAsState(
        targetValue = if (isPlaying) 1f else 0f,
        animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing),
        label = "waveform_activity"
    )

    // Stop running the infinite frame loop once paused bars have finished settling
    val shouldAnimate by remember(isPlaying) {
        derivedStateOf { isPlaying || activityState.value > 0.01f }
    }

    val phaseState: State<Float>? = if (shouldAnimate) {
        val infiniteTransition = rememberInfiniteTransition(label = "waveform_phase")
        infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = (2.0 * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 3600, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "phase"
        )
    } else {
        null
    }

    // Read animated values exclusively inside Canvas draw phase to avoid per-frame recompositions
    Canvas(
        modifier = modifier
            .width(totalWidth)
            .height(maxHeight)
    ) {
        val canvasHeight = size.height
        val widthPx = barWidth.toPx()
        val spacingPx = barSpacing.toPx()
        val cornerRadius = CornerRadius(widthPx / 2f, widthPx / 2f)

        val activity = activityState.value.coerceIn(0f, 1f)
        val phase = phaseState?.value ?: 0f
        val barAlpha = 0.50f + (0.50f * activity)
        val drawColor = barColor.copy(alpha = barAlpha)

        for (i in 0 until safeCount) {
            val harmonic = DEFAULT_HARMONICS[i % DEFAULT_HARMONICS.size]
            val activeScale = if (activity > 0.001f) {
                val wave = 0.55f * sin((harmonic.k1 * phase) + harmonic.phase1) +
                    0.45f * sin((harmonic.k2 * phase) + harmonic.phase2)
                // Map [-1, 1] -> [0.24, 1.0]
                val normalized = (wave + 1f) * 0.5f
                0.24f + (0.76f * normalized)
            } else {
                harmonic.restScale
            }

            val blendedScale = harmonic.restScale + ((activeScale - harmonic.restScale) * activity)
            val currentBarHeight = (canvasHeight * blendedScale).coerceIn(widthPx, canvasHeight)
            val left = i * (widthPx + spacingPx)
            val top = (canvasHeight - currentBarHeight) / 2f

            drawRoundRect(
                color = drawColor,
                topLeft = Offset(left, top),
                size = Size(widthPx, currentBarHeight),
                cornerRadius = cornerRadius
            )
        }
    }
}

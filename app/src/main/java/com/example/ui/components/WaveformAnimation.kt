package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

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
    val totalWidth = (barWidth * barCount) + (barSpacing * (barCount - 1))

    if (!isPlaying) {
        // Static resting bars when paused to consume zero animation CPU
        Canvas(
            modifier = modifier
                .width(totalWidth)
                .height(maxHeight)
        ) {
            val canvasHeight = size.height
            val widthPx = barWidth.toPx()
            val spacingPx = barSpacing.toPx()
            val corner = CornerRadius(widthPx / 2f, widthPx / 2f)
            val barH = widthPx * 1.4f
            val top = (canvasHeight - barH) / 2f
            for (i in 0 until barCount) {
                drawRoundRect(
                    color = barColor.copy(alpha = 0.45f),
                    topLeft = Offset(i * (widthPx + spacingPx), top),
                    size = Size(widthPx, barH),
                    cornerRadius = corner
                )
            }
        }
        return
    }

    val infiniteTransition = rememberInfiniteTransition(label = "waveform_anim")

    val h1 by infiniteTransition.animateFloat(
        initialValue = 0.25f,
        targetValue = 0.90f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 420, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "h1"
    )
    val h2 by infiniteTransition.animateFloat(
        initialValue = 0.85f,
        targetValue = 0.30f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 340, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "h2"
    )
    val h3 by infiniteTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 490, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "h3"
    )
    val h4 by infiniteTransition.animateFloat(
        initialValue = 0.75f,
        targetValue = 0.22f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 390, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "h4"
    )
    val h5 by infiniteTransition.animateFloat(
        initialValue = 0.30f,
        targetValue = 0.80f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 450, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "h5"
    )

    val heights = listOf(h1, h2, h3, h4, h5)

    Canvas(
        modifier = modifier
            .width(totalWidth)
            .height(maxHeight)
    ) {
        val canvasHeight = size.height
        val widthPx = barWidth.toPx()
        val spacingPx = barSpacing.toPx()
        val cornerRadius = CornerRadius(widthPx / 2f, widthPx / 2f)

        for (i in 0 until barCount) {
            val scale = heights[i % heights.size]
            val currentBarHeight = (canvasHeight * scale).coerceAtLeast(widthPx)
            val left = i * (widthPx + spacingPx)
            val top = (canvasHeight - currentBarHeight) / 2f

            drawRoundRect(
                color = barColor,
                topLeft = Offset(left, top),
                size = Size(widthPx, currentBarHeight),
                cornerRadius = cornerRadius
            )
        }
    }
}

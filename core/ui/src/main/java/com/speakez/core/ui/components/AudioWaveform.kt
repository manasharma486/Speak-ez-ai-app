package com.speakez.core.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.sin

/**
 * Audio waveform visualization that animates during recording.
 * Shows amplitude bars that respond to audio input levels.
 */
@Composable
fun AudioWaveform(
    amplitudes: List<Float> = emptyList(),
    isRecording: Boolean = false,
    modifier: Modifier = Modifier,
    barColor: Color = MaterialTheme.colorScheme.primary,
    barCount: Int = 40
) {
    val infiniteTransition = rememberInfiniteTransition(label = "waveform")
    val animationPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 2f * Math.PI.toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(2000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "phase"
    )

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(80.dp)
    ) {
        val barWidth = size.width / (barCount * 2f)
        val maxBarHeight = size.height * 0.8f
        val centerY = size.height / 2f

        for (i in 0 until barCount) {
            val amplitude = if (amplitudes.isNotEmpty() && i < amplitudes.size) {
                amplitudes[i]
            } else if (isRecording) {
                // Generate animated wave pattern when recording but no amplitude data
                val wave1 = sin(animationPhase + i * 0.3f) * 0.4f
                val wave2 = sin(animationPhase * 1.5f + i * 0.2f) * 0.3f
                val wave3 = sin(animationPhase * 0.7f + i * 0.5f) * 0.2f
                abs(wave1 + wave2 + wave3).coerceIn(0.1f, 1f)
            } else {
                // Idle state — small bars
                0.05f + (sin(i * 0.5f) * 0.03f)
            }

            val barHeight = maxBarHeight * amplitude
            val x = i * (barWidth * 2) + barWidth / 2

            drawRoundRect(
                color = barColor.copy(alpha = 0.3f + amplitude * 0.7f),
                topLeft = Offset(x, centerY - barHeight / 2),
                size = Size(barWidth, barHeight),
                cornerRadius = CornerRadius(barWidth / 2)
            )
        }
    }
}

package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.CricketTheme
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private data class SparkleOrb(
    val xFrac: Float,
    val yFrac: Float,
    val baseRadius: Float,
    val phaseOffset: Float,
    val colorIndex: Int
)

/**
 * Full-screen colorful animated stadium aurora background with drifting gradient orbs,
 * diagonal floodlight shimmer beams, subtle pitch geometry, and twinkling sparkles.
 * Runs cleanly on GPU Canvas and harmonizes with both Dark Stadium and Light Pitch themes.
 */
@Composable
fun AnimatedStadiumBackground(
    modifier: Modifier = Modifier,
    intensity: Float = 1f,
    content: @Composable BoxScope.() -> Unit
) {
    val accents = CricketTheme.accents
    val isDark = accents.isDark
    val baseBg = MaterialTheme.colorScheme.background

    val transition = rememberInfiniteTransition(label = "stadium_aurora")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 14000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "aurora_phase"
    )
    val twinkle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "sparkle_twinkle"
    )

    val sparkles = remember {
        val rng = Random(2026)
        List(18) {
            SparkleOrb(
                xFrac = rng.nextFloat(),
                yFrac = rng.nextFloat() * 0.85f,
                baseRadius = 2.5f + rng.nextFloat() * 4.5f,
                phaseOffset = rng.nextFloat() * 6.28f,
                colorIndex = rng.nextInt(4)
            )
        }
    }

    val orbAlpha = (if (isDark) 0.30f else 0.25f) * intensity
    val beamAlpha = (if (isDark) 0.10f else 0.08f) * intensity
    val lineAlpha = (if (isDark) 0.07f else 0.08f) * intensity

    val orbColors = listOf(
        accents.emerald,
        accents.fourBlue,
        accents.sixMagenta,
        accents.gold
    )

    val backgroundBrush = if (isDark) {
        Brush.verticalGradient(
            listOf(Color(0xFF06101B), Color(0xFF0A1D2C), Color(0xFF141129))
        )
    } else {
        Brush.verticalGradient(
            listOf(Color(0xFFE7F5FF), Color(0xFFFFF6EA), Color(0xFFE9FAF1))
        )
    }

    Box(modifier = modifier.fillMaxSize().background(backgroundBrush)) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Soft multi-color drifting aurora orbs
            val orb1 = Offset(
                x = w * (0.18f + 0.14f * cos(phase)),
                y = h * (0.16f + 0.10f * sin(phase * 0.8f))
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(accents.emerald.copy(alpha = orbAlpha), Color.Transparent),
                    center = orb1,
                    radius = w * 0.72f
                ),
                radius = w * 0.72f,
                center = orb1
            )

            val orb2 = Offset(
                x = w * (0.86f + 0.12f * sin(phase * 0.9f)),
                y = h * (0.28f + 0.14f * cos(phase))
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(accents.fourBlue.copy(alpha = orbAlpha * 0.92f), Color.Transparent),
                    center = orb2,
                    radius = w * 0.68f
                ),
                radius = w * 0.68f,
                center = orb2
            )

            val orb3 = Offset(
                x = w * (0.72f + 0.18f * cos(phase + 2.1f)),
                y = h * (0.78f + 0.08f * sin(phase + 1.2f))
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(accents.sixMagenta.copy(alpha = orbAlpha * 0.72f), Color.Transparent),
                    center = orb3,
                    radius = w * 0.62f
                ),
                radius = w * 0.62f,
                center = orb3
            )

            val orb4 = Offset(
                x = w * (0.16f + 0.16f * sin(phase + 3.4f)),
                y = h * (0.72f + 0.10f * cos(phase + 2.7f))
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(accents.gold.copy(alpha = orbAlpha * 0.58f), Color.Transparent),
                    center = orb4,
                    radius = w * 0.56f
                ),
                radius = w * 0.56f,
                center = orb4
            )

            // Diagonal stadium light sweep beams
            val sweepShift = w * 0.12f * sin(phase)
            drawLine(
                brush = Brush.linearGradient(
                    colors = listOf(accents.cyanGlow.copy(alpha = beamAlpha), Color.Transparent),
                    start = Offset(sweepShift, 0f),
                    end = Offset(w * 0.75f + sweepShift, h * 0.65f)
                ),
                start = Offset(sweepShift, 0f),
                end = Offset(w * 0.75f + sweepShift, h * 0.65f),
                strokeWidth = 90f
            )
            drawLine(
                brush = Brush.linearGradient(
                    colors = listOf(accents.gold.copy(alpha = beamAlpha * 0.85f), Color.Transparent),
                    start = Offset(w - sweepShift, 0f),
                    end = Offset(w * 0.2f - sweepShift, h * 0.58f)
                ),
                start = Offset(w - sweepShift, 0f),
                end = Offset(w * 0.2f - sweepShift, h * 0.58f),
                strokeWidth = 72f
            )

            // Subtle cricket field boundary arc near lower-middle
            drawCircle(
                color = accents.emerald.copy(alpha = lineAlpha),
                radius = w * 0.58f,
                center = Offset(w / 2f, h * 0.96f),
                style = Stroke(width = 2.5f)
            )
            drawCircle(
                color = accents.cyanGlow.copy(alpha = lineAlpha * 0.8f),
                radius = w * 0.34f,
                center = Offset(w / 2f, h * 0.96f),
                style = Stroke(width = 1.8f)
            )

            // Twinkling bokeh sparkles
            sparkles.forEach { s ->
                val pulse = 0.35f + 0.65f * ((sin(phase * 2f + s.phaseOffset) + 1f) / 2f)
                val alpha = (if (isDark) 0.42f else 0.26f) * pulse * (0.7f + 0.3f * twinkle) * intensity
                val cy = h * s.yFrac + 10f * sin(phase + s.phaseOffset)
                drawCircle(
                    color = orbColors[s.colorIndex % orbColors.size].copy(alpha = alpha),
                    radius = s.baseRadius * (0.75f + 0.5f * pulse),
                    center = Offset(w * s.xFrac, cy)
                )
            }
        }
        content()
    }
}

/**
 * Pulsing live indicator dot for live match headers and broadcasting badges.
 */
@Composable
fun LivePulseDot(
    color: Color,
    size: Dp = 8.dp,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "live_dot")
    val scale by transition.animateFloat(
        initialValue = 0.78f,
        targetValue = 1.35f,
        animationSpec = infiniteRepeatable(tween(800), RepeatMode.Reverse),
        label = "dot_scale"
    )
    val alpha by transition.animateFloat(
        initialValue = 0.45f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(800), RepeatMode.Reverse),
        label = "dot_alpha"
    )
    Box(
        modifier = modifier
            .size(size)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                this.alpha = alpha
            }
            .clip(CircleShape)
            .background(color)
    )
}

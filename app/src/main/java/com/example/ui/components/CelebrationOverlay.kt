package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.CelebrationEvent
import com.example.model.CelebrationType
import com.example.ui.theme.ChampionshipGold
import com.example.ui.theme.CyanGlow
import com.example.ui.theme.ElectricMagenta
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.RoyalBlueFour
import com.example.ui.theme.SunsetOrange
import com.example.ui.theme.WicketCrimson
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private data class ParticleSpec(
    val angleRad: Float,
    val speed: Float,
    val radius: Float,
    val color: Color,
    val isRect: Boolean,
    val spin: Float
)

@Composable
fun CelebrationOverlay(
    event: CelebrationEvent?,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val progress = remember(event?.id) { Animatable(0f) }
    val pulse = remember(event?.id) { Animatable(0.4f) }

    val particles = remember(event?.id) {
        val palette = when (event?.type) {
            CelebrationType.FOUR -> listOf(RoyalBlueFour, CyanGlow, Color.White, EmeraldPrimary)
            CelebrationType.SIX -> listOf(ChampionshipGold, ElectricMagenta, SunsetOrange, Color.White, CyanGlow)
            CelebrationType.WICKET -> listOf(WicketCrimson, SunsetOrange, ChampionshipGold, Color.White)
            CelebrationType.FREE_HIT -> listOf(ChampionshipGold, SunsetOrange, EmeraldPrimary)
            CelebrationType.MATCH_WON, CelebrationType.CENTURY, CelebrationType.FIFTY ->
                listOf(ChampionshipGold, EmeraldPrimary, RoyalBlueFour, ElectricMagenta, SunsetOrange, CyanGlow)
            else -> listOf(EmeraldPrimary, CyanGlow, ChampionshipGold)
        }
        val count = when (event?.type) {
            CelebrationType.SIX, CelebrationType.MATCH_WON, CelebrationType.CENTURY -> 58
            CelebrationType.FOUR, CelebrationType.WICKET, CelebrationType.FIFTY -> 40
            else -> 24
        }
        val rng = Random(event?.id ?: 7L)
        List(count) {
            ParticleSpec(
                angleRad = (rng.nextFloat() * 2f * PI).toFloat(),
                speed = 0.25f + rng.nextFloat() * 0.95f,
                radius = 6f + rng.nextFloat() * 14f,
                color = palette[rng.nextInt(palette.size)],
                isRect = rng.nextBoolean(),
                spin = (rng.nextFloat() - 0.5f) * 540f
            )
        }
    }

    LaunchedEffect(event?.id) {
        if (event != null) {
            progress.snapTo(0f)
            pulse.snapTo(0.35f)
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 1500, easing = FastOutSlowInEasing)
            )
        }
    }
    LaunchedEffect(event?.id) {
        if (event != null) {
            pulse.animateTo(
                targetValue = 1f,
                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium)
            )
        }
    }

    AnimatedVisibility(
        visible = event != null,
        enter = fadeIn(tween(150)) + scaleIn(
            initialScale = 0.7f,
            animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMedium)
        ),
        exit = fadeOut(tween(260)) + scaleOut(targetScale = 1.15f, animationSpec = tween(260)),
        modifier = modifier.fillMaxSize()
    ) {
        val current = event ?: return@AnimatedVisibility
        val (accentStart, accentEnd, bigGlyph) = when (current.type) {
            CelebrationType.FOUR -> Triple(RoyalBlueFour, CyanGlow, "4")
            CelebrationType.SIX -> Triple(ElectricMagenta, ChampionshipGold, "6")
            CelebrationType.WICKET -> Triple(WicketCrimson, SunsetOrange, "W")
            CelebrationType.FREE_HIT -> Triple(SunsetOrange, ChampionshipGold, "FH")
            CelebrationType.FIFTY -> Triple(EmeraldPrimary, ChampionshipGold, "50")
            CelebrationType.CENTURY -> Triple(ChampionshipGold, ElectricMagenta, "100")
            CelebrationType.OVER_COMPLETE -> Triple(EmeraldPrimary, CyanGlow, "OV")
            CelebrationType.INNINGS_BREAK -> Triple(RoyalBlueFour, EmeraldPrimary, "IB")
            CelebrationType.MATCH_WON -> Triple(ChampionshipGold, EmeraldPrimary, "WIN")
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = (0.48f * (1f - progress.value * 0.45f)).coerceIn(0f, 0.55f)))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                ),
            contentAlignment = Alignment.Center
        ) {
            // Burst Canvas: expanding shockwave rings + colorful confetti particles
            Canvas(modifier = Modifier.fillMaxSize()) {
                val center = Offset(size.width / 2f, size.height * 0.44f)
                val maxDist = size.minDimension * 0.62f
                val t = progress.value
                val alphaFade = (1f - t).coerceIn(0f, 1f)

                // Dual shockwave rings
                drawCircle(
                    color = accentStart.copy(alpha = alphaFade * 0.7f),
                    radius = maxDist * t * 0.85f + 40f,
                    center = center,
                    style = Stroke(width = (16f * alphaFade).coerceAtLeast(2f))
                )
                drawCircle(
                    color = accentEnd.copy(alpha = alphaFade * 0.55f),
                    radius = maxDist * t * 0.55f + 20f,
                    center = center,
                    style = Stroke(width = (10f * alphaFade).coerceAtLeast(2f))
                )

                // Particles flying outward with subtle gravity
                particles.forEach { p ->
                    val dist = maxDist * p.speed * t
                    val px = center.x + cos(p.angleRad) * dist
                    val py = center.y + sin(p.angleRad) * dist + (t * t * 180f)
                    val color = p.color.copy(alpha = (1f - t * 0.92f).coerceIn(0f, 1f))
                    if (p.isRect) {
                        rotate(degrees = p.spin * t, pivot = Offset(px, py)) {
                            drawRect(
                                color = color,
                                topLeft = Offset(px - p.radius, py - p.radius * 0.5f),
                                size = Size(p.radius * 2f, p.radius)
                            )
                        }
                    } else {
                        drawCircle(color = color, radius = p.radius * (1f - t * 0.3f), center = Offset(px, py))
                    }
                }
            }

            // Kinetic Emblem Card
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .graphicsLayer {
                        val s = 0.85f + 0.15f * pulse.value
                        scaleX = s
                        scaleY = s
                    }
                    .padding(horizontal = 32.dp)
                    .clip(RoundedCornerShape(32.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(accentStart, accentEnd)
                        )
                    )
                    .padding(horizontal = 34.dp, vertical = 24.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(Color.Black.copy(alpha = 0.24f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = bigGlyph,
                        style = MaterialTheme.typography.displaySmall.copy(
                            fontSize = if (bigGlyph.length >= 3) 22.sp else 36.sp,
                            fontWeight = FontWeight.ExtraBold
                        ),
                        color = Color.White
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = current.title,
                    style = MaterialTheme.typography.headlineLarge.copy(
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.sp
                    ),
                    color = Color.White,
                    textAlign = TextAlign.Center
                )
                if (current.subtitle.isNotBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = current.subtitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White.copy(alpha = 0.92f),
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

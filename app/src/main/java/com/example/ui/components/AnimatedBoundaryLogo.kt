package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.CricketTheme
import kotlinx.coroutines.delay

/**
 * Animated text-free Cricket Scoring App crest logo based on the golden-orange sunset batsman emblem,
 * surrounded by a vibrant rotating sweep ring and subtle pulsing aura.
 */
@Composable
fun AnimatedBoundaryLogo(
    size: Dp = 44.dp,
    roundedSquare: Boolean = false,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "cricket_crest_logo")
    val orbitAngle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "logo_orbit"
    )
    val haloPulse by transition.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.07f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "logo_pulse"
    )
    val breathe by transition.animateFloat(
        initialValue = 0.97f,
        targetValue = 1.03f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "logo_breathe"
    )

    val outerShape = if (roundedSquare) RoundedCornerShape(size * 0.28f) else CircleShape
    val innerShape = if (roundedSquare) RoundedCornerShape(size * 0.24f) else CircleShape

    Box(
        modifier = modifier
            .size(size)
            .semantics { contentDescription = "Cricket Scoring App animated logo" },
        contentAlignment = Alignment.Center
    ) {
        // Warm colourful halo pulse matching the crest sunset + teal palette
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = haloPulse
                    scaleY = haloPulse
                }
                .clip(outerShape)
                .background(
                    Brush.radialGradient(
                        listOf(
                            Color(0xFFFFB300).copy(alpha = 0.48f),
                            Color(0xFFFF3D00).copy(alpha = 0.25f),
                            Color(0xFF00ACC1).copy(alpha = 0.16f),
                            Color.Transparent
                        )
                    )
                )
        )

        // Rotating colourful sweep ring around the emblem
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .padding(size * 0.03f)
        ) {
            val cx = this.size.width / 2f
            val cy = this.size.height / 2f
            val r = minOf(cx, cy)
            rotate(degrees = orbitAngle, pivot = Offset(cx, cy)) {
                drawCircle(
                    brush = Brush.sweepGradient(
                        colors = listOf(
                            Color(0xFFFFD600),
                            Color(0xFFFF5722),
                            Color(0xFFD50028),
                            Color(0xFF00ACC1),
                            Color(0xFF00C853),
                            Color(0xFFFFD600)
                        ),
                        center = Offset(cx, cy)
                    ),
                    radius = r,
                    style = Stroke(width = (r * 0.14f).coerceAtLeast(3f), cap = StrokeCap.Round)
                )
            }
        }

        // Crisp text-free crest image inside animated container
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(size * 0.10f)
                .graphicsLayer {
                    scaleX = breathe
                    scaleY = breathe
                }
                .clip(innerShape)
                .background(Color(0xFF0C1B2A))
                .border(1.dp, Color(0xFFFFD600).copy(alpha = 0.65f), innerShape),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(id = R.drawable.ic_cricket_crest_notext_1797780170690),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

/**
 * Reusable unified branded loading spinner using the animated text-free crest logo.
 * Use anywhere in the app where content is loading or syncing.
 */
@Composable
fun CricketLogoLoader(
    size: Dp = 56.dp,
    label: String? = null,
    modifier: Modifier = Modifier
) {
    val accents = CricketTheme.accents
    val transition = rememberInfiniteTransition(label = "cricket_loader_spin")
    val sweepAngle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "loader_arc"
    )
    val dotPulse by transition.animateFloat(
        initialValue = 0.4f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 650, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "loader_label_alpha"
    )

    Column(
        modifier = modifier.semantics { contentDescription = label ?: "Loading" },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier.size(size),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val stroke = (this.size.minDimension * 0.085f).coerceAtLeast(3f)
                drawArc(
                    brush = Brush.sweepGradient(
                        listOf(
                            Color(0xFFFFD600),
                            Color(0xFFFF5722),
                            Color(0xFF00C853),
                            Color(0xFF00B0FF),
                            Color(0xFFFFD600)
                        )
                    ),
                    startAngle = sweepAngle,
                    sweepAngle = 260f,
                    useCenter = false,
                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(size * 0.13f)
                    .clip(CircleShape)
                    .background(Color(0xFF0C1B2A))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ic_cricket_crest_notext_1797780170690),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
        if (!label.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Black),
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.72f + 0.28f * dotPulse),
                textAlign = TextAlign.Center
            )
        }
    }
}

/**
 * Full-screen colourful animated launch loading screen displayed briefly on app open
 * using the text-free batsman crest emblem.
 */
@Composable
fun CricketAppLaunchSplash(
    appTitle: String = "Cricket Scoring App",
    onFinished: () -> Unit
) {
    val accents = CricketTheme.accents
    val isDark = accents.isDark
    val transition = rememberInfiniteTransition(label = "launch_splash")
    val barProgress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "launch_bar"
    )
    val ringScale by transition.animateFloat(
        initialValue = 0.9f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ring_pulse"
    )

    LaunchedEffect(Unit) {
        delay(1700)
        onFinished()
    }

    val bgBrush = if (isDark) {
        Brush.verticalGradient(
            listOf(Color(0xFF071322), Color(0xFF0C2032), Color(0xFF1A102B))
        )
    } else {
        Brush.verticalGradient(
            listOf(Color(0xFFE3F4FF), Color(0xFFFFF4E3), Color(0xFFE8FAEF))
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bgBrush),
        contentAlignment = Alignment.Center
    ) {
        // Soft animated radial sunset glow behind emblem
        Box(
            modifier = Modifier
                .size(260.dp)
                .graphicsLayer {
                    scaleX = ringScale
                    scaleY = ringScale
                }
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        listOf(
                            Color(0xFFFF9800).copy(alpha = if (isDark) 0.30f else 0.28f),
                            Color(0xFF00C853).copy(alpha = if (isDark) 0.18f else 0.18f),
                            Color.Transparent
                        )
                    )
                )
        )

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 32.dp)
        ) {
            AnimatedBoundaryLogo(
                size = 152.dp,
                roundedSquare = false
            )
            Spacer(modifier = Modifier.height(26.dp))
            Text(
                text = appTitle,
                style = MaterialTheme.typography.headlineLarge.copy(
                    fontWeight = FontWeight.Black,
                    letterSpacing = 0.4.sp
                ),
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Live Match • Ball-by-Ball • Tournaments",
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(28.dp))
            Box(
                modifier = Modifier
                    .width(210.dp)
                    .height(8.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.onBackground.copy(alpha = 0.12f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.28f + 0.72f * barProgress)
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    Color(0xFF00BFA5),
                                    Color(0xFFFFD600),
                                    Color(0xFFFF5722),
                                    Color(0xFFE040FB)
                                )
                            )
                        )
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "Loading stadium & scores...",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = accents.noBallOrange
            )
        }
    }
}

package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.CricketTheme

/**
 * Animated live Win Probability meter adapting cleanly to both Light Mode and Dark Mode
 * with Royal/Sky Blue (Team A) vs Sunset Orange/Magenta (Team B).
 */
@Composable
fun WinProbabilityMeter(
    teamAName: String,
    teamBName: String,
    teamAPercent: Int,
    teamBPercent: Int,
    badgeLabel: String = "WIN %",
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    val isDark = CricketTheme.accents.isDark
    val clampedA = teamAPercent.coerceIn(0, 100)
    val clampedB = teamBPercent.coerceIn(0, 100)
    val targetFraction = (clampedA / 100f).coerceIn(0.05f, 0.95f)

    val animatedFraction by animateFloatAsState(
        targetValue = if (clampedA == 100) 1f else if (clampedA == 0) 0f else targetFraction,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 190f),
        label = "win_prob_split"
    )

    val infinite = rememberInfiniteTransition(label = "win_prob_glow")
    val pulseAlpha by infinite.animateFloat(
        initialValue = 0.65f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(tween(1100, easing = LinearEasing), RepeatMode.Reverse),
        label = "win_prob_pulse"
    )

    val teamAColor = if (isDark) Color(0xFF38BDF8) else Color(0xFF1565C0)
    val teamBColor = if (isDark) Color(0xFFFF8A3D) else Color(0xFFC2185B)
    val badgeAccent = if (isDark) Color(0xFFFFD54F) else Color(0xFFB45309)
    val cardBg = if (isDark) Color(0xFF0A1D33).copy(alpha = 0.92f) else Color(0xFFF3F8FF)
    val primaryText = if (isDark) Color.White else Color(0xFF06131F)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(if (compact) 12.dp else 16.dp))
            .background(cardBg)
            .border(
                width = 1.3.dp,
                brush = Brush.horizontalGradient(
                    listOf(teamAColor.copy(alpha = 0.75f * pulseAlpha), badgeAccent.copy(alpha = 0.55f), teamBColor.copy(alpha = 0.75f * pulseAlpha))
                ),
                shape = RoundedCornerShape(if (compact) 12.dp else 16.dp)
            )
            .padding(horizontal = if (compact) 10.dp else 14.dp, vertical = if (compact) 8.dp else 11.dp),
        verticalArrangement = Arrangement.spacedBy(if (compact) 5.dp else 7.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier.weight(1f)
            ) {
                AnimatedContent(
                    targetState = clampedA,
                    transitionSpec = { (scaleIn(initialScale = 0.8f) + fadeIn()).togetherWith(fadeOut()) },
                    label = "pct_a"
                ) { pct ->
                    Text(
                        text = "$pct%",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = if (compact) 14.sp else 17.sp,
                            fontWeight = FontWeight.Black
                        ),
                        color = teamAColor
                    )
                }
                Text(
                    text = teamAName,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = if (compact) 10.5.sp else 11.5.sp,
                        fontWeight = FontWeight.Black
                    ),
                    color = primaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Surface(
                color = badgeAccent.copy(alpha = if (isDark) 0.20f else 0.14f),
                shape = CircleShape,
                modifier = Modifier
                    .padding(horizontal = 4.dp)
                    .border(1.dp, badgeAccent.copy(alpha = 0.55f), CircleShape)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                ) {
                    Icon(Icons.Rounded.AutoGraph, null, tint = badgeAccent, modifier = Modifier.size(11.dp))
                    Text(
                        text = badgeLabel,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 0.5.sp
                        ),
                        color = badgeAccent
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.End),
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = teamBName,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = if (compact) 10.5.sp else 11.5.sp,
                        fontWeight = FontWeight.Black
                    ),
                    color = primaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                AnimatedContent(
                    targetState = clampedB,
                    transitionSpec = { (scaleIn(initialScale = 0.8f) + fadeIn()).togetherWith(fadeOut()) },
                    label = "pct_b"
                ) { pct ->
                    Text(
                        text = "$pct%",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = if (compact) 14.sp else 17.sp,
                            fontWeight = FontWeight.Black
                        ),
                        color = teamBColor
                    )
                }
            }
        }

        // Animated dual-team split progress bar
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(if (compact) 10.dp else 13.dp)
                .clip(CircleShape)
                .background(Brush.horizontalGradient(listOf(teamBColor, Color(0xFFFF6D00))))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(animatedFraction)
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .background(Brush.horizontalGradient(listOf(teamAColor, Color(0xFF00B0FF))))
            )
            if (clampedA in 1..99) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Start,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(modifier = Modifier.fillMaxWidth(animatedFraction))
                    Box(
                        modifier = Modifier
                            .size(if (compact) 10.dp else 13.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = pulseAlpha))
                    )
                }
            }
        }
    }
}

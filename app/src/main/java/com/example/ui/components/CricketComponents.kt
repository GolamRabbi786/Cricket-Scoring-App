package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.BallEvent
import com.example.model.ExtraType
import com.example.model.OverSummary
import com.example.ui.theme.CricketTheme

@Composable
fun AnimatedScoreTicker(
    runs: Int,
    wickets: Int,
    color: Color = Color.White,
    modifier: Modifier = Modifier
) {
    Row(verticalAlignment = Alignment.Bottom, modifier = modifier) {
        AnimatedContent(
            targetState = runs,
            transitionSpec = {
                (slideInVertically(spring(dampingRatio = 0.65f, stiffness = 360f)) { -it / 2 } + fadeIn(tween(150)))
                    .togetherWith(slideOutVertically(tween(120)) { it / 2 } + fadeOut(tween(100)))
            },
            label = "runs_ticker"
        ) { targetRuns ->
            Text(
                text = "$targetRuns",
                style = MaterialTheme.typography.displayLarge.copy(fontSize = 48.sp, fontWeight = FontWeight.ExtraBold),
                color = color
            )
        }
        Text(
            text = "/",
            style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold),
            color = color.copy(alpha = 0.65f),
            modifier = Modifier.padding(bottom = 6.dp, start = 2.dp, end = 2.dp)
        )
        AnimatedContent(
            targetState = wickets,
            transitionSpec = {
                (slideInVertically(spring(dampingRatio = 0.55f, stiffness = 400f)) { it / 2 } + fadeIn(tween(150)))
                    .togetherWith(slideOutVertically(tween(120)) { -it / 2 } + fadeOut(tween(100)))
            },
            label = "wickets_ticker"
        ) { targetWickets ->
            Text(
                text = "$targetWickets",
                style = MaterialTheme.typography.displayMedium.copy(fontSize = 36.sp, fontWeight = FontWeight.ExtraBold),
                color = if (targetWickets > 0) CricketTheme.accents.wicketRed else color.copy(alpha = 0.9f),
                modifier = Modifier.padding(bottom = 2.dp)
            )
        }
    }
}

@Composable
fun ScoringPadButton(
    label: String,
    subLabel: String? = null,
    gradientColors: List<Color>,
    contentColor: Color = Color.White,
    enabled: Boolean = true,
    height: Dp = 64.dp,
    tag: String = "",
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled) 0.94f else 1f,
        animationSpec = spring(dampingRatio = 0.52f, stiffness = Spring.StiffnessMedium),
        label = "pad_scale"
    )
    val pressOffsetY by animateFloatAsState(
        targetValue = if (isPressed && enabled) 4f else 0f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessHigh),
        label = "pad_offset"
    )
    val shape = RoundedCornerShape(12.dp)
    val ledgeColor = remember(gradientColors) {
        val last = gradientColors.lastOrNull() ?: Color.Black
        Color(
            red = (last.red * 0.55f).coerceIn(0f, 1f),
            green = (last.green * 0.55f).coerceIn(0f, 1f),
            blue = (last.blue * 0.55f).coerceIn(0f, 1f),
            alpha = 1f
        )
    }

    // Crisp tactile 3D box container with bottom depth ledge
    Box(
        modifier = modifier
            .then(if (tag.isNotBlank()) Modifier.testTag(tag) else Modifier)
            .minimumInteractiveComponentSize()
            .height(height)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                alpha = if (enabled) 1f else 0.40f
            }
            .clip(shape)
            .background(ledgeColor)
            .padding(bottom = 4.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(height - 4.dp)
                .graphicsLayer { translationY = pressOffsetY }
                .clip(shape)
                .background(Brush.verticalGradient(colors = gradientColors))
                .border(
                    width = 1.4.dp,
                    brush = Brush.verticalGradient(
                        listOf(
                            Color.White.copy(alpha = 0.55f),
                            Color.White.copy(alpha = 0.14f)
                        )
                    ),
                    shape = shape
                )
                .clickable(
                    enabled = enabled,
                    interactionSource = interactionSource,
                    indication = ripple(color = Color.White),
                    onClick = onClick
                ),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontWeight = FontWeight.Black,
                        fontSize = if (label.length > 2) 15.5.sp else 25.sp,
                        letterSpacing = 0.8.sp
                    ),
                    color = contentColor,
                    maxLines = 1
                )
                if (!subLabel.isNullOrBlank()) {
                    Text(
                        text = subLabel,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.5.sp
                        ),
                        color = contentColor.copy(alpha = 0.94f),
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
fun BallChip(
    label: String,
    isWicket: Boolean,
    isFour: Boolean,
    isSix: Boolean,
    extraType: ExtraType,
    modifier: Modifier = Modifier
) {
    val accents = CricketTheme.accents
    val bgBrush = when {
        isWicket -> Brush.linearGradient(listOf(Color(0xFFC50026), Color(0xFFFF1744)))
        isSix -> Brush.linearGradient(listOf(Color(0xFFC2185B), Color(0xFFFF6D00)))
        isFour -> Brush.linearGradient(listOf(Color(0xFF0D47A1), Color(0xFF0091EA)))
        extraType == ExtraType.WIDE -> Brush.linearGradient(listOf(Color(0xFF5E35B1), Color(0xFF7C4DFF)))
        extraType == ExtraType.NO_BALL -> Brush.linearGradient(listOf(Color(0xFFD84315), Color(0xFFFF8F00)))
        extraType == ExtraType.BYE || extraType == ExtraType.LEG_BYE -> Brush.linearGradient(listOf(Color(0xFF00695C), Color(0xFF00897B)))
        label == "0" -> Brush.linearGradient(listOf(Color(0xFF334155), Color(0xFF475569)))
        else -> Brush.linearGradient(listOf(Color(0xFF007E33), Color(0xFF00A854)))
    }
    val borderColor = when {
        isSix -> Color(0xFFFFD600)
        isWicket -> Color(0xFFFFD600)
        isFour -> Color(0xFF80D8FF)
        else -> Color.White.copy(alpha = 0.65f)
    }
    val boxShape = RoundedCornerShape(10.dp)

    Box(
        modifier = modifier
            .height(36.dp)
            .clip(boxShape)
            .background(bgBrush)
            .border(
                width = if (isSix || isWicket || isFour) 1.8.dp else 1.2.dp,
                color = borderColor,
                shape = boxShape
            )
            .padding(horizontal = if (label.length <= 2) 11.dp else 9.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(
                fontSize = if (label.length <= 2) 13.5.sp else 11.5.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 0.2.sp
            ),
            color = Color.White,
            maxLines = 1
        )
    }
}

@Composable
fun BallChipFromEvent(ball: BallEvent, modifier: Modifier = Modifier) {
    BallChip(
        label = ball.label.ifBlank { "${ball.totalRunsOnBall}" },
        isWicket = ball.wicket,
        isFour = ball.batRuns == 4 && !ball.wicket,
        isSix = ball.batRuns == 6 && !ball.wicket,
        extraType = ball.extraType,
        modifier = modifier
    )
}

@Composable
fun TeamMonogram(
    name: String,
    accentColors: List<Color>,
    size: Dp = 44.dp,
    modifier: Modifier = Modifier
) {
    val initials = remember(name) {
        name.trim().split(" ")
            .filter { it.isNotBlank() }
            .take(2)
            .mapNotNull { it.firstOrNull()?.uppercaseChar() }
            .joinToString("")
            .ifEmpty { "TM" }
    }
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(size * 0.32f))
            .background(Brush.linearGradient(accentColors)),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = initials,
            style = MaterialTheme.typography.titleMedium.copy(
                fontWeight = FontWeight.ExtraBold,
                fontSize = (size.value * 0.34f).sp
            ),
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Clip
        )
    }
}

@Composable
fun ManhattanOversChart(
    overs: List<OverSummary>,
    modifier: Modifier = Modifier
) {
    val accents = CricketTheme.accents
    val barBg = MaterialTheme.colorScheme.surfaceContainerHighest
    val textColor = MaterialTheme.colorScheme.onSurfaceVariant

    if (overs.isEmpty()) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(120.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surfaceContainer),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "Over-by-over Manhattan chart appears after Over 1",
                style = MaterialTheme.typography.bodyMedium,
                color = textColor
            )
        }
        return
    }

    val maxRuns = (overs.maxOfOrNull { it.runs } ?: 6).coerceAtLeast(6)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .border(1.dp, accents.cardBorder.copy(alpha = 0.5f), RoundedCornerShape(20.dp))
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Manhattan • Runs per Over", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(Modifier.size(8.dp).clip(CircleShape).background(accents.wicketRed))
                Text("Wicket", style = MaterialTheme.typography.bodySmall, color = textColor)
            }
        }
        Spacer(modifier = Modifier.height(14.dp))
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(130.dp)
        ) {
            val count = overs.size
            val slotW = size.width / count.coerceAtLeast(1)
            val barW = (slotW * 0.62f).coerceIn(10f, 52f)
            val baseBottom = size.height - 8f
            val maxBarH = size.height - 30f

            // Baseline
            drawLine(
                color = barBg,
                start = Offset(0f, baseBottom),
                end = Offset(size.width, baseBottom),
                strokeWidth = 2f
            )

            overs.forEachIndexed { idx, over ->
                val ratio = over.runs.toFloat() / maxRuns.toFloat()
                val h = (ratio * maxBarH).coerceAtLeast(6f)
                val x = idx * slotW + (slotW - barW) / 2f
                val y = baseBottom - h
                val brush = when {
                    over.runs >= 15 -> Brush.verticalGradient(listOf(accents.sixGold, accents.noBallOrange))
                    over.runs >= 10 -> Brush.verticalGradient(listOf(accents.fourBlue, accents.cyanGlow))
                    else -> Brush.verticalGradient(listOf(accents.emerald, accents.emerald.copy(alpha = 0.65f)))
                }
                drawRoundRect(
                    brush = brush,
                    topLeft = Offset(x, y),
                    size = Size(barW, h),
                    cornerRadius = CornerRadius(10f, 10f)
                )
                // Wicket dots above bar
                repeat(over.wickets.coerceAtMost(4)) { wIdx ->
                    drawCircle(
                        color = accents.wicketRed,
                        radius = 7f,
                        center = Offset(x + barW / 2f, (y - 12f - wIdx * 16f).coerceAtLeast(8f))
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceAround
        ) {
            overs.forEach { over ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        "${over.runs}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        "O${over.overNumber}",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                        color = textColor
                    )
                }
            }
        }
    }
}

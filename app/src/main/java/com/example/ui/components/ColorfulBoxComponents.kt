package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.CricketTheme

/**
 * Cohesive vibrant 3D gradient palettes used across every screen in both Light and Dark mode.
 * Zero semi-transparent shadow bleed-through: every tile/banner/chip uses crisp opaque fills.
 */
object CricketPalettes {
    fun gold(isDark: Boolean): List<Color> =
        if (isDark) listOf(Color(0xFFD97706), Color(0xFFB45309))
        else listOf(Color(0xFFF59E0B), Color(0xFFEA580C))

    fun ocean(isDark: Boolean): List<Color> =
        if (isDark) listOf(Color(0xFF0891B2), Color(0xFF0369A1))
        else listOf(Color(0xFF06B6D4), Color(0xFF0284C7))

    fun emerald(isDark: Boolean): List<Color> =
        if (isDark) listOf(Color(0xFF059669), Color(0xFF047857))
        else listOf(Color(0xFF10B981), Color(0xFF0D9488))

    fun indigo(isDark: Boolean): List<Color> =
        if (isDark) listOf(Color(0xFF4F46E5), Color(0xFF3730A3))
        else listOf(Color(0xFF6366F1), Color(0xFF4338CA))

    fun berry(isDark: Boolean): List<Color> =
        if (isDark) listOf(Color(0xFFDB2777), Color(0xFF9D174D))
        else listOf(Color(0xFFEC4899), Color(0xFFC026D3))

    fun sunset(isDark: Boolean): List<Color> =
        if (isDark) listOf(Color(0xFFEA580C), Color(0xFF9A3412))
        else listOf(Color(0xFFF97316), Color(0xFFE11D48))

    fun royalBlue(isDark: Boolean): List<Color> =
        if (isDark) listOf(Color(0xFF1D4ED8), Color(0xFF1E3A8A))
        else listOf(Color(0xFF2563EB), Color(0xFF0284C7))

    fun crimson(isDark: Boolean): List<Color> =
        if (isDark) listOf(Color(0xFFDC2626), Color(0xFF991B1B))
        else listOf(Color(0xFFEF4444), Color(0xFFE11D48))

    fun violet(isDark: Boolean): List<Color> =
        if (isDark) listOf(Color(0xFF7C3AED), Color(0xFF5B21B6))
        else listOf(Color(0xFF8B5CF6), Color(0xFF6366F1))

    fun cycle(index: Int, isDark: Boolean): List<Color> = when (index % 6) {
        0 -> royalBlue(isDark)
        1 -> gold(isDark)
        2 -> emerald(isDark)
        3 -> indigo(isDark)
        4 -> berry(isDark)
        else -> sunset(isDark)
    }
}

private fun darkenForLedge(gradient: List<Color>, factor: Float = 0.56f): Color {
    val base = gradient.lastOrNull() ?: Color.Black
    return Color(
        red = (base.red * factor).coerceIn(0f, 1f),
        green = (base.green * factor).coerceIn(0f, 1f),
        blue = (base.blue * factor).coerceIn(0f, 1f),
        alpha = 1f
    )
}

@Composable
fun rememberShimmerProgress(durationMillis: Int = 3600): Float {
    val transition = rememberInfiniteTransition(label = "global_shimmer")
    val progress by transition.animateFloat(
        initialValue = -0.6f,
        targetValue = 1.6f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = durationMillis, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "global_shimmer_progress"
    )
    return progress
}

/**
 * Colorful 3D-ledged gradient banner card with subtle animated sheen & decorative highlight.
 */
@Composable
fun ColorfulBannerCard(
    gradient: List<Color>,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 22.dp,
    shimmerProgress: Float = rememberShimmerProgress(4200),
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val boxShape = RoundedCornerShape(cornerRadius)
    val ledge = remember(gradient) { darkenForLedge(gradient, 0.58f) }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(boxShape)
            .background(ledge)
            .padding(bottom = 4.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(boxShape)
                .background(Brush.linearGradient(gradient))
                .border(
                    width = 1.4.dp,
                    brush = Brush.verticalGradient(
                        listOf(Color.White.copy(alpha = 0.55f), Color.White.copy(alpha = 0.14f))
                    ),
                    shape = boxShape
                )
        ) {
            Canvas(modifier = Modifier.matchParentSize()) {
                drawCircle(
                    color = Color.White.copy(alpha = 0.12f),
                    radius = size.maxDimension * 0.38f,
                    center = Offset(size.width * 0.90f, size.height * 0.14f)
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.08f),
                    radius = size.maxDimension * 0.24f,
                    center = Offset(size.width * 0.10f, size.height * 0.92f)
                )
                val bandX = size.width * shimmerProgress
                val bandW = size.width * 0.36f
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(Color.Transparent, Color.White.copy(alpha = 0.16f), Color.Transparent),
                        start = Offset(bandX - bandW, 0f),
                        end = Offset(bandX + bandW, size.height)
                    )
                )
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(contentPadding),
                content = content
            )
        }
    }
}

/**
 * High-contrast solid card with a vibrant gradient ribbon header & glossy icon pill.
 * Zero muddy shadow bleed-through in Light Mode; crisp dark slate in Dark Mode.
 */
@Composable
fun ColorfulSectionBox(
    title: String,
    icon: ImageVector,
    headerGradient: List<Color>,
    modifier: Modifier = Modifier,
    trailing: @Composable (() -> Unit)? = null,
    bodyPadding: PaddingValues = PaddingValues(14.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val isDark = CricketTheme.accents.isDark
    val borderAccent = headerGradient.first()
    val cardShape = RoundedCornerShape(20.dp)
    val ledgeColor = remember(borderAccent, isDark) {
        if (isDark) Color(0xFF07111E) else borderAccent.copy(alpha = 0.22f)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(ledgeColor)
            .padding(bottom = 3.dp)
    ) {
        Surface(
            shape = cardShape,
            color = if (isDark) Color(0xFF0F2136) else Color.White,
            modifier = Modifier
                .fillMaxWidth()
                .border(
                    width = 1.4.dp,
                    color = borderAccent.copy(alpha = if (isDark) 0.55f else 0.42f),
                    shape = cardShape
                )
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Brush.horizontalGradient(headerGradient))
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color.White.copy(alpha = 0.24f))
                                .border(1.dp, Color.White.copy(alpha = 0.4f), RoundedCornerShape(8.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = title,
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Text(
                            text = title,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.Black,
                                fontSize = 12.5.sp,
                                letterSpacing = 0.4.sp
                            ),
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (trailing != null) {
                        trailing()
                    }
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bodyPadding),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    content = content
                )
            }
        }
    }
}

/**
 * Tactile 3D-ledged bouncy colorful choice chip replacing flat gray FilterChips & Tabs.
 */
@Composable
fun ColorfulChoiceChip(
    label: String,
    selected: Boolean,
    gradient: List<Color>,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    tag: String? = null
) {
    val isDark = CricketTheme.accents.isDark
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled) 0.93f else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMediumLow),
        label = "choice_chip_scale"
    )
    val accent = gradient.first()
    val chipShape = RoundedCornerShape(14.dp)
    val ledge = remember(selected, gradient, isDark) {
        if (selected) darkenForLedge(gradient, 0.58f)
        else if (isDark) Color(0xFF0A1626) else accent.copy(alpha = 0.16f)
    }
    val textColor by animateColorAsState(
        targetValue = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
        animationSpec = tween(180),
        label = "choice_chip_text"
    )

    Box(
        modifier = modifier
            .height(42.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                alpha = if (enabled) 1f else 0.45f
            }
            .clip(chipShape)
            .background(ledge)
            .padding(bottom = if (selected) 3.dp else 2.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(chipShape)
                .then(
                    if (selected) Modifier.background(Brush.horizontalGradient(gradient))
                    else Modifier.background(if (isDark) Color(0xFF13263E) else Color.White)
                )
                .border(
                    width = 1.3.dp,
                    color = if (selected) Color.White.copy(alpha = 0.45f)
                    else accent.copy(alpha = if (isDark) 0.55f else 0.42f),
                    shape = chipShape
                )
                .clickable(
                    enabled = enabled,
                    interactionSource = interactionSource,
                    indication = ripple(color = if (selected) Color.White else accent),
                    onClick = onClick
                )
                .then(if (tag != null) Modifier.testTag(tag) else Modifier)
                .padding(horizontal = 14.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (selected) Color.White else accent,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.Black,
                        fontSize = 12.sp
                    ),
                    color = textColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * Scrollable row of bouncy colorful gradient tabs.
 */
@Composable
fun ColorfulTabStrip(
    tabs: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    scrollable: Boolean = true,
    contentPadding: PaddingValues = PaddingValues(horizontal = 16.dp, vertical = 6.dp)
) {
    val isDark = CricketTheme.accents.isDark
    Row(
        modifier = modifier
            .fillMaxWidth()
            .then(if (scrollable) Modifier.horizontalScroll(rememberScrollState()) else Modifier)
            .padding(contentPadding),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        tabs.forEachIndexed { idx, title ->
            ColorfulChoiceChip(
                label = title,
                selected = selectedIndex == idx,
                gradient = CricketPalettes.cycle(idx, isDark),
                onClick = { onSelect(idx) },
                modifier = if (!scrollable) Modifier.weight(1f) else Modifier,
                tag = "colorful_tab_$idx"
            )
        }
    }
}

/**
 * Crisp 3D-ledged colorful stat box with solid card fill & bold colored gradient top strip.
 */
@Composable
fun ColorfulStatBox(
    label: String,
    value: String,
    gradient: List<Color>,
    modifier: Modifier = Modifier
) {
    val isDark = CricketTheme.accents.isDark
    val accent = gradient.first()
    val shape = RoundedCornerShape(16.dp)
    Box(
        modifier = modifier
            .clip(shape)
            .background(if (isDark) Color(0xFF07111E) else accent.copy(alpha = 0.16f))
            .padding(bottom = 3.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(if (isDark) Color(0xFF102238) else Color.White)
                .border(1.3.dp, accent.copy(alpha = if (isDark) 0.55f else 0.42f), shape),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .background(Brush.horizontalGradient(gradient))
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 9.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black, fontSize = 17.sp),
                    color = if (isDark) gradient.first().copy(alpha = 1f) else gradient.last(),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-0.1).sp
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * Glossy 3D-ledged colorful gradient action button with spring press bounce.
 */
@Composable
fun ColorfulActionButton(
    label: String,
    gradient: List<Color>,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    height: Dp = 48.dp,
    tag: String? = null
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled) 0.94f else 1f,
        animationSpec = spring(dampingRatio = 0.52f, stiffness = Spring.StiffnessMediumLow),
        label = "action_btn_scale"
    )
    val effectiveGradient = if (enabled) gradient else listOf(Color(0xFF94A3B8), Color(0xFF64748B))
    val ledge = remember(effectiveGradient) { darkenForLedge(effectiveGradient, 0.56f) }
    val shape = RoundedCornerShape(14.dp)

    Box(
        modifier = modifier
            .height(height)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                alpha = if (enabled) 1f else 0.65f
            }
            .clip(shape)
            .background(ledge)
            .padding(bottom = 3.5.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(shape)
                .background(Brush.horizontalGradient(effectiveGradient))
                .border(
                    width = 1.2.dp,
                    brush = Brush.verticalGradient(
                        listOf(Color.White.copy(alpha = 0.52f), Color.White.copy(alpha = 0.12f))
                    ),
                    shape = shape
                )
                .clickable(
                    enabled = enabled,
                    interactionSource = interactionSource,
                    indication = ripple(color = Color.White),
                    onClick = onClick
                )
                .then(if (tag != null) Modifier.testTag(tag) else Modifier)
                .padding(horizontal = 14.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                if (icon != null) {
                    Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                }
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Black),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * Small vivid pill badge for status/roles inside colorful cards.
 */
@Composable
fun ColorfulPillBadge(
    text: String,
    gradient: List<Color>,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null
) {
    Surface(
        shape = CircleShape,
        color = Color.Transparent,
        modifier = modifier
            .clip(CircleShape)
            .background(Brush.horizontalGradient(gradient))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(11.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp, fontWeight = FontWeight.Black),
                color = Color.White,
                maxLines = 1
            )
        }
    }
}

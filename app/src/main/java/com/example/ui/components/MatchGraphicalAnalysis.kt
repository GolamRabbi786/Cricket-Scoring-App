package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.DonutLarge
import androidx.compose.material.icons.rounded.ShowChart
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.CricketMatch
import com.example.model.ExtraType
import com.example.model.InningsState
import com.example.model.formatDecimal
import com.example.ui.theme.CricketTheme

data class TeamInningsSummary(
    val teamName: String,
    val runs: Int,
    val wickets: Int,
    val oversText: String,
    val runRate: Double,
    val legalBalls: Int,
    val dots: Int,
    val onesToThrees: Int,
    val fours: Int,
    val sixes: Int,
    val boundaryRuns: Int,
    val boundaryPct: Double,
    val extras: Int
)

data class WormOverPoint(
    val overNumber: Int, // 1-based
    val cumulativeRuns: Int,
    val overRuns: Int,
    val wicketsInOver: Int
)

data class PhaseMomentumItem(
    val label: String,
    val overRange: String,
    val runs: Int,
    val wickets: Int,
    val legalBalls: Int,
    val runRate: Double
)

/**
 * Pure Kotlin analytics calculator driving all Team, Innings, Over, and Ball graphical charts.
 */
object MatchAnalysisEngine {

    fun computeTeamSummary(inn: InningsState): TeamInningsSummary {
        val dots = inn.ballHistory.count { it.isLegal && it.totalRunsOnBall == 0 && !it.wicket }
        val onesToThrees = inn.ballHistory.count { it.extraType == ExtraType.NONE && it.batRuns in 1..3 && !it.wicket }
        val fours = inn.ballHistory.count { it.batRuns == 4 && !it.wicket }.takeIf { inn.ballHistory.isNotEmpty() }
            ?: inn.batterStats.values.sumOf { it.fours }
        val sixes = inn.ballHistory.count { it.batRuns == 6 && !it.wicket }.takeIf { inn.ballHistory.isNotEmpty() }
            ?: inn.batterStats.values.sumOf { it.sixes }
        val boundaryRuns = fours * 4 + sixes * 6
        val boundaryPct = if (inn.totalRuns > 0) (boundaryRuns * 100.0) / inn.totalRuns else 0.0
        return TeamInningsSummary(
            teamName = inn.battingTeamName,
            runs = inn.totalRuns,
            wickets = inn.wickets,
            oversText = inn.oversText,
            runRate = inn.runRate,
            legalBalls = inn.legalBalls,
            dots = dots,
            onesToThrees = onesToThrees,
            fours = fours,
            sixes = sixes,
            boundaryRuns = boundaryRuns,
            boundaryPct = boundaryPct,
            extras = inn.totalExtras
        )
    }

    fun computeWormPoints(inn: InningsState): List<WormOverPoint> {
        if (inn.ballHistory.isEmpty()) return emptyList()
        val byOver = inn.ballHistory.groupBy { it.overNumber }.toSortedMap()
        var cumulative = 0
        return byOver.map { (overIdx, balls) ->
            val overRuns = balls.sumOf { it.totalRunsOnBall }
            val wkts = balls.count { it.wicket }
            cumulative += overRuns
            WormOverPoint(
                overNumber = overIdx + 1,
                cumulativeRuns = cumulative,
                overRuns = overRuns,
                wicketsInOver = wkts
            )
        }
    }

    fun computePhaseStats(inn: InningsState, oversLimit: Int): List<PhaseMomentumItem> {
        if (inn.ballHistory.isEmpty()) return emptyList()
        val safeOvers = oversLimit.coerceAtLeast(1)
        val p1End = (safeOvers / 3).coerceAtLeast(1)
        val p2End = ((safeOvers * 2) / 3).coerceAtLeast(p1End)

        val buckets = listOf(
            Triple("Powerplay", 0 until p1End, "Ov 1–$p1End"),
            Triple("Middle", p1End until p2End, if (p2End > p1End) "Ov ${p1End + 1}–$p2End" else "Ov $p2End"),
            Triple("Death", p2End until maxOf(safeOvers, (inn.ballHistory.maxOfOrNull { it.overNumber } ?: 0) + 1), if (p2End < safeOvers) "Ov ${p2End + 1}–$safeOvers" else "Final")
        )

        return buckets.filterNot { (_, range, _) -> range.isEmpty() }.map { (label, range, rangeLabel) ->
            val balls = inn.ballHistory.filter { it.overNumber in range }
            val runs = balls.sumOf { it.totalRunsOnBall }
            val wkts = balls.count { it.wicket }
            val legal = balls.count { it.isLegal }
            val rr = if (legal > 0) (runs * 6.0) / legal else 0.0
            PhaseMomentumItem(
                label = label,
                overRange = rangeLabel,
                runs = runs,
                wickets = wkts,
                legalBalls = legal,
                runRate = rr
            )
        }
    }
}

/**
 * Interactive Graphical Match Analysis card replacing AI text summary.
 * Dynamically visualizes Team Comparison, Cumulative Over Worm + Manhattan Bars,
 * and Ball-by-Ball Outcome Donut + Phase Momentum in both Light and Dark modes.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MatchGraphicalAnalysisSection(
    match: CricketMatch,
    modifier: Modifier = Modifier
) {
    val accents = CricketTheme.accents
    val isDark = accents.isDark
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Teams, 1 = Overs, 2 = Balls
    var selectedInningsForBalls by remember(match.currentInningsNumber) {
        mutableIntStateOf(if (match.innings2 != null && match.currentInningsNumber == 2) 1 else 0)
    }

    val inn1 = match.innings1
    val inn2 = match.innings2
    val summary1 = remember(inn1) { MatchAnalysisEngine.computeTeamSummary(inn1) }
    val summary2 = remember(inn2) { inn2?.let { MatchAnalysisEngine.computeTeamSummary(it) } }
    val worm1 = remember(inn1) { MatchAnalysisEngine.computeWormPoints(inn1) }
    val worm2 = remember(inn2) { inn2?.let { MatchAnalysisEngine.computeWormPoints(it) } ?: emptyList() }

    val team1Color = if (isDark) Color(0xFF38BDF8) else Color(0xFF1565C0) // Royal / Sky Blue
    val team2Color = if (isDark) Color(0xFFFF8A3D) else Color(0xFFD84315) // Sunset Orange

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        shadowElevation = if (isDark) 0.dp else 4.dp,
        modifier = modifier
            .fillMaxWidth()
            .border(
                width = 1.6.dp,
                brush = Brush.horizontalGradient(listOf(team1Color, accents.gold, team2Color)),
                shape = RoundedCornerShape(22.dp)
            )
            .testTag("graphical_analysis_card")
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Analytics, null, tint = team1Color, modifier = Modifier.size(20.dp))
                    Text(
                        text = "GRAPHICAL MATCH ANALYSIS",
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.Black,
                            letterSpacing = 0.6.sp
                        ),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Surface(
                    shape = CircleShape,
                    color = team2Color.copy(alpha = if (isDark) 0.22f else 0.14f)
                ) {
                    Text(
                        text = "LIVE",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black, fontSize = 10.sp),
                        color = team2Color,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                    )
                }
            }

            // 3 Interactive View Tabs: Teams | Overs | Balls
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                AnalysisTabPill(
                    label = "Teams",
                    icon = Icons.Rounded.BarChart,
                    selected = selectedTab == 0,
                    activeColor = team1Color,
                    tag = "analysis_tab_teams",
                    modifier = Modifier.weight(1f)
                ) { selectedTab = 0 }

                AnalysisTabPill(
                    label = "Overs",
                    icon = Icons.Rounded.ShowChart,
                    selected = selectedTab == 1,
                    activeColor = if (isDark) Color(0xFFFFB300) else Color(0xFFB45309),
                    tag = "analysis_tab_overs",
                    modifier = Modifier.weight(1f)
                ) { selectedTab = 1 }

                AnalysisTabPill(
                    label = "Balls",
                    icon = Icons.Rounded.DonutLarge,
                    selected = selectedTab == 2,
                    activeColor = team2Color,
                    tag = "analysis_tab_balls",
                    modifier = Modifier.weight(1f)
                ) { selectedTab = 2 }
            }

            AnimatedContent(
                targetState = selectedTab,
                transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(130)) },
                label = "analysis_tab_content"
            ) { tab ->
                when (tab) {
                    0 -> TeamComparisonView(summary1, summary2, team1Color, team2Color)
                    1 -> OversWormAndBarsView(inn1.battingTeamName, worm1, inn2?.battingTeamName, worm2, team1Color, team2Color)
                    else -> {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            if (inn2 != null) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (selectedInningsForBalls == 0) team1Color else MaterialTheme.colorScheme.surfaceContainerHigh,
                                        modifier = Modifier.clickable { selectedInningsForBalls = 0 }
                                    ) {
                                        Text(
                                            text = "Inn 1: ${inn1.battingTeamName}",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black),
                                            color = if (selectedInningsForBalls == 0) Color.White else MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                        )
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (selectedInningsForBalls == 1) team2Color else MaterialTheme.colorScheme.surfaceContainerHigh,
                                        modifier = Modifier.clickable { selectedInningsForBalls = 1 }
                                    ) {
                                        Text(
                                            text = "Inn 2: ${inn2.battingTeamName}",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black),
                                            color = if (selectedInningsForBalls == 1) Color.White else MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                        )
                                    }
                                }
                            }
                            val targetInn = if (selectedInningsForBalls == 1 && inn2 != null) inn2 else inn1
                            val targetSummary = if (selectedInningsForBalls == 1 && summary2 != null) summary2 else summary1
                            val phases = remember(targetInn, match.oversLimit) {
                                MatchAnalysisEngine.computePhaseStats(targetInn, match.oversLimit)
                            }
                            BallOutcomeDonutView(targetSummary, phases, if (selectedInningsForBalls == 1) team2Color else team1Color)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AnalysisTabPill(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    activeColor: Color,
    tag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val isDark = CricketTheme.accents.isDark
    val contentCol = if (selected) {
        if (isDark && activeColor == Color(0xFFFFB300)) Color(0xFF0A1628) else Color.White
    } else MaterialTheme.colorScheme.onSurface

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (selected) activeColor else Color.Transparent,
        modifier = modifier
            .clickable(onClick = onClick)
            .testTag(tag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, null, tint = contentCol, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Black),
                color = contentCol,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun TeamComparisonView(
    t1: TeamInningsSummary,
    t2: TeamInningsSummary?,
    c1: Color,
    c2: Color
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // Legend Header
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
                Box(Modifier.size(10.dp).clip(CircleShape).background(c1))
                Text(
                    "${t1.teamName} (${t1.runs}/${t1.wickets})",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Black),
                    color = c1,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (t2 != null) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
                    Box(Modifier.size(10.dp).clip(CircleShape).background(c2))
                    Text(
                        "${t2.teamName} (${t2.runs}/${t2.wickets})",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Black),
                        color = c2,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        DualMetricBar("Total Runs", t1.runs.toFloat(), t2?.runs?.toFloat(), "${t1.runs}", t2?.runs?.toString(), c1, c2)
        DualMetricBar("Run Rate", t1.runRate.toFloat(), t2?.runRate?.toFloat(), formatDecimal(t1.runRate), t2?.let { formatDecimal(it.runRate) }, c1, c2)
        DualMetricBar("Fours (4s)", t1.fours.toFloat(), t2?.fours?.toFloat(), "${t1.fours}", t2?.fours?.toString(), c1, c2)
        DualMetricBar("Sixes (6s)", t1.sixes.toFloat(), t2?.sixes?.toFloat(), "${t1.sixes}", t2?.sixes?.toString(), c1, c2)
        DualMetricBar("Boundary %", t1.boundaryPct.toFloat(), t2?.boundaryPct?.toFloat(), "${t1.boundaryPct.toInt()}%", t2?.let { "${it.boundaryPct.toInt()}%" }, c1, c2)
        DualMetricBar("Dot Balls", t1.dots.toFloat(), t2?.dots?.toFloat(), "${t1.dots}", t2?.dots?.toString(), c1, c2)
        DualMetricBar("Extras", t1.extras.toFloat(), t2?.extras?.toFloat(), "${t1.extras}", t2?.extras?.toString(), c1, c2)
    }
}

@Composable
private fun DualMetricBar(
    label: String,
    v1: Float,
    v2: Float?,
    text1: String,
    text2: String?,
    c1: Color,
    c2: Color
) {
    val maxVal = maxOf(v1, v2 ?: 0f, 1f)
    val frac1 by animateFloatAsState((v1 / maxVal).coerceIn(0f, 1f), spring(dampingRatio = 0.72f), label = "bar1_$label")
    val frac2 by animateFloatAsState(((v2 ?: 0f) / maxVal).coerceIn(0f, 1f), spring(dampingRatio = 0.72f), label = "bar2_$label")

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(text1, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Black), color = c1)
            Text(label, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold), color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(text2 ?: "—", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Black), color = if (text2 != null) c2 else MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(9.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.10f)),
                contentAlignment = Alignment.CenterEnd
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(frac1)
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .background(c1)
                )
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(9.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.10f)),
                contentAlignment = Alignment.CenterStart
            ) {
                if (v2 != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(frac2)
                            .fillMaxHeight()
                            .clip(CircleShape)
                            .background(c2)
                    )
                }
            }
        }
    }
}

@Composable
private fun OversWormAndBarsView(
    team1Name: String,
    worm1: List<WormOverPoint>,
    team2Name: String?,
    worm2: List<WormOverPoint>,
    c1: Color,
    c2: Color
) {
    val gridColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.14f)
    val wicketDotColor = CricketTheme.accents.wicketRed

    if (worm1.isEmpty() && worm2.isEmpty()) {
        Text(
            "Record deliveries to unlock the live cumulative Worm & Over comparison graphs.",
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(vertical = 12.dp)
        )
        return
    }

    val maxOvers = maxOf(worm1.size, worm2.size, 1)
    val maxCumRuns = maxOf(worm1.maxOfOrNull { it.cumulativeRuns } ?: 0, worm2.maxOfOrNull { it.cumulativeRuns } ?: 0, 10)
    val maxOverRuns = maxOf(worm1.maxOfOrNull { it.overRuns } ?: 0, worm2.maxOfOrNull { it.overRuns } ?: 0, 6)

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Legend
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Box(Modifier.size(10.dp).clip(CircleShape).background(c1))
                Text(team1Name, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black), color = c1)
            }
            if (team2Name != null && worm2.isNotEmpty()) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Box(Modifier.size(10.dp).clip(CircleShape).background(c2))
                    Text(team2Name, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black), color = c2)
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Box(Modifier.size(8.dp).clip(CircleShape).background(wicketDotColor))
                Text("Wicket", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = wicketDotColor)
            }
        }

        // Cumulative Worm Chart
        Text(
            "RUN PROGRESSION (WORM GRAPH)",
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black, letterSpacing = 0.5.sp),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(148.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.7f))
                .padding(horizontal = 12.dp, vertical = 14.dp)
        ) {
            val w = size.width
            val h = size.height
            // Horizontal gridlines
            for (i in 0..3) {
                val y = h * (i / 3f)
                drawLine(gridColor, Offset(0f, y), Offset(w, y), strokeWidth = 1.5f)
            }

            fun plotWorm(points: List<WormOverPoint>, color: Color) {
                if (points.isEmpty()) return
                val stepX = if (maxOvers == 1) w else w / maxOvers.toFloat()
                val path = Path().apply {
                    moveTo(0f, h)
                    points.forEachIndexed { idx, pt ->
                        val x = stepX * (idx + 1)
                        val y = h - (pt.cumulativeRuns.toFloat() / maxCumRuns.toFloat()) * h
                        lineTo(x, y)
                    }
                }
                drawPath(path, color = color, style = Stroke(width = 6f, cap = StrokeCap.Round))
                points.forEachIndexed { idx, pt ->
                    val x = stepX * (idx + 1)
                    val y = h - (pt.cumulativeRuns.toFloat() / maxCumRuns.toFloat()) * h
                    drawCircle(color = if (pt.wicketsInOver > 0) wicketDotColor else color, radius = if (pt.wicketsInOver > 0) 9f else 5.5f, center = Offset(x, y))
                    if (pt.wicketsInOver > 0) {
                        drawCircle(color = Color.White, radius = 3.5f, center = Offset(x, y))
                    }
                }
            }

            plotWorm(worm1, c1)
            plotWorm(worm2, c2)
        }

        // Grouped Over-by-Over Bars
        Text(
            "RUNS PER OVER (GROUPED BARS)",
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black, letterSpacing = 0.5.sp),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(110.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.7f))
                .padding(horizontal = 10.dp, vertical = 12.dp)
        ) {
            val w = size.width
            val h = size.height
            val groupW = w / maxOvers.toFloat()
            val hasTwo = worm2.isNotEmpty()
            val barW = if (hasTwo) (groupW * 0.34f).coerceAtLeast(5f) else (groupW * 0.52f).coerceAtLeast(8f)

            drawLine(gridColor, Offset(0f, h), Offset(w, h), strokeWidth = 2f)

            for (i in 0 until maxOvers) {
                val centerX = groupW * i + groupW / 2f
                worm1.getOrNull(i)?.let { pt ->
                    val bh = (pt.overRuns.toFloat() / maxOverRuns.toFloat()) * h * 0.88f
                    val x = if (hasTwo) centerX - barW - 2f else centerX - barW / 2f
                    drawRoundRect(
                        color = c1,
                        topLeft = Offset(x, h - bh),
                        size = Size(barW, bh.coerceAtLeast(4f)),
                        cornerRadius = CornerRadius(4f, 4f)
                    )
                    if (pt.wicketsInOver > 0) {
                        drawCircle(wicketDotColor, radius = 5f, center = Offset(x + barW / 2f, (h - bh - 9f).coerceAtLeast(5f)))
                    }
                }
                worm2.getOrNull(i)?.let { pt ->
                    val bh = (pt.overRuns.toFloat() / maxOverRuns.toFloat()) * h * 0.88f
                    val x = centerX + 2f
                    drawRoundRect(
                        color = c2,
                        topLeft = Offset(x, h - bh),
                        size = Size(barW, bh.coerceAtLeast(4f)),
                        cornerRadius = CornerRadius(4f, 4f)
                    )
                    if (pt.wicketsInOver > 0) {
                        drawCircle(wicketDotColor, radius = 5f, center = Offset(x + barW / 2f, (h - bh - 9f).coerceAtLeast(5f)))
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BallOutcomeDonutView(
    summary: TeamInningsSummary,
    phases: List<PhaseMomentumItem>,
    teamColor: Color
) {
    val dotCol = Color(0xFF64748B)
    val runCol = Color(0xFF0284C7)
    val fourCol = Color(0xFF2563EB)
    val sixCol = Color(0xFFC2185B)
    val extraCol = Color(0xFFE65100)

    val segments = listOf(
        Triple("Dots", summary.dots, dotCol),
        Triple("1–3s", summary.onesToThrees, runCol),
        Triple("4s", summary.fours, fourCol),
        Triple("6s", summary.sixes, sixCol),
        Triple("Extras", summary.extras, extraCol)
    )
    val totalCount = segments.sumOf { it.second }.coerceAtLeast(1)

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(modifier = Modifier.size(118.dp), contentAlignment = Alignment.Center) {
                Canvas(modifier = Modifier.size(112.dp)) {
                    val stroke = Stroke(width = 22f, cap = StrokeCap.Butt)
                    var start = -90f
                    if (segments.all { it.second == 0 }) {
                        drawArc(
                            color = dotCol.copy(alpha = 0.25f),
                            startAngle = 0f,
                            sweepAngle = 360f,
                            useCenter = false,
                            style = stroke
                        )
                    } else {
                        segments.forEach { (_, count, col) ->
                            if (count > 0) {
                                val sweep = (count.toFloat() / totalCount.toFloat()) * 360f
                                drawArc(
                                    color = col,
                                    startAngle = start,
                                    sweepAngle = sweep,
                                    useCenter = false,
                                    style = stroke
                                )
                                start += sweep
                            }
                        }
                    }
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        "${summary.runs}",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Black),
                        color = teamColor
                    )
                    Text(
                        "runs",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            FlowRow(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                segments.forEach { (label, count, col) ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = col.copy(alpha = 0.16f),
                        modifier = Modifier.border(1.dp, col.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                        ) {
                            Box(Modifier.size(8.dp).clip(CircleShape).background(col))
                            Text(
                                "$label: $count",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }

        if (phases.isNotEmpty()) {
            Text(
                "PHASE MOMENTUM (${summary.teamName.uppercase()})",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black, letterSpacing = 0.5.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            val maxPhaseRuns = (phases.maxOfOrNull { it.runs } ?: 6).coerceAtLeast(6)
            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                phases.forEachIndexed { idx, ph ->
                    val phaseColor = when (idx) {
                        0 -> Color(0xFF0284C7)
                        1 -> Color(0xFFD97706)
                        else -> Color(0xFFC2185B)
                    }
                    val frac = (ph.runs.toFloat() / maxPhaseRuns.toFloat()).coerceIn(0.08f, 1f)
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(
                                "${ph.label} (${ph.overRange})",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                "${ph.runs}/${ph.wickets} • RR ${formatDecimal(ph.runRate, 1)}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = phaseColor
                            )
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.10f))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(frac)
                                    .fillMaxHeight()
                                    .clip(CircleShape)
                                    .background(phaseColor)
                            )
                        }
                    }
                }
            }
        }
    }
}

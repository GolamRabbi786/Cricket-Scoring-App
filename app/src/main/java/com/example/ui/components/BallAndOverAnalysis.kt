package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.SportsCricket
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.BallEvent
import com.example.model.ExtraType
import com.example.model.InningsState
import com.example.model.formatDecimal
import com.example.ui.theme.CricketTheme

data class BatterBallLog(
    val batterId: String,
    val batterName: String,
    val runs: Int,
    val ballsFaced: Int,
    val dots: Int,
    val fours: Int,
    val sixes: Int,
    val strikeRate: Double,
    val isOut: Boolean,
    val dismissalText: String,
    val deliveries: List<BallEvent>
)

data class OverAnalysisItem(
    val overNumber: Int, // 1-based
    val bowlerName: String,
    val runs: Int,
    val wickets: Int,
    val extras: Int,
    val dots: Int,
    val fours: Int,
    val sixes: Int,
    val isMaiden: Boolean,
    val isLive: Boolean,
    val deliveries: List<BallEvent>
)

/**
 * Pure Kotlin analyzer computing exact per-batter ball-by-ball history from InningsState.ballHistory.
 */
object BallHistoryAnalyzer {
    fun buildBatterBallLogs(inn: InningsState): List<BatterBallLog> {
        val grouped = linkedMapOf<String, MutableList<BallEvent>>()
        inn.ballHistory.forEach { ball ->
            grouped.getOrPut(ball.batterId) { mutableListOf() }.add(ball)
        }
        val sortedStats = inn.batterStats.values.sortedBy { it.battedOrder }
        return sortedStats.mapNotNull { stat ->
            val balls = grouped[stat.playerId].orEmpty()
            if (balls.isEmpty() && stat.balls == 0 && !stat.out) return@mapNotNull null
            val dots = balls.count { it.isLegal && it.batRuns == 0 && !it.wicket && it.extraType == ExtraType.NONE }
            BatterBallLog(
                batterId = stat.playerId,
                batterName = stat.name,
                runs = stat.runs,
                ballsFaced = stat.balls,
                dots = dots,
                fours = stat.fours,
                sixes = stat.sixes,
                strikeRate = stat.strikeRate,
                isOut = stat.out,
                dismissalText = stat.dismissalText,
                deliveries = balls
            )
        }
    }

    fun buildOverAnalysisList(inn: InningsState): List<OverAnalysisItem> {
        val byOver = linkedMapOf<Int, MutableList<BallEvent>>()
        inn.ballHistory.forEach { ball ->
            byOver.getOrPut(ball.overNumber) { mutableListOf() }.add(ball)
        }

        val items = mutableListOf<OverAnalysisItem>()
        byOver.entries.sortedByDescending { it.key }.forEach { (overIdx, balls) ->
            val displayOver = overIdx + 1
            val legalCount = balls.count { it.isLegal }
            val runs = balls.sumOf { it.totalRunsOnBall }
            val wkts = balls.count { it.wicket }
            val extras = balls.sumOf { it.extraRuns }
            val dots = balls.count { it.isLegal && it.totalRunsOnBall == 0 && !it.wicket }
            val fours = balls.count { it.batRuns == 4 && !it.wicket }
            val sixes = balls.count { it.batRuns == 6 && !it.wicket }
            val bowlersText = balls.map { it.bowlerName }.distinct().joinToString(" / ")
            val isLiveOver = legalCount < 6 && !inn.isCompleted
            items += OverAnalysisItem(
                overNumber = displayOver,
                bowlerName = bowlersText.ifBlank { "Bowler" },
                runs = runs,
                wickets = wkts,
                extras = extras,
                dots = dots,
                fours = fours,
                sixes = sixes,
                isMaiden = legalCount == 6 && balls.sumOf { it.batRuns + if (it.extraType == ExtraType.WIDE || it.extraType == ExtraType.NO_BALL) it.extraRuns else 0 } == 0,
                isLive = isLiveOver,
                deliveries = balls
            )
        }
        return items
    }
}

/**
 * Animated per-batter ball-by-ball history showing exact outcome on every single ball faced.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BatterBallHistorySection(
    inn: InningsState,
    onlyBatterIds: Set<String> = emptySet(),
    defaultExpandedAll: Boolean = false,
    modifier: Modifier = Modifier
) {
    val accents = CricketTheme.accents
    val logs = remember(inn, onlyBatterIds) {
        val all = BallHistoryAnalyzer.buildBatterBallLogs(inn)
        if (onlyBatterIds.isEmpty()) all else all.filter { it.batterId in onlyBatterIds }
    }

    if (logs.isEmpty()) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            modifier = modifier.fillMaxWidth()
        ) {
            Text(
                "Record a ball to see live batter ball-by-ball history.",
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(16.dp)
            )
        }
        return
    }

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Rounded.SportsCricket, null, tint = accents.emerald, modifier = Modifier.size(18.dp))
            Text(
                "BATTER BALL-BY-BALL HISTORY",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black, letterSpacing = 0.6.sp),
                color = accents.emerald
            )
        }

        logs.forEach { log ->
            var expanded by remember(log.batterId, defaultExpandedAll) { mutableStateOf(defaultExpandedAll || onlyBatterIds.isNotEmpty()) }
            var selectedBallIdx by remember(log.batterId) { mutableStateOf<Int?>(null) }
            val borderCol = if (!log.isOut) accents.emerald else accents.cardBorder

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.2.dp, borderCol.copy(alpha = 0.5f), RoundedCornerShape(18.dp))
                    .clickable { expanded = !expanded }
                    .testTag("batter_history_card_${log.batterId}")
            ) {
                Column(modifier = Modifier.padding(13.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (!log.isOut) "${log.batterName}*" else log.batterName,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                                color = if (!log.isOut) accents.emerald else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${log.dismissalText} • Dots ${log.dots} • ${log.fours}x4 • ${log.sixes}x6",
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    "${log.runs}(${log.ballsFaced})",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                                    color = accents.gold
                                )
                                Text(
                                    "SR ${log.strikeRate.toInt()}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = accents.cyanGlow
                                )
                            }
                            Icon(
                                if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                contentDescription = "Toggle ball history",
                                tint = accents.emerald
                            )
                        }
                    }

                    AnimatedVisibility(
                        visible = expanded,
                        enter = fadeIn() + expandVertically(),
                        exit = fadeOut() + shrinkVertically()
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                log.deliveries.forEachIndexed { idx, ball ->
                                    Box(
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .border(
                                                width = if (selectedBallIdx == idx) 2.dp else 0.dp,
                                                color = if (selectedBallIdx == idx) accents.gold else Color.Transparent,
                                                shape = CircleShape
                                            )
                                            .clickable {
                                                selectedBallIdx = if (selectedBallIdx == idx) null else idx
                                            }
                                    ) {
                                        BallChipFromEvent(ball)
                                    }
                                }
                            }
                            val selectedBall = selectedBallIdx?.let { log.deliveries.getOrNull(it) }
                            selectedBall?.let { ball ->
                                val stamp = "${ball.overNumber}.${ball.ballInOver}"
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (accents.isDark) Color(0xFF082235) else Color(0xFFE3F2FD),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .border(1.2.dp, accents.fourBlue.copy(alpha = 0.65f), RoundedCornerShape(10.dp))
                                ) {
                                    Text(
                                        text = "Over $stamp • vs ${ball.bowlerName} • ${ball.label.ifBlank { "${ball.totalRunsOnBall}" }} (${ball.totalRunsOnBall} run${if (ball.totalRunsOnBall == 1) "" else "s"})${if (ball.wicket) " • ${ball.dismissalText}" else ""}",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Black),
                                        color = if (accents.isDark) Color(0xFF80D8FF) else Color(0xFF0D47A1),
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Animated Over-by-Over Analysis showing bowler, runs, wickets, extras, dot balls, boundaries,
 * intensity bar, and every coloured delivery in that over.
 */
@Composable
fun OverAnalysisSection(
    inn: InningsState,
    modifier: Modifier = Modifier
) {
    val accents = CricketTheme.accents
    val overs = remember(inn) { BallHistoryAnalyzer.buildOverAnalysisList(inn) }
    val maxRuns = remember(overs) { (overs.maxOfOrNull { it.runs } ?: 6).coerceAtLeast(6) }

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Rounded.Analytics, null, tint = accents.cyanGlow, modifier = Modifier.size(18.dp))
            Text(
                "OVER-BY-OVER ANALYSIS",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black, letterSpacing = 0.6.sp),
                color = accents.cyanGlow
            )
        }

        if (overs.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    "Over analysis updates automatically as every ball is bowled.",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(16.dp)
                )
            }
            return@Column
        }

        overs.forEach { over ->
            val intensity = (over.runs.toFloat() / maxRuns.toFloat()).coerceIn(0.08f, 1f)
            val accentColor = when {
                over.wickets > 0 -> accents.wicketRed
                over.runs >= 12 -> accents.sixMagenta
                over.isMaiden -> accents.cyanGlow
                else -> accents.emerald
            }

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.3.dp, accentColor.copy(alpha = 0.55f), RoundedCornerShape(18.dp))
                    .testTag("over_analysis_${over.overNumber}")
            ) {
                Column(modifier = Modifier.padding(13.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                            Surface(
                                color = accentColor.copy(alpha = 0.22f),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.border(1.dp, accentColor.copy(alpha = 0.65f), RoundedCornerShape(10.dp))
                            ) {
                                Text(
                                    text = if (over.isLive) "OV ${over.overNumber} LIVE" else "OV ${over.overNumber}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black, fontSize = 11.sp),
                                    color = accentColor,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                )
                            }
                            Column {
                                Text(
                                    over.bowlerName,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    "Dots ${over.dots} • Ext ${over.extras} • ${over.fours}x4 • ${over.sixes}x6${if (over.isMaiden) " • MAIDEN" else ""}",
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold, fontSize = 11.sp),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                "${over.runs} R",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                                color = accents.gold
                            )
                            if (over.wickets > 0) {
                                Text(
                                    "${over.wickets} W",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black),
                                    color = accents.wicketRed
                                )
                            }
                        }
                    }

                    // Animated Intensity Bar
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.12f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(intensity)
                                .fillMaxHeight()
                                .clip(CircleShape)
                                .background(Brush.horizontalGradient(listOf(accentColor, accents.gold)))
                        )
                    }

                    // Ball-by-ball sequence in this over
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        over.deliveries.forEach { ball ->
                            BallChipFromEvent(ball)
                        }
                    }
                }
            }
        }
    }
}

/**
 * Full reverse-chronological Ball-by-Ball history timeline card.
 */
@Composable
fun FullBallHistoryTimeline(
    inn: InningsState,
    limit: Int = 24,
    modifier: Modifier = Modifier
) {
    val accents = CricketTheme.accents
    val history = remember(inn, limit) { inn.ballHistory.asReversed().take(limit) }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, accents.emerald.copy(alpha = 0.35f), RoundedCornerShape(20.dp))
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.History, null, tint = accents.gold, modifier = Modifier.size(18.dp))
                Text(
                    "RECENT BALL HISTORY (${inn.ballHistory.size})",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black, letterSpacing = 0.6.sp),
                    color = accents.gold
                )
            }
            if (history.isEmpty()) {
                Text(
                    "No balls bowled yet.",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                history.forEachIndexed { idx, ball ->
                    val stamp = "${ball.overNumber}.${ball.ballInOver}"
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                            Text(
                                stamp,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Black),
                                color = accents.cyanGlow,
                                modifier = Modifier.width(34.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "${ball.batterName}  ←  ${ball.bowlerName}",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.ExtraBold),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    when {
                                        ball.wicket -> ball.dismissalText.ifBlank { "WICKET!" }
                                        ball.extraType != ExtraType.NONE -> "${ball.extraType.displayName} • +${ball.totalRunsOnBall} run(s)"
                                        ball.batRuns == 6 -> "MAXIMUM SIX!"
                                        ball.batRuns == 4 -> "FOUR BOUNDARY!"
                                        ball.batRuns == 0 -> "Dot ball"
                                        else -> "${ball.batRuns} run(s)"
                                    },
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                    color = when {
                                        ball.wicket -> accents.wicketRed
                                        ball.batRuns == 6 -> accents.sixMagenta
                                        ball.batRuns == 4 -> accents.fourBlue
                                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                            }
                        }
                        BallChipFromEvent(ball)
                    }
                    if (idx < history.lastIndex) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
                    }
                }
            }
        }
    }
}

package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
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
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.TrendingUp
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.engine.TournamentEngine
import com.example.model.CricketMatch
import com.example.model.ExtraType
import com.example.model.MatchStatus
import com.example.model.formatDecimal
import com.example.ui.theme.CricketTheme

@Composable
fun ScoreboardDashboardCard(
    match: CricketMatch,
    isOnlineSignedIn: Boolean,
    isNetworkAvailable: Boolean,
    isSyncing: Boolean,
    modifier: Modifier = Modifier
) {
    val accents = CricketTheme.accents
    val isDark = accents.isDark
    val inn = match.activeInnings

    val animTransition = rememberInfiniteTransition(label = "dash_glow")
    val shimmerShift by animTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(3600, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "shimmer_shift"
    )
    val freeHitScale by animTransition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.07f,
        animationSpec = infiniteRepeatable(tween(600, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "free_hit_scale"
    )

    val totalBallsLimit = (match.oversLimit * 6).coerceAtLeast(1)
    val oversProgressTarget = (inn.legalBalls.toFloat() / totalBallsLimit.toFloat()).coerceIn(0f, 1f)
    val animatedOversProgress by animateFloatAsState(
        targetValue = oversProgressTarget,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 220f),
        label = "overs_progress"
    )

    val teamTitleColor = if (isDark) Color(0xFF38BDF8) else Color(0xFF0D47A1)
    val heroScoreColor = if (isDark) Color.White else Color(0xFF06131F)
    val subTextColor = if (isDark) Color(0xFFD5E6F7) else Color(0xFF284154)
    val oversColor = if (isDark) Color(0xFF67E8F9) else Color(0xFF006D87)
    val accentGold = if (isDark) Color(0xFFFFD54F) else Color(0xFFB45309)

    val borderBrush = if (inn.nextBallFreeHit) {
        Brush.linearGradient(listOf(Color(0xFFFFB300), Color(0xFFFF5722), Color(0xFFC2185B), Color(0xFFFFB300)))
    } else {
        Brush.linearGradient(
            colors = if (shimmerShift < 0.5f) {
                listOf(Color(0xFF1565C0), Color(0xFF00ACC1), Color(0xFFFF8F00), Color(0xFFC2185B))
            } else {
                listOf(Color(0xFFFF8F00), Color(0xFF1565C0), Color(0xFF7C4DFF), Color(0xFF00ACC1))
            }
        )
    }

    val cardGradient = if (isDark) {
        Brush.linearGradient(
            colors = listOf(Color(0xFF0B1F38), Color(0xFF122C4A), Color(0xFF1C1C4A))
        )
    } else {
        Brush.linearGradient(
            colors = listOf(Color(0xFFFFFFFF), Color(0xFFEDF6FF), Color(0xFFFFF6EB))
        )
    }

    Surface(
        shape = RoundedCornerShape(24.dp),
        shadowElevation = if (isDark) 0.dp else 6.dp,
        color = Color.Transparent,
        modifier = modifier
            .fillMaxWidth()
            .border(width = 2.4.dp, brush = borderBrush, shape = RoundedCornerShape(24.dp))
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(cardGradient)
        ) {
            if (isDark) {
                Image(
                    painter = painterResource(id = R.drawable.img_stadium_hero_1797747510227),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    alpha = 0.16f,
                    modifier = Modifier.matchParentSize()
                )
            }

            Column(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Top bar: Batting team + Mode badge + Free hit
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        TeamMonogram(
                            name = inn.battingTeamName,
                            accentColors = listOf(Color(0xFF1565C0), Color(0xFF00ACC1)),
                            size = 34.dp
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = inn.battingTeamName.uppercase(),
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontSize = 15.5.sp,
                                    letterSpacing = 0.8.sp,
                                    fontWeight = FontWeight.Black
                                ),
                                color = teamTitleColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "vs ${inn.bowlingTeamName} • Inn ${match.currentInningsNumber}",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.ExtraBold
                                ),
                                color = subTextColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (inn.nextBallFreeHit) {
                            Surface(
                                color = Color(0xFFFFB300),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.graphicsLayer {
                                    scaleX = freeHitScale
                                    scaleY = freeHitScale
                                }
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                                ) {
                                    Icon(Icons.Rounded.Bolt, null, tint = Color(0xFF1F1300), modifier = Modifier.size(13.dp))
                                    Text(
                                        "FREE HIT",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Black),
                                        color = Color(0xFF1F1300)
                                    )
                                }
                            }
                        }
                        SyncBadgeChip(
                            isOnlineSignedIn = isOnlineSignedIn,
                            isNetworkAvailable = isNetworkAvailable,
                            isSyncing = isSyncing
                        )
                    }
                }

                // Center Hero Score + Overs
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    AnimatedScoreTicker(runs = inn.totalRuns, wickets = inn.wickets, color = heroScoreColor)

                    Column(horizontalAlignment = Alignment.End) {
                        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = inn.oversText,
                                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Black),
                                color = oversColor
                            )
                            Text(
                                text = "/ ${match.oversLimit}.0 ov",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                color = subTextColor,
                                modifier = Modifier.padding(bottom = 3.dp)
                            )
                        }
                        Text(
                            text = "${(totalBallsLimit - inn.legalBalls).coerceAtLeast(0)} balls left",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black),
                            color = accentGold
                        )
                    }
                }

                // Animated Innings Over Progress Bar
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(9.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .background(if (isDark) Color.White.copy(alpha = 0.16f) else Color(0xFFD0E4F7))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(animatedOversProgress)
                            .height(9.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .background(
                                Brush.horizontalGradient(
                                    listOf(Color(0xFF1565C0), Color(0xFF00ACC1), Color(0xFFFF8F00), Color(0xFFC2185B))
                                )
                            )
                    )
                }

                // 4-Box Animated Stats Dashboard Grid
                val rrr = inn.requiredRunRate(match.oversLimit)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    DashMetricBox(
                        label = "CRR",
                        value = formatDecimal(inn.runRate),
                        accent = if (isDark) Color(0xFF38BDF8) else Color(0xFF1565C0),
                        isDark = isDark,
                        modifier = Modifier.weight(1f)
                    )
                    DashMetricBox(
                        label = if (rrr != null) "RRR" else "PROJ",
                        value = if (rrr != null) formatDecimal(rrr) else "${inn.projectedScore(match.oversLimit)}",
                        accent = if (rrr != null) accentGold else oversColor,
                        isDark = isDark,
                        modifier = Modifier.weight(1f)
                    )
                    DashMetricBox(
                        label = "P'SHIP",
                        value = "${inn.partnershipRuns}(${inn.partnershipBalls})",
                        accent = if (isDark) Color(0xFFF0ABFC) else Color(0xFFAD1457),
                        isDark = isDark,
                        modifier = Modifier.weight(1f)
                    )
                    DashMetricBox(
                        label = "EXTRAS",
                        value = "${inn.totalExtras}",
                        accent = if (isDark) Color(0xFFFFA057) else Color(0xFFD84315),
                        isDark = isDark,
                        modifier = Modifier.weight(1f)
                    )
                }

                // Extras + Boundaries Strip
                val totalFours = inn.batterStats.values.sumOf { it.fours }
                val totalSixes = inn.batterStats.values.sumOf { it.sixes }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (isDark) Color(0xFF0A1D33) else Color(0xFFE5F2FF))
                        .border(1.2.dp, teamTitleColor.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp, vertical = 7.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "4s: $totalFours  •  6s: $totalSixes",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.5.sp, fontWeight = FontWeight.Black),
                        color = teamTitleColor
                    )
                    Text(
                        text = "Wd ${inn.wides}  Nb ${inn.noBalls}  B ${inn.byes}  Lb ${inn.legByes}",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp, fontWeight = FontWeight.Black),
                        color = heroScoreColor
                    )
                }

                // Animated Live Win Probability Meter (adaptive Light/Dark)
                val (winA, winB) = TournamentEngine.computeWinProbability(match)
                WinProbabilityMeter(
                    teamAName = match.teamAName,
                    teamBName = match.teamBName,
                    teamAPercent = winA,
                    teamBPercent = winB,
                    badgeLabel = when {
                        match.status == MatchStatus.COMPLETED -> "FINAL"
                        match.currentInningsNumber == 2 -> "CHASE %"
                        else -> "WIN %"
                    },
                    compact = true
                )

                // Target Chase Strip (2nd innings) OR Current Over 6-Slot Visual Meter (1st innings)
                val target = inn.targetRuns
                if (target != null && target > 0) {
                    val needed = (target - inn.totalRuns).coerceAtLeast(0)
                    val ballsLeft = (totalBallsLimit - inn.legalBalls).coerceAtLeast(0)
                    val chaseProgress = (inn.totalRuns.toFloat() / target.toFloat()).coerceIn(0f, 1f)
                    val animChase by animateFloatAsState(chaseProgress, spring(dampingRatio = 0.72f), label = "chase_prog")

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isDark) Color(0xFF332600) else Color(0xFFFFF4DB))
                            .border(1.2.dp, accentGold.copy(alpha = 0.7f), RoundedCornerShape(12.dp))
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Icon(Icons.Rounded.TrendingUp, null, tint = accentGold, modifier = Modifier.size(14.dp))
                                Text(
                                    text = "TARGET $target",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black),
                                    color = accentGold
                                )
                            }
                            Text(
                                text = if (needed == 0) "TARGET CHASED!" else "Need $needed off $ballsLeft balls",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Black),
                                color = heroScoreColor
                            )
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(if (isDark) Color.White.copy(alpha = 0.2f) else Color(0xFFE6D0A0))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(animChase)
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(Brush.horizontalGradient(listOf(Color(0xFFFF8F00), Color(0xFF1565C0))))
                            )
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isDark) Color(0xFF0A1D33) else Color(0xFFEAF4FF))
                            .border(1.dp, teamTitleColor.copy(alpha = 0.30f), RoundedCornerShape(12.dp))
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "OVER ${(inn.legalBalls / 6) + 1}",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp, fontWeight = FontWeight.Black),
                                color = oversColor
                            )
                            Text(
                                text = "${inn.currentOverRuns} runs",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Black),
                                color = heroScoreColor
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                            val legalThisOver = inn.currentOverBalls.filter { it.isLegal }
                            repeat(6) { slotIdx ->
                                val ball = legalThisOver.getOrNull(slotIdx)
                                val slotColor = when {
                                    ball == null -> if (isDark) Color.White.copy(alpha = 0.14f) else Color(0xFFCDE0F2)
                                    ball.wicket -> Color(0xFFD50028)
                                    ball.batRuns == 6 -> Color(0xFFC2185B)
                                    ball.batRuns == 4 -> Color(0xFF1565C0)
                                    ball.extraType == ExtraType.BYE || ball.extraType == ExtraType.LEG_BYE -> Color(0xFF00796B)
                                    ball.totalRunsOnBall == 0 -> Color(0xFF475569)
                                    else -> Color(0xFF0284C7)
                                }
                                Box(
                                    modifier = Modifier
                                        .size(27.dp)
                                        .clip(RoundedCornerShape(7.dp))
                                        .background(slotColor)
                                        .border(
                                            width = if (ball != null) 1.2.dp else 0.8.dp,
                                            color = if (ball != null) Color.White.copy(alpha = 0.72f) else Color.Transparent,
                                            shape = RoundedCornerShape(7.dp)
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    AnimatedContent(
                                        targetState = ball?.label ?: "",
                                        transitionSpec = { (scaleIn() + fadeIn()).togetherWith(fadeOut()) },
                                        label = "over_slot_$slotIdx"
                                    ) { labelText ->
                                        Text(
                                            text = if (labelText.isBlank()) "•" else labelText.take(3),
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = if (labelText.length <= 2) 10.5.sp else 8.sp,
                                                fontWeight = FontWeight.Black
                                            ),
                                            color = if (ball == null) (if (isDark) Color.White.copy(alpha = 0.45f) else Color(0xFF4A6680)) else Color.White,
                                            maxLines = 1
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
}

@Composable
private fun DashMetricBox(
    label: String,
    value: String,
    accent: Color,
    isDark: Boolean,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(
                if (isDark) accent.copy(alpha = 0.16f) else Color.White
            )
            .border(1.4.dp, accent.copy(alpha = if (isDark) 0.72f else 0.58f), RoundedCornerShape(12.dp))
            .padding(horizontal = 5.dp, vertical = 7.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Black, letterSpacing = 0.6.sp),
            color = accent,
            maxLines = 1
        )
        AnimatedContent(
            targetState = value,
            transitionSpec = { (scaleIn(initialScale = 0.82f) + fadeIn()).togetherWith(fadeOut()) },
            label = "metric_$label"
        ) { v ->
            Text(
                text = v,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = FontWeight.Black,
                    fontSize = 15.5.sp
                ),
                color = if (isDark) Color.White else Color(0xFF06131F),
                maxLines = 1
            )
        }
    }
}

@Composable
fun SyncBadgeChip(
    isOnlineSignedIn: Boolean,
    isNetworkAvailable: Boolean,
    isSyncing: Boolean,
    modifier: Modifier = Modifier
) {
    val accents = CricketTheme.accents
    val isLiveCloud = isOnlineSignedIn && isNetworkAvailable
    val (label, color, icon) = when {
        isSyncing -> Triple("SYNCING", accents.cyanGlow, Icons.Rounded.CloudSync)
        isLiveCloud -> Triple("ONLINE", accents.fourBlue, Icons.Rounded.CloudDone)
        isOnlineSignedIn && !isNetworkAvailable -> Triple("QUEUED", accents.noBallOrange, Icons.Rounded.CloudOff)
        else -> Triple("OFFLINE", accents.noBallOrange, Icons.Rounded.CloudOff)
    }

    Surface(
        color = color.copy(alpha = if (accents.isDark) 0.22f else 0.14f),
        shape = RoundedCornerShape(8.dp),
        modifier = modifier.border(1.1.dp, color.copy(alpha = 0.65f), RoundedCornerShape(8.dp))
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
        ) {
            Icon(icon, contentDescription = label, tint = color, modifier = Modifier.size(12.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Black),
                color = color
            )
        }
    }
}

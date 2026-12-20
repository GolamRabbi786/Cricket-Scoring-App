package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SportsCricket
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.engine.CricketScoringEngine
import com.example.model.CelebrationEvent
import com.example.model.CricketMatch
import com.example.model.DismissalType
import com.example.model.ExtraType
import com.example.model.MatchStatus
import com.example.model.Player
import com.example.model.formatDecimal
import com.example.ui.components.AnimatedScoreTicker
import com.example.ui.components.AnimatedStadiumBackground
import com.example.ui.components.BallChipFromEvent
import com.example.ui.components.BatterBallHistorySection
import com.example.ui.components.CelebrationOverlay
import com.example.ui.components.ColorfulActionButton
import com.example.ui.components.ColorfulChoiceChip
import com.example.ui.components.CricketPalettes
import com.example.ui.components.DlsCalculatorSheet
import com.example.ui.components.FullBallHistoryTimeline
import com.example.ui.components.LivePulseDot
import com.example.ui.components.ManualCorrectionSheet
import com.example.ui.components.MatchGraphicalAnalysisSection
import com.example.ui.components.OverAnalysisSection
import com.example.ui.components.ScoreboardDashboardCard
import com.example.ui.components.ScoringPadButton
import com.example.ui.components.SpecialMatchStatusSheet
import com.example.ui.theme.CricketTheme

@Composable
fun LiveScoringScreen(
    match: CricketMatch,
    canUndo: Boolean,
    isSyncing: Boolean,
    isOnlineSignedIn: Boolean = false,
    isNetworkAvailable: Boolean = false,
    celebration: CelebrationEvent?,
    onBack: () -> Unit,
    onScorecard: () -> Unit,
    onRecordBall: (
        batRuns: Int,
        extraType: ExtraType,
        extraAdditionalRuns: Int,
        isWicket: Boolean,
        dismissalType: DismissalType?,
        dismissedBatterId: String?,
        fielderName: String
    ) -> Unit,
    onUndo: () -> Unit,
    onSwapStrike: () -> Unit,
    onSelectNextBatter: (String) -> Unit,
    onSelectBowler: (String) -> Unit,
    onStartSecondInnings: (String, String, String) -> Unit,
    onEditTeamsPlayers: (String, String, String, List<Player>, List<Player>) -> Unit,
    onEnableShare: () -> Unit,
    onDisableShare: () -> Unit,
    onDismissCelebration: () -> Unit,
    onApplyManualCorrection: (runs: Int, wickets: Int, legalBalls: Int) -> Unit = { _, _, _ -> },
    onStartSuperOver: () -> Unit = {},
    onApplySpecialStatus: (statusText: String, markCompleted: Boolean) -> Unit = { _, _ -> },
    onTriggerAiSummary: () -> Unit = {},
    onAddPenaltyRuns: (Int) -> Unit = {},
    celebrationFxEnabled: Boolean = true,
    hapticsEnabled: Boolean = true
) {
    BackHandler { onBack() }

    val haptics = androidx.compose.ui.platform.LocalHapticFeedback.current
    val accents = CricketTheme.accents
    val inn = match.activeInnings
    val striker = inn.batterStats[inn.strikerId]
    val nonStriker = inn.batterStats[inn.nonStrikerId]
    val bowler = inn.bowlerStats[inn.currentBowlerId]

    var showWicketSheet by remember { mutableStateOf(false) }
    var activeExtraSheet by remember { mutableStateOf<ExtraType?>(null) }
    var showBowlerPicker by remember { mutableStateOf(false) }
    var showBatterPicker by remember { mutableStateOf(false) }
    var showShareSheet by remember { mutableStateOf(false) }
    var showEditTeamsSheet by remember { mutableStateOf(false) }
    var showResultSheet by remember { mutableStateOf(false) }
    var showInningsBreakSheet by remember { mutableStateOf(false) }
    var showDlsSheet by remember { mutableStateOf(false) }
    var showCorrectionSheet by remember { mutableStateOf(false) }
    var showStatusSheet by remember { mutableStateOf(false) }
    var powerplayPhase by remember { mutableStateOf(1) } // 0 = OFF, 1 = P1, 2 = P2, 3 = P3
    var swapSpinTarget by remember { mutableFloatStateOf(0f) }

    val swapSpin by animateFloatAsState(
        targetValue = swapSpinTarget,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMediumLow),
        label = "swap_spin"
    )

    // Auto-open sheets cleanly when required, without ever trapping the user
    LaunchedEffect(match.status, celebration == null) {
        if (match.status == MatchStatus.INNINGS_BREAK && celebration == null) {
            showInningsBreakSheet = true
        }
    }
    LaunchedEffect(inn.needsNewBatter, inn.legalBalls, inn.wickets) {
        if (inn.needsNewBatter && match.status == MatchStatus.LIVE) {
            showBatterPicker = true
        }
    }
    LaunchedEffect(inn.needsNewBowler, inn.legalBalls) {
        if (inn.needsNewBowler && !inn.needsNewBatter && match.status == MatchStatus.LIVE) {
            showBowlerPicker = true
        }
    }

    val freeHitTransition = rememberInfiniteTransition(label = "fh_pulse")
    val freeHitScale by freeHitTransition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.07f,
        animationSpec = infiniteRepeatable(tween(650), RepeatMode.Reverse),
        label = "fh_scale"
    )

    val padEnabled = match.status == MatchStatus.LIVE && !inn.needsNewBatter && !inn.needsNewBowler

    AnimatedStadiumBackground(intensity = 0.95f) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .widthIn(max = 640.dp)
                .align(Alignment.TopCenter)
        ) {
            // Top Bar with live Edit Teams/Players button
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("live_back_button")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back to Home")
                }
                com.example.ui.components.AnimatedBoundaryLogo(size = 30.dp)
                Spacer(modifier = Modifier.width(6.dp))
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { showEditTeamsSheet = true }
                        .padding(horizontal = 4.dp, vertical = 4.dp)
                        .testTag("live_edit_title_tap")
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (match.status == MatchStatus.LIVE) {
                            LivePulseDot(color = accents.wicketRed, size = 7.dp)
                        }
                        Text(
                            match.title,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            "Inn ${match.currentInningsNumber} • ${match.oversLimit} ov • Tap name to edit",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (isSyncing) {
                            Icon(Icons.Rounded.CloudSync, contentDescription = "Syncing", tint = accents.cyanGlow, modifier = Modifier.size(13.dp))
                        }
                    }
                }
                IconButton(onClick = { showEditTeamsSheet = true }, modifier = Modifier.testTag("live_edit_teams_button")) {
                    Icon(
                        Icons.Rounded.Edit,
                        contentDescription = "Edit team and player names",
                        tint = accents.emerald
                    )
                }
                IconButton(onClick = { showShareSheet = true }, modifier = Modifier.testTag("live_share_button")) {
                    Icon(
                        Icons.Rounded.Share,
                        contentDescription = "Share live match",
                        tint = if (match.sharingEnabled) accents.gold else MaterialTheme.colorScheme.onBackground
                    )
                }
                IconButton(onClick = onScorecard, modifier = Modifier.testTag("live_scorecard_button")) {
                    Icon(
                        Icons.Rounded.Assessment,
                        contentDescription = "View scorecard",
                        tint = accents.cyanGlow
                    )
                }
            }

            // Scrollable main body
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Animated Broadcast Scoreboard Dashboard
                ScoreboardDashboardCard(
                    match = match,
                    isOnlineSignedIn = isOnlineSignedIn,
                    isNetworkAvailable = isNetworkAvailable,
                    isSyncing = isSyncing
                )

                // Compact Pro Controls Row: Powerplay, DLS, Correct, Rain/Result, Super Over, AI Summary
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val isDark = accents.isDark
                    val ppLabel = if (powerplayPhase == 0) "PP: OFF" else "PP: P$powerplayPhase"
                    ColorfulActionButton(
                        label = ppLabel,
                        gradient = if (powerplayPhase > 0) CricketPalettes.emerald(isDark) else listOf(Color(0xFF64748B), Color(0xFF475569)),
                        height = 40.dp,
                        tag = "tool_powerplay",
                        onClick = { powerplayPhase = (powerplayPhase + 1) % 4 }
                    )
                    ColorfulActionButton(
                        label = "DLS",
                        gradient = CricketPalettes.ocean(isDark),
                        height = 40.dp,
                        tag = "tool_dls",
                        onClick = { showDlsSheet = true }
                    )
                    ColorfulActionButton(
                        label = "Correct",
                        gradient = CricketPalettes.gold(isDark),
                        height = 40.dp,
                        tag = "tool_correct",
                        onClick = { showCorrectionSheet = true }
                    )
                    ColorfulActionButton(
                        label = "Rain/Result",
                        gradient = CricketPalettes.sunset(isDark),
                        height = 40.dp,
                        tag = "tool_rain_status",
                        onClick = { showStatusSheet = true }
                    )
                    ColorfulActionButton(
                        label = "Super Over",
                        gradient = CricketPalettes.berry(isDark),
                        height = 40.dp,
                        tag = "tool_super_over",
                        onClick = onStartSuperOver
                    )
                    ColorfulActionButton(
                        label = "Full Board",
                        gradient = CricketPalettes.royalBlue(isDark),
                        height = 40.dp,
                        tag = "tool_full_board",
                        onClick = onScorecard
                    )
                    ColorfulActionButton(
                        label = "Graphs",
                        gradient = CricketPalettes.indigo(isDark),
                        height = 40.dp,
                        tag = "tool_graphical_analysis",
                        onClick = onScorecard
                    )
                    ColorfulActionButton(
                        label = "+5 PEN",
                        gradient = CricketPalettes.violet(isDark),
                        height = 40.dp,
                        tag = "tool_penalty_5",
                        onClick = {
                            if (hapticsEnabled) haptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                            onAddPenaltyRuns(5)
                        }
                    )
                }

                // Failsafe Action Prompts if a sheet was dismissed before picking batter/bowler
                AnimatedVisibility(
                    visible = match.status == MatchStatus.LIVE && (inn.needsNewBatter || inn.needsNewBowler),
                    enter = fadeIn() + slideInVertically { -12 }
                ) {
                    Button(
                        onClick = {
                            if (inn.needsNewBatter) showBatterPicker = true else showBowlerPicker = true
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (inn.needsNewBatter) accents.buttonBg else accents.noBallOrange,
                            contentColor = if (inn.needsNewBatter) accents.onButton else Color.White
                        ),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("prompt_select_player_button")
                    ) {
                        Icon(Icons.Rounded.PersonAdd, null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            if (inn.needsNewBatter) "Select Next Batter to Continue" else "Over Complete — Select Next Bowler",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }

                // Active Batters Card
                val isDarkLive = accents.isDark
                val battersShape = RoundedCornerShape(22.dp)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(battersShape)
                        .background(if (isDarkLive) Color(0xFF07111E) else accents.emerald.copy(alpha = 0.2f))
                        .padding(bottom = 3.dp)
                ) {
                    Surface(
                        shape = battersShape,
                        color = if (isDarkLive) Color(0xFF0F2136) else Color.White,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.4.dp, accents.emerald.copy(alpha = if (isDarkLive) 0.55f else 0.45f), battersShape)
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("ON CREASE", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black, letterSpacing = 0.8.sp), color = accents.emerald)
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(Brush.horizontalGradient(CricketPalettes.royalBlue(isDarkLive)))
                                        .border(1.dp, Color.White.copy(alpha = 0.45f), CircleShape)
                                        .clickable(enabled = inn.strikerId.isNotBlank() && inn.nonStrikerId.isNotBlank()) {
                                            swapSpinTarget += 180f
                                            onSwapStrike()
                                        }
                                        .testTag("swap_strike_button")
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    ) {
                                        Icon(
                                            Icons.Rounded.SwapHoriz,
                                            contentDescription = "Swap strike",
                                            tint = Color.White,
                                            modifier = Modifier.size(16.dp).graphicsLayer { rotationZ = swapSpin }
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Swap Strike", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black), color = Color.White)
                                    }
                                }
                            }

                            BatterRow(
                                name = striker?.name ?: "Tap to select batter",
                                isStriker = true,
                                runs = striker?.runs ?: 0,
                                balls = striker?.balls ?: 0,
                                fours = striker?.fours ?: 0,
                                sixes = striker?.sixes ?: 0,
                                sr = striker?.strikeRate ?: 0.0,
                                onTap = { if (inn.needsNewBatter) showBatterPicker = true else showEditTeamsSheet = true }
                            )
                            BatterRow(
                                name = nonStriker?.name ?: "Tap to select batter",
                                isStriker = false,
                                runs = nonStriker?.runs ?: 0,
                                balls = nonStriker?.balls ?: 0,
                                fours = nonStriker?.fours ?: 0,
                                sixes = nonStriker?.sixes ?: 0,
                                sr = nonStriker?.strikeRate ?: 0.0,
                                onTap = { if (inn.needsNewBatter) showBatterPicker = true else showEditTeamsSheet = true }
                            )
                        }
                    }
                }

                // Active Bowler Card
                val bowlerShape = RoundedCornerShape(20.dp)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(bowlerShape)
                        .background(if (isDarkLive) Color(0xFF07111E) else accents.noBallOrange.copy(alpha = 0.2f))
                        .padding(bottom = 3.dp)
                ) {
                    Surface(
                        shape = bowlerShape,
                        color = if (isDarkLive) Color(0xFF0F2136) else Color.White,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.4.dp, accents.noBallOrange.copy(alpha = if (isDarkLive) 0.55f else 0.45f), bowlerShape)
                            .clickable { showBowlerPicker = true }
                            .testTag("change_bowler_card")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 11.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("BOWLING (Tap to Change)", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black), color = accents.noBallOrange)
                                Text(
                                    bowler?.name ?: "Tap to choose bowler",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            if (bowler != null) {
                                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        "${bowler.wickets}-${bowler.runsConceded}",
                                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Black),
                                        color = accents.gold
                                    )
                                    Text(
                                        "${bowler.oversText} ov • Ec ${formatDecimal(bowler.economy, 1)}",
                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            } else {
                                Surface(color = accents.noBallOrange, shape = CircleShape) {
                                    Text("SELECT", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black), color = Color.White, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
                                }
                            }
                        }
                    }
                }

                // This Over Timeline
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        "THIS OVER",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black, letterSpacing = 0.6.sp),
                        color = accents.gold
                    )
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (inn.currentOverBalls.isEmpty()) {
                            Text(
                                "Ready for next over",
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            inn.currentOverBalls.forEach { ball ->
                                BallChipFromEvent(ball)
                            }
                        }
                    }
                }

                // Live Animated Analysis Strip (Batter History / Over Analysis / Ball Log)
                var liveAnalysisTab by remember { mutableStateOf("NONE") }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val overCount = if (inn.ballHistory.isEmpty()) 0 else (inn.ballHistory.maxOf { it.overNumber } + 1)
                    ColorfulChoiceChip(
                        label = "GRAPHS",
                        selected = liveAnalysisTab == "GRAPHS",
                        gradient = CricketPalettes.royalBlue(isDarkLive),
                        tag = "live_tab_graphs",
                        onClick = { liveAnalysisTab = if (liveAnalysisTab == "GRAPHS") "NONE" else "GRAPHS" }
                    )
                    ColorfulChoiceChip(
                        label = "BAT HISTORY",
                        selected = liveAnalysisTab == "BAT",
                        gradient = CricketPalettes.emerald(isDarkLive),
                        tag = "live_tab_bat_history",
                        onClick = { liveAnalysisTab = if (liveAnalysisTab == "BAT") "NONE" else "BAT" }
                    )
                    ColorfulChoiceChip(
                        label = if (overCount > 0) "OVER ANALYSIS ($overCount)" else "OVER ANALYSIS",
                        selected = liveAnalysisTab == "OVER",
                        gradient = CricketPalettes.ocean(isDarkLive),
                        tag = "live_tab_over_analysis",
                        onClick = { liveAnalysisTab = if (liveAnalysisTab == "OVER") "NONE" else "OVER" }
                    )
                    ColorfulChoiceChip(
                        label = if (inn.ballHistory.isNotEmpty()) "BALL LOG (${inn.ballHistory.size})" else "BALL LOG",
                        selected = liveAnalysisTab == "LOG",
                        gradient = CricketPalettes.gold(isDarkLive),
                        tag = "live_tab_ball_log",
                        onClick = { liveAnalysisTab = if (liveAnalysisTab == "LOG") "NONE" else "LOG" }
                    )
                }

                AnimatedContent(
                    targetState = liveAnalysisTab,
                    transitionSpec = {
                        (fadeIn(tween(220)) + expandVertically()) togetherWith (fadeOut(tween(160)) + shrinkVertically())
                    },
                    label = "live_analysis_panel"
                ) { tab ->
                    when (tab) {
                        "GRAPHS" -> MatchGraphicalAnalysisSection(match = match)
                        "BAT" -> {
                            val activeIds = setOf(inn.strikerId, inn.nonStrikerId).filter { it.isNotBlank() }.toSet()
                            BatterBallHistorySection(
                                inn = inn,
                                onlyBatterIds = activeIds,
                                defaultExpandedAll = true
                            )
                        }
                        "OVER" -> OverAnalysisSection(inn = inn)
                        "LOG" -> FullBallHistoryTimeline(inn = inn, limit = 12)
                        else -> Spacer(modifier = Modifier.height(0.dp))
                    }
                }

                // Status CTA for Innings Break or Completed Match
                AnimatedVisibility(visible = match.status != MatchStatus.LIVE) {
                    Button(
                        onClick = {
                            if (match.status == MatchStatus.INNINGS_BREAK) showInningsBreakSheet = true
                            else showResultSheet = true
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = accents.gold, contentColor = Color(0xFF1F1300)),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth().height(52.dp)
                    ) {
                        Text(
                            if (match.status == MatchStatus.INNINGS_BREAK) "Start 2nd Innings" else "View Match Result & Trophy",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }

            // Tactile Colourful Scoring Pad
            Surface(
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                tonalElevation = 6.dp,
                shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        width = 1.dp,
                        brush = Brush.horizontalGradient(listOf(accents.emerald.copy(alpha = 0.45f), accents.cyanGlow.copy(alpha = 0.45f), accents.sixMagenta.copy(alpha = 0.35f))),
                        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
                    )
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ScoringPadButton("0", "DOT", listOf(Color(0xFF475569), Color(0xFF334155)), enabled = padEnabled, tag = "score_0", modifier = Modifier.weight(1f)) {
                            onRecordBall(0, ExtraType.NONE, 0, false, null, null, "")
                        }
                        ScoringPadButton("1", "RUN", listOf(Color(0xFF0284C7), Color(0xFF0369A1)), enabled = padEnabled, tag = "score_1", modifier = Modifier.weight(1f)) {
                            onRecordBall(1, ExtraType.NONE, 0, false, null, null, "")
                        }
                        ScoringPadButton("2", "RUNS", listOf(Color(0xFF2563EB), Color(0xFF1D4ED8)), enabled = padEnabled, tag = "score_2", modifier = Modifier.weight(1f)) {
                            onRecordBall(2, ExtraType.NONE, 0, false, null, null, "")
                        }
                        ScoringPadButton("3", "RUNS", listOf(Color(0xFF00B0FF), Color(0xFF00838F)), enabled = padEnabled, tag = "score_3", modifier = Modifier.weight(1f)) {
                            onRecordBall(3, ExtraType.NONE, 0, false, null, null, "")
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ScoringPadButton("4", "BOUNDARY", listOf(Color(0xFF2979FF), Color(0xFF00E5FF)), enabled = padEnabled, height = 66.dp, tag = "score_4", modifier = Modifier.weight(1.1f)) {
                            onRecordBall(4, ExtraType.NONE, 0, false, null, null, "")
                        }
                        ScoringPadButton("6", "MAXIMUM", listOf(Color(0xFFE040FB), Color(0xFFFF6D00)), enabled = padEnabled, height = 66.dp, tag = "score_6", modifier = Modifier.weight(1.1f)) {
                            onRecordBall(6, ExtraType.NONE, 0, false, null, null, "")
                        }
                        ScoringPadButton("OUT", "WICKET", listOf(Color(0xFFFF1744), Color(0xFFD500F9)), enabled = padEnabled, height = 66.dp, tag = "score_wicket", modifier = Modifier.weight(1.1f)) {
                            showWicketSheet = true
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        ScoringPadButton("WD", "Wide", listOf(Color(0xFF7C4DFF), Color(0xFF536DFE)), enabled = padEnabled, height = 52.dp, tag = "score_wide", modifier = Modifier.weight(1f)) {
                            activeExtraSheet = ExtraType.WIDE
                        }
                        ScoringPadButton("NB", "No Ball", listOf(Color(0xFFFF6D00), Color(0xFFFFAB00)), enabled = padEnabled, height = 52.dp, tag = "score_nb", modifier = Modifier.weight(1f)) {
                            activeExtraSheet = ExtraType.NO_BALL
                        }
                        ScoringPadButton("B", "Bye", listOf(Color(0xFF00897B), Color(0xFF1DE9B6)), enabled = padEnabled, height = 52.dp, tag = "score_bye", modifier = Modifier.weight(1f)) {
                            activeExtraSheet = ExtraType.BYE
                        }
                        ScoringPadButton("LB", "Leg Bye", listOf(Color(0xFF0097A7), Color(0xFF00E5FF)), enabled = padEnabled, height = 52.dp, tag = "score_lb", modifier = Modifier.weight(1f)) {
                            activeExtraSheet = ExtraType.LEG_BYE
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(52.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (canUndo) Color(0xFFB35A00) else Color(0xFF1D2421))
                                .padding(bottom = 4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        if (canUndo) Brush.verticalGradient(listOf(Color(0xFFFFE57F), Color(0xFFFF9100)))
                                        else Brush.verticalGradient(listOf(Color(0xFF3A4440), Color(0xFF2B3430)))
                                    )
                                    .border(
                                        width = 1.2.dp,
                                        color = if (canUndo) Color.White.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.12f),
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                    .clickable(enabled = canUndo) { onUndo() }
                                    .testTag("undo_button"),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = "Undo last ball", tint = if (canUndo) Color(0xFF221600) else Color.White.copy(alpha = 0.4f), modifier = Modifier.size(17.dp))
                                    Text("UNDO", style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp, fontWeight = FontWeight.ExtraBold), color = if (canUndo) Color(0xFF221600) else Color.White.copy(alpha = 0.4f))
                                }
                            }
                        }
                    }
                }
            }
        }

        // Full-Screen Celebration Particle Overlay (respects Xtra Settings toggle)
        if (celebrationFxEnabled) {
            CelebrationOverlay(
                event = celebration,
                onDismiss = onDismissCelebration
            )
        }
    }

    // Active Sheets
    if (showWicketSheet) {
        WicketDetailsSheet(
            match = match,
            onDismiss = { showWicketSheet = false },
            onConfirmWicket = { type, dismissedId, fielder, runs ->
                showWicketSheet = false
                onRecordBall(runs, ExtraType.NONE, 0, true, type, dismissedId, fielder)
            }
        )
    }

    val currentExtra = activeExtraSheet
    if (currentExtra != null) {
        ExtrasDetailsSheet(
            extraType = currentExtra,
            match = match,
            onDismiss = { activeExtraSheet = null },
            onConfirmExtra = { batRuns, extraAdd, isW, dType, outId, fielder ->
                activeExtraSheet = null
                onRecordBall(batRuns, currentExtra, extraAdd, isW, dType, outId, fielder)
            }
        )
    }

    if (showBatterPicker && inn.needsNewBatter && match.status == MatchStatus.LIVE) {
        val available = remember(match) { CricketScoringEngine.availableNextBatters(match) }
        if (available.isNotEmpty()) {
            SelectPlayerSheet(
                title = "Select Next Batter",
                subtitle = "Choose who walks out to the crease for ${inn.battingTeamName}",
                players = available,
                accentColor = accents.emerald,
                onDismiss = { showBatterPicker = false },
                onSelect = {
                    showBatterPicker = false
                    onSelectNextBatter(it.id)
                }
            )
        }
    }

    if (showBowlerPicker && match.status == MatchStatus.LIVE && !inn.needsNewBatter) {
        SelectPlayerSheet(
            title = if (inn.needsNewBowler) "Over Complete — Choose Bowler" else "Change Bowler",
            subtitle = "Select the next bowler for ${inn.bowlingTeamName}",
            players = match.bowlingPlayers,
            accentColor = accents.noBallOrange,
            disabledPlayerId = if (inn.needsNewBowler && match.bowlingPlayers.size > 1) inn.lastCompletedBowlerId else null,
            subtextProvider = { p ->
                val st = inn.bowlerStats[p.id]
                if (st != null && (st.legalBalls > 0 || st.runsConceded > 0)) {
                    "${st.oversText} ov • ${st.wickets}/${st.runsConceded} • Ec ${formatDecimal(st.economy, 1)}"
                } else if (p.roleTag.isNotBlank()) p.roleTag else "Fresh bowler"
            },
            onDismiss = { showBowlerPicker = false },
            onSelect = {
                showBowlerPicker = false
                onSelectBowler(it.id)
            }
        )
    }

    if (showEditTeamsSheet) {
        EditTeamsPlayersSheet(
            match = match,
            onDismiss = { showEditTeamsSheet = false },
            onSave = onEditTeamsPlayers
        )
    }

    if (showShareSheet) {
        ShareMatchSheet(
            match = match,
            onEnableShare = onEnableShare,
            onDisableShare = onDisableShare,
            onDismiss = { showShareSheet = false }
        )
    }

    if (showInningsBreakSheet && match.status == MatchStatus.INNINGS_BREAK) {
        InningsBreakSheet(
            match = match,
            onStartSecondInnings = { s, ns, b ->
                showInningsBreakSheet = false
                onStartSecondInnings(s, ns, b)
            },
            onViewScorecard = {
                showInningsBreakSheet = false
                onScorecard()
            },
            onDismiss = { showInningsBreakSheet = false }
        )
    }

    if (match.status == MatchStatus.COMPLETED && showResultSheet) {
        MatchCompletedSheet(
            match = match,
            onViewScorecard = {
                showResultSheet = false
                onScorecard()
            },
            onShare = {
                showResultSheet = false
                showShareSheet = true
            },
            onGoHome = {
                showResultSheet = false
                onBack()
            }
        )
    }

    if (showDlsSheet) {
        DlsCalculatorSheet(
            match = match,
            onDismiss = { showDlsSheet = false }
        )
    }

    if (showCorrectionSheet) {
        ManualCorrectionSheet(
            match = match,
            onDismiss = { showCorrectionSheet = false },
            onApply = { r, w, b ->
                showCorrectionSheet = false
                onApplyManualCorrection(r, w, b)
            }
        )
    }

    if (showStatusSheet) {
        SpecialMatchStatusSheet(
            match = match,
            onDismiss = { showStatusSheet = false },
            onApplyStatus = { txt, done ->
                showStatusSheet = false
                onApplySpecialStatus(txt, done)
            }
        )
    }
}

@Composable
private fun ProToolChip(
    label: String,
    accent: Color,
    tag: String,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = accent.copy(alpha = 0.14f),
        modifier = Modifier
            .border(1.dp, accent.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .testTag(tag)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.Black,
                fontSize = 12.sp,
                letterSpacing = 0.4.sp
            ),
            color = accent,
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 10.dp)
        )
    }
}

@Composable
private fun LiveAnalysisToggleChip(
    label: String,
    accent: Color,
    selected: Boolean,
    tag: String,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (selected) accent else accent.copy(alpha = 0.14f),
        modifier = Modifier
            .border(1.4.dp, if (selected) Color.White.copy(alpha = 0.85f) else accent.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .testTag(tag)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.Black,
                fontSize = 11.sp,
                letterSpacing = 0.4.sp
            ),
            color = if (selected) (if (CricketTheme.accents.isDark) Color(0xFF04131B) else Color.White) else accent,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp)
        )
    }
}

@Composable
private fun BatterRow(
    name: String,
    isStriker: Boolean,
    runs: Int,
    balls: Int,
    fours: Int,
    sixes: Int,
    sr: Double,
    onTap: () -> Unit
) {
    val accents = CricketTheme.accents
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(
                if (isStriker) Brush.horizontalGradient(listOf(accents.emerald.copy(alpha = 0.24f), accents.cyanGlow.copy(alpha = 0.1f)))
                else Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent))
            )
            .clickable(onClick = onTap)
            .padding(horizontal = 10.dp, vertical = 9.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            if (isStriker) {
                Icon(Icons.Rounded.SportsCricket, contentDescription = "On strike", tint = accents.gold, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
            } else {
                Spacer(modifier = Modifier.width(22.dp))
            }
            Text(
                text = if (isStriker) "$name*" else name,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = if (isStriker) FontWeight.Black else FontWeight.ExtraBold
                ),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "$runs($balls)",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                color = if (isStriker) accents.emerald else MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "${fours}x4 ${sixes}x6",
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "SR ${sr.toInt()}",
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.ExtraBold),
                color = accents.cyanGlow
            )
        }
    }
}

package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.engine.CricketScoringEngine
import com.example.engine.TournamentEngine
import com.example.i18n.AppLanguage
import com.example.i18n.BoundaryI18n
import com.example.model.CricketMatch
import com.example.model.InningsState
import com.example.model.formatDecimal
import com.example.ui.components.AnimatedBoundaryLogo
import com.example.ui.components.AnimatedStadiumBackground
import com.example.ui.components.ColorfulActionButton
import com.example.ui.components.ColorfulBannerCard
import com.example.ui.components.ColorfulSectionBox
import com.example.ui.components.CricketPalettes
import com.example.ui.components.MatchGraphicalAnalysisSection
import com.example.ui.components.TeamMonogram
import com.example.ui.components.WinProbabilityMeter
import com.example.ui.theme.CricketTheme
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun MatchResultScreen(
    match: CricketMatch,
    isOnlineSignedIn: Boolean,
    userDisplayName: String,
    onScorecard: () -> Unit,
    onOpenHistory: () -> Unit,
    onStartSuperOver: () -> Unit,
    onNewMatch: () -> Unit,
    onHome: () -> Unit
) {
    BackHandler { onHome() }

    val accents = CricketTheme.accents
    val isDark = accents.isDark
    val isBn = BoundaryI18n.language == AppLanguage.BN
    val context = LocalContext.current

    var visible by remember(match.id) { mutableStateOf(false) }
    LaunchedEffect(match.id) { visible = true }

    val potm = remember(match) { CricketScoringEngine.playerOfTheMatch(match) }
    val (winA, winB) = remember(match) { TournamentEngine.computeWinProbability(match) }

    val isTie = remember(match.resultText) {
        match.resultText.contains("tie", ignoreCase = true)
    }
    val isTargetChased = remember(match) {
        val inn2 = match.innings2
        val target = inn2?.targetRuns
        inn2 != null && target != null && inn2.totalRuns >= target
    }
    val isSpecial = remember(match.resultText) {
        match.resultText.contains("abandon", ignoreCase = true) ||
            match.resultText.contains("walkover", ignoreCase = true) ||
            match.resultText.contains("no result", ignoreCase = true)
    }

    val winnerTeamName = remember(match, isTie, isSpecial) {
        when {
            isTie || isSpecial -> null
            match.innings2 != null && match.innings2.totalRuns > match.innings1.totalRuns -> match.innings2.battingTeamName
            match.innings2 != null && match.innings1.totalRuns > match.innings2.totalRuns -> match.innings1.battingTeamName
            match.resultText.contains(" won", ignoreCase = true) -> match.resultText.substringBefore(" won").trim()
            else -> null
        }
    }

    val badgeLabel = remember(isTie, isTargetChased, isSpecial, isBn) {
        when {
            isTie -> if (isBn) "ম্যাচ টাই হয়েছে!" else "MATCH TIED"
            isTargetChased -> if (isBn) "টার্গেট চেজ সম্পন্ন!" else "TARGET CHASED!"
            isSpecial -> if (isBn) "ম্যাচ সম্পন্ন" else "MATCH ENDED"
            else -> if (isBn) "ম্যাচ সম্পন্ন!" else "MATCH COMPLETE!"
        }
    }

    val heroTitle = remember(winnerTeamName, isTie, isBn, match.resultText) {
        when {
            isTie -> if (isBn) "ম্যাচ টাই!" else "It's a Tie!"
            winnerTeamName != null -> if (isBn) "$winnerTeamName জয়ী!" else "$winnerTeamName Won!"
            else -> match.resultText.ifBlank { if (isBn) "ম্যাচ শেষ" else "Match Complete" }
        }
    }

    val trophyScale by animateFloatAsState(
        targetValue = if (visible) 1f else 0.4f,
        animationSpec = spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMediumLow),
        label = "result_trophy_scale"
    )
    val pulseTransition = rememberInfiniteTransition(label = "result_pulse")
    val confettiPhase by pulseTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(9000, easing = FastOutSlowInEasing), RepeatMode.Restart),
        label = "result_confetti_phase"
    )
    val haloScale by pulseTransition.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.09f,
        animationSpec = infiniteRepeatable(tween(1400, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "result_halo_scale"
    )

    val topBatters = remember(match) {
        (match.innings1.batterStats.values + (match.innings2?.batterStats?.values ?: emptyList()))
            .filter { it.balls > 0 || it.runs > 0 }
            .sortedWith(compareByDescending<com.example.model.BatterStat> { it.runs }.thenBy { it.balls })
            .take(3)
    }
    val topBowlers = remember(match) {
        (match.innings1.bowlerStats.values + (match.innings2?.bowlerStats?.values ?: emptyList()))
            .filter { it.legalBalls > 0 || it.wickets > 0 }
            .sortedWith(compareByDescending<com.example.model.BowlerStat> { it.wickets }.thenBy { it.runsConceded })
            .take(3)
    }

    val shareResult: () -> Unit = {
        val sb = StringBuilder().apply {
            appendLine("Cricket Scoring App — Match Result")
            appendLine(match.title)
            appendLine("• ${match.innings1.battingTeamName}: ${match.innings1.totalRuns}/${match.innings1.wickets} (${match.innings1.oversText} ov)")
            match.innings2?.let {
                appendLine("• ${it.battingTeamName}: ${it.totalRuns}/${it.wickets} (${it.oversText} ov)")
            }
            if (match.resultText.isNotBlank()) appendLine("Result: ${match.resultText}")
            potm?.let { appendLine("Player of the Match: ${it.first} (${it.second})") }
        }
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, sb.toString().trim())
        }
        context.startActivity(Intent.createChooser(intent, "Share Match Result"))
    }

    val heroGradient = when {
        isTie -> if (isDark) listOf(Color(0xFF3E2723), Color(0xFF281915), Color(0xFF1A1E2E))
            else listOf(Color(0xFFFFF3E0), Color(0xFFFFE0B2), Color(0xFFFFF8E1))
        isTargetChased -> if (isDark) listOf(Color(0xFF0E2A47), Color(0xFF172554), Color(0xFF102027))
            else listOf(Color(0xFFE3F2FD), Color(0xFFEDE7F6), Color(0xFFE8F5E9))
        else -> if (isDark) listOf(Color(0xFF12263F), Color(0xFF241B3E), Color(0xFF0E1B2A))
            else listOf(Color(0xFFE8F0FE), Color(0xFFFFF8E1), Color(0xFFE0F2FE))
    }

    val heroBorder = when {
        isTie -> accents.noBallOrange
        isTargetChased -> accents.cyanGlow
        else -> accents.gold
    }

    AnimatedStadiumBackground(intensity = 1.0f) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .widthIn(max = 640.dp)
                .align(Alignment.TopCenter)
        ) {
            // Top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onHome, modifier = Modifier.testTag("result_back_home_icon")) {
                    Icon(
                        Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back to Home",
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }
                AnimatedBoundaryLogo(size = 32.dp)
                Spacer(modifier = Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isBn) "ম্যাচ রেজাল্ট" else "Match Result",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Black),
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${match.oversLimit} Overs • ${if (match.venue.isNotBlank()) match.venue else "Completed"}",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(onClick = shareResult, modifier = Modifier.testTag("result_share_button")) {
                    Icon(
                        Icons.Rounded.Share,
                        contentDescription = "Share match result",
                        tint = accents.buttonBg
                    )
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Celebratory Hero Result Card
                item {
                    AnimatedVisibility(
                        visible = visible,
                        enter = fadeIn(tween(350)) + slideInVertically(tween(420)) { 30 }
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(26.dp))
                                .background(Brush.linearGradient(heroGradient))
                                .border(2.dp, heroBorder.copy(alpha = if (isDark) 0.72f else 0.85f), RoundedCornerShape(26.dp))
                        ) {
                            // Subtle celebratory confetti canvas
                            Canvas(modifier = Modifier.matchParentSize()) {
                                val palette = listOf(
                                    Color(0xFFF59E0B),
                                    Color(0xFF0EA5E9),
                                    Color(0xFFEC4899),
                                    Color(0xFF10B981),
                                    Color(0xFF8B5CF6)
                                )
                                for (i in 0 until 18) {
                                    val angleRad = Math.toRadians((i * 20.0 + confettiPhase * 0.4))
                                    val rx = size.width * (0.08f + (i % 6) * 0.16f)
                                    val ry = size.height * (0.12f + ((i * 7) % 10) * 0.075f)
                                    val dx = cos(angleRad).toFloat() * 8f
                                    val dy = sin(angleRad).toFloat() * 6f
                                    val color = palette[i % palette.size].copy(alpha = if (isDark) 0.34f else 0.28f)
                                    if (i % 2 == 0) {
                                        drawCircle(color = color, radius = 4.dp.toPx(), center = Offset(rx + dx, ry + dy))
                                    } else {
                                        rotate(degrees = (i * 33f + confettiPhase), pivot = Offset(rx + dx, ry + dy)) {
                                            drawLine(
                                                color = color,
                                                start = Offset(rx + dx - 5.dp.toPx(), ry + dy),
                                                end = Offset(rx + dx + 5.dp.toPx(), ry + dy),
                                                strokeWidth = 3.dp.toPx(),
                                                cap = StrokeCap.Round
                                            )
                                        }
                                    }
                                }
                            }

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 18.dp, vertical = 22.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = heroBorder.copy(alpha = if (isDark) 0.26f else 0.20f),
                                    modifier = Modifier.border(1.4.dp, heroBorder.copy(alpha = 0.75f), CircleShape)
                                ) {
                                    Text(
                                        text = badgeLabel,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = FontWeight.Black,
                                            letterSpacing = 1.2.sp
                                        ),
                                        color = if (isDark) Color.White else MaterialTheme.colorScheme.onBackground,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                                    )
                                }

                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(vertical = 4.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(86.dp)
                                            .scale(haloScale)
                                            .clip(CircleShape)
                                            .background(heroBorder.copy(alpha = if (isDark) 0.22f else 0.18f))
                                    )
                                    Box(
                                        modifier = Modifier
                                            .size(68.dp)
                                            .scale(trophyScale)
                                            .clip(CircleShape)
                                            .background(
                                                Brush.linearGradient(
                                                    listOf(Color(0xFFF59E0B), Color(0xFFD97706))
                                                )
                                            )
                                            .border(2.dp, Color.White.copy(alpha = 0.65f), CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.EmojiEvents,
                                            contentDescription = "Match trophy",
                                            tint = Color.White,
                                            modifier = Modifier.size(38.dp)
                                        )
                                    }
                                }

                                Text(
                                    text = heroTitle,
                                    style = MaterialTheme.typography.headlineMedium.copy(
                                        fontWeight = FontWeight.Black,
                                        fontSize = 26.sp
                                    ),
                                    color = MaterialTheme.colorScheme.onBackground,
                                    textAlign = TextAlign.Center
                                )

                                if (match.resultText.isNotBlank()) {
                                    Text(
                                        text = match.resultText,
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = if (isDark) accents.gold else accents.fourBlue,
                                        textAlign = TextAlign.Center
                                    )
                                }

                                Text(
                                    text = match.title,
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )

                                // Storage Confirmation Pill
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.surface.copy(alpha = if (isDark) 0.65f else 0.88f),
                                    modifier = Modifier.border(
                                        1.dp,
                                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
                                        CircleShape
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (isOnlineSignedIn) Icons.Rounded.CloudDone else Icons.Rounded.PhoneAndroid,
                                            contentDescription = null,
                                            tint = if (isOnlineSignedIn) accents.cyanGlow else accents.gold,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = if (isOnlineSignedIn) {
                                                "Saved to ${userDisplayName.substringBefore(" ")}'s ID & Device"
                                            } else {
                                                "Auto-saved in Device History"
                                            },
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Side-by-side Innings Score Cards
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        InningsResultCard(
                            innings = match.innings1,
                            label = if (isBn) "১ম ইনিংস" else "1ST INNINGS",
                            isWinner = winnerTeamName != null && match.innings1.battingTeamName == winnerTeamName,
                            accent = accents.fourBlue,
                            modifier = Modifier.weight(1f)
                        )
                        val inn2 = match.innings2
                        if (inn2 != null) {
                            InningsResultCard(
                                innings = inn2,
                                label = if (isBn) "২য় ইনিংস" else "2ND INNINGS",
                                isWinner = winnerTeamName != null && inn2.battingTeamName == winnerTeamName,
                                accent = accents.gold,
                                modifier = Modifier.weight(1f)
                            )
                        } else {
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                modifier = Modifier
                                    .weight(1f)
                                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f), RoundedCornerShape(20.dp))
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.Center,
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = if (isBn) "২য় ইনিংস" else "2ND INNINGS",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = "—",
                                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Black),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = if (isBn) "অনুষ্ঠিত হয়নি" else "Not played",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                // Final Win % Meter
                item {
                    WinProbabilityMeter(
                        teamAName = match.teamAName,
                        teamBName = match.teamBName,
                        teamAPercent = winA,
                        teamBPercent = winB,
                        badgeLabel = if (isBn) "চূড়ান্ত %" else "FINAL %",
                        compact = false
                    )
                }

                // Player of the Match Card
                if (potm != null) {
                    item {
                        ColorfulBannerCard(
                            gradient = CricketPalettes.gold(isDark),
                            cornerRadius = 22.dp,
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(50.dp)
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.24f))
                                        .border(1.4.dp, Color.White.copy(alpha = 0.55f), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Rounded.Star, contentDescription = "Player of the Match", tint = Color.White, modifier = Modifier.size(28.dp))
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (isBn) "ম্যাচ সেরা খেলোয়াড়" else "PLAYER OF THE MATCH",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black, letterSpacing = 0.8.sp),
                                        color = Color.White.copy(alpha = 0.88f)
                                    )
                                    Text(
                                        text = potm.first,
                                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Black),
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = potm.second,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                        color = Color.White.copy(alpha = 0.92f)
                                    )
                                }
                            }
                        }
                    }
                }

                // Action Buttons Grid
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (isTie) {
                            ColorfulActionButton(
                                label = if (isBn) "সুপার ওভার শুরু করুন" else "PLAY SUPER OVER",
                                gradient = CricketPalettes.sunset(isDark),
                                icon = Icons.Rounded.Bolt,
                                height = 52.dp,
                                onClick = onStartSuperOver,
                                tag = "result_super_over_button",
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            ColorfulActionButton(
                                label = if (isBn) "স্কোরকার্ড" else "Full Scorecard",
                                gradient = CricketPalettes.royalBlue(isDark),
                                icon = Icons.Rounded.Assessment,
                                height = 50.dp,
                                onClick = onScorecard,
                                tag = "result_scorecard_button",
                                modifier = Modifier.weight(1f)
                            )
                            ColorfulActionButton(
                                label = if (isBn) "ম্যাচ হিস্ট্রি" else "Match History",
                                gradient = CricketPalettes.indigo(isDark),
                                icon = Icons.Rounded.History,
                                height = 50.dp,
                                onClick = onOpenHistory,
                                tag = "result_history_button",
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            ColorfulActionButton(
                                label = if (isBn) "নতুন ম্যাচ" else "New Match",
                                gradient = CricketPalettes.emerald(isDark),
                                icon = Icons.Rounded.Add,
                                height = 48.dp,
                                onClick = onNewMatch,
                                tag = "result_new_match_button",
                                modifier = Modifier.weight(1f)
                            )
                            ColorfulActionButton(
                                label = if (isBn) "হোম" else "Home",
                                gradient = CricketPalettes.ocean(isDark),
                                icon = Icons.Rounded.Home,
                                height = 48.dp,
                                onClick = onHome,
                                tag = "result_home_button",
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                // Top Performers Highlight
                if (topBatters.isNotEmpty() || topBowlers.isNotEmpty()) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            ColorfulSectionBox(
                                title = if (isBn) "সেরা ব্যাটার" else "TOP BATTERS",
                                icon = Icons.Rounded.Star,
                                headerGradient = CricketPalettes.royalBlue(isDark),
                                bodyPadding = PaddingValues(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                if (topBatters.isEmpty()) {
                                    Text("—", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                } else {
                                    topBatters.forEach { b ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = b.name,
                                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Text(
                                                text = "${b.runs}(${b.balls})",
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Black),
                                                color = accents.fourBlue
                                            )
                                        }
                                    }
                                }
                            }
                            ColorfulSectionBox(
                                title = if (isBn) "সেরা বোলার" else "TOP BOWLERS",
                                icon = Icons.Rounded.Bolt,
                                headerGradient = CricketPalettes.crimson(isDark),
                                bodyPadding = PaddingValues(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                if (topBowlers.isEmpty()) {
                                    Text("—", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                } else {
                                    topBowlers.forEach { bw ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = bw.name,
                                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Text(
                                                text = "${bw.wickets}/${bw.runsConceded}",
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Black),
                                                color = accents.wicketRed
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Team, Over & Ball Graphical Analysis
                item {
                    MatchGraphicalAnalysisSection(match = match)
                }

                item { Spacer(modifier = Modifier.height(24.dp)) }
            }
        }
    }
}

@Composable
private fun InningsResultCard(
    innings: InningsState,
    label: String,
    isWinner: Boolean,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val accents = CricketTheme.accents
    val isDark = accents.isDark
    val fours = remember(innings) { innings.batterStats.values.sumOf { it.fours } }
    val sixes = remember(innings) { innings.batterStats.values.sumOf { it.sixes } }

    val shape = RoundedCornerShape(20.dp)
    val borderColor = if (isWinner) accents.gold else accent
    Box(
        modifier = modifier
            .clip(shape)
            .background(if (isDark) Color(0xFF07111E) else borderColor.copy(alpha = 0.2f))
            .padding(bottom = 3.dp)
    ) {
        Surface(
            shape = shape,
            color = if (isDark) Color(0xFF0F2136) else Color.White,
            modifier = Modifier
                .fillMaxWidth()
                .border(
                    width = if (isWinner) 2.dp else 1.4.dp,
                    color = borderColor.copy(alpha = if (isWinner) 0.9f else if (isDark) 0.55f else 0.45f),
                    shape = shape
                )
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black),
                    color = accent
                )
                if (isWinner) {
                    Surface(
                        shape = CircleShape,
                        color = accents.gold
                    ) {
                        Text(
                            text = "WON",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Black),
                            color = Color(0xFF1F1300),
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TeamMonogram(innings.battingTeamName, listOf(accent, accents.cyanGlow), size = 30.dp)
                Text(
                    text = innings.battingTeamName,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "${innings.totalRuns}/${innings.wickets}",
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Black),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "(${innings.oversText})",
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 4.dp)
                )
            }
            Text(
                text = "RR ${formatDecimal(innings.runRate)} • Ext ${innings.totalExtras} • ${fours}×4 ${sixes}×6",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        }
    }
}

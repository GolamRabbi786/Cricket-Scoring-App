package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Leaderboard
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SportsCricket
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.engine.TournamentEngine
import com.example.i18n.AppLanguage
import com.example.i18n.BoundaryI18n
import com.example.model.ActivityLogEntry
import com.example.model.CloudMatchCard
import com.example.model.CricketMatch
import com.example.model.MatchStatus
import com.example.ui.components.AnimatedStadiumBackground
import com.example.ui.components.LivePulseDot
import com.example.ui.components.SyncBadgeChip
import com.example.ui.components.TeamMonogram
import com.example.ui.theme.CricketTheme
import com.example.viewmodel.UiState

@Composable
fun HomeScreen(
    userDisplayName: String,
    isOnlineSignedIn: Boolean = false,
    isNetworkAvailable: Boolean = false,
    isSyncing: Boolean = false,
    darkTheme: Boolean,
    language: AppLanguage = AppLanguage.EN,
    activeMatch: CricketMatch?,
    localHistory: List<CricketMatch>,
    cloudState: UiState<List<CloudMatchCard>>,
    tournamentCount: Int = 0,
    teamCount: Int = 0,
    playerCount: Int = 0,
    venueCount: Int = 0,
    netBalanceBdt: Double = 0.0,
    recentActivities: List<ActivityLogEntry> = emptyList(),
    onOpenDrawer: () -> Unit = {},
    onToggleLanguage: () -> Unit = {},
    onToggleTheme: () -> Unit,
    onSyncNow: () -> Unit = {},
    onSignOut: () -> Unit,
    onNewMatch: () -> Unit,
    onQuickMatch: () -> Unit,
    onResumeMatch: (CricketMatch) -> Unit,
    onWatchLiveCode: (String) -> Unit,
    onDeleteMatch: (String) -> Unit,
    onOpenTournaments: () -> Unit = {},
    onOpenTeamsPlayers: () -> Unit = {},
    onOpenLeaderboards: () -> Unit = {},
    onOpenHistory: () -> Unit = {},
    onOpenCloudMatch: (CloudMatchCard) -> Unit = {},
    onOpenFinance: () -> Unit = {},
    onOpenAdmin: () -> Unit = {}
) {
    val accents = CricketTheme.accents
    val copy = BoundaryI18n.copy
    var showWatchDialog by remember { mutableStateOf(false) }
    var shareCodeInput by remember { mutableStateOf("") }
    var showContent by remember { mutableStateOf(false) }

    val liveMatchesCount = remember(localHistory) { localHistory.count { it.status == MatchStatus.LIVE } }
    val completedMatchesCount = remember(localHistory) { localHistory.count { it.status == MatchStatus.COMPLETED } }
    val topBatters = remember(localHistory) { TournamentEngine.aggregateBatters(localHistory).take(2) }
    val topBowlers = remember(localHistory) { TournamentEngine.aggregateBowlers(localHistory).take(2) }

    LaunchedEffect(Unit) { showContent = true }

    AnimatedStadiumBackground(intensity = 1.0f) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .widthIn(max = 680.dp)
                .align(Alignment.TopCenter),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Top Boundary Header with Drawer & EN/BN Toggle
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        IconButton(
                            onClick = onOpenDrawer,
                            modifier = Modifier.testTag("home_drawer_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Menu,
                                contentDescription = "Open navigation menu",
                                tint = accents.emerald
                            )
                        }
                        com.example.ui.components.AnimatedBoundaryLogo(size = 34.dp)
                        Spacer(modifier = Modifier.width(6.dp))
                        Column {
                            Text(
                                text = copy.appName,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontSize = 15.5.sp,
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = (-0.2).sp
                                ),
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                SyncBadgeChip(
                                    isOnlineSignedIn = isOnlineSignedIn,
                                    isNetworkAvailable = isNetworkAvailable,
                                    isSyncing = isSyncing
                                )
                                val cleanUser = userDisplayName.substringBefore(" ")
                                if (isOnlineSignedIn && cleanUser.isNotBlank() && !cleanUser.equals("Offline", ignoreCase = true)) {
                                    Text(
                                        text = cleanUser,
                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        val langBg = if (darkTheme) accents.fourBlue.copy(alpha = 0.22f) else Color(0xFFE0F2FE)
                        val langFg = if (darkTheme) Color(0xFF7DD3FC) else Color(0xFF0369A1)
                        Surface(
                            shape = CircleShape,
                            color = langBg,
                            modifier = Modifier
                                .border(1.4.dp, langFg.copy(alpha = 0.6f), CircleShape)
                                .clickable(onClick = onToggleLanguage)
                                .testTag("home_language_toggle")
                        ) {
                            Text(
                                text = if (language == AppLanguage.EN) "বাংলা" else "EN",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black),
                                color = langFg,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                            )
                        }
                        IconButton(
                            onClick = onToggleTheme,
                            modifier = Modifier.testTag("theme_toggle_button")
                        ) {
                            Icon(
                                imageVector = if (darkTheme) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                                contentDescription = "Toggle light or dark stadium theme",
                                tint = if (darkTheme) accents.gold else MaterialTheme.colorScheme.onBackground
                            )
                        }
                        IconButton(
                            onClick = onSignOut,
                            modifier = Modifier.testTag("sign_out_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Logout,
                                contentDescription = if (isOnlineSignedIn) "Sign out" else "Switch to online sign-in",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Hero Stadium Banner with Active Match Resume
            item {
                AnimatedVisibility(
                    visible = showContent,
                    enter = fadeIn() + slideInVertically { 24 }
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(192.dp)
                            .clip(RoundedCornerShape(26.dp))
                            .border(1.dp, accents.emerald.copy(alpha = 0.4f), RoundedCornerShape(26.dp))
                            .clickable {
                                if (activeMatch != null) onResumeMatch(activeMatch) else onNewMatch()
                            }
                            .testTag("hero_banner_card")
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_stadium_hero_1797747510227),
                            contentDescription = "Stadium hero banner",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(
                                            Color(0xFF04140E).copy(alpha = 0.25f),
                                            Color(0xFF04140E).copy(alpha = 0.88f)
                                        )
                                    )
                                )
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(20.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    color = if (activeMatch != null && activeMatch.status == MatchStatus.LIVE)
                                        accents.wicketRed else accents.emerald,
                                    shape = CircleShape
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    ) {
                                        if (activeMatch != null && activeMatch.status == MatchStatus.LIVE) {
                                            LivePulseDot(color = Color.White, size = 7.dp)
                                        }
                                        Text(
                                            text = if (activeMatch != null) activeMatch.status.label else "READY TO PLAY",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (activeMatch != null && activeMatch.status == MatchStatus.LIVE)
                                                Color.White else Color(0xFF061511)
                                        )
                                    }
                                }
                                if (activeMatch?.sharingEnabled == true && activeMatch.shareCode.isNotBlank()) {
                                    Surface(
                                        color = accents.gold.copy(alpha = 0.92f),
                                        shape = CircleShape
                                    ) {
                                        Text(
                                            text = "LIVE • ${activeMatch.shareCode}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color(0xFF061511),
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                        )
                                    }
                                }
                            }

                            if (activeMatch != null) {
                                val inn = activeMatch.activeInnings
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.Bottom
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = activeMatch.title,
                                            style = MaterialTheme.typography.titleLarge,
                                            color = Color.White,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Row(verticalAlignment = Alignment.Bottom) {
                                            Text(
                                                text = "${inn.totalRuns}/${inn.wickets}",
                                                style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.ExtraBold),
                                                color = accents.gold
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = "(${inn.oversText}/${activeMatch.oversLimit} ov)",
                                                style = MaterialTheme.typography.titleSmall,
                                                color = Color.White.copy(alpha = 0.85f),
                                                modifier = Modifier.padding(bottom = 4.dp)
                                            )
                                        }
                                        Text(
                                            text = activeMatch.resultText,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = Color.White.copy(alpha = 0.78f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(52.dp)
                                            .clip(CircleShape)
                                            .background(Brush.linearGradient(listOf(Color(0xFF0EA5E9), Color(0xFF2563EB))))
                                            .border(1.5.dp, Color.White.copy(alpha = 0.55f), CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.PlayArrow,
                                            contentDescription = "Resume match",
                                            tint = Color.White,
                                            modifier = Modifier.size(32.dp)
                                        )
                                    }
                                }
                            } else {
                                Column {
                                    Text(
                                        text = "Start Scoring Live",
                                        style = MaterialTheme.typography.headlineLarge,
                                        color = Color.White
                                    )
                                    Text(
                                        text = "Custom teams (2–22 players), animated boundaries, full dismissals & cloud share.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = Color.White.copy(alpha = 0.82f)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Colorful Action Grid (Primary Scoring)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ColorfulActionTile(
                        title = copy.newMatch,
                        subtitle = "Custom Overs • 2–22",
                        icon = Icons.Rounded.Add,
                        gradient = listOf(Color(0xFF1565C0), Color(0xFF00ACC1)),
                        tag = "new_match_button",
                        modifier = Modifier.weight(1f),
                        onClick = onNewMatch
                    )
                    ColorfulActionTile(
                        title = copy.quickMatch,
                        subtitle = "Instant kickoff",
                        icon = Icons.Rounded.Bolt,
                        gradient = listOf(Color(0xFFEF6C00), Color(0xFFD81B60)),
                        tag = "quick_match_button",
                        modifier = Modifier.weight(1f),
                        onClick = onQuickMatch
                    )
                }
            }

            // KPI Sports Analytics Grid
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        KpiStatCard(copy.totalMatches, "${localHistory.size}", accents.emerald, Modifier.weight(1f))
                        KpiStatCard(copy.liveMatches, "$liveMatchesCount", accents.wicketRed, Modifier.weight(1f))
                        KpiStatCard(copy.completed, "$completedMatchesCount", accents.cyanGlow, Modifier.weight(1f))
                        KpiStatCard(copy.activeTournaments, "$tournamentCount", accents.gold, Modifier.weight(1f))
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        KpiStatCard(copy.totalTeams, "$teamCount", accents.fourBlue, Modifier.weight(1f))
                        KpiStatCard(copy.totalPlayers, "$playerCount", accents.sixMagenta, Modifier.weight(1f))
                        KpiStatCard(copy.venues, "$venueCount", accents.noBallOrange, Modifier.weight(1f))
                        KpiStatCard(
                            copy.balance,
                            "৳${netBalanceBdt.toInt()}",
                            if (netBalanceBdt >= 0) accents.emerald else accents.wicketRed,
                            Modifier.weight(1f)
                        )
                    }
                }
            }

            // Platform Modules Grid — Colorful 3D Animated Tiles
            item {
                AnimatedVisibility(
                    visible = showContent,
                    enter = fadeIn(tween(380, delayMillis = 80)) +
                        scaleIn(initialScale = 0.94f, animationSpec = spring(dampingRatio = 0.7f)) +
                        slideInVertically(tween(380, delayMillis = 80)) { 18 }
                ) {
                    val shimmerTransition = rememberInfiniteTransition(label = "modules_shimmer")
                    val shimmerOffset by shimmerTransition.animateFloat(
                        initialValue = -0.6f,
                        targetValue = 1.6f,
                        animationSpec = infiniteRepeatable(
                            animation = tween(durationMillis = 3600, easing = LinearEasing),
                            repeatMode = RepeatMode.Restart
                        ),
                        label = "modules_shimmer_offset"
                    )
                    val isDark = accents.isDark

                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            ModuleNavTile(
                                label = copy.tournaments,
                                icon = Icons.Rounded.EmojiEvents,
                                gradient = if (isDark) listOf(Color(0xFFD97706), Color(0xFFB45309))
                                else listOf(Color(0xFFF59E0B), Color(0xFFEA580C)),
                                shimmerProgress = shimmerOffset,
                                tag = "nav_tournaments",
                                modifier = Modifier.weight(1f),
                                onClick = onOpenTournaments
                            )
                            ModuleNavTile(
                                label = copy.teamsPlayers,
                                icon = Icons.Rounded.Groups,
                                gradient = if (isDark) listOf(Color(0xFF0891B2), Color(0xFF0369A1))
                                else listOf(Color(0xFF06B6D4), Color(0xFF0284C7)),
                                shimmerProgress = shimmerOffset - 0.16f,
                                tag = "nav_teams",
                                modifier = Modifier.weight(1f),
                                onClick = onOpenTeamsPlayers
                            )
                            ModuleNavTile(
                                label = copy.leaderboards,
                                icon = Icons.Rounded.Leaderboard,
                                gradient = if (isDark) listOf(Color(0xFF059669), Color(0xFF047857))
                                else listOf(Color(0xFF10B981), Color(0xFF0D9488)),
                                shimmerProgress = shimmerOffset - 0.32f,
                                tag = "nav_leaderboards",
                                modifier = Modifier.weight(1f),
                                onClick = onOpenLeaderboards
                            )
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            ModuleNavTile(
                                label = if (language == AppLanguage.BN) "হিস্ট্রি" else "History",
                                icon = Icons.Rounded.History,
                                gradient = if (isDark) listOf(Color(0xFF4F46E5), Color(0xFF3730A3))
                                else listOf(Color(0xFF6366F1), Color(0xFF4338CA)),
                                shimmerProgress = shimmerOffset - 0.48f,
                                tag = "nav_history",
                                modifier = Modifier.weight(1f),
                                onClick = onOpenHistory
                            )
                            ModuleNavTile(
                                label = copy.finance,
                                icon = Icons.Rounded.AccountBalanceWallet,
                                gradient = if (isDark) listOf(Color(0xFFDB2777), Color(0xFF9D174D))
                                else listOf(Color(0xFFEC4899), Color(0xFFC026D3)),
                                shimmerProgress = shimmerOffset - 0.64f,
                                tag = "nav_finance",
                                modifier = Modifier.weight(1f),
                                onClick = onOpenFinance
                            )
                            ModuleNavTile(
                                label = copy.adminSettings,
                                icon = Icons.Rounded.AdminPanelSettings,
                                gradient = if (isDark) listOf(Color(0xFFEA580C), Color(0xFF9A3412))
                                else listOf(Color(0xFFF97316), Color(0xFFE11D48)),
                                shimmerProgress = shimmerOffset - 0.80f,
                                tag = "nav_admin",
                                modifier = Modifier.weight(1f),
                                onClick = onOpenAdmin
                            )
                        }
                    }
                }
            }

            // Top Performers Mini Cards (real computed stats)
            if (topBatters.isNotEmpty() || topBowlers.isNotEmpty()) {
                item {
                    val isDark = accents.isDark
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = if (isDark) MaterialTheme.colorScheme.surfaceContainer else Color.White,
                            shadowElevation = if (isDark) 0.dp else 3.dp,
                            modifier = Modifier
                                .weight(1f)
                                .border(
                                    1.4.dp,
                                    (if (isDark) Color(0xFF38BDF8) else Color(0xFF2563EB)).copy(alpha = 0.45f),
                                    RoundedCornerShape(18.dp)
                                )
                                .clickable(onClick = onOpenLeaderboards)
                        ) {
                            Column {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(
                                            Brush.horizontalGradient(
                                                listOf(Color(0xFF1D4ED8), Color(0xFF0284C7))
                                            )
                                        )
                                        .padding(horizontal = 12.dp, vertical = 8.dp)
                                ) {
                                    Text(
                                        text = copy.topBatsmen,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black, fontSize = 11.sp),
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Column(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    if (topBatters.isEmpty()) {
                                        Text("No data yet", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    } else {
                                        topBatters.forEach { b ->
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    b.name,
                                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.ExtraBold),
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                Surface(
                                                    shape = RoundedCornerShape(7.dp),
                                                    color = if (isDark) Color(0xFF1E3A8A) else Color(0xFFDBEAFE)
                                                ) {
                                                    Text(
                                                        "${b.runs}",
                                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black),
                                                        color = if (isDark) Color(0xFF93C5FD) else Color(0xFF1D4ED8),
                                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = if (isDark) MaterialTheme.colorScheme.surfaceContainer else Color.White,
                            shadowElevation = if (isDark) 0.dp else 3.dp,
                            modifier = Modifier
                                .weight(1f)
                                .border(
                                    1.4.dp,
                                    (if (isDark) Color(0xFFFB7185) else Color(0xFFDC2626)).copy(alpha = 0.45f),
                                    RoundedCornerShape(18.dp)
                                )
                                .clickable(onClick = onOpenLeaderboards)
                        ) {
                            Column {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(
                                            Brush.horizontalGradient(
                                                listOf(Color(0xFFDC2626), Color(0xFFE11D48))
                                            )
                                        )
                                        .padding(horizontal = 12.dp, vertical = 8.dp)
                                ) {
                                    Text(
                                        text = copy.topBowlers,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black, fontSize = 11.sp),
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Column(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    if (topBowlers.isEmpty()) {
                                        Text("No data yet", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    } else {
                                        topBowlers.forEach { bw ->
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    bw.name,
                                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.ExtraBold),
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                Surface(
                                                    shape = RoundedCornerShape(7.dp),
                                                    color = if (isDark) Color(0xFF7F1D1D) else Color(0xFFFEE2E2)
                                                ) {
                                                    Text(
                                                        "${bw.wickets}w",
                                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black),
                                                        color = if (isDark) Color(0xFFFCA5A5) else Color(0xFFB91C1C),
                                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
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

            // Watch Live Share Code Card
            item {
                val isDark = accents.isDark
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = if (isDark) MaterialTheme.colorScheme.surfaceContainer else Color.White,
                    shadowElevation = if (isDark) 0.dp else 3.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.5.dp, Color(0xFF0284C7).copy(alpha = if (isDark) 0.55f else 0.45f), RoundedCornerShape(20.dp))
                        .clickable { showWatchDialog = true }
                        .testTag("watch_live_card")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Brush.linearGradient(listOf(Color(0xFF1D4ED8), Color(0xFF06B6D4)))),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.Visibility, null, tint = Color.White, modifier = Modifier.size(22.dp))
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    "Watch Live Match",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    "Enter a 6-digit share code to follow ball-by-ball",
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            color = accents.buttonBg,
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(
                                "JOIN",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Black),
                                color = accents.onButton,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }

            // Local Auto-Saved Matches Section
            if (localHistory.isNotEmpty()) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Recent Matches (Auto-Saved)",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(
                            onClick = onOpenHistory,
                            modifier = Modifier.testTag("home_view_all_history_button")
                        ) {
                            Text(
                                text = if (language == AppLanguage.BN) "সব দেখুন (${localHistory.size})" else "View All (${localHistory.size})",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Black),
                                color = accents.buttonBg
                            )
                        }
                    }
                }

                items(localHistory.take(5), key = { "local_${it.id}" }) { match ->
                    LocalMatchCard(
                        match = match,
                        onOpen = { onResumeMatch(match) },
                        onDelete = { onDeleteMatch(match.id) }
                    )
                }
            }

            // Cloud Synced Matches Status
            item {
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.CloudDone, null, tint = accents.cyanGlow, modifier = Modifier.size(18.dp))
                    Text("Cloud Synced Library", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onBackground)
                }
            }

            if (!isOnlineSignedIn) {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = accents.gold.copy(alpha = 0.14f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, accents.gold.copy(alpha = 0.55f), RoundedCornerShape(16.dp))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "Offline Mode Active",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = accents.gold
                                )
                                Text(
                                    "All scores auto-save on device. Connect Google to back up & share live.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Button(
                                onClick = onSyncNow,
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = accents.gold,
                                    contentColor = Color(0xFF1F1300)
                                ),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier.testTag("go_online_button")
                            ) {
                                Text("SYNC", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold))
                            }
                        }
                    }
                }
            } else when (cloudState) {
                is UiState.Loading -> {
                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                "Connecting to cloud scoreboard...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(18.dp)
                            )
                        }
                    }
                }
                is UiState.Error -> {
                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.errorContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                "Offline mode active — matches are auto-saved on device.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                }
                is UiState.Success -> {
                    val remoteOnly = cloudState.data.filter { card -> localHistory.none { it.id == card.id } }
                    if (cloudState.data.isEmpty()) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    "Your cloud library is ready. Start a match to auto-sync live scorecards!",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(18.dp)
                                )
                            }
                        }
                    } else if (remoteOnly.isNotEmpty()) {
                        items(remoteOnly, key = { "cloud_${it.id}" }) { card ->
                            CloudSummaryCard(card = card, onOpen = { onOpenCloudMatch(card) })
                        }
                    } else {
                        item {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    "${cloudState.data.size} match(es) safely backed up to your Google account.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = accents.emerald,
                                    modifier = Modifier.padding(14.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Recent Activity Feed
            if (recentActivities.isNotEmpty()) {
                item {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(copy.recentActivity, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onBackground)
                }
                items(recentActivities.take(3), key = { "act_${it.id}" }) { act ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, accents.emerald.copy(alpha = 0.2f), RoundedCornerShape(14.dp))
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                            Text(act.title, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = MaterialTheme.colorScheme.onSurface)
                            Text(act.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(24.dp)) }
        }
    }

    if (showWatchDialog) {
        AlertDialog(
            onDismissRequest = { showWatchDialog = false },
            title = { Text("Watch Live Match", style = MaterialTheme.typography.headlineMedium) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Enter the 6-character share code from another Cricket Scoring App scorer to follow every ball live.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    OutlinedTextField(
                        value = shareCodeInput,
                        onValueChange = { shareCodeInput = it.uppercase().filter { ch -> ch.isLetterOrDigit() }.take(8) },
                        label = { Text("Share Code (e.g. CRK7X2)") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("watch_code_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showWatchDialog = false
                        onWatchLiveCode(shareCodeInput)
                    },
                    enabled = shareCodeInput.length >= 4,
                    colors = ButtonDefaults.buttonColors(containerColor = accents.buttonBg, contentColor = accents.onButton),
                    modifier = Modifier.testTag("watch_code_confirm_button")
                ) {
                    Text("Watch Live")
                }
            },
            dismissButton = {
                TextButton(onClick = { showWatchDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun ColorfulActionTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    gradient: List<Color>,
    tag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (isPressed) 0.95f else 1f,
        animationSpec = androidx.compose.animation.core.spring(dampingRatio = 0.55f),
        label = "action_tile_scale"
    )
    val ledgeColor = remember(gradient) {
        val base = gradient.lastOrNull() ?: Color.Black
        Color(base.red * 0.55f, base.green * 0.55f, base.blue * 0.55f, 1f)
    }
    val boxShape = RoundedCornerShape(14.dp)

    Box(
        modifier = modifier
            .height(106.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(boxShape)
            .background(ledgeColor)
            .padding(bottom = 4.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(boxShape)
                .background(Brush.verticalGradient(gradient))
                .border(
                    width = 1.4.dp,
                    brush = Brush.verticalGradient(
                        listOf(Color.White.copy(alpha = 0.52f), Color.White.copy(alpha = 0.14f))
                    ),
                    shape = boxShape
                )
                .clickable(
                    interactionSource = interactionSource,
                    indication = androidx.compose.material3.ripple(color = Color.White),
                    onClick = onClick
                )
                .testTag(tag)
                .padding(14.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color.White.copy(alpha = 0.22f))
                        .border(1.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, null, tint = Color.White, modifier = Modifier.size(20.dp))
                }
                Column {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge.copy(fontSize = 18.sp, fontWeight = FontWeight.Black, letterSpacing = 0.3.sp),
                        color = Color.White
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                        color = Color.White.copy(alpha = 0.92f),
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun LocalMatchCard(
    match: CricketMatch,
    onOpen: () -> Unit,
    onDelete: () -> Unit
) {
    val accents = CricketTheme.accents
    val badgeColor = when (match.status) {
        MatchStatus.LIVE -> accents.wicketRed
        MatchStatus.INNINGS_BREAK -> accents.noBallOrange
        MatchStatus.COMPLETED -> accents.emerald
    }

    val isDark = accents.isDark
    val cardShape = RoundedCornerShape(20.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(if (isDark) Color(0xFF07111E) else badgeColor.copy(alpha = 0.2f))
            .padding(bottom = 3.dp)
    ) {
        Surface(
            shape = cardShape,
            color = if (isDark) Color(0xFF0F2136) else Color.White,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.4.dp, badgeColor.copy(alpha = if (isDark) 0.55f else 0.42f), cardShape)
                .clickable(onClick = onOpen)
                .testTag("match_card_${match.id}")
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    TeamMonogram(match.teamAName, listOf(accents.emerald, accents.fourBlue), size = 38.dp)
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = match.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${match.oversLimit} ov • ${match.playersPerTeam} players${if (match.venue.isNotBlank()) " • ${match.venue}" else ""}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(color = badgeColor.copy(alpha = 0.16f), shape = CircleShape) {
                        Text(
                            match.status.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = badgeColor,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    IconButton(onClick = onDelete) {
                        Icon(
                            Icons.Rounded.DeleteOutline,
                            contentDescription = "Delete match",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    "${match.innings1.battingTeamName}: ${match.innings1.totalRuns}/${match.innings1.wickets} (${match.innings1.oversText})",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (match.innings2 != null) {
                    Text(
                        "${match.innings2.battingTeamName}: ${match.innings2.totalRuns}/${match.innings2.wickets} (${match.innings2.oversText})",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = accents.gold
                    )
                }
            }
            if (match.resultText.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        match.resultText,
                        style = MaterialTheme.typography.bodySmall,
                        color = accents.cyanGlow,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (match.sharingEnabled && match.shareCode.isNotBlank()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Share, null, tint = accents.gold, modifier = Modifier.size(13.dp))
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(match.shareCode, style = MaterialTheme.typography.labelSmall, color = accents.gold)
                        }
                    }
                }
            }
        }
        }
    }
}

@Composable
private fun CloudSummaryCard(card: CloudMatchCard, onOpen: () -> Unit) {
    val accents = CricketTheme.accents
    val isDark = accents.isDark
    val cardShape = RoundedCornerShape(18.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(if (isDark) Color(0xFF07111E) else accents.cyanGlow.copy(alpha = 0.2f))
            .padding(bottom = 3.dp)
    ) {
        Surface(
            shape = cardShape,
            color = if (isDark) Color(0xFF0F2136) else Color.White,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.4.dp, accents.cyanGlow.copy(alpha = if (isDark) 0.55f else 0.42f), cardShape)
                .clickable(onClick = onOpen)
                .testTag("home_cloud_card_${card.id}")
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(card.title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black), color = MaterialTheme.colorScheme.onSurface)
                    Text(card.status, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black), color = accents.cyanGlow)
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    "${card.innings1Summary}${if (card.innings2Summary.isNotBlank()) "  •  ${card.innings2Summary}" else ""}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (card.resultText.isNotBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(card.resultText, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold), color = accents.emerald)
                }
            }
        }
    }
}

@Composable
private fun KpiStatCard(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val isDark = CricketTheme.accents.isDark
    val cardShape = RoundedCornerShape(16.dp)
    Box(
        modifier = modifier
            .clip(cardShape)
            .background(if (isDark) Color(0xFF07111E) else accent.copy(alpha = 0.2f))
            .padding(bottom = 3.dp)
    ) {
        Surface(
            shape = cardShape,
            color = if (isDark) Color(0xFF102033) else Color.White,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.4.dp, accent.copy(alpha = if (isDark) 0.55f else 0.45f), cardShape)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                accent.copy(alpha = if (isDark) 0.18f else 0.08f),
                                Color.Transparent
                            )
                        )
                    ),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .background(accent)
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = value,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black, fontSize = 17.5.sp),
                        color = accent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = (-0.2).sp
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun ModuleNavTile(
    label: String,
    icon: ImageVector,
    gradient: List<Color>,
    shimmerProgress: Float,
    tag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.93f else 1f,
        animationSpec = spring(dampingRatio = 0.52f, stiffness = Spring.StiffnessMediumLow),
        label = "module_tile_scale"
    )
    val ledgeColor = remember(gradient) {
        val base = gradient.lastOrNull() ?: Color.Black
        Color(base.red * 0.56f, base.green * 0.56f, base.blue * 0.56f, 1f)
    }
    val boxShape = RoundedCornerShape(18.dp)

    Box(
        modifier = modifier
            .height(92.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(boxShape)
            .background(ledgeColor)
            .padding(bottom = 4.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(boxShape)
                .background(Brush.verticalGradient(gradient))
                .border(
                    width = 1.4.dp,
                    brush = Brush.verticalGradient(
                        listOf(Color.White.copy(alpha = 0.58f), Color.White.copy(alpha = 0.14f))
                    ),
                    shape = boxShape
                )
                .clickable(
                    interactionSource = interactionSource,
                    indication = androidx.compose.material3.ripple(color = Color.White),
                    onClick = onClick
                )
                .testTag(tag)
        ) {
            // Soft diagonal shimmer gloss & decorative glow circle
            Canvas(modifier = Modifier.matchParentSize()) {
                drawCircle(
                    color = Color.White.copy(alpha = 0.14f),
                    radius = size.maxDimension * 0.42f,
                    center = Offset(size.width * 0.88f, size.height * 0.12f)
                )
                val bandX = size.width * shimmerProgress
                val bandWidth = size.width * 0.42f
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.White.copy(alpha = 0.22f),
                            Color.Transparent
                        ),
                        start = Offset(bandX - bandWidth, 0f),
                        end = Offset(bandX + bandWidth, size.height)
                    )
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 6.dp, vertical = 9.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(Color.White.copy(alpha = 0.24f))
                        .border(1.dp, Color.White.copy(alpha = 0.45f), RoundedCornerShape(11.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = label,
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.Black,
                        fontSize = 11.2.sp,
                        lineHeight = 13.sp,
                        letterSpacing = 0.sp
                    ),
                    color = Color.White,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

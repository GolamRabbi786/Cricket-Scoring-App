package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Sports
import androidx.compose.material.icons.rounded.SportsCricket
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ai.AiSummaryState
import com.example.engine.TournamentEngine
import com.example.i18n.BoundaryI18n
import com.example.model.CricketMatch
import com.example.model.InningsState
import com.example.ui.components.BatterBallHistorySection
import com.example.ui.components.FullBallHistoryTimeline
import com.example.ui.components.MatchGraphicalAnalysisSection
import com.example.ui.components.OverAnalysisSection
import com.example.model.Player
import com.example.model.formatDecimal
import com.example.ui.components.AnimatedStadiumBackground
import com.example.ui.components.ColorfulBannerCard
import com.example.ui.components.ColorfulPillBadge
import com.example.ui.components.ColorfulSectionBox
import com.example.ui.components.ColorfulTabStrip
import com.example.ui.components.CricketPalettes
import com.example.ui.components.ManhattanOversChart
import com.example.ui.theme.CricketTheme

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ScorecardScreen(
    match: CricketMatch,
    onBack: () -> Unit,
    aiSummaryState: AiSummaryState = AiSummaryState.Idle,
    onGenerateAiSummary: (() -> Unit)? = null,
    onEditTeamsPlayers: ((String, String, String, List<Player>, List<Player>) -> Unit)? = null
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    val accents = CricketTheme.accents
    val copy = BoundaryI18n.copy
    val inningsList = remember(match) { listOfNotNull(match.innings1, match.innings2) }
    var selectedTab by remember { mutableIntStateOf(if (match.innings2 != null) 1 else 0) }
    var showEditSheet by remember { mutableStateOf(false) }
    val activeInnings = inningsList[selectedTab.coerceIn(0, inningsList.lastIndex)]

    AnimatedStadiumBackground(intensity = 0.8f) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .widthIn(max = 640.dp)
                .align(Alignment.TopCenter)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("Full Scorecard", style = MaterialTheme.typography.headlineMedium)
                    Text(match.title, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                IconButton(
                    onClick = {
                        val csv = TournamentEngine.exportMatchCsv(match)
                        val sendIntent = Intent().apply {
                            action = Intent.ACTION_SEND
                            putExtra(Intent.EXTRA_SUBJECT, "${match.title} Scorecard CSV")
                            putExtra(Intent.EXTRA_TEXT, csv)
                            type = "text/plain"
                        }
                        context.startActivity(Intent.createChooser(sendIntent, copy.exportCsv))
                    },
                    modifier = Modifier.testTag("export_csv_button")
                ) {
                    Icon(
                        Icons.Rounded.FileDownload,
                        contentDescription = copy.exportCsv,
                        tint = accents.cyanGlow
                    )
                }
                if (onEditTeamsPlayers != null) {
                    IconButton(onClick = { showEditSheet = true }) {
                        Icon(
                            Icons.Rounded.Edit,
                            contentDescription = "Edit team and player names",
                            tint = accents.emerald
                        )
                    }
                }
            }

            if (inningsList.size > 1) {
                ColorfulTabStrip(
                    tabs = inningsList.map { "${it.battingTeamName} ${it.totalRuns}/${it.wickets}" },
                    selectedIndex = selectedTab,
                    onSelect = { selectedTab = it },
                    scrollable = false
                )
            }

            InningsScorecardContent(
                match = match,
                inn = activeInnings,
                oversLimit = match.oversLimit,
                resultText = match.resultText,
                aiSummaryState = aiSummaryState,
                onGenerateAiSummary = onGenerateAiSummary
            )
        }
    }

    if (showEditSheet && onEditTeamsPlayers != null) {
        EditTeamsPlayersSheet(
            match = match,
            onDismiss = { showEditSheet = false },
            onSave = onEditTeamsPlayers
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun InningsScorecardContent(
    inn: InningsState,
    oversLimit: Int,
    resultText: String,
    match: CricketMatch? = null,
    aiSummaryState: AiSummaryState = AiSummaryState.Idle,
    onGenerateAiSummary: (() -> Unit)? = null
) {
    val accents = CricketTheme.accents
    val batters = remember(inn) { inn.batterStats.values.sortedBy { it.battedOrder } }
    val bowlers = remember(inn) { inn.bowlerStats.values.toList() }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Animated Win Percentage & Full Match Overview
        if (match != null) {
            item {
                val (winA, winB) = remember(match) { TournamentEngine.computeWinProbability(match) }
                val potm = remember(match) { com.example.engine.CricketScoringEngine.playerOfTheMatch(match) }
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    com.example.ui.components.WinProbabilityMeter(
                        teamAName = match.teamAName,
                        teamBName = match.teamBName,
                        teamAPercent = winA,
                        teamBPercent = winB,
                        badgeLabel = if (match.status == com.example.model.MatchStatus.COMPLETED) "FINAL %" else "WIN %",
                        compact = false
                    )
                    if (match.innings2 != null || potm != null) {
                        ColorfulSectionBox(
                            title = "FULL SCOREBOARD SUMMARY",
                            icon = Icons.Rounded.EmojiEvents,
                            headerGradient = CricketPalettes.gold(accents.isDark)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    "${match.innings1.battingTeamName}: ${match.innings1.totalRuns}/${match.innings1.wickets} (${match.innings1.oversText})",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Black)
                                )
                                match.innings2?.let { i2 ->
                                    Text(
                                        "${i2.battingTeamName}: ${i2.totalRuns}/${i2.wickets} (${i2.oversText})",
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Black),
                                        color = accents.emerald
                                    )
                                }
                            }
                            if (potm != null) {
                                ColorfulPillBadge(
                                    text = "MVP: ${potm.first} (${potm.second})",
                                    gradient = CricketPalettes.royalBlue(accents.isDark),
                                    icon = Icons.Rounded.EmojiEvents
                                )
                            }
                        }
                    }
                }
            }
        }

        // Graphical Match Analysis (Team, Innings, Over & Ball Charts — replaces AI Summary)
        if (match != null) {
            item {
                MatchGraphicalAnalysisSection(match = match)
            }
        }

        // Total Banner (Colorful 3D Shimmering Card)
        item {
            ColorfulBannerCard(
                gradient = CricketPalettes.royalBlue(accents.isDark),
                cornerRadius = 22.dp,
                contentPadding = PaddingValues(18.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            inn.battingTeamName.uppercase(),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Black),
                            color = Color.White.copy(alpha = 0.88f)
                        )
                        Text(
                            "${inn.totalRuns}/${inn.wickets}",
                            style = MaterialTheme.typography.displayMedium.copy(fontWeight = FontWeight.Black),
                            color = Color.White
                        )
                        if (resultText.isNotBlank()) {
                            Text(
                                resultText,
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Black),
                                color = Color(0xFFFEF08A)
                            )
                        }
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            "${inn.oversText} / $oversLimit ov",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Black),
                            color = Color.White
                        )
                        Text(
                            "Run Rate ${formatDecimal(inn.runRate)}",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                            color = Color.White.copy(alpha = 0.9f)
                        )
                        Text(
                            "Extras ${inn.totalExtras} (w${inn.wides} nb${inn.noBalls} b${inn.byes} lb${inn.legByes})",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                            color = Color.White.copy(alpha = 0.85f)
                        )
                    }
                }
            }
        }

        // Batting Table
        item {
            ColorfulSectionBox(
                title = "BATTING",
                icon = Icons.Rounded.SportsCricket,
                headerGradient = CricketPalettes.emerald(accents.isDark)
            ) {
                Row(modifier = Modifier.fillMaxWidth()) {
                    Text("Batter", Modifier.weight(2.2f), style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("R", Modifier.weight(0.6f), style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("B", Modifier.weight(0.6f), style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("4s", Modifier.weight(0.55f), style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("6s", Modifier.weight(0.55f), style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("SR", Modifier.weight(0.8f), style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp), color = MaterialTheme.colorScheme.outlineVariant)
                if (batters.isEmpty()) {
                    Text("No batting records yet.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    batters.forEachIndexed { i, b ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(2.2f)) {
                                Text(
                                    text = if (!b.out) "${b.name}*" else b.name,
                                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Black),
                                    color = if (!b.out) accents.emerald else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = b.dismissalText,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text("${b.runs}", Modifier.weight(0.6f), style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Black))
                            Text("${b.balls}", Modifier.weight(0.6f), style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold))
                            Text("${b.fours}", Modifier.weight(0.55f), style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = accents.fourBlue)
                            Text("${b.sixes}", Modifier.weight(0.55f), style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = accents.sixMagenta)
                            Text("${b.strikeRate.toInt()}", Modifier.weight(0.8f), style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Black), color = accents.cyanGlow)
                        }
                        if (i < batters.lastIndex) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
                    }
                }
            }
        }

        // Fall of Wickets
        if (inn.fallOfWickets.isNotEmpty()) {
            item {
                ColorfulSectionBox(
                    title = "FALL OF WICKETS",
                    icon = Icons.Rounded.Warning,
                    headerGradient = CricketPalettes.crimson(accents.isDark)
                ) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        inn.fallOfWickets.forEach { f ->
                            ColorfulPillBadge(
                                text = "${f.scoreAtFall}-${f.wicketNumber} (${f.batterName}, ${f.oversText})",
                                gradient = CricketPalettes.crimson(accents.isDark)
                            )
                        }
                    }
                }
            }
        }

        // Bowling Table
        item {
            ColorfulSectionBox(
                title = "BOWLING",
                icon = Icons.Rounded.Sports,
                headerGradient = CricketPalettes.sunset(accents.isDark)
            ) {
                Row(modifier = Modifier.fillMaxWidth()) {
                    Text("Bowler", Modifier.weight(2.2f), style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("O", Modifier.weight(0.7f), style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("M", Modifier.weight(0.55f), style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("R", Modifier.weight(0.65f), style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("W", Modifier.weight(0.6f), style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("EC", Modifier.weight(0.8f), style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp), color = MaterialTheme.colorScheme.outlineVariant)
                if (bowlers.isEmpty()) {
                    Text("No bowling records yet.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    bowlers.forEachIndexed { i, bw ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(bw.name, Modifier.weight(2.2f), style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Black), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(bw.oversText, Modifier.weight(0.7f), style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold))
                            Text("${bw.maidens}", Modifier.weight(0.55f), style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold))
                            Text("${bw.runsConceded}", Modifier.weight(0.65f), style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold))
                            Text("${bw.wickets}", Modifier.weight(0.6f), style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Black), color = accents.wicketRed)
                            Text(formatDecimal(bw.economy, 1), Modifier.weight(0.8f), style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Black), color = accents.gold)
                        }
                        if (i < bowlers.lastIndex) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
                    }
                }
            }
        }

        // Manhattan Overs Chart
        item {
            ManhattanOversChart(overs = inn.overSummaries)
        }

        // Over-by-Over Analysis
        item {
            OverAnalysisSection(inn = inn)
        }

        // Batter Ball-by-Ball History
        item {
            BatterBallHistorySection(inn = inn, defaultExpandedAll = true)
        }

        // Full Ball-by-Ball History Timeline
        item {
            FullBallHistoryTimeline(inn = inn, limit = 60)
        }

        item { Spacer(modifier = Modifier.height(24.dp)) }
    }
}

@Composable
private fun AiMatchSummaryCard(
    state: AiSummaryState,
    onGenerate: () -> Unit
) {
    val accents = CricketTheme.accents
    val copy = BoundaryI18n.copy

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = 1.dp,
                brush = Brush.horizontalGradient(listOf(accents.emerald.copy(alpha = 0.55f), accents.cyanGlow.copy(alpha = 0.45f))),
                shape = RoundedCornerShape(22.dp)
            )
            .testTag("ai_summary_card")
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.AutoAwesome, null, tint = accents.emerald, modifier = Modifier.size(18.dp))
                    Text(copy.aiSummary, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold), color = accents.emerald)
                }
                if (state is AiSummaryState.Success || state is AiSummaryState.Error) {
                    IconButton(onClick = onGenerate) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Regenerate summary", tint = accents.cyanGlow)
                    }
                }
            }

            when (state) {
                is AiSummaryState.Idle -> {
                    Text(
                        "Get an instant broadcast-style tactical recap in ${if (BoundaryI18n.language.code == "bn") "বাংলা" else "English"} from live scorecard stats.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(
                        onClick = onGenerate,
                        colors = ButtonDefaults.buttonColors(containerColor = accents.emerald, contentColor = Color(0xFF061511)),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().testTag("generate_ai_summary_button")
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(copy.generateSummary, fontWeight = FontWeight.Bold)
                    }
                }
                is AiSummaryState.Loading -> {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        com.example.ui.components.CricketLogoLoader(size = 34.dp)
                        Text(
                            "Generating match recap...",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
                is AiSummaryState.Streaming -> {
                    Text(state.text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                }
                is AiSummaryState.Success -> {
                    Text(state.text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                }
                is AiSummaryState.Error -> {
                    Text(state.message, style = MaterialTheme.typography.bodySmall, color = accents.wicketRed)
                    OutlinedButton(onClick = onGenerate) {
                        Text("Retry")
                    }
                }
            }
        }
    }
}

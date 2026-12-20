package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Leaderboard
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.engine.TournamentEngine
import com.example.i18n.BoundaryI18n
import com.example.model.CricketMatch
import com.example.model.formatDecimal
import com.example.ui.components.AnimatedBoundaryLogo
import com.example.ui.components.AnimatedStadiumBackground
import com.example.ui.components.ColorfulBannerCard
import com.example.ui.components.CricketPalettes
import com.example.ui.components.ColorfulTabStrip
import com.example.ui.theme.CricketTheme

@Composable
fun LeaderboardsScreen(
    matches: List<CricketMatch>,
    onOpenDrawer: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    val accents = CricketTheme.accents
    val isDark = accents.isDark
    val copy = BoundaryI18n.copy
    val tabs = listOf("Top Runs", "Wickets", "Most 6s", "Most 4s", "Best SR", "Best Econ", "Teams")
    var selectedTab by remember { mutableIntStateOf(0) }

    val batters = remember(matches) { TournamentEngine.aggregateBatters(matches) }
    val bowlers = remember(matches) { TournamentEngine.aggregateBowlers(matches) }
    val teamRanks = remember(matches) { TournamentEngine.aggregateTeamRankings(matches) }

    AnimatedStadiumBackground(intensity = 0.8f) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .widthIn(max = 720.dp)
                .align(Alignment.TopCenter)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onOpenDrawer) { Icon(Icons.Rounded.Menu, contentDescription = "Open menu") }
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back") }
                AnimatedBoundaryLogo(size = 32.dp)
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 8.dp)
                ) {
                    Text(copy.leaderboards, style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Black))
                    Text(
                        "Live rankings from ${matches.size} match(es)",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            ColorfulTabStrip(
                tabs = tabs,
                selectedIndex = selectedTab,
                onSelect = { selectedTab = it },
                scrollable = true
            )

            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                when (selectedTab) {
                    0 -> if (batters.isEmpty()) item { EmptyLeaderboardCard() }
                    else itemsIndexed(batters) { idx, b ->
                        LeaderRow(idx + 1, b.name, "${b.teamName} • ${b.innings} inn • HS ${b.highestScore}", "${b.runs}", "RUNS", CricketPalettes.royalBlue(isDark))
                    }
                    1 -> if (bowlers.isEmpty()) item { EmptyLeaderboardCard() }
                    else itemsIndexed(bowlers) { idx, bw ->
                        LeaderRow(idx + 1, bw.name, "${bw.teamName} • ${bw.oversText} ov • Best ${bw.bestFigures}", "${bw.wickets}", "WKTS", CricketPalettes.crimson(isDark))
                    }
                    2 -> {
                        val sorted = batters.sortedByDescending { it.sixes }.filter { it.sixes > 0 }
                        if (sorted.isEmpty()) item { EmptyLeaderboardCard("Hit sixes in live matches to rank here!") }
                        else itemsIndexed(sorted) { idx, b ->
                            LeaderRow(idx + 1, b.name, "${b.teamName} • ${b.runs} runs", "${b.sixes}", "SIXES", CricketPalettes.berry(isDark))
                        }
                    }
                    3 -> {
                        val sorted = batters.sortedByDescending { it.fours }.filter { it.fours > 0 }
                        if (sorted.isEmpty()) item { EmptyLeaderboardCard("Hit fours in live matches to rank here!") }
                        else itemsIndexed(sorted) { idx, b ->
                            LeaderRow(idx + 1, b.name, "${b.teamName} • ${b.runs} runs", "${b.fours}", "FOURS", CricketPalettes.ocean(isDark))
                        }
                    }
                    4 -> {
                        val sorted = batters.filter { it.balls >= 3 }.sortedByDescending { it.strikeRate }
                        if (sorted.isEmpty()) item { EmptyLeaderboardCard("Batters need 3+ balls faced for SR ranking.") }
                        else itemsIndexed(sorted) { idx, b ->
                            LeaderRow(idx + 1, b.name, "${b.teamName} • ${b.runs}(${b.balls})", formatDecimal(b.strikeRate, 1), "SR", CricketPalettes.indigo(isDark))
                        }
                    }
                    5 -> {
                        val sorted = bowlers.filter { it.legalBalls >= 6 }.sortedBy { it.economy }
                        if (sorted.isEmpty()) item { EmptyLeaderboardCard("Bowlers need 1+ over bowled for Economy ranking.") }
                        else itemsIndexed(sorted) { idx, bw ->
                            LeaderRow(idx + 1, bw.name, "${bw.teamName} • ${bw.wickets}/${bw.runsConceded}", formatDecimal(bw.economy, 2), "ECON", CricketPalettes.gold(isDark))
                        }
                    }
                    else -> if (teamRanks.isEmpty()) item { EmptyLeaderboardCard() }
                    else itemsIndexed(teamRanks) { idx, tr ->
                        LeaderRow(idx + 1, tr.teamName, "${tr.matches} M • ${tr.wins}W ${tr.losses}L • ${tr.totalRunsFor} runs", "${formatDecimal(tr.winPct, 0)}%", "WIN %", CricketPalettes.emerald(isDark))
                    }
                }
            }
        }
    }
}

@Composable
private fun LeaderRow(
    rank: Int,
    name: String,
    subtitle: String,
    metric: String,
    unit: String,
    gradient: List<Color>
) {
    val isDark = CricketTheme.accents.isDark
    val rankGradient = when (rank) {
        1 -> listOf(Color(0xFFF59E0B), Color(0xFFD97706))
        2 -> listOf(Color(0xFF94A3B8), Color(0xFF64748B))
        3 -> listOf(Color(0xFFF97316), Color(0xFFEA580C))
        else -> gradient
    }
    val accent = gradient.first()
    val cardShape = RoundedCornerShape(18.dp)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(if (isDark) Color(0xFF07111E) else accent.copy(alpha = 0.16f))
            .padding(bottom = 3.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(cardShape)
                .background(if (isDark) Color(0xFF0F2136) else Color.White)
                .border(
                    width = if (rank == 1) 1.8.dp else 1.2.dp,
                    color = if (rank == 1) Color(0xFFF59E0B) else accent.copy(alpha = if (isDark) 0.5f else 0.35f),
                    shape = cardShape
                )
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Brush.linearGradient(rankGradient))
                    .border(1.dp, Color.White.copy(alpha = 0.45f), RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "#$rank",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Black),
                    color = Color.White
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    name,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Column(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(Brush.horizontalGradient(gradient))
                    .padding(horizontal = 11.dp, vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    metric,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black, fontSize = 16.sp),
                    color = Color.White
                )
                Text(
                    unit,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp, fontWeight = FontWeight.Black),
                    color = Color.White.copy(alpha = 0.9f)
                )
            }
        }
    }
}

@Composable
private fun EmptyLeaderboardCard(msg: String = "Score matches live to populate real Cricket Scoring App leaderboards!") {
    val isDark = CricketTheme.accents.isDark
    ColorfulBannerCard(gradient = CricketPalettes.indigo(isDark)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Icon(Icons.Rounded.Leaderboard, contentDescription = null, tint = Color.White, modifier = Modifier.size(34.dp))
            Text(
                msg,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                color = Color.White
            )
        }
    }
}

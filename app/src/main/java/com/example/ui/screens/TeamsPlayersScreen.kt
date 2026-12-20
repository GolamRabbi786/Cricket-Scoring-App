package com.example.ui.screens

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.engine.TournamentEngine
import com.example.i18n.BoundaryI18n
import com.example.model.CricketBallFormat
import com.example.model.CricketMatch
import com.example.model.PlayerProfile
import com.example.model.TeamProfile
import com.example.model.formatDecimal
import com.example.ui.components.AnimatedStadiumBackground
import com.example.ui.components.ColorfulActionButton
import com.example.ui.components.ColorfulBannerCard
import com.example.ui.components.ColorfulChoiceChip
import com.example.ui.components.CricketPalettes
import com.example.ui.components.ColorfulPillBadge
import com.example.ui.components.ColorfulSectionBox
import com.example.ui.components.ColorfulStatBox
import com.example.ui.components.ColorfulTabStrip
import com.example.ui.components.TeamMonogram
import com.example.ui.theme.CricketTheme
import androidx.compose.material.icons.rounded.Groups

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TeamsPlayersScreen(
    teams: List<TeamProfile>,
    players: List<PlayerProfile>,
    matches: List<CricketMatch>,
    onOpenDrawer: () -> Unit,
    onBack: () -> Unit,
    onAddTeam: (TeamProfile) -> Unit,
    onToggleTeamFav: (String) -> Unit,
    onToggleTeamFee: (String) -> Unit,
    onDeleteTeam: (String) -> Unit,
    onAddPlayer: (PlayerProfile) -> Unit,
    onTogglePlayerFav: (String) -> Unit,
    onDeletePlayer: (String) -> Unit
) {
    BackHandler { onBack() }
    val accents = CricketTheme.accents
    val copy = BoundaryI18n.copy
    var tab by remember { mutableIntStateOf(0) } // 0 = Teams, 1 = Players, 2 = Compare
    var showAddTeam by remember { mutableStateOf(false) }
    var showAddPlayer by remember { mutableStateOf(false) }

    val batLeaders = remember(matches) { TournamentEngine.aggregateBatters(matches) }
    val bowlLeaders = remember(matches) { TournamentEngine.aggregateBowlers(matches) }
    val teamRanks = remember(matches) { TournamentEngine.aggregateTeamRankings(matches) }

    AnimatedStadiumBackground(intensity = 0.72f) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .widthIn(max = 720.dp)
                .align(Alignment.TopCenter)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onOpenDrawer) { Icon(Icons.Rounded.Menu, contentDescription = "Open menu") }
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back") }
                Column(modifier = Modifier.weight(1f)) {
                    Text(copy.teamsPlayers, style = MaterialTheme.typography.headlineMedium)
                    Text("${teams.size} teams • ${players.size} players", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Button(
                    onClick = { if (tab == 1) showAddPlayer = true else showAddTeam = true },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = accents.buttonBg, contentColor = accents.onButton),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Icon(Icons.Rounded.Add, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (tab == 1) "Player" else "Team", fontWeight = FontWeight.ExtraBold)
                }
            }

            ColorfulTabStrip(
                tabs = listOf("Teams (${teams.size})", "Players (${players.size})", "H2H Compare"),
                selectedIndex = tab,
                onSelect = { tab = it },
                scrollable = false
            )

            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                when (tab) {
                    0 -> {
                        val isDark = accents.isDark
                        if (teams.isEmpty()) {
                            item {
                                ColorfulBannerCard(gradient = CricketPalettes.ocean(isDark)) {
                                    Text(
                                        "No teams registered yet. Tap '+ Team' to add your club with Captain, VC, WK & Entry Fee tracking.",
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                        color = Color.White
                                    )
                                }
                            }
                        } else {
                            items(teams, key = { it.id }) { team ->
                                val rank = teamRanks.firstOrNull { it.teamName.equals(team.name, ignoreCase = true) }
                                val grad = if (team.isFavorite) CricketPalettes.gold(isDark) else CricketPalettes.ocean(isDark)
                                val accent = grad.first()
                                val shape = RoundedCornerShape(20.dp)
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(shape)
                                        .background(if (isDark) Color(0xFF07111E) else accent.copy(alpha = 0.16f))
                                        .padding(bottom = 3.dp)
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(shape)
                                            .background(if (isDark) Color(0xFF0F2136) else Color.White)
                                            .border(1.4.dp, accent.copy(alpha = if (isDark) 0.58f else 0.42f), shape)
                                            .padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                            TeamMonogram(team.name, grad, size = 44.dp)
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(team.name, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Black))
                                                Text("${team.ballFormat.label}${if (team.area.isNotBlank()) " • ${team.area}" else ""}", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold), color = accent)
                                            }
                                            IconButton(onClick = { onToggleTeamFav(team.id) }) {
                                                Icon(if (team.isFavorite) Icons.Rounded.Star else Icons.Rounded.StarBorder, contentDescription = "Favorite team", tint = if (team.isFavorite) accents.gold else MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                            IconButton(onClick = { onDeleteTeam(team.id) }) {
                                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete team", tint = accents.wicketRed)
                                            }
                                        }
                                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            if (team.captainName.isNotBlank()) ColorfulPillBadge("C: ${team.captainName}", CricketPalettes.gold(isDark))
                                            if (team.viceCaptainName.isNotBlank()) ColorfulPillBadge("VC: ${team.viceCaptainName}", CricketPalettes.ocean(isDark))
                                            if (team.wicketKeeperName.isNotBlank()) ColorfulPillBadge("WK: ${team.wicketKeeperName}", CricketPalettes.berry(isDark))
                                            ColorfulChoiceChip(
                                                label = if (team.entryFeePaid) "Fee Paid" else "Fee Due",
                                                selected = team.entryFeePaid,
                                                gradient = if (team.entryFeePaid) CricketPalettes.emerald(isDark) else CricketPalettes.sunset(isDark),
                                                onClick = { onToggleTeamFee(team.id) }
                                            )
                                        }
                                        if (rank != null) {
                                            Text("Record: ${rank.matches} M • ${rank.wins} W / ${rank.losses} L (${formatDecimal(rank.winPct, 0)}% win) • ${rank.totalRunsFor} runs", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold), color = accents.emerald)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    1 -> {
                        val isDark = accents.isDark
                        if (players.isEmpty()) {
                            item {
                                ColorfulBannerCard(gradient = CricketPalettes.indigo(isDark)) {
                                    Text(
                                        "No player profiles yet. Tap '+ Player' to create digital player cards with real match stats!",
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                        color = Color.White
                                    )
                                }
                            }
                        } else {
                            items(players, key = { it.id }) { pl ->
                                val bat = batLeaders.firstOrNull { it.name.equals(pl.name, ignoreCase = true) }
                                val bowl = bowlLeaders.firstOrNull { it.name.equals(pl.name, ignoreCase = true) }
                                val grad = if (pl.isFavorite) CricketPalettes.gold(isDark) else CricketPalettes.indigo(isDark)
                                val accent = grad.first()
                                val shape = RoundedCornerShape(20.dp)
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(shape)
                                        .background(if (isDark) Color(0xFF07111E) else accent.copy(alpha = 0.16f))
                                        .padding(bottom = 3.dp)
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(shape)
                                            .background(if (isDark) Color(0xFF0F2136) else Color.White)
                                            .border(1.4.dp, accent.copy(alpha = if (isDark) 0.58f else 0.42f), shape)
                                            .padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                            Box(
                                                modifier = Modifier
                                                    .size(44.dp)
                                                    .clip(RoundedCornerShape(14.dp))
                                                    .background(androidx.compose.ui.graphics.Brush.linearGradient(grad))
                                                    .border(1.dp, Color.White.copy(alpha = 0.5f), RoundedCornerShape(14.dp)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text("#${pl.jerseyNumber}", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black), color = Color.White)
                                            }
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(pl.name, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Black))
                                                Text("${pl.role} • ${pl.battingStyle}${if (pl.teamName.isNotBlank()) " • ${pl.teamName}" else ""}", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold), color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                            IconButton(onClick = { onTogglePlayerFav(pl.id) }) {
                                                Icon(if (pl.isFavorite) Icons.Rounded.Star else Icons.Rounded.StarBorder, contentDescription = "Favorite player", tint = if (pl.isFavorite) accents.gold else MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                            IconButton(onClick = { onDeletePlayer(pl.id) }) {
                                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete player", tint = accents.wicketRed)
                                            }
                                        }
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            ColorfulStatBox("RUNS", "${bat?.runs ?: 0}", CricketPalettes.royalBlue(isDark), Modifier.weight(1f))
                                            ColorfulStatBox("SR", "${(bat?.strikeRate ?: 0.0).toInt()}", CricketPalettes.ocean(isDark), Modifier.weight(1f))
                                            ColorfulStatBox("WKTS", "${bowl?.wickets ?: 0}", CricketPalettes.crimson(isDark), Modifier.weight(1f))
                                            ColorfulStatBox("EC", formatDecimal(bowl?.economy ?: 0.0, 1), CricketPalettes.gold(isDark), Modifier.weight(1f))
                                        }
                                    }
                                }
                            }
                        }
                    }

                    else -> {
                        item {
                            val isDark = accents.isDark
                            val names = (teams.map { it.name } + teamRanks.map { it.teamName }).distinct()
                            var t1 by remember(names) { mutableStateOf(names.firstOrNull() ?: "") }
                            var t2 by remember(names) { mutableStateOf(names.getOrNull(1) ?: "") }
                            val r1 = teamRanks.firstOrNull { it.teamName == t1 }
                            val r2 = teamRanks.firstOrNull { it.teamName == t2 }
                            val h2hMatches = matches.filter {
                                (it.teamAName == t1 && it.teamBName == t2) || (it.teamAName == t2 && it.teamBName == t1)
                            }
                            ColorfulSectionBox(
                                title = "HEAD-TO-HEAD TEAM COMPARISON",
                                icon = Icons.Rounded.Groups,
                                headerGradient = CricketPalettes.emerald(isDark)
                            ) {
                                if (names.size < 2) {
                                    Text("Play or register at least 2 teams to compare head-to-head statistics.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                } else {
                                    Text("Team 1", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black))
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        names.forEach { n ->
                                            ColorfulChoiceChip(n, t1 == n, CricketPalettes.royalBlue(isDark), { t1 = n })
                                        }
                                    }
                                    Text("Team 2", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black))
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        names.forEach { n ->
                                            ColorfulChoiceChip(n, t2 == n, CricketPalettes.sunset(isDark), { t2 = n })
                                        }
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    Text("Direct Matches Played: ${h2hMatches.size}", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black), color = accents.gold)
                                    CompareRow("Wins", "${r1?.wins ?: 0}", "${r2?.wins ?: 0}", accents.emerald)
                                    CompareRow("Win %", "${formatDecimal(r1?.winPct ?: 0.0, 0)}%", "${formatDecimal(r2?.winPct ?: 0.0, 0)}%", accents.cyanGlow)
                                    CompareRow("Total Runs", "${r1?.totalRunsFor ?: 0}", "${r2?.totalRunsFor ?: 0}", accents.fourBlue)
                                    CompareRow("Wickets Taken", "${r1?.totalWicketsTaken ?: 0}", "${r2?.totalWicketsTaken ?: 0}", accents.wicketRed)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddTeam) {
        var name by remember { mutableStateOf("") }
        var area by remember { mutableStateOf("") }
        var cap by remember { mutableStateOf("") }
        var vc by remember { mutableStateOf("") }
        var wk by remember { mutableStateOf("") }
        var fmt by remember { mutableStateOf(CricketBallFormat.TAPE_TENNIS) }
        AlertDialog(
            onDismissRequest = { showAddTeam = false },
            title = { Text("Register Team") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it.take(30) }, label = { Text("Team Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = area, onValueChange = { area = it.take(30) }, label = { Text("Club / Union / Upazila") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = cap, onValueChange = { cap = it.take(30) }, label = { Text("Captain") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = vc, onValueChange = { vc = it.take(25) }, label = { Text("Vice Capt.") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = wk, onValueChange = { wk = it.take(25) }, label = { Text("Wicketkeeper") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        CricketBallFormat.entries.forEachIndexed { idx, bf ->
                            ColorfulChoiceChip(
                                label = bf.label,
                                selected = fmt == bf,
                                gradient = CricketPalettes.cycle(idx, accents.isDark),
                                onClick = { fmt = bf }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(enabled = name.trim().isNotEmpty(), onClick = {
                    onAddTeam(TeamProfile(name = name.trim(), area = area.trim(), ballFormat = fmt, captainName = cap.trim(), viceCaptainName = vc.trim(), wicketKeeperName = wk.trim()))
                    showAddTeam = false
                }) { Text("Save Team") }
            },
            dismissButton = { TextButton(onClick = { showAddTeam = false }) { Text("Cancel") } }
        )
    }

    if (showAddPlayer) {
        var name by remember { mutableStateOf("") }
        var jersey by remember { mutableStateOf("10") }
        var team by remember { mutableStateOf(teams.firstOrNull()?.name ?: "") }
        var role by remember { mutableStateOf("All-Rounder") }
        var batStyle by remember { mutableStateOf("Right-hand Bat") }
        AlertDialog(
            onDismissRequest = { showAddPlayer = false },
            title = { Text("Add Player Profile") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it.take(30) }, label = { Text("Player Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = jersey, onValueChange = { jersey = it.filter { c -> c.isDigit() }.take(3) }, label = { Text("Jersey #") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(0.45f))
                        OutlinedTextField(value = team, onValueChange = { team = it.take(30) }, label = { Text("Team") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("Batter", "Bowler", "All-Rounder", "WK-Batter").forEachIndexed { idx, r ->
                            ColorfulChoiceChip(
                                label = r,
                                selected = role == r,
                                gradient = CricketPalettes.cycle(idx, accents.isDark),
                                onClick = { role = r }
                            )
                        }
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("Right-hand Bat", "Left-hand Bat").forEachIndexed { idx, bs ->
                            ColorfulChoiceChip(
                                label = bs,
                                selected = batStyle == bs,
                                gradient = if (idx == 0) CricketPalettes.emerald(accents.isDark) else CricketPalettes.ocean(accents.isDark),
                                onClick = { batStyle = bs }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(enabled = name.trim().isNotEmpty(), onClick = {
                    onAddPlayer(PlayerProfile(name = name.trim(), jerseyNumber = (jersey.toIntOrNull() ?: 7).coerceIn(0, 999), teamName = team.trim(), role = role, battingStyle = batStyle))
                    showAddPlayer = false
                }) { Text("Save Player") }
            },
            dismissButton = { TextButton(onClick = { showAddPlayer = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun MiniBadge(text: String, color: Color) {
    Surface(color = color.copy(alpha = 0.16f), shape = RoundedCornerShape(8.dp)) {
        Text(text, style = MaterialTheme.typography.labelSmall, color = color, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
    }
}

@Composable
private fun StatMiniBox(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.clip(RoundedCornerShape(10.dp)).background(color.copy(alpha = 0.14f)).padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = color)
        Text(value, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold))
    }
}

@Composable
private fun CompareRow(label: String, v1: String, v2: String, color: Color) {
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(v1, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold), color = color)
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(v2, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold), color = color)
    }
}

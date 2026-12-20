package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.engine.TournamentEngine
import com.example.i18n.BoundaryI18n
import com.example.model.CricketBallFormat
import com.example.model.Fixture
import com.example.model.TeamProfile
import com.example.model.Tournament
import com.example.model.TournamentFormat
import com.example.model.TournamentScope
import com.example.model.TournamentStatus
import com.example.model.formatDecimal
import com.example.ui.components.AnimatedBoundaryLogo
import com.example.ui.components.AnimatedStadiumBackground
import com.example.ui.components.ColorfulActionButton
import com.example.ui.components.ColorfulBannerCard
import com.example.ui.components.ColorfulChoiceChip
import com.example.ui.components.CricketPalettes
import com.example.ui.components.ColorfulPillBadge
import com.example.ui.components.ColorfulSectionBox
import com.example.ui.theme.CricketTheme

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TournamentsScreen(
    tournaments: List<Tournament>,
    fixtures: List<Fixture>,
    teams: List<TeamProfile>,
    onOpenDrawer: () -> Unit,
    onBack: () -> Unit,
    onAddTournament: (Tournament) -> Unit,
    onDeleteTournament: (String) -> Unit,
    onUpdateTournamentStatus: (String, TournamentStatus, String, String) -> Unit,
    onGenerateFixtures: (Tournament, List<String>) -> Unit,
    onRecordFixtureResult: (String, String, Int, Double, Int, Double) -> Unit
) {
    BackHandler { onBack() }
    val accents = CricketTheme.accents
    val copy = BoundaryI18n.copy

    var showCreateDialog by remember { mutableStateOf(false) }
    var selectedTournamentId by remember(tournaments) { mutableStateOf(tournaments.firstOrNull()?.id) }
    var resultDialogFixture by remember { mutableStateOf<Fixture?>(null) }

    val selected = tournaments.firstOrNull { it.id == selectedTournamentId } ?: tournaments.firstOrNull()
    val tournamentFixtures = remember(fixtures, selected) {
        fixtures.filter { it.tournamentId == selected?.id }
    }
    val pointsRows = remember(tournamentFixtures, teams) {
        val teamNames = (teams.map { it.name } + tournamentFixtures.flatMap { listOf(it.teamAName, it.teamBName) }).distinct()
        TournamentEngine.computePointsTable(teamNames, tournamentFixtures)
    }

    AnimatedStadiumBackground(intensity = 0.75f) {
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
                IconButton(onClick = onOpenDrawer) {
                    Icon(Icons.Rounded.Menu, contentDescription = "Open menu")
                }
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(copy.tournaments, style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onBackground)
                    Text("${tournaments.size} tournament(s) • NRR & Auto Fixtures", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Button(
                    onClick = { showCreateDialog = true },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = accents.buttonBg, contentColor = accents.onButton),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier.testTag("create_tournament_button")
                ) {
                    Icon(Icons.Rounded.Add, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("New", fontWeight = FontWeight.ExtraBold)
                }
            }

            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                if (tournaments.isEmpty()) {
                    item {
                        val isDark = accents.isDark
                        ColorfulBannerCard(
                            gradient = CricketPalettes.gold(isDark),
                            contentPadding = PaddingValues(22.dp)
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(58.dp)
                                        .clip(RoundedCornerShape(18.dp))
                                        .background(Color.White.copy(alpha = 0.24f))
                                        .border(1.4.dp, Color.White.copy(alpha = 0.55f), RoundedCornerShape(18.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Rounded.EmojiEvents, null, tint = Color.White, modifier = Modifier.size(34.dp))
                                }
                                Text(
                                    "Launch Your First Tournament",
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Black),
                                    color = Color.White
                                )
                                Text(
                                    "Supports Tape Tennis, Tennis Ball & Hard Ball • Round Robin, League, Group Stage & Knockout with automatic fixture generation & NRR points table.",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                    color = Color.White.copy(alpha = 0.92f)
                                )
                                ColorfulActionButton(
                                    label = "Create Tournament",
                                    icon = Icons.Rounded.Add,
                                    gradient = CricketPalettes.royalBlue(isDark),
                                    onClick = { showCreateDialog = true },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                } else {
                    items(tournaments, key = { it.id }) { t ->
                        val isDark = accents.isDark
                        val isSel = selected?.id == t.id
                        val cardGradient = when (t.status) {
                            TournamentStatus.ACTIVE -> CricketPalettes.emerald(isDark)
                            TournamentStatus.COMPLETED -> CricketPalettes.gold(isDark)
                            TournamentStatus.UPCOMING -> CricketPalettes.ocean(isDark)
                        }
                        if (isSel) {
                            ColorfulBannerCard(
                                gradient = cardGradient,
                                cornerRadius = 20.dp,
                                contentPadding = PaddingValues(14.dp),
                                modifier = Modifier.clickable { selectedTournamentId = t.id }
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            t.name,
                                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Black),
                                            color = Color.White,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            "${t.ballFormat.label} • ${t.format.label} • ${t.scope.label} • ${t.oversPerMatch} ov",
                                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = Color.White.copy(alpha = 0.9f)
                                        )
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Surface(
                                            color = Color.White.copy(alpha = 0.24f),
                                            shape = RoundedCornerShape(8.dp)
                                        ) {
                                            Text(
                                                t.status.label,
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black),
                                                color = Color.White,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                        IconButton(onClick = { onDeleteTournament(t.id) }) {
                                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete tournament", tint = Color.White)
                                        }
                                    }
                                }
                                Spacer(Modifier.height(6.dp))
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    if (t.venue.isNotBlank()) Text("Venue: ${t.venue}", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold), color = Color.White.copy(alpha = 0.92f))
                                    if (t.entryFeeBdt > 0) Text("Fee: ৳${t.entryFeeBdt.toInt()}", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold), color = Color.White)
                                    if (t.prizePoolBdt > 0) Text("Prize: ৳${t.prizePoolBdt.toInt()}", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold), color = Color.White)
                                }
                                if (t.winnerTeamName.isNotBlank()) {
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        "Winner: ${t.winnerTeamName}${if (t.runnerUpTeamName.isNotBlank()) " • Runner-up: ${t.runnerUpTeamName}" else ""}",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Black),
                                        color = Color.White
                                    )
                                }
                            }
                        } else {
                            val accent = cardGradient.first()
                            val shape = RoundedCornerShape(18.dp)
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
                                        .border(1.3.dp, accent.copy(alpha = if (isDark) 0.55f else 0.4f), shape)
                                        .clickable { selectedTournamentId = t.id }
                                        .padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(t.name, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Black), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text(
                                                "${t.ballFormat.label} • ${t.format.label} • ${t.scope.label} • ${t.oversPerMatch} ov",
                                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                                color = accent
                                            )
                                        }
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            ColorfulPillBadge(t.status.label, cardGradient)
                                            IconButton(onClick = { onDeleteTournament(t.id) }) {
                                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete tournament", tint = accents.wicketRed)
                                            }
                                        }
                                    }
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                        if (t.venue.isNotBlank()) Text("Venue: ${t.venue}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        if (t.entryFeeBdt > 0) Text("Fee: ৳${t.entryFeeBdt.toInt()}", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold), color = accents.gold)
                                        if (t.prizePoolBdt > 0) Text("Prize: ৳${t.prizePoolBdt.toInt()}", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold), color = accents.emerald)
                                    }
                                }
                            }
                        }
                    }

                    if (selected != null) {
                        item {
                            val isDark = accents.isDark
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                ColorfulActionButton(
                                    label = "Auto Fixtures (${teams.size.coerceAtLeast(4)})",
                                    icon = Icons.Rounded.AutoAwesome,
                                    gradient = CricketPalettes.ocean(isDark),
                                    onClick = {
                                        val teamNames = teams.map { it.name }.ifEmpty {
                                            listOf("Dhaka Tigers", "Sylhet Sixers", "Chittagong Kings", "Khulna Warriors")
                                        }
                                        onGenerateFixtures(selected, teamNames)
                                    },
                                    tag = "generate_fixtures_button",
                                    modifier = Modifier.weight(1f)
                                )
                                ColorfulActionButton(
                                    label = if (selected.status == TournamentStatus.COMPLETED) "Reopen" else "Finish",
                                    gradient = if (selected.status == TournamentStatus.COMPLETED) CricketPalettes.indigo(isDark)
                                    else CricketPalettes.gold(isDark),
                                    onClick = {
                                        val champ = pointsRows.firstOrNull()?.teamName ?: ""
                                        val ru = pointsRows.getOrNull(1)?.teamName ?: ""
                                        onUpdateTournamentStatus(
                                            selected.id,
                                            if (selected.status == TournamentStatus.COMPLETED) TournamentStatus.ACTIVE else TournamentStatus.COMPLETED,
                                            champ,
                                            ru
                                        )
                                    }
                                )
                            }
                        }

                        // Points Table Card
                        item {
                            val isDark = accents.isDark
                            ColorfulSectionBox(
                                title = "${copy.pointsTable.uppercase()} • ${selected.name}",
                                icon = Icons.Rounded.EmojiEvents,
                                headerGradient = CricketPalettes.emerald(isDark)
                            ) {
                                Row(Modifier.fillMaxWidth()) {
                                    Text("Team", Modifier.weight(2f), style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black), color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text("P", Modifier.weight(0.45f), style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black), color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text("W", Modifier.weight(0.45f), style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black), color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text("L", Modifier.weight(0.45f), style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black), color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text("PTS", Modifier.weight(0.6f), style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black), color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text("NRR", Modifier.weight(0.85f), style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black), color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                                if (pointsRows.isEmpty()) {
                                    Text("Add teams or generate fixtures to populate the points table.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                } else {
                                    pointsRows.forEachIndexed { idx, row ->
                                        Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                                            Text("${idx + 1}. ${row.teamName}", Modifier.weight(2f), style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text("${row.played}", Modifier.weight(0.45f), style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold))
                                            Text("${row.won}", Modifier.weight(0.45f), style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Black), color = accents.emerald)
                                            Text("${row.lost}", Modifier.weight(0.45f), style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Black), color = accents.wicketRed)
                                            Text("${row.points}", Modifier.weight(0.6f), style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Black), color = accents.gold)
                                            val sign = if (row.netRunRate >= 0) "+" else ""
                                            Text("$sign${formatDecimal(row.netRunRate, 2)}", Modifier.weight(0.85f), style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold), color = accents.cyanGlow)
                                        }
                                    }
                                }
                            }
                        }

                        // Fixtures List
                        item {
                            Text("${copy.fixtures} (${tournamentFixtures.size})", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Black))
                        }
                        if (tournamentFixtures.isEmpty()) {
                            item {
                                Text("No fixtures yet. Tap 'Auto Fixtures' to schedule matches!", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        } else {
                            items(tournamentFixtures, key = { it.id }) { fix ->
                                val isDark = accents.isDark
                                val fixGrad = if (fix.status == "COMPLETED") CricketPalettes.emerald(isDark) else CricketPalettes.sunset(isDark)
                                val accent = fixGrad.first()
                                val fixShape = RoundedCornerShape(16.dp)
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(fixShape)
                                        .background(if (isDark) Color(0xFF07111E) else accent.copy(alpha = 0.16f))
                                        .padding(bottom = 3.dp)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(fixShape)
                                            .background(if (isDark) Color(0xFF0F2136) else Color.White)
                                            .border(1.3.dp, accent.copy(alpha = if (isDark) 0.55f else 0.38f), fixShape)
                                            .clickable { resultDialogFixture = fix }
                                            .padding(12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("${fix.stage.label} • ${fix.scheduledDateText} • ${fix.oversLimit} ov", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = accent)
                                            Text("${fix.teamAName} vs ${fix.teamBName}", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black))
                                            Text(
                                                if (fix.status == "COMPLETED") "Winner: ${fix.summaryText}" else "Tap to enter result",
                                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                                color = if (fix.status == "COMPLETED") accents.emerald else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        ColorfulPillBadge(fix.status, fixGrad)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        var name by remember { mutableStateOf("") }
        var venue by remember { mutableStateOf("") }
        var overs by remember { mutableStateOf("8") }
        var entryFee by remember { mutableStateOf("2000") }
        var prize by remember { mutableStateOf("20000") }
        var ballFormat by remember { mutableStateOf(CricketBallFormat.TAPE_TENNIS) }
        var tFormat by remember { mutableStateOf(TournamentFormat.ROUND_ROBIN) }
        var scope by remember { mutableStateOf(TournamentScope.LOCAL_CLUB) }

        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = { Text("Create Tournament") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it.take(40) }, label = { Text("Tournament Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = venue, onValueChange = { venue = it.take(40) }, label = { Text("Venue / Ground") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = overs, onValueChange = { overs = it.filter { c -> c.isDigit() }.take(3) }, label = { Text("Overs") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = entryFee, onValueChange = { entryFee = it.filter { c -> c.isDigit() }.take(7) }, label = { Text("Entry ৳") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = prize, onValueChange = { prize = it.filter { c -> c.isDigit() }.take(8) }, label = { Text("Prize ৳") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                    }
                    Text("Ball Type", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        CricketBallFormat.entries.forEachIndexed { idx, bf ->
                            ColorfulChoiceChip(bf.label, ballFormat == bf, CricketPalettes.cycle(idx, accents.isDark), { ballFormat = bf })
                        }
                    }
                    Text("Format", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        TournamentFormat.entries.forEachIndexed { idx, tf ->
                            ColorfulChoiceChip(tf.label, tFormat == tf, CricketPalettes.cycle(idx + 2, accents.isDark), { tFormat = tf })
                        }
                    }
                    Text("Scope (BD Local)", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        TournamentScope.entries.take(4).forEachIndexed { idx, sc ->
                            ColorfulChoiceChip(sc.label, scope == sc, CricketPalettes.cycle(idx + 4, accents.isDark), { scope = sc })
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = name.trim().isNotEmpty(),
                    onClick = {
                        onAddTournament(
                            Tournament(
                                name = name.trim(),
                                ballFormat = ballFormat,
                                format = tFormat,
                                scope = scope,
                                oversPerMatch = (overs.toIntOrNull() ?: 8).coerceIn(1, 100),
                                entryFeeBdt = entryFee.toDoubleOrNull() ?: 0.0,
                                prizePoolBdt = prize.toDoubleOrNull() ?: 0.0,
                                venue = venue.trim()
                            )
                        )
                        showCreateDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = accents.buttonBg, contentColor = accents.onButton)
                ) { Text("Create") }
            },
            dismissButton = { TextButton(onClick = { showCreateDialog = false }) { Text("Cancel") } }
        )
    }

    val editFix = resultDialogFixture
    if (editFix != null) {
        var winner by remember(editFix) { mutableStateOf(editFix.teamAName) }
        var aRuns by remember(editFix) { mutableStateOf(editFix.teamARuns.toString()) }
        var bRuns by remember(editFix) { mutableStateOf(editFix.teamBRuns.toString()) }
        AlertDialog(
            onDismissRequest = { resultDialogFixture = null },
            title = { Text("Enter Match Result") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("${editFix.teamAName} vs ${editFix.teamBName}", style = MaterialTheme.typography.titleMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = aRuns, onValueChange = { aRuns = it.filter { c -> c.isDigit() }.take(4) }, label = { Text("${editFix.teamAName.take(8)} runs") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                        OutlinedTextField(value = bRuns, onValueChange = { bRuns = it.filter { c -> c.isDigit() }.take(4) }, label = { Text("${editFix.teamBName.take(8)} runs") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(editFix.teamAName, editFix.teamBName, "TIE", "NO RESULT").forEachIndexed { idx, opt ->
                            ColorfulChoiceChip(opt, winner == opt, CricketPalettes.cycle(idx, accents.isDark), { winner = opt })
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val ov = editFix.oversLimit.toDouble().coerceAtLeast(1.0)
                    onRecordFixtureResult(editFix.id, winner, aRuns.toIntOrNull() ?: 0, ov, bRuns.toIntOrNull() ?: 0, ov)
                    resultDialogFixture = null
                }) { Text("Save Result") }
            },
            dismissButton = { TextButton(onClick = { resultDialogFixture = null }) { Text("Cancel") } }
        )
    }
}

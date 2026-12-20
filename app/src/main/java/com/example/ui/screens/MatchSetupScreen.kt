package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Rule
import androidx.compose.material.icons.rounded.Sports
import androidx.compose.material.icons.rounded.SportsCricket
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.engine.CricketScoringEngine
import com.example.model.MatchRules
import com.example.model.Player
import com.example.model.TossDecision
import com.example.ui.components.AnimatedStadiumBackground
import com.example.ui.components.ColorfulActionButton
import com.example.ui.components.ColorfulChoiceChip
import com.example.ui.components.ColorfulSectionBox
import com.example.ui.components.ColorfulTabStrip
import com.example.ui.components.CricketPalettes
import com.example.ui.theme.CricketTheme
import kotlin.math.roundToInt
import kotlin.random.Random

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MatchSetupScreen(
    onBack: () -> Unit,
    onStartMatch: (
        teamAName: String,
        teamBName: String,
        teamAPlayers: List<Player>,
        teamBPlayers: List<Player>,
        oversLimit: Int,
        tossWinner: String,
        tossDecision: TossDecision,
        strikerId: String,
        nonStrikerId: String,
        openingBowlerId: String,
        venue: String,
        rules: MatchRules
    ) -> Unit
) {
    val accents = CricketTheme.accents
    var step by remember { mutableIntStateOf(0) } // 0 = Match & Rules, 1 = Players, 2 = Toss & Openers

    BackHandler {
        if (step > 0) step-- else onBack()
    }

    var teamAName by remember { mutableStateOf("Tigers") }
    var teamBName by remember { mutableStateOf("Lions") }
    var venue by remember { mutableStateOf("") }
    var oversLimit by remember { mutableIntStateOf(6) }
    var customOversText by remember { mutableStateOf("6") }
    var playersPerTeam by remember { mutableIntStateOf(11) }

    var freeHitEnabled by remember { mutableStateOf(true) }
    var widePenalty by remember { mutableIntStateOf(1) }
    var noBallPenalty by remember { mutableIntStateOf(1) }
    var lastManStanding by remember { mutableStateOf(false) }

    val teamAPlayers = remember { mutableStateListOf<Player>().apply { addAll(CricketScoringEngine.defaultPlayers("Tigers", 11)) } }
    val teamBPlayers = remember { mutableStateListOf<Player>().apply { addAll(CricketScoringEngine.defaultPlayers("Lions", 11)) } }
    var selectedTeamTab by remember { mutableIntStateOf(0) }

    var tossWinnerIsA by remember { mutableStateOf(true) }
    var tossDecision by remember { mutableStateOf(TossDecision.BAT) }
    var coinRotation by remember { mutableFloatStateOf(0f) }
    val animatedCoinRot by animateFloatAsState(
        targetValue = coinRotation,
        animationSpec = tween(durationMillis = 700),
        label = "coin_flip"
    )

    var strikerIdx by remember { mutableIntStateOf(0) }
    var nonStrikerIdx by remember { mutableIntStateOf(1) }
    var bowlerIdx by remember { mutableIntStateOf(0) }

    fun syncSquadSize(targetSize: Int) {
        val safe = targetSize.coerceIn(2, 22)
        playersPerTeam = safe
        while (teamAPlayers.size < safe) {
            val n = teamAPlayers.size + 1
            teamAPlayers.add(Player("a_p$n", "${teamAName.ifBlank { "Team A" }} $n", n))
        }
        while (teamAPlayers.size > safe) teamAPlayers.removeAt(teamAPlayers.lastIndex)

        while (teamBPlayers.size < safe) {
            val n = teamBPlayers.size + 1
            teamBPlayers.add(Player("b_p$n", "${teamBName.ifBlank { "Team B" }} $n", n))
        }
        while (teamBPlayers.size > safe) teamBPlayers.removeAt(teamBPlayers.lastIndex)

        strikerIdx = strikerIdx.coerceIn(0, safe - 1)
        nonStrikerIdx = if (nonStrikerIdx == strikerIdx) (strikerIdx + 1) % safe else nonStrikerIdx.coerceIn(0, safe - 1)
        bowlerIdx = bowlerIdx.coerceIn(0, safe - 1)
    }

    val cleanA = teamAName.trim().ifEmpty { "Team A" }
    val cleanB = teamBName.trim().ifEmpty { "Team B" }
    val tossWinnerName = if (tossWinnerIsA) cleanA else cleanB
    val battingFirstIsA = (tossWinnerIsA && tossDecision == TossDecision.BAT) || (!tossWinnerIsA && tossDecision == TossDecision.BOWL)
    val battingSquad = if (battingFirstIsA) teamAPlayers else teamBPlayers
    val bowlingSquad = if (battingFirstIsA) teamBPlayers else teamAPlayers

    AnimatedStadiumBackground(intensity = 0.85f) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .widthIn(max = 640.dp)
                .align(Alignment.TopCenter)
        ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { if (step > 0) step-- else onBack() }) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = when (step) {
                        0 -> "Match Setup"
                        1 -> "Team Squads ($playersPerTeam each)"
                        else -> "Toss & Openers"
                    },
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Step ${step + 1} of 3",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Colorful step progress bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            repeat(3) { idx ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(5.dp)
                        .clip(CircleShape)
                        .background(
                            if (idx <= step) Brush.horizontalGradient(listOf(accents.emerald, accents.cyanGlow))
                            else Brush.horizontalGradient(listOf(MaterialTheme.colorScheme.surfaceContainerHighest, MaterialTheme.colorScheme.surfaceContainerHighest))
                        )
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        AnimatedContent(
            targetState = step,
            transitionSpec = {
                if (targetState > initialState) {
                    (slideInHorizontally { it / 3 } + fadeIn()).togetherWith(slideOutHorizontally { -it / 3 } + fadeOut())
                } else {
                    (slideInHorizontally { -it / 3 } + fadeIn()).togetherWith(slideOutHorizontally { it / 3 } + fadeOut())
                }
            },
            modifier = Modifier.weight(1f),
            label = "setup_step"
        ) { currentStep ->
            when (currentStep) {
                0 -> {
                    LazyColumn(
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        item {
                            SetupSectionCard(
                                title = "Teams & Ground",
                                icon = Icons.Rounded.Groups,
                                gradient = CricketPalettes.royalBlue(accents.isDark)
                            ) {
                                OutlinedTextField(
                                    value = teamAName,
                                    onValueChange = { teamAName = it.take(30) },
                                    label = { Text("Team A Name") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth().testTag("team_a_input")
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                OutlinedTextField(
                                    value = teamBName,
                                    onValueChange = { teamBName = it.take(30) },
                                    label = { Text("Team B Name") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth().testTag("team_b_input")
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                OutlinedTextField(
                                    value = venue,
                                    onValueChange = { venue = it.take(60) },
                                    label = { Text("Venue / Ground (Optional)") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }

                        item {
                            val isDark = accents.isDark
                            SetupSectionCard(
                                title = "Overs per Innings (Preset or Custom)",
                                icon = Icons.Rounded.Timer,
                                gradient = CricketPalettes.ocean(isDark)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text("$oversLimit Overs", style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Black), color = CricketPalettes.ocean(isDark).first())
                                        Text("${oversLimit * 6} legal balls per innings", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        ColorfulActionButton(
                                            label = "−",
                                            gradient = CricketPalettes.ocean(isDark),
                                            onClick = {
                                                if (oversLimit > 1) {
                                                    oversLimit--
                                                    customOversText = oversLimit.toString()
                                                }
                                            },
                                            height = 46.dp,
                                            modifier = Modifier.width(50.dp)
                                        )
                                        ColorfulActionButton(
                                            label = "+",
                                            gradient = CricketPalettes.emerald(isDark),
                                            onClick = {
                                                if (oversLimit < 100) {
                                                    oversLimit++
                                                    customOversText = oversLimit.toString()
                                                }
                                            },
                                            height = 46.dp,
                                            modifier = Modifier.width(50.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedTextField(
                                        value = customOversText,
                                        onValueChange = { raw ->
                                            val digits = raw.filter { it.isDigit() }.take(3)
                                            customOversText = digits
                                            val parsed = digits.toIntOrNull()
                                            if (parsed != null && parsed in 1..100) {
                                                oversLimit = parsed
                                            }
                                        },
                                        label = { Text("Custom Overs (1–100)") },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        modifier = Modifier.weight(1f).testTag("custom_overs_input")
                                    )
                                    val parsedCustom = customOversText.toIntOrNull()
                                    val canApply = parsedCustom != null && parsedCustom in 1..100
                                    ColorfulActionButton(
                                        label = "SET",
                                        gradient = CricketPalettes.ocean(isDark),
                                        onClick = {
                                            if (parsedCustom != null) {
                                                oversLimit = parsedCustom.coerceIn(1, 100)
                                                customOversText = oversLimit.toString()
                                            }
                                        },
                                        enabled = canApply,
                                        height = 52.dp,
                                        tag = "apply_custom_overs_button"
                                    )
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                                    verticalArrangement = Arrangement.spacedBy(7.dp)
                                ) {
                                    listOf(1, 2, 4, 5, 6, 8, 10, 12, 15, 20, 30, 50).forEachIndexed { idx, preset ->
                                        ColorfulChoiceChip(
                                            label = "$preset ov",
                                            selected = oversLimit == preset,
                                            gradient = CricketPalettes.cycle(idx, isDark),
                                            onClick = {
                                                oversLimit = preset
                                                customOversText = preset.toString()
                                            },
                                            tag = "overs_preset_$preset"
                                        )
                                    }
                                }
                            }
                        }

                        item {
                            val isDark = accents.isDark
                            SetupSectionCard(
                                title = "Players per Team (2–22)",
                                icon = Icons.Rounded.Groups,
                                gradient = CricketPalettes.gold(isDark)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("$playersPerTeam Players", style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Black), color = CricketPalettes.gold(isDark).first())
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        ColorfulActionButton(
                                            label = "−",
                                            gradient = CricketPalettes.gold(isDark),
                                            onClick = { syncSquadSize(playersPerTeam - 1) },
                                            height = 44.dp,
                                            modifier = Modifier.width(48.dp)
                                        )
                                        ColorfulActionButton(
                                            label = "+",
                                            gradient = CricketPalettes.sunset(isDark),
                                            onClick = { syncSquadSize(playersPerTeam + 1) },
                                            height = 44.dp,
                                            modifier = Modifier.width(48.dp)
                                        )
                                    }
                                }
                                Slider(
                                    value = playersPerTeam.toFloat(),
                                    onValueChange = { syncSquadSize(it.roundToInt()) },
                                    valueRange = 2f..22f,
                                    steps = 19,
                                    colors = SliderDefaults.colors(
                                        thumbColor = CricketPalettes.gold(isDark).first(),
                                        activeTrackColor = CricketPalettes.gold(isDark).first()
                                    ),
                                    modifier = Modifier.testTag("players_count_slider")
                                )
                            }
                        }

                        item {
                            val isDark = accents.isDark
                            SetupSectionCard(
                                title = "Advanced Scoring Rules",
                                icon = Icons.Rounded.Rule,
                                gradient = CricketPalettes.indigo(isDark)
                            ) {
                                RuleToggleRow("Free Hit on No Ball", "Only Run Out allowed on Free Hit", freeHitEnabled) { freeHitEnabled = it }
                                Spacer(modifier = Modifier.height(8.dp))
                                RuleToggleRow("Last Man Standing", "Single batter can continue after N-1 wickets", lastManStanding) { lastManStanding = it }
                                Spacer(modifier = Modifier.height(10.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Wide Run Penalty", style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold))
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        listOf(0, 1, 2).forEachIndexed { idx, v ->
                                            ColorfulChoiceChip(
                                                label = "+$v",
                                                selected = widePenalty == v,
                                                gradient = CricketPalettes.cycle(idx, isDark),
                                                onClick = { widePenalty = v }
                                            )
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("No Ball Penalty", style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold))
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        listOf(0, 1, 2).forEachIndexed { idx, v ->
                                            ColorfulChoiceChip(
                                                label = "+$v",
                                                selected = noBallPenalty == v,
                                                gradient = CricketPalettes.cycle(idx + 3, isDark),
                                                onClick = { noBallPenalty = v }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                1 -> {
                    Column(modifier = Modifier.fillMaxSize()) {
                        ColorfulTabStrip(
                            tabs = listOf("$cleanA (${teamAPlayers.size})", "$cleanB (${teamBPlayers.size})"),
                            selectedIndex = selectedTeamTab,
                            onSelect = { selectedTeamTab = it },
                            scrollable = false
                        )
                        val activeList = if (selectedTeamTab == 0) teamAPlayers else teamBPlayers
                        LazyColumn(
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            itemsIndexed(activeList, key = { idx, p -> "${selectedTeamTab}_${p.id}_$idx" }) { index, player ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (selectedTeamTab == 0) accents.emerald.copy(alpha = 0.2f)
                                                else accents.fourBlue.copy(alpha = 0.2f)
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            "${index + 1}",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = if (selectedTeamTab == 0) accents.emerald else accents.cyanGlow
                                        )
                                    }
                                    OutlinedTextField(
                                        value = player.name,
                                        onValueChange = { updated ->
                                            activeList[index] = player.copy(name = updated.take(30))
                                        },
                                        singleLine = true,
                                        label = {
                                            Text(if (player.roleTag.isNotBlank()) "Player ${index + 1} (${player.roleTag})" else "Player ${index + 1}")
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }

                else -> {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        item {
                            val isDark = accents.isDark
                            SetupSectionCard(
                                title = "Interactive Coin Toss",
                                icon = Icons.Rounded.Casino,
                                gradient = CricketPalettes.gold(isDark)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Tap coin to flip!", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black))
                                        Text(
                                            "$tossWinnerName won the toss",
                                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                            color = CricketPalettes.gold(isDark).first()
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(64.dp)
                                            .graphicsLayer { rotationY = animatedCoinRot }
                                            .clip(CircleShape)
                                            .background(Brush.linearGradient(CricketPalettes.gold(isDark)))
                                            .border(2.5.dp, Color.White.copy(alpha = 0.72f), CircleShape)
                                            .clickable {
                                                coinRotation += 720f
                                                tossWinnerIsA = Random.nextBoolean()
                                            }
                                            .testTag("coin_flip_button"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Rounded.Casino, contentDescription = "Flip coin", tint = Color.White, modifier = Modifier.size(30.dp))
                                    }
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                Text("Toss Winner", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    ColorfulChoiceChip(
                                        label = cleanA,
                                        selected = tossWinnerIsA,
                                        gradient = CricketPalettes.royalBlue(isDark),
                                        onClick = { tossWinnerIsA = true },
                                        modifier = Modifier.weight(1f)
                                    )
                                    ColorfulChoiceChip(
                                        label = cleanB,
                                        selected = !tossWinnerIsA,
                                        gradient = CricketPalettes.sunset(isDark),
                                        onClick = { tossWinnerIsA = false },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text("Decision", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    TossDecision.entries.forEachIndexed { idx, d ->
                                        ColorfulChoiceChip(
                                            label = d.label,
                                            selected = tossDecision == d,
                                            gradient = if (idx == 0) CricketPalettes.emerald(isDark) else CricketPalettes.indigo(isDark),
                                            onClick = { tossDecision = d },
                                            icon = if (tossDecision == d) Icons.Rounded.Check else null,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                        }

                        item {
                            val isDark = accents.isDark
                            SetupSectionCard(
                                title = "Opening Striker (${if (battingFirstIsA) cleanA else cleanB})",
                                icon = Icons.Rounded.SportsCricket,
                                gradient = CricketPalettes.emerald(isDark)
                            ) {
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                                    battingSquad.forEachIndexed { idx, p ->
                                        ColorfulChoiceChip(
                                            label = p.name.ifBlank { "P${idx + 1}" },
                                            selected = strikerIdx == idx,
                                            gradient = CricketPalettes.emerald(isDark),
                                            onClick = {
                                                strikerIdx = idx
                                                if (nonStrikerIdx == idx) nonStrikerIdx = (idx + 1) % battingSquad.size
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        item {
                            val isDark = accents.isDark
                            SetupSectionCard(
                                title = "Opening Non-Striker",
                                icon = Icons.Rounded.SportsCricket,
                                gradient = CricketPalettes.ocean(isDark)
                            ) {
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                                    battingSquad.forEachIndexed { idx, p ->
                                        ColorfulChoiceChip(
                                            label = p.name.ifBlank { "P${idx + 1}" },
                                            selected = nonStrikerIdx == idx,
                                            enabled = idx != strikerIdx,
                                            gradient = CricketPalettes.ocean(isDark),
                                            onClick = { nonStrikerIdx = idx }
                                        )
                                    }
                                }
                            }
                        }

                        item {
                            val isDark = accents.isDark
                            SetupSectionCard(
                                title = "Opening Bowler (${if (battingFirstIsA) cleanB else cleanA})",
                                icon = Icons.Rounded.Sports,
                                gradient = CricketPalettes.crimson(isDark)
                            ) {
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                                    bowlingSquad.forEachIndexed { idx, p ->
                                        ColorfulChoiceChip(
                                            label = p.name.ifBlank { "P${idx + 1}" },
                                            selected = bowlerIdx == idx,
                                            gradient = CricketPalettes.crimson(isDark),
                                            onClick = { bowlerIdx = idx }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Bottom CTA
        Surface(
            color = if (accents.isDark) Color(0xFF0A1626) else Color.White,
            tonalElevation = 0.dp,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
        ) {
            ColorfulActionButton(
                label = if (step == 2) "Start Live Match! ($oversLimit ov)"
                else if (step == 0) "Next: Edit Players"
                else "Next: Toss & Openers",
                gradient = if (step == 2) CricketPalettes.sunset(accents.isDark) else CricketPalettes.royalBlue(accents.isDark),
                icon = if (step == 2) Icons.Rounded.SportsCricket else null,
                height = 54.dp,
                tag = "setup_next_button",
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                onClick = {
                    if (step < 2) {
                        step++
                    } else {
                        val finalA = teamAPlayers.mapIndexed { i, p -> p.copy(name = p.name.trim().ifEmpty { "$cleanA ${i + 1}" }) }
                        val finalB = teamBPlayers.mapIndexed { i, p -> p.copy(name = p.name.trim().ifEmpty { "$cleanB ${i + 1}" }) }
                        val batFinal = if (battingFirstIsA) finalA else finalB
                        val bowlFinal = if (battingFirstIsA) finalB else finalA
                        val safeS = strikerIdx.coerceIn(0, batFinal.lastIndex)
                        val safeNS = if (nonStrikerIdx == safeS) (safeS + 1) % batFinal.size else nonStrikerIdx.coerceIn(0, batFinal.lastIndex)
                        val safeBw = bowlerIdx.coerceIn(0, bowlFinal.lastIndex)

                        onStartMatch(
                            cleanA, cleanB, finalA, finalB, oversLimit,
                            tossWinnerName, tossDecision,
                            batFinal[safeS].id, batFinal[safeNS].id, bowlFinal[safeBw].id,
                            venue,
                            MatchRules(
                                freeHitOnNoBall = freeHitEnabled,
                                wideRunPenalty = widePenalty,
                                noBallRunPenalty = noBallPenalty,
                                lastManStanding = lastManStanding
                            )
                        )
                    }
                }
            )
        }
        }
    }
}

@Composable
private fun SetupSectionCard(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector = Icons.Rounded.SportsCricket,
    gradient: List<Color> = CricketPalettes.royalBlue(CricketTheme.accents.isDark),
    content: @Composable () -> Unit
) {
    ColorfulSectionBox(
        title = title,
        icon = icon,
        headerGradient = gradient,
        bodyPadding = PaddingValues(14.dp)
    ) {
        content()
    }
}

@Composable
private fun RuleToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedTrackColor = CricketTheme.accents.emerald)
        )
    }
}

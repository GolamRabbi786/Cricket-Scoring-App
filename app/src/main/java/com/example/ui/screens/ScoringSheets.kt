package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SportsCricket
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.engine.CricketScoringEngine
import com.example.model.CricketMatch
import com.example.model.DismissalType
import com.example.model.ExtraType
import com.example.model.Player
import com.example.model.formatDecimal
import com.example.ui.components.ColorfulChoiceChip
import com.example.ui.components.CricketPalettes
import com.example.ui.theme.CricketTheme

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun WicketDetailsSheet(
    match: CricketMatch,
    onDismiss: () -> Unit,
    onConfirmWicket: (
        dismissalType: DismissalType,
        dismissedBatterId: String,
        fielderName: String,
        runsCompleted: Int
    ) -> Unit
) {
    val accents = CricketTheme.accents
    val inn = match.activeInnings
    val striker = inn.batterStats[inn.strikerId]
    val nonStriker = inn.batterStats[inn.nonStrikerId]
    val isFreeHit = inn.nextBallFreeHit

    val allowedTypes = remember(isFreeHit) {
        DismissalType.entries.filter { !isFreeHit || it.allowedOnFreeHit }
    }
    var selectedType by remember { mutableStateOf(allowedTypes.first()) }
    var dismissedId by remember { mutableStateOf(inn.strikerId) }
    var fielderName by remember { mutableStateOf(match.bowlingPlayers.firstOrNull()?.name ?: "") }
    var runsCompleted by remember { mutableIntStateOf(0) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (isFreeHit) "Wicket (Free Hit — Run Out Only)" else "Wicket & Dismissal Details",
                style = MaterialTheme.typography.headlineMedium,
                color = accents.wicketRed
            )

            Text("How Out?", style = MaterialTheme.typography.labelLarge)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                allowedTypes.forEachIndexed { idx, type ->
                    ColorfulChoiceChip(
                        label = type.displayName,
                        selected = selectedType == type,
                        gradient = if (selectedType == type) CricketPalettes.crimson(accents.isDark) else CricketPalettes.cycle(idx, accents.isDark),
                        onClick = {
                            selectedType = type
                            if (type != DismissalType.RUN_OUT) {
                                dismissedId = inn.strikerId
                                runsCompleted = 0
                            }
                        }
                    )
                }
            }

            if (selectedType == DismissalType.RUN_OUT && striker != null && nonStriker != null) {
                Text("Which Batter Was Run Out?", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ColorfulChoiceChip(
                        label = "${striker.name}* (Striker)",
                        selected = dismissedId == striker.playerId,
                        gradient = CricketPalettes.crimson(accents.isDark),
                        onClick = { dismissedId = striker.playerId },
                        modifier = Modifier.weight(1f)
                    )
                    ColorfulChoiceChip(
                        label = nonStriker.name,
                        selected = dismissedId == nonStriker.playerId,
                        gradient = CricketPalettes.sunset(accents.isDark),
                        onClick = { dismissedId = nonStriker.playerId },
                        modifier = Modifier.weight(1f)
                    )
                }
                Text("Completed Runs Before Dismissal", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    (0..3).forEachIndexed { idx, r ->
                        ColorfulChoiceChip(
                            label = "$r",
                            selected = runsCompleted == r,
                            gradient = CricketPalettes.cycle(idx, accents.isDark),
                            onClick = { runsCompleted = r }
                        )
                    }
                }
            }

            if (selectedType.needsFielder || selectedType.needsKeeper) {
                Text(
                    text = if (selectedType.needsKeeper) "Wicketkeeper" else "Fielder / Catcher",
                    style = MaterialTheme.typography.labelLarge
                )
                OutlinedTextField(
                    value = fielderName,
                    onValueChange = { fielderName = it.take(30) },
                    singleLine = true,
                    placeholder = { Text("Enter name or pick below") },
                    modifier = Modifier.fillMaxWidth()
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    match.bowlingPlayers.take(12).forEachIndexed { idx, p ->
                        ColorfulChoiceChip(
                            label = p.name,
                            selected = fielderName == p.name,
                            gradient = CricketPalettes.cycle(idx, accents.isDark),
                            onClick = { fielderName = p.name }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            Button(
                onClick = { onConfirmWicket(selectedType, dismissedId, fielderName, runsCompleted) },
                colors = ButtonDefaults.buttonColors(containerColor = accents.wicketRed, contentColor = Color.White),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("confirm_wicket_button")
            ) {
                Text("Confirm Wicket", style = MaterialTheme.typography.labelLarge.copy(fontSize = 16.sp))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ExtrasDetailsSheet(
    extraType: ExtraType,
    match: CricketMatch,
    onDismiss: () -> Unit,
    onConfirmExtra: (
        batRuns: Int,
        extraAdditionalRuns: Int,
        isWicket: Boolean,
        dismissalType: DismissalType?,
        dismissedBatterId: String?,
        fielderName: String
    ) -> Unit
) {
    val accents = CricketTheme.accents
    val inn = match.activeInnings
    val striker = inn.batterStats[inn.strikerId]
    val nonStriker = inn.batterStats[inn.nonStrikerId]
    var batRuns by remember { mutableIntStateOf(0) }
    var additionalRuns by remember { mutableIntStateOf(if (extraType == ExtraType.BYE || extraType == ExtraType.LEG_BYE) 1 else 0) }
    var withWicket by remember { mutableStateOf(false) }
    var outBatterId by remember { mutableStateOf(inn.strikerId) }
    var fielderName by remember { mutableStateOf(match.bowlingPlayers.firstOrNull()?.name ?: "") }

    val sheetColor = when (extraType) {
        ExtraType.WIDE -> accents.widePurple
        ExtraType.NO_BALL -> accents.noBallOrange
        else -> accents.byeTeal
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = when (extraType) {
                    ExtraType.WIDE -> "Wide Ball (+${match.rules.wideRunPenalty} penalty)"
                    ExtraType.NO_BALL -> "No Ball (+${match.rules.noBallRunPenalty} penalty${if (match.rules.freeHitOnNoBall) " • Free Hit!" else ""})"
                    ExtraType.BYE -> "Bye Runs (Legal Ball)"
                    ExtraType.LEG_BYE -> "Leg Bye Runs (Legal Ball)"
                    ExtraType.NONE -> "Runs"
                },
                style = MaterialTheme.typography.headlineMedium,
                color = sheetColor
            )

            if (extraType == ExtraType.NO_BALL) {
                Text("Runs Hit Off Bat", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(0, 1, 2, 3, 4, 6).forEachIndexed { idx, r ->
                        ColorfulChoiceChip(
                            label = "$r",
                            selected = batRuns == r,
                            gradient = CricketPalettes.sunset(accents.isDark),
                            onClick = { batRuns = r }
                        )
                    }
                }
                Text("Additional Bye / Overthrow Runs", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    (0..4).forEachIndexed { idx, r ->
                        ColorfulChoiceChip(
                            label = "+$r",
                            selected = additionalRuns == r,
                            gradient = CricketPalettes.cycle(idx, accents.isDark),
                            onClick = { additionalRuns = r }
                        )
                    }
                }
            } else {
                Text(
                    text = if (extraType == ExtraType.WIDE) "Additional Running / Boundary Runs" else "Runs Taken",
                    style = MaterialTheme.typography.labelLarge
                )
                val options = if (extraType == ExtraType.WIDE) listOf(0, 1, 2, 3, 4) else listOf(1, 2, 3, 4, 5)
                val chipGrad = if (extraType == ExtraType.WIDE) CricketPalettes.violet(accents.isDark) else CricketPalettes.ocean(accents.isDark)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    options.forEach { r ->
                        ColorfulChoiceChip(
                            label = if (extraType == ExtraType.WIDE) "Wd+$r" else "$r",
                            selected = additionalRuns == r,
                            gradient = chipGrad,
                            onClick = { additionalRuns = r }
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Run Out on this delivery?", style = MaterialTheme.typography.bodyLarge)
                Switch(
                    checked = withWicket,
                    onCheckedChange = { withWicket = it },
                    colors = SwitchDefaults.colors(checkedTrackColor = accents.wicketRed)
                )
            }

            if (withWicket && striker != null && nonStriker != null) {
                Text("Batter Run Out", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ColorfulChoiceChip(
                        label = "${striker.name}*",
                        selected = outBatterId == striker.playerId,
                        gradient = CricketPalettes.crimson(accents.isDark),
                        onClick = { outBatterId = striker.playerId },
                        modifier = Modifier.weight(1f)
                    )
                    ColorfulChoiceChip(
                        label = nonStriker.name,
                        selected = outBatterId == nonStriker.playerId,
                        gradient = CricketPalettes.sunset(accents.isDark),
                        onClick = { outBatterId = nonStriker.playerId },
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = fielderName,
                    onValueChange = { fielderName = it.take(30) },
                    singleLine = true,
                    label = { Text("Fielder Name") },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            val totalPreview = when (extraType) {
                ExtraType.WIDE -> match.rules.wideRunPenalty + additionalRuns
                ExtraType.NO_BALL -> match.rules.noBallRunPenalty + batRuns + additionalRuns
                else -> additionalRuns
            }
            Button(
                onClick = {
                    onConfirmExtra(
                        batRuns,
                        additionalRuns,
                        withWicket,
                        if (withWicket) DismissalType.RUN_OUT else null,
                        if (withWicket) outBatterId else null,
                        if (withWicket) fielderName else ""
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = sheetColor, contentColor = Color.White),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("confirm_extra_button")
            ) {
                Text(
                    "Record ${extraType.shortCode} (+$totalPreview runs${if (withWicket) " + W" else ""})",
                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 15.sp)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SelectPlayerSheet(
    title: String,
    subtitle: String,
    players: List<Player>,
    accentColor: Color,
    subtextProvider: (Player) -> String = { if (it.roleTag.isNotBlank()) it.roleTag else "" },
    disabledPlayerId: String? = null,
    onDismiss: (() -> Unit)? = null,
    onSelect: (Player) -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = { onDismiss?.invoke() },
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(title, style = MaterialTheme.typography.headlineMedium, color = accentColor)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(modifier = Modifier.height(4.dp))
            players.forEach { player ->
                val isDisabled = player.id == disabledPlayerId
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, if (isDisabled) Color.Transparent else accentColor.copy(alpha = 0.25f), RoundedCornerShape(14.dp))
                        .clickable(enabled = !isDisabled) { onSelect(player) }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = player.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = if (isDisabled) MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                                else MaterialTheme.colorScheme.onSurface
                            )
                            val extra = subtextProvider(player)
                            if (extra.isNotBlank()) {
                                Text(extra, style = MaterialTheme.typography.bodySmall, color = accentColor)
                            }
                        }
                        if (isDisabled) {
                            Text("Just bowled", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShareMatchSheet(
    match: CricketMatch,
    onEnableShare: () -> Unit,
    onDisableShare: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val accents = CricketTheme.accents
    val inn = match.activeInnings

    val shareText = buildString {
        appendLine("🏏 ${match.title} — LIVE on Cricket Scoring App")
        appendLine("${match.innings1.battingTeamName}: ${match.innings1.totalRuns}/${match.innings1.wickets} (${match.innings1.oversText} ov)")
        match.innings2?.let {
            appendLine("${it.battingTeamName}: ${it.totalRuns}/${it.wickets} (${it.oversText} ov)")
        }
        appendLine("Status: ${match.resultText}")
        if (match.sharingEnabled && match.shareCode.isNotBlank()) {
            appendLine("Watch live with code: ${match.shareCode}")
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text("Live Online Match Sharing", style = MaterialTheme.typography.headlineMedium, color = accents.cyanGlow)
            Text(
                "Publish this match to Cloud Firestore so anyone with your share code can watch live ball-by-ball updates.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Live Cloud Broadcasting", style = MaterialTheme.typography.titleMedium)
                Switch(
                    checked = match.sharingEnabled,
                    onCheckedChange = { enable -> if (enable) onEnableShare() else onDisableShare() },
                    colors = SwitchDefaults.colors(checkedTrackColor = accents.emerald)
                )
            }

            if (match.sharingEnabled && match.shareCode.isNotBlank()) {
                com.example.ui.components.ShareQrCard(
                    shareCode = match.shareCode,
                    matchTitle = match.title,
                    onShareClick = {
                        val sendIntent = Intent().apply {
                            action = Intent.ACTION_SEND
                            putExtra(Intent.EXTRA_TEXT, shareText)
                            type = "text/plain"
                        }
                        context.startActivity(Intent.createChooser(sendIntent, "Share Live Cricket Score"))
                    }
                )
            }

            Button(
                onClick = {
                    val sendIntent = Intent().apply {
                        action = Intent.ACTION_SEND
                        putExtra(Intent.EXTRA_TEXT, shareText)
                        type = "text/plain"
                    }
                    context.startActivity(Intent.createChooser(sendIntent, "Share Live Cricket Score"))
                },
                colors = ButtonDefaults.buttonColors(containerColor = accents.fourBlue, contentColor = Color.White),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().height(52.dp).testTag("share_score_intent_button")
            ) {
                Icon(Icons.Rounded.Share, null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Share Scorecard via Apps")
            }
            Text(
                "CRR: ${formatDecimal(inn.runRate)} • Extras: ${inn.totalExtras}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun InningsBreakSheet(
    match: CricketMatch,
    onStartSecondInnings: (strikerId: String, nonStrikerId: String, bowlerId: String) -> Unit,
    onViewScorecard: () -> Unit,
    onDismiss: () -> Unit = {}
) {
    val accents = CricketTheme.accents
    val batTeam = match.innings1.bowlingTeamName
    val bowlTeam = match.innings1.battingTeamName
    val batSquad = if (batTeam == match.teamAName) match.teamAPlayers else match.teamBPlayers
    val bowlSquad = if (bowlTeam == match.teamAName) match.teamAPlayers else match.teamBPlayers
    var sIdx by remember { mutableIntStateOf(0) }
    var nsIdx by remember { mutableIntStateOf(1.coerceAtMost(batSquad.lastIndex)) }
    var bwIdx by remember { mutableIntStateOf(0) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Innings Break!", style = MaterialTheme.typography.displaySmall, color = accents.gold)
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = accents.emerald.copy(alpha = 0.14f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        "${match.innings1.battingTeamName}: ${match.innings1.totalRuns}/${match.innings1.wickets} (${match.innings1.oversText} ov)",
                        style = MaterialTheme.typography.titleLarge
                    )
                    Text(
                        "$batTeam need ${match.innings1.totalRuns + 1} runs to win in ${match.oversLimit} overs",
                        style = MaterialTheme.typography.bodyMedium,
                        color = accents.gold
                    )
                }
            }

            Text("Opening Striker ($batTeam)", style = MaterialTheme.typography.labelLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                batSquad.forEachIndexed { idx, p ->
                    ColorfulChoiceChip(
                        label = p.name,
                        selected = sIdx == idx,
                        gradient = CricketPalettes.emerald(accents.isDark),
                        onClick = {
                            sIdx = idx
                            if (nsIdx == idx) nsIdx = (idx + 1) % batSquad.size
                        }
                    )
                }
            }

            Text("Opening Non-Striker", style = MaterialTheme.typography.labelLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                batSquad.forEachIndexed { idx, p ->
                    ColorfulChoiceChip(
                        label = p.name,
                        selected = nsIdx == idx,
                        enabled = idx != sIdx,
                        gradient = CricketPalettes.ocean(accents.isDark),
                        onClick = { nsIdx = idx }
                    )
                }
            }

            Text("Opening Bowler ($bowlTeam)", style = MaterialTheme.typography.labelLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                bowlSquad.forEachIndexed { idx, p ->
                    ColorfulChoiceChip(
                        label = p.name,
                        selected = bwIdx == idx,
                        gradient = CricketPalettes.crimson(accents.isDark),
                        onClick = { bwIdx = idx }
                    )
                }
            }

            Button(
                onClick = {
                    val safeS = batSquad[sIdx.coerceIn(0, batSquad.lastIndex)].id
                    val safeNS = batSquad[nsIdx.coerceIn(0, batSquad.lastIndex)].id
                    val safeBw = bowlSquad[bwIdx.coerceIn(0, bowlSquad.lastIndex)].id
                    onStartSecondInnings(safeS, safeNS, safeBw)
                },
                colors = ButtonDefaults.buttonColors(containerColor = accents.buttonBg, contentColor = accents.onButton),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().height(54.dp).testTag("start_second_innings_button")
            ) {
                Icon(Icons.Rounded.SportsCricket, null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Start 2nd Innings", style = MaterialTheme.typography.labelLarge.copy(fontSize = 16.sp))
            }
            OutlinedButton(
                onClick = onViewScorecard,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("View 1st Innings Scorecard")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MatchCompletedSheet(
    match: CricketMatch,
    onViewScorecard: () -> Unit,
    onShare: () -> Unit,
    onGoHome: () -> Unit
) {
    val accents = CricketTheme.accents
    val potm = remember(match) { CricketScoringEngine.playerOfTheMatch(match) }

    ModalBottomSheet(
        onDismissRequest = onViewScorecard,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(150.dp)
                    .clip(RoundedCornerShape(22.dp))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_trophy_banner_1797747511660),
                    contentDescription = "Championship trophy celebration",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.72f))))
                )
                Column(
                    modifier = Modifier.align(Alignment.BottomCenter).padding(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        match.resultText,
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = accents.gold,
                        textAlign = TextAlign.Center
                    )
                }
            }

            if (potm != null) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = accents.gold.copy(alpha = 0.14f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, accents.gold.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier.size(40.dp).clip(CircleShape).background(accents.gold),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.EmojiEvents, null, tint = Color(0xFF281800))
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text("PLAYER OF THE MATCH", style = MaterialTheme.typography.labelSmall, color = accents.gold)
                            Text("${potm.first}  •  ${potm.second}", style = MaterialTheme.typography.titleMedium)
                        }
                    }
                }
            }

            Button(
                onClick = onViewScorecard,
                colors = ButtonDefaults.buttonColors(containerColor = accents.buttonBg, contentColor = accents.onButton),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().height(52.dp)
            ) {
                Text("View Full Scorecard", style = MaterialTheme.typography.labelLarge)
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = onShare, modifier = Modifier.weight(1f)) {
                    Text("Share Result")
                }
                OutlinedButton(onClick = onGoHome, modifier = Modifier.weight(1f)) {
                    Text("Home")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditTeamsPlayersSheet(
    match: CricketMatch,
    onDismiss: () -> Unit,
    onSave: (
        newTeamAName: String,
        newTeamBName: String,
        newVenue: String,
        teamAPlayers: List<Player>,
        teamBPlayers: List<Player>
    ) -> Unit
) {
    val accents = CricketTheme.accents
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Teams, 1 = Team A Players, 2 = Team B Players
    var teamAName by remember(match.id) { mutableStateOf(match.teamAName) }
    var teamBName by remember(match.id) { mutableStateOf(match.teamBName) }
    var venue by remember(match.id) { mutableStateOf(match.venue) }
    var playersA by remember(match.id) { mutableStateOf(match.teamAPlayers) }
    var playersB by remember(match.id) { mutableStateOf(match.teamBPlayers) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 26.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Edit Teams & Players",
                style = MaterialTheme.typography.headlineMedium,
                color = accents.emerald
            )
            Text(
                text = "Changes update live scoreboards, scorecard, stats, fall of wickets & cloud share immediately.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ColorfulChoiceChip(
                    label = "Teams",
                    selected = selectedTab == 0,
                    gradient = CricketPalettes.emerald(accents.isDark),
                    onClick = { selectedTab = 0 },
                    tag = "edit_tab_teams",
                    modifier = Modifier.weight(1f)
                )
                ColorfulChoiceChip(
                    label = teamAName.ifBlank { "Team A" }.take(10),
                    selected = selectedTab == 1,
                    gradient = CricketPalettes.royalBlue(accents.isDark),
                    onClick = { selectedTab = 1 },
                    tag = "edit_tab_team_a",
                    modifier = Modifier.weight(1f)
                )
                ColorfulChoiceChip(
                    label = teamBName.ifBlank { "Team B" }.take(10),
                    selected = selectedTab == 2,
                    gradient = CricketPalettes.berry(accents.isDark),
                    onClick = { selectedTab = 2 },
                    tag = "edit_tab_team_b",
                    modifier = Modifier.weight(1f)
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(290.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                when (selectedTab) {
                    0 -> {
                        OutlinedTextField(
                            value = teamAName,
                            onValueChange = { teamAName = it.take(30) },
                            label = { Text("Team A Name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("edit_team_a_input")
                        )
                        OutlinedTextField(
                            value = teamBName,
                            onValueChange = { teamBName = it.take(30) },
                            label = { Text("Team B Name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("edit_team_b_input")
                        )
                        OutlinedTextField(
                            value = venue,
                            onValueChange = { venue = it.take(60) },
                            label = { Text("Venue / Ground (Optional)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("edit_venue_input")
                        )
                    }
                    1 -> {
                        playersA.forEachIndexed { idx, p ->
                            OutlinedTextField(
                                value = p.name,
                                onValueChange = { newVal ->
                                    playersA = playersA.toMutableList().also {
                                        it[idx] = p.copy(name = newVal.take(30))
                                    }
                                },
                                label = { Text("${teamAName.ifBlank { "Team A" }} #${idx + 1}") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                    else -> {
                        playersB.forEachIndexed { idx, p ->
                            OutlinedTextField(
                                value = p.name,
                                onValueChange = { newVal ->
                                    playersB = playersB.toMutableList().also {
                                        it[idx] = p.copy(name = newVal.take(30))
                                    }
                                },
                                label = { Text("${teamBName.ifBlank { "Team B" }} #${idx + 1}") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }

            Button(
                onClick = {
                    onSave(teamAName, teamBName, venue, playersA, playersB)
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(containerColor = accents.buttonBg, contentColor = accents.onButton),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("save_team_edit_button")
            ) {
                Text("Save Changes Live", style = MaterialTheme.typography.labelLarge.copy(fontSize = 16.sp))
            }
        }
    }
}

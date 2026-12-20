package com.example.ui.components

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.engine.TournamentEngine
import com.example.model.CricketMatch
import com.example.model.formatDecimal
import com.example.ui.theme.CricketTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DlsCalculatorSheet(
    match: CricketMatch,
    onDismiss: () -> Unit
) {
    val accents = CricketTheme.accents
    val inn1Score = match.innings1.totalRuns
    val currentWkts = match.activeInnings.wickets.coerceIn(0, 9)

    var team1Runs by remember { mutableStateOf(inn1Score.toString()) }
    var origOvers by remember { mutableStateOf(match.oversLimit.toString()) }
    var revisedOvers by remember { mutableStateOf((match.oversLimit - 1).coerceAtLeast(1).toString()) }
    var wktsLost by remember { mutableStateOf(currentWkts.toString()) }

    val dls = remember(team1Runs, origOvers, revisedOvers, wktsLost) {
        TournamentEngine.calculateDls(
            team1Score = team1Runs.toIntOrNull() ?: 0,
            originalOvers = (origOvers.toIntOrNull() ?: 6).coerceIn(1, 100),
            team2RevisedOvers = (revisedOvers.toIntOrNull() ?: 5).coerceIn(1, 100),
            wicketsLostWhenStopped = (wktsLost.toIntOrNull() ?: 0).coerceIn(0, 9)
        )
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
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("DLS Rain Calculator", style = MaterialTheme.typography.headlineMedium, color = accents.cyanGlow)
            Text(
                "Exponential resource curve for rain-interrupted local & club matches (1–100 overs).",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = team1Runs,
                    onValueChange = { team1Runs = it.filter { ch -> ch.isDigit() } },
                    label = { Text("1st Inn Runs") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = origOvers,
                    onValueChange = { origOvers = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Original Overs") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = revisedOvers,
                    onValueChange = { revisedOvers = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Revised Overs") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = wktsLost,
                    onValueChange = { wktsLost = it.filter { ch -> ch.isDigit() }.take(1) },
                    label = { Text("Wickets Lost") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = accents.emerald.copy(alpha = 0.14f),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, accents.emerald.copy(alpha = 0.5f), RoundedCornerShape(18.dp))
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("REVISED TARGET", style = MaterialTheme.typography.labelSmall, color = accents.emerald)
                        Text(
                            "${dls.revisedTarget}",
                            style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = accents.emerald
                        )
                        Text("Team 2 Res: ${formatDecimal(dls.team2ResourcePct, 1)}%", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("DLS PAR SCORE", style = MaterialTheme.typography.labelSmall, color = accents.gold)
                        Text(
                            "${dls.parScore}",
                            style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = accents.gold
                        )
                        Text("If play stops now", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = accents.buttonBg, contentColor = accents.onButton),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Done")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ManualCorrectionSheet(
    match: CricketMatch,
    onDismiss: () -> Unit,
    onApply: (runs: Int, wickets: Int, legalBalls: Int) -> Unit
) {
    val accents = CricketTheme.accents
    val inn = match.activeInnings

    var runsText by remember { mutableStateOf(inn.totalRuns.toString()) }
    var wktsText by remember { mutableStateOf(inn.wickets.toString()) }
    var ballsText by remember { mutableStateOf(inn.legalBalls.toString()) }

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
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Manual Score Correction", style = MaterialTheme.typography.headlineMedium, color = accents.gold)
            Text(
                "Adjust total runs, wickets, or legal balls for ${inn.battingTeamName}. Undo will revert cleanly if needed.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            OutlinedTextField(
                value = runsText,
                onValueChange = { runsText = it.filter { ch -> ch.isDigit() } },
                label = { Text("Total Runs") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("correction_runs_input")
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = wktsText,
                    onValueChange = { wktsText = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Wickets (0-${match.playersPerTeam - 1})") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = ballsText,
                    onValueChange = { ballsText = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Legal Balls (6 = 1 ov)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) {
                    Text("Cancel")
                }
                Button(
                    onClick = {
                        val r = runsText.toIntOrNull() ?: inn.totalRuns
                        val w = (wktsText.toIntOrNull() ?: inn.wickets).coerceIn(0, (match.playersPerTeam - 1).coerceAtLeast(1))
                        val b = (ballsText.toIntOrNull() ?: inn.legalBalls).coerceIn(0, match.oversLimit * 6)
                        onApply(r, w, b)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = accents.gold, contentColor = Color(0xFF1F1300)),
                    modifier = Modifier.weight(1f).testTag("correction_apply_button")
                ) {
                    Text("Apply Fix", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SpecialMatchStatusSheet(
    match: CricketMatch,
    onDismiss: () -> Unit,
    onApplyStatus: (statusText: String, markCompleted: Boolean) -> Unit
) {
    val accents = CricketTheme.accents
    var selectedMode by remember { mutableStateOf("Rain Delay") }

    val options = listOf(
        "Rain Delay" to false,
        "Bad Light" to false,
        "Match Abandoned (No Result)" to true,
        "${match.teamAName} wins by Walkover" to true,
        "${match.teamBName} wins by Walkover" to true,
        "Match Tied" to true
    )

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
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Rain Delay / Match Result", style = MaterialTheme.typography.headlineMedium, color = accents.noBallOrange)
            Text(
                "Mark a temporary stoppage or finalize an abandoned, tied, or walkover result.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                options.forEachIndexed { idx, (label, _) ->
                    ColorfulChoiceChip(
                        label = label,
                        selected = selectedMode == label,
                        gradient = CricketPalettes.cycle(idx, accents.isDark),
                        onClick = { selectedMode = label }
                    )
                }
            }

            val completes = options.firstOrNull { it.first == selectedMode }?.second ?: false
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) {
                    Text("Cancel")
                }
                Button(
                    onClick = { onApplyStatus(selectedMode, completes) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (completes) accents.wicketRed else accents.noBallOrange,
                        contentColor = Color.White
                    ),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(if (completes) "Finalize" else "Update Status", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

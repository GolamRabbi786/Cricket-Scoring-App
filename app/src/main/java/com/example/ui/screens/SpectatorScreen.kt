package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.CelebrationEvent
import com.example.model.SharedMatchSnapshot
import com.example.ui.components.AnimatedStadiumBackground
import com.example.ui.components.BallChipFromEvent
import com.example.ui.components.CelebrationOverlay
import com.example.ui.components.ColorfulBannerCard
import com.example.ui.components.ColorfulTabStrip
import com.example.ui.components.CricketPalettes
import com.example.ui.components.LivePulseDot
import com.example.ui.theme.CricketTheme
import com.example.viewmodel.UiState

@Composable
fun SpectatorScreen(
    shareCode: String,
    state: UiState<SharedMatchSnapshot?>,
    celebration: CelebrationEvent?,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    val accents = CricketTheme.accents

    AnimatedStadiumBackground(intensity = 0.9f) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .widthIn(max = 640.dp)
                .align(Alignment.TopCenter)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("Live Spectator", style = MaterialTheme.typography.headlineMedium)
                    Text("Code: $shareCode", style = MaterialTheme.typography.bodySmall, color = accents.cyanGlow)
                }
                Surface(color = accents.wicketRed, shape = CircleShape) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        LivePulseDot(color = Color.White, size = 6.dp)
                        Text(
                            "LIVE CLOUD",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White
                        )
                    }
                }
            }

            when (state) {
                is UiState.Loading -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        com.example.ui.components.CricketLogoLoader(
                            size = 84.dp,
                            label = "Connecting to live match $shareCode..."
                        )
                    }
                }
                is UiState.Error -> {
                    Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                        ColorfulBannerCard(gradient = CricketPalettes.crimson(accents.isDark)) {
                            Text(state.message, color = Color.White, style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold))
                        }
                    }
                }
                is UiState.Success -> {
                    val snap = state.data
                    if (snap == null) {
                        Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                            ColorfulBannerCard(gradient = CricketPalettes.indigo(accents.isDark)) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                                    Text("No live match found for '$shareCode'", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Black), color = Color.White)
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        "Make sure the scorer has enabled Live Cloud Broadcasting and check the code.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = Color.White.copy(alpha = 0.9f)
                                    )
                                }
                            }
                        }
                    } else {
                        val list = listOfNotNull(snap.innings1, snap.innings2)
                        var tab by remember { mutableIntStateOf(if (snap.innings2 != null) 1 else 0) }
                        val active = list.getOrNull(tab)
                        if (active != null) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                                    .padding(horizontal = 16.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("RECENT:", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black), color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Spacer(modifier = Modifier.width(4.dp))
                                active.ballHistory.takeLast(12).forEach { b ->
                                    BallChipFromEvent(b)
                                }
                            }
                            if (list.size > 1) {
                                ColorfulTabStrip(
                                    tabs = list.map { "${it.battingTeamName} ${it.totalRuns}/${it.wickets}" },
                                    selectedIndex = tab,
                                    onSelect = { tab = it },
                                    scrollable = false
                                )
                            }
                            InningsScorecardContent(inn = active, oversLimit = snap.oversLimit, resultText = snap.resultText)
                        }
                    }
                }
            }
        }

        CelebrationOverlay(event = celebration, onDismiss = {})
    }
}

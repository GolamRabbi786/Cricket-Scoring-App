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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Sports
import androidx.compose.material.icons.rounded.Translate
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
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.i18n.AppLanguage
import com.example.i18n.BoundaryI18n
import com.example.model.ActivityLogEntry
import com.example.model.MatchOfficial
import com.example.model.UserRole
import com.example.model.Venue
import com.example.ui.components.AnimatedStadiumBackground
import com.example.ui.components.ColorfulActionButton
import com.example.ui.components.ColorfulBannerCard
import com.example.ui.components.ColorfulChoiceChip
import com.example.ui.components.ColorfulPillBadge
import com.example.ui.components.ColorfulSectionBox
import com.example.ui.components.CricketPalettes
import com.example.ui.theme.CricketTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminSettingsScreen(
    activeRole: UserRole,
    language: AppLanguage,
    darkTheme: Boolean,
    isOnlineSignedIn: Boolean,
    isNetworkAvailable: Boolean,
    isSyncing: Boolean,
    celebrationFxEnabled: Boolean = true,
    hapticsEnabled: Boolean = true,
    autoRotateStrike: Boolean = true,
    defaultOversLimit: Int = 6,
    widePenaltyRuns: Int = 1,
    venues: List<Venue>,
    officials: List<MatchOfficial>,
    activities: List<ActivityLogEntry>,
    onBack: () -> Unit,
    onSelectRole: (UserRole) -> Unit,
    onToggleLanguage: () -> Unit,
    onToggleTheme: () -> Unit,
    onToggleCelebrationFx: () -> Unit = {},
    onToggleHaptics: () -> Unit = {},
    onToggleAutoRotate: () -> Unit = {},
    onSetDefaultOvers: (Int) -> Unit = {},
    onSetWidePenalty: (Int) -> Unit = {},
    onSyncNow: () -> Unit,
    onAddVenue: (Venue) -> Unit,
    onDeleteVenue: (String) -> Unit,
    onAddOfficial: (MatchOfficial) -> Unit,
    onDeleteOfficial: (String) -> Unit
) {
    BackHandler { onBack() }
    val accents = CricketTheme.accents
    val copy = BoundaryI18n.copy

    var showVenueDialog by remember { mutableStateOf(false) }
    var showOfficialDialog by remember { mutableStateOf(false) }

    AnimatedStadiumBackground(intensity = 0.85f) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .widthIn(max = 680.dp)
                .align(Alignment.TopCenter)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("admin_back_button")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(copy.adminSettings, style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Black))
                    Text(
                        "Extra controls, FX, Rules, Grounds & Sync",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                com.example.ui.components.AnimatedBoundaryLogo(size = 38.dp)
            }

            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // App Preferences Card (Language, Theme, Sync)
                item {
                    val isDark = accents.isDark
                    ColorfulSectionBox(
                        title = "PLATFORM PREFERENCES",
                        icon = Icons.Rounded.Translate,
                        headerGradient = CricketPalettes.royalBlue(isDark)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                SettingsIconBadge(Icons.Rounded.Translate, CricketPalettes.ocean(isDark))
                                Column {
                                    Text(copy.language, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black))
                                    Text(
                                        if (language == AppLanguage.BN) "বাংলা (Bengali)" else "English",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            ColorfulActionButton(
                                label = if (language == AppLanguage.EN) "বাংলা" else "EN",
                                gradient = CricketPalettes.ocean(isDark),
                                onClick = onToggleLanguage,
                                height = 40.dp,
                                tag = "admin_language_toggle"
                            )
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                SettingsIconBadge(
                                    if (darkTheme) Icons.Rounded.DarkMode else Icons.Rounded.LightMode,
                                    CricketPalettes.gold(isDark)
                                )
                                Column {
                                    Text(copy.theme, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black))
                                    Text(
                                        if (darkTheme) "Dark Colourful Stadium" else "Light Colourful Day",
                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Switch(
                                checked = darkTheme,
                                onCheckedChange = { onToggleTheme() },
                                colors = SwitchDefaults.colors(checkedTrackColor = accents.emerald)
                            )
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                SettingsIconBadge(
                                    Icons.Rounded.CloudSync,
                                    if (isOnlineSignedIn) CricketPalettes.emerald(isDark) else CricketPalettes.sunset(isDark)
                                )
                                Column {
                                    Text(
                                        if (isOnlineSignedIn) "Cloud Sync Connected" else "Offline Auto-Save",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black)
                                    )
                                    Text(
                                        if (isNetworkAvailable) "Network available" else "No internet connection",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            ColorfulActionButton(
                                label = if (isSyncing) "..." else copy.syncNow,
                                gradient = CricketPalettes.indigo(isDark),
                                onClick = onSyncNow,
                                enabled = !isSyncing,
                                height = 40.dp,
                                tag = "admin_sync_button"
                            )
                        }
                    }
                }

                // Extra Match & FX Controls Card
                item {
                    val isDark = accents.isDark
                    ColorfulSectionBox(
                        title = "EXTRA MATCH & ANIMATION CONTROLS",
                        icon = Icons.Rounded.AdminPanelSettings,
                        headerGradient = CricketPalettes.sunset(isDark)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Boundary & Wicket FX", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black))
                                Text("Animated 4, 6 & Wicket celebrations", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Switch(
                                checked = celebrationFxEnabled,
                                onCheckedChange = { onToggleCelebrationFx() },
                                colors = SwitchDefaults.colors(checkedTrackColor = accents.emerald)
                            )
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Tactile Pad Haptics", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black))
                                Text("Crisp vibration feedback on scoring taps", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Switch(
                                checked = hapticsEnabled,
                                onCheckedChange = { onToggleHaptics() },
                                colors = SwitchDefaults.colors(checkedTrackColor = accents.emerald)
                            )
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Auto-Rotate Strike", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black))
                                Text("Automatically rotate on odd runs & over end", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Switch(
                                checked = autoRotateStrike,
                                onCheckedChange = { onToggleAutoRotate() },
                                colors = SwitchDefaults.colors(checkedTrackColor = accents.emerald)
                            )
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                        Text("Default Match Overs", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                            listOf(4, 6, 8, 10, 12, 16, 20).forEachIndexed { idx, ov ->
                                ColorfulChoiceChip(
                                    label = "$ov ov",
                                    selected = defaultOversLimit == ov,
                                    gradient = CricketPalettes.cycle(idx, isDark),
                                    onClick = { onSetDefaultOvers(ov) }
                                )
                            }
                        }
                        Text("Wide / No-Ball Extra Run Rule", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            ColorfulChoiceChip(
                                label = "+1 Run (Standard)",
                                selected = widePenaltyRuns == 1,
                                gradient = CricketPalettes.emerald(isDark),
                                onClick = { onSetWidePenalty(1) }
                            )
                            ColorfulChoiceChip(
                                label = "+2 Runs (Local)",
                                selected = widePenaltyRuns == 2,
                                gradient = CricketPalettes.gold(isDark),
                                onClick = { onSetWidePenalty(2) }
                            )
                        }
                    }
                }

                // Venues / Grounds CRUD
                item {
                    val isDark = accents.isDark
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            SettingsIconBadge(Icons.Rounded.LocationOn, CricketPalettes.ocean(isDark))
                            Text("${copy.venues} (${venues.size})", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Black))
                        }
                        ColorfulActionButton(
                            label = "Add Ground",
                            gradient = CricketPalettes.ocean(isDark),
                            icon = Icons.Rounded.Add,
                            onClick = { showVenueDialog = true },
                            height = 40.dp,
                            tag = "add_venue_button"
                        )
                    }
                }
                if (venues.isEmpty()) {
                    item {
                        EmptyHintCard(
                            "No grounds added yet. Add local club fields, union grounds, or stadium pitches.",
                            CricketPalettes.ocean(accents.isDark)
                        )
                    }
                } else {
                    items(venues, key = { "vn_${it.id}" }) { venue ->
                        val isDark = accents.isDark
                        val grad = CricketPalettes.ocean(isDark)
                        SettingsListCard(
                            accent = grad.first(),
                            isDark = isDark
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                                    SettingsIconBadge(Icons.Rounded.LocationOn, grad)
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(venue.name, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black))
                                        Text(
                                            "${venue.upazilaOrCity.ifBlank { "Local Area" }} • ${venue.pitchType} • ৳${venue.rentPerMatchBdt.toInt()}/match",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                IconButton(onClick = { onDeleteVenue(venue.id) }) {
                                    Icon(Icons.Rounded.DeleteOutline, "Delete venue", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }

                // Umpires & Scorers CRUD
                item {
                    val isDark = accents.isDark
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            SettingsIconBadge(Icons.Rounded.Sports, CricketPalettes.gold(isDark))
                            Text("Umpires & Scorers (${officials.size})", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Black))
                        }
                        ColorfulActionButton(
                            label = "Add Official",
                            gradient = CricketPalettes.gold(isDark),
                            icon = Icons.Rounded.Add,
                            onClick = { showOfficialDialog = true },
                            height = 40.dp,
                            tag = "add_official_button"
                        )
                    }
                }
                if (officials.isEmpty()) {
                    item {
                        EmptyHintCard(
                            "No match officials registered yet. Track umpires, scorers, phone numbers, and match fees.",
                            CricketPalettes.gold(accents.isDark)
                        )
                    }
                } else {
                    items(officials, key = { "off_${it.id}" }) { off ->
                        val isDark = accents.isDark
                        val grad = if (off.role == "Umpire") CricketPalettes.gold(isDark) else CricketPalettes.indigo(isDark)
                        SettingsListCard(
                            accent = grad.first(),
                            isDark = isDark
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                                    SettingsIconBadge(Icons.Rounded.Sports, grad)
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(off.name, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black))
                                        Text(
                                            "${off.role}${if (off.phone.isNotBlank()) " • ${off.phone}" else ""} • ৳${off.feePerMatchBdt.toInt()}/match",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                IconButton(onClick = { onDeleteOfficial(off.id) }) {
                                    Icon(Icons.Rounded.DeleteOutline, "Delete official", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }

                // Activity Log Viewer
                item {
                    val isDark = accents.isDark
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SettingsIconBadge(Icons.Rounded.History, CricketPalettes.emerald(isDark))
                        Text(copy.recentActivity, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Black))
                    }
                }
                if (activities.isEmpty()) {
                    item { EmptyHintCard("No activity logged yet.", CricketPalettes.emerald(accents.isDark)) }
                } else {
                    items(activities.take(15), key = { it.id }) { act ->
                        val isDark = accents.isDark
                        val timeText = remember(act.timestampMillis) {
                            SimpleDateFormat("dd MMM, HH:mm", Locale.getDefault()).format(Date(act.timestampMillis))
                        }
                        val grad = CricketPalettes.indigo(isDark)
                        SettingsListCard(
                            accent = grad.first(),
                            isDark = isDark
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(act.title, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Black))
                                    Text(act.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                ColorfulPillBadge(text = timeText, gradient = grad)
                            }
                        }
                    }
                }

                item { Spacer(modifier = Modifier.height(24.dp)) }
            }
        }
    }

    if (showVenueDialog) {
        AddVenueDialog(
            onDismiss = { showVenueDialog = false },
            onSave = {
                onAddVenue(it)
                showVenueDialog = false
            }
        )
    }

    if (showOfficialDialog) {
        AddOfficialDialog(
            onDismiss = { showOfficialDialog = false },
            onSave = {
                onAddOfficial(it)
                showOfficialDialog = false
            }
        )
    }
}

@Composable
private fun PermissionPill(label: String, allowed: Boolean) {
    val accents = CricketTheme.accents
    val color = if (allowed) accents.emerald else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
    Surface(
        shape = CircleShape,
        color = color.copy(alpha = if (allowed) 0.16f else 0.08f)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
        ) {
            if (allowed) {
                Icon(Icons.Rounded.CheckCircle, null, tint = color, modifier = Modifier.size(12.dp))
                Spacer(modifier = Modifier.width(4.dp))
            }
            Text(label, style = MaterialTheme.typography.labelSmall, color = color)
        }
    }
}

@Composable
private fun SettingsIconBadge(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    gradient: List<Color>
) {
    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(RoundedCornerShape(11.dp))
            .background(androidx.compose.ui.graphics.Brush.linearGradient(gradient))
            .border(1.dp, Color.White.copy(alpha = 0.45f), RoundedCornerShape(11.dp)),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(19.dp))
    }
}

@Composable
private fun SettingsListCard(
    accent: Color,
    isDark: Boolean,
    content: @Composable () -> Unit
) {
    val shape = RoundedCornerShape(18.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(if (isDark) Color(0xFF07111E) else accent.copy(alpha = 0.18f))
            .padding(bottom = 3.dp)
    ) {
        Surface(
            shape = shape,
            color = if (isDark) Color(0xFF0F2136) else Color.White,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.3.dp, accent.copy(alpha = if (isDark) 0.55f else 0.42f), shape)
        ) {
            content()
        }
    }
}

@Composable
private fun EmptyHintCard(
    text: String,
    gradient: List<Color> = CricketPalettes.indigo(CricketTheme.accents.isDark)
) {
    ColorfulBannerCard(gradient = gradient, cornerRadius = 18.dp, contentPadding = PaddingValues(14.dp)) {
        Text(
            text,
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
            color = Color.White
        )
    }
}

@Composable
private fun AddVenueDialog(onDismiss: () -> Unit, onSave: (Venue) -> Unit) {
    var name by remember { mutableStateOf("") }
    var area by remember { mutableStateOf("") }
    var pitch by remember { mutableStateOf("Turf / Matting") }
    var rent by remember { mutableStateOf("0") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Ground / Venue") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(name, { name = it }, label = { Text("Ground Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(area, { area = it }, label = { Text("Upazila / City") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(pitch, { pitch = it }, label = { Text("Pitch Type") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(
                    rent, { rent = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Rent per Match (৳)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(Venue(name = name.trim(), upazilaOrCity = area.trim(), pitchType = pitch.trim(), rentPerMatchBdt = rent.toDoubleOrNull() ?: 0.0)) },
                enabled = name.isNotBlank()
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun AddOfficialDialog(onDismiss: () -> Unit, onSave: (MatchOfficial) -> Unit) {
    var name by remember { mutableStateOf("") }
    var role by remember { mutableStateOf("Umpire") }
    var phone by remember { mutableStateOf("") }
    var fee by remember { mutableStateOf("0") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Match Official") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val isDark = CricketTheme.accents.isDark
                    ColorfulChoiceChip(
                        label = "Umpire",
                        selected = role == "Umpire",
                        gradient = CricketPalettes.gold(isDark),
                        onClick = { role = "Umpire" },
                        modifier = Modifier.weight(1f)
                    )
                    ColorfulChoiceChip(
                        label = "Scorer",
                        selected = role == "Scorer",
                        gradient = CricketPalettes.indigo(isDark),
                        onClick = { role = "Scorer" },
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(name, { name = it }, label = { Text("Full Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(phone, { phone = it }, label = { Text("Phone (optional)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(
                    fee, { fee = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Fee per Match (৳)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(MatchOfficial(name = name.trim(), role = role, phone = phone.trim(), feePerMatchBdt = fee.toDoubleOrNull() ?: 0.0)) },
                enabled = name.isNotBlank()
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

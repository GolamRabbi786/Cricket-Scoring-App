package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.i18n.AppLanguage
import com.example.i18n.BoundaryI18n
import com.example.model.CloudMatchCard
import com.example.model.CricketMatch
import com.example.model.MatchStatus
import com.example.ui.components.AnimatedBoundaryLogo
import com.example.ui.components.AnimatedStadiumBackground
import com.example.ui.components.ColorfulActionButton
import com.example.ui.components.ColorfulBannerCard
import com.example.ui.components.ColorfulChoiceChip
import com.example.ui.components.ColorfulPillBadge
import com.example.ui.components.ColorfulStatBox
import com.example.ui.components.CricketLogoLoader
import com.example.ui.components.CricketPalettes
import com.example.ui.components.TeamMonogram
import com.example.ui.theme.CricketTheme
import com.example.viewmodel.UiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class HistoryFilter(val labelEn: String, val labelBn: String) {
    ALL("All", "সব"),
    COMPLETED("Completed", "সম্পন্ন"),
    LIVE("Live", "লাইভ"),
    TIED("Tied", "টাই")
}

private sealed interface MergedHistoryEntry {
    val id: String
    val title: String
    val teamAName: String
    val teamBName: String
    val status: String
    val oversLimit: Int
    val venue: String
    val innings1Line: String
    val innings2Line: String
    val resultText: String
    val updatedAtMillis: Long
    val inCloud: Boolean
    val onDevice: Boolean

    data class Local(val match: CricketMatch, override val inCloud: Boolean) : MergedHistoryEntry {
        override val id: String = match.id
        override val title: String = match.title
        override val teamAName: String = match.teamAName
        override val teamBName: String = match.teamBName
        override val status: String = match.status.name
        override val oversLimit: Int = match.oversLimit
        override val venue: String = match.venue
        override val innings1Line: String =
            "${match.innings1.battingTeamName}: ${match.innings1.totalRuns}/${match.innings1.wickets} (${match.innings1.oversText})"
        override val innings2Line: String = match.innings2?.let {
            "${it.battingTeamName}: ${it.totalRuns}/${it.wickets} (${it.oversText})"
        } ?: ""
        override val resultText: String = match.resultText
        override val updatedAtMillis: Long = match.updatedAtMillis
        override val onDevice: Boolean = true
    }

    data class CloudOnly(val card: CloudMatchCard) : MergedHistoryEntry {
        override val id: String = card.id
        override val title: String = card.title
        override val teamAName: String = card.teamAName
        override val teamBName: String = card.teamBName
        override val status: String = card.status
        override val oversLimit: Int = card.oversLimit
        override val venue: String = ""
        override val innings1Line: String = if (card.innings1Summary.isNotBlank()) "${card.teamAName}: ${card.innings1Summary}" else ""
        override val innings2Line: String = if (card.innings2Summary.isNotBlank()) "${card.teamBName}: ${card.innings2Summary}" else ""
        override val resultText: String = card.resultText
        override val updatedAtMillis: Long = card.updatedAtMillis
        override val inCloud: Boolean = true
        override val onDevice: Boolean = false
    }
}

@Composable
fun MatchHistoryScreen(
    userDisplayName: String,
    isOnlineSignedIn: Boolean,
    isSyncing: Boolean,
    isLoadingCloudMatch: Boolean,
    localHistory: List<CricketMatch>,
    cloudState: UiState<List<CloudMatchCard>>,
    onBack: () -> Unit,
    onSyncNow: () -> Unit,
    onNewMatch: () -> Unit,
    onOpenLocalMatch: (CricketMatch) -> Unit,
    onOpenCloudMatch: (CloudMatchCard) -> Unit,
    onDeleteMatch: (String) -> Unit
) {
    BackHandler { onBack() }

    val accents = CricketTheme.accents
    val isDark = accents.isDark
    val isBn = BoundaryI18n.language == AppLanguage.BN

    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf(HistoryFilter.ALL) }
    var pendingDelete by remember { mutableStateOf<MergedHistoryEntry?>(null) }

    val cloudCards = remember(cloudState) {
        if (cloudState is UiState.Success) cloudState.data else emptyList()
    }
    val cloudIds = remember(cloudCards) { cloudCards.map { it.id }.toSet() }

    val merged = remember(localHistory, cloudCards, cloudIds) {
        val localEntries = localHistory.map { MergedHistoryEntry.Local(it, inCloud = it.id in cloudIds) }
        val localIds = localHistory.map { it.id }.toSet()
        val remoteOnly = cloudCards.filterNot { it.id in localIds }.map { MergedHistoryEntry.CloudOnly(it) }
        (localEntries + remoteOnly).sortedByDescending { it.updatedAtMillis }
    }

    val filtered = remember(merged, query, filter) {
        val q = query.trim().lowercase()
        merged.filter { entry ->
            val matchesFilter = when (filter) {
                HistoryFilter.ALL -> true
                HistoryFilter.COMPLETED -> entry.status == MatchStatus.COMPLETED.name
                HistoryFilter.LIVE -> entry.status == MatchStatus.LIVE.name || entry.status == MatchStatus.INNINGS_BREAK.name
                HistoryFilter.TIED -> entry.resultText.contains("tie", ignoreCase = true)
            }
            val matchesQuery = q.isEmpty() ||
                entry.title.lowercase().contains(q) ||
                entry.teamAName.lowercase().contains(q) ||
                entry.teamBName.lowercase().contains(q) ||
                entry.venue.lowercase().contains(q) ||
                entry.resultText.lowercase().contains(q)
            matchesFilter && matchesQuery
        }
    }

    val completedCount = remember(merged) { merged.count { it.status == MatchStatus.COMPLETED.name } }
    val liveCount = remember(merged) { merged.count { it.status != MatchStatus.COMPLETED.name } }
    val cloudCount = remember(merged) { merged.count { it.inCloud } }

    AnimatedStadiumBackground(intensity = 0.85f) {
        Box(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .widthIn(max = 680.dp)
                    .align(Alignment.TopCenter)
            ) {
                // Top Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("history_back_button")) {
                        Icon(
                            Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back to Home",
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    AnimatedBoundaryLogo(size = 32.dp)
                    Spacer(modifier = Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isBn) "ম্যাচ হিস্ট্রি" else "Match History",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Black),
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (isOnlineSignedIn) {
                                "${userDisplayName.substringBefore(" ")} • ${merged.size} saved"
                            } else {
                                if (isBn) "ডিভাইসে সেভড • ${merged.size} ম্যাচ" else "Saved on device • ${merged.size} matches"
                            },
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(onClick = onSyncNow, modifier = Modifier.testTag("history_sync_button")) {
                        Icon(
                            imageVector = if (isOnlineSignedIn) Icons.Rounded.CloudSync else Icons.Rounded.CloudDone,
                            contentDescription = if (isOnlineSignedIn) "Sync history with account" else "Connect Google account",
                            tint = accents.buttonBg
                        )
                    }
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Account Sync Card
                    item {
                        ColorfulBannerCard(
                            gradient = if (isOnlineSignedIn) CricketPalettes.ocean(isDark) else CricketPalettes.gold(isDark),
                            cornerRadius = 20.dp,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(CircleShape)
                                            .background(Color.White.copy(alpha = 0.24f))
                                            .border(1.2.dp, Color.White.copy(alpha = 0.45f), CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = if (isOnlineSignedIn) Icons.Rounded.CloudDone else Icons.Rounded.PhoneAndroid,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(21.dp)
                                        )
                                    }
                                    Column {
                                        Text(
                                            text = if (isOnlineSignedIn) {
                                                if (isBn) "অ্যাকাউন্টে সংরক্ষিত" else "Account Cloud History"
                                            } else {
                                                if (isBn) "শুধু ডিভাইসে সেভ আছে" else "Device Auto-Save Only"
                                            },
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black),
                                            color = Color.White
                                        )
                                        Text(
                                            text = if (isOnlineSignedIn) {
                                                if (isSyncing) "Syncing matches to your Google ID..."
                                                else "Matches stay linked to ${userDisplayName.substringBefore(" ")}'s ID."
                                            } else {
                                                "Connect Google to back up match history inside your ID."
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = Color.White.copy(alpha = 0.9f)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                ColorfulActionButton(
                                    label = if (isOnlineSignedIn) "SYNC" else "SIGN IN",
                                    gradient = if (isOnlineSignedIn) CricketPalettes.royalBlue(isDark) else CricketPalettes.sunset(isDark),
                                    onClick = onSyncNow,
                                    height = 40.dp,
                                    tag = "history_account_sync_button"
                                )
                            }
                        }
                    }

                    // Mini Stats Row
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ColorfulStatBox(if (isBn) "মোট" else "Total", "${merged.size}", CricketPalettes.royalBlue(isDark), Modifier.weight(1f))
                            ColorfulStatBox(if (isBn) "সম্পন্ন" else "Done", "$completedCount", CricketPalettes.gold(isDark), Modifier.weight(1f))
                            ColorfulStatBox(if (isBn) "লাইভ" else "Live", "$liveCount", CricketPalettes.crimson(isDark), Modifier.weight(1f))
                            ColorfulStatBox(if (isBn) "ক্লাউড" else "Cloud", "$cloudCount", CricketPalettes.ocean(isDark), Modifier.weight(1f))
                        }
                    }

                    // Search Bar
                    item {
                        OutlinedTextField(
                            value = query,
                            onValueChange = { query = it },
                            placeholder = {
                                Text(if (isBn) "টিম, ভেন্যু বা ম্যাচ খুঁজুন..." else "Search team, venue or result...")
                            },
                            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = "Search matches") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("history_search_input")
                        )
                    }

                    // Filter Chips
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            HistoryFilter.entries.forEachIndexed { idx, item ->
                                ColorfulChoiceChip(
                                    label = if (isBn) item.labelBn else item.labelEn,
                                    selected = filter == item,
                                    gradient = CricketPalettes.cycle(idx, isDark),
                                    onClick = { filter = item },
                                    tag = "history_filter_${item.name.lowercase()}"
                                )
                            }
                        }
                    }

                    // Loading Cloud State
                    if (cloudState is UiState.Loading && isOnlineSignedIn && merged.isEmpty()) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = if (isDark) Color(0xFF0F2136) else Color.White,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 32.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    CricketLogoLoader(size = 54.dp, label = "Loading match history from your account...")
                                }
                            }
                        }
                    } else if (filtered.isEmpty()) {
                        item {
                            ColorfulBannerCard(
                                gradient = CricketPalettes.indigo(isDark),
                                cornerRadius = 22.dp,
                                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 26.dp)
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.History,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(42.dp)
                                    )
                                    Text(
                                        text = if (merged.isEmpty()) {
                                            if (isBn) "এখনো কোনো ম্যাচ সেভ হয়নি" else "No Saved Matches Yet"
                                        } else {
                                            if (isBn) "কোনো মিল পাওয়া যায়নি" else "No Matches Found"
                                        },
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                                        color = Color.White
                                    )
                                    Text(
                                        text = if (merged.isEmpty()) {
                                            "Finished and live matches automatically appear here and stay inside your account."
                                        } else {
                                            "Try clearing your search or choosing a different filter."
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.White.copy(alpha = 0.9f)
                                    )
                                    if (merged.isEmpty()) {
                                        ColorfulActionButton(
                                            label = "Start New Match",
                                            gradient = CricketPalettes.sunset(isDark),
                                            icon = Icons.Rounded.Add,
                                            onClick = onNewMatch,
                                            tag = "history_empty_new_match"
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        items(filtered, key = { "hist_${it.id}" }) { entry ->
                            HistoryMatchCard(
                                entry = entry,
                                isBn = isBn,
                                onClick = {
                                    when (entry) {
                                        is MergedHistoryEntry.Local -> onOpenLocalMatch(entry.match)
                                        is MergedHistoryEntry.CloudOnly -> onOpenCloudMatch(entry.card)
                                    }
                                },
                                onDelete = { pendingDelete = entry }
                            )
                        }
                    }

                    item { Spacer(modifier = Modifier.height(24.dp)) }
                }
            }

            if (isLoadingCloudMatch) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.55f))
                        .clickable(enabled = false) {},
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surface
                    ) {
                        CricketLogoLoader(
                            size = 64.dp,
                            label = if (isBn) "অ্যাকাউন্ট থেকে ম্যাচ লোড হচ্ছে..." else "Opening match from your ID...",
                            modifier = Modifier.padding(horizontal = 28.dp, vertical = 22.dp)
                        )
                    }
                }
            }
        }
    }

    val toDelete = pendingDelete
    if (toDelete != null) {
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text(if (isBn) "ম্যাচ মুছে ফেলবেন?" else "Delete Match?") },
            text = {
                Text(
                    "Remove \"${toDelete.title}\" from ${if (toDelete.inCloud) "your Google account and this device" else "this device"}?"
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        pendingDelete = null
                        onDeleteMatch(toDelete.id)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accents.wicketRed,
                        contentColor = Color.White
                    ),
                    modifier = Modifier.testTag("history_confirm_delete_button")
                ) {
                    Text(if (isBn) "মুছে ফেলুন" else "Delete", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Black))
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text(if (isBn) "বাতিল" else "Cancel")
                }
            }
        )
    }
}

@Composable
private fun HistoryStatPill(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val isDark = CricketTheme.accents.isDark
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (isDark) accent.copy(alpha = 0.14f) else Color.White,
        shadowElevation = if (isDark) 0.dp else 2.dp,
        modifier = modifier.border(1.2.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                color = accent,
                maxLines = 1
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun HistoryMatchCard(
    entry: MergedHistoryEntry,
    isBn: Boolean,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    val accents = CricketTheme.accents
    val isDark = accents.isDark
    val isCompleted = entry.status == MatchStatus.COMPLETED.name
    val isTied = entry.resultText.contains("tie", ignoreCase = true)

    val statusColor = when {
        isTied -> accents.noBallOrange
        isCompleted -> accents.fourBlue
        entry.status == MatchStatus.INNINGS_BREAK.name -> accents.gold
        else -> accents.wicketRed
    }
    val statusText = when {
        isTied -> "TIED"
        isCompleted -> "COMPLETED"
        entry.status == MatchStatus.INNINGS_BREAK.name -> "BREAK"
        else -> "LIVE"
    }

    val storageText = when {
        entry.inCloud && entry.onDevice -> "CLOUD + DEVICE"
        entry.inCloud -> "CLOUD ID"
        else -> "DEVICE"
    }
    val storageColor = if (entry.inCloud) accents.cyanGlow else accents.gold

    val dateLabel = remember(entry.updatedAtMillis) {
        if (entry.updatedAtMillis <= 0L) ""
        else SimpleDateFormat("dd MMM yyyy • hh:mm a", Locale.getDefault()).format(Date(entry.updatedAtMillis))
    }

    val statusGradient = when {
        isTied -> CricketPalettes.gold(isDark)
        isCompleted -> CricketPalettes.royalBlue(isDark)
        entry.status == MatchStatus.INNINGS_BREAK.name -> CricketPalettes.sunset(isDark)
        else -> CricketPalettes.crimson(isDark)
    }
    val storageGradient = if (entry.inCloud) CricketPalettes.ocean(isDark) else CricketPalettes.indigo(isDark)
    val cardShape = RoundedCornerShape(20.dp)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(if (isDark) Color(0xFF07111E) else statusColor.copy(alpha = 0.2f))
            .padding(bottom = 3.dp)
    ) {
        Surface(
            shape = cardShape,
            color = if (isDark) Color(0xFF0F2136) else Color.White,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.4.dp, statusColor.copy(alpha = if (isDark) 0.55f else 0.42f), cardShape)
                .clickable(onClick = onClick)
                .testTag("history_card_${entry.id}")
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        TeamMonogram(entry.teamAName, statusGradient, size = 40.dp)
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = entry.title,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = buildString {
                                    append("${entry.oversLimit} ov")
                                    if (entry.venue.isNotBlank()) append(" • ${entry.venue}")
                                    if (dateLabel.isNotBlank()) append(" • $dateLabel")
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    IconButton(onClick = onDelete, modifier = Modifier.testTag("history_delete_${entry.id}")) {
                        Icon(
                            Icons.Rounded.DeleteOutline,
                            contentDescription = "Delete match",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                if (entry.innings1Line.isNotBlank() || entry.innings2Line.isNotBlank()) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        if (entry.innings1Line.isNotBlank()) {
                            Text(
                                text = entry.innings1Line,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (entry.innings2Line.isNotBlank()) {
                            Text(
                                text = entry.innings2Line,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (isDark) accents.gold else accents.fourBlue,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = entry.resultText.ifBlank {
                            if (isCompleted) (if (isBn) "রেজাল্ট দেখতে ট্যাপ করুন" else "Tap to view result")
                            else (if (isBn) "স্কোরিং চালিয়ে যেতে ট্যাপ করুন" else "Tap to resume scoring")
                        },
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Black),
                        color = statusColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        ColorfulPillBadge(text = storageText, gradient = storageGradient)
                        ColorfulPillBadge(text = statusText, gradient = statusGradient)
                    }
                }
            }
        }
    }
}

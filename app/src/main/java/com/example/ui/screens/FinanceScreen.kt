package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.i18n.BoundaryI18n
import com.example.model.FinanceEntry
import com.example.model.FinanceType
import com.example.ui.components.AnimatedStadiumBackground
import com.example.ui.components.ColorfulActionButton
import com.example.ui.components.ColorfulBannerCard
import com.example.ui.components.ColorfulChoiceChip
import com.example.ui.components.ColorfulPillBadge
import com.example.ui.components.CricketPalettes
import com.example.ui.theme.CricketTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val FinanceCategories = listOf(
    "Entry Fee",
    "Sponsorship",
    "Prize Money",
    "Umpire Fee",
    "Ground Rent",
    "Equipment",
    "Other"
)

@Composable
fun FinanceScreen(
    entries: List<FinanceEntry>,
    onBack: () -> Unit,
    onAddEntry: (FinanceEntry) -> Unit,
    onTogglePaid: (String) -> Unit,
    onDeleteEntry: (String) -> Unit
) {
    BackHandler { onBack() }
    val accents = CricketTheme.accents
    val copy = BoundaryI18n.copy

    var filterType by remember { mutableStateOf<FinanceType?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }

    val totalIncome = remember(entries) { entries.filter { it.type == FinanceType.INCOME }.sumOf { it.amountBdt } }
    val totalExpense = remember(entries) { entries.filter { it.type == FinanceType.EXPENSE }.sumOf { it.amountBdt } }
    val pendingDues = remember(entries) { entries.filter { !it.isPaid }.sumOf { it.amountBdt } }
    val netBalance = totalIncome - totalExpense
    val ratioBase = (totalIncome + totalExpense).coerceAtLeast(1.0)
    val incomeFraction by animateFloatAsState(
        targetValue = (totalIncome / ratioBase).toFloat().coerceIn(0f, 1f),
        animationSpec = tween(700),
        label = "income_ratio"
    )

    val filtered = remember(entries, filterType) {
        if (filterType == null) entries else entries.filter { it.type == filterType }
    }

    AnimatedStadiumBackground(intensity = 0.85f) {
        Box(modifier = Modifier.fillMaxSize()) {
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
                    IconButton(onClick = onBack, modifier = Modifier.testTag("finance_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(copy.finance, style = MaterialTheme.typography.headlineMedium)
                        Text(
                            "Tournament ledger • Entry fees, sponsors & prizes",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Net Balance Summary Card
                    item {
                        val isDark = accents.isDark
                        val balanceGradient = if (netBalance >= 0) CricketPalettes.emerald(isDark) else CricketPalettes.crimson(isDark)
                        ColorfulBannerCard(
                            gradient = balanceGradient,
                            cornerRadius = 24.dp,
                            contentPadding = PaddingValues(18.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(
                                            copy.balance.uppercase(),
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black, letterSpacing = 1.sp),
                                            color = Color.White.copy(alpha = 0.85f)
                                        )
                                        Text(
                                            text = "${if (netBalance < 0) "-" else ""}৳${kotlin.math.abs(netBalance).toInt()}",
                                            style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Black),
                                            color = Color.White
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(50.dp)
                                            .clip(RoundedCornerShape(15.dp))
                                            .background(Color.White.copy(alpha = 0.22f))
                                            .border(1.2.dp, Color.White.copy(alpha = 0.45f), RoundedCornerShape(15.dp)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Rounded.AccountBalanceWallet, "Net balance", tint = Color.White, modifier = Modifier.size(26.dp))
                                    }
                                }

                                // Animated Income vs Expense Bar
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(12.dp)
                                        .clip(CircleShape)
                                        .background(Color.Black.copy(alpha = 0.28f))
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(if (totalIncome + totalExpense == 0.0) 0.5f else incomeFraction)
                                            .fillMaxHeight()
                                            .clip(CircleShape)
                                            .background(Brush.horizontalGradient(listOf(Color.White, Color(0xFFA7F3D0))))
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    FinanceMiniStat(copy.income, "৳${totalIncome.toInt()}", Color(0xFFD1FAE5), Icons.Rounded.ArrowDownward)
                                    FinanceMiniStat(copy.expense, "৳${totalExpense.toInt()}", Color(0xFFFFE4E6), Icons.Rounded.ArrowUpward)
                                    FinanceMiniStat("Pending", "৳${pendingDues.toInt()}", Color(0xFFFEF3C7), Icons.Rounded.Schedule)
                                }
                            }
                        }
                    }

                    // Filter Chips
                    item {
                        val isDark = accents.isDark
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ColorfulChoiceChip(
                                label = "All (${entries.size})",
                                selected = filterType == null,
                                gradient = CricketPalettes.royalBlue(isDark),
                                onClick = { filterType = null },
                                tag = "finance_filter_all"
                            )
                            ColorfulChoiceChip(
                                label = copy.income,
                                selected = filterType == FinanceType.INCOME,
                                gradient = CricketPalettes.emerald(isDark),
                                onClick = { filterType = FinanceType.INCOME },
                                icon = Icons.Rounded.ArrowDownward,
                                tag = "finance_filter_income"
                            )
                            ColorfulChoiceChip(
                                label = copy.expense,
                                selected = filterType == FinanceType.EXPENSE,
                                gradient = CricketPalettes.crimson(isDark),
                                onClick = { filterType = FinanceType.EXPENSE },
                                icon = Icons.Rounded.ArrowUpward,
                                tag = "finance_filter_expense"
                            )
                        }
                    }

                    if (filtered.isEmpty()) {
                        item {
                            val isDark = accents.isDark
                            ColorfulBannerCard(
                                gradient = CricketPalettes.ocean(isDark),
                                cornerRadius = 20.dp
                            ) {
                                Text(
                                    "No finance entries yet. Tap + Add Entry to track team fees, sponsorships, prizes, umpire fees, or ground rent.",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White
                                )
                            }
                        }
                    } else {
                        items(filtered, key = { it.id }) { entry ->
                            FinanceEntryCard(
                                entry = entry,
                                onTogglePaid = { onTogglePaid(entry.id) },
                                onDelete = { onDeleteEntry(entry.id) }
                            )
                        }
                    }
                }
            }

            FloatingActionButton(
                onClick = { showAddDialog = true },
                containerColor = accents.buttonBg,
                contentColor = accents.onButton,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(18.dp)
                    .testTag("finance_add_fab")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Add finance entry")
            }
        }
    }

    if (showAddDialog) {
        AddFinanceDialog(
            onDismiss = { showAddDialog = false },
            onSave = {
                onAddEntry(it)
                showAddDialog = false
            }
        )
    }
}

@Composable
private fun FinanceMiniStat(
    label: String,
    value: String,
    color: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Icon(icon, null, tint = color, modifier = Modifier.size(13.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.72f))
        }
        Text(value, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold), color = color)
    }
}

@Composable
private fun FinanceEntryCard(
    entry: FinanceEntry,
    onTogglePaid: () -> Unit,
    onDelete: () -> Unit
) {
    val accents = CricketTheme.accents
    val isDark = accents.isDark
    val isIncome = entry.type == FinanceType.INCOME
    val gradient = if (isIncome) CricketPalettes.emerald(isDark) else CricketPalettes.crimson(isDark)
    val accent = gradient.first()
    val shape = RoundedCornerShape(18.dp)
    val dateLabel = remember(entry.timestampMillis) {
        SimpleDateFormat("dd MMM", Locale.getDefault()).format(Date(entry.timestampMillis))
    }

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
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(13.dp))
                            .background(Brush.linearGradient(gradient))
                            .border(1.dp, Color.White.copy(alpha = 0.45f), RoundedCornerShape(13.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            if (isIncome) Icons.Rounded.ArrowDownward else Icons.Rounded.ArrowUpward,
                            contentDescription = entry.type.label,
                            tint = Color.White,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            entry.title,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            "${entry.category} • $dateLabel${if (entry.note.isNotBlank()) " • ${entry.note}" else ""}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "${if (isIncome) "+" else "-"}৳${entry.amountBdt.toInt()}",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black, fontSize = 15.sp),
                        color = if (isDark) accent else gradient.last()
                    )
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        ColorfulPillBadge(
                            text = if (entry.isPaid) "PAID" else "DUE",
                            gradient = if (entry.isPaid) CricketPalettes.emerald(isDark) else CricketPalettes.gold(isDark),
                            icon = if (entry.isPaid) Icons.Rounded.CheckCircle else Icons.Rounded.Schedule,
                            modifier = Modifier
                                .clickable(onClick = onTogglePaid)
                                .testTag("finance_paid_toggle_${entry.id}")
                        )
                        IconButton(onClick = onDelete) {
                            Icon(
                                Icons.Rounded.DeleteOutline,
                                contentDescription = "Delete entry",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddFinanceDialog(
    onDismiss: () -> Unit,
    onSave: (FinanceEntry) -> Unit
) {
    val accents = CricketTheme.accents
    var title by remember { mutableStateOf("") }
    var amountText by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var type by remember { mutableStateOf(FinanceType.INCOME) }
    var category by remember { mutableStateOf("Entry Fee") }
    var isPaid by remember { mutableStateOf(true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Finance Entry", style = MaterialTheme.typography.headlineSmall) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ColorfulChoiceChip(
                        label = "Income (+)",
                        selected = type == FinanceType.INCOME,
                        gradient = CricketPalettes.emerald(accents.isDark),
                        onClick = { type = FinanceType.INCOME },
                        modifier = Modifier.weight(1f)
                    )
                    ColorfulChoiceChip(
                        label = "Expense (-)",
                        selected = type == FinanceType.EXPENSE,
                        gradient = CricketPalettes.crimson(accents.isDark),
                        onClick = { type = FinanceType.EXPENSE },
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Title (e.g. Tigers Entry Fee)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("finance_title_input")
                )
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                    label = { Text("Amount (৳ BDT)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("finance_amount_input")
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    FinanceCategories.forEachIndexed { idx, cat ->
                        ColorfulChoiceChip(
                            label = cat,
                            selected = category == cat,
                            gradient = CricketPalettes.cycle(idx, accents.isDark),
                            onClick = { category = cat }
                        )
                    }
                }
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Note (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(if (isPaid) "Marked as Paid" else "Pending / Due", style = MaterialTheme.typography.bodyMedium)
                    Switch(
                        checked = isPaid,
                        onCheckedChange = { isPaid = it },
                        colors = SwitchDefaults.colors(checkedTrackColor = accents.emerald)
                    )
                }
            }
        },
        confirmButton = {
            val amount = amountText.toDoubleOrNull() ?: 0.0
            Button(
                onClick = {
                    onSave(
                        FinanceEntry(
                            title = title.trim(),
                            category = category,
                            type = type,
                            amountBdt = amount,
                            isPaid = isPaid,
                            note = note.trim()
                        )
                    )
                },
                enabled = title.isNotBlank() && amount > 0.0,
                colors = ButtonDefaults.buttonColors(containerColor = accents.buttonBg, contentColor = accents.onButton),
                modifier = Modifier.testTag("finance_save_button")
            ) {
                Text("Save Entry")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

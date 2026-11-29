package com.example.ui.screens

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.core.TroveNotificationHelper
import com.example.data.domain.FinancialEngine
import com.example.data.model.CoreCategory
import com.example.data.model.LifeCalendarEvent
import com.example.ui.components.ElectricLemonButton
import com.example.ui.components.PorcelainCard
import com.example.ui.components.StatusPill
import com.example.ui.components.openExternalCalendarInsert
import com.example.ui.components.openGoogleMapsSearch
import com.example.ui.theme.DeepPlum
import com.example.ui.theme.ElectricLemonSoft
import com.example.ui.theme.HeatherSoft
import com.example.ui.theme.MutedPlum
import com.example.ui.theme.PorcelainBeige
import com.example.ui.theme.PorcelainCard
import com.example.ui.theme.RoyalAmethyst
import com.example.ui.theme.SageSoft
import com.example.ui.theme.SageSuccess
import com.example.ui.theme.SandBorder
import com.example.ui.theme.TerracottaAlert
import com.example.ui.theme.TerracottaSoft
import com.example.ui.viewmodel.TroveDashboardState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LifeCalendarScreen(
    state: TroveDashboardState,
    onBack: () -> Unit,
    onAddEvent: (LifeCalendarEvent) -> Unit,
    onToggleCompleted: (String, Boolean) -> Unit,
    onDeleteEvent: (String) -> Unit
) {
    val context = LocalContext.current
    val currency = state.profile.currency
    var showAddDialog by remember { mutableStateOf(false) }

    BackHandler(onBack = onBack)

    val upcoming = remember(state.calendarEvents) { state.calendarEvents.filter { !it.completed } }
    val completed = remember(state.calendarEvents) { state.calendarEvents.filter { it.completed } }
    val upcomingBudgetTotal = remember(upcoming) { upcoming.sumOf { it.estimatedCost } }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(PorcelainBeige),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("calendar_back_button")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = DeepPlum)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Personal Life Calendar",
                        style = MaterialTheme.typography.headlineMedium,
                        color = DeepPlum,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Budget-aware plans with conflict & reminder checks",
                        style = MaterialTheme.typography.bodySmall,
                        color = MutedPlum
                    )
                }
            }
        }

        // Overview & Budget Fit Summary Card
        item {
            val fitsBudget = upcomingBudgetTotal <= state.safeToSpend.safeToSpend
            PorcelainCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Scheduled Plans Total", style = MaterialTheme.typography.labelMedium, color = MutedPlum)
                        Text(
                            text = FinancialEngine.formatCurrency(upcomingBudgetTotal, currency),
                            style = MaterialTheme.typography.headlineMedium,
                            color = DeepPlum,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    StatusPill(
                        text = if (fitsBudget) "Within Safe-to-Spend" else "Exceeds Safe-to-Spend",
                        backgroundColor = if (fitsBudget) SageSoft else TerracottaSoft,
                        contentColor = if (fitsBudget) SageSuccess else TerracottaAlert
                    )
                }
                Spacer(Modifier.height(8.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    StatusPill(
                        text = "${upcoming.size} upcoming",
                        backgroundColor = HeatherSoft,
                        contentColor = RoyalAmethyst
                    )
                    StatusPill(
                        text = "${completed.size} completed",
                        backgroundColor = PorcelainCard,
                        contentColor = MutedPlum
                    )
                    if (state.calendarConflictIds.isNotEmpty()) {
                        StatusPill(
                            text = "${state.calendarConflictIds.size} conflict(s)",
                            backgroundColor = TerracottaSoft,
                            contentColor = TerracottaAlert
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                ElectricLemonButton(
                    text = "Add New Plan",
                    icon = Icons.Filled.Add,
                    onClick = { showAddDialog = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("calendar_add_plan_button")
                )
            }
        }

        // Upcoming Events List
        item {
            Text(
                text = "Upcoming Plans (${upcoming.size})",
                style = MaterialTheme.typography.titleLarge,
                color = DeepPlum
            )
        }

        if (upcoming.isEmpty()) {
            item {
                PorcelainCard(modifier = Modifier.fillMaxWidth(), onClick = { showAddDialog = true }) {
                    Text("No upcoming plans yet.", style = MaterialTheme.typography.titleSmall, color = DeepPlum)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Schedule trips, movie nights, recipes, or street food trails to see automatic time-conflict and Safe-to-Spend checks.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MutedPlum
                    )
                }
            }
        } else {
            items(upcoming, key = { it.id }) { evt ->
                CalendarEventCard(
                    event = evt,
                    hasConflict = evt.id in state.calendarConflictIds,
                    currency = currency,
                    notificationsEnabled = state.profile.notificationsEnabled,
                    onToggleCompleted = { onToggleCompleted(evt.id, it) },
                    onDelete = { onDeleteEvent(evt.id) },
                    onSendReminder = {
                        val sent = TroveNotificationHelper.postNotification(
                            context = context,
                            notificationId = evt.id.hashCode(),
                            title = "Upcoming Plan: ${evt.title}",
                            body = "${evt.dateIso} ${evt.timeSlot}${if (evt.locationName.isNotBlank()) " · ${evt.locationName}" else ""} (Est. ${FinancialEngine.formatCurrency(evt.estimatedCost, currency)})"
                        )
                        if (sent) {
                            Toast.makeText(context, "Reminder notification sent.", Toast.LENGTH_SHORT).show()
                        } else {
                            Toast.makeText(context, "Enable Notifications in Profile to receive local alerts.", Toast.LENGTH_SHORT).show()
                        }
                    }
                )
            }
        }

        // Completed Events Section
        if (completed.isNotEmpty()) {
            item {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Completed (${completed.size})",
                    style = MaterialTheme.typography.titleLarge,
                    color = MutedPlum
                )
            }
            items(completed, key = { it.id }) { evt ->
                CalendarEventCard(
                    event = evt,
                    hasConflict = false,
                    currency = currency,
                    notificationsEnabled = state.profile.notificationsEnabled,
                    onToggleCompleted = { onToggleCompleted(evt.id, it) },
                    onDelete = { onDeleteEvent(evt.id) },
                    onSendReminder = {}
                )
            }
        }

        item { Spacer(Modifier.height(20.dp)) }
    }

    if (showAddDialog) {
        AddCalendarPlanDialog(
            currency = currency,
            onDismiss = { showAddDialog = false },
            onSave = { newEvent ->
                onAddEvent(newEvent)
                showAddDialog = false
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CalendarEventCard(
    event: LifeCalendarEvent,
    hasConflict: Boolean,
    currency: String,
    notificationsEnabled: Boolean,
    onToggleCompleted: (Boolean) -> Unit,
    onDelete: () -> Unit,
    onSendReminder: () -> Unit
) {
    val context = LocalContext.current
    Surface(
        color = PorcelainCard,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(if (hasConflict) 1.5.dp else 1.dp, if (hasConflict) TerracottaAlert else SandBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                Checkbox(
                    checked = event.completed,
                    onCheckedChange = onToggleCompleted,
                    colors = CheckboxDefaults.colors(checkedColor = RoyalAmethyst)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = event.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = DeepPlum,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = onDelete, modifier = Modifier.size(32.dp)) {
                            Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete plan", tint = TerracottaAlert, modifier = Modifier.size(18.dp))
                        }
                    }
                    Text(
                        text = buildString {
                            append(event.dateIso)
                            if (event.timeSlot.isNotBlank()) append(" · ${event.timeSlot}")
                            if (event.locationName.isNotBlank()) append(" · ${event.locationName}")
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MutedPlum
                    )
                    Spacer(Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        StatusPill(
                            text = CoreCategory.fromKey(event.category).displayName,
                            backgroundColor = HeatherSoft,
                            contentColor = RoyalAmethyst
                        )
                        if (event.estimatedCost > 0) {
                            StatusPill(
                                text = "Est. ${FinancialEngine.formatCurrency(event.estimatedCost, currency)}",
                                backgroundColor = ElectricLemonSoft,
                                contentColor = DeepPlum
                            )
                        }
                        if (hasConflict) {
                            StatusPill(
                                text = "Time Conflict",
                                backgroundColor = TerracottaSoft,
                                contentColor = TerracottaAlert
                            )
                        }
                    }
                    if (event.notes.isNotBlank()) {
                        Spacer(Modifier.height(6.dp))
                        Text(event.notes, style = MaterialTheme.typography.bodySmall, color = MutedPlum)
                    }
                    if (!event.completed) {
                        Spacer(Modifier.height(10.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    openExternalCalendarInsert(
                                        context = context,
                                        title = event.title,
                                        dateIso = event.dateIso,
                                        location = event.locationName,
                                        notes = event.notes
                                    )
                                },
                                shape = RoundedCornerShape(50),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                            ) {
                                Icon(Icons.Filled.CalendarMonth, contentDescription = null, modifier = Modifier.size(15.dp), tint = RoyalAmethyst)
                                Spacer(Modifier.width(4.dp))
                                Text("Export Calendar", color = RoyalAmethyst, style = MaterialTheme.typography.labelSmall)
                            }
                            if (event.locationName.isNotBlank()) {
                                OutlinedButton(
                                    onClick = { openGoogleMapsSearch(context, event.locationName) },
                                    shape = RoundedCornerShape(50),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                                ) {
                                    Icon(Icons.Filled.Map, contentDescription = null, modifier = Modifier.size(15.dp), tint = DeepPlum)
                                    Spacer(Modifier.width(4.dp))
                                    Text("Maps", color = DeepPlum, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                            if (notificationsEnabled) {
                                OutlinedButton(
                                    onClick = onSendReminder,
                                    shape = RoundedCornerShape(50),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                                ) {
                                    Icon(Icons.Filled.NotificationsActive, contentDescription = null, modifier = Modifier.size(15.dp), tint = RoyalAmethyst)
                                    Spacer(Modifier.width(4.dp))
                                    Text("Remind", color = RoyalAmethyst, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }
            }
            if (hasConflict) {
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.WarningAmber, contentDescription = null, tint = TerracottaAlert, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "Overlaps with another plan on ${event.dateIso} at ${event.timeSlot}.",
                        style = MaterialTheme.typography.labelSmall,
                        color = TerracottaAlert
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddCalendarPlanDialog(
    currency: String,
    onDismiss: () -> Unit,
    onSave: (LifeCalendarEvent) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(CoreCategory.TRAVEL) }
    var dateIso by remember { mutableStateOf(FinancialEngine.todayIso()) }
    var timeSlot by remember { mutableStateOf("19:00") }
    var location by remember { mutableStateOf("") }
    var estCost by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New Life Calendar Plan", color = DeepPlum) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Activity / Plan Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Category", style = MaterialTheme.typography.labelMedium, color = DeepPlum)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    CoreCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat.displayName) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = RoyalAmethyst,
                                selectedLabelColor = Color.White
                            )
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(
                        value = dateIso,
                        onValueChange = { dateIso = it },
                        label = { Text("Date (YYYY-MM-DD)") },
                        singleLine = true,
                        modifier = Modifier.weight(1.2f)
                    )
                    OutlinedTextField(
                        value = timeSlot,
                        onValueChange = { timeSlot = it },
                        label = { Text("Time") },
                        singleLine = true,
                        modifier = Modifier.weight(0.8f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(
                        value = location,
                        onValueChange = { location = it },
                        label = { Text("Location") },
                        singleLine = true,
                        modifier = Modifier.weight(1.2f)
                    )
                    OutlinedTextField(
                        value = estCost,
                        onValueChange = { estCost = it.filter { c -> c.isDigit() || c == '.' } },
                        label = { Text("Cost ($currency)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(0.8f)
                    )
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.isNotBlank()) {
                        onSave(
                            LifeCalendarEvent(
                                title = title.trim(),
                                category = selectedCategory.key,
                                dateIso = dateIso.trim().ifBlank { FinancialEngine.todayIso() },
                                timeSlot = timeSlot.trim(),
                                locationName = location.trim(),
                                estimatedCost = estCost.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0,
                                notes = notes.trim()
                            )
                        )
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = RoyalAmethyst)
            ) { Text("Save Plan") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

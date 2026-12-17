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
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.core.TroveNotificationHelper
import com.example.data.domain.FinancialEngine
import com.example.data.model.ActionablePlanResult
import com.example.data.model.ActionablePlanType
import com.example.data.model.CoreCategory
import com.example.data.model.ExpenseRecord
import com.example.data.model.LifeCalendarEvent
import com.example.ui.components.ElectricLemonButton
import com.example.ui.components.PorcelainCard
import com.example.ui.components.StatusPill
import com.example.ui.components.openExternalCalendarInsert
import com.example.ui.components.openGoogleMapsSearch
import com.example.ui.theme.LocalTroveColors
import com.example.ui.viewmodel.AiTaskState
import com.example.ui.viewmodel.TroveDashboardState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LifeCalendarScreen(
    state: TroveDashboardState,
    planBuilderState: AiTaskState<ActionablePlanResult>,
    onBack: () -> Unit,
    onGeneratePlan: (ActionablePlanType, String) -> Unit,
    onClearGeneratedPlan: () -> Unit,
    onAddEvent: (LifeCalendarEvent) -> Unit,
    onAddPlannedExpense: (ExpenseRecord) -> Unit,
    onToggleCompleted: (String, Boolean) -> Unit,
    onDeleteEvent: (String) -> Unit
) {
    val context = LocalContext.current
    val tc = LocalTroveColors.current
    val currency = state.profile.currency
    var showAddDialog by remember { mutableStateOf(false) }
    var selectedPlanType by remember { mutableStateOf(ActionablePlanType.TRIP) }
    var planGoalInput by remember { mutableStateOf("") }

    BackHandler(onBack = onBack)

    val upcoming = remember(state.calendarEvents) { state.calendarEvents.filter { !it.completed } }
    val completed = remember(state.calendarEvents) { state.calendarEvents.filter { it.completed } }
    val upcomingBudgetTotal = remember(upcoming) { upcoming.sumOf { it.estimatedCost } }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(tc.canvas),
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
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = tc.inkPrimary)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Plans & Life Calendar",
                        style = MaterialTheme.typography.headlineMedium,
                        color = tc.inkPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "AI plan studio + budget-aware schedule & conflict checks",
                        style = MaterialTheme.typography.bodySmall,
                        color = tc.inkMuted
                    )
                }
            }
        }

        // AI Actionable Plan Studio (Trips, Shopping Lists, Meals, Routines, Budgets)
        item {
            PorcelainCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = null,
                            tint = tc.accentPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "AI Plan Studio",
                            style = MaterialTheme.typography.titleLarge,
                            color = tc.inkPrimary
                        )
                    }
                    if (planBuilderState is AiTaskState.Success || planBuilderState is AiTaskState.Error) {
                        TextButton(onClick = onClearGeneratedPlan) {
                            Text("Clear", color = tc.accentPrimary)
                        }
                    }
                }
                Text(
                    text = "Turn your saved ideas and ${FinancialEngine.formatCurrency(state.safeToSpend.safeToSpend, currency)} Safe-to-Spend into an actionable checklist.",
                    style = MaterialTheme.typography.bodySmall,
                    color = tc.inkMuted
                )
                Spacer(Modifier.height(10.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    ActionablePlanType.entries.forEach { type ->
                        FilterChip(
                            selected = selectedPlanType == type,
                            onClick = { selectedPlanType = type },
                            label = { Text(type.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = tc.accentPrimary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                                containerColor = tc.card,
                                labelColor = tc.inkPrimary
                            ),
                            modifier = Modifier.testTag("plan_type_${type.key.lowercase()}")
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = planGoalInput,
                    onValueChange = { planGoalInput = it },
                    label = { Text("Goal or preferences (optional)") },
                    placeholder = { Text(selectedPlanType.promptHint) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("plan_goal_input")
                )
                Spacer(Modifier.height(10.dp))
                ElectricLemonButton(
                    text = if (planBuilderState is AiTaskState.Loading) "Building ${selectedPlanType.label}..." else "Generate ${selectedPlanType.label} with Gemini",
                    icon = Icons.Filled.AutoAwesome,
                    enabled = planBuilderState !is AiTaskState.Loading,
                    onClick = { onGeneratePlan(selectedPlanType, planGoalInput) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("generate_plan_button")
                )

                when (planBuilderState) {
                    is AiTaskState.Idle -> Unit

                    is AiTaskState.Loading -> {
                        Spacer(Modifier.height(12.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(
                                color = tc.accentPrimary,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = "Synthesizing your saved collections & budget...",
                                style = MaterialTheme.typography.bodySmall,
                                color = tc.inkMuted
                            )
                        }
                    }

                    is AiTaskState.Error -> {
                        Spacer(Modifier.height(10.dp))
                        Surface(
                            color = tc.alertSoft,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = planBuilderState.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = tc.alert,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }

                    is AiTaskState.Success -> {
                        val plan = planBuilderState.data
                        val resolvedType = ActionablePlanType.entries.firstOrNull { it.key == plan.planType }
                            ?: selectedPlanType
                        Spacer(Modifier.height(14.dp))
                        Surface(
                            color = tc.card,
                            shape = RoundedCornerShape(18.dp),
                            border = BorderStroke(1.dp, tc.border),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = plan.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = tc.inkPrimary,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (plan.estimatedCost > 0) {
                                        Spacer(Modifier.width(8.dp))
                                        StatusPill(
                                            text = "Est. ${FinancialEngine.formatCurrency(plan.estimatedCost, currency)}",
                                            backgroundColor = tc.lemonSoft,
                                            contentColor = if (tc.isDark) tc.lemon else tc.lemonInk
                                        )
                                    }
                                }
                                if (plan.summary.isNotBlank()) {
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        text = plan.summary,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = tc.inkMuted
                                    )
                                }
                                if (plan.checklistSteps.isNotEmpty()) {
                                    Spacer(Modifier.height(10.dp))
                                    Text(
                                        text = "Actionable Steps",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = tc.accentPrimary,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    plan.checklistSteps.forEachIndexed { idx, step ->
                                        Row(
                                            verticalAlignment = Alignment.Top,
                                            modifier = Modifier.padding(vertical = 2.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.CheckCircle,
                                                contentDescription = null,
                                                tint = tc.success,
                                                modifier = Modifier
                                                    .padding(top = 2.dp)
                                                    .size(14.dp)
                                            )
                                            Spacer(Modifier.width(6.dp))
                                            Text(
                                                text = "${idx + 1}. $step",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = tc.inkPrimary
                                            )
                                        }
                                    }
                                }
                                if (plan.budgetNote.isNotBlank()) {
                                    Spacer(Modifier.height(8.dp))
                                    Surface(
                                        color = tc.accentSoft,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = plan.budgetNote,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = tc.inkPrimary,
                                            modifier = Modifier.padding(10.dp)
                                        )
                                    }
                                }
                                Spacer(Modifier.height(12.dp))
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Button(
                                        onClick = {
                                            val compactNotes = plan.checklistSteps
                                                .take(3)
                                                .joinToString(" • ")
                                                .take(280)
                                            onAddEvent(
                                                LifeCalendarEvent(
                                                    title = plan.title,
                                                    category = resolvedType.coreCategory.key,
                                                    dateIso = plan.suggestedDateIso.ifBlank { FinancialEngine.todayIso() },
                                                    timeSlot = "10:00",
                                                    locationName = plan.locationName,
                                                    estimatedCost = plan.estimatedCost,
                                                    notes = compactNotes.ifBlank { plan.summary.take(280) }
                                                )
                                            )
                                        },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = tc.accentPrimary,
                                            contentColor = MaterialTheme.colorScheme.onPrimary
                                        ),
                                        shape = RoundedCornerShape(50),
                                        modifier = Modifier.testTag("save_generated_plan_calendar")
                                    ) {
                                        Icon(Icons.Filled.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Save to Calendar")
                                    }
                                    if (plan.estimatedCost > 0) {
                                        OutlinedButton(
                                            onClick = {
                                                onAddPlannedExpense(
                                                    ExpenseRecord(
                                                        title = plan.title,
                                                        category = resolvedType.coreCategory.expenseCategory,
                                                        originalAmount = plan.estimatedCost,
                                                        discountAmount = 0.0,
                                                        finalAmount = plan.estimatedCost,
                                                        planned = true,
                                                        note = "Generated via Saveyo AI Plan Studio"
                                                    )
                                                )
                                            },
                                            shape = RoundedCornerShape(50),
                                            border = BorderStroke(1.dp, tc.accentPrimary),
                                            modifier = Modifier.testTag("save_generated_plan_expense")
                                        ) {
                                            Icon(Icons.Filled.AccountBalanceWallet, contentDescription = null, tint = tc.accentPrimary, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Log Planned Expense", color = tc.accentPrimary)
                                        }
                                    }
                                }
                            }
                        }
                    }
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
                        Text("Scheduled Plans Total", style = MaterialTheme.typography.labelMedium, color = tc.inkMuted)
                        Text(
                            text = FinancialEngine.formatCurrency(upcomingBudgetTotal, currency),
                            style = MaterialTheme.typography.headlineMedium,
                            color = tc.inkPrimary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    StatusPill(
                        text = if (fitsBudget) "Within Safe-to-Spend" else "Exceeds Safe-to-Spend",
                        backgroundColor = if (fitsBudget) tc.successSoft else tc.alertSoft,
                        contentColor = if (fitsBudget) tc.success else tc.alert
                    )
                }
                Spacer(Modifier.height(8.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    StatusPill(
                        text = "${upcoming.size} upcoming",
                        backgroundColor = tc.accentSoft,
                        contentColor = tc.accentPrimary
                    )
                    StatusPill(
                        text = "${completed.size} completed",
                        backgroundColor = tc.card,
                        contentColor = tc.inkMuted
                    )
                    if (state.calendarConflictIds.isNotEmpty()) {
                        StatusPill(
                            text = "${state.calendarConflictIds.size} conflict(s)",
                            backgroundColor = tc.alertSoft,
                            contentColor = tc.alert
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                OutlinedButton(
                    onClick = { showAddDialog = true },
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.dp, tc.accentPrimary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("calendar_add_plan_button")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, tint = tc.accentPrimary, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Add Manual Plan", color = tc.accentPrimary, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        // Upcoming Events List
        item {
            Text(
                text = "Upcoming Plans (${upcoming.size})",
                style = MaterialTheme.typography.titleLarge,
                color = tc.inkPrimary
            )
        }

        if (upcoming.isEmpty()) {
            item {
                PorcelainCard(modifier = Modifier.fillMaxWidth(), onClick = { showAddDialog = true }) {
                    Text("No upcoming plans yet.", style = MaterialTheme.typography.titleSmall, color = tc.inkPrimary)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Generate a plan above or schedule trips, meals, shopping, or routines to see automatic time-conflict and Safe-to-Spend checks.",
                        style = MaterialTheme.typography.bodySmall,
                        color = tc.inkMuted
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
                    color = tc.inkMuted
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
    val tc = LocalTroveColors.current
    Surface(
        color = tc.card,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(if (hasConflict) 1.5.dp else 1.dp, if (hasConflict) tc.alert else tc.border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                Checkbox(
                    checked = event.completed,
                    onCheckedChange = onToggleCompleted,
                    colors = CheckboxDefaults.colors(checkedColor = tc.accentPrimary)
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
                            color = tc.inkPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = onDelete, modifier = Modifier.size(32.dp)) {
                            Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete plan", tint = tc.alert, modifier = Modifier.size(18.dp))
                        }
                    }
                    Text(
                        text = buildString {
                            append(event.dateIso)
                            if (event.timeSlot.isNotBlank()) append(" · ${event.timeSlot}")
                            if (event.locationName.isNotBlank()) append(" · ${event.locationName}")
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = tc.inkMuted
                    )
                    Spacer(Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        StatusPill(
                            text = CoreCategory.fromKey(event.category).displayName,
                            backgroundColor = tc.accentSoft,
                            contentColor = tc.accentPrimary
                        )
                        if (event.estimatedCost > 0) {
                            StatusPill(
                                text = "Est. ${FinancialEngine.formatCurrency(event.estimatedCost, currency)}",
                                backgroundColor = tc.lemonSoft,
                                contentColor = if (tc.isDark) tc.lemon else tc.lemonInk
                            )
                        }
                        if (hasConflict) {
                            StatusPill(
                                text = "Time Conflict",
                                backgroundColor = tc.alertSoft,
                                contentColor = tc.alert
                            )
                        }
                    }
                    if (event.notes.isNotBlank()) {
                        Spacer(Modifier.height(6.dp))
                        Text(event.notes, style = MaterialTheme.typography.bodySmall, color = tc.inkMuted)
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
                                Icon(Icons.Filled.CalendarMonth, contentDescription = null, modifier = Modifier.size(15.dp), tint = tc.accentPrimary)
                                Spacer(Modifier.width(4.dp))
                                Text("Export Calendar", color = tc.accentPrimary, style = MaterialTheme.typography.labelSmall)
                            }
                            if (event.locationName.isNotBlank()) {
                                OutlinedButton(
                                    onClick = { openGoogleMapsSearch(context, event.locationName) },
                                    shape = RoundedCornerShape(50),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                                ) {
                                    Icon(Icons.Filled.Map, contentDescription = null, modifier = Modifier.size(15.dp), tint = tc.inkPrimary)
                                    Spacer(Modifier.width(4.dp))
                                    Text("Maps", color = tc.inkPrimary, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                            if (notificationsEnabled) {
                                OutlinedButton(
                                    onClick = onSendReminder,
                                    shape = RoundedCornerShape(50),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                                ) {
                                    Icon(Icons.Filled.NotificationsActive, contentDescription = null, modifier = Modifier.size(15.dp), tint = tc.accentPrimary)
                                    Spacer(Modifier.width(4.dp))
                                    Text("Remind", color = tc.accentPrimary, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }
            }
            if (hasConflict) {
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.WarningAmber, contentDescription = null, tint = tc.alert, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "Overlaps with another plan on ${event.dateIso} at ${event.timeSlot}.",
                        style = MaterialTheme.typography.labelSmall,
                        color = tc.alert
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
    val tc = LocalTroveColors.current
    var title by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(CoreCategory.TRAVEL) }
    var dateIso by remember { mutableStateOf(FinancialEngine.todayIso()) }
    var timeSlot by remember { mutableStateOf("19:00") }
    var location by remember { mutableStateOf("") }
    var estCost by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New Life Calendar Plan", color = tc.inkPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Activity / Plan Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Category", style = MaterialTheme.typography.labelMedium, color = tc.inkPrimary)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    CoreCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat.displayName) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = tc.accentPrimary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary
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
                colors = ButtonDefaults.buttonColors(
                    containerColor = tc.accentPrimary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            ) { Text("Save Plan") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

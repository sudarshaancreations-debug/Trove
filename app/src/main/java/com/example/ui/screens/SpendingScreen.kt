package com.example.ui.screens

import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.domain.FinancialEngine
import com.example.data.model.ContingencyPlanResult
import com.example.data.model.ExpenseCategory
import com.example.data.model.ExpenseRecord
import com.example.data.model.RecurringBill
import com.example.data.model.SavingsGoal
import com.example.data.model.ScannedReceiptDraft
import com.example.data.model.SmartAllocationRecommendation
import com.example.ui.components.ChartPalette
import com.example.ui.components.CollectionSpendingBreakdownCard
import com.example.ui.components.DonutSlice
import com.example.ui.components.EditorialSegmentedPill
import com.example.ui.components.ElectricLemonButton
import com.example.ui.components.PorcelainCard
import com.example.ui.components.SpendingDonutChart
import com.example.ui.components.StatusPill
import com.example.ui.theme.LocalTroveColors
import com.example.ui.theme.adaptive.AmberEstimate
import com.example.ui.theme.adaptive.AmberSoft
import com.example.ui.theme.adaptive.DeepPlum
import com.example.ui.theme.adaptive.ElectricLemon
import com.example.ui.theme.adaptive.ElectricLemonSoft
import com.example.ui.theme.adaptive.HeatherSoft
import com.example.ui.theme.adaptive.MutedPlum
import com.example.ui.theme.adaptive.PorcelainBeige
import com.example.ui.theme.adaptive.PorcelainCard
import com.example.ui.theme.adaptive.PorcelainSurface
import com.example.ui.theme.adaptive.RoyalAmethyst
import com.example.ui.theme.adaptive.SageSoft
import com.example.ui.theme.adaptive.SageSuccess
import com.example.ui.theme.adaptive.SandBorder
import com.example.ui.theme.adaptive.TerracottaAlert
import com.example.ui.theme.adaptive.TerracottaSoft
import com.example.ui.viewmodel.AiTaskState
import com.example.ui.viewmodel.TroveDashboardState
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SpendingScreen(
    state: TroveDashboardState,
    allocationState: AiTaskState<SmartAllocationRecommendation>,
    contingencyState: AiTaskState<ContingencyPlanResult>,
    receiptScanState: AiTaskState<ScannedReceiptDraft>,
    onAddExpense: (ExpenseRecord) -> Unit,
    onUpdateExpense: (ExpenseRecord) -> Unit,
    onConfirmPlannedAsActual: (String) -> Unit,
    onDeleteExpense: (String) -> Unit,
    onScanReceiptBitmap: (Bitmap) -> Unit,
    onClearReceiptScan: () -> Unit,
    onAddRecurringBill: (RecurringBill) -> Unit,
    onToggleRecurringBillActive: (RecurringBill) -> Unit,
    onLogRecurringBillForMonth: (RecurringBill, String) -> Unit,
    onDeleteRecurringBill: (String) -> Unit,
    onUpdateFinancialBaseline: (income: Double, essential: Double, savings: Double, contingency: Double, budgetLimit: Double) -> Unit,
    onSaveCategoryBudget: (ExpenseCategory, Double) -> Unit,
    onAddSavingsGoal: (title: String, target: Double, saved: Double, dateLabel: String) -> Unit,
    onContributeGoal: (SavingsGoal, Double) -> Unit,
    onDeleteGoal: (String) -> Unit,
    onRunSmartAllocation: () -> Unit,
    onApplySmartAllocation: (Map<String, Double>) -> Unit,
    onRunContingencyPlan: (unexpectedExpense: Double, incomeDrop: Double, reason: String) -> Unit,
    onAddCardVariant: (bank: String, variant: String, type: String) -> Unit,
    onDeleteCardVariant: (String) -> Unit
) {
    val context = LocalContext.current
    var selectedSegment by remember { mutableIntStateOf(0) } // 0 = Overview, 1 = Insights, 2 = Cards
    var selectedMonthKey by remember { mutableStateOf(FinancialEngine.currentMonthKey()) }
    var expenseSearchQuery by remember { mutableStateOf("") }
    var showExpenseDialog by remember { mutableStateOf(false) }
    var editingExpense by remember { mutableStateOf<ExpenseRecord?>(null) }
    var scannedReceiptDraft by remember { mutableStateOf<ScannedReceiptDraft?>(null) }
    var showAddBillDialog by remember { mutableStateOf(false) }
    var showBaselineDialog by remember { mutableStateOf(false) }
    var showGoalDialog by remember { mutableStateOf(false) }
    var showAddCardDialog by remember { mutableStateOf(false) }
    var confirmingPlannedExpense by remember { mutableStateOf<ExpenseRecord?>(null) }
    var editingBudgetCategory by remember { mutableStateOf<ExpenseCategory?>(null) }

    val receiptPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            decodeReceiptBitmap(context, uri)?.let { bmp ->
                onScanReceiptBitmap(bmp)
            }
        }
    }

    LaunchedEffect(receiptScanState) {
        if (receiptScanState is AiTaskState.Success) {
            scannedReceiptDraft = receiptScanState.data
            showExpenseDialog = true
            onClearReceiptScan()
        }
    }

    val currency = state.profile.currency
    val availableMonths = remember(state.expenses) {
        FinancialEngine.availableMonthKeys(state.expenses)
    }
    val monthExpenses = remember(state.expenses, selectedMonthKey) {
        FinancialEngine.filterExpensesForMonth(state.expenses, selectedMonthKey)
    }
    val safe = remember(state.profile, monthExpenses) {
        FinancialEngine.calculateSafeToSpend(state.profile, monthExpenses)
    }
    val collectionBreakdown = remember(state.collections, state.savedItems, monthExpenses, state.budgets) {
        FinancialEngine.buildCollectionAllocationBreakdown(
            collections = state.collections,
            savedItems = state.savedItems,
            expenses = monthExpenses,
            budgets = state.budgets
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(PorcelainBeige),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Editorial Screen Title + Segmented Pill (matching user reference)
        item {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Spending",
                    style = MaterialTheme.typography.headlineLarge,
                    color = DeepPlum
                )
                Spacer(Modifier.height(12.dp))
                EditorialSegmentedPill(
                    options = listOf("Overview", "Insights", "Cards"),
                    selectedIndex = selectedSegment,
                    onSelect = { selectedSegment = it }
                )
            }
        }

        when (selectedSegment) {
            0 -> {
                // Month Switcher Bar (accurate monthly filtering + All Time view)
                item {
                    MonthFilterBar(
                        monthKeys = availableMonths,
                        selectedMonthKey = selectedMonthKey,
                        onSelectMonth = { selectedMonthKey = it }
                    )
                }

                // --- OVERVIEW TAB (Donut + Budget Card + Safe-to-Spend + Planned vs Actual) ---
                item {
                    val actualByCategory = monthExpenses
                        .filter { !it.planned }
                        .groupBy { it.category }
                        .mapValues { (_, list) -> list.sumOf { it.finalAmount } }
                        .entries
                        .sortedByDescending { it.value }

                    val slices = actualByCategory.take(5).mapIndexed { index, entry ->
                        DonutSlice(
                            label = ExpenseCategory.fromKey(entry.key).label,
                            amount = entry.value,
                            color = ChartPalette[index % ChartPalette.size]
                        )
                    }

                    val periodLabel = if (selectedMonthKey == FinancialEngine.currentMonthKey()) {
                        "This Month (Actual)"
                    } else {
                        "${FinancialEngine.formatMonthLabel(selectedMonthKey)} (Actual)"
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = periodLabel,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MutedPlum
                        )
                        Text(
                            text = FinancialEngine.formatCurrency(safe.totalActualSpent, currency),
                            style = MaterialTheme.typography.displayLarge,
                            color = DeepPlum,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(6.dp))
                        val pctUsed = (safe.budgetUsedRatio * 100).roundToInt()
                        StatusPill(
                            text = "Safe-to-Spend ${FinancialEngine.formatCurrency(safe.safeToSpend, currency)} · $pctUsed% budget",
                            backgroundColor = if (safe.budgetUsedRatio > 0.85f) TerracottaSoft else ElectricLemon,
                            contentColor = if (safe.budgetUsedRatio > 0.85f) TerracottaAlert else LocalTroveColors.current.lemonInk
                        )
                        Spacer(Modifier.height(18.dp))
                        SpendingDonutChart(slices = slices)
                        Spacer(Modifier.height(16.dp))

                        // Category Breakdown Legend (matching reference dots)
                        if (slices.isEmpty()) {
                            Text(
                                text = "Log your first expense to see live category analytics.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MutedPlum
                            )
                        } else {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                slices.forEach { slice ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Box(
                                                modifier = Modifier
                                                    .size(12.dp)
                                                    .clip(CircleShape)
                                                    .background(slice.color)
                                            )
                                            Spacer(Modifier.width(10.dp))
                                            Text(
                                                text = slice.label,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = DeepPlum
                                            )
                                        }
                                        Text(
                                            text = FinancialEngine.formatCurrency(slice.amount, currency),
                                            style = MaterialTheme.typography.titleSmall,
                                            color = DeepPlum
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Budget Progress Card (matches bottom card in user's Spending reference)
                item {
                    val pctUsed = (safe.budgetUsedRatio * 100).roundToInt().coerceIn(0, 999)
                    PorcelainCard(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { showBaselineDialog = true }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("Monthly Budget", style = MaterialTheme.typography.bodySmall, color = MutedPlum)
                                Text(
                                    text = FinancialEngine.formatCurrency(state.profile.monthlyBudgetLimit, currency),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = DeepPlum
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "$pctUsed% used",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MutedPlum
                                )
                                Spacer(Modifier.width(6.dp))
                                Icon(
                                    imageVector = Icons.Filled.Edit,
                                    contentDescription = "Edit Income & Budget Baseline",
                                    tint = RoyalAmethyst,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        LinearProgressIndicator(
                            progress = { safe.budgetUsedRatio.coerceIn(0f, 1f) },
                            color = RoyalAmethyst,
                            trackColor = HeatherSoft,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(50))
                        )
                    }
                }

                // Quick Action Buttons: Add Expense + AI Scan Bill + Income & Limits
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            ElectricLemonButton(
                                text = "Add Expense",
                                icon = Icons.Filled.Add,
                                onClick = {
                                    editingExpense = null
                                    scannedReceiptDraft = null
                                    showExpenseDialog = true
                                },
                                modifier = Modifier
                                    .weight(1.05f)
                                    .testTag("spending_add_expense_button")
                            )
                            OutlinedButton(
                                onClick = {
                                    receiptPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                enabled = receiptScanState !is AiTaskState.Loading,
                                shape = RoundedCornerShape(50),
                                border = BorderStroke(1.dp, RoyalAmethyst),
                                colors = ButtonDefaults.outlinedButtonColors(containerColor = PorcelainSurface),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(50.dp)
                                    .testTag("spending_scan_receipt_button")
                            ) {
                                if (receiptScanState is AiTaskState.Loading) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp,
                                        color = RoyalAmethyst
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text("Scanning...", color = DeepPlum)
                                } else {
                                    Icon(
                                        imageVector = Icons.Filled.DocumentScanner,
                                        contentDescription = "Scan receipt photo",
                                        tint = RoyalAmethyst,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text("Scan Bill", color = DeepPlum)
                                }
                            }
                        }

                        if (receiptScanState is AiTaskState.Error) {
                            Surface(
                                color = TerracottaSoft,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = receiptScanState.message,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TerracottaAlert,
                                        modifier = Modifier.weight(1f)
                                    )
                                    TextButton(onClick = onClearReceiptScan) {
                                        Text("Dismiss", color = TerracottaAlert)
                                    }
                                }
                            }
                        }
                    }
                }

                // Interactive Canvas Spending Breakdown Across Saved Lifestyle Collections
                item {
                    CollectionSpendingBreakdownCard(
                        slices = collectionBreakdown,
                        currency = currency,
                        onEditCategoryBudget = { editingBudgetCategory = it }
                    )
                }

                // Recurring Bills & Subscriptions Tracker
                item {
                    RecurringBillsCard(
                        bills = state.recurringBills,
                        currency = currency,
                        activeMonthKey = selectedMonthKey,
                        onAddBillClick = { showAddBillDialog = true },
                        onLogBillForMonth = { bill -> onLogRecurringBillForMonth(bill, selectedMonthKey) },
                        onToggleActive = onToggleRecurringBillActive,
                        onDeleteBill = onDeleteRecurringBill
                    )
                }

                // Category-Wise Budgets Card (PRD 2.2 & 5.1 — includes Wellness)
                item {
                    val budgetCategories = listOf(
                        ExpenseCategory.FOOD,
                        ExpenseCategory.TRAVEL,
                        ExpenseCategory.SHOPPING,
                        ExpenseCategory.WELLNESS,
                        ExpenseCategory.ENTERTAINMENT,
                        ExpenseCategory.STREET_FOOD,
                        ExpenseCategory.ESSENTIAL,
                        ExpenseCategory.OTHER
                    )
                    val budgetByKey = remember(state.budgets) {
                        state.budgets.associateBy { it.category }
                    }
                    val actualSpentByCat = remember(monthExpenses) {
                        monthExpenses.filter { !it.planned }
                            .groupBy { it.category }
                            .mapValues { (_, list) -> list.sumOf { it.finalAmount } }
                    }

                    PorcelainCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Category Budgets",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = DeepPlum
                                )
                                Text(
                                    text = "Tap any category to set or adjust its monthly cap.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MutedPlum
                                )
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            budgetCategories.forEach { cat ->
                                val cap = budgetByKey[cat.key]?.allocatedAmount ?: 0.0
                                val spent = actualSpentByCat[cat.key] ?: 0.0
                                val ratio = if (cap > 0.0) (spent / cap).toFloat() else 0f
                                val barColor = when {
                                    cap <= 0.0 -> RoyalAmethyst
                                    ratio >= 1.0f -> TerracottaAlert
                                    ratio >= 0.85f -> AmberEstimate
                                    else -> RoyalAmethyst
                                }
                                Surface(
                                    color = PorcelainCard,
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, SandBorder),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable { editingBudgetCategory = cat }
                                        .testTag("category_budget_${cat.key.lowercase()}")
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = cat.label,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = DeepPlum
                                            )
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text(
                                                    text = if (cap > 0.0) {
                                                        "${FinancialEngine.formatCurrency(spent, currency)} / ${FinancialEngine.formatCurrency(cap, currency)}"
                                                    } else {
                                                        "${FinancialEngine.formatCurrency(spent, currency)} · Set cap"
                                                    },
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = if (cap > 0.0 && ratio >= 1.0f) TerracottaAlert else RoyalAmethyst,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                                Spacer(Modifier.width(4.dp))
                                                Icon(
                                                    imageVector = Icons.Filled.Edit,
                                                    contentDescription = "Edit ${cat.label} budget",
                                                    tint = MutedPlum,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                            }
                                        }
                                        if (cap > 0.0) {
                                            Spacer(Modifier.height(6.dp))
                                            LinearProgressIndicator(
                                                progress = { ratio.coerceIn(0f, 1f) },
                                                color = barColor,
                                                trackColor = HeatherSoft,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(6.dp)
                                                    .clip(RoundedCornerShape(50))
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Safe-to-Spend Breakdown & Financial Safeguard Assumptions (PRD 5.3 & 5.6)
                item {
                    PorcelainCard(modifier = Modifier.fillMaxWidth()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Info, contentDescription = null, tint = RoyalAmethyst, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Safe-to-Spend Assumptions",
                                style = MaterialTheme.typography.titleMedium,
                                color = DeepPlum
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        safe.assumptions.forEach { line ->
                            Text(
                                text = "• $line",
                                style = MaterialTheme.typography.bodySmall,
                                color = MutedPlum
                            )
                            Spacer(Modifier.height(3.dp))
                        }
                    }
                }

                // Planned vs Actual Expenses (Strict Separation + Search + Edit)
                item {
                    var showPlanned by remember { mutableStateOf(false) }
                    val query = expenseSearchQuery.trim()
                    val filteredMonthExpenses = remember(monthExpenses, query) {
                        if (query.isBlank()) {
                            monthExpenses
                        } else {
                            monthExpenses.filter { exp ->
                                exp.title.contains(query, ignoreCase = true) ||
                                    exp.merchantName.contains(query, ignoreCase = true) ||
                                    ExpenseCategory.fromKey(exp.category).label.contains(query, ignoreCase = true) ||
                                    exp.note.contains(query, ignoreCase = true)
                            }
                        }
                    }
                    val plannedList = filteredMonthExpenses.filter { it.planned }
                    val actualList = filteredMonthExpenses.filter { !it.planned }
                    val visibleExpenses = if (showPlanned) plannedList else actualList

                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Expenses", style = MaterialTheme.typography.titleLarge, color = DeepPlum)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                FilterChip(
                                    selected = !showPlanned,
                                    onClick = { showPlanned = false },
                                    label = { Text("Actual (${actualList.size})") },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = RoyalAmethyst,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                    )
                                )
                                FilterChip(
                                    selected = showPlanned,
                                    onClick = { showPlanned = true },
                                    label = { Text("Planned (${plannedList.size})") },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = RoyalAmethyst,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                    )
                                )
                            }
                        }

                        OutlinedTextField(
                            value = expenseSearchQuery,
                            onValueChange = { expenseSearchQuery = it },
                            placeholder = { Text("Search expenses by title, merchant, or category...") },
                            leadingIcon = {
                                Icon(Icons.Filled.Search, contentDescription = null, tint = MutedPlum)
                            },
                            trailingIcon = {
                                if (expenseSearchQuery.isNotBlank()) {
                                    IconButton(onClick = { expenseSearchQuery = "" }) {
                                        Icon(Icons.Filled.Close, contentDescription = "Clear search", tint = MutedPlum)
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("spending_expense_search_input")
                        )

                        if (visibleExpenses.isEmpty()) {
                            PorcelainCard(modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    text = if (query.isNotBlank()) {
                                        "No expenses match \"$query\"."
                                    } else if (showPlanned) {
                                        "No planned expenses for ${FinancialEngine.formatMonthLabel(selectedMonthKey)}."
                                    } else {
                                        "No confirmed actual expenses for ${FinancialEngine.formatMonthLabel(selectedMonthKey)}."
                                    },
                                    style = MaterialTheme.typography.titleSmall,
                                    color = DeepPlum
                                )
                                Text(
                                    text = if (showPlanned) {
                                        "Planned expenses stay separate from actual spending until you explicitly confirm them."
                                    } else {
                                        "Tap Add Expense, Scan Bill, or confirm a planned item to track actual spending."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MutedPlum
                                )
                            }
                        } else {
                            visibleExpenses.forEach { exp ->
                                PorcelainCard(modifier = Modifier.fillMaxWidth()) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(exp.title, style = MaterialTheme.typography.titleSmall, color = DeepPlum)
                                            Text(
                                                text = buildString {
                                                    append(ExpenseCategory.fromKey(exp.category).label)
                                                    if (exp.merchantName.isNotBlank()) append(" · ${exp.merchantName}")
                                                    if (exp.discountAmount > 0) {
                                                        append(" · Saved ${FinancialEngine.formatCurrency(exp.discountAmount, currency)}")
                                                    }
                                                },
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MutedPlum
                                            )
                                            if (exp.appliedCardLabel.isNotBlank()) {
                                                Text(
                                                    text = "Card: ${exp.appliedCardLabel}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = RoyalAmethyst
                                                )
                                            }
                                            if (exp.note.isNotBlank()) {
                                                Text(
                                                    text = exp.note,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MutedPlum
                                                )
                                            }
                                        }
                                        Column(horizontalAlignment = Alignment.End) {
                                            Text(
                                                text = FinancialEngine.formatCurrency(exp.finalAmount, currency),
                                                style = MaterialTheme.typography.titleMedium,
                                                color = DeepPlum
                                            )
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                if (exp.planned) {
                                                    TextButton(
                                                        onClick = { confirmingPlannedExpense = exp },
                                                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp)
                                                    ) {
                                                        Text("Mark Actual", color = SageSuccess, style = MaterialTheme.typography.labelSmall)
                                                    }
                                                }
                                                IconButton(
                                                    onClick = {
                                                        editingExpense = exp
                                                        scannedReceiptDraft = null
                                                        showExpenseDialog = true
                                                    },
                                                    modifier = Modifier
                                                        .size(32.dp)
                                                        .testTag("edit_expense_${exp.id}")
                                                ) {
                                                    Icon(
                                                        Icons.Filled.Edit,
                                                        contentDescription = "Edit expense",
                                                        tint = RoyalAmethyst,
                                                        modifier = Modifier.size(17.dp)
                                                    )
                                                }
                                                IconButton(
                                                    onClick = { onDeleteExpense(exp.id) },
                                                    modifier = Modifier.size(32.dp)
                                                ) {
                                                    Icon(
                                                        Icons.Filled.DeleteOutline,
                                                        contentDescription = "Delete expense",
                                                        tint = TerracottaAlert,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Savings Goals Section (PRD 5.1)
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Savings Goals", style = MaterialTheme.typography.titleLarge, color = DeepPlum)
                        TextButton(onClick = { showGoalDialog = true }) {
                            Icon(Icons.Filled.Add, contentDescription = null, tint = RoyalAmethyst, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("New Goal", color = RoyalAmethyst)
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    if (state.savingsGoals.isEmpty()) {
                        PorcelainCard(modifier = Modifier.fillMaxWidth(), onClick = { showGoalDialog = true }) {
                            Text("Create your first savings goal", style = MaterialTheme.typography.titleSmall, color = DeepPlum)
                            Text("Track progress toward trips, gadgets, or emergency cushions.", style = MaterialTheme.typography.bodySmall, color = MutedPlum)
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            state.savingsGoals.forEach { goal ->
                                val progress = (goal.savedAmount / goal.targetAmount.coerceAtLeast(1.0)).toFloat().coerceIn(0f, 1f)
                                PorcelainCard(modifier = Modifier.fillMaxWidth()) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(goal.title, style = MaterialTheme.typography.titleSmall, color = DeepPlum)
                                            Text(
                                                text = "${FinancialEngine.formatCurrency(goal.savedAmount, currency)} / ${FinancialEngine.formatCurrency(goal.targetAmount, currency)}${if (goal.targetDateLabel.isNotBlank()) " · ${goal.targetDateLabel}" else ""}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MutedPlum
                                            )
                                        }
                                        Row {
                                            TextButton(onClick = { onContributeGoal(goal, 1000.0) }) {
                                                Text("+1K", color = RoyalAmethyst)
                                            }
                                            IconButton(onClick = { onDeleteGoal(goal.id) }, modifier = Modifier.size(34.dp)) {
                                                Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete goal", tint = TerracottaAlert, modifier = Modifier.size(18.dp))
                                            }
                                        }
                                    }
                                    Spacer(Modifier.height(8.dp))
                                    LinearProgressIndicator(
                                        progress = { progress },
                                        color = RoyalAmethyst,
                                        trackColor = HeatherSoft,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(7.dp)
                                            .clip(RoundedCornerShape(50))
                                    )
                                }
                            }
                        }
                    }
                }
            }

            1 -> {
                // --- INSIGHTS TAB: Smart Expense Allocation AI + AI Contingency Planner + Money-Saving Alerts ---
                item {
                    PorcelainCard(modifier = Modifier.fillMaxWidth()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = RoyalAmethyst)
                            Spacer(Modifier.width(8.dp))
                            Text("Smart Expense Allocation", style = MaterialTheme.typography.titleLarge, color = DeepPlum)
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Let Gemini recommend an editable split of your ${FinancialEngine.formatCurrency(state.profile.monthlyIncome, currency)} income across essentials, savings, lifestyle & contingency.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MutedPlum
                        )
                        Spacer(Modifier.height(12.dp))
                        ElectricLemonButton(
                            text = if (allocationState is AiTaskState.Loading) "Calculating Split..." else "Generate AI Allocation",
                            onClick = onRunSmartAllocation,
                            enabled = allocationState !is AiTaskState.Loading,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("run_smart_allocation_button")
                        )

                        when (allocationState) {
                            is AiTaskState.Loading -> {
                                Spacer(Modifier.height(10.dp))
                                CircularProgressIndicator(color = RoyalAmethyst, modifier = Modifier.size(24.dp))
                            }

                            is AiTaskState.Error -> {
                                Spacer(Modifier.height(10.dp))
                                Text(allocationState.message, style = MaterialTheme.typography.bodySmall, color = TerracottaAlert)
                            }

                            is AiTaskState.Success -> {
                                val rec = allocationState.data
                                Spacer(Modifier.height(12.dp))
                                Text(rec.rationale, style = MaterialTheme.typography.bodySmall, color = DeepPlum)
                                Spacer(Modifier.height(8.dp))
                                rec.allocations.forEach { (key, amt) ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 3.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(ExpenseCategory.fromKey(key).label, style = MaterialTheme.typography.bodySmall, color = MutedPlum)
                                        Text(FinancialEngine.formatCurrency(amt, currency), style = MaterialTheme.typography.titleSmall, color = DeepPlum)
                                    }
                                }
                                if (rec.safetyNote.isNotBlank()) {
                                    Spacer(Modifier.height(6.dp))
                                    Text(rec.safetyNote, style = MaterialTheme.typography.labelSmall, color = AmberEstimate)
                                }
                                Spacer(Modifier.height(10.dp))
                                Button(
                                    onClick = { onApplySmartAllocation(rec.allocations) },
                                    colors = ButtonDefaults.buttonColors(containerColor = RoyalAmethyst),
                                    shape = RoundedCornerShape(50),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("Apply to My Category Budgets")
                                }
                            }

                            AiTaskState.Idle -> Unit
                        }
                    }
                }

                // AI Contingency Planner (PRD 5.5)
                item {
                    var unexpectedAmt by remember { mutableStateOf("") }
                    var incomeDropAmt by remember { mutableStateOf("") }
                    var shockReason by remember { mutableStateOf("") }

                    PorcelainCard(modifier = Modifier.fillMaxWidth()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Shield, contentDescription = null, tint = RoyalAmethyst)
                            Spacer(Modifier.width(8.dp))
                            Text("AI Contingency Planner", style = MaterialTheme.typography.titleLarge, color = DeepPlum)
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Unexpected bill or income dip? Recalculate Safe-to-Spend, flag affected plans, and protect essentials & savings.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MutedPlum
                        )
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = unexpectedAmt,
                                onValueChange = { unexpectedAmt = it.filter { c -> c.isDigit() || c == '.' } },
                                label = { Text("Unexpected ($currency)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = incomeDropAmt,
                                onValueChange = { incomeDropAmt = it.filter { c -> c.isDigit() || c == '.' } },
                                label = { Text("Income Drop ($currency)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = shockReason,
                            onValueChange = { shockReason = it },
                            label = { Text("What happened? (e.g., laptop repair, medical visit)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(12.dp))
                        Button(
                            onClick = {
                                onRunContingencyPlan(
                                    unexpectedAmt.toDoubleOrNull() ?: 0.0,
                                    incomeDropAmt.toDoubleOrNull() ?: 0.0,
                                    shockReason
                                )
                            },
                            enabled = contingencyState !is AiTaskState.Loading,
                            colors = ButtonDefaults.buttonColors(containerColor = RoyalAmethyst),
                            shape = RoundedCornerShape(50),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("run_contingency_button")
                        ) {
                            Text(if (contingencyState is AiTaskState.Loading) "Recalculating..." else "Run Contingency Plan")
                        }

                        when (contingencyState) {
                            is AiTaskState.Success -> {
                                val plan = contingencyState.data
                                Spacer(Modifier.height(12.dp))
                                StatusPill(
                                    text = "Recalculated Safe-to-Spend: ${FinancialEngine.formatCurrency(plan.recalculatedSafeToSpend, currency)}",
                                    backgroundColor = ElectricLemonSoft,
                                    contentColor = DeepPlum
                                )
                                Spacer(Modifier.height(8.dp))
                                Text(plan.impactSummary, style = MaterialTheme.typography.bodySmall, color = DeepPlum)
                                if (plan.affectedPlans.isNotEmpty()) {
                                    Spacer(Modifier.height(8.dp))
                                    Text("Affected Plans:", style = MaterialTheme.typography.titleSmall, color = TerracottaAlert)
                                    plan.affectedPlans.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall, color = MutedPlum) }
                                }
                                if (plan.postponeRecommendations.isNotEmpty()) {
                                    Spacer(Modifier.height(8.dp))
                                    Text("Suggested to Postpone:", style = MaterialTheme.typography.titleSmall, color = AmberEstimate)
                                    plan.postponeRecommendations.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall, color = MutedPlum) }
                                }
                                if (plan.affordableAlternatives.isNotEmpty()) {
                                    Spacer(Modifier.height(8.dp))
                                    Text("Affordable Alternatives:", style = MaterialTheme.typography.titleSmall, color = SageSuccess)
                                    plan.affordableAlternatives.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall, color = MutedPlum) }
                                }
                            }

                            is AiTaskState.Error -> {
                                Spacer(Modifier.height(8.dp))
                                Text(contingencyState.message, style = MaterialTheme.typography.bodySmall, color = TerracottaAlert)
                            }

                            else -> Unit
                        }
                    }
                }

                // Money-Saving Intelligence Alerts (PRD Section 8)
                item {
                    Text("Money-Saving Intelligence", style = MaterialTheme.typography.titleLarge, color = DeepPlum)
                    Spacer(Modifier.height(8.dp))
                    if (state.moneySavingAlerts.isEmpty()) {
                        PorcelainCard(modifier = Modifier.fillMaxWidth(), containerColor = SageSoft) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.Savings, contentDescription = null, tint = SageSuccess)
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    text = "Your spending is aligned with your savings goals. Keep prioritizing planned purchases over impulse buys!",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = DeepPlum
                                )
                            }
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            state.moneySavingAlerts.forEach { alert ->
                                val isWarn = alert.severity == "WARNING"
                                PorcelainCard(
                                    modifier = Modifier.fillMaxWidth(),
                                    containerColor = if (isWarn) AmberSoft else SageSoft
                                ) {
                                    Row(verticalAlignment = Alignment.Top) {
                                        Icon(
                                            imageVector = if (isWarn) Icons.Filled.WarningAmber else Icons.Filled.Savings,
                                            contentDescription = null,
                                            tint = if (isWarn) AmberEstimate else SageSuccess,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Column {
                                            Text(alert.title, style = MaterialTheme.typography.titleSmall, color = DeepPlum)
                                            Text(alert.detail, style = MaterialTheme.typography.bodySmall, color = MutedPlum)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            2 -> {
                // --- CARDS TAB: Instant Card Discount Finder & Best Card Comparison (PRD Section 6) ---
                item {
                    PorcelainCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Your Card Variants", style = MaterialTheme.typography.titleLarge, color = DeepPlum)
                                Text(
                                    text = "Direct checkout instant discounts ONLY. Never stores card numbers, CVV, PIN, or OTP.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MutedPlum
                                )
                            }
                            IconButton(
                                onClick = { showAddCardDialog = true },
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(ElectricLemon)
                                    .testTag("add_card_variant_button")
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = "Add Bank Card Variant", tint = LocalTroveColors.current.lemonInk)
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        if (state.cards.isEmpty()) {
                            Text(
                                text = "Add your bank name & card variant (e.g., HDFC Bank Millennia Credit) to compare instant checkout discounts.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MutedPlum
                            )
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                state.cards.forEach { card ->
                                    Surface(
                                        color = PorcelainCard,
                                        shape = RoundedCornerShape(14.dp),
                                        border = BorderStroke(1.dp, SandBorder),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(12.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                                Icon(Icons.Filled.CreditCard, contentDescription = null, tint = RoyalAmethyst)
                                                Spacer(Modifier.width(10.dp))
                                                Column {
                                                    Text("${card.bankName} · ${card.cardVariant}", style = MaterialTheme.typography.titleSmall, color = DeepPlum)
                                                    Text(
                                                        if (card.cardType == "DEBIT") "Debit Card" else "Credit Card",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MutedPlum
                                                    )
                                                }
                                            }
                                            IconButton(onClick = { onDeleteCardVariant(card.id) }) {
                                                Icon(Icons.Filled.DeleteOutline, contentDescription = "Remove card", tint = TerracottaAlert)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Best Card Comparison Calculator (PRD 6.3 & 6.4)
                item {
                    var selectedMerchant by remember { mutableStateOf("Myntra") }
                    var amountInput by remember { mutableStateOf("2000") }
                    val parsedAmount = amountInput.toDoubleOrNull() ?: 0.0
                    val evaluations = remember(state.cards, selectedMerchant, parsedAmount) {
                        FinancialEngine.compareCardsForMerchant(state.cards, selectedMerchant, parsedAmount)
                    }

                    PorcelainCard(modifier = Modifier.fillMaxWidth()) {
                        Text("Best Card Comparison", style = MaterialTheme.typography.titleLarge, color = DeepPlum)
                        Text(
                            text = "Compare eligible cards to find the lowest final payable amount at checkout.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MutedPlum
                        )
                        Spacer(Modifier.height(10.dp))

                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            FinancialEngine.supportedMerchants.forEach { merchant ->
                                FilterChip(
                                    selected = selectedMerchant == merchant,
                                    onClick = { selectedMerchant = merchant },
                                    label = { Text(merchant) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = RoyalAmethyst,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                                        containerColor = PorcelainCard,
                                        labelColor = DeepPlum
                                    )
                                )
                            }
                        }

                        Spacer(Modifier.height(10.dp))
                        OutlinedTextField(
                            value = amountInput,
                            onValueChange = { amountInput = it.filter { c -> c.isDigit() || c == '.' } },
                            label = { Text("Original Checkout Price ($currency)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("card_compare_amount_input")
                        )

                        Spacer(Modifier.height(12.dp))
                        if (state.cards.isEmpty()) {
                            Text(
                                text = "Add at least one bank card variant above to compare instant discounts on $selectedMerchant.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MutedPlum
                            )
                        } else if (evaluations.isEmpty()) {
                            Text(
                                text = "No active instant checkout discount matches your saved cards on $selectedMerchant right now.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MutedPlum
                            )
                        } else {
                            val winner = evaluations.firstOrNull { it.eligible }
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                evaluations.forEach { eval ->
                                    val isBest = winner != null && eval == winner
                                    Surface(
                                        color = if (isBest) ElectricLemonSoft else PorcelainCard,
                                        shape = RoundedCornerShape(16.dp),
                                        border = BorderStroke(
                                            width = if (isBest) 1.5.dp else 1.dp,
                                            color = if (isBest) RoyalAmethyst else SandBorder
                                        ),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(modifier = Modifier.padding(12.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = eval.card.displayLabel(),
                                                    style = MaterialTheme.typography.titleSmall,
                                                    color = DeepPlum,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                if (isBest) {
                                                    StatusPill("Lowest Payable", RoyalAmethyst, MaterialTheme.colorScheme.onPrimary)
                                                } else if (!eval.eligible) {
                                                    StatusPill("Not Eligible", TerracottaSoft, TerracottaAlert)
                                                }
                                            }
                                            Spacer(Modifier.height(4.dp))
                                            if (eval.eligible) {
                                                Text(
                                                    text = "Original: ${FinancialEngine.formatCurrency(eval.originalAmount, currency)} · Instant ${eval.offer.discountPercent.toInt()}% (cap ${FinancialEngine.formatCurrency(eval.offer.maxDiscountCap, currency)}) = -${FinancialEngine.formatCurrency(eval.discountAmount, currency)}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = DeepPlum
                                                )
                                                Text(
                                                    text = "Final Payable: ${FinancialEngine.formatCurrency(eval.finalPayable, currency)} (before extra charges)",
                                                    style = MaterialTheme.typography.titleMedium,
                                                    color = RoyalAmethyst,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                Text(
                                                    text = "${eval.offer.purchaseChannel} · Valid until ${eval.offer.validUntilIso} · ${if (eval.offer.combinableWithCoupon) "Coupon combinable" else "Not combinable with coupons"} · Source: ${eval.offer.offerSource}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MutedPlum
                                                )
                                                Spacer(Modifier.height(8.dp))
                                                Button(
                                                    onClick = {
                                                        onAddExpense(
                                                            ExpenseRecord(
                                                                title = "$selectedMerchant Purchase",
                                                                category = eval.offer.merchantCategory,
                                                                originalAmount = eval.originalAmount,
                                                                discountAmount = eval.discountAmount,
                                                                finalAmount = eval.finalPayable,
                                                                appliedCardLabel = eval.card.displayLabel(),
                                                                planned = true,
                                                                merchantName = selectedMerchant,
                                                                note = "${eval.offer.discountPercent.toInt()}% instant discount (max ${FinancialEngine.formatCurrency(eval.offer.maxDiscountCap, currency)})"
                                                            )
                                                        )
                                                    },
                                                    shape = RoundedCornerShape(50),
                                                    colors = ButtonDefaults.buttonColors(containerColor = RoyalAmethyst)
                                                ) {
                                                    Text("Save ${FinancialEngine.formatCurrency(eval.finalPayable, currency)} as Planned Expense")
                                                }
                                            } else {
                                                Text(
                                                    text = eval.ineligibilityReason,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = TerracottaAlert
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "Reminder: Discounts are not a reason to overspend. Confirm actual expenses only after completing a purchase.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MutedPlum,
                            textAlign = TextAlign.Start
                        )
                    }
                }
            }
        }

        item { Spacer(Modifier.height(20.dp)) }
    }

    // --- DIALOGS ---
    if (showExpenseDialog) {
        EditOrAddExpenseDialog(
            currency = currency,
            existingExpense = editingExpense,
            scannedDraft = scannedReceiptDraft,
            onDismiss = {
                showExpenseDialog = false
                editingExpense = null
                scannedReceiptDraft = null
            },
            onSave = { exp ->
                if (editingExpense != null) {
                    onUpdateExpense(exp)
                } else {
                    onAddExpense(exp)
                }
                showExpenseDialog = false
                editingExpense = null
                scannedReceiptDraft = null
            }
        )
    }

    if (showAddBillDialog) {
        AddRecurringBillDialog(
            currency = currency,
            onDismiss = { showAddBillDialog = false },
            onSave = { bill ->
                onAddRecurringBill(bill)
                showAddBillDialog = false
            }
        )
    }

    if (showBaselineDialog) {
        EditFinancialBaselineDialog(
            state = state,
            onDismiss = { showBaselineDialog = false },
            onSave = { inc, ess, sav, cont, bud ->
                onUpdateFinancialBaseline(inc, ess, sav, cont, bud)
                showBaselineDialog = false
            }
        )
    }

    if (showGoalDialog) {
        AddSavingsGoalDialog(
            currency = currency,
            onDismiss = { showGoalDialog = false },
            onSave = { title, target, saved, date ->
                onAddSavingsGoal(title, target, saved, date)
                showGoalDialog = false
            }
        )
    }

    if (showAddCardDialog) {
        AddCardVariantDialog(
            onDismiss = { showAddCardDialog = false },
            onSave = { bank, variant, type ->
                onAddCardVariant(bank, variant, type)
                showAddCardDialog = false
            }
        )
    }

    confirmingPlannedExpense?.let { exp ->
        AlertDialog(
            onDismissRequest = { confirmingPlannedExpense = null },
            title = { Text("Confirm Actual Expense?", color = DeepPlum) },
            text = {
                Text(
                    text = "Move \"${exp.title}\" (${FinancialEngine.formatCurrency(exp.finalAmount, currency)}) from Planned to Actual spending? This updates your monthly actuals immediately.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MutedPlum
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onConfirmPlannedAsActual(exp.id)
                        confirmingPlannedExpense = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalAmethyst)
                ) {
                    Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Confirm Actual")
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmingPlannedExpense = null }) { Text("Cancel") }
            }
        )
    }

    editingBudgetCategory?.let { cat ->
        val currentCap = state.budgets.firstOrNull { it.category == cat.key }?.allocatedAmount ?: 0.0
        var capText by remember(cat) {
            mutableStateOf(if (currentCap > 0.0) currentCap.toLong().toString() else "")
        }
        AlertDialog(
            onDismissRequest = { editingBudgetCategory = null },
            title = { Text("${cat.label} Monthly Cap", color = DeepPlum) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Set a monthly spending limit for ${cat.label} to track usage and receive overspending warnings.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MutedPlum
                    )
                    OutlinedTextField(
                        value = capText,
                        onValueChange = { capText = it.filter { c -> c.isDigit() || c == '.' } },
                        label = { Text("Budget Cap ($currency)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val parsed = capText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
                        onSaveCategoryBudget(cat, parsed)
                        editingBudgetCategory = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalAmethyst)
                ) { Text("Save Limit") }
            },
            dismissButton = {
                TextButton(onClick = { editingBudgetCategory = null }) { Text("Cancel") }
            }
        )
    }
}



@Composable
private fun EditFinancialBaselineDialog(
    state: TroveDashboardState,
    onDismiss: () -> Unit,
    onSave: (Double, Double, Double, Double, Double) -> Unit
) {
    val cur = state.profile.currency
    var income by remember { mutableStateOf(state.profile.monthlyIncome.toLong().toString()) }
    var essential by remember { mutableStateOf(state.profile.essentialExpensesMonthly.toLong().toString()) }
    var savings by remember { mutableStateOf(state.profile.reservedSavingsMonthly.toLong().toString()) }
    var contingency by remember { mutableStateOf(state.profile.contingencyReserve.toLong().toString()) }
    var budgetLimit by remember { mutableStateOf(state.profile.monthlyBudgetLimit.toLong().toString()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Income & Budget Baseline ($cur)", color = DeepPlum) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = income,
                    onValueChange = { income = it.filter(Char::isDigit) },
                    label = { Text("Monthly Income") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true
                )
                OutlinedTextField(
                    value = essential,
                    onValueChange = { essential = it.filter(Char::isDigit) },
                    label = { Text("Essential Expenses Reserve") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true
                )
                OutlinedTextField(
                    value = savings,
                    onValueChange = { savings = it.filter(Char::isDigit) },
                    label = { Text("Reserved Monthly Savings") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true
                )
                OutlinedTextField(
                    value = contingency,
                    onValueChange = { contingency = it.filter(Char::isDigit) },
                    label = { Text("Emergency / Contingency Reserve") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true
                )
                OutlinedTextField(
                    value = budgetLimit,
                    onValueChange = { budgetLimit = it.filter(Char::isDigit) },
                    label = { Text("Monthly Spending Budget Cap") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        income.toDoubleOrNull() ?: state.profile.monthlyIncome,
                        essential.toDoubleOrNull() ?: state.profile.essentialExpensesMonthly,
                        savings.toDoubleOrNull() ?: state.profile.reservedSavingsMonthly,
                        contingency.toDoubleOrNull() ?: state.profile.contingencyReserve,
                        budgetLimit.toDoubleOrNull() ?: state.profile.monthlyBudgetLimit
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = RoyalAmethyst)
            ) { Text("Update") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun AddSavingsGoalDialog(
    currency: String,
    onDismiss: () -> Unit,
    onSave: (String, Double, Double, String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var target by remember { mutableStateOf("") }
    var saved by remember { mutableStateOf("0") }
    var dateLabel by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New Savings Goal", color = DeepPlum) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Goal Name (e.g. Goa Trip)") }, singleLine = true)
                OutlinedTextField(
                    value = target,
                    onValueChange = { target = it.filter(Char::isDigit) },
                    label = { Text("Target ($currency)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true
                )
                OutlinedTextField(
                    value = saved,
                    onValueChange = { saved = it.filter(Char::isDigit) },
                    label = { Text("Already Saved ($currency)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true
                )
                OutlinedTextField(value = dateLabel, onValueChange = { dateLabel = it }, label = { Text("Target Month (optional)") }, singleLine = true)
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val t = target.toDoubleOrNull() ?: 0.0
                    if (title.isNotBlank() && t > 0) {
                        onSave(title, t, saved.toDoubleOrNull() ?: 0.0, dateLabel)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = RoyalAmethyst)
            ) { Text("Save Goal") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddCardVariantDialog(
    onDismiss: () -> Unit,
    onSave: (bank: String, variant: String, type: String) -> Unit
) {
    var selectedBank by remember { mutableStateOf(FinancialEngine.supportedBanks.first()) }
    var variant by remember { mutableStateOf("") }
    var cardType by remember { mutableStateOf("CREDIT") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Bank Card Variant", color = DeepPlum) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Only bank name, card variant, and type are saved. Saveyo NEVER asks for card numbers, CVV, PIN, or OTP.",
                    style = MaterialTheme.typography.labelSmall,
                    color = SageSuccess
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FinancialEngine.supportedBanks.forEach { bank ->
                        FilterChip(
                            selected = selectedBank == bank,
                            onClick = { selectedBank = bank },
                            label = { Text(bank) }
                        )
                    }
                }
                OutlinedTextField(
                    value = variant,
                    onValueChange = { variant = it },
                    label = { Text("Card Variant (e.g. Millennia, Amazon Pay, Coral)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = cardType == "CREDIT", onClick = { cardType = "CREDIT" }, label = { Text("Credit Card") })
                    FilterChip(selected = cardType == "DEBIT", onClick = { cardType = "DEBIT" }, label = { Text("Debit Card") })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(selectedBank, variant.ifBlank { "Standard" }, cardType)
                },
                colors = ButtonDefaults.buttonColors(containerColor = RoyalAmethyst)
            ) { Text("Add Card") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

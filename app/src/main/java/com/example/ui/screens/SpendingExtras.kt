package com.example.ui.screens

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.PauseCircleOutline
import androidx.compose.material.icons.filled.PlayCircleOutline
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.domain.FinancialEngine
import com.example.data.model.ExpenseCategory
import com.example.data.model.ExpenseRecord
import com.example.data.model.RecurringBill
import com.example.data.model.ScannedReceiptDraft
import com.example.ui.components.PorcelainCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.LocalTroveColors
import com.example.ui.theme.adaptive.DeepPlum
import com.example.ui.theme.adaptive.MutedPlum
import com.example.ui.theme.adaptive.PorcelainCard
import com.example.ui.theme.adaptive.RoyalAmethyst
import com.example.ui.theme.adaptive.SageSoft
import com.example.ui.theme.adaptive.SageSuccess
import com.example.ui.theme.adaptive.SandBorder
import com.example.ui.theme.adaptive.TerracottaAlert
import kotlin.math.max

@Composable
fun MonthFilterBar(
    monthKeys: List<String>,
    selectedMonthKey: String,
    onSelectMonth: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val tc = LocalTroveColors.current
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("spending_month_filter_bar")
    ) {
        items(monthKeys, key = { it }) { key ->
            val selected = key == selectedMonthKey
            FilterChip(
                selected = selected,
                onClick = { onSelectMonth(key) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Filled.CalendarMonth,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp)
                    )
                },
                label = {
                    Text(
                        text = FinancialEngine.formatMonthLabel(key),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                    )
                },
                shape = RoundedCornerShape(50),
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = tc.accentPrimary,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                    selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary,
                    containerColor = tc.card,
                    labelColor = tc.inkPrimary,
                    iconColor = tc.inkMuted
                ),
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = selected,
                    borderColor = tc.border,
                    selectedBorderColor = tc.accentPrimary
                ),
                modifier = Modifier.testTag("month_filter_$key")
            )
        }
    }
}

@Composable
fun RecurringBillsCard(
    bills: List<RecurringBill>,
    currency: String,
    activeMonthKey: String,
    onAddBillClick: () -> Unit,
    onLogBillForMonth: (RecurringBill) -> Unit,
    onToggleActive: (RecurringBill) -> Unit,
    onDeleteBill: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val tc = LocalTroveColors.current
    val effectiveMonth = if (activeMonthKey == FinancialEngine.MONTH_KEY_ALL) {
        FinancialEngine.currentMonthKey()
    } else {
        activeMonthKey
    }
    val activeMonthlyTotal = remember(bills) {
        bills.filter { it.active }.sumOf { it.amount }
    }

    PorcelainCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("recurring_bills_card")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Recurring Bills & Subscriptions",
                    style = MaterialTheme.typography.titleLarge,
                    color = tc.inkPrimary
                )
                Text(
                    text = if (bills.isEmpty()) {
                        "Track rent, Wi-Fi, gym, OTT & log them in 1 tap"
                    } else {
                        "Active total: ${FinancialEngine.formatCurrency(activeMonthlyTotal, currency)} / month"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = tc.inkMuted
                )
            }
            TextButton(
                onClick = onAddBillClick,
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                modifier = Modifier.testTag("add_recurring_bill_button")
            ) {
                Icon(Icons.Filled.Add, contentDescription = "Add recurring bill", tint = tc.accentPrimary, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Add Bill", color = tc.accentPrimary, fontWeight = FontWeight.Bold)
            }
        }

        Spacer(Modifier.height(10.dp))

        if (bills.isEmpty()) {
            Surface(
                color = tc.card,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, tc.border),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(onClick = onAddBillClick)
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.ReceiptLong,
                        contentDescription = null,
                        tint = tc.accentPrimary,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "Add your monthly subscriptions & fixed bills",
                            style = MaterialTheme.typography.titleSmall,
                            color = tc.inkPrimary
                        )
                        Text(
                            text = "Get due-day reminders and log recurring charges without retyping.",
                            style = MaterialTheme.typography.bodySmall,
                            color = tc.inkMuted
                        )
                    }
                }
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                bills.forEach { bill ->
                    val loggedThisMonth = bill.lastLoggedMonthKey == effectiveMonth
                    Surface(
                        color = PorcelainCard,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, SandBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("recurring_bill_row_${bill.id}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = bill.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (bill.active) DeepPlum else MutedPlum,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = buildString {
                                        append(ExpenseCategory.fromKey(bill.category).label)
                                        append(" · Due day ${bill.dueDayOfMonth}")
                                        if (!bill.active) append(" · Paused")
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MutedPlum
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = FinancialEngine.formatCurrency(bill.amount, currency),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = DeepPlum,
                                    fontWeight = FontWeight.Bold
                                )
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (bill.active) {
                                        if (loggedThisMonth) {
                                            StatusPill(
                                                text = "Logged",
                                                backgroundColor = SageSoft,
                                                contentColor = SageSuccess
                                            )
                                        } else {
                                            TextButton(
                                                onClick = { onLogBillForMonth(bill) },
                                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                                                modifier = Modifier.testTag("log_bill_${bill.id}")
                                            ) {
                                                Icon(
                                                    Icons.Filled.CheckCircle,
                                                    contentDescription = "Log bill now",
                                                    tint = SageSuccess,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                                Spacer(Modifier.width(3.dp))
                                                Text(
                                                    text = "Log",
                                                    color = SageSuccess,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                    }
                                    IconButton(
                                        onClick = { onToggleActive(bill) },
                                        modifier = Modifier.size(30.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (bill.active) Icons.Filled.PauseCircleOutline else Icons.Filled.PlayCircleOutline,
                                            contentDescription = if (bill.active) "Pause bill" else "Resume bill",
                                            tint = MutedPlum,
                                            modifier = Modifier.size(17.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = { onDeleteBill(bill.id) },
                                        modifier = Modifier.size(30.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.DeleteOutline,
                                            contentDescription = "Delete recurring bill",
                                            tint = TerracottaAlert,
                                            modifier = Modifier.size(17.dp)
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
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddRecurringBillDialog(
    currency: String,
    onDismiss: () -> Unit,
    onSave: (RecurringBill) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("") }
    var dueDay by remember { mutableStateOf("5") }
    var merchant by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(ExpenseCategory.ESSENTIAL) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Recurring Bill", color = DeepPlum) },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Bill / Subscription Name") },
                    placeholder = { Text("e.g., Cult.fit, Wi-Fi, Spotify") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("bill_title_input")
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = amount,
                        onValueChange = { amount = it.filter { c -> c.isDigit() || c == '.' } },
                        label = { Text("Amount ($currency)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier
                            .weight(1.2f)
                            .testTag("bill_amount_input")
                    )
                    OutlinedTextField(
                        value = dueDay,
                        onValueChange = { dueDay = it.filter(Char::isDigit).take(2) },
                        label = { Text("Due Day (1-31)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(0.9f)
                    )
                }
                OutlinedTextField(
                    value = merchant,
                    onValueChange = { merchant = it },
                    label = { Text("Provider / Merchant (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        ExpenseCategory.ESSENTIAL,
                        ExpenseCategory.WELLNESS,
                        ExpenseCategory.ENTERTAINMENT,
                        ExpenseCategory.FOOD,
                        ExpenseCategory.SHOPPING,
                        ExpenseCategory.TRAVEL,
                        ExpenseCategory.OTHER
                    ).forEach { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat.label) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amt = amount.toDoubleOrNull() ?: 0.0
                    val day = (dueDay.toIntOrNull() ?: 1).coerceIn(1, 31)
                    if (title.isNotBlank() && amt > 0.0) {
                        onSave(
                            RecurringBill(
                                title = title.trim(),
                                category = selectedCategory.key,
                                amount = amt,
                                dueDayOfMonth = day,
                                merchantName = merchant.trim(),
                                active = true,
                                lastLoggedMonthKey = ""
                            )
                        )
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = RoyalAmethyst),
                modifier = Modifier.testTag("bill_save_button")
            ) { Text("Save Bill") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EditOrAddExpenseDialog(
    currency: String,
    existingExpense: ExpenseRecord? = null,
    scannedDraft: ScannedReceiptDraft? = null,
    onDismiss: () -> Unit,
    onSave: (ExpenseRecord) -> Unit
) {
    val isEdit = existingExpense != null
    var title by remember(existingExpense, scannedDraft) {
        mutableStateOf(existingExpense?.title ?: scannedDraft?.title.orEmpty())
    }
    var amount by remember(existingExpense, scannedDraft) {
        val initialAmt = existingExpense?.originalAmount ?: scannedDraft?.originalAmount ?: 0.0
        mutableStateOf(if (initialAmt > 0.0) initialAmt.toLong().toString() else "")
    }
    var discount by remember(existingExpense, scannedDraft) {
        val initialDisc = existingExpense?.discountAmount ?: scannedDraft?.discountAmount ?: 0.0
        mutableStateOf(if (initialDisc > 0.0) initialDisc.toLong().toString() else "")
    }
    var merchant by remember(existingExpense, scannedDraft) {
        mutableStateOf(existingExpense?.merchantName ?: scannedDraft?.merchantName.orEmpty())
    }
    var note by remember(existingExpense, scannedDraft) {
        mutableStateOf(existingExpense?.note ?: scannedDraft?.note.orEmpty())
    }
    var selectedCategory by remember(existingExpense, scannedDraft) {
        val raw = existingExpense?.category ?: scannedDraft?.category ?: ExpenseCategory.FOOD.key
        mutableStateOf(ExpenseCategory.fromKey(raw))
    }
    var planned by remember(existingExpense, scannedDraft) {
        mutableStateOf(existingExpense?.planned ?: false)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = when {
                    isEdit -> "Edit Expense"
                    scannedDraft != null -> "Confirm Scanned Receipt"
                    else -> "Record Expense"
                },
                color = DeepPlum
            )
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                if (scannedDraft != null) {
                    Text(
                        text = "Extracted with Gemini Vision — verify the amount and category before saving.",
                        style = MaterialTheme.typography.labelSmall,
                        color = SageSuccess
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = !planned,
                        onClick = { planned = false },
                        label = { Text("Actual") }
                    )
                    FilterChip(
                        selected = planned,
                        onClick = { planned = true },
                        label = { Text("Planned") }
                    )
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Title") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("expense_title_input")
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = amount,
                        onValueChange = { amount = it.filter { c -> c.isDigit() || c == '.' } },
                        label = { Text("Amount ($currency)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier
                            .weight(1.1f)
                            .testTag("expense_amount_input")
                    )
                    OutlinedTextField(
                        value = discount,
                        onValueChange = { discount = it.filter { c -> c.isDigit() || c == '.' } },
                        label = { Text("Discount") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(0.9f)
                    )
                }
                OutlinedTextField(
                    value = merchant,
                    onValueChange = { merchant = it },
                    label = { Text("Merchant (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Note (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        ExpenseCategory.ESSENTIAL,
                        ExpenseCategory.FOOD,
                        ExpenseCategory.STREET_FOOD,
                        ExpenseCategory.SHOPPING,
                        ExpenseCategory.TRAVEL,
                        ExpenseCategory.WELLNESS,
                        ExpenseCategory.ENTERTAINMENT,
                        ExpenseCategory.OTHER
                    ).forEach { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat.label) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val orig = amount.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
                    val disc = (discount.toDoubleOrNull() ?: 0.0).coerceIn(0.0, orig)
                    val finalAmt = (orig - disc).coerceAtLeast(0.0)
                    if (title.isNotBlank() && orig > 0.0) {
                        val base = existingExpense ?: ExpenseRecord()
                        onSave(
                            base.copy(
                                title = title.trim(),
                                category = selectedCategory.key,
                                originalAmount = orig,
                                discountAmount = disc,
                                finalAmount = finalAmt,
                                planned = planned,
                                merchantName = merchant.trim(),
                                note = note.trim()
                            )
                        )
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = RoyalAmethyst),
                modifier = Modifier.testTag("expense_save_button")
            ) { Text(if (isEdit) "Update" else "Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

fun decodeReceiptBitmap(context: Context, uri: Uri, maxDim: Int = 1024): Bitmap? {
    return try {
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, boundsOpts)
        }
        val largest = max(boundsOpts.outWidth, boundsOpts.outHeight)
        var sampleSize = 1
        while (largest / sampleSize > maxDim) {
            sampleSize *= 2
        }
        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, decodeOpts)
        }
    } catch (_: Exception) {
        null
    }
}

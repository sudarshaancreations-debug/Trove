package com.example.ui.screens

import android.Manifest
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.PersonOutline
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.core.TroveNotificationHelper
import com.example.data.model.SubscriptionQuota
import com.example.ui.components.PorcelainCard
import com.example.ui.components.shareTextExport
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.LocalTroveColors
import com.example.ui.viewmodel.TroveDashboardState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileScreen(
    state: TroveDashboardState,
    userPhotoUrl: String?,
    themeMode: AppThemeMode,
    onChangeThemeMode: (AppThemeMode) -> Unit,
    onOpenCalendar: () -> Unit,
    onUpdateProfile: (
        displayName: String?,
        currency: String?,
        aiTone: String?,
        notificationsEnabled: Boolean?,
        privacyRedactSensitive: Boolean?
    ) -> Unit,
    onAddCardVariant: (bank: String, variant: String, type: String) -> Unit,
    onDeleteCardVariant: (String) -> Unit,
    onBuildExportJson: () -> String,
    onSignOut: () -> Unit,
    onDeleteAccountData: () -> Unit,
    subscriptionQuota: SubscriptionQuota = SubscriptionQuota(),
    onOpenPlans: () -> Unit = {}
) {
    val context = LocalContext.current
    val tc = LocalTroveColors.current
    var showAccountDialog by remember { mutableStateOf(false) }
    var showAiPrefDialog by remember { mutableStateOf(false) }
    var showCardsDialog by remember { mutableStateOf(false) }
    var showAddCardDialog by remember { mutableStateOf(false) }
    var showHelpDialog by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            onUpdateProfile(null, null, null, true, null)
            TroveNotificationHelper.postNotification(
                context = context,
                notificationId = 1001,
                title = "Saveyo Alerts Enabled",
                body = "You'll receive local alerts for upcoming calendar plans and monthly spending limits."
            )
        } else {
            onUpdateProfile(null, null, null, false, null)
            Toast.makeText(
                context,
                "Notification permission denied. You can enable it anytime in Android Settings.",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(tc.canvas),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Editorial Profile Header
        item {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Profile & Settings",
                    style = MaterialTheme.typography.headlineLarge,
                    color = tc.inkPrimary
                )
                Spacer(Modifier.height(16.dp))

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(104.dp)
                        .clip(CircleShape)
                        .border(2.dp, tc.border, CircleShape)
                        .background(tc.surface)
                ) {
                    if (!userPhotoUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = userPhotoUrl,
                            contentDescription = "User profile avatar",
                            contentScale = ContentScale.Crop,
                            placeholder = painterResource(id = R.drawable.img_avatar_botanical_1795963330044),
                            error = painterResource(id = R.drawable.img_avatar_botanical_1795963330044),
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Image(
                            painter = painterResource(id = R.drawable.img_avatar_botanical_1795963330044),
                            contentDescription = "Botanical profile medallion",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))
                Text(
                    text = state.profile.displayName.ifBlank { "Explorer" },
                    style = MaterialTheme.typography.headlineMedium,
                    color = tc.inkPrimary,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = state.profile.email.ifBlank { "AI Lifestyle & Spending Member" },
                    style = MaterialTheme.typography.bodySmall,
                    color = tc.inkMuted
                )
            }
        }

        // Plan Tier & Monthly AI Usage Quotas
        item {
            PlanUsageSummaryCard(
                quota = subscriptionQuota,
                currency = state.profile.currency,
                onOpenPlans = onOpenPlans
            )
        }

        // Main Profile Settings Card
        item {
            PorcelainCard(modifier = Modifier.fillMaxWidth()) {
                ProfileRowItem(
                    icon = Icons.Filled.PersonOutline,
                    title = "Account & Currency",
                    subtitle = "${state.profile.displayName} · Default currency: ${state.profile.currency}",
                    onClick = { showAccountDialog = true },
                    testTag = "profile_account_row"
                )
                HorizontalDivider(color = tc.border, modifier = Modifier.padding(vertical = 8.dp))

                // Appearance / Dark-Mode Theme Switcher
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.DarkMode, contentDescription = null, tint = tc.inkPrimary, modifier = Modifier.size(22.dp))
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Appearance", style = MaterialTheme.typography.titleSmall, color = tc.inkPrimary)
                            Text("Choose Light, Dark, or follow system theme", style = MaterialTheme.typography.bodySmall, color = tc.inkMuted)
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        AppThemeMode.entries.forEach { mode ->
                            FilterChip(
                                selected = themeMode == mode,
                                onClick = { onChangeThemeMode(mode) },
                                label = { Text(mode.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = tc.accentPrimary,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                                    containerColor = tc.card,
                                    labelColor = tc.inkPrimary
                                ),
                                modifier = Modifier.testTag("theme_mode_${mode.key.lowercase()}")
                            )
                        }
                    }
                }
                HorizontalDivider(color = tc.border, modifier = Modifier.padding(vertical = 8.dp))

                ProfileRowItem(
                    icon = Icons.Filled.AutoAwesome,
                    title = "AI Preferences",
                    subtitle = "Style: ${state.profile.aiTone.replace("_", " ")}",
                    onClick = { showAiPrefDialog = true },
                    testTag = "profile_ai_pref_row"
                )
                HorizontalDivider(color = tc.border, modifier = Modifier.padding(vertical = 8.dp))

                ProfileRowItem(
                    icon = Icons.Filled.CreditCard,
                    title = "Saved Bank Card Variants",
                    subtitle = "${state.cards.size} card(s) saved for instant checkout discounts",
                    onClick = { showCardsDialog = true },
                    testTag = "profile_cards_row"
                )
                HorizontalDivider(color = tc.border, modifier = Modifier.padding(vertical = 8.dp))

                ProfileRowItem(
                    icon = Icons.Filled.CalendarMonth,
                    title = "Plans & Life Calendar",
                    subtitle = "${state.calendarEvents.count { !it.completed }} upcoming plan(s)${if (state.calendarConflictIds.isNotEmpty()) " · ${state.calendarConflictIds.size} conflict" else ""}",
                    onClick = onOpenCalendar,
                    testTag = "profile_calendar_row"
                )
                HorizontalDivider(color = tc.border, modifier = Modifier.padding(vertical = 8.dp))

                // Notifications Toggle (with Android 13+ runtime permission request)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Filled.NotificationsNone, contentDescription = null, tint = tc.inkPrimary, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Notifications & Budget Alerts", style = MaterialTheme.typography.titleSmall, color = tc.inkPrimary)
                        Text("On-device alerts for upcoming plans & spending caps", style = MaterialTheme.typography.bodySmall, color = tc.inkMuted)
                    }
                    Switch(
                        checked = state.profile.notificationsEnabled,
                        onCheckedChange = { enabled ->
                            if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !TroveNotificationHelper.hasNotificationPermission(context)) {
                                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                onUpdateProfile(null, null, null, enabled, null)
                                if (enabled) {
                                    TroveNotificationHelper.postNotification(
                                        context = context,
                                        notificationId = 1001,
                                        title = "Saveyo Alerts Enabled",
                                        body = "You'll receive local alerts for upcoming calendar plans and monthly spending limits."
                                    )
                                }
                            }
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                            checkedTrackColor = tc.accentPrimary
                        )
                    )
                }
                HorizontalDivider(color = tc.border, modifier = Modifier.padding(vertical = 8.dp))

                // Privacy Redaction Toggle
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Filled.Security, contentDescription = null, tint = tc.inkPrimary, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Privacy & Sensitive Redaction", style = MaterialTheme.typography.titleSmall, color = tc.inkPrimary)
                        Text("Automatically redact phone, email, OTP & card digits before AI analysis", style = MaterialTheme.typography.bodySmall, color = tc.inkMuted)
                    }
                    Switch(
                        checked = state.profile.privacyRedactSensitive,
                        onCheckedChange = { enabled ->
                            onUpdateProfile(null, null, null, null, enabled)
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                            checkedTrackColor = tc.accentPrimary
                        )
                    )
                }
                HorizontalDivider(color = tc.border, modifier = Modifier.padding(vertical = 8.dp))

                ProfileRowItem(
                    icon = Icons.Filled.Download,
                    title = "Export My Data (JSON)",
                    subtitle = "${state.savedItems.size} saved items · ${state.expenses.size} expenses",
                    onClick = {
                        val json = onBuildExportJson()
                        shareTextExport(context, "Saveyo Data Export", json)
                    },
                    testTag = "profile_export_row"
                )
                HorizontalDivider(color = tc.border, modifier = Modifier.padding(vertical = 8.dp))

                ProfileRowItem(
                    icon = Icons.AutoMirrored.Filled.HelpOutline,
                    title = "Help & Privacy Safeguards",
                    subtitle = "How Saveyo handles estimates, discounts & permissions",
                    onClick = { showHelpDialog = true },
                    testTag = "profile_help_row"
                )
            }
        }

        // Sign Out & Account Data Deletion
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = onSignOut,
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.dp, tc.accentPrimary),
                    colors = ButtonDefaults.outlinedButtonColors(containerColor = tc.surface),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("profile_sign_out_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, tint = tc.accentPrimary, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Sign Out", color = tc.inkPrimary, fontWeight = FontWeight.SemiBold)
                }

                OutlinedButton(
                    onClick = { showDeleteConfirm = true },
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.dp, tc.alert),
                    colors = ButtonDefaults.outlinedButtonColors(containerColor = tc.alertSoft),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("profile_delete_account_button")
                ) {
                    Icon(Icons.Filled.DeleteForever, contentDescription = null, tint = tc.alert, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Delete All Account Data", color = tc.alert, fontWeight = FontWeight.SemiBold)
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }

    // Account & Currency Dialog
    if (showAccountDialog) {
        var name by remember { mutableStateOf(state.profile.displayName) }
        var currency by remember { mutableStateOf(state.profile.currency) }
        AlertDialog(
            onDismissRequest = { showAccountDialog = false },
            title = { Text("Account & Currency", color = tc.inkPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Display Name") },
                        singleLine = true
                    )
                    Text("Currency", style = MaterialTheme.typography.titleSmall, color = tc.inkPrimary)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("INR", "USD", "EUR", "GBP").forEach { code ->
                            FilterChip(
                                selected = currency == code,
                                onClick = { currency = code },
                                label = { Text(code) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = tc.accentPrimary,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                )
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateProfile(name, currency, null, null, null)
                        showAccountDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = tc.accentPrimary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showAccountDialog = false }) { Text("Cancel") } }
        )
    }

    // AI Tone Preferences Dialog
    if (showAiPrefDialog) {
        var tone by remember { mutableStateOf(state.profile.aiTone) }
        AlertDialog(
            onDismissRequest = { showAiPrefDialog = false },
            title = { Text("AI Recommendation Style", color = tc.inkPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        "BALANCED" to "Balanced — practical plans balancing savings and experiences",
                        "STRICT_SAVER" to "Strict Saver — prioritizes savings goals & lowest-cost picks",
                        "EXPLORER" to "Explorer — highlights rich travel, food & cinema ideas within budget"
                    ).forEach { (key, desc) ->
                        FilterChip(
                            selected = tone == key,
                            onClick = { tone = key },
                            label = { Text(desc) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = tc.accentSoft,
                                selectedLabelColor = tc.inkPrimary
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateProfile(null, null, tone, null, null)
                        showAiPrefDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = tc.accentPrimary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showAiPrefDialog = false }) { Text("Cancel") } }
        )
    }

    // Saved Bank Cards Dialog
    if (showCardsDialog) {
        AlertDialog(
            onDismissRequest = { showCardsDialog = false },
            title = { Text("Saved Bank Card Variants", color = tc.inkPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Used strictly for direct checkout instant discounts. No card numbers, CVV, PIN, or OTP are ever requested.",
                        style = MaterialTheme.typography.bodySmall,
                        color = tc.inkMuted
                    )
                    if (state.cards.isEmpty()) {
                        Text("No cards added yet.", style = MaterialTheme.typography.bodyMedium, color = tc.inkPrimary)
                    } else {
                        state.cards.forEach { card ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(card.displayLabel(), style = MaterialTheme.typography.bodySmall, color = tc.inkPrimary, modifier = Modifier.weight(1f))
                                IconButton(onClick = { onDeleteCardVariant(card.id) }) {
                                    Icon(Icons.Filled.DeleteOutline, contentDescription = "Remove card", tint = tc.alert)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showCardsDialog = false
                        showAddCardDialog = true
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = tc.accentPrimary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Add Card")
                }
            },
            dismissButton = { TextButton(onClick = { showCardsDialog = false }) { Text("Done") } }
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

    if (showHelpDialog) {
        AlertDialog(
            onDismissRequest = { showHelpDialog = false },
            title = { Text("Saveyo Safeguards & Help", color = tc.inkPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("• Financial estimates are user-tracked projections, never verified bank balances.", style = MaterialTheme.typography.bodySmall, color = tc.inkPrimary)
                    Text("• Card discounts cover direct checkout savings only (no cashback, rewards, EMI, or card numbers).", style = MaterialTheme.typography.bodySmall, color = tc.inkPrimary)
                    Text("• Restricted social links are never fabricated — attach a screenshot or caption and retry AI anytime.", style = MaterialTheme.typography.bodySmall, color = tc.inkPrimary)
                    Text("• External calendar writes and actual expense confirmations always require your explicit tap.", style = MaterialTheme.typography.bodySmall, color = tc.inkPrimary)
                }
            },
            confirmButton = {
                Button(
                    onClick = { showHelpDialog = false },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = tc.accentPrimary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) { Text("Got It") }
            }
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete All Cloud Data?", color = tc.alert) },
            text = {
                Text(
                    text = "This permanently removes your profile, collections, saved reels, expenses, budgets, savings goals, card variants, and calendar plans, then signs you out.",
                    style = MaterialTheme.typography.bodySmall,
                    color = tc.inkPrimary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDeleteAccountData()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = tc.alert,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                ) { Text("Delete Everything") }
            },
            dismissButton = { TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun ProfileRowItem(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    testTag: String
) {
    val tc = LocalTroveColors.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp)
            .testTag(testTag)
    ) {
        Icon(icon, contentDescription = null, tint = tc.inkPrimary, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = tc.inkPrimary)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = tc.inkMuted)
        }
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = tc.inkMuted
        )
    }
}

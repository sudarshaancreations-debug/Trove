package com.example.ui.screens

import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.DriveFileMove
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Directions
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Merge
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.domain.FinancialEngine
import com.example.data.model.CoreCategory
import com.example.data.model.ExpenseRecord
import com.example.data.model.LifeCalendarEvent
import com.example.data.model.SavedContentItem
import com.example.data.model.UserCollection
import com.example.ui.components.EditorialSegmentedPill
import com.example.ui.components.ElectricLemonButton
import com.example.ui.components.PorcelainCard
import com.example.ui.components.StatusPill
import com.example.ui.components.VerificationBadge
import com.example.ui.components.openExternalCalendarInsert
import com.example.ui.components.openExternalUrl
import com.example.ui.components.openGoogleMapsDirections
import com.example.ui.components.openGoogleMapsSearch
import com.example.ui.theme.adaptive.AmberEstimate
import com.example.ui.theme.adaptive.AmberSoft
import com.example.ui.theme.adaptive.DeepPlum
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

@Composable
fun CollectionsScreen(
    state: TroveDashboardState,
    initialCollectionId: String?,
    initialSelectedItem: SavedContentItem?,
    categoryActionState: AiTaskState<String>,
    retryingItemId: String?,
    onClearInitialNavigation: () -> Unit,
    onCreateCollection: (name: String, desc: String, instructions: String) -> Unit,
    onEditCollection: (id: String, name: String, desc: String, instructions: String) -> Unit,
    onMergeCollection: (sourceId: String, target: UserCollection) -> Unit,
    onDeleteCollection: (String) -> Unit,
    onUpdateItem: (itemId: String, updated: SavedContentItem) -> Unit,
    onRetryItemAnalysis: (item: SavedContentItem, extraNotes: String, bitmap: Bitmap?) -> Unit,
    onMoveItem: (itemId: String, target: UserCollection) -> Unit,
    onDeleteItem: (String) -> Unit,
    onRunCategoryAction: (SavedContentItem) -> Unit,
    onResetCategoryAction: () -> Unit,
    onAddPlannedExpense: (ExpenseRecord) -> Unit,
    onAddCalendarEvent: (LifeCalendarEvent) -> Unit,
    onPinToTasteClub: (SavedContentItem) -> Unit
) {
    var selectedSegment by remember { mutableIntStateOf(0) } // 0 = Smart Folders (Core), 1 = My Folders (Custom)
    var searchQuery by remember { mutableStateOf("") }
    var activeCollectionId by remember(initialCollectionId) { mutableStateOf(initialCollectionId) }
    var activeItemId by remember(initialSelectedItem) { mutableStateOf(initialSelectedItem?.id) }

    var showCreateDialog by remember { mutableStateOf(false) }
    var editingCollection by remember { mutableStateOf<UserCollection?>(null) }
    var mergingCollection by remember { mutableStateOf<UserCollection?>(null) }

    val activeItem = state.savedItems.firstOrNull { it.id == activeItemId }
    val activeCollection = state.collections.firstOrNull { it.id == activeCollectionId }

    // Handle system back cleanly when inside item detail or collection folder
    BackHandler(enabled = activeItem != null || activeCollection != null) {
        if (activeItem != null) {
            activeItemId = null
            onResetCategoryAction()
            onClearInitialNavigation()
        } else {
            activeCollectionId = null
            onClearInitialNavigation()
        }
    }

    if (activeItem != null) {
        SavedItemDetailView(
            item = activeItem,
            state = state,
            categoryActionState = categoryActionState,
            isRetryingAnalysis = retryingItemId == activeItem.id,
            onBack = {
                activeItemId = null
                onResetCategoryAction()
                onClearInitialNavigation()
            },
            onUpdateItem = { updated -> onUpdateItem(activeItem.id, updated) },
            onRetryAnalysis = { extraNotes -> onRetryItemAnalysis(activeItem, extraNotes, null) },
            onRunCategoryAction = { onRunCategoryAction(activeItem) },
            onMoveItem = { target -> onMoveItem(activeItem.id, target) },
            onDeleteItem = {
                onDeleteItem(activeItem.id)
                activeItemId = null
            },
            onAddPlannedExpense = onAddPlannedExpense,
            onAddCalendarEvent = onAddCalendarEvent,
            onPinToTasteClub = { onPinToTasteClub(activeItem) }
        )
        return
    }

    val visibleCollections = remember(state.collections, selectedSegment, searchQuery) {
        val base = if (selectedSegment == 0) {
            state.collections.filter { it.coreCollection }
        } else {
            state.collections.filter { !it.coreCollection }
        }
        if (searchQuery.isBlank()) base
        else base.filter {
            it.name.contains(searchQuery, ignoreCase = true) ||
                it.description.contains(searchQuery, ignoreCase = true)
        }
    }

    val filteredItems = remember(state.savedItems, activeCollectionId, searchQuery) {
        state.savedItems.filter { item ->
            val colMatch = activeCollectionId == null ||
                item.primaryCollectionId == activeCollectionId ||
                (activeCollection != null && item.secondaryCategories.any { it.equals(activeCollection.categoryKey, ignoreCase = true) })
            val queryMatch = searchQuery.isBlank() ||
                item.title.contains(searchQuery, ignoreCase = true) ||
                item.summary.contains(searchQuery, ignoreCase = true) ||
                item.tags.any { it.contains(searchQuery, ignoreCase = true) } ||
                item.entities.any { it.name.contains(searchQuery, ignoreCase = true) }
            colMatch && queryMatch
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(PorcelainBeige),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Editorial Header
        item {
            if (activeCollection != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    IconButton(
                        onClick = {
                            activeCollectionId = null
                            onClearInitialNavigation()
                        }
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back to collections",
                            tint = DeepPlum
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = activeCollection.name,
                            style = MaterialTheme.typography.headlineMedium,
                            color = DeepPlum
                        )
                        if (activeCollection.description.isNotBlank()) {
                            Text(
                                text = activeCollection.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MutedPlum
                            )
                        }
                    }
                    IconButton(onClick = { editingCollection = activeCollection }) {
                        Icon(Icons.Filled.Edit, contentDescription = "Edit collection", tint = RoyalAmethyst)
                    }
                }
            } else {
                Text(
                    text = "Collections",
                    style = MaterialTheme.typography.headlineLarge,
                    color = DeepPlum,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // Segmented Pill ("Smart Folders" | "My Folders" — matching user reference)
        if (activeCollection == null) {
            item {
                EditorialSegmentedPill(
                    options = listOf("Smart Folders", "My Folders"),
                    selectedIndex = selectedSegment,
                    onSelect = { selectedSegment = it }
                )
            }
        }

        // Search Bar
        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Filter folders, tags, or extracted entities...") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = MutedPlum) },
                singleLine = true,
                shape = RoundedCornerShape(50),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = PorcelainSurface,
                    unfocusedContainerColor = PorcelainSurface,
                    focusedBorderColor = RoyalAmethyst,
                    unfocusedBorderColor = SandBorder
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("collections_search_input")
            )
        }

        if (activeCollection == null) {
            // Folder List matching user reference
            if (visibleCollections.isEmpty()) {
                item {
                    PorcelainCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = if (selectedSegment == 1) "No custom folders yet" else "No matching folders",
                            style = MaterialTheme.typography.titleMedium,
                            color = DeepPlum
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Create a custom folder with your own AI extraction instructions.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MutedPlum
                        )
                    }
                }
            } else {
                items(visibleCollections, key = { it.id }) { col ->
                    val count = state.savedItems.count {
                        it.primaryCollectionId == col.id ||
                            it.secondaryCategories.any { sec -> sec.equals(col.categoryKey, ignoreCase = true) }
                    }
                    PorcelainCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("collection_card_${col.categoryKey.lowercase()}"),
                        onClick = { activeCollectionId = col.id }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(HeatherSoft)
                            ) {
                                Icon(
                                    imageVector = categoryIcon(col.categoryKey),
                                    contentDescription = null,
                                    tint = RoyalAmethyst,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = col.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = DeepPlum
                                )
                                Text(
                                    text = col.description.ifBlank {
                                        if (col.customAiInstructions.isNotBlank()) "AI: ${col.customAiInstructions}" else "Organized by AI"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MutedPlum,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = "$count",
                                style = MaterialTheme.typography.titleSmall,
                                color = MutedPlum
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = "Open folder",
                                tint = MutedPlum
                            )
                        }
                        if (!col.coreCollection) {
                            Spacer(Modifier.height(8.dp))
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                TextButton(
                                    onClick = { editingCollection = col },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                ) {
                                    Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(15.dp), tint = RoyalAmethyst)
                                    Spacer(Modifier.width(4.dp))
                                    Text("Rename / AI Rules", color = RoyalAmethyst, style = MaterialTheme.typography.labelSmall)
                                }
                                TextButton(
                                    onClick = { mergingCollection = col },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                ) {
                                    Icon(Icons.Filled.Merge, contentDescription = null, modifier = Modifier.size(15.dp), tint = DeepPlum)
                                    Spacer(Modifier.width(4.dp))
                                    Text("Merge", color = DeepPlum, style = MaterialTheme.typography.labelSmall)
                                }
                                TextButton(
                                    onClick = { onDeleteCollection(col.id) },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                ) {
                                    Icon(Icons.Filled.DeleteOutline, contentDescription = null, modifier = Modifier.size(15.dp), tint = TerracottaAlert)
                                    Spacer(Modifier.width(4.dp))
                                    Text("Delete", color = TerracottaAlert, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }
            }

            // "+ New Smart Folder" button matching user reference
            item {
                OutlinedButton(
                    onClick = { showCreateDialog = true },
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.dp, RoyalAmethyst),
                    colors = ButtonDefaults.outlinedButtonColors(containerColor = PorcelainSurface),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("new_custom_collection_button")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, tint = RoyalAmethyst)
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "New Custom Collection",
                        style = MaterialTheme.typography.labelLarge,
                        color = DeepPlum
                    )
                }
            }
        }

        // Saved Items List (either inside selected collection or matching search)
        if (activeCollection != null || searchQuery.isNotBlank()) {
            item {
                Text(
                    text = if (activeCollection != null) "Saved Items (${filteredItems.size})" else "Matching Items (${filteredItems.size})",
                    style = MaterialTheme.typography.titleLarge,
                    color = DeepPlum
                )
            }
            if (filteredItems.isEmpty()) {
                item {
                    PorcelainCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "No saved content in this folder yet.",
                            style = MaterialTheme.typography.titleSmall,
                            color = DeepPlum
                        )
                        Text(
                            text = "Use the center + Add button to import reels, links, screenshots, or notes.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MutedPlum
                        )
                    }
                }
            } else {
                items(filteredItems, key = { it.id }) { item ->
                    val bestDeal = FinancialEngine.findBestDiscountForItem(
                        userCards = state.cards,
                        merchantName = item.merchantName,
                        estimatedCost = item.estimatedCost
                    )
                    PorcelainCard(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { activeItemId = item.id }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = DeepPlum,
                                modifier = Modifier.weight(1f),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.width(8.dp))
                            VerificationBadge(verified = !item.costIsEstimate && item.analysisStatus == "ANALYZED")
                        }
                        if (activeCollection != null && item.primaryCollectionId != activeCollection.id) {
                            Spacer(Modifier.height(4.dp))
                            StatusPill(
                                text = "Linked from ${CoreCategory.fromKey(item.primaryCategory).displayName}",
                                backgroundColor = PorcelainSurface,
                                contentColor = RoyalAmethyst
                            )
                        }
                        if (item.summary.isNotBlank()) {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = item.summary,
                                style = MaterialTheme.typography.bodySmall,
                                color = MutedPlum,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val costText = if (item.estimatedCost > 0) {
                                "Est. ${FinancialEngine.formatCurrency(item.estimatedCost, state.profile.currency)}"
                            } else "Info / Inspiration"
                            StatusPill(
                                text = costText,
                                backgroundColor = HeatherSoft,
                                contentColor = RoyalAmethyst
                            )
                            if (bestDeal != null) {
                                StatusPill(
                                    text = "Save ${FinancialEngine.formatCurrency(bestDeal.discountAmount, state.profile.currency)} w/ ${bestDeal.card.bankName}",
                                    backgroundColor = ElectricLemonSoft,
                                    contentColor = DeepPlum
                                )
                            } else if (item.entities.isNotEmpty()) {
                                Text(
                                    text = "${item.entities.size} entities",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MutedPlum
                                )
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }

    // Create Custom Collection Dialog (PRD 4.6)
    if (showCreateDialog) {
        CollectionEditorDialog(
            title = "New Custom Collection",
            initialName = "",
            initialDescription = "",
            initialInstructions = "",
            onDismiss = { showCreateDialog = false },
            onSave = { name, desc, instr ->
                onCreateCollection(name, desc, instr)
                showCreateDialog = false
            }
        )
    }

    editingCollection?.let { col ->
        CollectionEditorDialog(
            title = "Edit Collection",
            initialName = col.name,
            initialDescription = col.description,
            initialInstructions = col.customAiInstructions,
            onDismiss = { editingCollection = null },
            onSave = { name, desc, instr ->
                onEditCollection(col.id, name, desc, instr)
                editingCollection = null
            }
        )
    }

    mergingCollection?.let { source ->
        val targets = state.collections.filter { it.id != source.id }
        AlertDialog(
            onDismissRequest = { mergingCollection = null },
            title = { Text("Merge \"${source.name}\" into...", color = DeepPlum) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "All items in ${source.name} will move to the chosen folder, and ${source.name} will be removed.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MutedPlum
                    )
                    targets.forEach { target ->
                        OutlinedButton(
                            onClick = {
                                onMergeCollection(source.id, target)
                                mergingCollection = null
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(target.name, color = DeepPlum)
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { mergingCollection = null }) { Text("Cancel") }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SavedItemDetailView(
    item: SavedContentItem,
    state: TroveDashboardState,
    categoryActionState: AiTaskState<String>,
    isRetryingAnalysis: Boolean,
    onBack: () -> Unit,
    onUpdateItem: (SavedContentItem) -> Unit,
    onRetryAnalysis: (extraNotes: String) -> Unit,
    onRunCategoryAction: () -> Unit,
    onMoveItem: (UserCollection) -> Unit,
    onDeleteItem: () -> Unit,
    onAddPlannedExpense: (ExpenseRecord) -> Unit,
    onAddCalendarEvent: (LifeCalendarEvent) -> Unit,
    onPinToTasteClub: () -> Unit
) {
    val context = LocalContext.current
    val currency = state.profile.currency
    val bestDiscount = remember(state.cards, item) {
        FinancialEngine.findBestDiscountForItem(state.cards, item.merchantName, item.estimatedCost)
    }
    var showMoveDialog by remember { mutableStateOf(false) }
    var showEditDialog by remember { mutableStateOf(false) }
    var showRetryDialog by remember { mutableStateOf(false) }
    var showScheduleDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(PorcelainBeige),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = DeepPlum)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = CoreCategory.fromKey(item.primaryCategory).displayName,
                        style = MaterialTheme.typography.labelMedium,
                        color = RoyalAmethyst
                    )
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.headlineSmall,
                        color = DeepPlum
                    )
                }
                IconButton(
                    onClick = { showEditDialog = true },
                    modifier = Modifier.testTag("item_detail_edit_button")
                ) {
                    Icon(Icons.Filled.Edit, contentDescription = "Edit item", tint = DeepPlum)
                }
                IconButton(onClick = { showMoveDialog = true }) {
                    Icon(Icons.AutoMirrored.Filled.DriveFileMove, contentDescription = "Move item", tint = RoyalAmethyst)
                }
                IconButton(onClick = onDeleteItem) {
                    Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete item", tint = TerracottaAlert)
                }
            }
        }

        // Core Summary + Verification + Source Link + Retry AI Analysis
        item {
            PorcelainCard(modifier = Modifier.fillMaxWidth()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    VerificationBadge(verified = !item.costIsEstimate && item.analysisStatus == "ANALYZED")
                    if (item.estimatedCost > 0) {
                        StatusPill(
                            text = "Est. ${FinancialEngine.formatCurrency(item.estimatedCost, currency)}",
                            backgroundColor = HeatherSoft,
                            contentColor = RoyalAmethyst
                        )
                    }
                    val fitsBudget = item.estimatedCost <= state.safeToSpend.safeToSpend
                    if (item.estimatedCost > 0) {
                        StatusPill(
                            text = if (fitsBudget) "Fits Safe-to-Spend" else "Above Safe-to-Spend",
                            backgroundColor = if (fitsBudget) SageSoft else TerracottaSoft,
                            contentColor = if (fitsBudget) SageSuccess else TerracottaAlert
                        )
                    }
                    item.secondaryCategories.forEach { sec ->
                        StatusPill(
                            text = CoreCategory.fromKey(sec).displayName,
                            backgroundColor = PorcelainCard,
                            contentColor = MutedPlum
                        )
                    }
                }
                if (item.summary.isNotBlank()) {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = item.summary,
                        style = MaterialTheme.typography.bodyMedium,
                        color = DeepPlum
                    )
                }
                if (item.accessLimitationNote.isNotBlank() || item.analysisStatus == "FAILED" || item.analysisStatus == "LIMITED_ACCESS") {
                    Spacer(Modifier.height(10.dp))
                    Surface(
                        color = AmberSoft,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = item.accessLimitationNote.ifBlank {
                                    "Previous AI extraction was incomplete or restricted. Add caption/notes and retry Gemini analysis."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = AmberEstimate
                            )
                            Spacer(Modifier.height(8.dp))
                            Button(
                                onClick = { showRetryDialog = true },
                                enabled = !isRetryingAnalysis,
                                colors = ButtonDefaults.buttonColors(containerColor = RoyalAmethyst),
                                shape = RoundedCornerShape(50),
                                modifier = Modifier.testTag("item_retry_ai_button")
                            ) {
                                if (isRetryingAnalysis) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                }
                                Spacer(Modifier.width(6.dp))
                                Text(if (isRetryingAnalysis) "Re-analyzing..." else "Retry AI Analysis")
                            }
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (item.sourceUrl.isNotBlank()) {
                        OutlinedButton(
                            onClick = { openExternalUrl(context, item.sourceUrl) },
                            shape = RoundedCornerShape(50)
                        ) {
                            Icon(Icons.Filled.Link, contentDescription = null, modifier = Modifier.size(16.dp), tint = RoyalAmethyst)
                            Spacer(Modifier.width(6.dp))
                            Text("Open Original Source", color = RoyalAmethyst)
                        }
                    }
                    if (item.analysisStatus == "ANALYZED") {
                        OutlinedButton(
                            onClick = { showRetryDialog = true },
                            enabled = !isRetryingAnalysis,
                            shape = RoundedCornerShape(50)
                        ) {
                            Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp), tint = DeepPlum)
                            Spacer(Modifier.width(6.dp))
                            Text(if (isRetryingAnalysis) "Re-analyzing..." else "Re-analyze", color = DeepPlum)
                        }
                    }
                }
            }
        }

        // Movies OTT / Showtimes Card (PRD 4.4)
        if (item.ottOrChannel.isNotBlank() || item.primaryCategory == CoreCategory.MOVIES.key) {
            item {
                PorcelainCard(modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Movie, contentDescription = null, tint = RoyalAmethyst, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Watch & Showtime Info", style = MaterialTheme.typography.titleMedium, color = DeepPlum)
                    }
                    Spacer(Modifier.height(6.dp))
                    if (item.ottOrChannel.isNotBlank()) {
                        StatusPill(
                            text = "Platform / Channel: ${item.ottOrChannel}",
                            backgroundColor = HeatherSoft,
                            contentColor = RoyalAmethyst
                        )
                        Spacer(Modifier.height(6.dp))
                    }
                    Text(
                        text = "Showtimes and OTT catalog availability change frequently — verify live listings before booking.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MutedPlum
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = {
                            val q = Uri.encode("${item.title} showtimes bookmyshow ott streaming")
                            openExternalUrl(context, "https://www.google.com/search?q=$q")
                        },
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, RoyalAmethyst),
                        modifier = Modifier.testTag("movie_check_showtimes_button")
                    ) {
                        Text("Check Live Showtimes & OTT", color = RoyalAmethyst)
                    }
                }
            }
        }

        // Fashion & Shopping Price Comparison Card (PRD 4.3)
        if (item.primaryCategory == CoreCategory.FASHION_SHOPPING.key || item.merchantName.isNotBlank()) {
            item {
                PorcelainCard(modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.ShoppingBag, contentDescription = null, tint = RoyalAmethyst, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Shop & Compare Prices", style = MaterialTheme.typography.titleMedium, color = DeepPlum)
                    }
                    if (item.merchantName.isNotBlank()) {
                        Spacer(Modifier.height(6.dp))
                        StatusPill(
                            text = "Merchant: ${item.merchantName}",
                            backgroundColor = ElectricLemonSoft,
                            contentColor = DeepPlum
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = {
                            val q = Uri.encode("${item.title} ${item.merchantName} price compare India")
                            openExternalUrl(context, "https://www.google.com/search?tbm=shop&q=$q")
                        },
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, RoyalAmethyst),
                        modifier = Modifier.testTag("shopping_compare_prices_button")
                    ) {
                        Text("Compare Prices Online", color = RoyalAmethyst)
                    }
                }
            }
        }

        // Google Maps & Directions Actions (Travel, Street Food, Movies, Attractions)
        if (item.locationName.isNotBlank()) {
            item {
                PorcelainCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Location & Google Maps",
                        style = MaterialTheme.typography.titleMedium,
                        color = DeepPlum
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = item.locationName,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MutedPlum
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = { openGoogleMapsSearch(context, item.locationName) },
                            colors = ButtonDefaults.buttonColors(containerColor = RoyalAmethyst),
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.Map, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Explore Map")
                        }
                        OutlinedButton(
                            onClick = { openGoogleMapsDirections(context, item.locationName) },
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.Directions, contentDescription = null, modifier = Modifier.size(16.dp), tint = DeepPlum)
                            Spacer(Modifier.width(6.dp))
                            Text("Directions", color = DeepPlum)
                        }
                    }
                }
            }
        }

        // Instant Card Discount Match Card (PRD 6.4)
        if (bestDiscount != null) {
            item {
                PorcelainCard(
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = ElectricLemonSoft
                ) {
                    Text(
                        text = "Best Instant Card Discount Matched",
                        style = MaterialTheme.typography.titleSmall,
                        color = DeepPlum
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "${bestDiscount.card.displayLabel()} on ${bestDiscount.offer.merchant}: ${bestDiscount.offer.discountPercent.toInt()}% off (cap ${FinancialEngine.formatCurrency(bestDiscount.offer.maxDiscountCap, currency)})",
                        style = MaterialTheme.typography.bodySmall,
                        color = DeepPlum
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Payable: ${FinancialEngine.formatCurrency(bestDiscount.finalPayable, currency)} (Save ${FinancialEngine.formatCurrency(bestDiscount.discountAmount, currency)})",
                        style = MaterialTheme.typography.titleMedium,
                        color = RoyalAmethyst,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Quick Financial & Calendar Actions
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = {
                        val orig = item.estimatedCost.coerceAtLeast(0.0)
                        val disc = bestDiscount?.discountAmount ?: 0.0
                        val finalAmt = (orig - disc).coerceAtLeast(0.0)
                        onAddPlannedExpense(
                            ExpenseRecord(
                                title = item.title,
                                category = CoreCategory.fromKey(item.primaryCategory).expenseCategory,
                                originalAmount = orig,
                                discountAmount = disc,
                                finalAmount = finalAmt,
                                appliedCardLabel = bestDiscount?.card?.displayLabel().orEmpty(),
                                planned = true,
                                linkedItemId = item.id,
                                merchantName = item.merchantName,
                                note = "Planned from Saveyo collection"
                            )
                        )
                    },
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalAmethyst),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.AccountBalanceWallet, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Plan Expense", maxLines = 1)
                }
                OutlinedButton(
                    onClick = { showScheduleDialog = true },
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.dp, RoyalAmethyst),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp), tint = RoyalAmethyst)
                    Spacer(Modifier.width(6.dp))
                    Text("Schedule", color = RoyalAmethyst, maxLines = 1)
                }
            }

            val eligibleForTasteClub = item.primaryCategory in listOf(
                CoreCategory.FOOD_RECIPES.key,
                CoreCategory.STREET_FOOD.key,
                CoreCategory.TRAVEL.key
            ) || item.locationName.isNotBlank()
            if (eligibleForTasteClub) {
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = onPinToTasteClub,
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.dp, RoyalAmethyst),
                    colors = ButtonDefaults.outlinedButtonColors(containerColor = PorcelainSurface),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("pin_to_taste_club_button")
                ) {
                    Icon(Icons.Filled.Restaurant, contentDescription = "Pin to Taste Club", modifier = Modifier.size(16.dp), tint = RoyalAmethyst)
                    Spacer(Modifier.width(6.dp))
                    Text("Pin to Taste Club Food Map (Want to Try)", color = DeepPlum, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        // Travel Cost Breakdown (PRD 4.1)
        if (item.costBreakdown.isNotEmpty()) {
            item {
                PorcelainCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Estimated Cost Breakdown", style = MaterialTheme.typography.titleMedium, color = DeepPlum)
                    Spacer(Modifier.height(8.dp))
                    item.costBreakdown.forEach { (label, amount) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 3.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(label, style = MaterialTheme.typography.bodyMedium, color = MutedPlum)
                            Text(
                                FinancialEngine.formatCurrency(amount, currency),
                                style = MaterialTheme.typography.titleSmall,
                                color = DeepPlum
                            )
                        }
                    }
                }
            }
        }

        // Recipe Ingredients & Cooking Steps (PRD 4.2)
        if (item.ingredients.isNotEmpty() || item.preparationSteps.isNotEmpty()) {
            item {
                PorcelainCard(modifier = Modifier.fillMaxWidth()) {
                    if (item.ingredients.isNotEmpty()) {
                        Text("Ingredients", style = MaterialTheme.typography.titleMedium, color = DeepPlum)
                        Spacer(Modifier.height(6.dp))
                        item.ingredients.forEach { ing ->
                            Text("• $ing", style = MaterialTheme.typography.bodySmall, color = DeepPlum)
                        }
                    }
                    if (item.preparationSteps.isNotEmpty()) {
                        Spacer(Modifier.height(10.dp))
                        Text("Preparation Steps", style = MaterialTheme.typography.titleMedium, color = DeepPlum)
                        Spacer(Modifier.height(6.dp))
                        item.preparationSteps.forEachIndexed { idx, step ->
                            Text("${idx + 1}. $step", style = MaterialTheme.typography.bodySmall, color = MutedPlum)
                            Spacer(Modifier.height(3.dp))
                        }
                    }
                }
            }
        }

        // Multi-Entity List (PRD 3.2)
        if (item.entities.isNotEmpty()) {
            item {
                PorcelainCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Extracted Entities (${item.entities.size})", style = MaterialTheme.typography.titleMedium, color = DeepPlum)
                    Spacer(Modifier.height(8.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        item.entities.forEach { entity ->
                            Surface(
                                color = PorcelainCard,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, SandBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(entity.name, style = MaterialTheme.typography.titleSmall, color = DeepPlum)
                                            Spacer(Modifier.width(6.dp))
                                            VerificationBadge(verified = entity.verified)
                                        }
                                        Text(
                                            text = "${entity.entityType}${if (entity.detail.isNotBlank()) " · ${entity.detail}" else ""}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MutedPlum
                                        )
                                    }
                                    if (entity.locationQuery.isNotBlank()) {
                                        IconButton(onClick = { openGoogleMapsSearch(context, entity.locationQuery) }) {
                                            Icon(Icons.Filled.Map, contentDescription = "Open entity on Google Maps", tint = RoyalAmethyst)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Actionable Steps & Affordable Alternatives
        if (item.actionableSteps.isNotEmpty() || item.alternatives.isNotEmpty()) {
            item {
                PorcelainCard(modifier = Modifier.fillMaxWidth()) {
                    if (item.actionableSteps.isNotEmpty()) {
                        Text("Practical Next Steps", style = MaterialTheme.typography.titleMedium, color = DeepPlum)
                        Spacer(Modifier.height(6.dp))
                        item.actionableSteps.forEachIndexed { idx, step ->
                            Text("${idx + 1}. $step", style = MaterialTheme.typography.bodySmall, color = DeepPlum)
                        }
                    }
                    if (item.alternatives.isNotEmpty()) {
                        Spacer(Modifier.height(10.dp))
                        Text("Budget-Friendly Alternatives", style = MaterialTheme.typography.titleMedium, color = SageSuccess)
                        Spacer(Modifier.height(6.dp))
                        item.alternatives.forEach { alt ->
                            Text("• $alt", style = MaterialTheme.typography.bodySmall, color = MutedPlum)
                        }
                    }
                }
            }
        }

        // Tags
        if (item.tags.isNotEmpty()) {
            item {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    item.tags.forEach { tag ->
                        StatusPill(text = "#$tag", backgroundColor = PorcelainSurface, contentColor = MutedPlum)
                    }
                }
            }
        }

        // Category-Specific AI Deep Action Button (PRD 2.4 & 4.x)
        item {
            val actionTitle = when (CoreCategory.fromKey(item.primaryCategory)) {
                CoreCategory.TRAVEL -> "Generate Full Trip Itinerary & Budget"
                CoreCategory.FOOD_RECIPES -> "Generate Grocery List & Cooking Guide"
                CoreCategory.FASHION_SHOPPING -> "Check Budget Fit & Smart Alternatives"
                CoreCategory.MOVIES -> "Plan Movie Night & OTT/Ticket Guide"
                CoreCategory.STREET_FOOD -> "Build Nearby Street Food Trail"
                CoreCategory.WELLNESS -> "Build Wellness Routine & Budget Plan"
                CoreCategory.CUSTOM -> "Run Custom Collection AI Action"
            }
            ElectricLemonButton(
                text = if (categoryActionState is AiTaskState.Loading) "Generating AI Plan..." else actionTitle,
                onClick = onRunCategoryAction,
                enabled = categoryActionState !is AiTaskState.Loading,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("run_category_ai_action_button")
            )
            Spacer(Modifier.height(10.dp))
            when (categoryActionState) {
                is AiTaskState.Loading -> {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), color = RoyalAmethyst, strokeWidth = 2.dp)
                        Spacer(Modifier.width(10.dp))
                        Text("Crafting personalized plan...", style = MaterialTheme.typography.bodySmall, color = MutedPlum)
                    }
                }

                is AiTaskState.Success -> {
                    PorcelainCard(modifier = Modifier.fillMaxWidth()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = RoyalAmethyst, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Saveyo AI Plan", style = MaterialTheme.typography.titleMedium, color = DeepPlum)
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(categoryActionState.data, style = MaterialTheme.typography.bodySmall, color = DeepPlum)
                    }
                }

                is AiTaskState.Error -> {
                    Text(categoryActionState.message, style = MaterialTheme.typography.bodySmall, color = TerracottaAlert)
                }

                AiTaskState.Idle -> Unit
            }
            Spacer(Modifier.height(20.dp))
        }
    }

    if (showMoveDialog) {
        AlertDialog(
            onDismissRequest = { showMoveDialog = false },
            title = { Text("Move to Collection", color = DeepPlum) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    state.collections.forEach { col ->
                        OutlinedButton(
                            onClick = {
                                onMoveItem(col)
                                showMoveDialog = false
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(col.name, color = DeepPlum)
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = { showMoveDialog = false }) { Text("Cancel") } }
        )
    }

    if (showScheduleDialog) {
        var dateIso by remember { mutableStateOf(FinancialEngine.todayIso()) }
        var timeSlot by remember { mutableStateOf("18:30") }
        AlertDialog(
            onDismissRequest = { showScheduleDialog = false },
            title = { Text("Schedule on Life Calendar", color = DeepPlum) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = dateIso,
                        onValueChange = { dateIso = it },
                        label = { Text("Date (YYYY-MM-DD)") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = timeSlot,
                        onValueChange = { timeSlot = it },
                        label = { Text("Time (e.g. 18:30)") },
                        singleLine = true
                    )
                    Text(
                        text = "Est. budget impact: ${FinancialEngine.formatCurrency(item.estimatedCost, currency)}. External device calendar export is optional and requires your confirmation.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MutedPlum
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onAddCalendarEvent(
                            LifeCalendarEvent(
                                title = item.title,
                                category = item.primaryCategory,
                                dateIso = dateIso,
                                timeSlot = timeSlot,
                                locationName = item.locationName,
                                estimatedCost = item.estimatedCost,
                                linkedItemId = item.id,
                                notes = item.summary.take(250)
                            )
                        )
                        showScheduleDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalAmethyst)
                ) {
                    Text("Save to Calendar")
                }
            },
            dismissButton = {
                Row {
                    TextButton(
                        onClick = {
                            openExternalCalendarInsert(
                                context = context,
                                title = item.title,
                                dateIso = dateIso,
                                location = item.locationName,
                                notes = item.summary
                            )
                        }
                    ) {
                        Text("Export External", color = RoyalAmethyst)
                    }
                    TextButton(onClick = { showScheduleDialog = false }) { Text("Cancel") }
                }
            }
        )
    }

    if (showEditDialog) {
        var title by remember(item) { mutableStateOf(item.title) }
        var summary by remember(item) { mutableStateOf(item.summary) }
        var costText by remember(item) {
            mutableStateOf(if (item.estimatedCost > 0) item.estimatedCost.toLong().toString() else "")
        }
        var location by remember(item) { mutableStateOf(item.locationName) }
        var merchant by remember(item) { mutableStateOf(item.merchantName) }
        var ott by remember(item) { mutableStateOf(item.ottOrChannel) }
        var tagsText by remember(item) { mutableStateOf(item.tags.joinToString(", ")) }

        AlertDialog(
            onDismissRequest = { showEditDialog = false },
            title = { Text("Edit Saved Item", color = DeepPlum) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = summary, onValueChange = { summary = it }, label = { Text("Summary") }, minLines = 2, maxLines = 3, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedTextField(
                            value = costText,
                            onValueChange = { costText = it.filter { c -> c.isDigit() || c == '.' } },
                            label = { Text("Est. Cost ($currency)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(value = location, onValueChange = { location = it }, label = { Text("Location") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedTextField(value = merchant, onValueChange = { merchant = it }, label = { Text("Merchant") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = ott, onValueChange = { ott = it }, label = { Text("OTT / Channel") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    OutlinedTextField(value = tagsText, onValueChange = { tagsText = it }, label = { Text("Tags (comma separated)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val updated = item.copy(
                            title = title.ifBlank { item.title },
                            summary = summary,
                            estimatedCost = costText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0,
                            locationName = location,
                            merchantName = merchant,
                            ottOrChannel = ott,
                            tags = tagsText.split(",").map { it.trim().lowercase() }.filter { it.isNotBlank() }
                        )
                        onUpdateItem(updated)
                        showEditDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalAmethyst)
                ) { Text("Save Changes") }
            },
            dismissButton = {
                TextButton(onClick = { showEditDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showRetryDialog) {
        var extraNotes by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showRetryDialog = false },
            title = { Text("Retry AI Analysis", color = DeepPlum) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Add any pasted caption, menu price, or context to improve Gemini extraction for this item (optional).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MutedPlum
                    )
                    OutlinedTextField(
                        value = extraNotes,
                        onValueChange = { extraNotes = it },
                        label = { Text("Additional caption / notes") },
                        minLines = 3,
                        maxLines = 5,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onRetryAnalysis(extraNotes)
                        showRetryDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalAmethyst)
                ) { Text("Run Gemini") }
            },
            dismissButton = {
                TextButton(onClick = { showRetryDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun CollectionEditorDialog(
    title: String,
    initialName: String,
    initialDescription: String,
    initialInstructions: String,
    onDismiss: () -> Unit,
    onSave: (String, String, String) -> Unit
) {
    var name by remember { mutableStateOf(initialName) }
    var description by remember { mutableStateOf(initialDescription) }
    var instructions by remember { mutableStateOf(initialInstructions) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, color = DeepPlum) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Collection Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Short Description") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = instructions,
                    onValueChange = { instructions = it },
                    label = { Text("Custom AI Extraction Instructions") },
                    placeholder = { Text("e.g., Extract book author, price, and library availability") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isNotBlank()) onSave(name, description, instructions)
                },
                colors = ButtonDefaults.buttonColors(containerColor = RoyalAmethyst)
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

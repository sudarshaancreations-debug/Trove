package com.example.ui.screens.taste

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BookmarkAdded
import androidx.compose.material.icons.filled.CompareArrows
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FormatListNumbered
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TravelExplore
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import com.example.core.TasteShareCard
import com.example.data.domain.FinancialEngine
import com.example.data.model.AiPalateSuggestion
import com.example.data.model.CityLeaderboardEntry
import com.example.data.model.CommunityTastePost
import com.example.data.model.CuratedFoodList
import com.example.data.model.ExpenseCategory
import com.example.data.model.ExpenseRecord
import com.example.data.model.FoodSpotRank
import com.example.data.model.FoodVisitStatus
import com.example.data.model.GroundedResearchMode
import com.example.data.model.GroundedResearchState
import com.example.data.model.TasteComment
import com.example.data.model.TasteSentimentTier
import com.example.ui.components.EditorialSegmentedPill
import com.example.ui.components.ElectricLemonButton
import com.example.ui.components.GroundedResearchCard
import com.example.ui.components.PorcelainCard
import com.example.ui.components.StatusPill
import com.example.ui.components.openGoogleMapsSearch
import com.example.ui.theme.LocalTroveColors
import com.example.ui.viewmodel.AiTaskState
import com.example.ui.viewmodel.TasteClubUiState
import kotlinx.coroutines.flow.Flow
import java.util.Locale

@Composable
fun TasteClubScreen(
    state: TasteClubUiState,
    currentUserId: String,
    authorDisplayName: String,
    safeToSpend: Double,
    currency: String,
    palateAiState: AiTaskState<List<AiPalateSuggestion>>,
    onBack: () -> Unit,
    onSaveFoodSpot: (FoodSpotRank, String, Boolean) -> Unit,
    onRecordHeadToHeadWin: (FoodSpotRank, FoodSpotRank) -> Unit,
    onDeleteFoodSpot: (String) -> Unit,
    onCreateFoodList: (String, String, String, List<String>) -> Unit,
    onToggleSpotInList: (CuratedFoodList, String) -> Unit,
    onDeleteFoodList: (String) -> Unit,
    onToggleClink: (CommunityTastePost) -> Unit,
    onToggleFollowAuthor: (String, String) -> Unit,
    onBookmarkFeedPost: (CommunityTastePost) -> Unit,
    onBookmarkLeaderboardEntry: (CityLeaderboardEntry) -> Unit,
    onObservePostComments: (String) -> Flow<List<TasteComment>>,
    onAddComment: (String, String, String) -> Unit,
    onDeleteComment: (String, String) -> Unit,
    onDeleteOwnCommunityPost: (String) -> Unit,
    onGeneratePalateMatches: () -> Unit,
    onLogDiningExpense: (ExpenseRecord) -> Unit,
    onRepositionSpot: (String, Double, Double) -> Unit,
    groundedResearchState: GroundedResearchState = GroundedResearchState.Idle,
    onRunGroundedResearch: (String, GroundedResearchMode, Double?, Double?) -> Unit = { _, _, _, _ -> },
    onClearGroundedResearch: () -> Unit = {}
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val tc = LocalTroveColors.current

    var selectedTab by remember { mutableIntStateOf(0) }
    var showWantToTry by remember { mutableStateOf(false) }
    var selectedCityFilter by remember { mutableStateOf("All Cities") }

    var showLogDialog by remember { mutableStateOf(false) }
    var showMapsResearchDialog by remember { mutableStateOf(false) }
    var editingSpot by remember { mutableStateOf<FoodSpotRank?>(null) }
    var promoteToBeen by remember { mutableStateOf(false) }
    var showBattleDialog by remember { mutableStateOf(false) }
    var showCreateListDialog by remember { mutableStateOf(false) }
    var managingListId by remember { mutableStateOf<String?>(null) }
    var viewingFoodie by remember { mutableStateOf<Pair<String, String>?>(null) }
    var commentingPost by remember { mutableStateOf<CommunityTastePost?>(null) }

    val defaultCity = remember(state.allSpots) {
        state.allSpots.firstOrNull()?.city?.ifBlank { "Bengaluru" } ?: "Bengaluru"
    }

    val cities = remember(state.allSpots) {
        listOf("All Cities") + state.allSpots
            .map { it.city.trim() }
            .filter { it.isNotBlank() }
            .distinct()
            .sorted()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(tc.canvas)
            .padding(horizontal = 18.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Editorial Top Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(tc.surface)
                        .testTag("taste_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back to Home",
                        tint = tc.inkPrimary
                    )
                }
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(
                        text = "Taste Club",
                        style = MaterialTheme.typography.headlineSmall,
                        color = tc.inkPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Rank, Don't Rate · Unfiltered",
                        style = MaterialTheme.typography.bodySmall,
                        color = tc.inkMuted
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                if (state.beenSpots.size >= 2) {
                    IconButton(
                        onClick = { showBattleDialog = true },
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(tc.accentSoft)
                            .testTag("taste_battle_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CompareArrows,
                            contentDescription = "Start This or That Battle",
                            tint = tc.accentPrimary
                        )
                    }
                }
                IconButton(
                    onClick = { showMapsResearchDialog = true },
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(tc.accentSoft)
                        .testTag("taste_maps_research_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.TravelExplore,
                        contentDescription = "Ask Google Maps & Search live",
                        tint = tc.accentPrimary
                    )
                }
                Spacer(Modifier.width(6.dp))
                Surface(
                    color = tc.lemon,
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable {
                            editingSpot = null
                            promoteToBeen = false
                            showLogDialog = true
                        }
                        .testTag("taste_log_spot_button")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = "Log Food Spot",
                            tint = tc.lemonInk,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "Spot",
                            style = MaterialTheme.typography.labelLarge,
                            color = tc.lemonInk,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        EditorialSegmentedPill(
            options = listOf("Ranks", "Map", "Lists", "Feed", "Palate"),
            selectedIndex = selectedTab,
            onSelect = { selectedTab = it }
        )

        when (selectedTab) {
            0 -> {
                RankingsTabContent(
                    beenSpots = state.beenSpots,
                    wantToTrySpots = state.wantToTrySpots,
                    showWantToTry = showWantToTry,
                    onToggleWantToTry = { showWantToTry = it },
                    cities = cities,
                    selectedCity = selectedCityFilter,
                    onSelectCity = { selectedCityFilter = it },
                    safeToSpend = safeToSpend,
                    currency = currency,
                    onStartBattle = { showBattleDialog = true },
                    onAddSpot = {
                        editingSpot = null
                        promoteToBeen = false
                        showLogDialog = true
                    },
                    onEditSpot = { spot ->
                        editingSpot = spot
                        promoteToBeen = false
                        showLogDialog = true
                    },
                    onMarkBeenAndRank = { spot ->
                        editingSpot = spot
                        promoteToBeen = true
                        showLogDialog = true
                    },
                    onShareSpot = { spot, rank ->
                        TasteShareCard.shareSpotCard(context, spot, rank, currency)
                    },
                    onLogExpense = { spot ->
                        val amount = spot.estimatedCostForTwo.coerceAtLeast(100.0)
                        onLogDiningExpense(
                            ExpenseRecord(
                                title = "Dining at ${spot.restaurantName}",
                                category = if (spot.cuisine.contains("Street", ignoreCase = true)) {
                                    ExpenseCategory.STREET_FOOD.key
                                } else {
                                    ExpenseCategory.FOOD.key
                                },
                                originalAmount = amount,
                                discountAmount = 0.0,
                                finalAmount = amount,
                                planned = false,
                                merchantName = spot.restaurantName,
                                note = spot.signatureDishes.joinToString(", ").take(240)
                            )
                        )
                    },
                    onDeleteSpot = onDeleteFoodSpot
                )
            }

            1 -> {
                FoodPinMapTab(
                    allSpots = state.allSpots,
                    communityFeed = state.communityFeed,
                    followedUids = state.followedUids,
                    currentUserId = currentUserId,
                    cities = cities,
                    selectedCity = selectedCityFilter,
                    onSelectCity = { selectedCityFilter = it },
                    currency = currency,
                    onAddSpot = {
                        editingSpot = null
                        promoteToBeen = false
                        showLogDialog = true
                    },
                    onMarkBeenAndRank = { spot ->
                        editingSpot = spot
                        promoteToBeen = true
                        showLogDialog = true
                    },
                    onRepositionSpot = onRepositionSpot,
                    onOpenFoodieProfile = { uid, name -> viewingFoodie = uid to name },
                    onBookmarkFeedPost = onBookmarkFeedPost
                )
            }

            2 -> {
                CuratedListsTabContent(
                    lists = state.curatedLists,
                    allSpots = state.allSpots,
                    currency = currency,
                    onCreateNewList = { showCreateListDialog = true },
                    onManageSpots = { list -> managingListId = list.id },
                    onShareList = { list, spots ->
                        TasteShareCard.shareListCard(context, list, spots, currency)
                    },
                    onDeleteList = onDeleteFoodList
                )
            }

            3 -> {
                TasteFeedTab(
                    posts = state.communityFeed,
                    myBeenSpots = state.beenSpots,
                    currentUserId = currentUserId,
                    followedUids = state.followedUids,
                    currency = currency,
                    onToggleClink = onToggleClink,
                    onToggleFollow = onToggleFollowAuthor,
                    onBookmarkToWantToTry = onBookmarkFeedPost,
                    onBookmarkLeaderboardEntry = onBookmarkLeaderboardEntry,
                    onOpenFoodieProfile = { uid, name -> viewingFoodie = uid to name },
                    onOpenComments = { post -> commentingPost = post },
                    onDeleteOwnPost = onDeleteOwnCommunityPost,
                    onOpenLogSpot = {
                        editingSpot = null
                        promoteToBeen = false
                        showLogDialog = true
                    }
                )
            }

            4 -> {
                TastePersonalityTab(
                    personality = state.personality,
                    safeToSpend = safeToSpend,
                    currency = currency,
                    palateAiState = palateAiState,
                    onGeneratePalateMatches = onGeneratePalateMatches,
                    onSaveSuggestionToWantToTry = { suggestion ->
                        onSaveFoodSpot(
                            FoodSpotRank(
                                restaurantName = suggestion.dishIdea,
                                city = defaultCity,
                                cuisine = suggestion.cuisine,
                                visitStatus = FoodVisitStatus.WANT_TO_TRY.key,
                                rankScore = 0.0,
                                signatureDishes = listOf(suggestion.dishIdea),
                                unfilteredNote = "${suggestion.whyItFitsYourPalate} ${suggestion.cityTip}".trim(),
                                estimatedCostForTwo = suggestion.estimatedCostForTwo
                            ),
                            authorDisplayName,
                            false
                        )
                    }
                )
            }
        }
    }

    if (showMapsResearchDialog) {
        Dialog(
            onDismissRequest = { showMapsResearchDialog = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 20.dp)
                    .heightIn(max = 680.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                GroundedResearchCard(
                    researchState = groundedResearchState,
                    defaultMode = GroundedResearchMode.GOOGLE_MAPS,
                    onRunResearch = onRunGroundedResearch,
                    onClear = onClearGroundedResearch
                )
            }
        }
    }

    if (showLogDialog) {
        LogFoodSpotDialog(
            initialSpot = editingSpot,
            forceBeenMode = promoteToBeen,
            existingBeenSpots = state.beenSpots,
            defaultCity = defaultCity,
            currency = currency,
            onDismiss = { showLogDialog = false },
            onSave = { spot, publishToFeed ->
                onSaveFoodSpot(spot, authorDisplayName, publishToFeed)
                showLogDialog = false
            }
        )
    }

    if (showBattleDialog) {
        HeadToHeadBattleDialog(
            beenSpots = state.beenSpots,
            currency = currency,
            onPickWinner = onRecordHeadToHeadWin,
            onDismiss = { showBattleDialog = false }
        )
    }

    if (showCreateListDialog) {
        CreateFoodListDialog(
            allSpots = state.allSpots,
            defaultCity = defaultCity,
            onDismiss = { showCreateListDialog = false },
            onCreate = { title, city, desc, spotIds ->
                onCreateFoodList(title, city, desc, spotIds)
                showCreateListDialog = false
            }
        )
    }

    val activeManagedList = state.curatedLists.firstOrNull { it.id == managingListId }
    if (activeManagedList != null) {
        ManageListSpotsDialog(
            list = activeManagedList,
            allSpots = state.allSpots,
            onToggleSpot = onToggleSpotInList,
            onDismiss = { managingListId = null }
        )
    }

    val activeFoodie = viewingFoodie
    if (activeFoodie != null) {
        FoodieProfileDialog(
            targetUid = activeFoodie.first,
            targetName = activeFoodie.second,
            currentUserId = currentUserId,
            isFollowing = activeFoodie.first in state.followedUids,
            myBeenSpots = state.beenSpots,
            allFeedPosts = state.communityFeed,
            currency = currency,
            onToggleFollow = onToggleFollowAuthor,
            onBookmarkPost = onBookmarkFeedPost,
            onToggleClink = onToggleClink,
            onDismiss = { viewingFoodie = null }
        )
    }

    val activeCommentPost = commentingPost
    if (activeCommentPost != null) {
        val commentsFlow = remember(activeCommentPost.id) {
            onObservePostComments(activeCommentPost.id)
        }
        TasteCommentsDialog(
            post = activeCommentPost,
            currentUserId = currentUserId,
            authorDisplayName = authorDisplayName,
            commentsFlow = commentsFlow,
            onAddComment = onAddComment,
            onDeleteComment = onDeleteComment,
            onDismiss = { commentingPost = null }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RankingsTabContent(
    beenSpots: List<FoodSpotRank>,
    wantToTrySpots: List<FoodSpotRank>,
    showWantToTry: Boolean,
    onToggleWantToTry: (Boolean) -> Unit,
    cities: List<String>,
    selectedCity: String,
    onSelectCity: (String) -> Unit,
    safeToSpend: Double,
    currency: String,
    onStartBattle: () -> Unit,
    onAddSpot: () -> Unit,
    onEditSpot: (FoodSpotRank) -> Unit,
    onMarkBeenAndRank: (FoodSpotRank) -> Unit,
    onShareSpot: (FoodSpotRank, Int?) -> Unit,
    onLogExpense: (FoodSpotRank) -> Unit,
    onDeleteSpot: (String) -> Unit
) {
    val context = LocalContext.current
    val tc = LocalTroveColors.current
    val baseList = if (showWantToTry) wantToTrySpots else beenSpots
    val filtered = remember(baseList, selectedCity) {
        if (selectedCity == "All Cities") baseList
        else baseList.filter { it.city.equals(selectedCity, ignoreCase = true) }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Been vs Want-to-Try sub-tabs
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    color = if (!showWantToTry) tc.accentPrimary else tc.surface,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, if (!showWantToTry) tc.accentPrimary else tc.border),
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { onToggleWantToTry(false) }
                        .testTag("taste_subtab_been")
                ) {
                    Text(
                        text = "Been (${beenSpots.size})",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (!showWantToTry) MaterialTheme.colorScheme.onPrimary else tc.inkPrimary,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(vertical = 11.dp, horizontal = 14.dp)
                    )
                }
                Surface(
                    color = if (showWantToTry) tc.accentPrimary else tc.surface,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, if (showWantToTry) tc.accentPrimary else tc.border),
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { onToggleWantToTry(true) }
                        .testTag("taste_subtab_want")
                ) {
                    Text(
                        text = "Want to Try (${wantToTrySpots.size})",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (showWantToTry) MaterialTheme.colorScheme.onPrimary else tc.inkPrimary,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(vertical = 11.dp, horizontal = 14.dp)
                    )
                }
            }
        }

        // City filter chips
        if (cities.size > 2) {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(cities) { city ->
                        val active = city == selectedCity
                        Surface(
                            color = if (active) tc.accentSoft else tc.surface,
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(1.dp, if (active) tc.accentPrimary else tc.border),
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable { onSelectCity(city) }
                        ) {
                            Text(
                                text = city,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (active) tc.accentPrimary else tc.inkMuted,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                            )
                        }
                    }
                }
            }
        }

        // Head-to-Head Battle banner when on Been tab
        if (!showWantToTry && beenSpots.size >= 2) {
            item {
                PorcelainCard(
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = tc.accentSoft,
                    onClick = onStartBattle
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "This or That Battle",
                                style = MaterialTheme.typography.titleSmall,
                                color = tc.accentPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Run quick 2-second head-to-head matchups to sharpen your 0–10 rankings.",
                                style = MaterialTheme.typography.bodySmall,
                                color = tc.inkPrimary
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(tc.accentPrimary)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CompareArrows,
                                contentDescription = "Start Battle",
                                tint = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                    }
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                PorcelainCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Restaurant,
                            contentDescription = null,
                            tint = tc.accentPrimary,
                            modifier = Modifier.size(34.dp)
                        )
                        Text(
                            text = if (showWantToTry) "Your Want-to-Try list is clear" else "No ranked food spots yet",
                            style = MaterialTheme.typography.titleMedium,
                            color = tc.inkPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (showWantToTry) {
                                "Save restaurants from the Taste Feed or log spots you want to try next."
                            } else {
                                "Skip generic 5-star reviews. Log your first spot and rank dishes head-to-head."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = tc.inkMuted
                        )
                        Spacer(Modifier.height(4.dp))
                        ElectricLemonButton(
                            text = "Log First Spot",
                            icon = Icons.Filled.Add,
                            onClick = onAddSpot
                        )
                    }
                }
            }
        } else {
            itemsIndexed(filtered, key = { _, s -> s.id }) { idx, spot ->
                val rankPosition = if (!showWantToTry) idx + 1 else null
                val tier = TasteSentimentTier.fromKey(spot.sentimentTier)
                PorcelainCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("taste_spot_card_${spot.id}")
                ) {
                    if (spot.photoBase64.isNotBlank()) {
                        MealPhotoBanner(
                            photoBase64 = spot.photoBase64,
                            contentDescription = "Dish photo at ${spot.restaurantName}",
                            height = 160.dp
                        )
                        Spacer(Modifier.height(10.dp))
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (rankPosition != null) {
                                    Text(
                                        text = "#$rankPosition",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = tc.accentPrimary,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                                Text(
                                    text = spot.restaurantName,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = tc.inkPrimary,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(Modifier.height(2.dp))
                            val locText = buildString {
                                append(spot.cuisine)
                                if (spot.neighborhood.isNotBlank()) append(" · ${spot.neighborhood}")
                                append(" · ${spot.city}")
                            }
                            Text(
                                text = locText,
                                style = MaterialTheme.typography.bodySmall,
                                color = tc.inkMuted
                            )
                        }

                        if (!showWantToTry) {
                            Spacer(Modifier.width(10.dp))
                            Column(horizontalAlignment = Alignment.End) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(46.dp)
                                        .clip(CircleShape)
                                        .background(tc.lemon)
                                ) {
                                    Text(
                                        text = String.format(Locale.US, "%.1f", spot.rankScore),
                                        style = MaterialTheme.typography.titleSmall,
                                        color = tc.lemonInk,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = tier.emojiLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = tc.inkMuted
                                )
                            }
                        } else {
                            StatusPill(
                                text = "Want to Try",
                                backgroundColor = tc.accentSoft,
                                contentColor = tc.accentPrimary
                            )
                        }
                    }

                    if (spot.signatureDishes.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            spot.signatureDishes.forEach { dish ->
                                StatusPill(
                                    text = dish,
                                    backgroundColor = tc.card,
                                    contentColor = tc.inkPrimary
                                )
                            }
                        }
                    }

                    if (spot.unfilteredNote.isNotBlank()) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "\"${spot.unfilteredNote}\"",
                            style = MaterialTheme.typography.bodySmall,
                            fontStyle = FontStyle.Italic,
                            color = tc.inkPrimary
                        )
                    }

                    if (spot.estimatedCostForTwo > 0.0) {
                        Spacer(Modifier.height(8.dp))
                        val fitsBudget = safeToSpend >= spot.estimatedCostForTwo
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            StatusPill(
                                text = "${FinancialEngine.formatCurrency(spot.estimatedCostForTwo, currency)} for 2",
                                backgroundColor = tc.lemonSoft,
                                contentColor = tc.inkPrimary
                            )
                            Text(
                                text = if (fitsBudget) "Fits Safe-to-Spend" else "Above Safe-to-Spend",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (fitsBudget) tc.success else tc.alert,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    if (showWantToTry) {
                        Spacer(Modifier.height(10.dp))
                        ElectricLemonButton(
                            text = "Mark as Been & Rank",
                            icon = Icons.Filled.BookmarkAdded,
                            onClick = { onMarkBeenAndRank(spot) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            TextButton(
                                onClick = { openGoogleMapsSearch(context, "${spot.restaurantName} ${spot.neighborhood} ${spot.city}") },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Icon(Icons.Filled.Map, contentDescription = "Open Maps", tint = tc.accentPrimary, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Maps", color = tc.accentPrimary, style = MaterialTheme.typography.labelMedium)
                            }
                            if (!showWantToTry) {
                                TextButton(
                                    onClick = { onLogExpense(spot) },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Icon(Icons.Filled.ReceiptLong, contentDescription = "Log dining spend", tint = tc.accentPrimary, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Log Spend", color = tc.accentPrimary, style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                        Row {
                            IconButton(onClick = { onShareSpot(spot, rankPosition) }) {
                                Icon(Icons.Filled.Share, contentDescription = "Share editorial card", tint = tc.inkPrimary, modifier = Modifier.size(19.dp))
                            }
                            IconButton(onClick = { onEditSpot(spot) }) {
                                Icon(Icons.Filled.Edit, contentDescription = "Edit spot", tint = tc.inkMuted, modifier = Modifier.size(19.dp))
                            }
                            IconButton(onClick = { onDeleteSpot(spot.id) }) {
                                Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete spot", tint = tc.alert, modifier = Modifier.size(19.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CuratedListsTabContent(
    lists: List<CuratedFoodList>,
    allSpots: List<FoodSpotRank>,
    currency: String,
    onCreateNewList: () -> Unit,
    onManageSpots: (CuratedFoodList) -> Unit,
    onShareList: (CuratedFoodList, List<FoodSpotRank>) -> Unit,
    onDeleteList: (String) -> Unit
) {
    val tc = LocalTroveColors.current
    val spotsById = remember(allSpots) { allSpots.associateBy { it.id } }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            ElectricLemonButton(
                text = "New Curated Food List",
                icon = Icons.Filled.Add,
                onClick = onCreateNewList,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("taste_create_list_button")
            )
        }

        if (lists.isEmpty()) {
            item {
                PorcelainCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.FormatListNumbered,
                            contentDescription = null,
                            tint = tc.accentPrimary,
                            modifier = Modifier.size(32.dp)
                        )
                        Text(
                            text = "Create shareable city food lists",
                            style = MaterialTheme.typography.titleMedium,
                            color = tc.inkPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Curate themes like \"Best Biryani in Hyderabad\" or \"Late-Night Cafes in Bengaluru\" and share instant Instagram & WhatsApp cards.",
                            style = MaterialTheme.typography.bodySmall,
                            color = tc.inkMuted
                        )
                    }
                }
            }
        } else {
            items(lists, key = { it.id }) { list ->
                val resolvedSpots = list.spotIds.mapNotNull { spotsById[it] }
                    .sortedByDescending { it.rankScore }
                PorcelainCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = list.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = tc.inkPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            if (list.city.isNotBlank()) {
                                Text(
                                    text = list.city,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = tc.accentPrimary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                        StatusPill(
                            text = "${resolvedSpots.size} ${if (resolvedSpots.size == 1) "spot" else "spots"}",
                            backgroundColor = tc.accentSoft,
                            contentColor = tc.accentPrimary
                        )
                    }

                    if (list.description.isNotBlank()) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = list.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = tc.inkMuted
                        )
                    }

                    if (resolvedSpots.isNotEmpty()) {
                        Spacer(Modifier.height(10.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            resolvedSpots.take(5).forEachIndexed { idx, spot ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(tc.card)
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${idx + 1}. ${spot.restaurantName}",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = tc.inkPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        val dishOrCost = spot.signatureDishes.firstOrNull()?.let { "Try: $it" }
                                            ?: if (spot.estimatedCostForTwo > 0) "${FinancialEngine.formatCurrency(spot.estimatedCostForTwo, currency)} for 2" else spot.cuisine
                                        Text(
                                            text = dishOrCost,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = tc.inkMuted,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    if (spot.rankScore > 0.0) {
                                        StatusPill(
                                            text = String.format(Locale.US, "%.1f", spot.rankScore),
                                            backgroundColor = tc.lemonSoft,
                                            contentColor = tc.inkPrimary
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(onClick = { onManageSpots(list) }) {
                            Text("Manage Spots", color = tc.accentPrimary, fontWeight = FontWeight.SemiBold)
                        }
                        Row {
                            TextButton(onClick = { onShareList(list, resolvedSpots) }) {
                                Icon(Icons.Filled.Share, contentDescription = "Share list card", tint = tc.inkPrimary, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Share Card", color = tc.inkPrimary, fontWeight = FontWeight.SemiBold)
                            }
                            IconButton(onClick = { onDeleteList(list.id) }) {
                                Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete list", tint = tc.alert, modifier = Modifier.size(19.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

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
import android.graphics.Bitmap
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PersonAdd
import com.example.core.FoodSpotGeocoder
import com.example.core.TasteShareCard
import com.example.core.TasteShareTarget
import com.example.core.TrovePreferences
import com.example.data.domain.FinancialEngine
import com.example.data.domain.TasteRankEngine
import com.example.data.model.AiPalateSuggestion
import com.example.data.model.CLINK_LAUNCH_CITIES
import com.example.data.model.CLINK_NEIGHBORHOOD_ANCHORS
import com.example.data.model.CityLeaderboardEntry
import com.example.data.model.CompanionProgressEngine
import com.example.data.model.CommunityTastePost
import com.example.data.model.CuratedFoodList
import com.example.data.model.DietaryPreference
import com.example.data.model.ExpenseCategory
import com.example.data.model.ExpenseRecord
import com.example.data.model.FOLLOWABLE_DISH_CATEGORIES
import com.example.data.model.FoodSpotRank
import com.example.data.model.FoodVisitStatus
import com.example.data.model.GroundedResearchMode
import com.example.data.model.GroundedResearchState
import com.example.data.model.ImportedFoodSpotDraft
import com.example.data.model.PopularSpotCatalogItem
import com.example.data.model.SavedImportChannel
import com.example.data.model.TasteComment
import com.example.data.model.TasteSentimentTier
import com.example.data.model.TasteUnlockProgress
import com.example.data.model.matchesCityFilter
import com.example.data.model.matchesDietaryPreference
import com.example.data.model.matchesDishCategory
import com.example.data.model.normalizeClinkCity
import com.example.ui.components.CompanionStreakCompactPill
import com.example.ui.components.EditorialSegmentedPill
import com.example.ui.components.ElectricLemonButton
import com.example.ui.components.GroundedResearchCard
import com.example.ui.components.PorcelainCard
import com.example.ui.components.WeeklyLeaderboardDialog
import com.example.ui.components.StatusPill
import com.example.ui.components.openGoogleMapsSearch
import com.example.ui.theme.LocalTroveColors
import com.example.ui.viewmodel.AiTaskState
import com.example.ui.viewmodel.TasteClubUiState
import kotlinx.coroutines.flow.Flow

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
    onGeneratePalateMatchesWithDiet: ((DietaryPreference) -> Unit)? = null,
    onLogDiningExpense: (ExpenseRecord) -> Unit,
    onRepositionSpot: (String, Double, Double) -> Unit,
    foodImportAiState: AiTaskState<List<ImportedFoodSpotDraft>> = AiTaskState.Idle,
    onParseImportedFoodSpots: (rawInput: String, sourcePlatform: String, defaultCity: String, bitmap: Bitmap?) -> Unit = { _, _, _, _ -> },
    onSaveImportedDrafts: (drafts: List<ImportedFoodSpotDraft>, asBeen: Boolean, targetListTitle: String?) -> Unit = { _, _, _ -> },
    onClearFoodImportState: () -> Unit = {},
    groundedResearchState: GroundedResearchState = GroundedResearchState.Idle,
    onRunGroundedResearch: (String, GroundedResearchMode, Double?, Double?) -> Unit = { _, _, _, _ -> },
    onClearGroundedResearch: () -> Unit = {}
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val tc = LocalTroveColors.current

    var selectedTab by remember { mutableIntStateOf(0) }
    var showWantToTry by remember { mutableStateOf(false) }
    var profilePrefs by remember(authorDisplayName) {
        mutableStateOf(TrovePreferences.getTasteProfilePrefs(context, authorDisplayName))
    }
    var selectedCityFilter by remember { mutableStateOf("All Cities") }
    var selectedDishFilter by remember { mutableStateOf("All Dishes") }
    var followedDishCategories by remember {
        mutableStateOf(TrovePreferences.getFollowedDishCategories(context))
    }
    var anchorCoords by remember(profilePrefs.selectedNeighborhood, profilePrefs.selectedCity) {
        val matched = CLINK_NEIGHBORHOOD_ANCHORS.firstOrNull {
            it.name.equals(profilePrefs.selectedNeighborhood, ignoreCase = true)
        }
        val coords = if (matched != null) {
            matched.latitude to matched.longitude
        } else {
            FoodSpotGeocoder.cityCenterFor(profilePrefs.selectedCity)
        }
        mutableStateOf(coords)
    }

    var showQuickLogDialog by remember { mutableStateOf(false) }
    var showChangeLocationDialog by remember { mutableStateOf(false) }
    var importerChannel by remember { mutableStateOf<SavedImportChannel?>(null) }
    var showWeeklyDigestDialog by remember { mutableStateOf(false) }
    var showEditProfileDialog by remember { mutableStateOf(false) }
    var showShareQrDialog by remember { mutableStateOf(false) }
    var showNotificationsDialog by remember { mutableStateOf(false) }
    var showFindFriendsDialog by remember { mutableStateOf(false) }
    var showSettingsTrustDialog by remember { mutableStateOf(false) }
    var showClubLeaderboardDialog by remember { mutableStateOf(false) }
    val companionStreak = remember { TrovePreferences.getCompanionStreakState(context) }

    var showLogDialog by remember { mutableStateOf(false) }
    var showMapsResearchDialog by remember { mutableStateOf(false) }
    var editingSpot by remember { mutableStateOf<FoodSpotRank?>(null) }
    var promoteToBeen by remember { mutableStateOf(false) }
    var showBattleDialog by remember { mutableStateOf(false) }
    var showCreateListDialog by remember { mutableStateOf(false) }
    var managingListId by remember { mutableStateOf<String?>(null) }
    var viewingFoodie by remember { mutableStateOf<Pair<String, String>?>(null) }
    var commentingPost by remember { mutableStateOf<CommunityTastePost?>(null) }

    // Pending share payload for 1-tap WhatsApp / Instagram Stories sheet
    var sharingSpot by remember { mutableStateOf<Pair<FoodSpotRank, Int?>?>(null) }
    var sharingList by remember { mutableStateOf<Pair<CuratedFoodList, List<FoodSpotRank>>?>(null) }
    var sharingPersonality by remember { mutableStateOf(false) }

    fun updateProfilePrefs(updated: com.example.data.model.TasteUserProfilePrefs) {
        profilePrefs = updated
        TrovePreferences.saveTasteProfilePrefs(context, updated)
    }

    val onToggleFollowDish: (String) -> Unit = { categoryKey ->
        val next = if (categoryKey in followedDishCategories) {
            followedDishCategories - categoryKey
        } else {
            followedDishCategories + categoryKey
        }
        followedDishCategories = next
        TrovePreferences.setFollowedDishCategories(context, next)
    }

    val defaultCity = remember(state.allSpots, selectedCityFilter, profilePrefs.selectedCity) {
        if (selectedCityFilter != "All Cities") selectedCityFilter
        else profilePrefs.selectedCity.ifBlank {
            state.allSpots.firstOrNull()?.city?.let { normalizeClinkCity(it) }?.ifBlank { "Bangalore" } ?: "Bangalore"
        }
    }

    val cities = remember(state.allSpots, state.communityFeed) {
        val dynamicCities = (state.allSpots.map { it.city } + state.communityFeed.map { it.city })
            .map { normalizeClinkCity(it) }
            .filter { it.isNotBlank() }
        listOf("All Cities") + (CLINK_LAUNCH_CITIES + dynamicCities).distinct()
    }

    val unlockProgress = remember(state.beenSpots, profilePrefs.invitesSentCount) {
        TasteRankEngine.computeUnlockProgress(state.beenSpots, profilePrefs.invitesSentCount)
    }
    val tasteTwins = remember(state.beenSpots, state.communityFeed, currentUserId, profilePrefs.blockedUsers) {
        TasteRankEngine.computeTasteTwins(
            myBeenSpots = state.beenSpots,
            communityPosts = state.communityFeed,
            currentUserId = currentUserId,
            blockedUserIds = profilePrefs.blockedUsers.keys
        )
    }
    val weeklyDigest = remember(selectedCityFilter, profilePrefs.selectedCity, profilePrefs.selectedNeighborhood, state.communityFeed, state.beenSpots) {
        TasteRankEngine.buildWeeklyCityDigest(
            selectedCity = if (selectedCityFilter == "All Cities") profilePrefs.selectedCity else selectedCityFilter,
            selectedNeighborhood = profilePrefs.selectedNeighborhood,
            communityPosts = state.communityFeed,
            myBeenSpots = state.beenSpots
        )
    }
    val notifications = remember(state.beenSpots, state.communityFeed, currentUserId, profilePrefs.blockedUsers) {
        TasteRankEngine.buildNotifications(
            myBeenSpots = state.beenSpots,
            communityPosts = state.communityFeed,
            currentUserId = currentUserId,
            blockedUserIds = profilePrefs.blockedUsers.keys
        )
    }

    val onBookmarkPopularItem: (PopularSpotCatalogItem) -> Unit = { item ->
        onSaveFoodSpot(
            FoodSpotRank(
                restaurantName = item.restaurantName,
                city = item.city,
                neighborhood = item.neighborhood,
                cuisine = item.cuisine,
                visitStatus = FoodVisitStatus.WANT_TO_TRY.key,
                rankScore = 0.0,
                signatureDishes = listOf(item.iconicDish),
                unfilteredNote = "Popular around ${item.neighborhood} (${item.savedByCount} members saved)",
                estimatedCostForTwo = item.estimatedCostForTwo,
                latitude = item.latitude,
                longitude = item.longitude
            ),
            authorDisplayName,
            false
        )
    }

    val onQuickRankPopularItem: (PopularSpotCatalogItem) -> Unit = { item ->
        editingSpot = FoodSpotRank(
            restaurantName = item.restaurantName,
            city = item.city,
            neighborhood = item.neighborhood,
            cuisine = item.cuisine,
            visitStatus = FoodVisitStatus.BEEN.key,
            signatureDishes = listOf(item.iconicDish),
            estimatedCostForTwo = item.estimatedCostForTwo,
            latitude = item.latitude,
            longitude = item.longitude
        )
        promoteToBeen = true
        showQuickLogDialog = false
        showLogDialog = true
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(tc.canvas)
            .padding(horizontal = 18.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Editorial Top Header with Neighborhood Picker, Notifications, Find Friends, Import, and Quick `+`
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .size(42.dp)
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
                Spacer(Modifier.width(8.dp))
                Column {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Taste Club",
                            style = MaterialTheme.typography.titleLarge,
                            color = tc.inkPrimary,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1
                        )
                        CompanionStreakCompactPill(
                            streak = companionStreak,
                            onClick = { showClubLeaderboardDialog = true }
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable { showChangeLocationDialog = true }
                            .testTag("taste_header_location_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.LocationOn,
                            contentDescription = "Change neighborhood",
                            tint = tc.accentPrimary,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(Modifier.width(2.dp))
                        Text(
                            text = "${profilePrefs.selectedNeighborhood} · ${profilePrefs.selectedCity}",
                            style = MaterialTheme.typography.labelSmall,
                            color = tc.accentPrimary,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Icon(
                            imageVector = Icons.Filled.KeyboardArrowDown,
                            contentDescription = null,
                            tint = tc.accentPrimary,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = { showNotificationsDialog = true },
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(tc.surface)
                        .testTag("taste_notifications_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Notifications,
                        contentDescription = "Notifications",
                        tint = tc.inkPrimary,
                        modifier = Modifier.size(19.dp)
                    )
                }
                IconButton(
                    onClick = { showFindFriendsDialog = true },
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(tc.surface)
                        .testTag("taste_find_friends_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.PersonAdd,
                        contentDescription = "Find & invite friends",
                        tint = tc.inkPrimary,
                        modifier = Modifier.size(19.dp)
                    )
                }
                IconButton(
                    onClick = { importerChannel = SavedImportChannel.SWIGGY },
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(tc.accentSoft)
                        .testTag("taste_import_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Download,
                        contentDescription = "Import from Swiggy, Zomato, Toing, Ownly, Maps, or Insta",
                        tint = tc.accentPrimary,
                        modifier = Modifier.size(19.dp)
                    )
                }
                Surface(
                    color = tc.lemon,
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable { showQuickLogDialog = true }
                        .testTag("taste_log_spot_button")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = "Quick Log Food Spot",
                            tint = tc.lemonInk,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(3.dp))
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
                    allSpots = state.allSpots,
                    showWantToTry = showWantToTry,
                    onToggleWantToTry = { showWantToTry = it },
                    cities = cities,
                    selectedCity = selectedCityFilter,
                    onSelectCity = { selectedCityFilter = it },
                    selectedNeighborhood = profilePrefs.selectedNeighborhood,
                    anchorLat = anchorCoords.first,
                    anchorLng = anchorCoords.second,
                    dietaryPreference = profilePrefs.dietaryPreference,
                    onSelectDietary = { pref -> updateProfilePrefs(profilePrefs.copy(dietaryPreference = pref)) },
                    unlockProgress = unlockProgress,
                    selectedDishFilter = selectedDishFilter,
                    onSelectDishFilter = { selectedDishFilter = it },
                    followedDishCategories = followedDishCategories,
                    safeToSpend = safeToSpend,
                    currency = currency,
                    onOpenImporter = { channel -> importerChannel = channel },
                    onQuickRankPopular = onQuickRankPopularItem,
                    onBookmarkPopular = onBookmarkPopularItem,
                    onStartBattle = { showBattleDialog = true },
                    onAddSpot = { showQuickLogDialog = true },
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
                        sharingSpot = spot to rank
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
                    onAddSpot = { showQuickLogDialog = true },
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
                        sharingList = list to spots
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
                    blockedUids = profilePrefs.blockedUsers.keys,
                    followedDishCategories = followedDishCategories,
                    dietaryPreference = profilePrefs.dietaryPreference,
                    weeklyDigest = weeklyDigest,
                    tasteTwins = tasteTwins,
                    unlockProgress = unlockProgress,
                    cities = cities,
                    selectedCity = selectedCityFilter,
                    onSelectCity = { selectedCityFilter = it },
                    currency = currency,
                    onReadWeeklyDigest = { showWeeklyDigestDialog = true },
                    onOpenInviteFriends = { showFindFriendsDialog = true },
                    onToggleFollowDish = onToggleFollowDish,
                    onDiscoverDishNearMe = { dishCategory, city ->
                        val targetCity = if (city == "All Cities") "Bangalore and Hyderabad" else city
                        showMapsResearchDialog = true
                        onRunGroundedResearch(
                            "Best authentic $dishCategory spots in $targetCity right now (${profilePrefs.dietaryPreference.label}) — trusted local favorites and signature dishes to order, no tourist traps",
                            GroundedResearchMode.GOOGLE_MAPS,
                            anchorCoords.first,
                            anchorCoords.second
                        )
                    },
                    onToggleClink = onToggleClink,
                    onToggleFollow = onToggleFollowAuthor,
                    onBookmarkToWantToTry = onBookmarkFeedPost,
                    onBookmarkLeaderboardEntry = onBookmarkLeaderboardEntry,
                    onOpenFoodieProfile = { uid, name -> viewingFoodie = uid to name },
                    onOpenComments = { post -> commentingPost = post },
                    onDeleteOwnPost = onDeleteOwnCommunityPost,
                    onOpenLogSpot = { showQuickLogDialog = true }
                )
            }

            4 -> {
                TastePersonalityTab(
                    displayName = authorDisplayName,
                    profilePrefs = profilePrefs,
                    unlockProgress = unlockProgress,
                    followersCount = (state.communityFeed.sumOf { it.clinkCount } / 2).coerceAtLeast(state.followedUids.size),
                    followingCount = state.followedUids.size,
                    personality = state.personality,
                    followedDishCategories = followedDishCategories,
                    onEditProfile = { showEditProfileDialog = true },
                    onShareQr = { showShareQrDialog = true },
                    onOpenSettings = { showSettingsTrustDialog = true },
                    onSelectDietary = { pref -> updateProfilePrefs(profilePrefs.copy(dietaryPreference = pref)) },
                    onToggleFollowDish = onToggleFollowDish,
                    onSharePersonality = { sharingPersonality = true },
                    safeToSpend = safeToSpend,
                    currency = currency,
                    palateAiState = palateAiState,
                    onGeneratePalateMatches = {
                        onGeneratePalateMatchesWithDiet?.invoke(profilePrefs.dietaryPreference)
                            ?: onGeneratePalateMatches()
                    },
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
            onBlockUser = { uid, name ->
                updateProfilePrefs(profilePrefs.copy(blockedUsers = profilePrefs.blockedUsers + (uid to name)))
            },
            onDismiss = { viewingFoodie = null }
        )
    }

    if (showQuickLogDialog) {
        QuickLogPopularDialog(
            selectedCity = if (selectedCityFilter == "All Cities") profilePrefs.selectedCity else selectedCityFilter,
            selectedNeighborhood = profilePrefs.selectedNeighborhood,
            anchorLat = anchorCoords.first,
            anchorLng = anchorCoords.second,
            dietaryPreference = profilePrefs.dietaryPreference,
            existingSpots = state.allSpots,
            onOpenChangeLocation = { showChangeLocationDialog = true },
            onBookmarkPopular = onBookmarkPopularItem,
            onQuickRankPopular = onQuickRankPopularItem,
            onLogCustomSpot = { prefillName ->
                editingSpot = if (prefillName.isNotBlank()) {
                    FoodSpotRank(
                        restaurantName = prefillName,
                        city = defaultCity,
                        neighborhood = profilePrefs.selectedNeighborhood
                    )
                } else null
                promoteToBeen = false
                showQuickLogDialog = false
                showLogDialog = true
            },
            onDismiss = { showQuickLogDialog = false }
        )
    }

    if (showChangeLocationDialog) {
        ChangeLocationDialog(
            currentCity = profilePrefs.selectedCity,
            currentNeighborhood = profilePrefs.selectedNeighborhood,
            allSpots = state.allSpots,
            onSelectLocation = { city, area, lat, lng ->
                anchorCoords = lat to lng
                selectedCityFilter = city
                updateProfilePrefs(
                    profilePrefs.copy(
                        selectedCity = city,
                        selectedNeighborhood = area
                    )
                )
            },
            onDismiss = { showChangeLocationDialog = false }
        )
    }

    val activeImportChannel = importerChannel
    if (activeImportChannel != null) {
        SaveFromImporterDialog(
            initialChannel = activeImportChannel,
            defaultCity = defaultCity,
            currency = currency,
            importAiState = foodImportAiState,
            onExtractWithAi = { rawText, platform, bmp ->
                onParseImportedFoodSpots(rawText, platform, defaultCity, bmp)
            },
            onSaveSelected = { drafts, asBeen, listTitle ->
                onSaveImportedDrafts(drafts, asBeen, listTitle)
            },
            onClearImportState = onClearFoodImportState,
            onDismiss = { importerChannel = null }
        )
    }

    if (showWeeklyDigestDialog) {
        WeeklyDigestDetailDialog(
            digest = weeklyDigest,
            onQuickLog = { showQuickLogDialog = true },
            onDismiss = { showWeeklyDigestDialog = false }
        )
    }

    if (showEditProfileDialog) {
        EditTasteProfileDialog(
            initial = profilePrefs,
            onSave = { updated -> updateProfilePrefs(updated) },
            onDismiss = { showEditProfileDialog = false }
        )
    }

    if (showShareQrDialog) {
        ShareProfileQrDialog(
            displayName = authorDisplayName,
            profilePrefs = profilePrefs,
            rankedCount = state.beenSpots.size,
            onInviteShared = {
                updateProfilePrefs(profilePrefs.copy(invitesSentCount = profilePrefs.invitesSentCount + 1))
            },
            onDismiss = { showShareQrDialog = false }
        )
    }

    if (showNotificationsDialog) {
        TasteNotificationsDialog(
            notifications = notifications,
            suggestedTwins = tasteTwins,
            followedUids = state.followedUids,
            onToggleFollow = onToggleFollowAuthor,
            onOpenFoodieProfile = { uid, name -> viewingFoodie = uid to name },
            onRankPlace = { showQuickLogDialog = true },
            onDismiss = { showNotificationsDialog = false }
        )
    }

    if (showFindFriendsDialog) {
        FindFriendsInviteDialog(
            twins = tasteTwins,
            followedUids = state.followedUids,
            handle = profilePrefs.handle,
            city = profilePrefs.selectedCity,
            onToggleFollow = onToggleFollowAuthor,
            onOpenFoodieProfile = { uid, name -> viewingFoodie = uid to name },
            onInviteShared = {
                updateProfilePrefs(profilePrefs.copy(invitesSentCount = profilePrefs.invitesSentCount + 1))
            },
            onDismiss = { showFindFriendsDialog = false }
        )
    }

    if (showSettingsTrustDialog) {
        TasteSettingsAndTrustDialog(
            displayName = authorDisplayName,
            profilePrefs = profilePrefs,
            wantToGoCount = state.wantToTrySpots.size,
            onEditProfile = { showEditProfileDialog = true },
            onOpenWantToGo = {
                selectedTab = 0
                showWantToTry = true
            },
            onTogglePrivateAccount = { isPriv ->
                updateProfilePrefs(profilePrefs.copy(isPrivateAccount = isPriv))
            },
            onUnblockUser = { uid ->
                updateProfilePrefs(profilePrefs.copy(blockedUsers = profilePrefs.blockedUsers - uid))
            },
            onDismiss = { showSettingsTrustDialog = false }
        )
    }

    if (showClubLeaderboardDialog) {
        val tasteXp = (companionStreak.currentStreakDays * 25) +
            (state.beenSpots.size * 35) +
            companionStreak.bonusXp
        val clubEntries = remember(
            authorDisplayName,
            profilePrefs.handle,
            profilePrefs.selectedCity,
            tasteXp,
            companionStreak,
            state.beenSpots.size
        ) {
            CompanionProgressEngine.buildLeaderboard(
                currentUserName = authorDisplayName,
                currentUserHandle = profilePrefs.handle,
                currentCity = profilePrefs.selectedCity,
                userXp = tasteXp,
                userStreak = companionStreak.currentStreakDays,
                userSpots = state.beenSpots.size,
                userPreset = companionStreak.preset
            )
        }
        WeeklyLeaderboardDialog(
            entries = clubEntries,
            onDismiss = { showClubLeaderboardDialog = false }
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
    val activeShareSpot = sharingSpot
    if (activeShareSpot != null) {
        val (spot, rank) = activeShareSpot
        ShareTasteTargetDialog(
            title = "Share Unfiltered Take",
            subtitle = "${spot.restaurantName} · ${TasteSentimentTier.fromKey(spot.sentimentTier).label}",
            onSelectTarget = { target ->
                TasteShareCard.shareSpotCard(context, spot, rank, currency, target)
                sharingSpot = null
            },
            onDismiss = { sharingSpot = null }
        )
    }

    val activeShareList = sharingList
    if (activeShareList != null) {
        val (list, spots) = activeShareList
        ShareTasteTargetDialog(
            title = "Share Restaurant List",
            subtitle = "${list.title} · ${spots.size} ${if (spots.size == 1) "spot" else "spots"}",
            onSelectTarget = { target ->
                TasteShareCard.shareListCard(context, list, spots, currency, target)
                sharingList = null
            },
            onDismiss = { sharingList = null }
        )
    }

    if (sharingPersonality) {
        ShareTasteTargetDialog(
            title = "Share Food Personality",
            subtitle = state.personality.archetypeTitle,
            onSelectTarget = { target ->
                TasteShareCard.sharePersonalityCard(
                    context = context,
                    authorName = authorDisplayName,
                    personality = state.personality,
                    followedDishes = followedDishCategories,
                    target = target
                )
                sharingPersonality = false
            },
            onDismiss = { sharingPersonality = false }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RankingsTabContent(
    beenSpots: List<FoodSpotRank>,
    wantToTrySpots: List<FoodSpotRank>,
    allSpots: List<FoodSpotRank>,
    showWantToTry: Boolean,
    onToggleWantToTry: (Boolean) -> Unit,
    cities: List<String>,
    selectedCity: String,
    onSelectCity: (String) -> Unit,
    selectedNeighborhood: String,
    anchorLat: Double,
    anchorLng: Double,
    dietaryPreference: DietaryPreference,
    onSelectDietary: (DietaryPreference) -> Unit,
    unlockProgress: TasteUnlockProgress,
    selectedDishFilter: String,
    onSelectDishFilter: (String) -> Unit,
    followedDishCategories: Set<String>,
    safeToSpend: Double,
    currency: String,
    onOpenImporter: (SavedImportChannel) -> Unit,
    onQuickRankPopular: (PopularSpotCatalogItem) -> Unit,
    onBookmarkPopular: (PopularSpotCatalogItem) -> Unit,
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
    val filtered = remember(baseList, selectedCity, selectedDishFilter, dietaryPreference) {
        baseList.filter { spot ->
            val cityOk = matchesCityFilter(spot.city, selectedCity)
            val dietOk = matchesDietaryPreference(
                pref = dietaryPreference,
                cuisine = spot.cuisine,
                dishes = spot.signatureDishes,
                restaurantName = spot.restaurantName,
                note = spot.unfilteredNote
            )
            val dishOk = selectedDishFilter == "All Dishes" || matchesDishCategory(
                categoryKey = selectedDishFilter,
                cuisine = spot.cuisine,
                dishes = spot.signatureDishes,
                restaurantName = spot.restaurantName,
                note = spot.unfilteredNote
            )
            cityOk && dietOk && dishOk
        }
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

        // City filter chips (Bangalore, Hyderabad & more)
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

        // Dish category filter chips (followed dishes first)
        item {
            val orderedDishes = remember(followedDishCategories) {
                val all = FOLLOWABLE_DISH_CATEGORIES.map { it.key }
                listOf("All Dishes") + all.sortedByDescending { it in followedDishCategories }
            }
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(orderedDishes) { dishCat ->
                    val active = dishCat == selectedDishFilter
                    val isFollowed = dishCat in followedDishCategories
                    Surface(
                        color = if (active) tc.lemon else tc.surface,
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(
                            1.dp,
                            when {
                                active -> tc.lemon
                                isFollowed -> tc.accentPrimary.copy(alpha = 0.45f)
                                else -> tc.border
                            }
                        ),
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable { onSelectDishFilter(dishCat) }
                    ) {
                        Text(
                            text = if (isFollowed && dishCat != "All Dishes") "$dishCat ★" else dishCat,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (active) tc.lemonInk else tc.inkPrimary,
                            fontWeight = if (active || isFollowed) FontWeight.Bold else FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }

        // Dietary Preference quick filter strip
        item {
            DietaryPreferenceStrip(
                selected = dietaryPreference,
                onSelect = onSelectDietary
            )
        }

        // Quick Multi-Channel Import Cards (Swiggy, Zomato, Toing, Ownly, Instagram Reels, Maps/WhatsApp)
        item {
            QuickImportOnboardingStrip(onOpenImporter = onOpenImporter)
        }

        // City Classics quick-rank checklist on Been tab; Most Saved Near You on Saved/Want-to-Try tab
        if (!showWantToTry) {
            item {
                CityClassicsStarterCard(
                    selectedCity = selectedCity,
                    dietaryPreference = dietaryPreference,
                    existingSpots = allSpots,
                    onQuickLogClassic = onQuickRankPopular
                )
            }
        } else {
            item {
                MostSavedNearYouSection(
                    selectedCity = selectedCity,
                    selectedNeighborhood = selectedNeighborhood,
                    anchorLat = anchorLat,
                    anchorLng = anchorLng,
                    dietaryPreference = dietaryPreference,
                    existingSpots = allSpots,
                    onBookmarkPopular = onBookmarkPopular
                )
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
                                text = "Quick This-or-That Pick",
                                style = MaterialTheme.typography.titleSmall,
                                color = tc.accentPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "No stars. No numbers. Just tap which meal felt better to sharpen your rank.",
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
                            val spotCoords = FoodSpotGeocoder.resolveForDisplay(spot)
                            val distLabel = TasteRankEngine.formatDistanceKm(
                                TasteRankEngine.computeDistanceKm(anchorLat, anchorLng, spotCoords.first, spotCoords.second)
                            )
                            val locText = buildString {
                                append(spot.cuisine)
                                if (spot.neighborhood.isNotBlank()) append(" · ${spot.neighborhood}")
                                append(" · ${normalizeClinkCity(spot.city)}")
                                if (distLabel.isNotBlank()) append(" · $distLabel")
                            }
                            Text(
                                text = locText,
                                style = MaterialTheme.typography.bodySmall,
                                color = tc.inkMuted
                            )
                        }

                        if (!showWantToTry) {
                            Spacer(Modifier.width(10.dp))
                            val feelingBg = when (tier) {
                                TasteSentimentTier.LOVED -> tc.lemon
                                TasteSentimentTier.FINE -> tc.warningSoft
                                TasteSentimentTier.SKIP -> tc.alertSoft
                            }
                            val feelingFg = when (tier) {
                                TasteSentimentTier.LOVED -> tc.lemonInk
                                TasteSentimentTier.FINE -> tc.warning
                                TasteSentimentTier.SKIP -> tc.alert
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                StatusPill(
                                    text = if (unlockProgress.rankScoreUnlocked) {
                                        "${tier.emojiLabel} · ${String.format(java.util.Locale.US, "%.1f", spot.rankScore)}"
                                    } else {
                                        tier.label
                                    },
                                    backgroundColor = feelingBg,
                                    contentColor = feelingFg
                                )
                                if (spot.comparisonsCount > 0) {
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = "${spot.comparisonsCount} picks",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = tc.inkMuted
                                    )
                                }
                            }
                        } else {
                            StatusPill(
                                text = "Saved",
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
                                    StatusPill(
                                        text = TasteSentimentTier.fromKey(spot.sentimentTier).emojiLabel,
                                        backgroundColor = tc.lemonSoft,
                                        contentColor = tc.inkPrimary
                                    )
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
                            TextButton(
                                onClick = { onShareList(list, resolvedSpots) },
                                modifier = Modifier.testTag("list_share_button_${list.id}")
                            ) {
                                Icon(Icons.Filled.Share, contentDescription = "Share to WhatsApp or Instagram Stories", tint = tc.inkPrimary, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("WhatsApp / Story", color = tc.inkPrimary, fontWeight = FontWeight.SemiBold)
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

package com.example.ui.preview

import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudQueue
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.TroveNotificationHelper
import com.example.data.billing.PlayBillingUiState
import com.example.data.domain.FinancialEngine
import com.example.data.domain.TasteRankEngine
import com.example.data.model.ActionablePlanResult
import com.example.data.model.AiAnalysisDraft
import com.example.data.model.AiPalateSuggestion
import com.example.data.model.CategoryBudget
import com.example.data.model.ContingencyPlanResult
import com.example.data.model.CoreCategory
import com.example.data.model.CuratedFoodList
import com.example.data.model.ExpenseCategory
import com.example.data.model.ExpenseRecord
import com.example.data.model.FoodSpotRank
import com.example.data.model.FoodVisitStatus
import com.example.data.model.GroundedResearchMode
import com.example.data.model.GroundedResearchState
import com.example.data.model.LifeCalendarEvent
import com.example.data.model.LifestyleRecommendation
import com.example.data.model.NaturalLanguageSearchResult
import com.example.data.model.RecurringBill
import com.example.data.model.SavedContentItem
import com.example.data.model.SavingsGoal
import com.example.data.model.ScannedReceiptDraft
import com.example.data.model.SmartAllocationRecommendation
import com.example.data.model.SubscriptionQuota
import com.example.data.model.TasteComment
import com.example.data.model.TasteSentimentTier
import com.example.data.model.TrovePlanTier
import com.example.data.model.UserCardVariant
import com.example.data.model.UserCollection
import com.example.data.model.UserProfile
import com.example.data.repository.AttachedBinaryFile
import com.example.data.repository.GeminiAiService
import com.example.data.repository.GroundedAiService
import com.example.ui.components.TroveBottomBar
import com.example.ui.components.TroveNavigationRail
import com.example.ui.components.TroveTab
import com.example.ui.screens.AddContentScreen
import com.example.ui.screens.CollectionsScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LifeCalendarScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.SpendingScreen
import com.example.ui.screens.TrovePlansDialog
import com.example.ui.screens.taste.TasteClubScreen
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.LocalTroveColors
import com.example.ui.viewmodel.AiTaskState
import com.example.ui.viewmodel.TasteClubUiState
import com.example.ui.viewmodel.TroveDashboardState
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import java.util.UUID

private const val LOCAL_PREVIEW_UID = "local_debug_preview"

/**
 * Strictly local, in-memory debug preview shell so developers can test every Trove screen
 * immediately without signing in repeatedly. Never reads from or writes to Firestore;
 * tapping "Sign In" switches to real Google Sign-In and cloud-synced Firestore.
 */
@Composable
fun LocalPreviewShell(
    themeMode: AppThemeMode,
    onThemeModeChange: (AppThemeMode) -> Unit,
    sharedUrl: String?,
    sharedText: String?,
    sharedImageUri: Uri?,
    sharedFileUri: Uri?,
    sharedFileMime: String?,
    onConsumeSharedPayload: () -> Unit,
    onRequestSignIn: () -> Unit
) {
    val context = LocalContext.current
    val tc = LocalTroveColors.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val aiService = remember { GeminiAiService() }
    val groundedAiService = remember { GroundedAiService() }

    var profile by remember {
        mutableStateOf(
            UserProfile(
                userId = LOCAL_PREVIEW_UID,
                displayName = "Explorer",
                currency = "INR",
                monthlyIncome = 85000.0,
                essentialExpensesMonthly = 30000.0,
                reservedSavingsMonthly = 15000.0,
                contingencyReserve = 10000.0,
                monthlyBudgetLimit = 40000.0
            )
        )
    }
    var collections by remember { mutableStateOf(seedPreviewCollections()) }
    var savedItems by remember { mutableStateOf(seedPreviewItems()) }
    var expenses by remember { mutableStateOf(seedPreviewExpenses()) }
    var budgets by remember { mutableStateOf(seedPreviewBudgets()) }
    var goals by remember { mutableStateOf(seedPreviewGoals()) }
    var cards by remember {
        mutableStateOf(
            listOf(
                UserCardVariant(
                    id = "card_1",
                    userId = LOCAL_PREVIEW_UID,
                    bankName = "HDFC Bank",
                    cardVariant = "Millennia",
                    cardType = "CREDIT"
                )
            )
        )
    }
    var calendarEvents by remember { mutableStateOf(seedPreviewCalendarEvents()) }
    var recurringBills by remember { mutableStateOf(seedPreviewRecurringBills()) }
    var foodSpots by remember { mutableStateOf(seedPreviewFoodSpots()) }
    var foodLists by remember {
        mutableStateOf(
            listOf(
                CuratedFoodList(
                    id = "list_weekend",
                    userId = LOCAL_PREVIEW_UID,
                    title = "Weekend Indiranagar Picks",
                    city = "Bengaluru",
                    description = "Favorite cafés and unfiltered dining spots",
                    spotIds = listOf("spot_1", "spot_2")
                )
            )
        )
    }
    var subscriptionQuota by remember {
        mutableStateOf(SubscriptionQuota(userId = LOCAL_PREVIEW_UID, planTier = TrovePlanTier.FREE.key))
    }

    var searchState by remember { mutableStateOf<AiTaskState<NaturalLanguageSearchResult>>(AiTaskState.Idle) }
    var recommendationsState by remember { mutableStateOf<AiTaskState<List<LifestyleRecommendation>>>(AiTaskState.Idle) }
    var analysisState by remember { mutableStateOf<AiTaskState<AiAnalysisDraft>>(AiTaskState.Idle) }
    var allocationState by remember { mutableStateOf<AiTaskState<SmartAllocationRecommendation>>(AiTaskState.Idle) }
    var contingencyState by remember { mutableStateOf<AiTaskState<ContingencyPlanResult>>(AiTaskState.Idle) }
    var categoryActionState by remember { mutableStateOf<AiTaskState<String>>(AiTaskState.Idle) }
    var planBuilderState by remember { mutableStateOf<AiTaskState<ActionablePlanResult>>(AiTaskState.Idle) }
    var receiptScanState by remember { mutableStateOf<AiTaskState<ScannedReceiptDraft>>(AiTaskState.Idle) }
    var groundedResearchState by remember { mutableStateOf<GroundedResearchState>(GroundedResearchState.Idle) }
    var palateAiState by remember { mutableStateOf<AiTaskState<List<AiPalateSuggestion>>>(AiTaskState.Idle) }

    var selectedTab by remember { mutableStateOf(TroveTab.HOME) }
    var targetCollectionId by remember { mutableStateOf<String?>(null) }
    var targetItem by remember { mutableStateOf<SavedContentItem?>(null) }
    var showFullCalendar by remember { mutableStateOf(false) }
    var showTasteClub by remember { mutableStateOf(false) }
    var showPlansDialog by remember { mutableStateOf(false) }

    fun toast(message: String) {
        scope.launch { snackbarHostState.showSnackbar(message) }
    }

    val currentMonthExpenses = remember(expenses) {
        FinancialEngine.filterExpensesForMonth(expenses, FinancialEngine.currentMonthKey())
    }
    val safeToSpend = remember(profile, currentMonthExpenses) {
        FinancialEngine.calculateSafeToSpend(profile, currentMonthExpenses)
    }
    val dashboardState = remember(
        profile, collections, savedItems, expenses, budgets, goals, cards, calendarEvents, recurringBills, safeToSpend
    ) {
        TroveDashboardState(
            isLoading = false,
            profile = profile,
            collections = collections,
            savedItems = savedItems,
            expenses = expenses,
            budgets = budgets,
            savingsGoals = goals,
            cards = cards,
            calendarEvents = calendarEvents,
            recurringBills = recurringBills,
            safeToSpend = safeToSpend,
            moneySavingAlerts = FinancialEngine.generateMoneySavingAlerts(profile, safeToSpend, expenses, budgets, savedItems),
            activeCardOffers = FinancialEngine.getActiveOffersForUserCards(cards),
            calendarConflictIds = FinancialEngine.detectCalendarConflicts(calendarEvents)
        )
    }

    val tasteState = remember(foodSpots, foodLists) {
        val been = foodSpots.filter { it.visitStatus == FoodVisitStatus.BEEN.key }.sortedByDescending { it.rankScore }
        val want = foodSpots.filter { it.visitStatus == FoodVisitStatus.WANT_TO_TRY.key }
        TasteClubUiState(
            isLoading = false,
            beenSpots = been,
            wantToTrySpots = want,
            allSpots = foodSpots,
            curatedLists = foodLists,
            communityFeed = emptyList(),
            followedUids = emptySet(),
            personality = TasteRankEngine.analyzeFoodPersonality(foodSpots, foodLists)
        )
    }

    val onSelectNavTab: (TroveTab) -> Unit = { tab ->
        showFullCalendar = false
        showTasteClub = false
        selectedTab = tab
        if (tab != TroveTab.COLLECTIONS) {
            targetCollectionId = null
            targetItem = null
        }
    }

    val runResearch: (String, GroundedResearchMode, Double?, Double?) -> Unit = { query, mode, lat, lng ->
        scope.launch {
            groundedResearchState = GroundedResearchState.InProgress("Preparing ${mode.label}...")
            groundedAiService.runGroundedResearch(
                query = query,
                mode = mode,
                currency = profile.currency,
                safeToSpend = safeToSpend.safeToSpend,
                savedItems = savedItems,
                cards = cards,
                rankedSpots = tasteState.beenSpots,
                userLatitude = lat,
                userLongitude = lng,
                onProgress = { step, text ->
                    groundedResearchState = GroundedResearchState.InProgress(step, text)
                }
            ).fold(
                onSuccess = { groundedResearchState = GroundedResearchState.Success(it) },
                onFailure = {
                    groundedResearchState = GroundedResearchState.Error(
                        it.localizedMessage ?: "Live grounded research failed."
                    )
                }
            )
        }
    }

    LaunchedEffect(sharedUrl, sharedText, sharedImageUri, sharedFileUri) {
        if (sharedUrl != null || sharedText != null || sharedImageUri != null || sharedFileUri != null) {
            showFullCalendar = false
            showTasteClub = false
            selectedTab = TroveTab.ADD
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(tc.canvas)
    ) {
        val useNavRail = maxWidth >= 700.dp

        Scaffold(
            containerColor = tc.canvas,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!useNavRail) {
                    TroveBottomBar(selectedTab = selectedTab, onSelectTab = onSelectNavTab)
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavRail) {
                    TroveNavigationRail(selectedTab = selectedTab, onSelectTab = onSelectNavTab)
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize()
                ) {
                    // Compact Local Test Preview Banner with 1-tap Google Sign-In
                    Surface(
                        color = tc.accentSoft,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("preview_mode_banner")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.CloudQueue,
                                    contentDescription = "Local Preview Mode",
                                    tint = tc.accentPrimary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "Local Test Mode · Sign in to sync cloud data",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = tc.inkPrimary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            TextButton(
                                onClick = onRequestSignIn,
                                colors = ButtonDefaults.textButtonColors(contentColor = tc.accentPrimary),
                                shape = RoundedCornerShape(50),
                                modifier = Modifier.testTag("preview_sign_in_button")
                            ) {
                                Text("Sign In", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .widthIn(max = 920.dp)
                            .fillMaxWidth()
                    ) {
                        val activeRouteKey = when {
                            showFullCalendar -> "CALENDAR"
                            showTasteClub -> "TASTE_CLUB"
                            else -> selectedTab.name
                        }
                        AnimatedContent(
                            targetState = activeRouteKey,
                            transitionSpec = {
                                (fadeIn(tween(200)) + slideInVertically(tween(200)) { it / 28 }) togetherWith
                                    fadeOut(tween(150))
                            },
                            label = "preview_screen_transition"
                        ) { routeKey ->
                            when (routeKey) {
                                "CALENDAR" -> {
                                    LifeCalendarScreen(
                                        state = dashboardState,
                                        planBuilderState = planBuilderState,
                                        onBack = { showFullCalendar = false },
                                        onGeneratePlan = { planType, goal ->
                                            scope.launch {
                                                planBuilderState = AiTaskState.Loading
                                                aiService.generateActionablePlan(
                                                    planType = planType,
                                                    userGoal = goal,
                                                    items = savedItems,
                                                    safeToSpend = safeToSpend.safeToSpend,
                                                    currency = profile.currency
                                                ).fold(
                                                    onSuccess = { planBuilderState = AiTaskState.Success(it) },
                                                    onFailure = {
                                                        planBuilderState = AiTaskState.Error(it.localizedMessage ?: "Plan failed.")
                                                    }
                                                )
                                            }
                                        },
                                        onClearGeneratedPlan = { planBuilderState = AiTaskState.Idle },
                                        onAddEvent = { evt ->
                                            val saved = evt.copy(id = "evt_${UUID.randomUUID().toString().take(8)}", userId = LOCAL_PREVIEW_UID)
                                            calendarEvents = listOf(saved) + calendarEvents
                                            TroveNotificationHelper.scheduleCalendarReminder(context, saved, profile.currency)
                                            toast("Added '${saved.title}' to calendar.")
                                        },
                                        onAddPlannedExpense = { exp ->
                                            expenses = listOf(exp.copy(id = "exp_${UUID.randomUUID().toString().take(8)}", userId = LOCAL_PREVIEW_UID)) + expenses
                                            toast("Logged planned expense.")
                                        },
                                        onToggleCompleted = { id, done ->
                                            calendarEvents = calendarEvents.map { if (it.id == id) it.copy(completed = done) else it }
                                        },
                                        onDeleteEvent = { id ->
                                            calendarEvents = calendarEvents.filterNot { it.id == id }
                                            toast("Removed plan.")
                                        }
                                    )
                                }

                                "TASTE_CLUB" -> {
                                    TasteClubScreen(
                                        state = tasteState,
                                        currentUserId = LOCAL_PREVIEW_UID,
                                        authorDisplayName = profile.displayName,
                                        safeToSpend = safeToSpend.safeToSpend,
                                        currency = profile.currency,
                                        palateAiState = palateAiState,
                                        onBack = { showTasteClub = false },
                                        onSaveFoodSpot = { spot, _, _ ->
                                            val id = spot.id.ifBlank { "spot_${UUID.randomUUID().toString().take(8)}" }
                                            val updated = spot.copy(id = id, userId = LOCAL_PREVIEW_UID)
                                            foodSpots = if (foodSpots.any { it.id == id }) {
                                                foodSpots.map { if (it.id == id) updated else it }
                                            } else {
                                                listOf(updated) + foodSpots
                                            }
                                            toast("Saved '${updated.restaurantName}'.")
                                        },
                                        onRecordHeadToHeadWin = { winner, loser ->
                                            val (newWScore, newLScore) = TasteRankEngine.applyHeadToHeadMatchup(winner, loser)
                                            foodSpots = foodSpots.map {
                                                when (it.id) {
                                                    winner.id -> it.copy(rankScore = newWScore, comparisonsCount = it.comparisonsCount + 1)
                                                    loser.id -> it.copy(rankScore = newLScore, comparisonsCount = it.comparisonsCount + 1)
                                                    else -> it
                                                }
                                            }
                                            toast("${winner.restaurantName} ranked higher!")
                                        },
                                        onDeleteFoodSpot = { id ->
                                            foodSpots = foodSpots.filterNot { it.id == id }
                                            toast("Spot removed.")
                                        },
                                        onCreateFoodList = { title, city, desc, ids ->
                                            val created = CuratedFoodList(
                                                id = "list_${UUID.randomUUID().toString().take(8)}",
                                                userId = LOCAL_PREVIEW_UID,
                                                title = title,
                                                city = city,
                                                description = desc,
                                                spotIds = ids
                                            )
                                            foodLists = listOf(created) + foodLists
                                            toast("Created list '$title'.")
                                        },
                                        onToggleSpotInList = { list, spotId ->
                                            val nextIds = if (spotId in list.spotIds) list.spotIds - spotId else list.spotIds + spotId
                                            foodLists = foodLists.map { if (it.id == list.id) it.copy(spotIds = nextIds) else it }
                                        },
                                        onDeleteFoodList = { id ->
                                            foodLists = foodLists.filterNot { it.id == id }
                                            toast("Deleted list.")
                                        },
                                        onToggleClink = { toast("Sign in with Google to interact with the community feed.") },
                                        onToggleFollowAuthor = { _, _ -> toast("Sign in with Google to follow foodies.") },
                                        onBookmarkFeedPost = { toast("Sign in with Google to bookmark community posts.") },
                                        onBookmarkLeaderboardEntry = { entry ->
                                            foodSpots = listOf(
                                                FoodSpotRank(
                                                    id = "spot_${UUID.randomUUID().toString().take(8)}",
                                                    userId = LOCAL_PREVIEW_UID,
                                                    restaurantName = entry.restaurantName,
                                                    city = entry.city,
                                                    cuisine = entry.cuisine,
                                                    visitStatus = FoodVisitStatus.WANT_TO_TRY.key
                                                )
                                            ) + foodSpots
                                            toast("Added '${entry.restaurantName}' to Want to Try.")
                                        },
                                        onObservePostComments = { flowOf(emptyList<TasteComment>()) },
                                        onAddComment = { _, _, _ -> toast("Sign in with Google to post comments.") },
                                        onDeleteComment = { _, _ -> },
                                        onDeleteOwnCommunityPost = { },
                                        onGeneratePalateMatches = {
                                            scope.launch {
                                                palateAiState = AiTaskState.Loading
                                                aiService.generatePalateSuggestions(
                                                    rankedSpots = tasteState.beenSpots,
                                                    safeToSpend = safeToSpend.safeToSpend,
                                                    currency = profile.currency
                                                ).fold(
                                                    onSuccess = { palateAiState = AiTaskState.Success(it) },
                                                    onFailure = {
                                                        palateAiState = AiTaskState.Error(it.localizedMessage ?: "Palate AI failed.")
                                                    }
                                                )
                                            }
                                        },
                                        onLogDiningExpense = { exp ->
                                            expenses = listOf(exp.copy(id = "exp_${UUID.randomUUID().toString().take(8)}", userId = LOCAL_PREVIEW_UID)) + expenses
                                            toast("Dining expense logged.")
                                        },
                                        onRepositionSpot = { id, lat, lng ->
                                            foodSpots = foodSpots.map { if (it.id == id) it.copy(latitude = lat, longitude = lng) else it }
                                            toast("Pin updated.")
                                        },
                                        groundedResearchState = groundedResearchState,
                                        onRunGroundedResearch = runResearch,
                                        onClearGroundedResearch = { groundedResearchState = GroundedResearchState.Idle }
                                    )
                                }

                                else -> when (TroveTab.valueOf(routeKey)) {
                                    TroveTab.HOME -> {
                                        HomeScreen(
                                            state = dashboardState,
                                            searchState = searchState,
                                            recommendationsState = recommendationsState,
                                            groundedResearchState = groundedResearchState,
                                            onSearchSubmit = { query ->
                                                scope.launch {
                                                    searchState = AiTaskState.Loading
                                                    aiService.runNaturalLanguageSearch(
                                                        query = query,
                                                        items = savedItems,
                                                        summary = safeToSpend,
                                                        cards = cards,
                                                        currency = profile.currency
                                                    ).fold(
                                                        onSuccess = { searchState = AiTaskState.Success(it) },
                                                        onFailure = {
                                                            searchState = AiTaskState.Error(it.localizedMessage ?: "Search failed.")
                                                        }
                                                    )
                                                }
                                            },
                                            onClearSearch = { searchState = AiTaskState.Idle },
                                            onRunGroundedResearch = runResearch,
                                            onClearGroundedResearch = { groundedResearchState = GroundedResearchState.Idle },
                                            onRefreshRecommendations = {
                                                scope.launch {
                                                    recommendationsState = AiTaskState.Loading
                                                    aiService.generatePersonalizedRecommendations(
                                                        profile = profile,
                                                        summary = safeToSpend,
                                                        items = savedItems
                                                    ).fold(
                                                        onSuccess = { recommendationsState = AiTaskState.Success(it) },
                                                        onFailure = {
                                                            recommendationsState = AiTaskState.Error(it.localizedMessage ?: "Recommendations failed.")
                                                        }
                                                    )
                                                }
                                            },
                                            onNavigateTab = { selectedTab = it },
                                            onOpenCollection = { colId ->
                                                targetCollectionId = colId
                                                targetItem = null
                                                selectedTab = TroveTab.COLLECTIONS
                                            },
                                            onOpenItem = { item ->
                                                targetItem = item
                                                targetCollectionId = item.primaryCollectionId
                                                selectedTab = TroveTab.COLLECTIONS
                                            },
                                            onOpenCalendar = {
                                                showTasteClub = false
                                                showFullCalendar = true
                                            },
                                            rankedSpotsCount = tasteState.beenSpots.size,
                                            onOpenTasteClub = {
                                                showFullCalendar = false
                                                showTasteClub = true
                                            }
                                        )
                                    }

                                    TroveTab.SPENDING -> {
                                        SpendingScreen(
                                            state = dashboardState,
                                            allocationState = allocationState,
                                            contingencyState = contingencyState,
                                            receiptScanState = receiptScanState,
                                            onAddExpense = { exp ->
                                                expenses = listOf(exp.copy(id = "exp_${UUID.randomUUID().toString().take(8)}", userId = LOCAL_PREVIEW_UID)) + expenses
                                                toast("Expense saved (local test mode).")
                                            },
                                            onUpdateExpense = { exp ->
                                                expenses = expenses.map { if (it.id == exp.id) exp else it }
                                                toast("Expense updated.")
                                            },
                                            onConfirmPlannedAsActual = { id ->
                                                expenses = expenses.map { if (it.id == id) it.copy(planned = false) else it }
                                                toast("Marked as spent.")
                                            },
                                            onDeleteExpense = { id ->
                                                expenses = expenses.filterNot { it.id == id }
                                                toast("Expense deleted.")
                                            },
                                            onScanReceiptBitmap = { bitmap: Bitmap ->
                                                scope.launch {
                                                    receiptScanState = AiTaskState.Loading
                                                    aiService.scanReceiptPhoto(bitmap, profile.currency).fold(
                                                        onSuccess = { receiptScanState = AiTaskState.Success(it) },
                                                        onFailure = {
                                                            receiptScanState = AiTaskState.Error(it.localizedMessage ?: "Receipt scan failed.")
                                                        }
                                                    )
                                                }
                                            },
                                            onClearReceiptScan = { receiptScanState = AiTaskState.Idle },
                                            onAddRecurringBill = { bill ->
                                                val created = bill.copy(id = "bill_${UUID.randomUUID().toString().take(8)}", userId = LOCAL_PREVIEW_UID)
                                                recurringBills = listOf(created) + recurringBills
                                                toast("Recurring bill added.")
                                            },
                                            onToggleRecurringBillActive = { bill ->
                                                recurringBills = recurringBills.map { if (it.id == bill.id) it.copy(active = !it.active) else it }
                                            },
                                            onLogRecurringBillForMonth = { bill, monthKey ->
                                                val newExp = ExpenseRecord(
                                                    id = "exp_${UUID.randomUUID().toString().take(8)}",
                                                    userId = LOCAL_PREVIEW_UID,
                                                    title = bill.title,
                                                    category = bill.category,
                                                    originalAmount = bill.amount,
                                                    finalAmount = bill.amount,
                                                    planned = false,
                                                    merchantName = bill.merchantName,
                                                    note = "Recurring bill ($monthKey)"
                                                )
                                                expenses = listOf(newExp) + expenses
                                                recurringBills = recurringBills.map {
                                                    if (it.id == bill.id) it.copy(lastLoggedMonthKey = monthKey) else it
                                                }
                                                toast("Logged '${bill.title}'.")
                                            },
                                            onDeleteRecurringBill = { id ->
                                                recurringBills = recurringBills.filterNot { it.id == id }
                                                toast("Recurring bill removed.")
                                            },
                                            onUpdateFinancialBaseline = { inc, ess, sav, cont, bud ->
                                                profile = profile.copy(
                                                    monthlyIncome = inc,
                                                    essentialExpensesMonthly = ess,
                                                    reservedSavingsMonthly = sav,
                                                    contingencyReserve = cont,
                                                    monthlyBudgetLimit = bud
                                                )
                                                toast("Baseline updated.")
                                            },
                                            onSaveCategoryBudget = { category, amount ->
                                                val existing = budgets.firstOrNull { it.category == category.key }
                                                budgets = if (existing != null) {
                                                    budgets.map { if (it.category == category.key) it.copy(allocatedAmount = amount) else it }
                                                } else {
                                                    budgets + CategoryBudget(
                                                        id = "bud_${category.key.lowercase()}",
                                                        userId = LOCAL_PREVIEW_UID,
                                                        category = category.key,
                                                        allocatedAmount = amount
                                                    )
                                                }
                                                toast("Budget updated.")
                                            },
                                            onAddSavingsGoal = { title, target, saved, date ->
                                                goals = listOf(
                                                    SavingsGoal(
                                                        id = "goal_${UUID.randomUUID().toString().take(8)}",
                                                        userId = LOCAL_PREVIEW_UID,
                                                        title = title,
                                                        targetAmount = target,
                                                        savedAmount = saved,
                                                        targetDateLabel = date
                                                    )
                                                ) + goals
                                                toast("Goal created.")
                                            },
                                            onContributeGoal = { goal, delta ->
                                                goals = goals.map {
                                                    if (it.id == goal.id) it.copy(savedAmount = (it.savedAmount + delta).coerceAtLeast(0.0)) else it
                                                }
                                            },
                                            onDeleteGoal = { id ->
                                                goals = goals.filterNot { it.id == id }
                                            },
                                            onRunSmartAllocation = {
                                                scope.launch {
                                                    allocationState = AiTaskState.Loading
                                                    aiService.generateSmartAllocation(profile, expenses).fold(
                                                        onSuccess = { allocationState = AiTaskState.Success(it) },
                                                        onFailure = { allocationState = AiTaskState.Error(it.localizedMessage ?: "Allocation failed.") }
                                                    )
                                                }
                                            },
                                            onApplySmartAllocation = { allocMap ->
                                                budgets = allocMap.map { (catKey, amt) ->
                                                    CategoryBudget(
                                                        id = "bud_${catKey.lowercase()}",
                                                        userId = LOCAL_PREVIEW_UID,
                                                        category = catKey,
                                                        allocatedAmount = amt,
                                                        aiRecommendedAmount = amt
                                                    )
                                                }
                                                toast("Applied AI budget allocation.")
                                            },
                                            onRunContingencyPlan = { unexpectedExpense, incomeDrop, reason ->
                                                scope.launch {
                                                    contingencyState = AiTaskState.Loading
                                                    aiService.generateContingencyPlan(
                                                        profile = profile,
                                                        summary = safeToSpend,
                                                        plannedExpenses = expenses.filter { it.planned },
                                                        unexpectedExpenseAmount = unexpectedExpense,
                                                        incomeDropAmount = incomeDrop,
                                                        reason = reason
                                                    ).fold(
                                                        onSuccess = { contingencyState = AiTaskState.Success(it) },
                                                        onFailure = { contingencyState = AiTaskState.Error(it.localizedMessage ?: "Contingency plan failed.") }
                                                    )
                                                }
                                            },
                                            onAddCardVariant = { bank, variant, type ->
                                                cards = cards + UserCardVariant(
                                                    id = "card_${UUID.randomUUID().toString().take(8)}",
                                                    userId = LOCAL_PREVIEW_UID,
                                                    bankName = bank,
                                                    cardVariant = variant,
                                                    cardType = type
                                                )
                                                toast("Added card.")
                                            },
                                            onDeleteCardVariant = { id ->
                                                cards = cards.filterNot { it.id == id }
                                            }
                                        )
                                    }

                                    TroveTab.ADD -> {
                                        AddContentScreen(
                                            state = dashboardState,
                                            analysisState = analysisState,
                                            incomingSharedUrl = sharedUrl,
                                            incomingSharedText = sharedText,
                                            incomingSharedImageUri = sharedImageUri,
                                            incomingSharedFileUri = sharedFileUri,
                                            incomingSharedFileMime = sharedFileMime,
                                            onConsumeSharedIntent = onConsumeSharedPayload,
                                            onAnalyze = { url, text, sourceType, bitmap, file: AttachedBinaryFile? ->
                                                scope.launch {
                                                    analysisState = AiTaskState.Loading
                                                    aiService.analyzeImportedContent(
                                                        sourceType = sourceType,
                                                        sourceUrl = url,
                                                        rawText = text,
                                                        bitmap = bitmap,
                                                        currency = profile.currency,
                                                        customCollections = collections.filter { !it.coreCollection },
                                                        redactSensitive = profile.privacyRedactSensitive,
                                                        attachedFile = file
                                                    ).fold(
                                                        onSuccess = { analysisState = AiTaskState.Success(it) },
                                                        onFailure = { analysisState = AiTaskState.Error(it.localizedMessage ?: "Analysis failed.") }
                                                    )
                                                }
                                            },
                                            onResetAnalysis = { analysisState = AiTaskState.Idle },
                                            onConfirmSave = { item ->
                                                val created = item.copy(id = "item_${UUID.randomUUID().toString().take(8)}", userId = LOCAL_PREVIEW_UID)
                                                savedItems = listOf(created) + savedItems
                                                analysisState = AiTaskState.Idle
                                                targetCollectionId = created.primaryCollectionId
                                                selectedTab = TroveTab.COLLECTIONS
                                                toast("Saved to collection (local test mode).")
                                            }
                                        )
                                    }

                                    TroveTab.COLLECTIONS -> {
                                        CollectionsScreen(
                                            state = dashboardState,
                                            initialCollectionId = targetCollectionId,
                                            initialSelectedItem = targetItem,
                                            categoryActionState = categoryActionState,
                                            retryingItemId = null,
                                            onClearInitialNavigation = {
                                                targetCollectionId = null
                                                targetItem = null
                                            },
                                            onCreateCollection = { name, desc, instr ->
                                                val created = UserCollection(
                                                    id = "col_${UUID.randomUUID().toString().take(8)}",
                                                    userId = LOCAL_PREVIEW_UID,
                                                    name = name,
                                                    categoryKey = CoreCategory.CUSTOM.key,
                                                    description = desc,
                                                    customAiInstructions = instr,
                                                    coreCollection = false
                                                )
                                                collections = collections + created
                                                toast("Created '$name'.")
                                            },
                                            onEditCollection = { id, name, desc, instr ->
                                                collections = collections.map {
                                                    if (it.id == id) it.copy(name = name, description = desc, customAiInstructions = instr) else it
                                                }
                                            },
                                            onMergeCollection = { sourceId, target ->
                                                savedItems = savedItems.map {
                                                    if (it.primaryCollectionId == sourceId) {
                                                        it.copy(primaryCollectionId = target.id, primaryCategory = target.categoryKey)
                                                    } else it
                                                }
                                                collections = collections.filterNot { it.id == sourceId }
                                                toast("Merged into ${target.name}.")
                                            },
                                            onDeleteCollection = { colId ->
                                                collections = collections.filterNot { it.id == colId }
                                            },
                                            onUpdateItem = { itemId, updated ->
                                                savedItems = savedItems.map { if (it.id == itemId) updated.copy(id = itemId) else it }
                                                toast("Updated item.")
                                            },
                                            onRetryItemAnalysis = { item, extraNotes, bitmap ->
                                                scope.launch {
                                                    val combined = listOf(item.rawInputText, extraNotes).filter { it.isNotBlank() }.joinToString("\n")
                                                    aiService.analyzeImportedContent(
                                                        sourceType = item.sourceType,
                                                        sourceUrl = item.sourceUrl,
                                                        rawText = combined,
                                                        bitmap = bitmap,
                                                        currency = profile.currency,
                                                        customCollections = collections.filter { !it.coreCollection },
                                                        redactSensitive = profile.privacyRedactSensitive
                                                    ).fold(
                                                        onSuccess = { draft ->
                                                            savedItems = savedItems.map {
                                                                if (it.id == item.id) {
                                                                    it.copy(
                                                                        title = draft.title.ifBlank { it.title },
                                                                        summary = draft.summary.ifBlank { it.summary },
                                                                        tags = draft.tags.ifEmpty { it.tags },
                                                                        estimatedCost = draft.estimatedCost,
                                                                        analysisStatus = "ANALYZED"
                                                                    )
                                                                } else it
                                                            }
                                                            toast("Re-analyzed '${item.title}'.")
                                                        },
                                                        onFailure = { toast(it.localizedMessage ?: "Retry failed.") }
                                                    )
                                                }
                                            },
                                            onMoveItem = { itemId, target ->
                                                savedItems = savedItems.map {
                                                    if (it.id == itemId) it.copy(primaryCollectionId = target.id, primaryCategory = target.categoryKey) else it
                                                }
                                                toast("Moved item to ${target.name}.")
                                            },
                                            onDeleteItem = { itemId ->
                                                savedItems = savedItems.filterNot { it.id == itemId }
                                                toast("Deleted item.")
                                            },
                                            onRunCategoryAction = { item ->
                                                scope.launch {
                                                    categoryActionState = AiTaskState.Loading
                                                    val customInstr = collections.firstOrNull { it.id == item.primaryCollectionId }?.customAiInstructions.orEmpty()
                                                    aiService.generateCategoryActionPlan(
                                                        item = item,
                                                        safeToSpend = safeToSpend.safeToSpend,
                                                        currency = profile.currency,
                                                        customInstruction = customInstr
                                                    ).fold(
                                                        onSuccess = { categoryActionState = AiTaskState.Success(it) },
                                                        onFailure = { categoryActionState = AiTaskState.Error(it.localizedMessage ?: "Action failed.") }
                                                    )
                                                }
                                            },
                                            onResetCategoryAction = { categoryActionState = AiTaskState.Idle },
                                            onAddPlannedExpense = { exp ->
                                                expenses = listOf(exp.copy(id = "exp_${UUID.randomUUID().toString().take(8)}", userId = LOCAL_PREVIEW_UID)) + expenses
                                                toast("Added planned expense.")
                                            },
                                            onAddCalendarEvent = { evt ->
                                                val created = evt.copy(id = "evt_${UUID.randomUUID().toString().take(8)}", userId = LOCAL_PREVIEW_UID)
                                                calendarEvents = listOf(created) + calendarEvents
                                                toast("Scheduled on calendar.")
                                            },
                                            onPinToTasteClub = { savedItem ->
                                                val spot = FoodSpotRank(
                                                    id = "spot_${UUID.randomUUID().toString().take(8)}",
                                                    userId = LOCAL_PREVIEW_UID,
                                                    restaurantName = savedItem.title.take(100),
                                                    city = savedItem.locationName.substringAfterLast(",").trim().ifBlank { "Bengaluru" },
                                                    cuisine = if (savedItem.primaryCategory == "STREET_FOOD") "Street Food" else "Local",
                                                    visitStatus = FoodVisitStatus.WANT_TO_TRY.key,
                                                    unfilteredNote = savedItem.summary.take(300),
                                                    estimatedCostForTwo = savedItem.estimatedCost
                                                )
                                                foodSpots = listOf(spot) + foodSpots
                                                toast("Pinned '${spot.restaurantName}' to Taste Club!")
                                            }
                                        )
                                    }

                                    TroveTab.PROFILE -> {
                                        ProfileScreen(
                                            state = dashboardState,
                                            userPhotoUrl = null,
                                            themeMode = themeMode,
                                            onChangeThemeMode = onThemeModeChange,
                                            onOpenCalendar = { showFullCalendar = true },
                                            onUpdateProfile = { name, cur, tone, notif, redact ->
                                                profile = profile.copy(
                                                    displayName = name ?: profile.displayName,
                                                    currency = cur ?: profile.currency,
                                                    aiTone = tone ?: profile.aiTone,
                                                    notificationsEnabled = notif ?: profile.notificationsEnabled,
                                                    privacyRedactSensitive = redact ?: profile.privacyRedactSensitive
                                                )
                                                toast("Preferences updated.")
                                            },
                                            onAddCardVariant = { bank, variant, type ->
                                                cards = cards + UserCardVariant(
                                                    id = "card_${UUID.randomUUID().toString().take(8)}",
                                                    userId = LOCAL_PREVIEW_UID,
                                                    bankName = bank,
                                                    cardVariant = variant,
                                                    cardType = type
                                                )
                                            },
                                            onDeleteCardVariant = { id ->
                                                cards = cards.filterNot { it.id == id }
                                            },
                                            onBuildExportJson = { "{\"mode\":\"local_preview\",\"items\":${savedItems.size}}" },
                                            onSignOut = onRequestSignIn,
                                            onDeleteAccountData = {
                                                savedItems = emptyList()
                                                expenses = emptyList()
                                                toast("Cleared local preview data.")
                                            },
                                            subscriptionQuota = subscriptionQuota,
                                            onOpenPlans = { showPlansDialog = true }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (showPlansDialog) {
            TrovePlansDialog(
                quota = subscriptionQuota,
                currency = profile.currency,
                billingState = PlayBillingUiState(
                    isConnecting = false,
                    isConnected = false,
                    isStoreReady = false,
                    statusMessage = "Sign in with Google to activate live Google Play subscriptions."
                ),
                onPurchasePlan = { onRequestSignIn() },
                onRestorePurchases = { onRequestSignIn() },
                onManageSubscriptions = { onRequestSignIn() },
                onSimulateDebugPlan = { tier ->
                    subscriptionQuota = subscriptionQuota.copy(planTier = tier.key)
                    toast("Debug test mode: switched to ${tier.displayName}.")
                },
                onDismiss = { showPlansDialog = false }
            )
        }
    }
}

private fun seedPreviewCollections(): List<UserCollection> = listOf(
    UserCollection(
        id = "core_travel",
        userId = LOCAL_PREVIEW_UID,
        name = CoreCategory.TRAVEL.displayName,
        categoryKey = CoreCategory.TRAVEL.key,
        description = CoreCategory.TRAVEL.defaultDescription,
        coreCollection = true
    ),
    UserCollection(
        id = "core_food",
        userId = LOCAL_PREVIEW_UID,
        name = CoreCategory.FOOD_RECIPES.displayName,
        categoryKey = CoreCategory.FOOD_RECIPES.key,
        description = CoreCategory.FOOD_RECIPES.defaultDescription,
        coreCollection = true
    ),
    UserCollection(
        id = "core_fashion",
        userId = LOCAL_PREVIEW_UID,
        name = CoreCategory.FASHION_SHOPPING.displayName,
        categoryKey = CoreCategory.FASHION_SHOPPING.key,
        description = CoreCategory.FASHION_SHOPPING.defaultDescription,
        coreCollection = true
    ),
    UserCollection(
        id = "core_movies",
        userId = LOCAL_PREVIEW_UID,
        name = CoreCategory.MOVIES.displayName,
        categoryKey = CoreCategory.MOVIES.key,
        description = CoreCategory.MOVIES.defaultDescription,
        coreCollection = true
    ),
    UserCollection(
        id = "core_street_food",
        userId = LOCAL_PREVIEW_UID,
        name = CoreCategory.STREET_FOOD.displayName,
        categoryKey = CoreCategory.STREET_FOOD.key,
        description = CoreCategory.STREET_FOOD.defaultDescription,
        coreCollection = true
    ),
    UserCollection(
        id = "core_wellness",
        userId = LOCAL_PREVIEW_UID,
        name = CoreCategory.WELLNESS.displayName,
        categoryKey = CoreCategory.WELLNESS.key,
        description = CoreCategory.WELLNESS.defaultDescription,
        coreCollection = true
    )
)

private fun seedPreviewItems(): List<SavedContentItem> = listOf(
    SavedContentItem(
        id = "item_travel_1",
        userId = LOCAL_PREVIEW_UID,
        title = "Coorg Coffee Estate Weekend",
        summary = "Boutique misty homestay with estate walk, filter coffee tasting, and waterfalls.",
        sourceType = "INSTAGRAM_REEL",
        analysisStatus = "ANALYZED",
        primaryCollectionId = "core_travel",
        primaryCategory = CoreCategory.TRAVEL.key,
        tags = listOf("weekend", "hills", "coffee"),
        estimatedCost = 11500.0,
        locationName = "Madikeri, Coorg"
    ),
    SavedContentItem(
        id = "item_food_1",
        userId = LOCAL_PREVIEW_UID,
        title = "Brik Oven Sourdough Pizza",
        summary = "Wood-fired Neapolitan sourdough pizza and tiramisu on Church Street.",
        sourceType = "INSTAGRAM_POST",
        analysisStatus = "ANALYZED",
        primaryCollectionId = "core_food",
        primaryCategory = CoreCategory.FOOD_RECIPES.key,
        tags = listOf("pizza", "sourdough", "dining"),
        estimatedCost = 1800.0,
        locationName = "Church Street, Bengaluru"
    ),
    SavedContentItem(
        id = "item_shop_1",
        userId = LOCAL_PREVIEW_UID,
        title = "Linen Summer Overshirt",
        summary = "Breathable olive linen overshirt for coastal trips and weekend dinners.",
        sourceType = "LINK",
        analysisStatus = "ANALYZED",
        primaryCollectionId = "core_fashion",
        primaryCategory = CoreCategory.FASHION_SHOPPING.key,
        tags = listOf("linen", "summer", "wardrobe"),
        estimatedCost = 3400.0,
        merchantName = "Zara"
    ),
    SavedContentItem(
        id = "item_well_1",
        userId = LOCAL_PREVIEW_UID,
        title = "Sunday Sound Bath & Yoga",
        summary = "90-minute restorative yoga and sound healing session in Indiranagar.",
        sourceType = "LINK",
        analysisStatus = "ANALYZED",
        primaryCollectionId = "core_wellness",
        primaryCategory = CoreCategory.WELLNESS.key,
        tags = listOf("yoga", "wellness", "recovery"),
        estimatedCost = 1600.0,
        locationName = "Indiranagar, Bengaluru"
    )
)

private fun seedPreviewExpenses(): List<ExpenseRecord> {
    val now = System.currentTimeMillis()
    return listOf(
        ExpenseRecord(
            id = "exp_1",
            userId = LOCAL_PREVIEW_UID,
            title = "Coorg Stay Deposit",
            category = ExpenseCategory.TRAVEL.key,
            originalAmount = 6500.0,
            discountAmount = 500.0,
            finalAmount = 6000.0,
            appliedCardLabel = "HDFC Bank Millennia",
            planned = false,
            merchantName = "MakeMyTrip",
            expenseDateMillis = now - 2 * 86_400_000L
        ),
        ExpenseRecord(
            id = "exp_2",
            userId = LOCAL_PREVIEW_UID,
            title = "Araku Coffee & Brunch",
            category = ExpenseCategory.FOOD.key,
            originalAmount = 2200.0,
            finalAmount = 2200.0,
            planned = false,
            merchantName = "Araku Coffee",
            expenseDateMillis = now - 86_400_000L
        ),
        ExpenseRecord(
            id = "exp_3",
            userId = LOCAL_PREVIEW_UID,
            title = "Running Shoes",
            category = ExpenseCategory.SHOPPING.key,
            originalAmount = 4800.0,
            finalAmount = 4800.0,
            planned = false,
            merchantName = "Nike",
            expenseDateMillis = now - 3 * 86_400_000L
        ),
        ExpenseRecord(
            id = "exp_4",
            userId = LOCAL_PREVIEW_UID,
            title = "Pilates & Recovery Pass",
            category = ExpenseCategory.WELLNESS.key,
            originalAmount = 2800.0,
            finalAmount = 2800.0,
            planned = false,
            merchantName = "Cult Studio",
            expenseDateMillis = now - 4 * 86_400_000L
        ),
        ExpenseRecord(
            id = "exp_5",
            userId = LOCAL_PREVIEW_UID,
            title = "VV Puram Chaat Crawl",
            category = ExpenseCategory.STREET_FOOD.key,
            originalAmount = 650.0,
            finalAmount = 650.0,
            planned = false,
            merchantName = "VV Puram Food Street",
            expenseDateMillis = now - 5 * 86_400_000L
        )
    )
}

private fun seedPreviewBudgets(): List<CategoryBudget> = listOf(
    CategoryBudget(id = "bud_travel", userId = LOCAL_PREVIEW_UID, category = ExpenseCategory.TRAVEL.key, allocatedAmount = 12000.0),
    CategoryBudget(id = "bud_food", userId = LOCAL_PREVIEW_UID, category = ExpenseCategory.FOOD.key, allocatedAmount = 8000.0),
    CategoryBudget(id = "bud_shopping", userId = LOCAL_PREVIEW_UID, category = ExpenseCategory.SHOPPING.key, allocatedAmount = 9000.0),
    CategoryBudget(id = "bud_wellness", userId = LOCAL_PREVIEW_UID, category = ExpenseCategory.WELLNESS.key, allocatedAmount = 5000.0)
)

private fun seedPreviewGoals(): List<SavingsGoal> = listOf(
    SavingsGoal(
        id = "goal_1",
        userId = LOCAL_PREVIEW_UID,
        title = "Japan Autumn Trip",
        targetAmount = 150000.0,
        savedAmount = 52000.0,
        targetDateLabel = "Oct 2027"
    )
)

private fun seedPreviewCalendarEvents(): List<LifeCalendarEvent> = listOf(
    LifeCalendarEvent(
        id = "evt_1",
        userId = LOCAL_PREVIEW_UID,
        title = "Sunday Sound Bath & Yoga",
        category = CoreCategory.WELLNESS.key,
        dateIso = "2026-12-20",
        timeSlot = "09:30 AM",
        locationName = "Indiranagar, Bengaluru",
        estimatedCost = 1600.0
    )
)

private fun seedPreviewRecurringBills(): List<RecurringBill> = listOf(
    RecurringBill(
        id = "bill_1",
        userId = LOCAL_PREVIEW_UID,
        title = "Cult.fit Wellness Membership",
        category = ExpenseCategory.WELLNESS.key,
        amount = 1999.0,
        dueDayOfMonth = 5,
        merchantName = "Cult.fit"
    ),
    RecurringBill(
        id = "bill_2",
        userId = LOCAL_PREVIEW_UID,
        title = "Spotify Duo",
        category = ExpenseCategory.ENTERTAINMENT.key,
        amount = 149.0,
        dueDayOfMonth = 12,
        merchantName = "Spotify"
    )
)

private fun seedPreviewFoodSpots(): List<FoodSpotRank> = listOf(
    FoodSpotRank(
        id = "spot_1",
        userId = LOCAL_PREVIEW_UID,
        restaurantName = "Third Wave Coffee Roasters",
        city = "Bengaluru",
        neighborhood = "Indiranagar",
        cuisine = "Cafe",
        visitStatus = FoodVisitStatus.BEEN.key,
        sentimentTier = TasteSentimentTier.LOVED.key,
        rankScore = 8.9,
        comparisonsCount = 3,
        signatureDishes = listOf("Sea Salt Mocha", "Almond Croissant"),
        unfilteredNote = "Great pour-overs and quiet morning corners.",
        estimatedCostForTwo = 900.0,
        latitude = 12.9784,
        longitude = 77.6408
    ),
    FoodSpotRank(
        id = "spot_2",
        userId = LOCAL_PREVIEW_UID,
        restaurantName = "CTR Shri Sagar",
        city = "Bengaluru",
        neighborhood = "Malleshwaram",
        cuisine = "South Indian",
        visitStatus = FoodVisitStatus.BEEN.key,
        sentimentTier = TasteSentimentTier.LOVED.key,
        rankScore = 9.4,
        comparisonsCount = 5,
        signatureDishes = listOf("Benne Masala Dosa", "Filter Coffee"),
        unfilteredNote = "Unbeatable crisp golden benne dosa.",
        estimatedCostForTwo = 350.0,
        latitude = 12.9982,
        longitude = 77.5695
    )
)

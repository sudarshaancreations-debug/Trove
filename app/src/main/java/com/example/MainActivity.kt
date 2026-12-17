package com.example

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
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
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.core.NetworkStatusMonitor
import com.example.core.TroveNotificationHelper
import com.example.core.TrovePreferences
import com.example.data.domain.FinancialEngine
import com.example.data.firebase.configureAppCheck
import com.example.data.firebase.signOutUser
import com.example.data.model.FoodSpotRank
import com.example.data.model.FoodVisitStatus
import com.example.data.model.SavedContentItem
import com.example.data.model.TasteSentimentTier
import com.example.data.repository.GeminiAiService
import com.example.data.repository.SubscriptionRepository
import com.example.data.repository.TasteRepository
import com.example.data.repository.TroveRepository
import com.example.ui.components.TroveBottomBar
import com.example.ui.components.TroveNavigationRail
import com.example.ui.components.TroveTab
import com.example.ui.preview.LocalPreviewShell
import com.example.ui.screens.AddContentScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CollectionsScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LifeCalendarScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.SpendingScreen
import com.example.ui.screens.TrovePlansDialog
import com.example.ui.screens.auth.RegistrationProfileDraft
import com.example.ui.screens.taste.TasteClubScreen
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.LocalTroveColors
import com.example.ui.theme.TroveTheme
import com.example.ui.viewmodel.TasteClubViewModel
import com.example.ui.viewmodel.TroveViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

private data class SharedIncomingPayload(
    val url: String? = null,
    val text: String? = null,
    val imageUri: Uri? = null,
    val fileUri: Uri? = null,
    val fileMime: String? = null
)

class MainActivity : ComponentActivity() {

    private var sharedPayloadState = mutableStateOf<SharedIncomingPayload?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1 (MANDATORY): Configure Firebase App Check with launch intent BEFORE setContent or ViewModels
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        parseShareIntent(intent)?.let { sharedPayloadState.value = it }

        setContent {
            var themeMode by remember { mutableStateOf(TrovePreferences.getThemeMode(this)) }
            TroveTheme(themeMode = themeMode) {
                TroveRootApp(
                    themeMode = themeMode,
                    onThemeModeChange = { nextMode ->
                        themeMode = nextMode
                        TrovePreferences.setThemeMode(this, nextMode)
                    },
                    sharedPayload = sharedPayloadState.value,
                    onConsumeSharedPayload = { sharedPayloadState.value = null }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        parseShareIntent(intent)?.let { sharedPayloadState.value = it }
    }

    private fun parseShareIntent(intent: Intent?): SharedIncomingPayload? {
        if (intent?.action != Intent.ACTION_SEND) return null
        val type = intent.type ?: return null
        return when {
            type.startsWith("text/") -> {
                val raw = intent.getStringExtra(Intent.EXTRA_TEXT).orEmpty().trim()
                if (raw.isBlank()) return null
                val urlRegex = Regex("https?://\\S+")
                val foundUrl = urlRegex.find(raw)?.value
                val remainingText = if (foundUrl != null) raw.replace(foundUrl, "").trim() else raw
                SharedIncomingPayload(
                    url = foundUrl,
                    text = remainingText.ifBlank { null }
                )
            }

            type.startsWith("image/") -> {
                val uri = extractStreamUri(intent)
                if (uri != null) SharedIncomingPayload(imageUri = uri) else null
            }

            type.startsWith("video/") || type.startsWith("audio/") || type == "application/pdf" -> {
                val uri = extractStreamUri(intent)
                if (uri != null) SharedIncomingPayload(fileUri = uri, fileMime = type) else null
            }

            else -> null
        }
    }

    private fun extractStreamUri(intent: Intent): Uri? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableExtra(Intent.EXTRA_STREAM)
        }
    }
}

@Composable
private fun TroveRootApp(
    themeMode: AppThemeMode,
    onThemeModeChange: (AppThemeMode) -> Unit,
    sharedPayload: SharedIncomingPayload?,
    onConsumeSharedPayload: () -> Unit
) {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var pendingRegistrationDraft by remember { mutableStateOf<RegistrationProfileDraft?>(null) }
    var useLocalDebugPreview by remember { mutableStateOf(BuildConfig.DEBUG) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
            if (auth.currentUser == null) {
                pendingRegistrationDraft = null
            } else {
                useLocalDebugPreview = false
            }
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    when {
        user != null -> {
            val uid = user.uid
            // Key composition & ViewModel strictly by authenticated UID so account switches reset cleanly
            key(uid) {
                TroveAuthenticatedShell(
                    currentUserId = uid,
                    displayName = pendingRegistrationDraft?.displayName
                        ?: user.displayName.orEmpty().ifBlank { "Explorer" },
                    email = user.email.orEmpty(),
                    photoUrl = user.photoUrl?.toString(),
                    registrationDraft = pendingRegistrationDraft,
                    themeMode = themeMode,
                    onThemeModeChange = onThemeModeChange,
                    sharedPayload = sharedPayload,
                    onConsumeSharedPayload = onConsumeSharedPayload
                )
            }
        }

        BuildConfig.DEBUG && useLocalDebugPreview -> {
            LocalPreviewShell(
                themeMode = themeMode,
                onThemeModeChange = onThemeModeChange,
                sharedUrl = sharedPayload?.url,
                sharedText = sharedPayload?.text,
                sharedImageUri = sharedPayload?.imageUri,
                sharedFileUri = sharedPayload?.fileUri,
                sharedFileMime = sharedPayload?.fileMime,
                onConsumeSharedPayload = onConsumeSharedPayload,
                onRequestSignIn = { useLocalDebugPreview = false }
            )
        }

        else -> {
            AuthScreen(
                onPendingRegistrationDraftChange = { draft ->
                    pendingRegistrationDraft = draft
                },
                onAuthSuccess = {
                    currentUser = Firebase.auth.currentUser
                },
                onContinueLocalPreview = if (BuildConfig.DEBUG) {
                    { useLocalDebugPreview = true }
                } else {
                    null
                }
            )
        }
    }
}

@Composable
private fun TroveAuthenticatedShell(
    currentUserId: String,
    displayName: String,
    email: String,
    photoUrl: String?,
    registrationDraft: RegistrationProfileDraft?,
    themeMode: AppThemeMode,
    onThemeModeChange: (AppThemeMode) -> Unit,
    sharedPayload: SharedIncomingPayload?,
    onConsumeSharedPayload: () -> Unit
) {
    val context = LocalContext.current
    val tc = LocalTroveColors.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: TroveViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                TroveViewModel(
                    repository = TroveRepository(db),
                    subscriptionRepository = SubscriptionRepository(db),
                    aiService = GeminiAiService(),
                    appContext = app.applicationContext,
                    currentUserId = currentUserId,
                    initialDisplayName = displayName,
                    initialEmail = email,
                    registrationDraft = registrationDraft
                )
            }
        }
    )

    val tasteViewModel: TasteClubViewModel = viewModel(
        key = "taste_$currentUserId",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                TasteClubViewModel(
                    tasteRepository = TasteRepository(db),
                    subscriptionRepository = SubscriptionRepository(db),
                    aiService = GeminiAiService(),
                    appContext = app.applicationContext,
                    currentUserId = currentUserId
                )
            }
        }
    )

    val dashboardState by viewModel.dashboardState.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()
    val subscriptionQuota by viewModel.subscriptionQuota.collectAsStateWithLifecycle()
    val billingState by viewModel.billingState.collectAsStateWithLifecycle()
    val vmQuotaBanner by viewModel.quotaLimitBanner.collectAsStateWithLifecycle()
    val lifecycleOwner = LocalLifecycleOwner.current
    val hostActivity = remember(context) { context.findActivity() }

    DisposableEffect(lifecycleOwner, viewModel) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshPlayBillingOnResume()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val analysisState by viewModel.analysisState.collectAsStateWithLifecycle()
    val allocationState by viewModel.allocationState.collectAsStateWithLifecycle()
    val contingencyState by viewModel.contingencyState.collectAsStateWithLifecycle()
    val searchState by viewModel.searchState.collectAsStateWithLifecycle()
    val recommendationsState by viewModel.recommendationsState.collectAsStateWithLifecycle()
    val categoryActionState by viewModel.categoryActionState.collectAsStateWithLifecycle()
    val planBuilderState by viewModel.planBuilderState.collectAsStateWithLifecycle()
    val receiptScanState by viewModel.receiptScanState.collectAsStateWithLifecycle()
    val groundedResearchState by viewModel.groundedResearchState.collectAsStateWithLifecycle()
    val retryingItemId by viewModel.retryingItemId.collectAsStateWithLifecycle()
    val isOnline by remember(context) { NetworkStatusMonitor.observeIsOnline(context) }
        .collectAsStateWithLifecycle(initialValue = true)

    val tasteState by tasteViewModel.uiState.collectAsStateWithLifecycle()
    val tasteSnackbar by tasteViewModel.snackbarMessage.collectAsStateWithLifecycle()
    val tasteQuotaBanner by tasteViewModel.quotaLimitBanner.collectAsStateWithLifecycle()
    val palateAiState by tasteViewModel.palateAiState.collectAsStateWithLifecycle()
    val foodImportAiState by tasteViewModel.foodImportAiState.collectAsStateWithLifecycle()

    var selectedTab by remember { mutableStateOf(TroveTab.HOME) }
    var targetCollectionId by remember { mutableStateOf<String?>(null) }
    var targetItem by remember { mutableStateOf<SavedContentItem?>(null) }
    var showFullCalendar by remember { mutableStateOf(false) }
    var showTasteClub by remember { mutableStateOf(false) }
    var showPlansDialog by remember { mutableStateOf(false) }

    val activeQuotaBanner = vmQuotaBanner ?: tasteQuotaBanner

    val snackbarHostState = remember { SnackbarHostState() }

    val onSelectNavTab: (TroveTab) -> Unit = { tab ->
        showFullCalendar = false
        showTasteClub = false
        selectedTab = tab
        if (tab != TroveTab.COLLECTIONS) {
            targetCollectionId = null
            targetItem = null
        }
    }

    // Switch immediately to Add tab if user shared a reel/link/screenshot/video/PDF from another app
    LaunchedEffect(sharedPayload) {
        if (sharedPayload != null) {
            showFullCalendar = false
            showTasteClub = false
            selectedTab = TroveTab.ADD
        }
    }

    LaunchedEffect(snackbarMessage) {
        val msg = snackbarMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSnackbar()
        }
    }

    LaunchedEffect(tasteSnackbar) {
        val msg = tasteSnackbar
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            tasteViewModel.clearSnackbar()
        }
    }

    LaunchedEffect(dashboardState.errorMessage) {
        val err = dashboardState.errorMessage
        if (!err.isNullOrBlank()) {
            snackbarHostState.showSnackbar(err)
            viewModel.clearStreamError()
        }
    }

    LaunchedEffect(tasteState.errorMessage) {
        val err = tasteState.errorMessage
        if (!err.isNullOrBlank()) {
            snackbarHostState.showSnackbar(err)
            tasteViewModel.clearStreamError()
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
                    TroveBottomBar(
                        selectedTab = selectedTab,
                        onSelectTab = onSelectNavTab
                    )
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavRail) {
                    TroveNavigationRail(
                        selectedTab = selectedTab,
                        onSelectTab = onSelectNavTab
                    )
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize()
                ) {
                    AnimatedVisibility(visible = !isOnline) {
                        Surface(
                            color = tc.warningSoft,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("offline_mode_banner")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.CloudOff,
                                    contentDescription = "Offline mode",
                                    tint = tc.warning,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "Offline mode · Changes sync automatically when reconnected",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = tc.warning,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .widthIn(max = 860.dp)
                            .weight(1f)
                            .fillMaxWidth()
                    ) {
                        if (dashboardState.isLoading) {
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AutoAwesome,
                                    contentDescription = null,
                                    tint = tc.accentPrimary,
                                    modifier = Modifier.size(36.dp)
                                )
                                Spacer(Modifier.height(14.dp))
                                CircularProgressIndicator(
                                    color = tc.accentPrimary,
                                    strokeWidth = 3.dp,
                                    modifier = Modifier.size(30.dp)
                                )
                                Spacer(Modifier.height(12.dp))
                                Text(
                                    text = "Syncing your Saveyo workspace...",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = tc.inkPrimary,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        } else {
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
                                label = "trove_screen_transition"
                            ) { routeKey ->
                                if (routeKey == "CALENDAR") {
                                    LifeCalendarScreen(
                                        state = dashboardState,
                                        planBuilderState = planBuilderState,
                                        onBack = { showFullCalendar = false },
                                        onGeneratePlan = viewModel::generateActionablePlan,
                                        onClearGeneratedPlan = viewModel::clearPlanBuilderState,
                                        onAddEvent = { evt ->
                                            viewModel.addCalendarEvent(evt)
                                            if (dashboardState.profile.notificationsEnabled) {
                                                TroveNotificationHelper.scheduleCalendarReminder(
                                                    context = context,
                                                    event = evt,
                                                    currency = dashboardState.profile.currency
                                                )
                                                TroveNotificationHelper.postNotification(
                                                    context = context,
                                                    notificationId = (evt.title + evt.dateIso).hashCode(),
                                                    title = "Scheduled: ${evt.title}",
                                                    body = "${evt.dateIso} ${evt.timeSlot}${if (evt.locationName.isNotBlank()) " · ${evt.locationName}" else ""}"
                                                )
                                            }
                                        },
                                        onAddPlannedExpense = viewModel::addExpense,
                                        onToggleCompleted = viewModel::toggleCalendarEventCompleted,
                                        onDeleteEvent = viewModel::deleteCalendarEvent
                                    )
                                } else if (routeKey == "TASTE_CLUB") {
                                    TasteClubScreen(
                                        state = tasteState,
                                        currentUserId = currentUserId,
                                        authorDisplayName = dashboardState.profile.displayName.ifBlank { displayName },
                                        safeToSpend = dashboardState.safeToSpend.safeToSpend,
                                        currency = dashboardState.profile.currency,
                                        palateAiState = palateAiState,
                                        onBack = { showTasteClub = false },
                                        onSaveFoodSpot = tasteViewModel::saveFoodSpot,
                                        onRecordHeadToHeadWin = tasteViewModel::recordHeadToHeadWin,
                                        onDeleteFoodSpot = tasteViewModel::deleteFoodSpot,
                                        onCreateFoodList = tasteViewModel::createFoodList,
                                        onToggleSpotInList = tasteViewModel::toggleSpotInList,
                                        onDeleteFoodList = tasteViewModel::deleteFoodList,
                                        onToggleClink = tasteViewModel::toggleClink,
                                        onToggleFollowAuthor = tasteViewModel::toggleFollowAuthor,
                                        onBookmarkFeedPost = tasteViewModel::bookmarkFeedPostToWantToTry,
                                        onBookmarkLeaderboardEntry = tasteViewModel::bookmarkLeaderboardEntry,
                                        onObservePostComments = tasteViewModel::observeCommentsForPost,
                                        onAddComment = tasteViewModel::addComment,
                                        onDeleteComment = tasteViewModel::deleteComment,
                                        onDeleteOwnCommunityPost = tasteViewModel::deleteOwnCommunityPost,
                                        onGeneratePalateMatches = {
                                            tasteViewModel.generateAiPalateMatches(
                                                safeToSpend = dashboardState.safeToSpend.safeToSpend,
                                                currency = dashboardState.profile.currency
                                            )
                                        },
                                        onGeneratePalateMatchesWithDiet = { diet ->
                                            tasteViewModel.generateAiPalateMatches(
                                                safeToSpend = dashboardState.safeToSpend.safeToSpend,
                                                currency = dashboardState.profile.currency,
                                                dietaryPreference = diet
                                            )
                                        },
                                        onLogDiningExpense = viewModel::addExpense,
                                        onRepositionSpot = tasteViewModel::repositionFoodSpot,
                                        foodImportAiState = foodImportAiState,
                                        onParseImportedFoodSpots = { rawText, platform, city, bmp ->
                                            tasteViewModel.parseImportedFoodSpots(
                                                rawInput = rawText,
                                                sourcePlatform = platform,
                                                defaultCity = city,
                                                currency = dashboardState.profile.currency,
                                                bitmap = bmp
                                            )
                                        },
                                        onSaveImportedDrafts = tasteViewModel::saveImportedDrafts,
                                        onClearFoodImportState = tasteViewModel::clearFoodImportState,
                                        groundedResearchState = groundedResearchState,
                                        onRunGroundedResearch = { q, mode, lat, lng ->
                                            viewModel.runGroundedResearch(
                                                query = q,
                                                mode = mode,
                                                rankedSpots = tasteState.beenSpots,
                                                userLatitude = lat,
                                                userLongitude = lng
                                            )
                                        },
                                        onClearGroundedResearch = viewModel::clearGroundedResearch
                                    )
                                } else {
                                    when (TroveTab.valueOf(routeKey)) {
                                        TroveTab.HOME -> {
                                            HomeScreen(
                                                state = dashboardState,
                                                searchState = searchState,
                                                recommendationsState = recommendationsState,
                                                groundedResearchState = groundedResearchState,
                                                onSearchSubmit = viewModel::runSmartSearch,
                                                onClearSearch = viewModel::clearSearchState,
                                                onRunGroundedResearch = { q, mode, lat, lng ->
                                                    viewModel.runGroundedResearch(
                                                        query = q,
                                                        mode = mode,
                                                        rankedSpots = tasteState.beenSpots,
                                                        userLatitude = lat,
                                                        userLongitude = lng
                                                    )
                                                },
                                                onClearGroundedResearch = viewModel::clearGroundedResearch,
                                                onRefreshRecommendations = viewModel::refreshLifestyleRecommendations,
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
                                                    viewModel.addExpense(exp)
                                                    if (!exp.planned && dashboardState.profile.notificationsEnabled) {
                                                        val limit = dashboardState.profile.monthlyBudgetLimit
                                                        val projectedActual = dashboardState.safeToSpend.totalActualSpent + exp.finalAmount
                                                        if (limit > 0.0 && projectedActual >= limit * 0.85) {
                                                            val pct = ((projectedActual / limit) * 100).toInt()
                                                            TroveNotificationHelper.postNotification(
                                                                context = context,
                                                                notificationId = 2001,
                                                                title = if (pct >= 100) "Monthly Budget Cap Reached ($pct%)" else "Budget Alert: $pct% Used",
                                                                body = "Actual spending is now ${FinancialEngine.formatCurrency(projectedActual, dashboardState.profile.currency)} against your ${FinancialEngine.formatCurrency(limit, dashboardState.profile.currency)} monthly limit."
                                                            )
                                                        }
                                                    }
                                                },
                                                onUpdateExpense = viewModel::updateExpense,
                                                onConfirmPlannedAsActual = viewModel::confirmPlannedExpenseAsActual,
                                                onDeleteExpense = viewModel::deleteExpense,
                                                onScanReceiptBitmap = viewModel::scanReceiptPhoto,
                                                onClearReceiptScan = viewModel::clearReceiptScanState,
                                                onAddRecurringBill = { bill ->
                                                    viewModel.addRecurringBill(bill)
                                                    if (dashboardState.profile.notificationsEnabled) {
                                                        TroveNotificationHelper.scheduleRecurringBillReminder(
                                                            context = context,
                                                            bill = bill,
                                                            currency = dashboardState.profile.currency
                                                        )
                                                    }
                                                },
                                                onToggleRecurringBillActive = viewModel::toggleRecurringBillActive,
                                                onLogRecurringBillForMonth = viewModel::logRecurringBillForMonth,
                                                onDeleteRecurringBill = viewModel::deleteRecurringBill,
                                                onUpdateFinancialBaseline = { inc, ess, sav, cont, bud ->
                                                    viewModel.updateProfileSettings(
                                                        monthlyIncome = inc,
                                                        essentialExpensesMonthly = ess,
                                                        reservedSavingsMonthly = sav,
                                                        contingencyReserve = cont,
                                                        monthlyBudgetLimit = bud
                                                    )
                                                },
                                                onSaveCategoryBudget = viewModel::saveCategoryBudget,
                                                onAddSavingsGoal = viewModel::addSavingsGoal,
                                                onContributeGoal = viewModel::addContributionToGoal,
                                                onDeleteGoal = viewModel::deleteSavingsGoal,
                                                onRunSmartAllocation = viewModel::runSmartAllocation,
                                                onApplySmartAllocation = viewModel::applySmartAllocation,
                                                onRunContingencyPlan = viewModel::runContingencyPlanner,
                                                onAddCardVariant = viewModel::addCardVariant,
                                                onDeleteCardVariant = viewModel::deleteCardVariant
                                            )
                                        }

                                        TroveTab.ADD -> {
                                            AddContentScreen(
                                                state = dashboardState,
                                                analysisState = analysisState,
                                                incomingSharedUrl = sharedPayload?.url,
                                                incomingSharedText = sharedPayload?.text,
                                                incomingSharedImageUri = sharedPayload?.imageUri,
                                                incomingSharedFileUri = sharedPayload?.fileUri,
                                                incomingSharedFileMime = sharedPayload?.fileMime,
                                                onConsumeSharedIntent = onConsumeSharedPayload,
                                                onAnalyze = viewModel::analyzeContent,
                                                onResetAnalysis = viewModel::resetAnalysisState,
                                                onConfirmSave = { savedItem ->
                                                    viewModel.confirmAndSaveItem(savedItem) {
                                                        targetCollectionId = savedItem.primaryCollectionId
                                                        selectedTab = TroveTab.COLLECTIONS
                                                    }
                                                }
                                            )
                                        }

                                        TroveTab.COLLECTIONS -> {
                                            CollectionsScreen(
                                                state = dashboardState,
                                                initialCollectionId = targetCollectionId,
                                                initialSelectedItem = targetItem,
                                                categoryActionState = categoryActionState,
                                                retryingItemId = retryingItemId,
                                                onClearInitialNavigation = {
                                                    targetCollectionId = null
                                                    targetItem = null
                                                },
                                                onCreateCollection = viewModel::createCustomCollection,
                                                onEditCollection = viewModel::renameOrEditCollection,
                                                onMergeCollection = viewModel::mergeCollectionInto,
                                                onDeleteCollection = viewModel::deleteCollection,
                                                onUpdateItem = viewModel::updateSavedItem,
                                                onRetryItemAnalysis = viewModel::retrySavedItemAnalysis,
                                                onMoveItem = viewModel::moveSavedItem,
                                                onDeleteItem = viewModel::deleteSavedItem,
                                                onRunCategoryAction = viewModel::runCategoryActionOnItem,
                                                onResetCategoryAction = viewModel::resetCategoryActionState,
                                                onAddPlannedExpense = viewModel::addExpense,
                                                onAddCalendarEvent = { evt ->
                                                    viewModel.addCalendarEvent(evt)
                                                    if (dashboardState.profile.notificationsEnabled) {
                                                        TroveNotificationHelper.scheduleCalendarReminder(
                                                            context = context,
                                                            event = evt,
                                                            currency = dashboardState.profile.currency
                                                        )
                                                        TroveNotificationHelper.postNotification(
                                                            context = context,
                                                            notificationId = (evt.title + evt.dateIso).hashCode(),
                                                            title = "Scheduled: ${evt.title}",
                                                            body = "${evt.dateIso} ${evt.timeSlot}${if (evt.locationName.isNotBlank()) " · ${evt.locationName}" else ""}"
                                                        )
                                                    }
                                                },
                                                onPinToTasteClub = { savedItem ->
                                                    val locParts = savedItem.locationName
                                                        .split(",")
                                                        .map { it.trim() }
                                                        .filter { it.isNotBlank() }
                                                    val city = locParts.lastOrNull()?.take(60) ?: "Bengaluru"
                                                    val neighborhood = if (locParts.size > 1) locParts.first().take(80) else ""
                                                    val dishes = savedItem.entities
                                                        .filter { it.entityType in listOf("FOOD_ITEM", "RECIPE") }
                                                        .map { it.name }
                                                        .ifEmpty { savedItem.tags.take(3) }
                                                    val spot = FoodSpotRank(
                                                        restaurantName = savedItem.title.take(100),
                                                        city = city,
                                                        neighborhood = neighborhood,
                                                        cuisine = if (savedItem.primaryCategory == "STREET_FOOD") "Street Food" else "Local",
                                                        visitStatus = FoodVisitStatus.WANT_TO_TRY.key,
                                                        sentimentTier = TasteSentimentTier.LOVED.key,
                                                        rankScore = 0.0,
                                                        signatureDishes = dishes,
                                                        unfilteredNote = savedItem.summary.take(380),
                                                        estimatedCostForTwo = savedItem.estimatedCost.coerceIn(0.0, 10000000.0)
                                                    )
                                                    tasteViewModel.saveFoodSpot(
                                                        spot = spot,
                                                        authorDisplayName = dashboardState.profile.displayName.ifBlank { displayName },
                                                        alsoPublishToFeed = false
                                                    )
                                                }
                                            )
                                        }

                                        TroveTab.PROFILE -> {
                                            ProfileScreen(
                                                state = dashboardState,
                                                userPhotoUrl = photoUrl,
                                                themeMode = themeMode,
                                                onChangeThemeMode = onThemeModeChange,
                                                onOpenCalendar = { showFullCalendar = true },
                                                onUpdateProfile = { name, cur, tone, notif, redact ->
                                                    viewModel.updateProfileSettings(
                                                        displayName = name,
                                                        currency = cur,
                                                        aiTone = tone,
                                                        notificationsEnabled = notif,
                                                        privacyRedactSensitive = redact
                                                    )
                                                },
                                                onAddCardVariant = viewModel::addCardVariant,
                                                onDeleteCardVariant = viewModel::deleteCardVariant,
                                                onBuildExportJson = viewModel::buildExportPayload,
                                                onSignOut = {
                                                    signOutUser(credentialManager, scope)
                                                },
                                                onDeleteAccountData = {
                                                    viewModel.deleteAccountData {
                                                        signOutUser(credentialManager, scope)
                                                    }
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
        }

        if (showPlansDialog || !activeQuotaBanner.isNullOrBlank()) {
            TrovePlansDialog(
                quota = subscriptionQuota,
                currency = dashboardState.profile.currency,
                billingState = billingState,
                limitReasonBanner = activeQuotaBanner,
                onPurchasePlan = { tier ->
                    val activity = hostActivity
                    if (activity != null) {
                        viewModel.purchasePlan(activity, tier)
                        tasteViewModel.clearQuotaLimitBanner()
                    }
                },
                onRestorePurchases = {
                    viewModel.restorePlayPurchases()
                },
                onManageSubscriptions = {
                    viewModel.openManagePlaySubscriptions(context)
                },
                onSimulateDebugPlan = if (BuildConfig.DEBUG) {
                    { tier ->
                        viewModel.simulatePlanTierInDebug(tier)
                        tasteViewModel.clearQuotaLimitBanner()
                    }
                } else {
                    null
                },
                onDismiss = {
                    showPlansDialog = false
                    viewModel.clearQuotaLimitBanner()
                    viewModel.clearBillingStatusMessage()
                    tasteViewModel.clearQuotaLimitBanner()
                }
            )
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

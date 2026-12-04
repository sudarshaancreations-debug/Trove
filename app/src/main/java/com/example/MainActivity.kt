package com.example

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.core.TroveNotificationHelper
import com.example.core.TrovePreferences
import com.example.data.domain.FinancialEngine
import com.example.data.firebase.configureAppCheck
import com.example.data.firebase.signOutUser
import com.example.data.model.SavedContentItem
import com.example.data.repository.GeminiAiService
import com.example.data.repository.TroveRepository
import com.example.ui.components.TroveBottomBar
import com.example.ui.components.TroveNavigationRail
import com.example.ui.components.TroveTab
import com.example.ui.screens.AddContentScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CollectionsScreen
import com.example.ui.screens.DemoModeScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LifeCalendarScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.SpendingScreen
import com.example.ui.screens.auth.RegistrationProfileDraft
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.LocalTroveColors
import com.example.ui.theme.TroveTheme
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
    val firebaseConfigured = remember { runCatching { Firebase.auth }.isSuccess }
    var currentUser by remember {
        mutableStateOf(
            if (firebaseConfigured) runCatching { Firebase.auth.currentUser }.getOrNull() else null
        )
    }
    var pendingRegistrationDraft by remember { mutableStateOf<RegistrationProfileDraft?>(null) }

    DisposableEffect(firebaseConfigured) {
        if (!firebaseConfigured) return@DisposableEffect onDispose { }
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
            if (auth.currentUser == null) {
                pendingRegistrationDraft = null
            }
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (!firebaseConfigured) {
        DemoModeScreen()
    } else if (user == null) {
        AuthScreen(
            onPendingRegistrationDraftChange = { draft ->
                pendingRegistrationDraft = draft
            },
            onAuthSuccess = {
                currentUser = runCatching { Firebase.auth.currentUser }.getOrNull()
            }
        )
    } else {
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
                    aiService = GeminiAiService(),
                    currentUserId = currentUserId,
                    initialDisplayName = displayName,
                    initialEmail = email,
                    registrationDraft = registrationDraft
                )
            }
        }
    )

    val dashboardState by viewModel.dashboardState.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()
    val analysisState by viewModel.analysisState.collectAsStateWithLifecycle()
    val allocationState by viewModel.allocationState.collectAsStateWithLifecycle()
    val contingencyState by viewModel.contingencyState.collectAsStateWithLifecycle()
    val searchState by viewModel.searchState.collectAsStateWithLifecycle()
    val recommendationsState by viewModel.recommendationsState.collectAsStateWithLifecycle()
    val categoryActionState by viewModel.categoryActionState.collectAsStateWithLifecycle()
    val planBuilderState by viewModel.planBuilderState.collectAsStateWithLifecycle()
    val retryingItemId by viewModel.retryingItemId.collectAsStateWithLifecycle()

    var selectedTab by remember { mutableStateOf(TroveTab.HOME) }
    var targetCollectionId by remember { mutableStateOf<String?>(null) }
    var targetItem by remember { mutableStateOf<SavedContentItem?>(null) }
    var showFullCalendar by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }

    val onSelectNavTab: (TroveTab) -> Unit = { tab ->
        showFullCalendar = false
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

    LaunchedEffect(dashboardState.errorMessage) {
        val err = dashboardState.errorMessage
        if (!err.isNullOrBlank()) {
            snackbarHostState.showSnackbar(err)
            viewModel.clearStreamError()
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

                Box(
                    contentAlignment = Alignment.TopCenter,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize()
                ) {
                    Box(
                        modifier = Modifier
                            .widthIn(max = 860.dp)
                            .fillMaxSize()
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
                                    text = "Syncing your Trove workspace...",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = tc.inkPrimary,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        } else {
                            val activeRouteKey = if (showFullCalendar) "CALENDAR" else selectedTab.name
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
                                } else {
                                    when (TroveTab.valueOf(routeKey)) {
                                        TroveTab.HOME -> {
                                            HomeScreen(
                                                state = dashboardState,
                                                searchState = searchState,
                                                recommendationsState = recommendationsState,
                                                onSearchSubmit = viewModel::runSmartSearch,
                                                onClearSearch = viewModel::clearSearchState,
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
                                                onOpenCalendar = { showFullCalendar = true }
                                            )
                                        }

                                        TroveTab.SPENDING -> {
                                            SpendingScreen(
                                                state = dashboardState,
                                                allocationState = allocationState,
                                                contingencyState = contingencyState,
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
                                                onConfirmPlannedAsActual = viewModel::confirmPlannedExpenseAsActual,
                                                onDeleteExpense = viewModel::deleteExpense,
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
                                                        TroveNotificationHelper.postNotification(
                                                            context = context,
                                                            notificationId = (evt.title + evt.dateIso).hashCode(),
                                                            title = "Scheduled: ${evt.title}",
                                                            body = "${evt.dateIso} ${evt.timeSlot}${if (evt.locationName.isNotBlank()) " · ${evt.locationName}" else ""}"
                                                        )
                                                    }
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
                                                }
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
}

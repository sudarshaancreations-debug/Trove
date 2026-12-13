package com.example.ui.viewmodel

import android.app.Activity
import android.content.Context
import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.data.billing.PlayBillingManager
import com.example.data.billing.PlayBillingUiState
import com.example.data.domain.FinancialEngine
import com.example.data.model.ActionablePlanResult
import com.example.data.model.ActionablePlanType
import com.example.data.model.AiAnalysisDraft
import com.example.data.model.CategoryBudget
import com.example.data.model.ContingencyPlanResult
import com.example.data.model.CoreCategory
import com.example.data.model.ExpenseCategory
import com.example.data.model.ExpenseRecord
import com.example.data.model.FoodSpotRank
import com.example.data.model.GroundedResearchMode
import com.example.data.model.GroundedResearchState
import com.example.data.model.LifeCalendarEvent
import com.example.data.model.LifestyleRecommendation
import com.example.data.model.MerchantDiscountOffer
import com.example.data.model.MoneySavingAlert
import com.example.data.model.NaturalLanguageSearchResult
import com.example.data.model.RecurringBill
import com.example.data.model.SafeToSpendSummary
import com.example.data.model.SavedContentItem
import com.example.data.model.SavingsGoal
import com.example.data.model.ScannedReceiptDraft
import com.example.data.model.AiQuotaBucket
import com.example.data.model.QuotaCheckResult
import com.example.data.model.SmartAllocationRecommendation
import com.example.data.model.SubscriptionQuota
import com.example.data.model.TrovePlanTier
import com.example.data.model.UserCardVariant
import com.example.data.model.UserCollection
import com.example.data.model.UserProfile
import com.example.data.repository.AttachedBinaryFile
import com.example.data.repository.GeminiAiService
import com.example.data.repository.GroundedAiService
import com.example.data.repository.SubscriptionRepository
import com.example.data.repository.TroveRepository
import com.example.ui.screens.auth.RegistrationProfileDraft
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val VM_TAG = "TroveViewModel"
private const val STOP_TIMEOUT_MS = 5_000L

sealed interface AiTaskState<out T> {
    data object Idle : AiTaskState<Nothing>
    data object Loading : AiTaskState<Nothing>
    data class Success<T>(val data: T) : AiTaskState<T>
    data class Error(val message: String) : AiTaskState<Nothing>
}

data class TroveDashboardState(
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
    val profile: UserProfile = UserProfile(),
    val collections: List<UserCollection> = emptyList(),
    val savedItems: List<SavedContentItem> = emptyList(),
    val expenses: List<ExpenseRecord> = emptyList(),
    val budgets: List<CategoryBudget> = emptyList(),
    val savingsGoals: List<SavingsGoal> = emptyList(),
    val cards: List<UserCardVariant> = emptyList(),
    val calendarEvents: List<LifeCalendarEvent> = emptyList(),
    val recurringBills: List<RecurringBill> = emptyList(),
    val safeToSpend: SafeToSpendSummary = FinancialEngine.calculateSafeToSpend(UserProfile(), emptyList()),
    val moneySavingAlerts: List<MoneySavingAlert> = emptyList(),
    val activeCardOffers: List<Pair<UserCardVariant, MerchantDiscountOffer>> = emptyList(),
    val calendarConflictIds: Set<String> = emptySet()
)

private data class CoreDataBundle(
    val profile: UserProfile,
    val collections: List<UserCollection>,
    val items: List<SavedContentItem>,
    val expenses: List<ExpenseRecord>
)

private data class SecondaryDataBundle(
    val budgets: List<CategoryBudget>,
    val goals: List<SavingsGoal>,
    val cards: List<UserCardVariant>,
    val events: List<LifeCalendarEvent>,
    val recurringBills: List<RecurringBill>
)

class TroveViewModel(
    private val repository: TroveRepository,
    private val subscriptionRepository: SubscriptionRepository,
    private val aiService: GeminiAiService,
    appContext: Context,
    val currentUserId: String,
    initialDisplayName: String,
    initialEmail: String,
    registrationDraft: RegistrationProfileDraft? = null
) : ViewModel() {

    private val billingManager = PlayBillingManager(
        context = appContext,
        scope = viewModelScope,
        onVerifiedEntitlementChanged = { verifiedTier, showFeedback ->
            syncVerifiedPlayTier(verifiedTier, showFeedback)
        }
    )

    val billingState: StateFlow<PlayBillingUiState> = billingManager.state

    private val _streamError = MutableStateFlow<String?>(null)
    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    private val _quotaLimitBanner = MutableStateFlow<String?>(null)
    val quotaLimitBanner: StateFlow<String?> = _quotaLimitBanner.asStateFlow()

    val subscriptionQuota: StateFlow<SubscriptionQuota> = subscriptionRepository
        .observeSubscriptionQuota(currentUserId)
        .safeFirestoreStream(SubscriptionQuota(userId = currentUserId), "subscription quota")
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = SubscriptionQuota(userId = currentUserId)
        )

    // AI feature states
    private val _analysisState = MutableStateFlow<AiTaskState<AiAnalysisDraft>>(AiTaskState.Idle)
    val analysisState: StateFlow<AiTaskState<AiAnalysisDraft>> = _analysisState.asStateFlow()

    private val _allocationState = MutableStateFlow<AiTaskState<SmartAllocationRecommendation>>(AiTaskState.Idle)
    val allocationState: StateFlow<AiTaskState<SmartAllocationRecommendation>> = _allocationState.asStateFlow()

    private val _contingencyState = MutableStateFlow<AiTaskState<ContingencyPlanResult>>(AiTaskState.Idle)
    val contingencyState: StateFlow<AiTaskState<ContingencyPlanResult>> = _contingencyState.asStateFlow()

    private val _searchState = MutableStateFlow<AiTaskState<NaturalLanguageSearchResult>>(AiTaskState.Idle)
    val searchState: StateFlow<AiTaskState<NaturalLanguageSearchResult>> = _searchState.asStateFlow()

    private val _recommendationsState = MutableStateFlow<AiTaskState<List<LifestyleRecommendation>>>(AiTaskState.Idle)
    val recommendationsState: StateFlow<AiTaskState<List<LifestyleRecommendation>>> = _recommendationsState.asStateFlow()

    private val _categoryActionState = MutableStateFlow<AiTaskState<String>>(AiTaskState.Idle)
    val categoryActionState: StateFlow<AiTaskState<String>> = _categoryActionState.asStateFlow()

    private val _planBuilderState = MutableStateFlow<AiTaskState<ActionablePlanResult>>(AiTaskState.Idle)
    val planBuilderState: StateFlow<AiTaskState<ActionablePlanResult>> = _planBuilderState.asStateFlow()

    private val _receiptScanState = MutableStateFlow<AiTaskState<ScannedReceiptDraft>>(AiTaskState.Idle)
    val receiptScanState: StateFlow<AiTaskState<ScannedReceiptDraft>> = _receiptScanState.asStateFlow()

    private val groundedAiService = GroundedAiService()
    private val _groundedResearchState = MutableStateFlow<GroundedResearchState>(GroundedResearchState.Idle)
    val groundedResearchState: StateFlow<GroundedResearchState> = _groundedResearchState.asStateFlow()

    private val _retryingItemId = MutableStateFlow<String?>(null)
    val retryingItemId: StateFlow<String?> = _retryingItemId.asStateFlow()

    init {
        billingManager.startConnection()
        viewModelScope.launch {
            repository.ensureUserInitialized(
                uid = currentUserId,
                displayName = initialDisplayName,
                email = initialEmail,
                registrationDraft = registrationDraft
            ).onFailure { err ->
                _streamError.value = err.localizedMessage ?: "Failed to initialize workspace."
            }
            subscriptionRepository.ensureQuotaInitialized(currentUserId)
        }
    }

    override fun onCleared() {
        billingManager.endConnection()
        super.onCleared()
    }

    fun clearQuotaLimitBanner() {
        _quotaLimitBanner.value = null
    }

    fun refreshPlayBillingOnResume() {
        billingManager.refreshOnResume()
    }

    fun purchasePlan(activity: Activity, tier: TrovePlanTier) {
        billingManager.launchSubscriptionPurchase(
            activity = activity,
            tier = tier,
            firebaseUid = currentUserId
        )
    }

    fun restorePlayPurchases() {
        billingManager.restorePurchases()
    }

    fun openManagePlaySubscriptions(context: Context) {
        billingManager.openManageSubscriptions(context)
    }

    fun clearBillingStatusMessage() {
        billingManager.clearStatusMessage()
    }

    fun runGroundedResearch(
        query: String,
        mode: GroundedResearchMode,
        rankedSpots: List<FoodSpotRank> = emptyList(),
        userLatitude: Double? = null,
        userLongitude: Double? = null
    ) {
        val trimmed = query.trim()
        if (trimmed.isBlank()) return
        val state = dashboardState.value
        viewModelScope.launch {
            if (!tryConsumeAiQuota(AiQuotaBucket.QUERY)) return@launch
            _groundedResearchState.value = GroundedResearchState.InProgress(
                stepLabel = "Preparing ${mode.label}...",
                streamedText = ""
            )
            groundedAiService.runGroundedResearch(
                query = trimmed,
                mode = mode,
                currency = state.profile.currency,
                safeToSpend = state.safeToSpend.safeToSpend,
                savedItems = state.savedItems,
                cards = state.cards,
                rankedSpots = rankedSpots,
                userLatitude = userLatitude,
                userLongitude = userLongitude,
                onProgress = { step, text ->
                    _groundedResearchState.value = GroundedResearchState.InProgress(
                        stepLabel = step,
                        streamedText = text
                    )
                }
            ).fold(
                onSuccess = { res ->
                    _groundedResearchState.value = GroundedResearchState.Success(res)
                },
                onFailure = { err ->
                    _groundedResearchState.value = GroundedResearchState.Error(
                        err.localizedMessage ?: "Live grounded research failed."
                    )
                }
            )
        }
    }

    fun clearGroundedResearch() {
        _groundedResearchState.value = GroundedResearchState.Idle
    }

    /**
     * Strictly gated to DEBUG builds when Play Console products are not yet published,
     * allowing quota verification in local/emulator testing without bypassing Play Billing in release.
     */
    fun simulatePlanTierInDebug(tier: TrovePlanTier) {
        if (!BuildConfig.DEBUG) return
        viewModelScope.launch {
            subscriptionRepository.updatePlanTier(tier).fold(
                onSuccess = {
                    _quotaLimitBanner.value = null
                    _snackbarMessage.value = "Debug test mode: switched quota to ${tier.displayName}."
                },
                onFailure = { err ->
                    _snackbarMessage.value = err.localizedMessage ?: "Could not update plan."
                }
            )
        }
    }

    private fun syncVerifiedPlayTier(verifiedTier: TrovePlanTier, showFeedback: Boolean) {
        val currentStoredTier = subscriptionQuota.value.tier()
        if (currentStoredTier == verifiedTier && !showFeedback) return
        viewModelScope.launch {
            subscriptionRepository.updatePlanTier(verifiedTier).fold(
                onSuccess = {
                    if (verifiedTier.isPaid) {
                        _quotaLimitBanner.value = null
                    }
                    if (showFeedback) {
                        _snackbarMessage.value = "${verifiedTier.displayName} is now active via Google Play."
                    }
                },
                onFailure = { err ->
                    Log.w(VM_TAG, "Failed to sync Play subscription tier to Firestore", err)
                }
            )
        }
    }

    private suspend fun tryConsumeAiQuota(bucket: AiQuotaBucket): Boolean {
        val result = subscriptionRepository.checkAndConsumeQuota(bucket)
        return result.fold(
            onSuccess = { verdict ->
                when (verdict) {
                    is QuotaCheckResult.Allowed -> true
                    is QuotaCheckResult.Blocked -> {
                        _quotaLimitBanner.value = verdict.reason
                        false
                    }
                }
            },
            onFailure = {
                // Allow call gracefully if quota check hit transient network issue
                true
            }
        )
    }

    fun generateActionablePlan(planType: ActionablePlanType, userGoal: String) {
        val state = dashboardState.value
        viewModelScope.launch {
            if (!tryConsumeAiQuota(AiQuotaBucket.QUERY)) return@launch
            _planBuilderState.value = AiTaskState.Loading
            aiService.generateActionablePlan(
                planType = planType,
                userGoal = userGoal.trim(),
                items = state.savedItems,
                safeToSpend = state.safeToSpend.safeToSpend,
                currency = state.profile.currency
            ).fold(
                onSuccess = { _planBuilderState.value = AiTaskState.Success(it) },
                onFailure = { err ->
                    _planBuilderState.value = AiTaskState.Error(
                        err.localizedMessage ?: "Could not generate plan. Please try again."
                    )
                }
            )
        }
    }

    private fun <T> Flow<T>.safeFirestoreStream(defaultValue: T, label: String): Flow<T> =
        this.catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(VM_TAG, "Error observing $label", rootError)
            _streamError.value = rootError.localizedMessage ?: "Failed to load $label"
            emit(defaultValue)
        }

    private val coreBundleFlow: Flow<CoreDataBundle> = combine(
        repository.observeUserProfile(currentUserId).safeFirestoreStream(null, "profile"),
        repository.observeCollections(currentUserId).safeFirestoreStream(emptyList(), "collections"),
        repository.observeSavedItems(currentUserId).safeFirestoreStream(emptyList(), "saved items"),
        repository.observeExpenses(currentUserId).safeFirestoreStream(emptyList(), "expenses")
    ) { profile, collections, items, expenses ->
        CoreDataBundle(
            profile = profile ?: UserProfile(
                userId = currentUserId,
                displayName = initialDisplayName.ifBlank { "Explorer" },
                email = initialEmail
            ),
            collections = collections.sortedWith(
                compareByDescending<UserCollection> { it.coreCollection }.thenBy { it.name.lowercase() }
            ),
            items = items.filter { !it.archived }
                .sortedByDescending { it.createdAt?.seconds ?: 0L },
            expenses = expenses.sortedByDescending { it.expenseDateMillis }
        )
    }

    private val secondaryBundleFlow: Flow<SecondaryDataBundle> = combine(
        repository.observeBudgets(currentUserId).safeFirestoreStream(emptyList(), "budgets"),
        repository.observeSavingsGoals(currentUserId).safeFirestoreStream(emptyList(), "savings goals"),
        repository.observeCards(currentUserId).safeFirestoreStream(emptyList(), "cards"),
        repository.observeCalendarEvents(currentUserId).safeFirestoreStream(emptyList(), "calendar"),
        repository.observeRecurringBills(currentUserId).safeFirestoreStream(emptyList(), "recurring bills")
    ) { budgets, goals, cards, events, bills ->
        SecondaryDataBundle(
            budgets = budgets,
            goals = goals.sortedBy { it.title.lowercase() },
            cards = cards.sortedBy { it.bankName.lowercase() },
            events = events.sortedWith(compareBy<LifeCalendarEvent> { it.completed }.thenBy { it.dateIso }.thenBy { it.timeSlot }),
            recurringBills = bills.sortedWith(compareByDescending<RecurringBill> { it.active }.thenBy { it.dueDayOfMonth })
        )
    }

    val dashboardState: StateFlow<TroveDashboardState> = combine(
        coreBundleFlow,
        secondaryBundleFlow,
        _streamError
    ) { core, sec, streamErr ->
        val currentMonthExpenses = FinancialEngine.filterExpensesForMonth(
            expenses = core.expenses,
            monthKey = FinancialEngine.currentMonthKey()
        )
        val safeSummary = FinancialEngine.calculateSafeToSpend(core.profile, currentMonthExpenses)
        val alerts = FinancialEngine.generateMoneySavingAlerts(
            profile = core.profile,
            summary = safeSummary,
            expenses = currentMonthExpenses,
            budgets = sec.budgets,
            savedItems = core.items
        )
        val activeOffers = FinancialEngine.getActiveOffersForUserCards(sec.cards)
        val conflicts = FinancialEngine.detectCalendarConflicts(sec.events)

        TroveDashboardState(
            isLoading = false,
            errorMessage = streamErr,
            profile = core.profile,
            collections = core.collections,
            savedItems = core.items,
            expenses = core.expenses,
            budgets = sec.budgets,
            savingsGoals = sec.goals,
            cards = sec.cards,
            calendarEvents = sec.events,
            recurringBills = sec.recurringBills,
            safeToSpend = safeSummary,
            moneySavingAlerts = alerts,
            activeCardOffers = activeOffers,
            calendarConflictIds = conflicts
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
        initialValue = TroveDashboardState(isLoading = true)
    )

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }

    fun clearStreamError() {
        _streamError.value = null
    }

    fun resetAnalysisState() {
        _analysisState.value = AiTaskState.Idle
    }

    fun clearSearchState() {
        _searchState.value = AiTaskState.Idle
    }

    fun resetCategoryActionState() {
        _categoryActionState.value = AiTaskState.Idle
    }

    fun clearPlanBuilderState() {
        _planBuilderState.value = AiTaskState.Idle
    }

    fun clearReceiptScanState() {
        _receiptScanState.value = AiTaskState.Idle
    }

    fun scanReceiptPhoto(bitmap: Bitmap) {
        val currency = dashboardState.value.profile.currency
        viewModelScope.launch {
            if (!tryConsumeAiQuota(AiQuotaBucket.IMPORT)) return@launch
            _receiptScanState.value = AiTaskState.Loading
            aiService.scanReceiptPhoto(bitmap = bitmap, currency = currency).fold(
                onSuccess = { draft -> _receiptScanState.value = AiTaskState.Success(draft) },
                onFailure = { err ->
                    _receiptScanState.value = AiTaskState.Error(
                        err.localizedMessage ?: "Could not scan receipt. Please enter manually."
                    )
                }
            )
        }
    }

    // --- AI OPERATIONS ---
    fun analyzeContent(
        sourceType: String,
        sourceUrl: String,
        rawText: String,
        bitmap: Bitmap?,
        attachedFile: AttachedBinaryFile? = null
    ) {
        if (sourceUrl.isBlank() && rawText.isBlank() && bitmap == null && attachedFile == null) {
            _snackbarMessage.value = "Paste a link, add notes, record voice, or attach an image, video, or PDF first."
            return
        }
        val state = dashboardState.value
        viewModelScope.launch {
            if (!tryConsumeAiQuota(AiQuotaBucket.IMPORT)) return@launch
            _analysisState.value = AiTaskState.Loading
            val result = aiService.analyzeImportedContent(
                sourceType = sourceType,
                sourceUrl = sourceUrl,
                rawText = rawText,
                bitmap = bitmap,
                currency = state.profile.currency,
                customCollections = state.collections,
                redactSensitive = state.profile.privacyRedactSensitive,
                attachedFile = attachedFile
            )
            result.fold(
                onSuccess = { draft -> _analysisState.value = AiTaskState.Success(draft) },
                onFailure = { err ->
                    _analysisState.value = AiTaskState.Error(
                        err.localizedMessage ?: "AI analysis failed. You can retry or save manually."
                    )
                }
            )
        }
    }

    fun retrySavedItemAnalysis(item: SavedContentItem, extraNotes: String = "", bitmap: Bitmap? = null) {
        val state = dashboardState.value
        val combinedText = listOf(item.rawInputText, extraNotes, item.title, item.summary)
            .filter { it.isNotBlank() }
            .distinct()
            .joinToString("\n")
        viewModelScope.launch {
            if (!tryConsumeAiQuota(AiQuotaBucket.IMPORT)) return@launch
            _retryingItemId.value = item.id
            val result = aiService.analyzeImportedContent(
                sourceType = item.sourceType,
                sourceUrl = item.sourceUrl,
                rawText = combinedText,
                bitmap = bitmap,
                currency = state.profile.currency,
                customCollections = state.collections,
                redactSensitive = state.profile.privacyRedactSensitive
            )
            result.fold(
                onSuccess = { draft ->
                    val updatedItem = item.copy(
                        title = draft.title.ifBlank { item.title },
                        summary = draft.summary.ifBlank { item.summary },
                        rawInputText = combinedText.take(3000),
                        analysisStatus = draft.analysisStatus,
                        accessLimitationNote = draft.accessLimitationNote,
                        secondaryCategories = draft.secondaryCategories.ifEmpty { item.secondaryCategories },
                        tags = (item.tags + draft.tags).distinct().take(12),
                        entities = draft.entities.ifEmpty { item.entities },
                        estimatedCost = if (draft.estimatedCost > 0.0) draft.estimatedCost else item.estimatedCost,
                        costIsEstimate = draft.costIsEstimate,
                        locationName = draft.locationName.ifBlank { item.locationName },
                        merchantName = draft.merchantName.ifBlank { item.merchantName },
                        ottOrChannel = draft.ottOrChannel.ifBlank { item.ottOrChannel },
                        actionableSteps = draft.actionableSteps.ifEmpty { item.actionableSteps },
                        alternatives = draft.alternatives.ifEmpty { item.alternatives },
                        ingredients = draft.ingredients.ifEmpty { item.ingredients },
                        preparationSteps = draft.preparationSteps.ifEmpty { item.preparationSteps },
                        missingInfoNotes = draft.missingInfoNotes,
                        costBreakdown = draft.costBreakdown.ifEmpty { item.costBreakdown }
                    )
                    repository.updateSavedItem(item.id, updatedItem).fold(
                        onSuccess = { _snackbarMessage.value = "Re-analyzed \"${updatedItem.title}\" with Gemini." },
                        onFailure = { err -> _snackbarMessage.value = err.localizedMessage ?: "Failed to save updated analysis." }
                    )
                },
                onFailure = { err ->
                    _snackbarMessage.value = err.localizedMessage ?: "Retry AI analysis failed."
                }
            )
            _retryingItemId.value = null
        }
    }

    fun runSmartAllocation() {
        val state = dashboardState.value
        viewModelScope.launch {
            if (!tryConsumeAiQuota(AiQuotaBucket.QUERY)) return@launch
            _allocationState.value = AiTaskState.Loading
            aiService.generateSmartAllocation(state.profile, state.expenses).fold(
                onSuccess = { _allocationState.value = AiTaskState.Success(it) },
                onFailure = { err ->
                    _allocationState.value = AiTaskState.Error(err.localizedMessage ?: "Allocation failed.")
                }
            )
        }
    }

    fun applySmartAllocation(allocations: Map<String, Double>) {
        viewModelScope.launch {
            var failures = 0
            allocations.forEach { (catKey, amount) ->
                val cat = ExpenseCategory.fromKey(catKey)
                repository.upsertCategoryBudget(cat, amount, amount).onFailure { failures++ }
            }
            val essential = allocations["ESSENTIAL"]
            val savings = allocations["SAVINGS"]
            val contingency = allocations["CONTINGENCY"]
            if (essential != null || savings != null || contingency != null) {
                repository.updateUserProfile(
                    essentialExpensesMonthly = essential,
                    reservedSavingsMonthly = savings,
                    contingencyReserve = contingency
                )
            }
            _snackbarMessage.value = if (failures == 0) {
                "Smart expense allocations applied."
            } else {
                "Applied allocations with $failures warnings."
            }
        }
    }

    fun runContingencyPlanner(
        unexpectedExpense: Double,
        incomeDrop: Double,
        reason: String
    ) {
        val state = dashboardState.value
        viewModelScope.launch {
            if (!tryConsumeAiQuota(AiQuotaBucket.QUERY)) return@launch
            _contingencyState.value = AiTaskState.Loading
            val planned = state.expenses.filter { it.planned }
            aiService.generateContingencyPlan(
                profile = state.profile,
                summary = state.safeToSpend,
                plannedExpenses = planned,
                unexpectedExpenseAmount = unexpectedExpense,
                incomeDropAmount = incomeDrop,
                reason = reason
            ).fold(
                onSuccess = { _contingencyState.value = AiTaskState.Success(it) },
                onFailure = { err ->
                    _contingencyState.value = AiTaskState.Error(err.localizedMessage ?: "Contingency planner failed.")
                }
            )
        }
    }

    fun runSmartSearch(query: String) {
        if (query.isBlank()) {
            _searchState.value = AiTaskState.Idle
            return
        }
        val state = dashboardState.value
        viewModelScope.launch {
            if (!tryConsumeAiQuota(AiQuotaBucket.QUERY)) return@launch
            _searchState.value = AiTaskState.Loading
            aiService.runNaturalLanguageSearch(
                query = query,
                items = state.savedItems,
                summary = state.safeToSpend,
                cards = state.cards,
                currency = state.profile.currency
            ).fold(
                onSuccess = { _searchState.value = AiTaskState.Success(it) },
                onFailure = { err ->
                    _searchState.value = AiTaskState.Error(err.localizedMessage ?: "Search failed.")
                }
            )
        }
    }

    fun refreshLifestyleRecommendations() {
        val state = dashboardState.value
        viewModelScope.launch {
            if (!tryConsumeAiQuota(AiQuotaBucket.QUERY)) return@launch
            _recommendationsState.value = AiTaskState.Loading
            aiService.generatePersonalizedRecommendations(
                profile = state.profile,
                summary = state.safeToSpend,
                items = state.savedItems
            ).fold(
                onSuccess = { _recommendationsState.value = AiTaskState.Success(it) },
                onFailure = { err ->
                    _recommendationsState.value = AiTaskState.Error(err.localizedMessage ?: "Could not load recommendations.")
                }
            )
        }
    }

    fun runCategoryActionOnItem(item: SavedContentItem) {
        val state = dashboardState.value
        val collectionInstruction = state.collections
            .firstOrNull { it.id == item.primaryCollectionId }
            ?.customAiInstructions.orEmpty()
        viewModelScope.launch {
            if (!tryConsumeAiQuota(AiQuotaBucket.QUERY)) return@launch
            _categoryActionState.value = AiTaskState.Loading
            aiService.generateCategoryActionPlan(
                item = item,
                safeToSpend = state.safeToSpend.safeToSpend,
                currency = state.profile.currency,
                customInstruction = collectionInstruction
            ).fold(
                onSuccess = { _categoryActionState.value = AiTaskState.Success(it) },
                onFailure = { err ->
                    _categoryActionState.value = AiTaskState.Error(err.localizedMessage ?: "Action plan failed.")
                }
            )
        }
    }

    // --- SAVED CONTENT & COLLECTIONS CRUD ---
    fun confirmAndSaveItem(item: SavedContentItem, onSaved: () -> Unit = {}) {
        viewModelScope.launch {
            repository.addSavedItem(item).fold(
                onSuccess = {
                    _analysisState.value = AiTaskState.Idle
                    _snackbarMessage.value = "Saved \"${item.title}\" to your collection."
                    onSaved()
                },
                onFailure = { err ->
                    _snackbarMessage.value = err.localizedMessage ?: "Failed to save item."
                }
            )
        }
    }

    fun updateSavedItem(itemId: String, updated: SavedContentItem) {
        viewModelScope.launch {
            repository.updateSavedItem(itemId, updated).fold(
                onSuccess = { _snackbarMessage.value = "Item updated." },
                onFailure = { err -> _snackbarMessage.value = err.localizedMessage ?: "Update failed." }
            )
        }
    }

    fun moveSavedItem(itemId: String, targetCollection: UserCollection) {
        viewModelScope.launch {
            repository.moveSavedItem(itemId, targetCollection.id, targetCollection.categoryKey).fold(
                onSuccess = { _snackbarMessage.value = "Moved to ${targetCollection.name}." },
                onFailure = { err -> _snackbarMessage.value = err.localizedMessage ?: "Move failed." }
            )
        }
    }

    fun deleteSavedItem(itemId: String) {
        viewModelScope.launch {
            repository.deleteSavedItem(itemId).fold(
                onSuccess = { _snackbarMessage.value = "Saved item deleted." },
                onFailure = { err -> _snackbarMessage.value = err.localizedMessage ?: "Delete failed." }
            )
        }
    }

    fun createCustomCollection(name: String, description: String, instructions: String) {
        viewModelScope.launch {
            repository.createCustomCollection(name, description, instructions).fold(
                onSuccess = { _snackbarMessage.value = "Created collection \"$name\"." },
                onFailure = { err -> _snackbarMessage.value = err.localizedMessage ?: "Could not create collection." }
            )
        }
    }

    fun renameOrEditCollection(collectionId: String, name: String, description: String, instructions: String) {
        viewModelScope.launch {
            repository.updateCollection(collectionId, name, description, instructions).fold(
                onSuccess = { _snackbarMessage.value = "Collection updated." },
                onFailure = { err -> _snackbarMessage.value = err.localizedMessage ?: "Could not update collection." }
            )
        }
    }

    fun mergeCollectionInto(sourceId: String, target: UserCollection) {
        viewModelScope.launch {
            repository.mergeAndDeleteCollection(sourceId, target.id, target.categoryKey).fold(
                onSuccess = { _snackbarMessage.value = "Merged items into ${target.name}." },
                onFailure = { err -> _snackbarMessage.value = err.localizedMessage ?: "Merge failed." }
            )
        }
    }

    fun deleteCollection(collectionId: String) {
        viewModelScope.launch {
            repository.deleteCollection(collectionId).fold(
                onSuccess = { _snackbarMessage.value = "Collection removed." },
                onFailure = { err -> _snackbarMessage.value = err.localizedMessage ?: "Delete failed." }
            )
        }
    }

    // --- EXPENSES, BUDGETS, SAVINGS, CARDS ---
    fun addExpense(expense: ExpenseRecord) {
        viewModelScope.launch {
            repository.addExpense(expense).fold(
                onSuccess = {
                    val label = if (expense.planned) "planned" else "actual"
                    _snackbarMessage.value = "Recorded $label expense: ${expense.title}"
                },
                onFailure = { err -> _snackbarMessage.value = err.localizedMessage ?: "Could not save expense." }
            )
        }
    }

    fun confirmPlannedExpenseAsActual(expenseId: String) {
        viewModelScope.launch {
            repository.confirmPlannedExpenseAsActual(expenseId).fold(
                onSuccess = { _snackbarMessage.value = "Confirmed as actual expense." },
                onFailure = { err -> _snackbarMessage.value = err.localizedMessage ?: "Confirmation failed." }
            )
        }
    }

    fun updateExpense(expense: ExpenseRecord) {
        viewModelScope.launch {
            repository.updateExpense(expense).fold(
                onSuccess = { _snackbarMessage.value = "Updated expense: ${expense.title}" },
                onFailure = { err -> _snackbarMessage.value = err.localizedMessage ?: "Could not update expense." }
            )
        }
    }

    fun deleteExpense(expenseId: String) {
        viewModelScope.launch {
            repository.deleteExpense(expenseId).fold(
                onSuccess = { _snackbarMessage.value = "Expense removed." },
                onFailure = { err -> _snackbarMessage.value = err.localizedMessage ?: "Delete failed." }
            )
        }
    }

    // --- RECURRING BILLS & SUBSCRIPTIONS ---
    fun addRecurringBill(bill: RecurringBill) {
        viewModelScope.launch {
            repository.addRecurringBill(bill).fold(
                onSuccess = { _snackbarMessage.value = "Added recurring bill: ${bill.title}" },
                onFailure = { err -> _snackbarMessage.value = err.localizedMessage ?: "Could not save recurring bill." }
            )
        }
    }

    fun toggleRecurringBillActive(bill: RecurringBill) {
        viewModelScope.launch {
            val next = !bill.active
            repository.updateRecurringBill(billId = bill.id, active = next).fold(
                onSuccess = {
                    _snackbarMessage.value = if (next) "Resumed ${bill.title}." else "Paused ${bill.title}."
                },
                onFailure = { err -> _snackbarMessage.value = err.localizedMessage ?: "Update failed." }
            )
        }
    }

    fun logRecurringBillForMonth(bill: RecurringBill, monthKey: String) {
        val effectiveMonth = if (monthKey == FinancialEngine.MONTH_KEY_ALL) FinancialEngine.currentMonthKey() else monthKey
        viewModelScope.launch {
            val expense = ExpenseRecord(
                title = bill.title,
                category = bill.category,
                originalAmount = bill.amount,
                discountAmount = 0.0,
                finalAmount = bill.amount,
                planned = false,
                merchantName = bill.merchantName,
                note = "Logged from recurring bill (due day ${bill.dueDayOfMonth})",
                expenseDateMillis = System.currentTimeMillis()
            )
            repository.addExpense(expense).fold(
                onSuccess = {
                    repository.updateRecurringBill(billId = bill.id, lastLoggedMonthKey = effectiveMonth)
                    _snackbarMessage.value = "Logged ${bill.title} for ${FinancialEngine.formatMonthLabel(effectiveMonth)}."
                },
                onFailure = { err -> _snackbarMessage.value = err.localizedMessage ?: "Could not log bill." }
            )
        }
    }

    fun deleteRecurringBill(billId: String) {
        viewModelScope.launch {
            repository.deleteRecurringBill(billId).fold(
                onSuccess = { _snackbarMessage.value = "Recurring bill deleted." },
                onFailure = { err -> _snackbarMessage.value = err.localizedMessage ?: "Delete failed." }
            )
        }
    }

    fun saveCategoryBudget(category: ExpenseCategory, allocated: Double) {
        viewModelScope.launch {
            repository.upsertCategoryBudget(category, allocated, allocated).fold(
                onSuccess = { _snackbarMessage.value = "${category.label} budget updated." },
                onFailure = { err -> _snackbarMessage.value = err.localizedMessage ?: "Budget update failed." }
            )
        }
    }

    fun addSavingsGoal(title: String, targetAmount: Double, savedAmount: Double, targetDate: String) {
        viewModelScope.launch {
            repository.addSavingsGoal(
                SavingsGoal(
                    title = title,
                    targetAmount = targetAmount,
                    savedAmount = savedAmount,
                    targetDateLabel = targetDate
                )
            ).fold(
                onSuccess = { _snackbarMessage.value = "Added savings goal \"$title\"." },
                onFailure = { err -> _snackbarMessage.value = err.localizedMessage ?: "Could not add goal." }
            )
        }
    }

    fun addContributionToGoal(goal: SavingsGoal, delta: Double) {
        viewModelScope.launch {
            repository.updateSavingsGoalProgress(goal.id, (goal.savedAmount + delta).coerceAtLeast(0.0)).fold(
                onSuccess = { _snackbarMessage.value = "Updated progress for ${goal.title}." },
                onFailure = { err -> _snackbarMessage.value = err.localizedMessage ?: "Update failed." }
            )
        }
    }

    fun deleteSavingsGoal(goalId: String) {
        viewModelScope.launch {
            repository.deleteSavingsGoal(goalId).fold(
                onSuccess = { _snackbarMessage.value = "Savings goal removed." },
                onFailure = { err -> _snackbarMessage.value = err.localizedMessage ?: "Delete failed." }
            )
        }
    }

    fun addCardVariant(bankName: String, cardVariant: String, cardType: String) {
        viewModelScope.launch {
            repository.addCardVariant(
                UserCardVariant(
                    bankName = bankName,
                    cardVariant = cardVariant,
                    cardType = cardType
                )
            ).fold(
                onSuccess = { _snackbarMessage.value = "Added $bankName $cardVariant for instant discount matching." },
                onFailure = { err -> _snackbarMessage.value = err.localizedMessage ?: "Could not add card." }
            )
        }
    }

    fun deleteCardVariant(cardId: String) {
        viewModelScope.launch {
            repository.deleteCardVariant(cardId).fold(
                onSuccess = { _snackbarMessage.value = "Card variant removed." },
                onFailure = { err -> _snackbarMessage.value = err.localizedMessage ?: "Delete failed." }
            )
        }
    }

    // --- CALENDAR ---
    fun addCalendarEvent(event: LifeCalendarEvent) {
        viewModelScope.launch {
            repository.addCalendarEvent(event).fold(
                onSuccess = { _snackbarMessage.value = "Scheduled \"${event.title}\" on ${event.dateIso}." },
                onFailure = { err -> _snackbarMessage.value = err.localizedMessage ?: "Could not add plan." }
            )
        }
    }

    fun toggleCalendarEventCompleted(eventId: String, completed: Boolean) {
        viewModelScope.launch {
            repository.toggleCalendarEventCompleted(eventId, completed)
        }
    }

    fun deleteCalendarEvent(eventId: String) {
        viewModelScope.launch {
            repository.deleteCalendarEvent(eventId).fold(
                onSuccess = { _snackbarMessage.value = "Plan removed from calendar." },
                onFailure = { err -> _snackbarMessage.value = err.localizedMessage ?: "Delete failed." }
            )
        }
    }

    // --- PROFILE & PRIVACY ---
    fun updateProfileSettings(
        displayName: String? = null,
        currency: String? = null,
        monthlyIncome: Double? = null,
        essentialExpensesMonthly: Double? = null,
        reservedSavingsMonthly: Double? = null,
        contingencyReserve: Double? = null,
        monthlyBudgetLimit: Double? = null,
        aiTone: String? = null,
        notificationsEnabled: Boolean? = null,
        privacyRedactSensitive: Boolean? = null
    ) {
        viewModelScope.launch {
            repository.updateUserProfile(
                displayName = displayName,
                currency = currency,
                monthlyIncome = monthlyIncome,
                essentialExpensesMonthly = essentialExpensesMonthly,
                reservedSavingsMonthly = reservedSavingsMonthly,
                contingencyReserve = contingencyReserve,
                monthlyBudgetLimit = monthlyBudgetLimit,
                aiTone = aiTone,
                notificationsEnabled = notificationsEnabled,
                privacyRedactSensitive = privacyRedactSensitive
            ).fold(
                onSuccess = { _snackbarMessage.value = "Preferences saved." },
                onFailure = { err -> _snackbarMessage.value = err.localizedMessage ?: "Save failed." }
            )
        }
    }

    fun buildExportPayload(): String {
        val state = dashboardState.value
        return repository.buildUserDataExportJson(
            profile = state.profile,
            collections = state.collections,
            items = state.savedItems,
            expenses = state.expenses,
            goals = state.savingsGoals,
            cards = state.cards,
            events = state.calendarEvents
        )
    }

    fun deleteAccountData(onComplete: () -> Unit) {
        viewModelScope.launch {
            repository.deleteAllUserData().fold(
                onSuccess = {
                    _snackbarMessage.value = "All cloud data deleted."
                    onComplete()
                },
                onFailure = { err ->
                    _snackbarMessage.value = err.localizedMessage ?: "Could not delete account data."
                }
            )
        }
    }

    fun findDefaultCollectionIdForCategory(categoryKey: String): String {
        val cols = dashboardState.value.collections
        return cols.firstOrNull { it.categoryKey == categoryKey }?.id
            ?: cols.firstOrNull()?.id
            ?: "core_travel"
    }
}

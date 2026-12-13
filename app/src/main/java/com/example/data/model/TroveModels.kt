package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class CoreCategory(
    val key: String,
    val displayName: String,
    val defaultDescription: String,
    val expenseCategory: String
) {
    TRAVEL(
        key = "TRAVEL",
        displayName = "Travel",
        defaultDescription = "Destinations, itineraries, transport & stay budgets",
        expenseCategory = "TRAVEL"
    ),
    FOOD_RECIPES(
        key = "FOOD_RECIPES",
        displayName = "Food & Recipes",
        defaultDescription = "Saved recipes, ingredients, cooking steps & cafes",
        expenseCategory = "FOOD"
    ),
    FASHION_SHOPPING(
        key = "FASHION_SHOPPING",
        displayName = "Fashion & Shopping",
        defaultDescription = "Outfits, products, price comparisons & card deals",
        expenseCategory = "SHOPPING"
    ),
    MOVIES(
        key = "MOVIES",
        displayName = "Movies",
        defaultDescription = "Films, cinemas, OTT availability & ticket savings",
        expenseCategory = "ENTERTAINMENT"
    ),
    STREET_FOOD(
        key = "STREET_FOOD",
        displayName = "Street Food",
        defaultDescription = "Stalls, local dishes, map directions & food trails",
        expenseCategory = "STREET_FOOD"
    ),
    WELLNESS(
        key = "WELLNESS",
        displayName = "Wellness",
        defaultDescription = "Fitness, skincare, health routines, spa & mindfulness",
        expenseCategory = "WELLNESS"
    ),
    CUSTOM(
        key = "CUSTOM",
        displayName = "Custom",
        defaultDescription = "Personalized AI collection with your own rules",
        expenseCategory = "OTHER"
    );

    companion object {
        fun fromKey(raw: String?): CoreCategory =
            entries.firstOrNull { it.key.equals(raw, ignoreCase = true) } ?: CUSTOM
    }
}

enum class ExpenseCategory(val key: String, val label: String) {
    ESSENTIAL("ESSENTIAL", "Essentials"),
    TRAVEL("TRAVEL", "Travel"),
    FOOD("FOOD", "Food & Dining"),
    SHOPPING("SHOPPING", "Shopping"),
    ENTERTAINMENT("ENTERTAINMENT", "Entertainment"),
    STREET_FOOD("STREET_FOOD", "Street Food"),
    WELLNESS("WELLNESS", "Wellness"),
    SAVINGS("SAVINGS", "Savings"),
    CONTINGENCY("CONTINGENCY", "Contingency"),
    OTHER("OTHER", "Others");

    companion object {
        fun fromKey(raw: String?): ExpenseCategory =
            entries.firstOrNull { it.key.equals(raw, ignoreCase = true) } ?: OTHER
    }
}

enum class ContentSourceType(val key: String, val label: String, val subtitle: String) {
    INSTAGRAM_REEL("INSTAGRAM_REEL", "Reels & Videos", "Instagram reels, MP4, links"),
    INSTAGRAM_POST("INSTAGRAM_POST", "Instagram Posts", "Carousel posts, captions"),
    LINK("LINK", "Web & Links", "Shared URLs, articles, blogs"),
    IMAGE("IMAGE", "Images", "Photos, flyers, menus"),
    SCREENSHOT("SCREENSHOT", "Screenshots", "Reel grabs, product cards"),
    VIDEO("VIDEO", "Videos", "Saved clips & notes"),
    TEXT("TEXT", "Text / Notes", "Paste caption or type"),
    VOICE_NOTE("VOICE_NOTE", "Voice Notes", "Dictated ideas & plans"),
    DOCUMENT("DOCUMENT", "Documents", "Itineraries, PDFs, lists");

    companion object {
        fun fromKey(raw: String?): ContentSourceType =
            entries.firstOrNull { it.key.equals(raw, ignoreCase = true) } ?: TEXT
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "Explorer",
    val email: String = "",
    val currency: String = "INR",
    val monthlyIncome: Double = 60000.0,
    val essentialExpensesMonthly: Double = 22000.0,
    val reservedSavingsMonthly: Double = 12000.0,
    val contingencyReserve: Double = 6000.0,
    val monthlyBudgetLimit: Double = 20000.0,
    val aiTone: String = "BALANCED",
    val notificationsEnabled: Boolean = true,
    val privacyRedactSensitive: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(uid: String): Map<String, Any> = mapOf(
        "userId" to uid,
        "displayName" to displayName.trim().ifBlank { "Explorer" }.take(80),
        "email" to email.trim().take(120),
        "currency" to currency.takeIf { it in listOf("INR", "USD", "EUR", "GBP") }.orEmpty().ifBlank { "INR" },
        "monthlyIncome" to monthlyIncome.coerceIn(0.0, 100000000.0),
        "essentialExpensesMonthly" to essentialExpensesMonthly.coerceIn(0.0, 100000000.0),
        "reservedSavingsMonthly" to reservedSavingsMonthly.coerceIn(0.0, 100000000.0),
        "contingencyReserve" to contingencyReserve.coerceIn(0.0, 100000000.0),
        "monthlyBudgetLimit" to monthlyBudgetLimit.coerceIn(0.0, 100000000.0),
        "aiTone" to aiTone.takeIf { it in listOf("BALANCED", "STRICT_SAVER", "EXPLORER") }.orEmpty().ifBlank { "BALANCED" },
        "notificationsEnabled" to notificationsEnabled,
        "privacyRedactSensitive" to privacyRedactSensitive,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class UserCollection(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val categoryKey: String = CoreCategory.CUSTOM.key,
    val description: String = "",
    val customAiInstructions: String = "",
    val coreCollection: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(uid: String): Map<String, Any> = mapOf(
        "userId" to uid,
        "name" to name.trim().ifBlank { "Untitled Collection" }.take(60),
        "categoryKey" to CoreCategory.fromKey(categoryKey).key,
        "description" to description.trim().take(200),
        "customAiInstructions" to customAiInstructions.trim().take(500),
        "coreCollection" to coreCollection,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class ExtractedEntity(
    val name: String = "",
    val entityType: String = "OTHER",
    val detail: String = "",
    val locationQuery: String = "",
    val estimatedCost: Double = 0.0,
    val verified: Boolean = false
) {
    fun toMap(): Map<String, Any> = mapOf(
        "name" to name.trim().take(120),
        "entityType" to entityType.trim().ifBlank { "OTHER" }.take(40),
        "detail" to detail.trim().take(240),
        "locationQuery" to locationQuery.trim().take(160),
        "estimatedCost" to estimatedCost.coerceIn(0.0, 100000000.0),
        "verified" to verified
    )
}

@Keep
@IgnoreExtraProperties
data class SavedContentItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val summary: String = "",
    val sourceType: String = ContentSourceType.TEXT.key,
    val sourceUrl: String = "",
    val rawInputText: String = "",
    val analysisStatus: String = "ANALYZED",
    val accessLimitationNote: String = "",
    val primaryCollectionId: String = "",
    val primaryCategory: String = CoreCategory.CUSTOM.key,
    val secondaryCategories: List<String> = emptyList(),
    val tags: List<String> = emptyList(),
    val entities: List<ExtractedEntity> = emptyList(),
    val estimatedCost: Double = 0.0,
    val costIsEstimate: Boolean = true,
    val locationName: String = "",
    val merchantName: String = "",
    val ottOrChannel: String = "",
    val actionableSteps: List<String> = emptyList(),
    val alternatives: List<String> = emptyList(),
    val ingredients: List<String> = emptyList(),
    val preparationSteps: List<String> = emptyList(),
    val missingInfoNotes: List<String> = emptyList(),
    val costBreakdown: Map<String, Double> = emptyMap(),
    val contentHash: String = "",
    val archived: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(uid: String): Map<String, Any> = mapOf(
        "userId" to uid,
        "title" to title.trim().ifBlank { "Saved Inspiration" }.take(140),
        "summary" to summary.trim().take(1500),
        "sourceType" to ContentSourceType.fromKey(sourceType).key,
        "sourceUrl" to sourceUrl.trim().take(500),
        "rawInputText" to rawInputText.trim().take(3000),
        "analysisStatus" to analysisStatus.takeIf { it in listOf("ANALYZED", "LIMITED_ACCESS", "FAILED", "DRAFT") }.orEmpty().ifBlank { "ANALYZED" },
        "accessLimitationNote" to accessLimitationNote.trim().take(400),
        "primaryCollectionId" to primaryCollectionId.trim().ifBlank { "core_travel" }.take(128),
        "primaryCategory" to CoreCategory.fromKey(primaryCategory).key,
        "secondaryCategories" to secondaryCategories.map { it.trim().take(300) }.filter { it.isNotBlank() }.take(6),
        "tags" to tags.map { it.trim().lowercase().take(40) }.filter { it.isNotBlank() }.distinct().take(12),
        "entities" to entities.take(15).map { it.toMap() },
        "estimatedCost" to estimatedCost.coerceIn(0.0, 100000000.0),
        "costIsEstimate" to costIsEstimate,
        "locationName" to locationName.trim().take(160),
        "merchantName" to merchantName.trim().take(120),
        "ottOrChannel" to ottOrChannel.trim().take(120),
        "actionableSteps" to actionableSteps.map { it.trim().take(280) }.filter { it.isNotBlank() }.take(10),
        "alternatives" to alternatives.map { it.trim().take(280) }.filter { it.isNotBlank() }.take(6),
        "ingredients" to ingredients.map { it.trim().take(240) }.filter { it.isNotBlank() }.take(30),
        "preparationSteps" to preparationSteps.map { it.trim().take(280) }.filter { it.isNotBlank() }.take(25),
        "missingInfoNotes" to missingInfoNotes.map { it.trim().take(240) }.filter { it.isNotBlank() }.take(10),
        "costBreakdown" to costBreakdown.entries.take(10).associate { it.key.take(60) to it.value.coerceIn(0.0, 100000000.0) },
        "contentHash" to contentHash.trim().take(128),
        "archived" to archived,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class ExpenseRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val category: String = ExpenseCategory.OTHER.key,
    val originalAmount: Double = 0.0,
    val discountAmount: Double = 0.0,
    val finalAmount: Double = 0.0,
    val appliedCardLabel: String = "",
    val planned: Boolean = false,
    val linkedItemId: String = "",
    val merchantName: String = "",
    val note: String = "",
    val expenseDateMillis: Long = System.currentTimeMillis(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(uid: String): Map<String, Any> {
        val safeOriginal = originalAmount.coerceIn(0.0, 100000000.0)
        val safeDiscount = discountAmount.coerceIn(0.0, safeOriginal)
        val safeFinal = (safeOriginal - safeDiscount).coerceAtLeast(0.0)
        return mapOf(
            "userId" to uid,
            "title" to title.trim().ifBlank { "Expense" }.take(120),
            "category" to ExpenseCategory.fromKey(category).key,
            "originalAmount" to safeOriginal,
            "discountAmount" to safeDiscount,
            "finalAmount" to safeFinal,
            "appliedCardLabel" to appliedCardLabel.trim().take(100),
            "planned" to planned,
            "linkedItemId" to linkedItemId.trim().take(128),
            "merchantName" to merchantName.trim().take(120),
            "note" to note.trim().take(300),
            "expenseDateMillis" to expenseDateMillis.coerceAtLeast(0L),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
    }
}

@Keep
@IgnoreExtraProperties
data class CategoryBudget(
    @DocumentId val id: String = "",
    val userId: String = "",
    val category: String = ExpenseCategory.OTHER.key,
    val allocatedAmount: Double = 0.0,
    val aiRecommendedAmount: Double = 0.0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(uid: String): Map<String, Any> = mapOf(
        "userId" to uid,
        "category" to ExpenseCategory.fromKey(category).key,
        "allocatedAmount" to allocatedAmount.coerceIn(0.0, 100000000.0),
        "aiRecommendedAmount" to aiRecommendedAmount.coerceIn(0.0, 100000000.0),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class SavingsGoal(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val targetAmount: Double = 10000.0,
    val savedAmount: Double = 0.0,
    val targetDateLabel: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(uid: String): Map<String, Any> = mapOf(
        "userId" to uid,
        "title" to title.trim().ifBlank { "Savings Goal" }.take(100),
        "targetAmount" to targetAmount.coerceIn(1.0, 100000000.0),
        "savedAmount" to savedAmount.coerceIn(0.0, 100000000.0),
        "targetDateLabel" to targetDateLabel.trim().take(40),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class UserCardVariant(
    @DocumentId val id: String = "",
    val userId: String = "",
    val bankName: String = "",
    val cardVariant: String = "",
    val cardType: String = "CREDIT",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun displayLabel(): String = "$bankName $cardVariant (${if (cardType == "DEBIT") "Debit" else "Credit"})"

    fun toCreateMap(uid: String): Map<String, Any> = mapOf(
        "userId" to uid,
        "bankName" to bankName.trim().ifBlank { "Bank" }.take(60),
        "cardVariant" to cardVariant.trim().ifBlank { "Card" }.take(80),
        "cardType" to if (cardType.equals("DEBIT", ignoreCase = true)) "DEBIT" else "CREDIT",
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class LifeCalendarEvent(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val category: String = CoreCategory.TRAVEL.key,
    val dateIso: String = "",
    val timeSlot: String = "",
    val locationName: String = "",
    val estimatedCost: Double = 0.0,
    val linkedItemId: String = "",
    val notes: String = "",
    val completed: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(uid: String): Map<String, Any> = mapOf(
        "userId" to uid,
        "title" to title.trim().ifBlank { "Planned Activity" }.take(120),
        "category" to category.trim().ifBlank { CoreCategory.TRAVEL.key }.take(40),
        "dateIso" to dateIso.trim().take(12).ifBlank { "2026-12-01" },
        "timeSlot" to timeSlot.trim().take(30),
        "locationName" to locationName.trim().take(140),
        "estimatedCost" to estimatedCost.coerceIn(0.0, 100000000.0),
        "linkedItemId" to linkedItemId.trim().take(128),
        "notes" to notes.trim().take(300),
        "completed" to completed,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class RecurringBill(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val category: String = ExpenseCategory.ESSENTIAL.key,
    val amount: Double = 0.0,
    val dueDayOfMonth: Int = 1,
    val merchantName: String = "",
    val active: Boolean = true,
    val lastLoggedMonthKey: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(uid: String): Map<String, Any> = mapOf(
        "userId" to uid,
        "title" to title.trim().ifBlank { "Monthly Bill" }.take(100),
        "category" to ExpenseCategory.fromKey(category).key,
        "amount" to amount.coerceIn(0.0, 100000000.0),
        "dueDayOfMonth" to dueDayOfMonth.coerceIn(1, 31),
        "merchantName" to merchantName.trim().take(120),
        "active" to active,
        "lastLoggedMonthKey" to lastLoggedMonthKey.trim().take(10),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

data class ScannedReceiptDraft(
    val title: String,
    val merchantName: String,
    val originalAmount: Double,
    val discountAmount: Double,
    val category: String,
    val note: String
)

// --- DOMAIN & AI OUTPUT MODELS ---

data class MerchantDiscountOffer(
    val id: String,
    val bankName: String,
    val cardVariantFilter: String, // Empty means all variants of that bank & cardType
    val cardType: String, // CREDIT, DEBIT, or BOTH
    val merchant: String,
    val merchantCategory: String, // SHOPPING, FOOD, MOVIES, TRAVEL
    val discountPercent: Double,
    val minPurchase: Double,
    val maxDiscountCap: Double,
    val validUntilIso: String,
    val eligibilityConditions: String,
    val purchaseChannel: String,
    val offerSource: String,
    val combinableWithCoupon: Boolean
)

data class DiscountEvaluation(
    val card: UserCardVariant,
    val offer: MerchantDiscountOffer,
    val originalAmount: Double,
    val discountAmount: Double,
    val finalPayable: Double,
    val eligible: Boolean,
    val ineligibilityReason: String = ""
)

data class SafeToSpendSummary(
    val availableIncome: Double,
    val actualEssentialSpent: Double,
    val remainingEssentialReserved: Double,
    val reservedSavings: Double,
    val contingencyReserve: Double,
    val actualDiscretionarySpent: Double,
    val plannedExpensesTotal: Double,
    val totalActualSpent: Double,
    val safeToSpend: Double,
    val safeAfterPlanned: Double,
    val budgetUsedRatio: Float,
    val assumptions: List<String>
)

data class CollectionAllocationSlice(
    val collectionId: String,
    val collectionName: String,
    val categoryKey: String,
    val expenseCategoryKey: String,
    val savedItemsCount: Int,
    val savedWishlistEstimate: Double,
    val allocatedBudget: Double,
    val actualSpent: Double,
    val plannedSpent: Double
) {
    val totalTrackedSpend: Double get() = actualSpent + plannedSpent
    val utilizationRatio: Float
        get() = if (allocatedBudget > 0.0) (actualSpent / allocatedBudget).toFloat().coerceAtLeast(0f) else 0f
    val committedRatio: Float
        get() = if (allocatedBudget > 0.0) (totalTrackedSpend / allocatedBudget).toFloat().coerceAtLeast(0f) else 0f
    val remainingBudget: Double get() = allocatedBudget - actualSpent
}

data class MoneySavingAlert(
    val id: String,
    val title: String,
    val detail: String,
    val severity: String // "WARNING" or "TIP"
)

data class AiAnalysisDraft(
    val title: String,
    val summary: String,
    val sourceType: String,
    val sourceUrl: String,
    val rawInputText: String,
    val analysisStatus: String,
    val accessLimitationNote: String,
    val recommendedCategory: String,
    val secondaryCategories: List<String>,
    val tags: List<String>,
    val entities: List<ExtractedEntity>,
    val estimatedCost: Double,
    val costIsEstimate: Boolean,
    val locationName: String,
    val merchantName: String,
    val ottOrChannel: String,
    val actionableSteps: List<String>,
    val alternatives: List<String>,
    val ingredients: List<String>,
    val preparationSteps: List<String>,
    val missingInfoNotes: List<String>,
    val costBreakdown: Map<String, Double>,
    val contentHash: String
)

data class SmartAllocationRecommendation(
    val allocations: Map<String, Double>,
    val rationale: String,
    val safetyNote: String
)

data class ContingencyPlanResult(
    val recalculatedSafeToSpend: Double,
    val impactSummary: String,
    val affectedPlans: List<String>,
    val affordableAlternatives: List<String>,
    val postponeRecommendations: List<String>,
    val revisedAllocations: Map<String, Double>
)

data class NaturalLanguageSearchResult(
    val answerSummary: String,
    val matchedItemIds: List<String>,
    val budgetInsight: String,
    val cardTip: String
)

data class LifestyleRecommendation(
    val title: String,
    val category: String,
    val estimatedCost: Double,
    val remainingBudgetAfter: Double,
    val reason: String,
    val linkedItemId: String = "",
    val locationQuery: String = ""
)

enum class ActionablePlanType(
    val key: String,
    val label: String,
    val coreCategory: CoreCategory,
    val promptHint: String
) {
    TRIP("TRIP", "Trip", CoreCategory.TRAVEL, "e.g., 3-day weekend trip under ₹8,000"),
    SHOPPING_LIST("SHOPPING_LIST", "Shopping List", CoreCategory.FASHION_SHOPPING, "e.g., Essentials + outfits with card deals"),
    MEAL_PLAN("MEAL_PLAN", "Meal Plan", CoreCategory.FOOD_RECIPES, "e.g., 3 quick weeknight dinners from saved recipes"),
    ROUTINE("ROUTINE", "Routine", CoreCategory.CUSTOM, "e.g., Calm Sunday reset + budget check-in"),
    BUDGET_PLAN("BUDGET_PLAN", "Budget", CoreCategory.CUSTOM, "e.g., Stretch remaining Safe-to-Spend for 2 weeks")
}

data class ActionablePlanResult(
    val planType: String,
    val title: String,
    val summary: String,
    val estimatedCost: Double,
    val checklistSteps: List<String>,
    val budgetNote: String,
    val suggestedDateIso: String = "",
    val locationName: String = ""
)

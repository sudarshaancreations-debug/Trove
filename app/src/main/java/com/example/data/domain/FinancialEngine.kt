package com.example.data.domain

import com.example.data.model.CategoryBudget
import com.example.data.model.CollectionAllocationSlice
import com.example.data.model.CoreCategory
import com.example.data.model.DiscountEvaluation
import com.example.data.model.ExpenseCategory
import com.example.data.model.ExpenseRecord
import com.example.data.model.LifeCalendarEvent
import com.example.data.model.MerchantDiscountOffer
import com.example.data.model.MoneySavingAlert
import com.example.data.model.SafeToSpendSummary
import com.example.data.model.SavedContentItem
import com.example.data.model.UserCardVariant
import com.example.data.model.UserCollection
import com.example.data.model.UserProfile
import java.security.MessageDigest
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToLong

object FinancialEngine {

    val supportedBanks = listOf(
        "HDFC Bank",
        "ICICI Bank",
        "SBI Card",
        "Axis Bank",
        "Kotak Mahindra",
        "American Express",
        "IDFC First Bank"
    )

    val supportedMerchants = listOf(
        "Myntra",
        "Swiggy",
        "Zomato",
        "BookMyShow",
        "PVR INOX",
        "MakeMyTrip",
        "Cleartrip",
        "Amazon",
        "Flipkart",
        "Ajio",
        "Nykaa"
    )

    // Direct checkout instant card discount offers ONLY (no cashback, rewards, EMI, or lounge).
    // Includes an intentionally expired offer so active filtering is enforced deterministically.
    private val rawInstantDiscountCatalog = listOf(
        MerchantDiscountOffer(
            id = "hdfc_myntra_10",
            bankName = "HDFC Bank",
            cardVariantFilter = "",
            cardType = "BOTH",
            merchant = "Myntra",
            merchantCategory = "SHOPPING",
            discountPercent = 10.0,
            minPurchase = 1500.0,
            maxDiscountCap = 150.0,
            validUntilIso = "2027-06-30",
            eligibilityConditions = "Valid on Myntra app & web checkout. Once per card per week.",
            purchaseChannel = "App & Web Direct Checkout",
            offerSource = "HDFC SmartBuy Merchant Offer Terms",
            combinableWithCoupon = true
        ),
        MerchantDiscountOffer(
            id = "icici_myntra_10",
            bankName = "ICICI Bank",
            cardVariantFilter = "",
            cardType = "CREDIT",
            merchant = "Myntra",
            merchantCategory = "SHOPPING",
            discountPercent = 10.0,
            minPurchase = 2000.0,
            maxDiscountCap = 250.0,
            validUntilIso = "2027-05-31",
            eligibilityConditions = "Valid on ICICI Credit Cards on select fashion styles.",
            purchaseChannel = "Myntra App Checkout",
            offerSource = "ICICI Bank Direct Offer Portal",
            combinableWithCoupon = false
        ),
        MerchantDiscountOffer(
            id = "axis_swiggy_15",
            bankName = "Axis Bank",
            cardVariantFilter = "",
            cardType = "CREDIT",
            merchant = "Swiggy",
            merchantCategory = "FOOD",
            discountPercent = 15.0,
            minPurchase = 499.0,
            maxDiscountCap = 120.0,
            validUntilIso = "2027-08-31",
            eligibilityConditions = "Instant checkout discount on food delivery & Dineout bills.",
            purchaseChannel = "Swiggy Mobile App",
            offerSource = "Axis Grab Deals Direct Checkout",
            combinableWithCoupon = true
        ),
        MerchantDiscountOffer(
            id = "hdfc_zomato_12",
            bankName = "HDFC Bank",
            cardVariantFilter = "",
            cardType = "CREDIT",
            merchant = "Zomato",
            merchantCategory = "FOOD",
            discountPercent = 12.0,
            minPurchase = 600.0,
            maxDiscountCap = 150.0,
            validUntilIso = "2027-07-31",
            eligibilityConditions = "Applicable on restaurant dining & food orders above ₹600.",
            purchaseChannel = "Zomato App",
            offerSource = "HDFC Bank Dining Delights",
            combinableWithCoupon = false
        ),
        MerchantDiscountOffer(
            id = "icici_bms_25",
            bankName = "ICICI Bank",
            cardVariantFilter = "",
            cardType = "BOTH",
            merchant = "BookMyShow",
            merchantCategory = "MOVIES",
            discountPercent = 25.0,
            minPurchase = 400.0,
            maxDiscountCap = 200.0,
            validUntilIso = "2027-09-30",
            eligibilityConditions = "Direct checkout discount on minimum 2 movie tickets.",
            purchaseChannel = "BookMyShow App & Web",
            offerSource = "ICICI Entertainment Direct Offer",
            combinableWithCoupon = false
        ),
        MerchantDiscountOffer(
            id = "kotak_pvr_20",
            bankName = "Kotak Mahindra",
            cardVariantFilter = "",
            cardType = "BOTH",
            merchant = "PVR INOX",
            merchantCategory = "MOVIES",
            discountPercent = 20.0,
            minPurchase = 500.0,
            maxDiscountCap = 175.0,
            validUntilIso = "2027-06-15",
            eligibilityConditions = "Valid Friday–Sunday on ticket checkout.",
            purchaseChannel = "PVR INOX App",
            offerSource = "Kotak Bank Movie Instant Offer",
            combinableWithCoupon = false
        ),
        MerchantDiscountOffer(
            id = "sbi_mmt_12",
            bankName = "SBI Card",
            cardVariantFilter = "",
            cardType = "CREDIT",
            merchant = "MakeMyTrip",
            merchantCategory = "TRAVEL",
            discountPercent = 12.0,
            minPurchase = 3500.0,
            maxDiscountCap = 1200.0,
            validUntilIso = "2027-10-31",
            eligibilityConditions = "Valid on domestic flights & hotels direct checkout.",
            purchaseChannel = "MakeMyTrip App & Web",
            offerSource = "SBI Card Travel Direct Discount",
            combinableWithCoupon = false
        ),
        MerchantDiscountOffer(
            id = "hdfc_cleartrip_10",
            bankName = "HDFC Bank",
            cardVariantFilter = "",
            cardType = "BOTH",
            merchant = "Cleartrip",
            merchantCategory = "TRAVEL",
            discountPercent = 10.0,
            minPurchase = 3000.0,
            maxDiscountCap = 1000.0,
            validUntilIso = "2027-08-31",
            eligibilityConditions = "Instant discount on domestic stays and flights.",
            purchaseChannel = "Cleartrip App & Web",
            offerSource = "HDFC Travel Checkout Offers",
            combinableWithCoupon = false
        ),
        MerchantDiscountOffer(
            id = "sbi_amazon_10",
            bankName = "SBI Card",
            cardVariantFilter = "",
            cardType = "CREDIT",
            merchant = "Amazon",
            merchantCategory = "SHOPPING",
            discountPercent = 10.0,
            minPurchase = 2500.0,
            maxDiscountCap = 750.0,
            validUntilIso = "2027-12-31",
            eligibilityConditions = "Direct checkout discount on eligible lifestyle & apparel orders.",
            purchaseChannel = "Amazon India App & Web",
            offerSource = "SBI Card Partner Checkout Offer",
            combinableWithCoupon = true
        ),
        MerchantDiscountOffer(
            id = "axis_flipkart_10",
            bankName = "Axis Bank",
            cardVariantFilter = "",
            cardType = "BOTH",
            merchant = "Flipkart",
            merchantCategory = "SHOPPING",
            discountPercent = 10.0,
            minPurchase = 1999.0,
            maxDiscountCap = 500.0,
            validUntilIso = "2027-11-30",
            eligibilityConditions = "Instant bank discount applied directly at payment step.",
            purchaseChannel = "Flipkart App",
            offerSource = "Axis Bank Partner Offers",
            combinableWithCoupon = true
        ),
        MerchantDiscountOffer(
            id = "idfc_ajio_10",
            bankName = "IDFC First Bank",
            cardVariantFilter = "",
            cardType = "CREDIT",
            merchant = "Ajio",
            merchantCategory = "SHOPPING",
            discountPercent = 10.0,
            minPurchase = 2499.0,
            maxDiscountCap = 400.0,
            validUntilIso = "2027-09-30",
            eligibilityConditions = "Direct instant discount on AJIO fashion orders.",
            purchaseChannel = "Ajio App & Web",
            offerSource = "IDFC First Bank Offers",
            combinableWithCoupon = true
        ),
        MerchantDiscountOffer(
            id = "amex_nykaa_10",
            bankName = "American Express",
            cardVariantFilter = "",
            cardType = "CREDIT",
            merchant = "Nykaa",
            merchantCategory = "SHOPPING",
            discountPercent = 10.0,
            minPurchase = 2000.0,
            maxDiscountCap = 300.0,
            validUntilIso = "2027-07-31",
            eligibilityConditions = "Instant checkout savings on Nykaa Beauty & Fashion.",
            purchaseChannel = "Nykaa App",
            offerSource = "Amex India Merchant Instant Deals",
            combinableWithCoupon = false
        ),
        // Intentionally expired offer — MUST always be filtered out by getActiveOffers()
        MerchantDiscountOffer(
            id = "expired_demo_offer",
            bankName = "HDFC Bank",
            cardVariantFilter = "",
            cardType = "CREDIT",
            merchant = "Myntra",
            merchantCategory = "SHOPPING",
            discountPercent = 25.0,
            minPurchase = 500.0,
            maxDiscountCap = 500.0,
            validUntilIso = "2024-01-01",
            eligibilityConditions = "Expired seasonal offer.",
            purchaseChannel = "App",
            offerSource = "Archive",
            combinableWithCoupon = false
        )
    )

    fun isOfferActive(offer: MerchantDiscountOffer, nowMillis: Long = System.currentTimeMillis()): Boolean {
        return try {
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val validDate = sdf.parse(offer.validUntilIso) ?: return false
            // Include the full expiration calendar day
            (validDate.time + 86_399_000L) >= nowMillis
        } catch (_: Exception) {
            false
        }
    }

    fun getActiveOffers(nowMillis: Long = System.currentTimeMillis()): List<MerchantDiscountOffer> =
        rawInstantDiscountCatalog.filter { isOfferActive(it, nowMillis) }

    fun getActiveOffersForUserCards(
        userCards: List<UserCardVariant>,
        nowMillis: Long = System.currentTimeMillis()
    ): List<Pair<UserCardVariant, MerchantDiscountOffer>> {
        val active = getActiveOffers(nowMillis)
        val matches = mutableListOf<Pair<UserCardVariant, MerchantDiscountOffer>>()
        for (card in userCards) {
            for (offer in active) {
                if (cardMatchesOffer(card, offer)) {
                    matches.add(card to offer)
                }
            }
        }
        return matches
    }

    private fun cardMatchesOffer(card: UserCardVariant, offer: MerchantDiscountOffer): Boolean {
        val bankMatch = card.bankName.equals(offer.bankName, ignoreCase = true)
        val typeMatch = offer.cardType == "BOTH" || card.cardType.equals(offer.cardType, ignoreCase = true)
        val variantMatch = offer.cardVariantFilter.isBlank() ||
            card.cardVariant.contains(offer.cardVariantFilter, ignoreCase = true)
        return bankMatch && typeMatch && variantMatch
    }

    fun evaluateOffer(
        card: UserCardVariant,
        offer: MerchantDiscountOffer,
        originalAmount: Double
    ): DiscountEvaluation {
        val safeAmount = originalAmount.coerceAtLeast(0.0)
        if (!isOfferActive(offer)) {
            return DiscountEvaluation(
                card = card,
                offer = offer,
                originalAmount = safeAmount,
                discountAmount = 0.0,
                finalPayable = safeAmount,
                eligible = false,
                ineligibilityReason = "Offer expired on ${offer.validUntilIso}"
            )
        }
        if (safeAmount < offer.minPurchase) {
            return DiscountEvaluation(
                card = card,
                offer = offer,
                originalAmount = safeAmount,
                discountAmount = 0.0,
                finalPayable = safeAmount,
                eligible = false,
                ineligibilityReason = "Minimum spend ${formatCurrency(offer.minPurchase, "INR")} required"
            )
        }
        val rawDiscount = safeAmount * (offer.discountPercent / 100.0)
        val cappedDiscount = min(rawDiscount, offer.maxDiscountCap).coerceAtLeast(0.0)
        val finalPayable = (safeAmount - cappedDiscount).coerceAtLeast(0.0)
        return DiscountEvaluation(
            card = card,
            offer = offer,
            originalAmount = safeAmount,
            discountAmount = cappedDiscount,
            finalPayable = finalPayable,
            eligible = true
        )
    }

    fun compareCardsForMerchant(
        userCards: List<UserCardVariant>,
        merchant: String,
        originalAmount: Double,
        nowMillis: Long = System.currentTimeMillis()
    ): List<DiscountEvaluation> {
        val merchantOffers = getActiveOffers(nowMillis).filter {
            it.merchant.equals(merchant, ignoreCase = true)
        }
        val results = mutableListOf<DiscountEvaluation>()
        for (card in userCards) {
            for (offer in merchantOffers) {
                if (cardMatchesOffer(card, offer)) {
                    results.add(evaluateOffer(card, offer, originalAmount))
                }
            }
        }
        return results.sortedWith(
            compareByDescending<DiscountEvaluation> { it.eligible }
                .thenBy { it.finalPayable }
                .thenByDescending { it.discountAmount }
        )
    }

    fun findBestDiscountForItem(
        userCards: List<UserCardVariant>,
        merchantName: String,
        estimatedCost: Double
    ): DiscountEvaluation? {
        if (merchantName.isBlank() || estimatedCost <= 0.0 || userCards.isEmpty()) return null
        val matchedMerchant = supportedMerchants.firstOrNull {
            merchantName.contains(it, ignoreCase = true)
        } ?: return null
        return compareCardsForMerchant(userCards, matchedMerchant, estimatedCost)
            .firstOrNull { it.eligible }
    }

    /**
     * Safe-to-Spend Calculation (PRD 5.3):
     * Available funds - remaining essential expenses - reserved savings - contingency reserves - other committed actual discretionary expenses.
     * Prevents double-counting essential expenses that have already been recorded as actual.
     */
    fun calculateSafeToSpend(
        profile: UserProfile,
        expenses: List<ExpenseRecord>
    ): SafeToSpendSummary {
        val actualExpenses = expenses.filter { !it.planned }
        val plannedExpenses = expenses.filter { it.planned }

        val actualEssentialSpent = actualExpenses
            .filter { it.category == ExpenseCategory.ESSENTIAL.key }
            .sumOf { it.finalAmount }

        val remainingEssentialReserved = max(0.0, profile.essentialExpensesMonthly - actualEssentialSpent)

        val actualDiscretionarySpent = actualExpenses
            .filter {
                it.category != ExpenseCategory.ESSENTIAL.key &&
                    it.category != ExpenseCategory.SAVINGS.key &&
                    it.category != ExpenseCategory.CONTINGENCY.key
            }
            .sumOf { it.finalAmount }

        val totalActualSpent = actualExpenses.sumOf { it.finalAmount }
        val plannedTotal = plannedExpenses.sumOf { it.finalAmount }

        val rawSafeToSpend = profile.monthlyIncome -
            actualEssentialSpent -
            remainingEssentialReserved -
            profile.reservedSavingsMonthly -
            profile.contingencyReserve -
            actualDiscretionarySpent

        val safeToSpend = max(0.0, rawSafeToSpend)
        val safeAfterPlanned = rawSafeToSpend - plannedTotal

        val budgetDenominator = if (profile.monthlyBudgetLimit > 0.0) profile.monthlyBudgetLimit else max(1.0, profile.monthlyIncome)
        val budgetUsedRatio = (totalActualSpent / budgetDenominator).toFloat().coerceIn(0f, 1.5f)

        val cur = profile.currency
        val assumptions = listOf(
            "User-tracked estimate only (not a verified bank balance).",
            "Monthly income: ${formatCurrency(profile.monthlyIncome, cur)}",
            "Essentials paid (${formatCurrency(actualEssentialSpent, cur)}) + remaining essential reserve (${formatCurrency(remainingEssentialReserved, cur)}) — no double counting.",
            "Protected savings (${formatCurrency(profile.reservedSavingsMonthly, cur)}) & contingency reserve (${formatCurrency(profile.contingencyReserve, cur)}).",
            "Actual discretionary spent: ${formatCurrency(actualDiscretionarySpent, cur)}; Planned upcoming: ${formatCurrency(plannedTotal, cur)}."
        )

        return SafeToSpendSummary(
            availableIncome = profile.monthlyIncome,
            actualEssentialSpent = actualEssentialSpent,
            remainingEssentialReserved = remainingEssentialReserved,
            reservedSavings = profile.reservedSavingsMonthly,
            contingencyReserve = profile.contingencyReserve,
            actualDiscretionarySpent = actualDiscretionarySpent,
            plannedExpensesTotal = plannedTotal,
            totalActualSpent = totalActualSpent,
            safeToSpend = safeToSpend,
            safeAfterPlanned = safeAfterPlanned,
            budgetUsedRatio = budgetUsedRatio,
            assumptions = assumptions
        )
    }

    /**
     * Rolls up allocated budgets, actual/planned expenses, and saved wishlist estimates
     * across every saved lifestyle collection without double-counting shared categories.
     */
    fun buildCollectionAllocationBreakdown(
        collections: List<UserCollection>,
        savedItems: List<SavedContentItem>,
        expenses: List<ExpenseRecord>,
        budgets: List<CategoryBudget>
    ): List<CollectionAllocationSlice> {
        val activeItems = savedItems.filter { !it.archived }
        val itemToCollectionId = activeItems.associate { it.id to it.primaryCollectionId }

        val effectiveCollections = if (collections.isNotEmpty()) {
            collections
        } else {
            listOf(
                CoreCategory.TRAVEL,
                CoreCategory.FOOD_RECIPES,
                CoreCategory.FASHION_SHOPPING,
                CoreCategory.MOVIES,
                CoreCategory.STREET_FOOD,
                CoreCategory.WELLNESS
            ).map { cat ->
                UserCollection(
                    id = "core_${cat.key.lowercase()}",
                    name = cat.displayName,
                    categoryKey = cat.key,
                    coreCollection = true
                )
            }
        }

        val budgetByExpenseCategory = budgets.associate { it.category to it.allocatedAmount }

        // Group collections by their mapped expenseCategory so budgets & unlinked expenses are never double-counted
        val collectionsByExpenseCategory = effectiveCollections.groupBy {
            CoreCategory.fromKey(it.categoryKey).expenseCategory
        }

        // First assign expenses that explicitly link to a saved item -> that item's collection
        val linkedActualByCol = mutableMapOf<String, Double>()
        val linkedPlannedByCol = mutableMapOf<String, Double>()
        val unlinkedExpenses = mutableListOf<ExpenseRecord>()

        expenses.forEach { exp ->
            val targetColId = exp.linkedItemId.takeIf { it.isNotBlank() }?.let { itemToCollectionId[it] }
            if (targetColId != null && effectiveCollections.any { it.id == targetColId }) {
                if (exp.planned) {
                    linkedPlannedByCol[targetColId] = (linkedPlannedByCol[targetColId] ?: 0.0) + exp.finalAmount
                } else {
                    linkedActualByCol[targetColId] = (linkedActualByCol[targetColId] ?: 0.0) + exp.finalAmount
                }
            } else {
                unlinkedExpenses.add(exp)
            }
        }

        // Distribute unlinked expenses to the primary (core or first) collection for that expense category
        val unlinkedActualByCol = mutableMapOf<String, Double>()
        val unlinkedPlannedByCol = mutableMapOf<String, Double>()
        unlinkedExpenses.forEach { exp ->
            val group = collectionsByExpenseCategory[exp.category].orEmpty()
            val recipient = group.firstOrNull { it.coreCollection } ?: group.firstOrNull()
            if (recipient != null) {
                if (exp.planned) {
                    unlinkedPlannedByCol[recipient.id] = (unlinkedPlannedByCol[recipient.id] ?: 0.0) + exp.finalAmount
                } else {
                    unlinkedActualByCol[recipient.id] = (unlinkedActualByCol[recipient.id] ?: 0.0) + exp.finalAmount
                }
            }
        }

        val slices = effectiveCollections.map { col ->
            val expCat = CoreCategory.fromKey(col.categoryKey).expenseCategory
            val colItems = activeItems.filter { item ->
                item.primaryCollectionId == col.id ||
                    (item.primaryCollectionId.isBlank() && item.primaryCategory.equals(col.categoryKey, ignoreCase = true))
            }
            val wishlistEstimate = colItems.sumOf { it.estimatedCost.coerceAtLeast(0.0) }

            val siblings = collectionsByExpenseCategory[expCat].orEmpty()
            val categoryCap = budgetByExpenseCategory[expCat] ?: 0.0
            val allocated = when {
                categoryCap <= 0.0 -> 0.0
                siblings.size <= 1 -> categoryCap
                else -> {
                    val primaryRecipient = siblings.firstOrNull { it.coreCollection } ?: siblings.first()
                    if (primaryRecipient.id == col.id) categoryCap else 0.0
                }
            }

            val actual = (linkedActualByCol[col.id] ?: 0.0) + (unlinkedActualByCol[col.id] ?: 0.0)
            val planned = (linkedPlannedByCol[col.id] ?: 0.0) + (unlinkedPlannedByCol[col.id] ?: 0.0)

            CollectionAllocationSlice(
                collectionId = col.id,
                collectionName = col.name.ifBlank { CoreCategory.fromKey(col.categoryKey).displayName },
                categoryKey = col.categoryKey,
                expenseCategoryKey = expCat,
                savedItemsCount = colItems.size,
                savedWishlistEstimate = wishlistEstimate,
                allocatedBudget = allocated,
                actualSpent = actual,
                plannedSpent = planned
            )
        }

        return slices.sortedWith(
            compareByDescending<CollectionAllocationSlice> {
                max(it.allocatedBudget, max(it.totalTrackedSpend, it.savedWishlistEstimate))
            }.thenByDescending { it.savedItemsCount }
        )
    }

    fun generateMoneySavingAlerts(
        profile: UserProfile,
        summary: SafeToSpendSummary,
        expenses: List<ExpenseRecord>,
        budgets: List<CategoryBudget>,
        savedItems: List<SavedContentItem>
    ): List<MoneySavingAlert> {
        val alerts = mutableListOf<MoneySavingAlert>()
        val cur = profile.currency

        if (summary.safeAfterPlanned < 0.0) {
            alerts.add(
                MoneySavingAlert(
                    id = "safe_to_spend_breach",
                    title = "Planned expenses exceed Safe-to-Spend",
                    detail = "Your upcoming plans exceed available discretionary funds by ${formatCurrency(-summary.safeAfterPlanned, cur)}. Consider postponing non-essential plans or using the AI Contingency Planner.",
                    severity = "WARNING"
                )
            )
        }

        if (profile.monthlyBudgetLimit > 0.0 && summary.totalActualSpent > profile.monthlyBudgetLimit * 0.85) {
            val pct = ((summary.totalActualSpent / profile.monthlyBudgetLimit) * 100).roundToLong()
            alerts.add(
                MoneySavingAlert(
                    id = "monthly_budget_cap",
                    title = "Monthly budget at $pct%",
                    detail = "You have spent ${formatCurrency(summary.totalActualSpent, cur)} of your ${formatCurrency(profile.monthlyBudgetLimit, cur)} limit. Pause impulse buys to protect savings.",
                    severity = "WARNING"
                )
            )
        }

        val actualByCat = expenses.filter { !it.planned }
            .groupBy { it.category }
            .mapValues { (_, list) -> list.sumOf { it.finalAmount } }

        budgets.forEach { budget ->
            if (budget.allocatedAmount > 0.0) {
                val spent = actualByCat[budget.category] ?: 0.0
                if (spent >= budget.allocatedAmount * 0.85) {
                    val label = ExpenseCategory.fromKey(budget.category).label
                    alerts.add(
                        MoneySavingAlert(
                            id = "cat_${budget.category}",
                            title = "$label budget nearly reached",
                            detail = "${formatCurrency(spent, cur)} spent out of ${formatCurrency(budget.allocatedAmount, cur)} allocated.",
                            severity = "WARNING"
                        )
                    )
                }
            }
        }

        // Duplicate purchase awareness
        val duplicatePurchaseTitles = expenses
            .groupBy { it.title.trim().lowercase() }
            .filter { it.key.isNotBlank() && it.value.size > 1 }
        if (duplicatePurchaseTitles.isNotEmpty()) {
            val sampleTitle = duplicatePurchaseTitles.values.first().first().title
            alerts.add(
                MoneySavingAlert(
                    id = "dup_purchase",
                    title = "Possible duplicate purchase noticed",
                    detail = "\"$sampleTitle\" appears multiple times in your expenses. Verify before confirming planned purchases.",
                    severity = "TIP"
                )
            )
        }

        // Saved recipe home-cook money saver tip
        val recipeCount = savedItems.count { it.primaryCategory == "FOOD_RECIPES" }
        val foodSpend = (actualByCat["FOOD"] ?: 0.0) + (actualByCat["STREET_FOOD"] ?: 0.0)
        if (recipeCount > 0 && foodSpend > 2500.0) {
            alerts.add(
                MoneySavingAlert(
                    id = "cook_saved_recipes",
                    title = "Cook from your $recipeCount saved recipes",
                    detail = "Preparing 2 saved recipes at home this week can cut dining spend while using your saved inspiration.",
                    severity = "TIP"
                )
            )
        }

        return alerts
    }

    fun detectCalendarConflicts(events: List<LifeCalendarEvent>): Set<String> {
        val conflictIds = mutableSetOf<String>()
        val grouped = events.filter { !it.completed && it.timeSlot.isNotBlank() }
            .groupBy { "${it.dateIso}|${it.timeSlot.trim().lowercase()}" }
        grouped.values.filter { it.size > 1 }.forEach { list ->
            list.forEach { conflictIds.add(it.id) }
        }
        return conflictIds
    }

    fun computeContentHash(url: String, text: String): String {
        val normalized = "${url.trim().lowercase()}|${text.trim().lowercase().take(240)}"
        val digest = MessageDigest.getInstance("SHA-256").digest(normalized.toByteArray())
        return digest.take(16).joinToString("") { "%02x".format(it) }
    }

    fun findPotentialDuplicate(
        existingItems: List<SavedContentItem>,
        sourceUrl: String,
        title: String,
        contentHash: String
    ): SavedContentItem? {
        val normUrl = sourceUrl.trim().lowercase()
        val normTitle = title.trim().lowercase()
        return existingItems.firstOrNull { item ->
            (normUrl.isNotBlank() && item.sourceUrl.trim().lowercase() == normUrl) ||
                (contentHash.isNotBlank() && item.contentHash == contentHash) ||
                (normTitle.length >= 6 && item.title.trim().lowercase() == normTitle)
        }
    }

    fun redactSensitiveInfo(raw: String): String {
        return raw
            .replace(Regex("\\b\\d{12,19}\\b"), "[REDACTED-CARD]")
            .replace(Regex("(?i)(cvv|pin|otp)\\s*[:=]?\\s*\\d{3,6}"), "[REDACTED-SECRET]")
            .replace(Regex("\\b[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}\\b"), "[REDACTED-EMAIL]")
            .replace(Regex("\\b(?:\\+?91[-\\s]?)?[6-9]\\d{9}\\b"), "[REDACTED-PHONE]")
    }

    fun formatCurrency(amount: Double, currencyCode: String = "INR"): String {
        val symbol = when (currencyCode.uppercase()) {
            "USD" -> "$"
            "EUR" -> "€"
            "GBP" -> "£"
            else -> "₹"
        }
        val locale = if (currencyCode.equals("INR", ignoreCase = true)) {
            Locale.forLanguageTag("en-IN")
        } else {
            Locale.US
        }
        val formatter = NumberFormat.getNumberInstance(locale).apply {
            maximumFractionDigits = 0
            minimumFractionDigits = 0
        }
        val prefix = if (amount < 0) "-" else ""
        return "$prefix$symbol${formatter.format(kotlin.math.abs(amount).roundToLong())}"
    }

    fun todayIso(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    const val MONTH_KEY_ALL = "ALL"

    fun monthKeyFromMillis(millis: Long): String {
        val safeMillis = if (millis > 0L) millis else System.currentTimeMillis()
        return SimpleDateFormat("yyyy-MM", Locale.US).format(Date(safeMillis))
    }

    fun currentMonthKey(): String = monthKeyFromMillis(System.currentTimeMillis())

    fun formatMonthLabel(monthKey: String): String {
        if (monthKey == MONTH_KEY_ALL) return "All Time"
        return try {
            val parsed = SimpleDateFormat("yyyy-MM", Locale.US).parse(monthKey) ?: return monthKey
            SimpleDateFormat("MMM yyyy", Locale.US).format(parsed)
        } catch (_: Exception) {
            monthKey
        }
    }

    fun availableMonthKeys(expenses: List<ExpenseRecord>): List<String> {
        val current = currentMonthKey()
        val distinct = expenses
            .map { monthKeyFromMillis(it.expenseDateMillis) }
            .plus(current)
            .distinct()
            .sortedDescending()
        return distinct + MONTH_KEY_ALL
    }

    fun filterExpensesForMonth(expenses: List<ExpenseRecord>, monthKey: String): List<ExpenseRecord> {
        if (monthKey == MONTH_KEY_ALL) return expenses
        return expenses.filter { monthKeyFromMillis(it.expenseDateMillis) == monthKey }
    }
}

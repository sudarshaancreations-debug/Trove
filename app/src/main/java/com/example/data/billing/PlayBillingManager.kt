package com.example.data.billing

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import com.android.billingclient.api.AcknowledgePurchaseParams
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.PurchasesUpdatedListener
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import com.example.data.model.TrovePlanTier
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.security.MessageDigest
import kotlin.coroutines.resume

/**
 * Google Play Console subscription product configuration for Trove.
 *
 * Create these subscription product IDs in Google Play Console under:
 * Monetize with Play -> Products -> Subscriptions (for applicationId `com.aistudio.trove.xmkqvr`):
 *   1. `trove_plus_monthly` (Monthly auto-renewing base plan)
 *   2. `trove_plus_yearly`  (Yearly auto-renewing base plan)
 *
 * Alternatively, if you publish a single subscription product `trove_plus` with monthly & yearly
 * base plans (ISO billing periods P1M / P1Y), PlayBillingManager automatically maps both layouts.
 */
object PlayBillingConfig {
    const val PRODUCT_PLUS_MONTHLY = "trove_plus_monthly"
    const val PRODUCT_PLUS_YEARLY = "trove_plus_yearly"
    const val PRODUCT_PLUS_UNIFIED = "trove_plus"

    val ALL_SUBSCRIPTION_PRODUCT_IDS: List<String> = listOf(
        PRODUCT_PLUS_MONTHLY,
        PRODUCT_PLUS_YEARLY,
        PRODUCT_PLUS_UNIFIED
    )
}

data class PlayOfferOption(
    val tier: TrovePlanTier,
    val productId: String,
    val basePlanId: String,
    val offerToken: String,
    val formattedRecurringPrice: String,
    val billingPeriodLabel: String,
    val introOrTrialLabel: String?,
    val productDetails: ProductDetails
) {
    val displayPriceLabel: String
        get() = "$formattedRecurringPrice / $billingPeriodLabel"
}

data class ActivePlaySubscription(
    val tier: TrovePlanTier,
    val productId: String,
    val purchaseToken: String,
    val autoRenewing: Boolean,
    val acknowledged: Boolean
)

data class PlayBillingUiState(
    val isConnecting: Boolean = false,
    val isConnected: Boolean = false,
    val playBillingSupported: Boolean = true,
    val isStoreReady: Boolean = false,
    val isPurchaseInFlight: Boolean = false,
    val availableOffers: Map<TrovePlanTier, PlayOfferOption> = emptyMap(),
    val activeSubscription: ActivePlaySubscription? = null,
    val hasPendingPurchase: Boolean = false,
    val statusMessage: String? = null
)

class PlayBillingManager(
    context: Context,
    private val scope: CoroutineScope,
    private val onVerifiedEntitlementChanged: (TrovePlanTier, Boolean) -> Unit
) {
    private val appContext = context.applicationContext

    private val _state = MutableStateFlow(PlayBillingUiState(isConnecting = true))
    val state: StateFlow<PlayBillingUiState> = _state.asStateFlow()

    @Volatile
    private var lastAttemptedTier: TrovePlanTier? = null

    private val purchasesUpdatedListener = PurchasesUpdatedListener { billingResult, purchases ->
        _state.update { it.copy(isPurchaseInFlight = false) }
        when (billingResult.responseCode) {
            BillingClient.BillingResponseCode.OK -> {
                if (!purchases.isNullOrEmpty()) {
                    scope.launch {
                        processPurchases(purchases, isRestore = false)
                    }
                }
            }

            BillingClient.BillingResponseCode.USER_CANCELED -> {
                _state.update { it.copy(statusMessage = "Purchase canceled.") }
            }

            BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED -> {
                _state.update { it.copy(statusMessage = "You already own this subscription. Restoring your plan...") }
                scope.launch { refreshActivePurchases(isRestore = true) }
            }

            BillingClient.BillingResponseCode.BILLING_UNAVAILABLE -> {
                _state.update {
                    it.copy(
                        playBillingSupported = false,
                        statusMessage = "Google Play Billing is unavailable on this device."
                    )
                }
            }

            else -> {
                val friendly = friendlyBillingError(billingResult.responseCode)
                Log.w(TAG, "Purchase update failed with code=${billingResult.responseCode}")
                _state.update { it.copy(statusMessage = friendly) }
            }
        }
    }

    private val billingClient: BillingClient = BillingClient.newBuilder(appContext)
        .setListener(purchasesUpdatedListener)
        .enablePendingPurchases(
            PendingPurchasesParams.newBuilder()
                .enableOneTimeProducts()
                .enablePrepaidPlans()
                .build()
        )
        .enableAutoServiceReconnection()
        .build()

    fun startConnection() {
        if (billingClient.isReady) {
            scope.launch {
                querySubscriptionCatalog()
                refreshActivePurchases(isRestore = false)
            }
            return
        }

        _state.update { it.copy(isConnecting = true) }
        billingClient.startConnection(object : BillingClientStateListener {
            override fun onBillingSetupFinished(billingResult: BillingResult) {
                if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                    _state.update {
                        it.copy(
                            isConnecting = false,
                            isConnected = true,
                            playBillingSupported = true
                        )
                    }
                    scope.launch {
                        querySubscriptionCatalog()
                        refreshActivePurchases(isRestore = false)
                    }
                } else {
                    val supported = billingResult.responseCode != BillingClient.BillingResponseCode.BILLING_UNAVAILABLE &&
                        billingResult.responseCode != BillingClient.BillingResponseCode.FEATURE_NOT_SUPPORTED
                    Log.w(TAG, "Billing setup did not succeed: code=${billingResult.responseCode}")
                    _state.update {
                        it.copy(
                            isConnecting = false,
                            isConnected = false,
                            playBillingSupported = supported
                        )
                    }
                }
            }

            override fun onBillingServiceDisconnected() {
                // Automatic service reconnection is enabled on BillingClient; reflect state cleanly.
                _state.update { it.copy(isConnected = false) }
            }
        })
    }

    fun clearStatusMessage() {
        _state.update { it.copy(statusMessage = null) }
    }

    fun refreshOnResume() {
        if (billingClient.isReady) {
            scope.launch {
                if (_state.value.availableOffers.isEmpty()) {
                    querySubscriptionCatalog()
                }
                refreshActivePurchases(isRestore = false)
            }
        } else if (!_state.value.isConnecting) {
            startConnection()
        }
    }

    fun restorePurchases() {
        if (!billingClient.isReady) {
            _state.update { it.copy(statusMessage = "Connecting to Google Play...") }
            startConnection()
            return
        }
        scope.launch {
            _state.update { it.copy(statusMessage = "Checking Google Play for active subscriptions...") }
            querySubscriptionCatalog()
            refreshActivePurchases(isRestore = true)
        }
    }

    fun launchSubscriptionPurchase(
        activity: Activity,
        tier: TrovePlanTier,
        firebaseUid: String
    ): Boolean {
        if (!tier.isPaid) {
            openManageSubscriptions(activity)
            return true
        }

        val offer = _state.value.availableOffers[tier]
        if (!billingClient.isReady || offer == null) {
            _state.update {
                it.copy(
                    statusMessage = "Live Google Play product '${expectedProductIdFor(tier)}' is not published in Play Console yet."
                )
            }
            return false
        }

        val currentActive = _state.value.activeSubscription
        if (currentActive != null && currentActive.tier == tier) {
            _state.update { it.copy(statusMessage = "You are already subscribed to ${tier.displayName}.") }
            return true
        }

        lastAttemptedTier = tier

        val productParams = BillingFlowParams.ProductDetailsParams.newBuilder()
            .setProductDetails(offer.productDetails)
            .setOfferToken(offer.offerToken)
            .build()

        val flowBuilder = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(listOf(productParams))
            .setObfuscatedAccountId(obfuscateUserId(firebaseUid))

        if (currentActive != null && currentActive.purchaseToken.isNotBlank()) {
            val replacementMode = if (tier == TrovePlanTier.PLUS_YEARLY) {
                BillingFlowParams.SubscriptionUpdateParams.ReplacementMode.CHARGE_PRORATED_PRICE
            } else {
                BillingFlowParams.SubscriptionUpdateParams.ReplacementMode.DEFERRED
            }
            flowBuilder.setSubscriptionUpdateParams(
                BillingFlowParams.SubscriptionUpdateParams.newBuilder()
                    .setOldPurchaseToken(currentActive.purchaseToken)
                    .setSubscriptionReplacementMode(replacementMode)
                    .build()
            )
        }

        _state.update { it.copy(isPurchaseInFlight = true, statusMessage = null) }
        val launchResult = billingClient.launchBillingFlow(activity, flowBuilder.build())
        if (launchResult.responseCode != BillingClient.BillingResponseCode.OK) {
            _state.update {
                it.copy(
                    isPurchaseInFlight = false,
                    statusMessage = friendlyBillingError(launchResult.responseCode)
                )
            }
            return false
        }
        return true
    }

    fun openManageSubscriptions(context: Context) {
        val activeProductId = _state.value.activeSubscription?.productId
        val uriBuilder = Uri.parse("https://play.google.com/store/account/subscriptions").buildUpon()
            .appendQueryParameter("package", appContext.packageName)
        if (!activeProductId.isNullOrBlank()) {
            uriBuilder.appendQueryParameter("sku", activeProductId)
        }
        val intent = Intent(Intent.ACTION_VIEW, uriBuilder.build()).apply {
            if (context !is Activity) {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }
        runCatching { context.startActivity(intent) }.onFailure {
            _state.update {
                it.copy(statusMessage = "Open Google Play Store -> Payments & subscriptions to manage your plan.")
            }
        }
    }

    fun endConnection() {
        runCatching { billingClient.endConnection() }
    }

    private suspend fun querySubscriptionCatalog() {
        val productList = PlayBillingConfig.ALL_SUBSCRIPTION_PRODUCT_IDS.map { productId ->
            QueryProductDetailsParams.Product.newBuilder()
                .setProductId(productId)
                .setProductType(BillingClient.ProductType.SUBS)
                .build()
        }
        val params = QueryProductDetailsParams.newBuilder()
            .setProductList(productList)
            .build()

        val (result, detailsList) = withContext(Dispatchers.IO) {
            suspendCancellableCoroutine<Pair<BillingResult, List<ProductDetails>>> { cont ->
                billingClient.queryProductDetailsAsync(params) { billingResult, queryResult ->
                    if (cont.isActive) {
                        cont.resume(billingResult to queryResult.productDetailsList)
                    }
                }
            }
        }

        if (result.responseCode != BillingClient.BillingResponseCode.OK) {
            Log.w(TAG, "Product details query returned code=${result.responseCode}")
            return
        }

        val mapped = linkedMapOf<TrovePlanTier, PlayOfferOption>()
        detailsList.forEach { details ->
            val offers = details.subscriptionOfferDetails.orEmpty()
            when (details.productId) {
                PlayBillingConfig.PRODUCT_PLUS_MONTHLY -> {
                    pickBestOffer(details, offers, TrovePlanTier.PLUS_MONTHLY)?.let {
                        mapped[TrovePlanTier.PLUS_MONTHLY] = it
                    }
                }

                PlayBillingConfig.PRODUCT_PLUS_YEARLY -> {
                    pickBestOffer(details, offers, TrovePlanTier.PLUS_YEARLY)?.let {
                        mapped[TrovePlanTier.PLUS_YEARLY] = it
                    }
                }

                PlayBillingConfig.PRODUCT_PLUS_UNIFIED -> {
                    if (!mapped.containsKey(TrovePlanTier.PLUS_MONTHLY)) {
                        val monthlyOffers = offers.filter { isMonthlyOffer(it) }
                        pickBestOffer(details, monthlyOffers, TrovePlanTier.PLUS_MONTHLY)?.let {
                            mapped[TrovePlanTier.PLUS_MONTHLY] = it
                        }
                    }
                    if (!mapped.containsKey(TrovePlanTier.PLUS_YEARLY)) {
                        val yearlyOffers = offers.filter { isYearlyOffer(it) }
                        pickBestOffer(details, yearlyOffers, TrovePlanTier.PLUS_YEARLY)?.let {
                            mapped[TrovePlanTier.PLUS_YEARLY] = it
                        }
                    }
                }
            }
        }

        _state.update {
            it.copy(
                availableOffers = mapped,
                isStoreReady = mapped.isNotEmpty()
            )
        }
    }

    private suspend fun refreshActivePurchases(isRestore: Boolean) {
        val params = QueryPurchasesParams.newBuilder()
            .setProductType(BillingClient.ProductType.SUBS)
            .build()

        val (result, purchases) = withContext(Dispatchers.IO) {
            suspendCancellableCoroutine<Pair<BillingResult, List<Purchase>>> { cont ->
                billingClient.queryPurchasesAsync(params) { billingResult, purchaseList ->
                    if (cont.isActive) {
                        cont.resume(billingResult to purchaseList)
                    }
                }
            }
        }

        if (result.responseCode != BillingClient.BillingResponseCode.OK) {
            if (isRestore) {
                _state.update { it.copy(statusMessage = friendlyBillingError(result.responseCode)) }
            }
            return
        }

        processPurchases(purchases, isRestore = isRestore)
    }

    private suspend fun processPurchases(purchases: List<Purchase>, isRestore: Boolean) {
        var foundPending = false
        var bestActive: ActivePlaySubscription? = null

        for (purchase in purchases) {
            when (purchase.purchaseState) {
                Purchase.PurchaseState.PENDING -> {
                    foundPending = true
                }

                Purchase.PurchaseState.PURCHASED -> {
                    val tier = resolveTierFromPurchase(purchase) ?: continue
                    val acknowledged = if (purchase.isAcknowledged) {
                        true
                    } else {
                        acknowledgePurchaseToken(purchase.purchaseToken)
                    }
                    if (!acknowledged) {
                        _state.update {
                            it.copy(
                                statusMessage = "Purchase received, waiting to confirm with Google Play. Please tap Restore Purchases shortly."
                            )
                        }
                        continue
                    }

                    val candidate = ActivePlaySubscription(
                        tier = tier,
                        productId = purchase.products.firstOrNull().orEmpty(),
                        purchaseToken = purchase.purchaseToken,
                        autoRenewing = purchase.isAutoRenewing,
                        acknowledged = true
                    )
                    if (bestActive == null || candidate.tier == TrovePlanTier.PLUS_YEARLY) {
                        bestActive = candidate
                    }
                }
            }
        }

        _state.update { current ->
            current.copy(
                activeSubscription = bestActive,
                hasPendingPurchase = foundPending,
                statusMessage = when {
                    bestActive != null && isRestore -> "Restored ${bestActive.tier.displayName} from Google Play."
                    bestActive != null -> "Subscribed to ${bestActive.tier.displayName} via Google Play."
                    foundPending -> "Payment pending confirmation in Google Play. Access will unlock automatically once confirmed."
                    isRestore -> "No active Google Play subscriptions found for this account."
                    else -> current.statusMessage
                }
            )
        }

        if (bestActive != null) {
            onVerifiedEntitlementChanged(bestActive.tier, true)
        } else if (_state.value.isStoreReady && !foundPending) {
            // Only downgrade to FREE when Google Play catalog is live and confirms zero active subscriptions.
            onVerifiedEntitlementChanged(TrovePlanTier.FREE, false)
        }
    }

    private suspend fun acknowledgePurchaseToken(purchaseToken: String): Boolean {
        val params = AcknowledgePurchaseParams.newBuilder()
            .setPurchaseToken(purchaseToken)
            .build()
        val ackResult = withContext(Dispatchers.IO) {
            suspendCancellableCoroutine<BillingResult> { cont ->
                billingClient.acknowledgePurchase(params) { billingResult ->
                    if (cont.isActive) {
                        cont.resume(billingResult)
                    }
                }
            }
        }
        if (ackResult.responseCode != BillingClient.BillingResponseCode.OK) {
            Log.w(TAG, "Failed to acknowledge purchase: code=${ackResult.responseCode}")
            return false
        }
        return true
    }

    private fun resolveTierFromPurchase(purchase: Purchase): TrovePlanTier? {
        val products = purchase.products
        return when {
            products.contains(PlayBillingConfig.PRODUCT_PLUS_YEARLY) -> TrovePlanTier.PLUS_YEARLY
            products.contains(PlayBillingConfig.PRODUCT_PLUS_MONTHLY) -> TrovePlanTier.PLUS_MONTHLY
            products.contains(PlayBillingConfig.PRODUCT_PLUS_UNIFIED) -> {
                lastAttemptedTier?.takeIf { it.isPaid } ?: TrovePlanTier.PLUS_MONTHLY
            }

            else -> null
        }
    }

    private fun pickBestOffer(
        details: ProductDetails,
        offers: List<ProductDetails.SubscriptionOfferDetails>,
        tier: TrovePlanTier
    ): PlayOfferOption? {
        if (offers.isEmpty()) return null
        // Prefer an offer with a free trial / intro price if eligible, otherwise fall back to base plan.
        val chosen = offers.firstOrNull { offer ->
            offer.pricingPhases.pricingPhaseList.size > 1
        } ?: offers.first()

        val phases = chosen.pricingPhases.pricingPhaseList
        if (phases.isEmpty()) return null

        val recurringPhase = phases.last()
        val introPhase = if (phases.size > 1) phases.first() else null
        val introLabel = introPhase?.let { phase ->
            when {
                phase.priceAmountMicros == 0L -> "${humanizeBillingPeriod(phase.billingPeriod)} free trial"
                else -> "Intro ${phase.formattedPrice} for ${humanizeBillingPeriod(phase.billingPeriod)}"
            }
        }

        val periodLabel = when {
            recurringPhase.billingPeriod.contains("Y", ignoreCase = true) -> "yr"
            recurringPhase.billingPeriod.contains("M", ignoreCase = true) -> "mo"
            recurringPhase.billingPeriod.contains("W", ignoreCase = true) -> "wk"
            else -> if (tier == TrovePlanTier.PLUS_YEARLY) "yr" else "mo"
        }

        return PlayOfferOption(
            tier = tier,
            productId = details.productId,
            basePlanId = chosen.basePlanId,
            offerToken = chosen.offerToken,
            formattedRecurringPrice = recurringPhase.formattedPrice,
            billingPeriodLabel = periodLabel,
            introOrTrialLabel = introLabel,
            productDetails = details
        )
    }

    private fun isMonthlyOffer(offer: ProductDetails.SubscriptionOfferDetails): Boolean {
        val baseId = offer.basePlanId.lowercase()
        val period = offer.pricingPhases.pricingPhaseList.lastOrNull()?.billingPeriod.orEmpty()
        return baseId.contains("month") || period.equals("P1M", ignoreCase = true)
    }

    private fun isYearlyOffer(offer: ProductDetails.SubscriptionOfferDetails): Boolean {
        val baseId = offer.basePlanId.lowercase()
        val period = offer.pricingPhases.pricingPhaseList.lastOrNull()?.billingPeriod.orEmpty()
        return baseId.contains("year") || baseId.contains("annual") || period.equals("P1Y", ignoreCase = true)
    }

    private fun humanizeBillingPeriod(isoPeriod: String): String = when (isoPeriod.uppercase()) {
        "P3D" -> "3-day"
        "P7D", "P1W" -> "7-day"
        "P14D", "P2W" -> "14-day"
        "P1M" -> "1-month"
        "P3M" -> "3-month"
        "P1Y" -> "1-year"
        else -> isoPeriod
    }

    private fun expectedProductIdFor(tier: TrovePlanTier): String = when (tier) {
        TrovePlanTier.PLUS_MONTHLY -> PlayBillingConfig.PRODUCT_PLUS_MONTHLY
        TrovePlanTier.PLUS_YEARLY -> PlayBillingConfig.PRODUCT_PLUS_YEARLY
        TrovePlanTier.FREE -> ""
    }

    private fun obfuscateUserId(uid: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(uid.toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }.take(64)
    }

    private fun friendlyBillingError(responseCode: Int): String = when (responseCode) {
        BillingClient.BillingResponseCode.SERVICE_UNAVAILABLE,
        BillingClient.BillingResponseCode.NETWORK_ERROR -> "Could not reach Google Play. Check your internet connection and try again."
        BillingClient.BillingResponseCode.BILLING_UNAVAILABLE -> "Google Play Billing is unavailable on this device."
        BillingClient.BillingResponseCode.ITEM_UNAVAILABLE -> "This subscription is not available for purchase in your region yet."
        BillingClient.BillingResponseCode.DEVELOPER_ERROR -> "Subscription product setup is pending in Google Play Console."
        else -> "Google Play could not complete the request. Please try again."
    }

    companion object {
        private const val TAG = "PlayBillingManager"
    }
}

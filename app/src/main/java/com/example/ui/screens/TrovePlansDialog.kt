package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.BuildConfig
import com.example.data.billing.PlayBillingConfig
import com.example.data.billing.PlayBillingUiState
import com.example.data.model.SubscriptionPolicy
import com.example.data.model.SubscriptionQuota
import com.example.data.model.TrovePlanTier
import com.example.ui.components.ElectricLemonButton
import com.example.ui.components.PorcelainCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.LocalTroveColors

@Composable
fun PlanUsageSummaryCard(
    quota: SubscriptionQuota,
    currency: String,
    onOpenPlans: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tc = LocalTroveColors.current
    val norm = quota.normalizedForNow()
    val tier = norm.tier()

    PorcelainCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("profile_plan_usage_card"),
        containerColor = if (tier.isPaid) tc.accentSoft else tc.surface,
        onClick = onOpenPlans
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.WorkspacePremium,
                    contentDescription = null,
                    tint = tc.accentPrimary,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(Modifier.width(8.dp))
                Column {
                    Text(
                        text = tier.displayName,
                        style = MaterialTheme.typography.titleMedium,
                        color = tc.inkPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${SubscriptionPolicy.formatPlanPrice(tier, currency)} · Resets monthly (${norm.billingPeriodKey})",
                        style = MaterialTheme.typography.bodySmall,
                        color = tc.inkMuted
                    )
                }
            }
            StatusPill(
                text = if (tier.isPaid) tier.shortBadge else "Upgrade",
                backgroundColor = tc.lemon,
                contentColor = tc.lemonInk
            )
        }

        Spacer(Modifier.height(12.dp))
        QuotaBarRow(
            label = "AI Content Imports",
            used = norm.aiImportsUsedThisMonth,
            limit = tier.monthlyImportLimit
        )
        Spacer(Modifier.height(8.dp))
        QuotaBarRow(
            label = "AI Insights & Smart Search",
            used = norm.aiQueriesUsedThisMonth,
            limit = tier.monthlyQueryLimit
        )
        Spacer(Modifier.height(8.dp))
        QuotaBarRow(
            label = "Daily Fair-Use Cap",
            used = norm.aiCallsUsedToday,
            limit = tier.dailyFairUseLimit
        )
    }
}

@Composable
private fun QuotaBarRow(label: String, used: Int, limit: Int) {
    val tc = LocalTroveColors.current
    val ratio = (used.toFloat() / limit.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = tc.inkPrimary
            )
            Text(
                text = "$used / $limit",
                style = MaterialTheme.typography.labelMedium,
                color = if (ratio >= 0.9f) tc.alert else tc.accentPrimary,
                fontWeight = FontWeight.Bold
            )
        }
        LinearProgressIndicator(
            progress = { ratio },
            color = if (ratio >= 0.9f) tc.alert else tc.accentPrimary,
            trackColor = tc.card,
            modifier = Modifier
                .fillMaxWidth()
                .height(7.dp)
                .clip(RoundedCornerShape(50))
        )
    }
}

@Composable
fun TrovePlansDialog(
    quota: SubscriptionQuota,
    currency: String,
    billingState: PlayBillingUiState,
    limitReasonBanner: String? = null,
    onPurchasePlan: (TrovePlanTier) -> Unit,
    onRestorePurchases: () -> Unit,
    onManageSubscriptions: () -> Unit,
    onSimulateDebugPlan: ((TrovePlanTier) -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val tc = LocalTroveColors.current
    val norm = quota.normalizedForNow()
    val currentTier = billingState.activeSubscription?.tier ?: norm.tier()

    val monthlyOffer = billingState.availableOffers[TrovePlanTier.PLUS_MONTHLY]
    val yearlyOffer = billingState.availableOffers[TrovePlanTier.PLUS_YEARLY]

    val monthlyPriceLabel = monthlyOffer?.displayPriceLabel
        ?: SubscriptionPolicy.formatPlanPrice(TrovePlanTier.PLUS_MONTHLY, currency)
    val yearlyPriceLabel = yearlyOffer?.displayPriceLabel
        ?: SubscriptionPolicy.formatPlanPrice(TrovePlanTier.PLUS_YEARLY, currency)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = tc.surface,
            shape = RoundedCornerShape(26.dp),
            border = BorderStroke(1.dp, tc.border),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 20.dp)
                .heightIn(max = 700.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Saveyo Plans & Limits",
                            style = MaterialTheme.typography.headlineSmall,
                            color = tc.inkPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Fair monthly AI quotas with unlimited manual Taste Club & spending tracking.",
                            style = MaterialTheme.typography.bodySmall,
                            color = tc.inkMuted
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "Close plans", tint = tc.inkMuted)
                    }
                }

                // Live Google Play Billing status banner
                Surface(
                    color = if (billingState.isStoreReady) tc.successSoft else tc.card,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(
                        1.dp,
                        if (billingState.isStoreReady) tc.success.copy(alpha = 0.4f) else tc.border
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("play_billing_status_card")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (billingState.isConnecting || billingState.isPurchaseInFlight) {
                            CircularProgressIndicator(
                                strokeWidth = 2.dp,
                                color = tc.accentPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Filled.Verified,
                                contentDescription = "Google Play Billing status",
                                tint = if (billingState.isStoreReady) tc.success else tc.accentPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = when {
                                    billingState.isPurchaseInFlight -> "Processing via Google Play..."
                                    billingState.isConnecting -> "Connecting to Google Play Billing..."
                                    billingState.isStoreReady -> "Google Play Billing Connected"
                                    !billingState.playBillingSupported -> "Google Play Billing Unavailable on Device"
                                    else -> "Google Play Billing Ready for Store Products"
                                },
                                style = MaterialTheme.typography.labelLarge,
                                color = tc.inkPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = when {
                                    billingState.isStoreReady -> "Localized prices and purchases are verified through Google Play."
                                    else -> "Product IDs: ${PlayBillingConfig.PRODUCT_PLUS_MONTHLY} & ${PlayBillingConfig.PRODUCT_PLUS_YEARLY} (or unified ${PlayBillingConfig.PRODUCT_PLUS_UNIFIED})."
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = tc.inkMuted
                            )
                        }
                    }
                }

                if (!billingState.statusMessage.isNullOrBlank()) {
                    Surface(
                        color = if (billingState.hasPendingPurchase) tc.warningSoft else tc.accentSoft,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, tc.accentPrimary.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = billingState.statusMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = tc.inkPrimary,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                if (!limitReasonBanner.isNullOrBlank()) {
                    Surface(
                        color = tc.warningSoft,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, tc.warning.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = limitReasonBanner,
                            style = MaterialTheme.typography.bodySmall,
                            color = tc.inkPrimary,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                // Current Usage Breakdown
                Surface(
                    color = tc.card,
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, tc.border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Your Current Usage (${norm.billingPeriodKey})",
                            style = MaterialTheme.typography.labelLarge,
                            color = tc.inkPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        QuotaBarRow("AI Content Imports", norm.aiImportsUsedThisMonth, currentTier.monthlyImportLimit)
                        QuotaBarRow("AI Insights & Search", norm.aiQueriesUsedThisMonth, currentTier.monthlyQueryLimit)
                        QuotaBarRow("Daily Fair-Use Cap", norm.aiCallsUsedToday, currentTier.dailyFairUseLimit)
                    }
                }

                // Free Tier Card
                PlanOptionCard(
                    tier = TrovePlanTier.FREE,
                    priceLabel = SubscriptionPolicy.formatPlanPrice(TrovePlanTier.FREE, currency),
                    promoSubLabel = if (currentTier.isPaid) "Cancel anytime in Google Play to return to Free" else null,
                    badge = if (currentTier == TrovePlanTier.FREE) "CURRENT PLAN" else null,
                    perks = listOf(
                        "Unlimited manual food rankings, map pins & battles",
                        "Unlimited expense tracking & curated lists",
                        "10 AI content imports / month (screenshots & text)",
                        "5 AI insights & searches / month · 5 calls/day cap"
                    ),
                    selected = currentTier == TrovePlanTier.FREE,
                    enabled = !billingState.isPurchaseInFlight,
                    onClick = {
                        if (currentTier.isPaid) {
                            onManageSubscriptions()
                        }
                    },
                    testTag = "plan_select_free"
                )

                // Trove Plus Monthly Card
                PlanOptionCard(
                    tier = TrovePlanTier.PLUS_MONTHLY,
                    priceLabel = monthlyPriceLabel,
                    promoSubLabel = monthlyOffer?.introOrTrialLabel,
                    badge = if (currentTier == TrovePlanTier.PLUS_MONTHLY) "CURRENT PLAN" else "POPULAR",
                    perks = listOf(
                        "120 AI content imports / month (reels, videos, PDFs, receipts)",
                        "60 AI palate matches, budget plans & searches / month",
                        "20 AI calls/day fair-use cap",
                        "HD shareable story cards & full card-deal optimizer"
                    ),
                    selected = currentTier == TrovePlanTier.PLUS_MONTHLY,
                    enabled = !billingState.isPurchaseInFlight,
                    onClick = { onPurchasePlan(TrovePlanTier.PLUS_MONTHLY) },
                    testTag = "plan_select_plus_monthly"
                )

                // Trove Plus Yearly Card
                PlanOptionCard(
                    tier = TrovePlanTier.PLUS_YEARLY,
                    priceLabel = yearlyPriceLabel,
                    promoSubLabel = yearlyOffer?.introOrTrialLabel,
                    badge = if (currentTier == TrovePlanTier.PLUS_YEARLY) "CURRENT PLAN" else "SAVE 42%",
                    perks = listOf(
                        "Everything in Saveyo Plus Monthly at best annual value",
                        "120 AI imports + 60 AI insights every single month",
                        "20 AI calls/day fair-use protection"
                    ),
                    selected = currentTier == TrovePlanTier.PLUS_YEARLY,
                    enabled = !billingState.isPurchaseInFlight,
                    onClick = { onPurchasePlan(TrovePlanTier.PLUS_YEARLY) },
                    testTag = "plan_select_plus_yearly"
                )

                // Play Billing Management & Restore Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onRestorePurchases,
                        enabled = !billingState.isPurchaseInFlight,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("plan_restore_purchases")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Restore", style = MaterialTheme.typography.labelMedium)
                    }
                    OutlinedButton(
                        onClick = onManageSubscriptions,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("plan_manage_google_play")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.OpenInNew,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Manage in Play", style = MaterialTheme.typography.labelMedium)
                    }
                }

                // Strictly DEBUG-only quota tester when Play Console products are not yet published
                if (BuildConfig.DEBUG && !billingState.isStoreReady && onSimulateDebugPlan != null) {
                    Surface(
                        color = tc.card,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, tc.border),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("debug_plan_simulator_card")
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Debug Build Quota Tester (Disabled in Release)",
                                style = MaterialTheme.typography.labelMedium,
                                color = tc.inkPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Until Play Console products go live, test Free / Plus quotas locally:",
                                style = MaterialTheme.typography.labelSmall,
                                color = tc.inkMuted
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                TextButton(
                                    onClick = { onSimulateDebugPlan(TrovePlanTier.FREE) },
                                    modifier = Modifier.testTag("debug_sim_free")
                                ) { Text("Free") }
                                TextButton(
                                    onClick = { onSimulateDebugPlan(TrovePlanTier.PLUS_MONTHLY) },
                                    modifier = Modifier.testTag("debug_sim_monthly")
                                ) { Text("Plus Mo") }
                                TextButton(
                                    onClick = { onSimulateDebugPlan(TrovePlanTier.PLUS_YEARLY) },
                                    modifier = Modifier.testTag("debug_sim_yearly")
                                ) { Text("Plus Yr") }
                            }
                        }
                    }
                }

                // Required Google Play Subscription Policy Disclosure
                Text(
                    text = "Payment is charged to your Google Play account upon confirmation. Subscriptions renew automatically unless canceled at least 24 hours before the end of the current billing period in Google Play -> Payments & subscriptions.",
                    style = MaterialTheme.typography.labelSmall,
                    color = tc.inkMuted
                )

                ElectricLemonButton(
                    text = "Done",
                    icon = Icons.Filled.AutoAwesome,
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun PlanOptionCard(
    tier: TrovePlanTier,
    priceLabel: String,
    promoSubLabel: String?,
    badge: String?,
    perks: List<String>,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    val tc = LocalTroveColors.current
    Surface(
        color = if (selected) tc.accentSoft else tc.card,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) tc.accentPrimary else tc.border
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .testTag(testTag)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = tier.displayName,
                        style = MaterialTheme.typography.titleMedium,
                        color = tc.inkPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = priceLabel,
                        style = MaterialTheme.typography.titleSmall,
                        color = tc.accentPrimary,
                        fontWeight = FontWeight.ExtraBold
                    )
                    if (!promoSubLabel.isNullOrBlank()) {
                        Text(
                            text = promoSubLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = tc.success,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
                if (badge != null) {
                    StatusPill(
                        text = badge,
                        backgroundColor = if (selected) tc.accentPrimary else tc.lemon,
                        contentColor = if (selected) MaterialTheme.colorScheme.onPrimary else tc.lemonInk
                    )
                }
            }
            perks.forEach { perk ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = null,
                        tint = if (selected) tc.accentPrimary else tc.success,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = perk,
                        style = MaterialTheme.typography.bodySmall,
                        color = tc.inkPrimary
                    )
                }
            }
        }
    }
}

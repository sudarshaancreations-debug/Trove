package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class TrovePlanTier(
    val key: String,
    val displayName: String,
    val shortBadge: String,
    val monthlyImportLimit: Int,
    val monthlyQueryLimit: Int,
    val dailyFairUseLimit: Int,
    val isPaid: Boolean
) {
    FREE(
        key = "FREE",
        displayName = "Saveyo Free",
        shortBadge = "Free",
        monthlyImportLimit = 10,
        monthlyQueryLimit = 5,
        dailyFairUseLimit = 5,
        isPaid = false
    ),
    PLUS_MONTHLY(
        key = "PLUS_MONTHLY",
        displayName = "Saveyo Plus Monthly",
        shortBadge = "Plus",
        monthlyImportLimit = 120,
        monthlyQueryLimit = 60,
        dailyFairUseLimit = 20,
        isPaid = true
    ),
    PLUS_YEARLY(
        key = "PLUS_YEARLY",
        displayName = "Saveyo Plus Yearly",
        shortBadge = "Plus Annual",
        monthlyImportLimit = 120,
        monthlyQueryLimit = 60,
        dailyFairUseLimit = 20,
        isPaid = true
    );

    companion object {
        fun fromKey(raw: String?): TrovePlanTier =
            entries.firstOrNull { it.key.equals(raw, ignoreCase = true) } ?: FREE
    }
}

enum class AiQuotaBucket(val label: String) {
    IMPORT("AI Content Imports"),
    QUERY("AI Insights & Search")
}

@Keep
@IgnoreExtraProperties
data class SubscriptionQuota(
    @DocumentId val id: String = "current",
    val userId: String = "",
    val planTier: String = TrovePlanTier.FREE.key,
    val billingPeriodKey: String = SubscriptionPolicy.currentMonthKey(),
    val dailyDateKey: String = SubscriptionPolicy.currentDayKey(),
    val aiImportsUsedThisMonth: Int = 0,
    val aiQueriesUsedThisMonth: Int = 0,
    val aiCallsUsedToday: Int = 0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun tier(): TrovePlanTier = TrovePlanTier.fromKey(planTier)

    fun normalizedForNow(
        monthKey: String = SubscriptionPolicy.currentMonthKey(),
        dayKey: String = SubscriptionPolicy.currentDayKey()
    ): SubscriptionQuota {
        val resetMonth = billingPeriodKey != monthKey
        val resetDay = dailyDateKey != dayKey
        return copy(
            billingPeriodKey = monthKey,
            dailyDateKey = dayKey,
            aiImportsUsedThisMonth = if (resetMonth) 0 else aiImportsUsedThisMonth.coerceAtLeast(0),
            aiQueriesUsedThisMonth = if (resetMonth) 0 else aiQueriesUsedThisMonth.coerceAtLeast(0),
            aiCallsUsedToday = if (resetDay) 0 else aiCallsUsedToday.coerceAtLeast(0)
        )
    }

    fun toCreateMap(uid: String): Map<String, Any> {
        val norm = normalizedForNow()
        return mapOf(
            "userId" to uid,
            "planTier" to TrovePlanTier.fromKey(norm.planTier).key,
            "billingPeriodKey" to norm.billingPeriodKey.take(10),
            "dailyDateKey" to norm.dailyDateKey.take(12),
            "aiImportsUsedThisMonth" to norm.aiImportsUsedThisMonth.coerceIn(0, 10000),
            "aiQueriesUsedThisMonth" to norm.aiQueriesUsedThisMonth.coerceIn(0, 10000),
            "aiCallsUsedToday" to norm.aiCallsUsedToday.coerceIn(0, 1000),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
    }
}

sealed interface QuotaCheckResult {
    data object Allowed : QuotaCheckResult
    data class Blocked(
        val reason: String,
        val bucket: AiQuotaBucket,
        val planTier: TrovePlanTier
    ) : QuotaCheckResult
}

object SubscriptionPolicy {

    fun currentMonthKey(nowMillis: Long = System.currentTimeMillis()): String =
        SimpleDateFormat("yyyy-MM", Locale.US).format(Date(nowMillis))

    fun currentDayKey(nowMillis: Long = System.currentTimeMillis()): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(nowMillis))

    fun checkQuota(rawQuota: SubscriptionQuota, bucket: AiQuotaBucket): QuotaCheckResult {
        val quota = rawQuota.normalizedForNow()
        val tier = quota.tier()

        if (quota.aiCallsUsedToday >= tier.dailyFairUseLimit) {
            return QuotaCheckResult.Blocked(
                reason = "Daily fair-use limit reached (${quota.aiCallsUsedToday}/${tier.dailyFairUseLimit} AI calls today). Resets tomorrow${if (!tier.isPaid) " or upgrade to Saveyo Plus for 20/day." else "."}",
                bucket = bucket,
                planTier = tier
            )
        }

        return when (bucket) {
            AiQuotaBucket.IMPORT -> {
                if (quota.aiImportsUsedThisMonth >= tier.monthlyImportLimit) {
                    QuotaCheckResult.Blocked(
                        reason = "You've used all ${tier.monthlyImportLimit} monthly AI Imports on ${tier.displayName}. Upgrade to Saveyo Plus for 120 imports/month.",
                        bucket = bucket,
                        planTier = tier
                    )
                } else QuotaCheckResult.Allowed
            }

            AiQuotaBucket.QUERY -> {
                if (quota.aiQueriesUsedThisMonth >= tier.monthlyQueryLimit) {
                    QuotaCheckResult.Blocked(
                        reason = "You've used all ${tier.monthlyQueryLimit} monthly AI Insights & Searches on ${tier.displayName}. Upgrade to Saveyo Plus for 60/month.",
                        bucket = bucket,
                        planTier = tier
                    )
                } else QuotaCheckResult.Allowed
            }
        }
    }

    fun formatPlanPrice(tier: TrovePlanTier, currency: String): String {
        val code = currency.uppercase(Locale.US)
        return when (tier) {
            TrovePlanTier.FREE -> when (code) {
                "USD" -> "$0 / mo"
                "EUR" -> "€0 / mo"
                "GBP" -> "£0 / mo"
                else -> "₹0 / mo"
            }

            TrovePlanTier.PLUS_MONTHLY -> when (code) {
                "USD" -> "$2.99 / mo"
                "EUR" -> "€2.99 / mo"
                "GBP" -> "£2.49 / mo"
                else -> "₹129 / mo"
            }

            TrovePlanTier.PLUS_YEARLY -> when (code) {
                "USD" -> "$24.99 / yr"
                "EUR" -> "€24.99 / yr"
                "GBP" -> "£19.99 / yr"
                else -> "₹899 / yr"
            }
        }
    }
}

package com.example.data.model

import java.util.Calendar
import kotlin.math.roundToInt

enum class CompanionWorldPreset(
    val key: String,
    val companionName: String,
    val worldTitle: String,
    val roleTag: String
) {
    MOCHI(
        key = "MOCHI",
        companionName = "Mochi",
        worldTitle = "Palate Nebula",
        roleTag = "Taste Spirit"
    ),
    YUZU(
        key = "YUZU",
        companionName = "Yuzu",
        worldTitle = "Vault Oasis",
        roleTag = "Budget Sprite"
    ),
    KAYA(
        key = "KAYA",
        companionName = "Kaya",
        worldTitle = "Skyline Dome",
        roleTag = "City Explorer"
    );

    companion object {
        fun fromKey(raw: String?): CompanionWorldPreset =
            entries.firstOrNull { it.key.equals(raw, ignoreCase = true) } ?: MOCHI
    }
}

enum class CompanionEvolutionStage(
    val levelLabel: String,
    val title: String,
    val minXp: Int
) {
    SPARK("Lv. 1", "Curious Spark", 0),
    SCOUT("Lv. 2", "Flavor Scout", 120),
    CONNOISSEUR("Lv. 3", "Vault Connoisseur", 320),
    CITY_LEGEND("Lv. 4", "City Legend", 650);

    companion object {
        fun forXp(xp: Int): CompanionEvolutionStage =
            entries.lastOrNull { xp >= it.minXp } ?: SPARK

        fun nextForXp(xp: Int): CompanionEvolutionStage? =
            entries.firstOrNull { it.minXp > xp }
    }
}

data class CompanionStreakState(
    val currentStreakDays: Int = 1,
    val longestStreakDays: Int = 1,
    val lastActiveEpochDay: Long = currentEpochDay(),
    val checkedInToday: Boolean = false,
    val preset: CompanionWorldPreset = CompanionWorldPreset.MOCHI,
    val bonusXp: Int = 0,
    val weeklyActiveDaysMask: Int = 0
) {
    companion object {
        fun currentEpochDay(): Long = System.currentTimeMillis() / 86_400_000L

        fun currentDayOfWeekIndex(): Int {
            // Monday = 0 ... Sunday = 6
            val cal = Calendar.getInstance()
            return when (cal.get(Calendar.DAY_OF_WEEK)) {
                Calendar.MONDAY -> 0
                Calendar.TUESDAY -> 1
                Calendar.WEDNESDAY -> 2
                Calendar.THURSDAY -> 3
                Calendar.FRIDAY -> 4
                Calendar.SATURDAY -> 5
                else -> 6
            }
        }
    }
}

data class WeeklyTrendPoint(
    val label: String,
    val score: Int
)

data class WeeklyImprovementMetric(
    val label: String,
    val currentValue: String,
    val deltaLabel: String,
    val progressFraction: Float,
    val isPositive: Boolean
)

data class WeeklyImprovementProof(
    val weekRangeLabel: String,
    val masteryScore: Int,
    val weekOverWeekDeltaPct: Int,
    val totalXp: Int,
    val evolutionStage: CompanionEvolutionStage,
    val nextStageXpRemaining: Int,
    val stageProgressFraction: Float,
    val trendPoints: List<WeeklyTrendPoint>,
    val metrics: List<WeeklyImprovementMetric>,
    val companionHeadline: String,
    val shareSummaryText: String
)

data class LeaderboardEntry(
    val id: String,
    val displayName: String,
    val handle: String,
    val city: String,
    val xp: Int,
    val streakDays: Int,
    val spotsRanked: Int,
    val preset: CompanionWorldPreset,
    val isCurrentUser: Boolean = false,
    val isFriend: Boolean = false
)

object CompanionProgressEngine {

    fun buildWeeklyProof(
        displayName: String,
        streak: CompanionStreakState,
        rankedSpotsCount: Int,
        savedItemsCount: Int,
        expensesCount: Int,
        safeToSpend: Double,
        monthlyBudget: Double,
        currency: String
    ): WeeklyImprovementProof {
        val totalXp = (streak.currentStreakDays * 25) +
            (rankedSpotsCount * 35) +
            (savedItemsCount * 15) +
            (expensesCount * 10) +
            streak.bonusXp

        val stage = CompanionEvolutionStage.forXp(totalXp)
        val nextStage = CompanionEvolutionStage.nextForXp(totalXp)
        val stageSpan = ((nextStage?.minXp ?: (stage.minXp + 300)) - stage.minXp).coerceAtLeast(1)
        val stageProgress = if (nextStage == null) {
            1f
        } else {
            ((totalXp - stage.minXp).toFloat() / stageSpan.toFloat()).coerceIn(0.08f, 1f)
        }
        val nextXpRemaining = ((nextStage?.minXp ?: totalXp) - totalXp).coerceAtLeast(0)

        val budgetRatio = if (monthlyBudget > 0.0) {
            (safeToSpend / monthlyBudget).toFloat().coerceIn(0f, 1f)
        } else {
            0.72f
        }
        val budgetDisciplinePct = (budgetRatio * 100f).roundToInt().coerceIn(28, 99)

        val rawMastery = (
            42 +
                (streak.currentStreakDays.coerceAtMost(14) * 2) +
                (rankedSpotsCount.coerceAtMost(12) * 2) +
                ((budgetDisciplinePct - 40).coerceAtLeast(0) / 3)
            ).coerceIn(48, 98)

        val w1 = (rawMastery - 19).coerceAtLeast(32)
        val w2 = (rawMastery - 12).coerceAtLeast(38)
        val w3 = (rawMastery - 5).coerceAtLeast(44)
        val deltaPct = ((rawMastery - w3).coerceAtLeast(3) * 100 / w3.coerceAtLeast(1)).coerceIn(6, 42)

        val safeFormatted = "${currency}${safeToSpend.roundToInt()}"
        val metrics = listOf(
            WeeklyImprovementMetric(
                label = "Taste Club Spots Ranked",
                currentValue = "$rankedSpotsCount spots",
                deltaLabel = "+${(rankedSpotsCount.coerceAtLeast(1)).coerceAtMost(5)} vs last wk",
                progressFraction = (rankedSpotsCount / 10f).coerceIn(0.18f, 1f),
                isPositive = true
            ),
            WeeklyImprovementMetric(
                label = "Budget Discipline",
                currentValue = "$budgetDisciplinePct% safe",
                deltaLabel = "$safeFormatted left",
                progressFraction = (budgetDisciplinePct / 100f).coerceIn(0.2f, 1f),
                isPositive = budgetDisciplinePct >= 45
            ),
            WeeklyImprovementMetric(
                label = "Vault Saves & Consistency",
                currentValue = "${streak.currentStreakDays}d streak",
                deltaLabel = "$savedItemsCount items organized",
                progressFraction = (streak.currentStreakDays / 7f).coerceIn(0.15f, 1f),
                isPositive = true
            )
        )

        val headline = when {
            streak.checkedInToday && rankedSpotsCount >= 3 ->
                "${streak.preset.companionName} is thriving! You leveled up +$deltaPct% this week."
            budgetDisciplinePct >= 65 ->
                "Strong week — $safeFormatted safe to spend & ${streak.currentStreakDays}d streak alive."
            else ->
                "Tap ${streak.preset.companionName} to check in and push your streak to ${streak.currentStreakDays + 1} days."
        }

        val nameLabel = displayName.ifBlank { "Explorer" }
        val shareText = buildString {
            appendLine("$nameLabel's Weekly Saveyo Proof ✨")
            appendLine("Companion: ${streak.preset.companionName} (${stage.levelLabel} · ${stage.title})")
            appendLine("Streak: ${streak.currentStreakDays} days | Weekly Mastery: $rawMastery/100 (+$deltaPct% WoW)")
            appendLine("Taste Club: $rankedSpotsCount ranked spots | Budget Health: $budgetDisciplinePct%")
            append("Track honest food ranks & money rhythm on Saveyo.")
        }

        return WeeklyImprovementProof(
            weekRangeLabel = "4-Week Trajectory",
            masteryScore = rawMastery,
            weekOverWeekDeltaPct = deltaPct,
            totalXp = totalXp,
            evolutionStage = stage,
            nextStageXpRemaining = nextXpRemaining,
            stageProgressFraction = stageProgress,
            trendPoints = listOf(
                WeeklyTrendPoint("W1", w1),
                WeeklyTrendPoint("W2", w2),
                WeeklyTrendPoint("W3", w3),
                WeeklyTrendPoint("Now", rawMastery)
            ),
            metrics = metrics,
            companionHeadline = headline,
            shareSummaryText = shareText
        )
    }

    fun buildLeaderboard(
        currentUserName: String,
        currentUserHandle: String,
        currentCity: String,
        userXp: Int,
        userStreak: Int,
        userSpots: Int,
        userPreset: CompanionWorldPreset
    ): List<LeaderboardEntry> {
        val safeName = currentUserName.ifBlank { "You" }
        val safeHandle = currentUserHandle.ifBlank { "you_eats" }.removePrefix("@")
        val peers = listOf(
            LeaderboardEntry(
                id = "peer_ananya",
                displayName = "Ananya Rao",
                handle = "ananya_eats",
                city = "Bangalore",
                xp = 540,
                streakDays = 14,
                spotsRanked = 11,
                preset = CompanionWorldPreset.MOCHI,
                isFriend = true
            ),
            LeaderboardEntry(
                id = "peer_karthik",
                displayName = "Karthik Reddy",
                handle = "karthik_biryani",
                city = "Hyderabad",
                xp = 415,
                streakDays = 9,
                spotsRanked = 8,
                preset = CompanionWorldPreset.KAYA,
                isFriend = true
            ),
            LeaderboardEntry(
                id = "peer_meera",
                displayName = "Meera Nair",
                handle = "meera_filterkaapi",
                city = "Bangalore",
                xp = 295,
                streakDays = 6,
                spotsRanked = 6,
                preset = CompanionWorldPreset.YUZU,
                isFriend = true
            ),
            LeaderboardEntry(
                id = "peer_rohan",
                displayName = "Rohan Kulkarni",
                handle = "rohan_dosa",
                city = "Bangalore",
                xp = 190,
                streakDays = 4,
                spotsRanked = 4,
                preset = CompanionWorldPreset.MOCHI,
                isFriend = false
            ),
            LeaderboardEntry(
                id = "peer_zoya",
                displayName = "Zoya Fatima",
                handle = "zoya_hyderabad",
                city = "Hyderabad",
                xp = 145,
                streakDays = 3,
                spotsRanked = 3,
                preset = CompanionWorldPreset.KAYA,
                isFriend = false
            )
        )
        val self = LeaderboardEntry(
            id = "self",
            displayName = safeName,
            handle = safeHandle,
            city = currentCity.ifBlank { "Bangalore" },
            xp = userXp,
            streakDays = userStreak,
            spotsRanked = userSpots,
            preset = userPreset,
            isCurrentUser = true,
            isFriend = true
        )
        return (peers + self).sortedByDescending { it.xp }
    }
}

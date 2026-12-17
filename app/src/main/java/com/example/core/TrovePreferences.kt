package com.example.core

import android.content.Context
import com.example.data.model.DietaryPreference
import com.example.data.model.TasteUserProfilePrefs
import com.example.ui.theme.AppThemeMode

object TrovePreferences {
    private const val PREFS_NAME = "trove_ui_prefs"
    private const val KEY_THEME_MODE = "theme_mode"
    private const val KEY_FOLLOWED_DISH_CATEGORIES = "followed_dish_categories"
    private const val KEY_TASTE_HANDLE = "taste_handle"
    private const val KEY_TASTE_BIO = "taste_bio"
    private const val KEY_TASTE_IG = "taste_ig"
    private const val KEY_TASTE_FAV_PLACE = "taste_fav_place"
    private const val KEY_TASTE_FAV_DISH = "taste_fav_dish"
    private const val KEY_TASTE_DIETARY = "taste_dietary"
    private const val KEY_TASTE_PRIVATE = "taste_private_account"
    private const val KEY_TASTE_BLOCKED = "taste_blocked_users"
    private const val KEY_TASTE_NEIGHBORHOOD = "taste_neighborhood"
    private const val KEY_TASTE_CITY = "taste_city"
    private const val KEY_TASTE_INVITES_SENT = "taste_invites_sent"

    fun getThemeMode(context: Context): AppThemeMode {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_THEME_MODE, AppThemeMode.SYSTEM.key)
        return AppThemeMode.fromKey(raw)
    }

    fun setThemeMode(context: Context, mode: AppThemeMode) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_THEME_MODE, mode.key).apply()
    }

    fun getFollowedDishCategories(context: Context): Set<String> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (!prefs.contains(KEY_FOLLOWED_DISH_CATEGORIES)) {
            return setOf("Biryani", "Dosa", "Pizza")
        }
        return prefs.getStringSet(KEY_FOLLOWED_DISH_CATEGORIES, emptySet())?.toSet() ?: emptySet()
    }

    fun setFollowedDishCategories(context: Context, categories: Set<String>) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putStringSet(KEY_FOLLOWED_DISH_CATEGORIES, categories.toSet()).apply()
    }

    fun getTasteProfilePrefs(context: Context, defaultDisplayName: String = "foodie"): TasteUserProfilePrefs {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val fallbackHandle = defaultDisplayName
            .lowercase()
            .replace(Regex("[^a-z0-9]+"), "_")
            .trim('_')
            .ifBlank { "saveyo_foodie" } + "_eats"
        val blockedEntries = prefs.getStringSet(KEY_TASTE_BLOCKED, emptySet()).orEmpty()
        val blockedMap = buildMap {
            blockedEntries.forEach { entry ->
                val idx = entry.indexOf('|')
                if (idx > 0) {
                    put(entry.substring(0, idx), entry.substring(idx + 1))
                }
            }
        }
        return TasteUserProfilePrefs(
            handle = prefs.getString(KEY_TASTE_HANDLE, fallbackHandle).orEmpty().ifBlank { fallbackHandle },
            bio = prefs.getString(KEY_TASTE_BIO, "").orEmpty(),
            instagramHandle = prefs.getString(KEY_TASTE_IG, "").orEmpty(),
            favGoToPlace = prefs.getString(KEY_TASTE_FAV_PLACE, "").orEmpty(),
            favGoToDish = prefs.getString(KEY_TASTE_FAV_DISH, "").orEmpty(),
            dietaryPreference = DietaryPreference.fromKey(prefs.getString(KEY_TASTE_DIETARY, null)),
            isPrivateAccount = prefs.getBoolean(KEY_TASTE_PRIVATE, false),
            blockedUsers = blockedMap,
            selectedNeighborhood = prefs.getString(KEY_TASTE_NEIGHBORHOOD, "Jayanagar").orEmpty().ifBlank { "Jayanagar" },
            selectedCity = prefs.getString(KEY_TASTE_CITY, "Bangalore").orEmpty().ifBlank { "Bangalore" },
            invitesSentCount = prefs.getInt(KEY_TASTE_INVITES_SENT, 0).coerceAtLeast(0)
        )
    }

    fun saveTasteProfilePrefs(context: Context, data: TasteUserProfilePrefs) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val blockedSet = data.blockedUsers.entries.map { "${it.key}|${it.value}" }.toSet()
        prefs.edit()
            .putString(KEY_TASTE_HANDLE, data.handle.trim().take(32))
            .putString(KEY_TASTE_BIO, data.bio.trim().take(160))
            .putString(KEY_TASTE_IG, data.instagramHandle.trim().removePrefix("@").take(32))
            .putString(KEY_TASTE_FAV_PLACE, data.favGoToPlace.trim().take(80))
            .putString(KEY_TASTE_FAV_DISH, data.favGoToDish.trim().take(80))
            .putString(KEY_TASTE_DIETARY, data.dietaryPreference.key)
            .putBoolean(KEY_TASTE_PRIVATE, data.isPrivateAccount)
            .putStringSet(KEY_TASTE_BLOCKED, blockedSet)
            .putString(KEY_TASTE_NEIGHBORHOOD, data.selectedNeighborhood.trim().take(60))
            .putString(KEY_TASTE_CITY, data.selectedCity.trim().take(60))
            .putInt(KEY_TASTE_INVITES_SENT, data.invitesSentCount.coerceAtLeast(0))
            .apply()
    }

    private const val KEY_STREAK_CURRENT = "companion_streak_current"
    private const val KEY_STREAK_LONGEST = "companion_streak_longest"
    private const val KEY_STREAK_LAST_DAY = "companion_streak_last_day"
    private const val KEY_STREAK_CHECKED_DAY = "companion_streak_checked_day"
    private const val KEY_COMPANION_PRESET = "companion_world_preset"
    private const val KEY_COMPANION_BONUS_XP = "companion_bonus_xp"
    private const val KEY_COMPANION_WEEK_MASK = "companion_week_mask"

    fun getCompanionStreakState(context: Context): com.example.data.model.CompanionStreakState {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val today = com.example.data.model.CompanionStreakState.currentEpochDay()
        val lastDay = prefs.getLong(KEY_STREAK_LAST_DAY, today)
        val savedStreak = prefs.getInt(KEY_STREAK_CURRENT, 1).coerceAtLeast(1)
        val savedLongest = prefs.getInt(KEY_STREAK_LONGEST, savedStreak).coerceAtLeast(savedStreak)
        val checkedDay = prefs.getLong(KEY_STREAK_CHECKED_DAY, -1L)
        val dayBit = 1 shl com.example.data.model.CompanionStreakState.currentDayOfWeekIndex()
        val storedMask = prefs.getInt(KEY_COMPANION_WEEK_MASK, dayBit)

        val resolvedStreak = when {
            lastDay == today -> savedStreak
            lastDay == today - 1L -> savedStreak + 1
            else -> 1
        }
        val resolvedLongest = maxOf(savedLongest, resolvedStreak)
        val updatedMask = storedMask or dayBit
        if (lastDay != today || !prefs.contains(KEY_STREAK_LAST_DAY)) {
            prefs.edit()
                .putInt(KEY_STREAK_CURRENT, resolvedStreak)
                .putInt(KEY_STREAK_LONGEST, resolvedLongest)
                .putLong(KEY_STREAK_LAST_DAY, today)
                .putInt(KEY_COMPANION_WEEK_MASK, updatedMask)
                .apply()
        }

        return com.example.data.model.CompanionStreakState(
            currentStreakDays = resolvedStreak,
            longestStreakDays = resolvedLongest,
            lastActiveEpochDay = today,
            checkedInToday = checkedDay == today,
            preset = com.example.data.model.CompanionWorldPreset.fromKey(
                prefs.getString(KEY_COMPANION_PRESET, null)
            ),
            bonusXp = prefs.getInt(KEY_COMPANION_BONUS_XP, 0).coerceAtLeast(0),
            weeklyActiveDaysMask = updatedMask
        )
    }

    fun recordDailyCompanionCheckIn(context: Context): com.example.data.model.CompanionStreakState {
        val current = getCompanionStreakState(context)
        if (current.checkedInToday) return current
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val today = com.example.data.model.CompanionStreakState.currentEpochDay()
        val dayBit = 1 shl com.example.data.model.CompanionStreakState.currentDayOfWeekIndex()
        val nextBonus = current.bonusXp + 25
        val nextMask = current.weeklyActiveDaysMask or dayBit
        prefs.edit()
            .putLong(KEY_STREAK_CHECKED_DAY, today)
            .putInt(KEY_COMPANION_BONUS_XP, nextBonus)
            .putInt(KEY_COMPANION_WEEK_MASK, nextMask)
            .apply()
        return current.copy(
            checkedInToday = true,
            bonusXp = nextBonus,
            weeklyActiveDaysMask = nextMask
        )
    }

    fun setCompanionPreset(
        context: Context,
        preset: com.example.data.model.CompanionWorldPreset
    ): com.example.data.model.CompanionStreakState {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_COMPANION_PRESET, preset.key).apply()
        return getCompanionStreakState(context)
    }
}



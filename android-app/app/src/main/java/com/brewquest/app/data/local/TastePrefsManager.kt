package com.brewquest.app.data.local

import android.content.Context
import android.content.SharedPreferences
import com.brewquest.app.BuildConfig
import com.brewquest.app.data.model.TasteProfile
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class TastePrefsManager internal constructor(private val prefs: SharedPreferences) {

    constructor(context: Context) : this(
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    )

    fun hasCompletedQuiz(): Boolean = prefs.getBoolean(KEY_QUIZ_COMPLETED, false)

    fun saveTasteProfile(profile: TasteProfile) {
        prefs.edit()
            .putStringSet(KEY_DRINKS, profile.preferredDrinks.toSet())
            .putInt(KEY_SWEETNESS, profile.sweetnessLevel)
            .putInt(KEY_BUDGET, profile.maxBudgetIdr)
            .putString(KEY_VIBE, profile.vibePreference)
            .putBoolean(KEY_QUIZ_COMPLETED, true)
            .apply()
    }

    fun getTasteProfile(): TasteProfile {
        val drinks = prefs.getStringSet(KEY_DRINKS, null)?.toList()?.sorted()
            ?: listOf("Ceremonial Matcha")
        return TasteProfile(
            preferredDrinks = if (drinks.isEmpty()) listOf("Ceremonial Matcha") else drinks,
            sweetnessLevel = prefs.getInt(KEY_SWEETNESS, 50),
            maxBudgetIdr = prefs.getInt(KEY_BUDGET, 55_000),
            vibePreference = prefs.getString(KEY_VIBE, "Quiet WFC") ?: "Quiet WFC"
        )
    }

    fun getStreakDays(nowMillis: Long = System.currentTimeMillis()): Int {
        val stored = prefs.getInt(KEY_STREAK_DAYS, 0)
        if (stored <= 0) return 0
        val lastDate = prefs.getString(KEY_LAST_CHECKIN_DATE, null) ?: return 0
        val formatter = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val today = formatter.format(Date(nowMillis))
        val yesterday = formatter.format(Date(nowMillis - ONE_DAY_MILLIS))
        return if (lastDate == today || lastDate == yesterday) stored else 0
    }

    fun recordCheckInToday(nowMillis: Long = System.currentTimeMillis()): Int {
        val formatter = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val today = formatter.format(Date(nowMillis))
        val lastDate = prefs.getString(KEY_LAST_CHECKIN_DATE, null)
        val currentStreak = getStreakDays(nowMillis)

        val updatedStreak = when {
            lastDate == today -> maxOf(1, currentStreak)
            lastDate == formatter.format(Date(nowMillis - ONE_DAY_MILLIS)) -> currentStreak + 1
            else -> 1
        }

        prefs.edit()
            .putInt(KEY_STREAK_DAYS, updatedStreak)
            .putString(KEY_LAST_CHECKIN_DATE, today)
            .apply()
        return updatedStreak
    }

    /**
     * Play Store safety guard: Demo mode is strictly disabled in release builds.
     */
    fun isDemoModeEnabled(): Boolean {
        if (!BuildConfig.DEBUG) return false
        return prefs.getBoolean(KEY_DEBUG_DEMO_MODE, false)
    }

    fun setDemoModeEnabled(enabled: Boolean) {
        if (!BuildConfig.DEBUG) return
        prefs.edit().putBoolean(KEY_DEBUG_DEMO_MODE, enabled).apply()
    }

    fun clearAll() {
        prefs.edit().clear().apply()
    }

    companion object {
        private const val PREFS_NAME = "brewquest_taste_prefs"
        private const val KEY_QUIZ_COMPLETED = "quiz_completed"
        private const val KEY_DRINKS = "preferred_drinks"
        private const val KEY_SWEETNESS = "sweetness_level"
        private const val KEY_BUDGET = "max_budget_idr"
        private const val KEY_VIBE = "vibe_preference"
        private const val KEY_STREAK_DAYS = "streak_days"
        private const val KEY_LAST_CHECKIN_DATE = "last_checkin_date"
        private const val KEY_DEBUG_DEMO_MODE = "debug_demo_mode"
        private const val ONE_DAY_MILLIS = 86_400_000L
    }
}

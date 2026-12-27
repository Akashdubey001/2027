package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.wealthDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "wealth_2027_prefs"
)

enum class ThemeMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark")
}

data class UserSettings(
    val notificationsEnabled: Boolean = true,
    val morningHour: Int = 9,
    val morningMinute: Int = 0,
    val eveningHour: Int = 19,
    val eveningMinute: Int = 30,
    val monthlyIncome: Double = 50000.0,
    val projectionDays: Int = 2000,
    val projectionAnnualRate: Double = 7.0,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val streakCount: Int = 0,
    val bestStreak: Int = 0,
    val lastStreakDateEpoch: Long = 0L,
    val lastCompletedChallengeDay: Int = 0,
    val prevStreakCount: Int = 0,
    val prevBestStreak: Int = 0,
    val prevLastStreakDateEpoch: Long = 0L,
    val prevLastCompletedChallengeDay: Int = 0,
    val streakAwardedDayNumber: Int = 0,
    val streakAwardedDateEpoch: Long = 0L
)

class WealthPreferences(private val context: Context) {

    private object Keys {
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val MORNING_HOUR = intPreferencesKey("morning_hour")
        val MORNING_MINUTE = intPreferencesKey("morning_minute")
        val EVENING_HOUR = intPreferencesKey("evening_hour")
        val EVENING_MINUTE = intPreferencesKey("evening_minute")
        val MONTHLY_INCOME = doublePreferencesKey("monthly_income")
        val PROJECTION_DAYS = intPreferencesKey("projection_days")
        val PROJECTION_RATE = doublePreferencesKey("projection_rate")
        val THEME_MODE = intPreferencesKey("theme_mode")
        val STREAK_COUNT = intPreferencesKey("streak_count")
        val BEST_STREAK = intPreferencesKey("best_streak")
        val LAST_STREAK_DATE_EPOCH = longPreferencesKey("last_streak_date_epoch")
        val LAST_COMPLETED_CHALLENGE_DAY = intPreferencesKey("last_completed_challenge_day")
        val PREV_STREAK_COUNT = intPreferencesKey("prev_streak_count")
        val PREV_BEST_STREAK = intPreferencesKey("prev_best_streak")
        val PREV_LAST_STREAK_DATE_EPOCH = longPreferencesKey("prev_last_streak_date_epoch")
        val PREV_LAST_COMPLETED_CHALLENGE_DAY = intPreferencesKey("prev_last_completed_challenge_day")
        val STREAK_AWARDED_DAY_NUMBER = intPreferencesKey("streak_awarded_day_number")
        val STREAK_AWARDED_DATE_EPOCH = longPreferencesKey("streak_awarded_date_epoch")
    }

    val settingsFlow: Flow<UserSettings> = context.wealthDataStore.data.map { prefs ->
        val themeOrdinal = prefs[Keys.THEME_MODE] ?: ThemeMode.SYSTEM.ordinal
        UserSettings(
            notificationsEnabled = prefs[Keys.NOTIFICATIONS_ENABLED] ?: true,
            morningHour = prefs[Keys.MORNING_HOUR] ?: 9,
            morningMinute = prefs[Keys.MORNING_MINUTE] ?: 0,
            eveningHour = prefs[Keys.EVENING_HOUR] ?: 19,
            eveningMinute = prefs[Keys.EVENING_MINUTE] ?: 30,
            monthlyIncome = prefs[Keys.MONTHLY_INCOME] ?: 50000.0,
            projectionDays = prefs[Keys.PROJECTION_DAYS] ?: 2000,
            projectionAnnualRate = prefs[Keys.PROJECTION_RATE] ?: 7.0,
            themeMode = ThemeMode.entries.getOrElse(themeOrdinal) { ThemeMode.SYSTEM },
            streakCount = prefs[Keys.STREAK_COUNT] ?: 0,
            bestStreak = prefs[Keys.BEST_STREAK] ?: 0,
            lastStreakDateEpoch = prefs[Keys.LAST_STREAK_DATE_EPOCH] ?: 0L,
            lastCompletedChallengeDay = prefs[Keys.LAST_COMPLETED_CHALLENGE_DAY] ?: 0,
            prevStreakCount = prefs[Keys.PREV_STREAK_COUNT] ?: 0,
            prevBestStreak = prefs[Keys.PREV_BEST_STREAK] ?: 0,
            prevLastStreakDateEpoch = prefs[Keys.PREV_LAST_STREAK_DATE_EPOCH] ?: 0L,
            prevLastCompletedChallengeDay = prefs[Keys.PREV_LAST_COMPLETED_CHALLENGE_DAY] ?: 0,
            streakAwardedDayNumber = prefs[Keys.STREAK_AWARDED_DAY_NUMBER] ?: 0,
            streakAwardedDateEpoch = prefs[Keys.STREAK_AWARDED_DATE_EPOCH] ?: 0L
        )
    }

    suspend fun getSettingsOnce(): UserSettings = settingsFlow.first()

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        context.wealthDataStore.edit { it[Keys.NOTIFICATIONS_ENABLED] = enabled }
    }

    suspend fun setMorningTime(hour: Int, minute: Int) {
        val clampedHour = hour.coerceIn(6, 12)
        val clampedMinute = minute.coerceIn(0, 59)
        context.wealthDataStore.edit {
            it[Keys.MORNING_HOUR] = clampedHour
            it[Keys.MORNING_MINUTE] = clampedMinute
        }
    }

    suspend fun setEveningTime(hour: Int, minute: Int) {
        val clampedHour = hour.coerceIn(19, 20)
        val clampedMinute = if (clampedHour == 20) 0 else minute.coerceIn(0, 59)
        context.wealthDataStore.edit {
            it[Keys.EVENING_HOUR] = clampedHour
            it[Keys.EVENING_MINUTE] = clampedMinute
        }
    }

    suspend fun setMonthlyIncome(income: Double) {
        context.wealthDataStore.edit { it[Keys.MONTHLY_INCOME] = income.coerceAtLeast(0.0) }
    }

    suspend fun setProjectionParams(days: Int, ratePercent: Double) {
        context.wealthDataStore.edit {
            it[Keys.PROJECTION_DAYS] = days.coerceIn(1, 20000)
            it[Keys.PROJECTION_RATE] = ratePercent.coerceIn(0.0, 50.0)
        }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.wealthDataStore.edit { it[Keys.THEME_MODE] = mode.ordinal }
    }

    suspend fun updateStreakProgress(
        streakCount: Int,
        bestStreak: Int,
        lastStreakDateEpoch: Long,
        lastCompletedChallengeDay: Int
    ) {
        context.wealthDataStore.edit {
            it[Keys.STREAK_COUNT] = streakCount.coerceAtLeast(0)
            it[Keys.BEST_STREAK] = bestStreak.coerceAtLeast(streakCount)
            it[Keys.LAST_STREAK_DATE_EPOCH] = lastStreakDateEpoch
            it[Keys.LAST_COMPLETED_CHALLENGE_DAY] = lastCompletedChallengeDay
        }
    }

    suspend fun updateStreakWithSnapshot(
        newStreakCount: Int,
        newBestStreak: Int,
        newLastStreakDateEpoch: Long,
        newLastCompletedChallengeDay: Int,
        prevStreakCount: Int,
        prevBestStreak: Int,
        prevLastStreakDateEpoch: Long,
        prevLastCompletedChallengeDay: Int,
        awardedDayNumber: Int,
        awardedDateEpoch: Long
    ) {
        context.wealthDataStore.edit {
            it[Keys.PREV_STREAK_COUNT] = prevStreakCount.coerceAtLeast(0)
            it[Keys.PREV_BEST_STREAK] = prevBestStreak.coerceAtLeast(0)
            it[Keys.PREV_LAST_STREAK_DATE_EPOCH] = prevLastStreakDateEpoch
            it[Keys.PREV_LAST_COMPLETED_CHALLENGE_DAY] = prevLastCompletedChallengeDay
            it[Keys.STREAK_AWARDED_DAY_NUMBER] = awardedDayNumber
            it[Keys.STREAK_AWARDED_DATE_EPOCH] = awardedDateEpoch

            it[Keys.STREAK_COUNT] = newStreakCount.coerceAtLeast(0)
            it[Keys.BEST_STREAK] = newBestStreak.coerceAtLeast(newStreakCount)
            it[Keys.LAST_STREAK_DATE_EPOCH] = newLastStreakDateEpoch
            it[Keys.LAST_COMPLETED_CHALLENGE_DAY] = newLastCompletedChallengeDay
        }
    }

    suspend fun restorePreviousStreak() {
        context.wealthDataStore.edit { prefs ->
            val prevStreak = prefs[Keys.PREV_STREAK_COUNT] ?: 0
            val prevBest = prefs[Keys.PREV_BEST_STREAK] ?: 0
            val prevEpoch = prefs[Keys.PREV_LAST_STREAK_DATE_EPOCH] ?: 0L
            val prevDay = prefs[Keys.PREV_LAST_COMPLETED_CHALLENGE_DAY] ?: 0

            prefs[Keys.STREAK_COUNT] = prevStreak.coerceAtLeast(0)
            prefs[Keys.BEST_STREAK] = prevBest.coerceAtLeast(prevStreak)
            prefs[Keys.LAST_STREAK_DATE_EPOCH] = prevEpoch
            prefs[Keys.LAST_COMPLETED_CHALLENGE_DAY] = prevDay
            prefs[Keys.STREAK_AWARDED_DAY_NUMBER] = 0
            prefs[Keys.STREAK_AWARDED_DATE_EPOCH] = 0L
        }
    }

    suspend fun restoreSettings(settings: UserSettings) {
        context.wealthDataStore.edit {
            it[Keys.NOTIFICATIONS_ENABLED] = settings.notificationsEnabled
            it[Keys.MORNING_HOUR] = settings.morningHour.coerceIn(6, 12)
            it[Keys.MORNING_MINUTE] = settings.morningMinute.coerceIn(0, 59)
            it[Keys.EVENING_HOUR] = settings.eveningHour
            it[Keys.EVENING_MINUTE] = settings.eveningMinute
            it[Keys.MONTHLY_INCOME] = settings.monthlyIncome
            it[Keys.PROJECTION_DAYS] = settings.projectionDays
            it[Keys.PROJECTION_RATE] = settings.projectionAnnualRate
            it[Keys.THEME_MODE] = settings.themeMode.ordinal
            it[Keys.STREAK_COUNT] = settings.streakCount.coerceAtLeast(0)
            it[Keys.BEST_STREAK] = settings.bestStreak.coerceAtLeast(settings.streakCount)
            it[Keys.LAST_STREAK_DATE_EPOCH] = settings.lastStreakDateEpoch
            it[Keys.LAST_COMPLETED_CHALLENGE_DAY] = settings.lastCompletedChallengeDay
            it[Keys.PREV_STREAK_COUNT] = settings.prevStreakCount.coerceAtLeast(0)
            it[Keys.PREV_BEST_STREAK] = settings.prevBestStreak.coerceAtLeast(0)
            it[Keys.PREV_LAST_STREAK_DATE_EPOCH] = settings.prevLastStreakDateEpoch
            it[Keys.PREV_LAST_COMPLETED_CHALLENGE_DAY] = settings.prevLastCompletedChallengeDay
            it[Keys.STREAK_AWARDED_DAY_NUMBER] = settings.streakAwardedDayNumber
            it[Keys.STREAK_AWARDED_DATE_EPOCH] = settings.streakAwardedDateEpoch
        }
    }

    suspend fun resetDefaults() {
        restoreSettings(UserSettings())
    }
}

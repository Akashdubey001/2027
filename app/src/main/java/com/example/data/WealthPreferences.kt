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
    val lastCompletedChallengeDay: Int = 0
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
            lastCompletedChallengeDay = prefs[Keys.LAST_COMPLETED_CHALLENGE_DAY] ?: 0
        )
    }

    suspend fun getSettingsOnce(): UserSettings = settingsFlow.first()

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        context.wealthDataStore.edit { it[Keys.NOTIFICATIONS_ENABLED] = enabled }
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

    suspend fun restoreSettings(settings: UserSettings) {
        context.wealthDataStore.edit {
            it[Keys.NOTIFICATIONS_ENABLED] = settings.notificationsEnabled
            it[Keys.MORNING_HOUR] = settings.morningHour
            it[Keys.MORNING_MINUTE] = settings.morningMinute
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
        }
    }

    suspend fun resetDefaults() {
        restoreSettings(UserSettings())
    }
}

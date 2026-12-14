package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "yj_fit_prefs")

data class UserPreferences(
    val darkThemeEnabled: Boolean = true,
    val dailyStepGoal: Int = 8000,
    val activeMinutesGoal: Int = 30,
    val displayName: String = "Athlete",
    val heightCm: Int = 172,
    val weightKg: Float = 70f,
    val avatarVersion: Long = 0L,
    val backgroundTrackingEnabled: Boolean = false,
    val remindersEnabled: Boolean = false,
    val reminderHour: Int = 19,
    val leaderboardOptIn: Boolean = false,
    val totalXp: Int = 0,
    val currentStreakDays: Int = 0,
    val longestStreakDays: Int = 0,
    val lastGoalMetDate: String = "",
    val lastSensorBootSteps: Long = -1L,
    val lastSensorDayKey: String = ""
)

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val DARK_THEME = booleanPreferencesKey("dark_theme_enabled")
        val DAILY_STEP_GOAL = intPreferencesKey("daily_step_goal")
        val ACTIVE_MINUTES_GOAL = intPreferencesKey("active_minutes_goal")
        val DISPLAY_NAME = stringPreferencesKey("display_name")
        val HEIGHT_CM = intPreferencesKey("height_cm")
        val WEIGHT_KG = floatPreferencesKey("weight_kg")
        val AVATAR_VERSION = longPreferencesKey("avatar_version")
        val BACKGROUND_TRACKING = booleanPreferencesKey("background_tracking_enabled")
        val REMINDERS_ENABLED = booleanPreferencesKey("reminders_enabled")
        val REMINDER_HOUR = intPreferencesKey("reminder_hour")
        val LEADERBOARD_OPT_IN = booleanPreferencesKey("leaderboard_opt_in")
        val TOTAL_XP = intPreferencesKey("total_xp")
        val CURRENT_STREAK = intPreferencesKey("current_streak_days")
        val LONGEST_STREAK = intPreferencesKey("longest_streak_days")
        val LAST_GOAL_MET_DATE = stringPreferencesKey("last_goal_met_date")
        val LAST_SENSOR_BOOT_STEPS = longPreferencesKey("last_sensor_boot_steps")
        val LAST_SENSOR_DAY_KEY = stringPreferencesKey("last_sensor_day_key")
    }

    val preferencesFlow: Flow<UserPreferences> = context.dataStore.data.map { prefs ->
        UserPreferences(
            darkThemeEnabled = prefs[Keys.DARK_THEME] ?: true,
            dailyStepGoal = (prefs[Keys.DAILY_STEP_GOAL] ?: 8000).coerceIn(1000, 50000),
            activeMinutesGoal = (prefs[Keys.ACTIVE_MINUTES_GOAL] ?: 30).coerceIn(10, 240),
            displayName = prefs[Keys.DISPLAY_NAME]?.takeIf { it.isNotBlank() } ?: "Athlete",
            heightCm = (prefs[Keys.HEIGHT_CM] ?: 172).coerceIn(100, 240),
            weightKg = (prefs[Keys.WEIGHT_KG] ?: 70f).coerceIn(30f, 250f),
            avatarVersion = prefs[Keys.AVATAR_VERSION] ?: 0L,
            backgroundTrackingEnabled = prefs[Keys.BACKGROUND_TRACKING] ?: false,
            remindersEnabled = prefs[Keys.REMINDERS_ENABLED] ?: false,
            reminderHour = (prefs[Keys.REMINDER_HOUR] ?: 19).coerceIn(6, 22),
            leaderboardOptIn = prefs[Keys.LEADERBOARD_OPT_IN] ?: false,
            totalXp = prefs[Keys.TOTAL_XP] ?: 0,
            currentStreakDays = prefs[Keys.CURRENT_STREAK] ?: 0,
            longestStreakDays = prefs[Keys.LONGEST_STREAK] ?: 0,
            lastGoalMetDate = prefs[Keys.LAST_GOAL_MET_DATE] ?: "",
            lastSensorBootSteps = prefs[Keys.LAST_SENSOR_BOOT_STEPS] ?: -1L,
            lastSensorDayKey = prefs[Keys.LAST_SENSOR_DAY_KEY] ?: ""
        )
    }

    suspend fun current(): UserPreferences = preferencesFlow.first()

    suspend fun setDarkTheme(enabled: Boolean) {
        context.dataStore.edit { it[Keys.DARK_THEME] = enabled }
    }

    suspend fun setDailyStepGoal(goal: Int) {
        context.dataStore.edit { it[Keys.DAILY_STEP_GOAL] = goal.coerceIn(1000, 50000) }
    }

    suspend fun updateProfile(
        name: String,
        heightCm: Int,
        weightKg: Float,
        goal: Int,
        activeMinutesGoal: Int = 30
    ) {
        context.dataStore.edit {
            it[Keys.DISPLAY_NAME] = name.trim().take(32).ifBlank { "Athlete" }
            it[Keys.HEIGHT_CM] = heightCm.coerceIn(100, 240)
            it[Keys.WEIGHT_KG] = weightKg.coerceIn(30f, 250f)
            it[Keys.DAILY_STEP_GOAL] = goal.coerceIn(1000, 50000)
            it[Keys.ACTIVE_MINUTES_GOAL] = activeMinutesGoal.coerceIn(10, 240)
        }
    }

    suspend fun bumpAvatarVersion() {
        context.dataStore.edit { it[Keys.AVATAR_VERSION] = System.currentTimeMillis() }
    }

    suspend fun setBackgroundTracking(enabled: Boolean) {
        context.dataStore.edit { it[Keys.BACKGROUND_TRACKING] = enabled }
    }

    suspend fun setReminders(enabled: Boolean, hour: Int) {
        context.dataStore.edit {
            it[Keys.REMINDERS_ENABLED] = enabled
            it[Keys.REMINDER_HOUR] = hour.coerceIn(6, 22)
        }
    }

    suspend fun setLeaderboardOptIn(optIn: Boolean) {
        context.dataStore.edit { it[Keys.LEADERBOARD_OPT_IN] = optIn }
    }

    suspend fun addXp(delta: Int) {
        if (delta <= 0) return
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.TOTAL_XP] ?: 0
            prefs[Keys.TOTAL_XP] = current + delta
        }
    }

    suspend fun updateStreak(currentStreak: Int, longestStreak: Int, lastGoalMetDate: String) {
        context.dataStore.edit {
            it[Keys.CURRENT_STREAK] = currentStreak
            it[Keys.LONGEST_STREAK] = longestStreak
            it[Keys.LAST_GOAL_MET_DATE] = lastGoalMetDate
        }
    }

    suspend fun updateSensorCheckpoint(dayKey: String, bootSteps: Long) {
        context.dataStore.edit {
            it[Keys.LAST_SENSOR_DAY_KEY] = dayKey
            it[Keys.LAST_SENSOR_BOOT_STEPS] = bootSteps
        }
    }

    suspend fun clearAllFitnessProgress() {
        context.dataStore.edit {
            it[Keys.TOTAL_XP] = 0
            it[Keys.CURRENT_STREAK] = 0
            it[Keys.LONGEST_STREAK] = 0
            it[Keys.LAST_GOAL_MET_DATE] = ""
            it[Keys.LAST_SENSOR_BOOT_STEPS] = -1L
            it[Keys.LAST_SENSOR_DAY_KEY] = ""
        }
    }
}

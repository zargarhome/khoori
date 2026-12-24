package com.example.data.prefs

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val Context.dataStore by preferencesDataStore(name = "khuri_prefs")

data class UserSettings(
    val reminderEnabled: Boolean = false,
    val reminderHour: Int = 20,
    val reminderMinute: Int = 0,
    val reminderDailyCount: Int = 1, // 1..3 notifications per day
    val reminderDaysCsv: String = "0,1,2,3,4,5,6", // Calendar.DAY_OF_WEEK - 1
    val dailyStreak: Int = 0,
    val lastPracticeDate: String = "",
    val dailyGoalCards: Int = 10,
    val darkThemeOverride: Int = 0, // 0=system, 1=light, 2=dark
    val lastBackupTimestamp: Long = 0L,
    // cPanel Shared Hosting Cloud Sync
    val cpanelBaseUrl: String = "",
    val cpanelApiToken: String = "",
    val cpanelEmail: String = "",
    val cpanelStorageMode: String = "auto", // auto | mysql | file
    val lastCloudSyncTimestamp: Long = 0L,
    val autoSyncOnLaunch: Boolean = true,
    val recentSearches: List<String> = emptyList(),
    val completedInteractiveStoryIds: Set<String> = emptySet(),
)

class UserPreferences(private val context: Context) {

    private object Keys {
        val REMINDER_ENABLED = booleanPreferencesKey("reminder_enabled")
        val REMINDER_HOUR = intPreferencesKey("reminder_hour")
        val REMINDER_MINUTE = intPreferencesKey("reminder_minute")
        val REMINDER_DAILY_COUNT = intPreferencesKey("reminder_daily_count")
        val REMINDER_DAYS_CSV = stringPreferencesKey("reminder_days_csv")
        val DAILY_STREAK = intPreferencesKey("daily_streak")
        val LAST_PRACTICE_DATE = stringPreferencesKey("last_practice_date")
        val DAILY_GOAL_CARDS = intPreferencesKey("daily_goal_cards")
        val DARK_THEME_OVERRIDE = intPreferencesKey("dark_theme_override")
        val LAST_BACKUP_TS = longPreferencesKey("last_backup_ts")
        val CPANEL_BASE_URL = stringPreferencesKey("cpanel_base_url")
        val CPANEL_API_TOKEN = stringPreferencesKey("cpanel_api_token")
        val CPANEL_EMAIL = stringPreferencesKey("cpanel_email")
        val CPANEL_STORAGE_MODE = stringPreferencesKey("cpanel_storage_mode")
        val LAST_CLOUD_SYNC_TS = longPreferencesKey("last_cloud_sync_ts")
        val AUTO_SYNC_ON_LAUNCH = booleanPreferencesKey("auto_sync_on_launch")
        val RECENT_SEARCHES = stringPreferencesKey("recent_searches")
        val COMPLETED_INTERACTIVE_STORIES = stringPreferencesKey("completed_interactive_stories")
    }

    val settings: Flow<UserSettings> = context.dataStore.data.map { prefs ->
        UserSettings(
            reminderEnabled = prefs[Keys.REMINDER_ENABLED] ?: false,
            reminderHour = prefs[Keys.REMINDER_HOUR] ?: 20,
            reminderMinute = prefs[Keys.REMINDER_MINUTE] ?: 0,
            reminderDailyCount = prefs[Keys.REMINDER_DAILY_COUNT] ?: 1,
            reminderDaysCsv = prefs[Keys.REMINDER_DAYS_CSV] ?: "0,1,2,3,4,5,6",
            dailyStreak = prefs[Keys.DAILY_STREAK] ?: 0,
            lastPracticeDate = prefs[Keys.LAST_PRACTICE_DATE] ?: "",
            dailyGoalCards = prefs[Keys.DAILY_GOAL_CARDS] ?: 10,
            darkThemeOverride = prefs[Keys.DARK_THEME_OVERRIDE] ?: 0,
            lastBackupTimestamp = prefs[Keys.LAST_BACKUP_TS] ?: 0L,
            cpanelBaseUrl = prefs[Keys.CPANEL_BASE_URL] ?: "",
            cpanelApiToken = prefs[Keys.CPANEL_API_TOKEN] ?: "",
            cpanelEmail = prefs[Keys.CPANEL_EMAIL] ?: "",
            cpanelStorageMode = prefs[Keys.CPANEL_STORAGE_MODE] ?: "auto",
            lastCloudSyncTimestamp = prefs[Keys.LAST_CLOUD_SYNC_TS] ?: 0L,
            autoSyncOnLaunch = prefs[Keys.AUTO_SYNC_ON_LAUNCH] ?: true,
            recentSearches = prefs[Keys.RECENT_SEARCHES]
                ?.split("\u001F")
                ?.map { it.trim() }
                ?.filter { it.isNotEmpty() }
                ?: emptyList(),
            completedInteractiveStoryIds = prefs[Keys.COMPLETED_INTERACTIVE_STORIES]
                ?.split(",")
                ?.map { it.trim() }
                ?.filter { it.isNotEmpty() }
                ?.toSet()
                ?: emptySet(),
        )
    }

    suspend fun setReminder(enabled: Boolean, hour: Int, minute: Int, dailyCount: Int = 1, daysCsv: String = "0,1,2,3,4,5,6") {
        context.dataStore.edit { prefs ->
            prefs[Keys.REMINDER_ENABLED] = enabled
            prefs[Keys.REMINDER_HOUR] = hour
            prefs[Keys.REMINDER_MINUTE] = minute
            prefs[Keys.REMINDER_DAILY_COUNT] = dailyCount.coerceIn(1, 3)
            prefs[Keys.REMINDER_DAYS_CSV] = daysCsv
        }
    }

    suspend fun setDailyGoal(goal: Int) {
        context.dataStore.edit { it[Keys.DAILY_GOAL_CARDS] = goal.coerceIn(5, 50) }
    }

    suspend fun setDarkThemeOverride(mode: Int) {
        context.dataStore.edit { it[Keys.DARK_THEME_OVERRIDE] = mode }
    }

    suspend fun setLastBackupTimestamp(ts: Long) {
        context.dataStore.edit { it[Keys.LAST_BACKUP_TS] = ts }
    }

    suspend fun setCpanelConfig(
        baseUrl: String,
        email: String,
        apiToken: String,
        autoSync: Boolean = true,
        storageMode: String = "auto",
    ) {
        val safeMode = if (storageMode in listOf("auto", "mysql", "file")) storageMode else "auto"
        context.dataStore.edit { prefs ->
            prefs[Keys.CPANEL_BASE_URL] = baseUrl.trim()
            prefs[Keys.CPANEL_EMAIL] = email.trim()
            prefs[Keys.CPANEL_API_TOKEN] = apiToken.trim()
            prefs[Keys.AUTO_SYNC_ON_LAUNCH] = autoSync
            prefs[Keys.CPANEL_STORAGE_MODE] = safeMode
        }
    }

    suspend fun setCpanelStorageMode(storageMode: String) {
        val safeMode = if (storageMode in listOf("auto", "mysql", "file")) storageMode else "auto"
        context.dataStore.edit { it[Keys.CPANEL_STORAGE_MODE] = safeMode }
    }

    suspend fun setLastCloudSyncTimestamp(ts: Long) {
        context.dataStore.edit { it[Keys.LAST_CLOUD_SYNC_TS] = ts }
    }

    suspend fun addRecentSearch(query: String) {
        val clean = query.trim()
        if (clean.length < 2) return
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.RECENT_SEARCHES]
                ?.split("\u001F")
                ?.map { it.trim() }
                ?.filter { it.isNotEmpty() && !it.equals(clean, ignoreCase = true) }
                ?: emptyList()
            val updated = (listOf(clean) + current).take(10)
            prefs[Keys.RECENT_SEARCHES] = updated.joinToString("\u001F")
        }
    }

    suspend fun clearRecentSearches() {
        context.dataStore.edit { it.remove(Keys.RECENT_SEARCHES) }
    }

    suspend fun markInteractiveStoryCompleted(storyId: String) {
        val clean = storyId.trim()
        if (clean.isEmpty()) return
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.COMPLETED_INTERACTIVE_STORIES]
                ?.split(",")
                ?.map { it.trim() }
                ?.filter { it.isNotEmpty() }
                ?.toMutableSet()
                ?: mutableSetOf()
            current.add(clean)
            prefs[Keys.COMPLETED_INTERACTIVE_STORIES] = current.joinToString(",")
        }
    }

    suspend fun recordDailyPractice() {
        val today = todayIso()
        val yesterday = dateIsoOffset(-1)
        context.dataStore.edit { prefs ->
            val last = prefs[Keys.LAST_PRACTICE_DATE] ?: ""
            val currentStreak = prefs[Keys.DAILY_STREAK] ?: 0
            val newStreak = when (last) {
                today -> currentStreak.coerceAtLeast(1)
                yesterday -> currentStreak + 1
                else -> 1
            }
            prefs[Keys.LAST_PRACTICE_DATE] = today
            prefs[Keys.DAILY_STREAK] = newStreak
        }
    }

    companion object {
        fun todayIso(): String =
            SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

        fun dateIsoOffset(daysOffset: Int): String {
            val ms = System.currentTimeMillis() + daysOffset * 86_400_000L
            return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(ms))
        }
    }
}

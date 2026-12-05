package com.example.savewise.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.savewise.domain.model.AppLanguage
import com.example.savewise.domain.model.ThemePreference
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.saveWiseDataStore: DataStore<Preferences> by preferencesDataStore(name = "savewise_prefs")

data class AppPreferences(
    val onboardingSeen: Boolean = false,
    val guestModeActive: Boolean = false,
    val language: AppLanguage = AppLanguage.EN,
    val themePreference: ThemePreference = ThemePreference.DARK,
    val budgetAlertsEnabled: Boolean = true,
    val dueRemindersEnabled: Boolean = true,
    val lastSyncTimeMillis: Long = 0L,
    val lastSyncMessage: String = ""
)

class PreferencesManager(private val context: Context) {
    private object Keys {
        val ONBOARDING_SEEN = booleanPreferencesKey("onboarding_seen")
        val GUEST_MODE_ACTIVE = booleanPreferencesKey("guest_mode_active")
        val LANGUAGE = stringPreferencesKey("language")
        val THEME = stringPreferencesKey("theme_preference")
        val BUDGET_ALERTS = booleanPreferencesKey("budget_alerts_enabled")
        val DUE_REMINDERS = booleanPreferencesKey("due_reminders_enabled")
        val LAST_SYNC_TIME = longPreferencesKey("last_sync_time")
        val LAST_SYNC_MESSAGE = stringPreferencesKey("last_sync_message")
    }

    val preferences: Flow<AppPreferences> = context.saveWiseDataStore.data.map { prefs ->
        AppPreferences(
            onboardingSeen = prefs[Keys.ONBOARDING_SEEN] ?: false,
            guestModeActive = prefs[Keys.GUEST_MODE_ACTIVE] ?: false,
            language = AppLanguage.fromCode(prefs[Keys.LANGUAGE]),
            themePreference = prefs[Keys.THEME]?.let { ThemePreference.fromCode(it) } ?: ThemePreference.DARK,
            budgetAlertsEnabled = prefs[Keys.BUDGET_ALERTS] ?: true,
            dueRemindersEnabled = prefs[Keys.DUE_REMINDERS] ?: true,
            lastSyncTimeMillis = prefs[Keys.LAST_SYNC_TIME] ?: 0L,
            lastSyncMessage = prefs[Keys.LAST_SYNC_MESSAGE] ?: ""
        )
    }

    suspend fun setOnboardingSeen(seen: Boolean) {
        context.saveWiseDataStore.edit { it[Keys.ONBOARDING_SEEN] = seen }
    }

    suspend fun setGuestModeActive(active: Boolean) {
        context.saveWiseDataStore.edit { it[Keys.GUEST_MODE_ACTIVE] = active }
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.saveWiseDataStore.edit { it[Keys.LANGUAGE] = language.code }
    }

    suspend fun setThemePreference(theme: ThemePreference) {
        context.saveWiseDataStore.edit { it[Keys.THEME] = theme.code }
    }

    suspend fun setBudgetAlertsEnabled(enabled: Boolean) {
        context.saveWiseDataStore.edit { it[Keys.BUDGET_ALERTS] = enabled }
    }

    suspend fun setDueRemindersEnabled(enabled: Boolean) {
        context.saveWiseDataStore.edit { it[Keys.DUE_REMINDERS] = enabled }
    }

    suspend fun updateSyncMetadata(timeMillis: Long, message: String) {
        context.saveWiseDataStore.edit {
            it[Keys.LAST_SYNC_TIME] = timeMillis
            it[Keys.LAST_SYNC_MESSAGE] = message
        }
    }
}

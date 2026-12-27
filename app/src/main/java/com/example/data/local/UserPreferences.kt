package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "attendx_prefs")

class UserPreferences(private val context: Context) {
    private val THEME_KEY = stringPreferencesKey("theme_mode")
    private val TARGET_KEY = doublePreferencesKey("global_target_percentage")
    private val SELECTED_STATE_KEY = stringPreferencesKey("selected_indian_state")
    private val SELECTED_CALENDAR_ID_KEY = longPreferencesKey("selected_calendar_id")
    private val SELECTED_CALENDAR_NAME_KEY = stringPreferencesKey("selected_calendar_name")
    private val EXAM_REMINDERS_KEY = booleanPreferencesKey("exam_reminders_enabled")
    private val LAST_SYNC_KEY = longPreferencesKey("last_sync_timestamp")

    val themeModeFlow: Flow<ThemeMode> = context.dataStore.data.map { prefs ->
        val raw = prefs[THEME_KEY] ?: ThemeMode.SYSTEM.name
        try {
            ThemeMode.valueOf(raw)
        } catch (_: Exception) {
            ThemeMode.SYSTEM
        }
    }

    val globalTargetFlow: Flow<Double> = context.dataStore.data.map { prefs ->
        prefs[TARGET_KEY] ?: 75.0
    }

    val selectedStateFlow: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[SELECTED_STATE_KEY] ?: "All India"
    }

    val selectedCalendarIdFlow: Flow<Long?> = context.dataStore.data.map { prefs ->
        prefs[SELECTED_CALENDAR_ID_KEY]
    }

    val selectedCalendarNameFlow: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[SELECTED_CALENDAR_NAME_KEY] ?: ""
    }

    val examRemindersEnabledFlow: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[EXAM_REMINDERS_KEY] ?: false
    }

    val lastSyncTimestampFlow: Flow<Long> = context.dataStore.data.map { prefs ->
        prefs[LAST_SYNC_KEY] ?: 0L
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { prefs -> prefs[THEME_KEY] = mode.name }
    }

    suspend fun setGlobalTarget(target: Double) {
        context.dataStore.edit { prefs -> prefs[TARGET_KEY] = target }
    }

    suspend fun setSelectedState(state: String) {
        context.dataStore.edit { prefs -> prefs[SELECTED_STATE_KEY] = state }
    }

    suspend fun setSelectedCalendar(id: Long?, name: String) {
        context.dataStore.edit { prefs ->
            if (id != null) {
                prefs[SELECTED_CALENDAR_ID_KEY] = id
                prefs[SELECTED_CALENDAR_NAME_KEY] = name
            } else {
                prefs.remove(SELECTED_CALENDAR_ID_KEY)
                prefs.remove(SELECTED_CALENDAR_NAME_KEY)
            }
        }
    }

    suspend fun setExamRemindersEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs -> prefs[EXAM_REMINDERS_KEY] = enabled }
    }

    suspend fun setLastSyncTimestamp(timestamp: Long) {
        context.dataStore.edit { prefs -> prefs[LAST_SYNC_KEY] = timestamp }
    }
}

package com.example.myapplication.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException
import java.time.LocalDate

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "get_to_it_settings",
)

data class UserSettings(
    val notificationsEnabled: Boolean = true,
    val intervalMinutes: Int = 30,
    val startMinutes: Int = 8 * 60 + 30,
    val endMinutes: Int = 21 * 60 + 30,
    val pausedOn: String? = null,
    val onboardingComplete: Boolean = false,
) {
    fun isPausedToday(today: LocalDate = LocalDate.now()): Boolean =
        pausedOn == today.toString()
}

class PreferencesRepository(context: Context) {
    private val dataStore = context.applicationContext.settingsDataStore

    val settings: Flow<UserSettings> = dataStore.data
        .catch { error ->
            if (error is IOException) emit(emptyPreferences()) else throw error
        }
        .map { preferences ->
            UserSettings(
                notificationsEnabled = preferences[Keys.notificationsEnabled] ?: true,
                intervalMinutes = preferences[Keys.intervalMinutes] ?: 30,
                startMinutes = preferences[Keys.startMinutes] ?: (8 * 60 + 30),
                endMinutes = preferences[Keys.endMinutes] ?: (21 * 60 + 30),
                pausedOn = preferences[Keys.pausedOn],
                onboardingComplete = preferences[Keys.onboardingComplete] ?: false,
            )
        }

    suspend fun setOnboardingComplete(complete: Boolean) {
        dataStore.edit { it[Keys.onboardingComplete] = complete }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.notificationsEnabled] = enabled }
    }

    suspend fun setSchedule(startMinutes: Int, endMinutes: Int, intervalMinutes: Int) {
        require(startMinutes in 0 until endMinutes)
        require(endMinutes <= 24 * 60)
        require(intervalMinutes in setOf(15, 30, 60))
        dataStore.edit {
            it[Keys.startMinutes] = startMinutes
            it[Keys.endMinutes] = endMinutes
            it[Keys.intervalMinutes] = intervalMinutes
        }
    }

    suspend fun setPausedToday(paused: Boolean) {
        dataStore.edit { preferences ->
            if (paused) {
                preferences[Keys.pausedOn] = LocalDate.now().toString()
            } else {
                preferences.remove(Keys.pausedOn)
            }
        }
    }

    private object Keys {
        val notificationsEnabled = booleanPreferencesKey("notifications_enabled")
        val intervalMinutes = intPreferencesKey("interval_minutes")
        val startMinutes = intPreferencesKey("start_minutes")
        val endMinutes = intPreferencesKey("end_minutes")
        val pausedOn = stringPreferencesKey("paused_on")
        val onboardingComplete = booleanPreferencesKey("onboarding_complete")
    }
}

package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.pakDialDataStore by preferencesDataStore(name = "pakdial_prefs")

class ThemePreferences(private val context: Context) {

    private val darkModeKey = booleanPreferencesKey("is_dark_mode")

    val isDarkModeFlow: Flow<Boolean> = context.pakDialDataStore.data.map { prefs ->
        prefs[darkModeKey] ?: false // Default to Day Mode
    }

    suspend fun setDarkMode(enabled: Boolean) {
        context.pakDialDataStore.edit { prefs ->
            prefs[darkModeKey] = enabled
        }
    }
}

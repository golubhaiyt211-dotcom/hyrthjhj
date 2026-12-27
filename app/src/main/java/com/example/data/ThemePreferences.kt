package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.reelPulseDataStore by preferencesDataStore(name = "reelpulse_prefs")

class ThemePreferences(private val context: Context) {
    private val themeKey = stringPreferencesKey("theme_mode")
    private val ultraSmoothKey = booleanPreferencesKey("ultra_smooth_ui")

    val themeMode: Flow<ThemeMode> = context.reelPulseDataStore.data.map { prefs ->
        val raw = prefs[themeKey] ?: ThemeMode.DARK.name
        ThemeMode.entries.firstOrNull { it.name == raw } ?: ThemeMode.DARK
    }

    val ultraSmoothEnabled: Flow<Boolean> = context.reelPulseDataStore.data.map { prefs ->
        prefs[ultraSmoothKey] ?: true
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.reelPulseDataStore.edit { prefs ->
            prefs[themeKey] = mode.name
        }
    }

    suspend fun setUltraSmoothEnabled(enabled: Boolean) {
        context.reelPulseDataStore.edit { prefs ->
            prefs[ultraSmoothKey] = enabled
        }
    }
}

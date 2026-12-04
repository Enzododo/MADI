package com.noteflow.app.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsStore by preferencesDataStore(name = "noteflow_settings")

class SettingsRepository(context: Context) {
    private val store = context.applicationContext.settingsStore
    private val dark = booleanPreferencesKey("dark_theme")

    val darkTheme: Flow<Boolean> = store.data.map { it[dark] ?: false }

    suspend fun setDarkTheme(on: Boolean) { store.edit { it[dark] = on } }
}

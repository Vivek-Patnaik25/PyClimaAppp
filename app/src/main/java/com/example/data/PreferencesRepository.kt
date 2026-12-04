package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first

private val Context.pyClimaDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "pyclima_prefs"
)

class PreferencesRepository(private val context: Context) {

    companion object {
        const val DEFAULT_API_BASE_URL = "https://pyclimaappp.onrender.com/api"
        private val KEY_VIEW_MODE = stringPreferencesKey("view_mode")
        private val KEY_API_BASE_URL = stringPreferencesKey("api_base_url")
    }

    data class StoredPrefs(
        val viewMode: ViewMode,
        val apiBaseUrl: String
    )

    suspend fun load(): StoredPrefs {
        val prefs = context.pyClimaDataStore.data.first()
        val mode = ViewMode.fromId(prefs[KEY_VIEW_MODE])
        val apiUrl = prefs[KEY_API_BASE_URL]?.takeIf { it.isNotBlank() } ?: DEFAULT_API_BASE_URL
        return StoredPrefs(viewMode = mode, apiBaseUrl = apiUrl)
    }

    suspend fun saveViewMode(mode: ViewMode) {
        context.pyClimaDataStore.edit { prefs ->
            prefs[KEY_VIEW_MODE] = mode.id
        }
    }

    suspend fun saveApiBaseUrl(url: String) {
        context.pyClimaDataStore.edit { prefs ->
            prefs[KEY_API_BASE_URL] = url.trim().trimEnd('/')
        }
    }
}

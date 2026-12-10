package com.videomimic.app.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore("settings")

data class ApiSettings(val baseUrl: String, val apiKey: String, val model: String)

class SettingsStore(private val context: Context) {
    private val kBase = stringPreferencesKey("base_url")
    private val kKey = stringPreferencesKey("api_key")
    private val kModel = stringPreferencesKey("model")

    val settings: Flow<ApiSettings> = context.dataStore.data.map {
        ApiSettings(it[kBase] ?: "https://api.freellmapi.com/", it[kKey] ?: "", it[kModel] ?: "sora-2")
    }

    suspend fun current() = settings.first()

    suspend fun save(s: ApiSettings) = context.dataStore.edit {
        it[kBase] = s.baseUrl.trim().let { u -> if (u.endsWith("/")) u else "$u/" }
        it[kKey] = s.apiKey.trim()
        it[kModel] = s.model.trim()
    }
}

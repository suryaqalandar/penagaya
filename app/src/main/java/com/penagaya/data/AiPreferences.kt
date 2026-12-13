package com.penagaya.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.aiDataStore: DataStore<Preferences> by preferencesDataStore(name = "ai_settings")

object AiPreferences {
    private val API_KEY = stringPreferencesKey("gemini_api_key")

    fun getApiKey(context: Context): Flow<String?> {
        return context.aiDataStore.data.map { preferences ->
            preferences[API_KEY]
        }
    }

    suspend fun saveApiKey(context: Context, key: String) {
        context.aiDataStore.edit { preferences ->
            preferences[API_KEY] = key
        }
    }
}

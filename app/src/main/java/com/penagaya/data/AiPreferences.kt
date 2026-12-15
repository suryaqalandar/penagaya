package com.penagaya.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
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

    private val CLAUDE_KEY = stringPreferencesKey("claude_api_key")
    private val OPENAI_KEY = stringPreferencesKey("openai_api_key")

    /** Semua kunci Pena AI (urutan pakai: Claude → Gemini → ChatGPT). */
    fun getKeys(context: Context): Flow<com.penagaya.util.PenaAi.Keys> =
        context.aiDataStore.data.map { p -> com.penagaya.util.PenaAi.Keys(p[CLAUDE_KEY], p[API_KEY], p[OPENAI_KEY]) }

    suspend fun currentKeys(context: Context): com.penagaya.util.PenaAi.Keys = getKeys(context).first()

    suspend fun saveKey(context: Context, provider: com.penagaya.util.PenaAi.Provider, key: String) {
        val k = when (provider) {
            com.penagaya.util.PenaAi.Provider.CLAUDE -> CLAUDE_KEY
            com.penagaya.util.PenaAi.Provider.GEMINI -> API_KEY
            com.penagaya.util.PenaAi.Provider.OPENAI -> OPENAI_KEY
        }
        context.aiDataStore.edit { p -> if (key.isBlank()) p.remove(k) else p[k] = key.trim() }
    }

    /** Tambah satu kunci ke penyedia (kunci lama tetap; dipakai bergiliran). */
    suspend fun addKey(context: Context, provider: com.penagaya.util.PenaAi.Provider, key: String) {
        val now = currentKeys(context).list(provider)
        saveKey(context, provider, (now + key.trim()).distinct().joinToString("\n"))
    }

    /** Hapus satu kunci dari penyedia. */
    suspend fun removeKey(context: Context, provider: com.penagaya.util.PenaAi.Provider, key: String) {
        val now = currentKeys(context).list(provider)
        saveKey(context, provider, now.filter { it != key.trim() }.joinToString("\n"))
    }
}

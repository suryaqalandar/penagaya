package com.penagaya.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

val Context.reminderDataStore by preferencesDataStore(name = "reminder_prefs")

object ReminderPreferences {
    private val REMINDERS_JSON = stringPreferencesKey("reminders_json")

    fun getRemindersJson(context: Context): Flow<String?> =
        context.reminderDataStore.data.map { prefs -> prefs[REMINDERS_JSON] }

    suspend fun setRemindersJson(context: Context, json: String) {
        context.reminderDataStore.edit { prefs ->
            prefs[REMINDERS_JSON] = json
        }
    }
}




































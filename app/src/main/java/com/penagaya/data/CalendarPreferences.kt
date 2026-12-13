package com.penagaya.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.first

val Context.calendarDataStore by preferencesDataStore(name = "calendar_prefs")

object CalendarPreferences {
    private val HIJRI_OFFSET_DAYS = intPreferencesKey("hijri_offset_days")

    fun getHijriOffsetDays(context: Context): Flow<Int> =
        context.calendarDataStore.data.map { prefs -> prefs[HIJRI_OFFSET_DAYS] ?: 0 }

    suspend fun getHijriOffsetForBackup(context: Context): Int {
        return try {
            val prefs = context.calendarDataStore.data.first()
            prefs[HIJRI_OFFSET_DAYS] ?: 0
        } catch (_: Exception) { 0 }
    }

    suspend fun setHijriOffsetDays(context: Context, value: Int) {
        context.calendarDataStore.edit { prefs ->
            prefs[HIJRI_OFFSET_DAYS] = value
        }
    }
}




































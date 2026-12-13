package com.penagaya.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

val Context.profileDataStore by preferencesDataStore(name = "profile_prefs")

object ProfilePreferences {
    private val PROFILE_IMAGE_URI = stringPreferencesKey("profile_image_uri")

    fun getProfileImageUri(context: Context): Flow<String?> =
        context.profileDataStore.data.map { prefs -> prefs[PROFILE_IMAGE_URI] }

    suspend fun setProfileImageUri(context: Context, uri: String) {
        context.profileDataStore.edit { prefs ->
            prefs[PROFILE_IMAGE_URI] = uri
        }
    }
} 
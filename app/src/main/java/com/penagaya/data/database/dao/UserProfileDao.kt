package com.penagaya.data.database.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.penagaya.data.database.entity.UserProfile
import kotlinx.coroutines.flow.Flow

@Dao
interface UserProfileDao {
    @Upsert
    suspend fun upsertUserProfile(userProfile: UserProfile)

    @Query("SELECT * FROM user_profile WHERE id = 1")
    fun getUserProfile(): Flow<UserProfile?>
} 
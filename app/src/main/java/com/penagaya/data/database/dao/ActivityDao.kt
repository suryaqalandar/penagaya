package com.penagaya.data.database.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.penagaya.data.database.entity.Activity
import kotlinx.coroutines.flow.Flow

@Dao
interface ActivityDao {
    @Insert
    suspend fun insertActivity(activity: Activity)

    @Update
    suspend fun updateActivity(activity: Activity)

    @Delete
    suspend fun deleteActivity(activity: Activity)

    @Query("SELECT * FROM activities ORDER BY date ASC")
    fun getAllActivities(): Flow<List<Activity>>

    @Query("SELECT * FROM activities WHERE date BETWEEN :startDate AND :endDate ORDER BY date ASC")
    fun getActivitiesByDateRange(startDate: Long, endDate: Long): Flow<List<Activity>>

    @Query("SELECT * FROM activities WHERE activityName LIKE :searchQuery OR workDescription LIKE :searchQuery ORDER BY date ASC")
    fun searchActivities(searchQuery: String): Flow<List<Activity>>

    @Query("DELETE FROM activities")
    suspend fun deleteAllActivities()
}
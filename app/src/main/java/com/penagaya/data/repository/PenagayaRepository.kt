package com.penagaya.data.repository

import com.penagaya.data.database.dao.ActivityDao
import com.penagaya.data.database.dao.NoteDao
import com.penagaya.data.database.dao.UserProfileDao
import com.penagaya.data.database.entity.Activity
import com.penagaya.data.database.entity.Note
import com.penagaya.data.database.entity.UserProfile
import com.penagaya.util.Logger
import com.penagaya.util.AppMonitor
import com.penagaya.util.ErrorHandler
import kotlinx.coroutines.flow.Flow

class PenagayaRepository(
    private val userProfileDao: UserProfileDao,
    private val activityDao: ActivityDao,
    private val noteDao: NoteDao
) {

    // UserProfile methods
    fun getUserProfile(): Flow<UserProfile?> = userProfileDao.getUserProfile()

    suspend fun saveUserProfile(userProfile: UserProfile) {
        val startTime = System.currentTimeMillis()
        try {
            Logger.info("Saving user profile", "PenagayaApp-Repository")
            userProfileDao.upsertUserProfile(userProfile)
            
            val duration = System.currentTimeMillis() - startTime
            AppMonitor.trackDatabaseOperation("SAVE", "UserProfile", true, duration)
            Logger.info("User profile saved successfully", "PenagayaApp-Repository")
            
        } catch (e: Exception) {
            val duration = System.currentTimeMillis() - startTime
            AppMonitor.trackDatabaseOperation("SAVE", "UserProfile", false, duration)
            ErrorHandler.handleDatabaseError(null, "SAVE", "UserProfile", e)
            throw e
        }
    }

    // Activity methods
    fun getAllActivities(): Flow<List<Activity>> = activityDao.getAllActivities()

    fun getActivitiesByDate(date: Long): Flow<List<Activity>> {
        val calendar = java.util.Calendar.getInstance()
        calendar.timeInMillis = date
        calendar.set(java.util.Calendar.HOUR_OF_DAY, 0)
        calendar.set(java.util.Calendar.MINUTE, 0)
        calendar.set(java.util.Calendar.SECOND, 0)
        val startDate = calendar.timeInMillis

        calendar.set(java.util.Calendar.HOUR_OF_DAY, 23)
        calendar.set(java.util.Calendar.MINUTE, 59)
        calendar.set(java.util.Calendar.SECOND, 59)
        val endDate = calendar.timeInMillis

        return activityDao.getActivitiesByDateRange(startDate, endDate)
    }

    fun searchActivities(query: String): Flow<List<Activity>> {
        return activityDao.searchActivities("%$query%")
    }

    suspend fun addActivity(activity: Activity) {
        val startTime = System.currentTimeMillis()
        try {
            Logger.info("Adding new activity", "PenagayaApp-Repository")
            activityDao.insertActivity(activity)
            
            val duration = System.currentTimeMillis() - startTime
            AppMonitor.trackDatabaseOperation("INSERT", "Activity", true, duration)
            Logger.info("Activity added successfully", "PenagayaApp-Repository")
            
        } catch (e: Exception) {
            val duration = System.currentTimeMillis() - startTime
            AppMonitor.trackDatabaseOperation("INSERT", "Activity", false, duration)
            ErrorHandler.handleDatabaseError(null, "INSERT", "Activity", e)
            throw e
        }
    }

    suspend fun updateActivity(activity: Activity) {
        val startTime = System.currentTimeMillis()
        try {
            Logger.info("Updating activity: ${activity.id}", "PenagayaApp-Repository")
            activityDao.updateActivity(activity)
            
            val duration = System.currentTimeMillis() - startTime
            AppMonitor.trackDatabaseOperation("UPDATE", "Activity", true, duration)
            Logger.info("Activity updated successfully", "PenagayaApp-Repository")
            
        } catch (e: Exception) {
            val duration = System.currentTimeMillis() - startTime
            AppMonitor.trackDatabaseOperation("UPDATE", "Activity", false, duration)
            ErrorHandler.handleDatabaseError(null, "UPDATE", "Activity", e)
            throw e
        }
    }

    suspend fun deleteActivity(activity: Activity) {
        val startTime = System.currentTimeMillis()
        try {
            Logger.info("Deleting activity: ${activity.id}", "PenagayaApp-Repository")
            activityDao.deleteActivity(activity)
            
            val duration = System.currentTimeMillis() - startTime
            AppMonitor.trackDatabaseOperation("DELETE", "Activity", true, duration)
            Logger.info("Activity deleted successfully", "PenagayaApp-Repository")
            
        } catch (e: Exception) {
            val duration = System.currentTimeMillis() - startTime
            AppMonitor.trackDatabaseOperation("DELETE", "Activity", false, duration)
            ErrorHandler.handleDatabaseError(null, "DELETE", "Activity", e)
            throw e
        }
    }

    suspend fun deleteAllActivities() {
        val startTime = System.currentTimeMillis()
        try {
            Logger.info("Deleting all activities", "PenagayaApp-Repository")
            activityDao.deleteAllActivities()
            val duration = System.currentTimeMillis() - startTime
            AppMonitor.trackDatabaseOperation("DELETE_ALL", "Activity", true, duration)
            Logger.info("All activities deleted successfully", "PenagayaApp-Repository")
        } catch (e: Exception) {
            val duration = System.currentTimeMillis() - startTime
            AppMonitor.trackDatabaseOperation("DELETE_ALL", "Activity", false, duration)
            ErrorHandler.handleDatabaseError(null, "DELETE_ALL", "Activity", e)
            throw e
        }
    }

    // Note methods
    fun getAllNotes(): Flow<List<Note>> = noteDao.getAllNotes()

    fun searchNotes(query: String): Flow<List<Note>> {
        return noteDao.searchNotes("%$query%")
    }

    suspend fun addNote(note: Note) {
        val startTime = System.currentTimeMillis()
        try {
            Logger.info("Adding new note", "PenagayaApp-Repository")
            noteDao.insertNote(note)
            
            val duration = System.currentTimeMillis() - startTime
            AppMonitor.trackDatabaseOperation("INSERT", "Note", true, duration)
            Logger.info("Note added successfully", "PenagayaApp-Repository")
            
        } catch (e: Exception) {
            val duration = System.currentTimeMillis() - startTime
            AppMonitor.trackDatabaseOperation("INSERT", "Note", false, duration)
            ErrorHandler.handleDatabaseError(null, "INSERT", "Note", e)
            throw e
        }
    }

    suspend fun updateNote(note: Note) {
        val startTime = System.currentTimeMillis()
        try {
            Logger.info("Updating note: ${note.id}", "PenagayaApp-Repository")
            noteDao.updateNote(note)
            
            val duration = System.currentTimeMillis() - startTime
            AppMonitor.trackDatabaseOperation("UPDATE", "Note", true, duration)
            Logger.info("Note updated successfully", "PenagayaApp-Repository")
            
        } catch (e: Exception) {
            val duration = System.currentTimeMillis() - startTime
            AppMonitor.trackDatabaseOperation("UPDATE", "Note", false, duration)
            ErrorHandler.handleDatabaseError(null, "UPDATE", "Note", e)
            throw e
        }
    }

    suspend fun deleteNote(note: Note) {
        val startTime = System.currentTimeMillis()
        try {
            Logger.info("Deleting note: ${note.id}", "PenagayaApp-Repository")
            noteDao.deleteNote(note)
            
            val duration = System.currentTimeMillis() - startTime
            AppMonitor.trackDatabaseOperation("DELETE", "Note", false, duration)
            Logger.info("Note deleted successfully", "PenagayaApp-Repository")
            
        } catch (e: Exception) {
            val duration = System.currentTimeMillis() - startTime
            AppMonitor.trackDatabaseOperation("DELETE", "Note", false, duration)
            ErrorHandler.handleDatabaseError(null, "DELETE", "Note", e)
            throw e
        }
    }

    suspend fun deleteAllNotes() {
        val startTime = System.currentTimeMillis()
        try {
            Logger.info("Deleting all notes", "PenagayaApp-Repository")
            noteDao.deleteAllNotes()
            val duration = System.currentTimeMillis() - startTime
            AppMonitor.trackDatabaseOperation("DELETE_ALL", "Note", true, duration)
            Logger.info("All notes deleted successfully", "PenagayaApp-Repository")
        } catch (e: Exception) {
            val duration = System.currentTimeMillis() - startTime
            AppMonitor.trackDatabaseOperation("DELETE_ALL", "Note", false, duration)
            ErrorHandler.handleDatabaseError(null, "DELETE_ALL", "Note", e)
            throw e
        }
    }

    suspend fun getNoteById(noteId: Long): Note? {
        return noteDao.getNoteById(noteId)
    }
}
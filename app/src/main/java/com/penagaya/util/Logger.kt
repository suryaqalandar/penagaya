package com.penagaya.util

import android.content.Context
import android.util.Log
import java.io.File
import java.io.FileWriter
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.*

/**
 * Utility class untuk menangani logging aplikasi
 * Mendukung logging ke LogCat dan file log
 */
object Logger {
    private const val TAG = "PenagayaApp"
    private const val MAX_LOG_FILE_SIZE = 5 * 1024 * 1024 // 5MB
    private const val MAX_LOG_FILES = 5
    
    @Volatile private var logFile: File? = null
    @Volatile private var writeDebugToFile = true

    // Penulisan file log dipindah ke satu thread latar belakang agar tidak
    // memperlambat UI (sebelumnya setiap log menulis file di main thread).
    private val writer = java.util.concurrent.Executors.newSingleThreadExecutor { r ->
        Thread(r, "PenagayaLogger").apply { isDaemon = true; priority = Thread.MIN_PRIORITY }
    }
    private val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.getDefault())
    
    /**
     * Inisialisasi logger dengan context aplikasi
     */
    fun init(context: Context) {
        try {
            // Log DEBUG hanya disimpan ke file pada build debug
            writeDebugToFile = (context.applicationInfo.flags and
                android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE) != 0

            val logDir = File(context.filesDir, "logs")
            logFile = File(logDir, "app_log.txt")
            writer.execute {
                try {
                    if (!logDir.exists()) logDir.mkdirs()
                    cleanupOldLogs(logDir)
                } catch (e: Exception) {
                    Log.e(TAG, "Failed to prepare log dir", e)
                }
            }

            info("Logger initialized successfully")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to initialize logger", e)
        }
    }
    
    /**
     * Log level DEBUG
     */
    fun debug(message: String, tag: String = TAG) {
        Log.d(tag, message)
        writeToFile("DEBUG", tag, message, null)
    }
    
    /**
     * Log level INFO
     */
    fun info(message: String, tag: String = TAG) {
        Log.i(tag, message)
        writeToFile("INFO", tag, message, null)
    }
    
    /**
     * Log level WARNING
     */
    fun warning(message: String, tag: String = TAG) {
        Log.w(tag, message)
        writeToFile("WARNING", tag, message, null)
    }
    
    /**
     * Log level ERROR
     */
    fun error(message: String, throwable: Throwable? = null, tag: String = TAG) {
        Log.e(tag, message, throwable)
        writeToFile("ERROR", tag, message, throwable)
    }
    
    /**
     * Log error dengan context fitur
     */
    fun logFeatureError(feature: String, operation: String, error: Throwable, additionalInfo: String? = null) {
        val message = buildString {
            append("Feature: $feature")
            append(", Operation: $operation")
            if (additionalInfo != null) {
                append(", Info: $additionalInfo")
            }
        }
        error(message, error, "$TAG-$feature")
    }
    
    /**
     * Log performance untuk tracking waktu eksekusi
     */
    fun logPerformance(operation: String, startTime: Long, endTime: Long, tag: String = TAG) {
        val duration = endTime - startTime
        info("Performance: $operation took ${duration}ms", tag)
    }
    
    /**
     * Log user action untuk analytics
     */
    fun logUserAction(action: String, screen: String, additionalData: Map<String, Any>? = null) {
        val message = buildString {
            append("User Action: $action")
            append(", Screen: $screen")
            if (additionalData != null) {
                append(", Data: $additionalData")
            }
        }
        info(message, "$TAG-UserAction")
    }
    
    /**
     * Log database operation
     */
    fun logDatabaseOperation(operation: String, table: String, success: Boolean, error: Throwable? = null) {
        val message = "Database: $operation on $table - ${if (success) "SUCCESS" else "FAILED"}"
        if (success) {
            info(message, "$TAG-Database")
        } else {
            error(message, error, "$TAG-Database")
        }
    }
    
    /**
     * Log network operation
     */
    fun logNetworkOperation(url: String, method: String, responseCode: Int?, error: Throwable? = null) {
        val message = "Network: $method $url - Response: $responseCode"
        if (error == null && responseCode in 200..299) {
            info(message, "$TAG-Network")
        } else {
            error(message, error, "$TAG-Network")
        }
    }
    
    /**
     * Log file operation
     */
    fun logFileOperation(operation: String, filePath: String, success: Boolean, error: Throwable? = null) {
        val message = "File: $operation $filePath - ${if (success) "SUCCESS" else "FAILED"}"
        if (success) {
            info(message, "$TAG-File")
        } else {
            error(message, error, "$TAG-File")
        }
    }
    
    /**
     * Mendapatkan log file untuk debugging
     */
    fun getLogFile(context: Context): File? {
        return File(context.filesDir, "logs/app_log.txt")
    }
    
    /**
     * Clear log files
     */
    fun clearLogs(context: Context) {
        try {
            val logDir = File(context.filesDir, "logs")
            if (logDir.exists()) {
                logDir.listFiles()?.forEach { it.delete() }
            }
            info("Logs cleared successfully")
        } catch (e: Exception) {
            error("Failed to clear logs", e)
        }
    }
    
    /**
     * Menulis log ke file
     */
    private fun writeToFile(level: String, tag: String, message: String, throwable: Throwable?) {
        if (level == "DEBUG" && !writeDebugToFile) return
        val timestamp = synchronized(dateFormat) { dateFormat.format(Date()) }
        val task = Runnable { writeNow(level, tag, message, throwable, timestamp) }
        if (level == "ERROR") {
            // Error (termasuk crash) ditulis langsung agar tidak hilang saat proses berhenti
            task.run()
        } else {
            try { writer.execute(task) } catch (_: Exception) { task.run() }
        }
    }

    @Synchronized
    private fun writeNow(level: String, tag: String, message: String, throwable: Throwable?, timestamp: String) {
        try {
            logFile?.let { file ->
                file.parentFile?.let { if (!it.exists()) it.mkdirs() }
                if (file.length() > MAX_LOG_FILE_SIZE) {
                    rotateLogFile(file)
                }
                
                FileWriter(file, true).use { writer ->
                    val logEntry = buildString {
                        append("[$timestamp] $level/$tag: $message")
                        if (throwable != null) {
                            append("\n${Log.getStackTraceString(throwable)}")
                        }
                        append("\n")
                    }
                    writer.write(logEntry)
                }
            }
        } catch (e: IOException) {
            Log.e(TAG, "Failed to write to log file", e)
        }
    }
    
    /**
     * Rotate log file ketika ukuran terlalu besar
     */
    private fun rotateLogFile(currentFile: File) {
        try {
            val backupFile = File(currentFile.parent, "app_log_${System.currentTimeMillis()}.txt")
            currentFile.renameTo(backupFile)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to rotate log file", e)
        }
    }
    
    /**
     * Cleanup log files lama
     */
    private fun cleanupOldLogs(logDir: File) {
        try {
            val logFiles = logDir.listFiles { file -> 
                file.name.startsWith("app_log") && file.name.endsWith(".txt") 
            }?.sortedBy { it.lastModified() }
            
            logFiles?.let { files ->
                if (files.size > MAX_LOG_FILES) {
                    val filesToDelete = files.take(files.size - MAX_LOG_FILES)
                    filesToDelete.forEach { it.delete() }
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to cleanup old logs", e)
        }
    }
} 
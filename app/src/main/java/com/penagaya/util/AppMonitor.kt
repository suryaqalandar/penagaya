package com.penagaya.util

import android.content.Context
import android.os.SystemClock
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong

/**
 * Utility class untuk monitoring aplikasi dan analytics
 */
object AppMonitor {
    
    private val monitorScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val sessionStartTime = AtomicLong(System.currentTimeMillis())
    private val featureUsage = ConcurrentHashMap<String, AtomicLong>()
    private val errorCounts = ConcurrentHashMap<String, AtomicLong>()
    private val performanceMetrics = ConcurrentHashMap<String, MutableList<Long>>()
    
    /**
     * Start monitoring session
     */
    fun startSession(context: Context) {
        sessionStartTime.set(System.currentTimeMillis())
        Logger.info("App monitoring session started", "PenagayaApp-Monitor")
        
        // Log app startup metrics
        logAppStartup(context)
    }
    
    /**
     * Track feature usage
     */
    fun trackFeatureUsage(feature: String, action: String) {
        val key = "$feature:$action"
        featureUsage.getOrPut(key) { AtomicLong(0) }.incrementAndGet()
        
        Logger.logUserAction(action, feature)
        Logger.info("Feature usage tracked: $key", "PenagayaApp-Monitor")
    }
    
    /**
     * Track error occurrence
     */
    fun trackError(feature: String, errorType: String) {
        val key = "$feature:$errorType"
        errorCounts.getOrPut(key) { AtomicLong(0) }.incrementAndGet()
        
        Logger.warning("Error tracked: $key", "PenagayaApp-Monitor")
    }
    
    /**
     * Track performance metric
     */
    fun trackPerformance(operation: String, duration: Long) {
        performanceMetrics.getOrPut(operation) { mutableListOf() }.add(duration)
        
        Logger.logPerformance(operation, System.currentTimeMillis() - duration, System.currentTimeMillis())
    }
    
    /**
     * Track screen view
     */
    fun trackScreenView(screenName: String) {
        trackFeatureUsage("Screen", screenName)
        Logger.info("Screen viewed: $screenName", "PenagayaApp-Monitor")
    }
    
    /**
     * Track button click
     */
    fun trackButtonClick(screen: String, buttonName: String) {
        trackFeatureUsage("Button", "$screen:$buttonName")
        Logger.info("Button clicked: $screen/$buttonName", "PenagayaApp-Monitor")
    }
    
    /**
     * Track export operation
     */
    fun trackExport(exportType: String, success: Boolean, duration: Long) {
        val status = if (success) "SUCCESS" else "FAILED"
        trackFeatureUsage("Export", "$exportType:$status")
        trackPerformance("Export_$exportType", duration)
        
        Logger.info("Export tracked: $exportType - $status (${duration}ms)", "PenagayaApp-Monitor")
    }
    
    /**
     * Track database operation
     */
    fun trackDatabaseOperation(operation: String, table: String, success: Boolean, duration: Long) {
        val status = if (success) "SUCCESS" else "FAILED"
        trackFeatureUsage("Database", "$operation:$table:$status")
        trackPerformance("Database_$operation", duration)
        
        Logger.info("Database operation tracked: $operation on $table - $status (${duration}ms)", "PenagayaApp-Monitor")
    }
    
    /**
     * Track file operation
     */
    fun trackFileOperation(operation: String, fileType: String, success: Boolean, duration: Long) {
        val status = if (success) "SUCCESS" else "FAILED"
        trackFeatureUsage("File", "$operation:$fileType:$status")
        trackPerformance("File_$operation", duration)
        
        Logger.info("File operation tracked: $operation $fileType - $status (${duration}ms)", "PenagayaApp-Monitor")
    }
    
    /**
     * Get session duration
     */
    fun getSessionDuration(): Long {
        return System.currentTimeMillis() - sessionStartTime.get()
    }
    
    /**
     * Get feature usage statistics
     */
    fun getFeatureUsageStats(): Map<String, Long> {
        return featureUsage.mapValues { it.value.get() }
    }
    
    /**
     * Get error statistics
     */
    fun getErrorStats(): Map<String, Long> {
        return errorCounts.mapValues { it.value.get() }
    }
    
    /**
     * Get performance statistics
     */
    fun getPerformanceStats(): Map<String, PerformanceStats> {
        return performanceMetrics.mapValues { (operation, durations) ->
            val avg = durations.average()
            val min = durations.minOrNull() ?: 0
            val max = durations.maxOrNull() ?: 0
            PerformanceStats(avg, min, max, durations.size)
        }
    }
    
    /**
     * Generate monitoring report
     */
    fun generateReport(context: Context): String {
        val sessionDuration = getSessionDuration()
        val featureStats = getFeatureUsageStats()
        val errorStats = getErrorStats()
        val performanceStats = getPerformanceStats()
        
        return buildString {
            appendLine("=== PENAGAYA APP MONITORING REPORT ===")
            appendLine("Session Duration: ${sessionDuration}ms (${sessionDuration / 1000}s)")
            appendLine()
            appendLine("=== FEATURE USAGE ===")
            featureStats.forEach { (feature, count) ->
                appendLine("$feature: $count times")
            }
            appendLine()
            appendLine("=== ERROR STATISTICS ===")
            errorStats.forEach { (error, count) ->
                appendLine("$error: $count times")
            }
            appendLine()
            appendLine("=== PERFORMANCE STATISTICS ===")
            performanceStats.forEach { (operation, stats) ->
                appendLine("$operation:")
                appendLine("  Average: ${stats.average}ms")
                appendLine("  Min: ${stats.min}ms")
                appendLine("  Max: ${stats.max}ms")
                appendLine("  Count: ${stats.count}")
            }
        }
    }
    
    /**
     * Log monitoring report
     */
    fun logReport(context: Context) {
        val report = generateReport(context)
        Logger.info("Monitoring Report:\n$report", "PenagayaApp-Monitor")
    }
    
    /**
     * Reset monitoring data
     */
    fun resetMonitoring() {
        featureUsage.clear()
        errorCounts.clear()
        performanceMetrics.clear()
        sessionStartTime.set(System.currentTimeMillis())
        
        Logger.info("Monitoring data reset", "PenagayaApp-Monitor")
    }
    
    /**
     * Log app startup metrics
     */
    private fun logAppStartup(context: Context) {
        monitorScope.launch {
            try {
                val runtime = Runtime.getRuntime()
                val totalMemory = runtime.totalMemory()
                val freeMemory = runtime.freeMemory()
                val usedMemory = totalMemory - freeMemory
                
                Logger.info(
                    "App startup metrics: " +
                    "Total Memory: ${totalMemory / 1024 / 1024}MB, " +
                    "Used Memory: ${usedMemory / 1024 / 1024}MB, " +
                    "Free Memory: ${freeMemory / 1024 / 1024}MB",
                    "PenagayaApp-Monitor"
                )
                
            } catch (e: Exception) {
                Logger.error("Failed to log app startup metrics", e, "PenagayaApp-Monitor")
            }
        }
    }
    
    /**
     * Track memory usage
     */
    fun trackMemoryUsage() {
        monitorScope.launch {
            try {
                val runtime = Runtime.getRuntime()
                val totalMemory = runtime.totalMemory()
                val freeMemory = runtime.freeMemory()
                val usedMemory = totalMemory - freeMemory
                
                Logger.info(
                    "Memory usage: " +
                    "Used: ${usedMemory / 1024 / 1024}MB, " +
                    "Free: ${freeMemory / 1024 / 1024}MB, " +
                    "Total: ${totalMemory / 1024 / 1024}MB",
                    "PenagayaApp-Monitor"
                )
                
            } catch (e: Exception) {
                Logger.error("Failed to track memory usage", e, "PenagayaApp-Monitor")
            }
        }
    }
    
    /**
     * Data class untuk performance statistics
     */
    data class PerformanceStats(
        val average: Double,
        val min: Long,
        val max: Long,
        val count: Int
    )
} 
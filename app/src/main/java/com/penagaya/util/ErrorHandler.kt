package com.penagaya.util

import android.content.Context
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers

/**
 * Utility class untuk menangani error secara terpusat
 */
object ErrorHandler {
    
    private val errorScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    
    /**
     * Exception handler untuk coroutines
     */
    val coroutineExceptionHandler = CoroutineExceptionHandler { _, throwable ->
        Logger.error("Coroutine error occurred", throwable, "PenagayaApp-Coroutine")
    }
    
    /**
     * Handle error dengan logging dan optional user notification
     */
    fun handleError(
        context: Context?,
        feature: String,
        operation: String,
        error: Throwable,
        showUserNotification: Boolean = false,
        additionalInfo: String? = null
    ) {
        // Log error
        Logger.logFeatureError(feature, operation, error, additionalInfo)
        
        // Log additional context
        Logger.error(
            "Error context: Feature=$feature, Operation=$operation, " +
            "Thread=${Thread.currentThread().name}, " +
            "Time=${System.currentTimeMillis()}",
            null,
            "PenagayaApp-Context"
        )
        
        // Show user notification if needed
        if (showUserNotification) {
            showErrorNotification(context, feature, operation, error)
        }
    }
    
    /**
     * Handle error dengan retry mechanism
     */
    fun handleErrorWithRetry(
        context: Context?,
        feature: String,
        operation: String,
        error: Throwable,
        maxRetries: Int = 3,
        retryDelay: Long = 1000,
        retryAction: () -> Unit
    ) {
        Logger.warning(
            "Error occurred in $feature/$operation, attempting retry",
            "PenagayaApp-Retry"
        )
        
        errorScope.launch {
            var retryCount = 0
            while (retryCount < maxRetries) {
                try {
                    retryAction()
                    Logger.info("Retry successful for $feature/$operation", "PenagayaApp-Retry")
                    return@launch
                } catch (e: Exception) {
                    retryCount++
                    Logger.warning(
                        "Retry $retryCount/$maxRetries failed for $feature/$operation",
                        "PenagayaApp-Retry"
                    )
                    
                    if (retryCount >= maxRetries) {
                        Logger.error(
                            "Max retries reached for $feature/$operation",
                            e,
                            "PenagayaApp-Retry"
                        )
                        handleError(context, feature, operation, e)
                    } else {
                        kotlinx.coroutines.delay(retryDelay * retryCount)
                    }
                }
            }
        }
    }
    
    /**
     * Handle database error
     */
    fun handleDatabaseError(
        context: Context?,
        operation: String,
        table: String,
        error: Throwable
    ) {
        Logger.logDatabaseOperation(operation, table, false, error)
        
        // Log additional database context
        Logger.error(
            "Database error details: Operation=$operation, Table=$table, " +
            "ErrorType=${error.javaClass.simpleName}",
            error,
            "PenagayaApp-Database"
        )
    }
    
    /**
     * Handle network error
     */
    fun handleNetworkError(
        context: Context?,
        url: String,
        method: String,
        responseCode: Int?,
        error: Throwable
    ) {
        Logger.logNetworkOperation(url, method, responseCode, error)
        
        // Log network details
        Logger.error(
            "Network error details: URL=$url, Method=$method, " +
            "ResponseCode=$responseCode, ErrorType=${error.javaClass.simpleName}",
            error,
            "PenagayaApp-Network"
        )
    }
    
    /**
     * Handle file operation error
     */
    fun handleFileError(
        context: Context?,
        operation: String,
        filePath: String,
        error: Throwable
    ) {
        Logger.logFileOperation(operation, filePath, false, error)
        
        // Log file operation details
        Logger.error(
            "File operation error: Operation=$operation, Path=$filePath, " +
            "ErrorType=${error.javaClass.simpleName}",
            error,
            "PenagayaApp-File"
        )
    }
    
    /**
     * Handle UI error
     */
    fun handleUIError(
        context: Context?,
        screen: String,
        component: String,
        error: Throwable
    ) {
        Logger.logFeatureError("UI", "$screen/$component", error)
        
        // Log UI context
        Logger.error(
            "UI error details: Screen=$screen, Component=$component, " +
            "ErrorType=${error.javaClass.simpleName}",
            error,
            "PenagayaApp-UI"
        )
    }
    
    /**
     * Handle export error (PDF/Word)
     */
    fun handleExportError(
        context: Context?,
        exportType: String,
        operation: String,
        error: Throwable
    ) {
        Logger.logFeatureError("Export", "$exportType/$operation", error)
        
        // Log export details
        Logger.error(
            "Export error details: Type=$exportType, Operation=$operation, " +
            "ErrorType=${error.javaClass.simpleName}",
            error,
            "PenagayaApp-Export"
        )
    }
    
    /**
     * Show error notification to user
     */
    private fun showErrorNotification(
        context: Context?,
        feature: String,
        operation: String,
        error: Throwable
    ) {
        try {
            // Log notification attempt
            Logger.info(
                "Showing error notification for $feature/$operation",
                "PenagayaApp-Notification"
            )
            
            // TODO: Implement user notification (Toast, Snackbar, etc.)
            // For now, just log the attempt
            // Note: context might be null, so we don't use it for now
            
        } catch (e: Exception) {
            Logger.error("Failed to show error notification", e, "PenagayaApp-Notification")
        }
    }
    
    /**
     * Get error summary for debugging
     */
    fun getErrorSummary(error: Throwable): String {
        return buildString {
            append("Error Type: ${error.javaClass.simpleName}\n")
            append("Message: ${error.message}\n")
            append("Cause: ${error.cause?.message ?: "None"}\n")
            append("Stack Trace:\n")
            error.stackTrace.take(5).forEach { element ->
                append("  at ${element.className}.${element.methodName}(${element.fileName}:${element.lineNumber})\n")
            }
        }
    }
    
    /**
     * Check if error is recoverable
     */
    fun isRecoverableError(error: Throwable): Boolean {
        return when (error) {
            is OutOfMemoryError -> false
            is SecurityException -> false
            is IllegalArgumentException -> true
            is IllegalStateException -> true
            is RuntimeException -> true
            else -> true
        }
    }
    
    /**
     * Log performance metrics
     */
    fun logPerformanceMetrics(
        operation: String,
        startTime: Long,
        endTime: Long,
        additionalInfo: Map<String, Any>? = null
    ) {
        val duration = endTime - startTime
        val message = buildString {
            append("Performance: $operation took ${duration}ms")
            if (additionalInfo != null) {
                append(", Info: $additionalInfo")
            }
        }
        Logger.info(message, "PenagayaApp-Performance")
    }
} 
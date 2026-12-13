# Panduan Sistem Logging Penagaya App

## Overview

Sistem logging telah diimplementasikan untuk membantu developer dalam debugging dan monitoring aplikasi. Sistem ini terdiri dari beberapa komponen utama:

1. **Logger** - Utility class untuk logging dasar
2. **ErrorHandler** - Penanganan error terpusat
3. **AppMonitor** - Monitoring aplikasi dan analytics
4. **PenagayaApplication** - Application class dengan global error handling

## Komponen Utama

### 1. Logger (`com.penagaya.util.Logger`)

Utility class untuk logging dengan berbagai level:

```kotlin
// Log level dasar
Logger.debug("Debug message")
Logger.info("Info message")
Logger.warning("Warning message")
Logger.error("Error message", exception)

// Log dengan context fitur
Logger.logFeatureError("MainActivity", "onCreate", exception)

// Log performance
Logger.logPerformance("Database operation", startTime, endTime)

// Log user action
Logger.logUserAction("Button Click", "MainScreen", mapOf("button" to "export"))

// Log database operation
Logger.logDatabaseOperation("INSERT", "Activity", true, null)

// Log network operation
Logger.logNetworkOperation("https://api.example.com", "GET", 200, null)

// Log file operation
Logger.logFileOperation("WRITE", "/path/to/file.pdf", true, null)
```

### 2. ErrorHandler (`com.penagaya.util.ErrorHandler`)

Penanganan error terpusat dengan berbagai fitur:

```kotlin
// Handle error dasar
ErrorHandler.handleError(
    context = context,
    feature = "MainActivity",
    operation = "onCreate",
    error = exception,
    showUserNotification = true
)

// Handle error dengan retry
ErrorHandler.handleErrorWithRetry(
    context = context,
    feature = "Network",
    operation = "fetchData",
    error = exception,
    maxRetries = 3,
    retryDelay = 1000
) {
    // Retry action
}

// Handle error spesifik
ErrorHandler.handleDatabaseError(context, "INSERT", "Activity", exception)
ErrorHandler.handleNetworkError(context, "https://api.example.com", "GET", 500, exception)
ErrorHandler.handleFileError(context, "WRITE", "/path/to/file.pdf", exception)
ErrorHandler.handleUIError(context, "MainScreen", "Button", exception)
ErrorHandler.handleExportError(context, "PDF", "createPdf", exception)
```

### 3. AppMonitor (`com.penagaya.util.AppMonitor`)

Monitoring aplikasi dan analytics:

```kotlin
// Track feature usage
AppMonitor.trackFeatureUsage("Export", "PDF")
AppMonitor.trackScreenView("MainScreen")
AppMonitor.trackButtonClick("MainScreen", "ExportButton")

// Track performance
AppMonitor.trackPerformance("Database_INSERT", duration)

// Track export operation
AppMonitor.trackExport("PDF", true, duration)

// Track database operation
AppMonitor.trackDatabaseOperation("INSERT", "Activity", true, duration)

// Track file operation
AppMonitor.trackFileOperation("WRITE", "PDF", true, duration)

// Generate report
val report = AppMonitor.generateReport(context)
AppMonitor.logReport(context)
```

## Implementasi di Repository

Contoh implementasi di `PenagayaRepository`:

```kotlin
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
```

## Implementasi di Export

Contoh implementasi di `PdfExporter`:

```kotlin
fun createPdf(context: Context, ...) {
    val startTime = System.currentTimeMillis()
    Logger.info("Starting PDF export", "PenagayaApp-Export")
    
    try {
        // PDF creation logic
        
        val duration = System.currentTimeMillis() - startTime
        AppMonitor.trackExport("PDF", true, duration)
        Logger.info("PDF export completed successfully in ${duration}ms", "PenagayaApp-Export")
        
    } catch (e: IOException) {
        val duration = System.currentTimeMillis() - startTime
        AppMonitor.trackExport("PDF", false, duration)
        ErrorHandler.handleExportError(context, "PDF", "createPdf", e)
        // Handle error
    }
}
```

## Log File Management

Log files disimpan di `context.filesDir/logs/` dengan fitur:

- **Auto rotation** ketika file > 5MB
- **Max 5 log files** (file lama otomatis dihapus)
- **Timestamp** untuk setiap log entry
- **Stack trace** untuk error

### Mengakses Log Files

```kotlin
// Dapatkan log file
val logFile = Logger.getLogFile(context)

// Clear logs
Logger.clearLogs(context)
```

## Monitoring Report

Generate monitoring report untuk debugging:

```kotlin
// Generate dan log report
AppMonitor.logReport(context)

// Atau dapatkan report sebagai string
val report = AppMonitor.generateReport(context)
```

Report berisi:
- Session duration
- Feature usage statistics
- Error statistics
- Performance statistics

## Best Practices

### 1. Gunakan Tag yang Konsisten

```kotlin
// Gunakan tag yang deskriptif
Logger.info("Message", "PenagayaApp-Repository")
Logger.error("Error", exception, "PenagayaApp-Export")
```

### 2. Log Error dengan Context

```kotlin
// Jangan hanya log exception
Logger.error("Database error", exception)

// Tapi log dengan context lengkap
ErrorHandler.handleDatabaseError(context, "INSERT", "Activity", exception)
```

### 3. Track Performance

```kotlin
// Track waktu eksekusi
val startTime = System.currentTimeMillis()
// ... operation
val duration = System.currentTimeMillis() - startTime
AppMonitor.trackPerformance("Operation", duration)
```

### 4. Monitor Memory Usage

```kotlin
// Track memory usage secara berkala
AppMonitor.trackMemoryUsage()
```

### 5. Handle Uncaught Exceptions

Global error handler sudah diimplementasi di `PenagayaApplication`:

```kotlin
// Otomatis menangkap uncaught exceptions
// dan log ke file dengan context lengkap
```

## Debugging dengan Log Files

### 1. Akses Log Files

```bash
# Via ADB (untuk device yang terhubung)
adb shell run-as com.penagaya cat files/logs/app_log.txt

# Atau copy dari device
adb pull /data/data/com.penagaya/files/logs/app_log.txt
```

### 2. Filter Log

```bash
# Filter error saja
grep "ERROR" app_log.txt

# Filter berdasarkan tag
grep "PenagayaApp-Export" app_log.txt

# Filter berdasarkan waktu
grep "2024-01-15" app_log.txt
```

### 3. Analisis Performance

```kotlin
// Generate performance report
val performanceStats = AppMonitor.getPerformanceStats()
performanceStats.forEach { (operation, stats) ->
    println("$operation: avg=${stats.average}ms, min=${stats.min}ms, max=${stats.max}ms")
}
```

## Konfigurasi

### 1. Log Level

Saat ini semua log level diaktifkan. Untuk production, bisa dimodifikasi:

```kotlin
// Di Logger.kt, tambahkan flag
private const val LOG_LEVEL = BuildConfig.DEBUG ? "DEBUG" : "ERROR"
```

### 2. Log File Size

```kotlin
// Di Logger.kt
private const val MAX_LOG_FILE_SIZE = 5 * 1024 * 1024 // 5MB
private const val MAX_LOG_FILES = 5
```

### 3. Monitoring Interval

```kotlin
// Untuk memory tracking berkala
// Bisa ditambahkan timer di Application class
```

## Troubleshooting

### 1. Log File Tidak Terbentuk

- Pastikan permission WRITE_EXTERNAL_STORAGE sudah diberikan
- Cek `context.filesDir` dapat diakses
- Pastikan Logger.init() sudah dipanggil

### 2. Log Tidak Muncul

- Cek LogCat dengan tag "PenagayaApp"
- Pastikan tidak ada exception di Logger.writeToFile()
- Cek storage space di device

### 3. Performance Impact

- Log file operations di background thread
- Gunakan lazy initialization untuk Logger
- Batasi log level di production

## Kesimpulan

Sistem logging ini memberikan:

1. **Comprehensive Error Tracking** - Semua error tercatat dengan context lengkap
2. **Performance Monitoring** - Tracking waktu eksekusi setiap operasi
3. **User Analytics** - Tracking penggunaan fitur
4. **Debugging Support** - Log files untuk analisis offline
5. **Production Ready** - Auto rotation dan cleanup log files

Dengan sistem ini, developer dapat dengan mudah:
- Debug error yang terjadi di production
- Monitor performance aplikasi
- Analisis penggunaan fitur
- Track memory usage
- Generate comprehensive reports 
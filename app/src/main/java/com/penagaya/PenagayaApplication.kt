package com.penagaya

import android.app.Application
import android.content.Context
import com.penagaya.util.Logger
import com.penagaya.util.AppMonitor
import com.penagaya.util.ReminderNotificationManager
import kotlin.system.exitProcess

class PenagayaApplication : Application() {
    
    companion object {
        private lateinit var instance: PenagayaApplication
        
        fun getInstance(): PenagayaApplication = instance
    }
    
    override fun onCreate() {
        super.onCreate()
        instance = this
        
        // Inisialisasi logger
        Logger.init(this)
        com.penagaya.util.PenaKoreksi.muat(this)
        com.penagaya.util.PenaSampai.muat(this)

        // Kalender Hijriah versi LF PBNU: muat data lokal, lalu perbarui dari GitHub di latar belakang
        com.penagaya.util.CalendarUtils.init(this)
        com.penagaya.util.ArabicText.init(this)
        com.penagaya.util.HolidayUtils.init(this) // Libur Nasional & Cuti Bersama (SKB 3 Menteri)
        com.penagaya.util.PresensiReminder.createChannel(this)
        com.penagaya.util.PresensiReminder.deliver(this, dariAlarm = false) // jadwal yang baru lewat tidak boleh hilang tertimpa jadwal berikutnya
        com.penagaya.util.PresensiReminder.schedule(this) // pengingat presensi datang/pulang hari kerja
        Thread({
            com.penagaya.util.CalendarUtils.refreshFromNetwork(this)
            com.penagaya.util.HolidayUtils.refreshFromNetwork(this)
            // Jadwalkan pengingat presensi dengan data libur terbaru
            com.penagaya.util.PresensiReminder.schedule(this)
            com.penagaya.util.SkpPengingat.jadwalkan(this)
        }, "KalenderNU").apply {
            isDaemon = true
            priority = Thread.MIN_PRIORITY
        }.start()
        
        // Start monitoring
        AppMonitor.startSession(this)
        
        // Setup notification channel untuk reminders
        ReminderNotificationManager.createNotificationChannel(this)
        
        // Jadwalkan notifikasi pengingat harian
        ReminderNotificationManager.scheduleDailyActivityReminder(this)
        
        // Setup global error handler
        setupGlobalErrorHandler()
        
        Logger.info("PenagayaApplication initialized successfully")
    }
    
    /**
     * Setup global error handler untuk menangkap uncaught exceptions
     */
    private fun setupGlobalErrorHandler() {
        val defaultHandler = Thread.getDefaultUncaughtExceptionHandler()
        
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            try {
                Logger.error(
                    "Uncaught exception in thread: ${thread.name}",
                    throwable,
                    "PenagayaApp-Crash"
                )
                
                // Log informasi tambahan
                Logger.error(
                    "App crash detected - Penagaya Application",
                    null,
                    "PenagayaApp-Crash"
                )
                
                // Call default handler jika ada
                defaultHandler?.uncaughtException(thread, throwable)
                
            } catch (e: Exception) {
                // Fallback jika logging gagal
                defaultHandler?.uncaughtException(thread, throwable)
            }
        }
    }
    
    override fun attachBaseContext(base: Context?) {
        super.attachBaseContext(base)
        // Log saat context diattach
        Logger.debug("Base context attached")
    }
    
    override fun onLowMemory() {
        super.onLowMemory()
        Logger.warning("Low memory detected - clearing caches")
    }
    
    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        Logger.info("Memory trim level: $level")
    }
} 
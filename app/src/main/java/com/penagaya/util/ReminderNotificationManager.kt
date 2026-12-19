package com.penagaya.util

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.AlarmManagerCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.penagaya.MainActivity
import com.penagaya.R
import java.time.LocalDate
import java.time.ZoneId
import java.util.Calendar

object ReminderNotificationManager {
    const val CHANNEL_ID = "reminder_channel"
    private const val CHANNEL_NAME = "Pengingat Kegiatan"
    const val NOTIFICATION_ID_PREFIX = 1000
    const val DAILY_REMINDER_NOTIFICATION_ID = 9999
    private const val REQUEST_CODE_DAILY_REMINDER = 10001

    /**
     * Membuat channel notifikasi
     */
    fun createNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                CHANNEL_NAME,
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Notifikasi untuk mengingatkan kegiatan sehari sebelumnya dan pengingat harian mengisi kegiatan"
                enableVibration(true)
                enableLights(true)
                setShowBadge(true)
            }
            val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.createNotificationChannel(channel)
        }
    }

    /**
     * Menjadwalkan notifikasi untuk reminder sehari sebelum tanggal
     */
    fun scheduleReminderNotification(
        context: Context,
        reminderDate: LocalDate,
        reminderText: String,
        reminderIndex: Int
    ) {
        // Tanggal notifikasi = sehari sebelum reminder date
        val notificationDate = reminderDate.minusDays(1)
        
        // Hanya jadwalkan jika tanggal notifikasi belum lewat
        if (notificationDate.isBefore(LocalDate.now())) {
            return
        }

        // Konversi ke Calendar untuk waktu
        val calendar = Calendar.getInstance().apply {
            time = java.util.Date.from(
                notificationDate.atStartOfDay(ZoneId.systemDefault()).toInstant()
            )
            // Set waktu untuk jam 8 pagi
            set(Calendar.HOUR_OF_DAY, 8)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        // Jika waktu sudah lewat hari ini, set untuk besok
        if (calendar.timeInMillis <= System.currentTimeMillis()) {
            calendar.add(Calendar.DAY_OF_MONTH, 1)
        }

        val intent = Intent(context, ReminderNotificationReceiver::class.java).apply {
            putExtra("reminder_text", reminderText)
            putExtra("reminder_date", reminderDate.toString())
            putExtra("notification_id", NOTIFICATION_ID_PREFIX + reminderDate.hashCode() + reminderIndex)
        }

        val pendingIntent = PendingIntent.getBroadcast(
            context,
            (reminderDate.hashCode() + reminderIndex).hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            AlarmManagerCompat.setExactAndAllowWhileIdle(
                alarmManager,
                AlarmManager.RTC_WAKEUP,
                calendar.timeInMillis,
                pendingIntent
            )
        } else {
            @Suppress("DEPRECATION")
            alarmManager.setExact(
                AlarmManager.RTC_WAKEUP,
                calendar.timeInMillis,
                pendingIntent
            )
        }
    }

    /**
     * Membatalkan notifikasi untuk reminder tertentu
     */
    fun cancelReminderNotification(
        context: Context,
        reminderDate: LocalDate,
        reminderIndex: Int
    ) {
        val intent = Intent(context, ReminderNotificationReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            (reminderDate.hashCode() + reminderIndex).hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        alarmManager.cancel(pendingIntent)
    }

    /**
     * Menjadwalkan ulang semua notifikasi berdasarkan reminders
     */
    fun rescheduleAllReminders(
        context: Context,
        reminders: Map<LocalDate, List<String>>
    ) {
        // Batalkan semua notifikasi yang ada
        reminders.forEach { (date, items) ->
            items.forEachIndexed { index, _ ->
                cancelReminderNotification(context, date, index)
            }
        }

        // Buat channel notifikasi
        createNotificationChannel(context)

        // Jadwalkan ulang semua
        reminders.forEach { (date, items) ->
            items.forEachIndexed { index, text ->
                scheduleReminderNotification(context, date, text, index)
            }
        }
    }

    /**
     * Menjadwalkan notifikasi pengingat harian setiap Senin-Jumat jam 06:00
     */
    fun scheduleDailyActivityReminder(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        
        // Intent untuk notifikasi harian
        val intent = Intent(context, DailyActivityReminderReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            REQUEST_CODE_DAILY_REMINDER,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // Set waktu untuk jam 06:00 pagi
        val calendar = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 6)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        // Jika waktu sudah lewat hari ini, set untuk besok
        if (calendar.timeInMillis <= System.currentTimeMillis()) {
            calendar.add(Calendar.DAY_OF_MONTH, 1)
        }

        // Pastikan hari berikutnya adalah Senin-Jumat
        var dayOfWeek = calendar.get(Calendar.DAY_OF_WEEK)
        while (dayOfWeek == Calendar.SATURDAY || dayOfWeek == Calendar.SUNDAY) {
            calendar.add(Calendar.DAY_OF_MONTH, 1)
            dayOfWeek = calendar.get(Calendar.DAY_OF_WEEK)
        }

        // Untuk Android 12+, gunakan setExactAndAllowWhileIdle dengan interval harian
        // Kita perlu menjadwalkan untuk setiap hari kerja secara terpisah
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            // Jadwalkan untuk hari kerja berikutnya
            AlarmManagerCompat.setExactAndAllowWhileIdle(
                alarmManager,
                AlarmManager.RTC_WAKEUP,
                calendar.timeInMillis,
                pendingIntent
            )
        } else {
            @Suppress("DEPRECATION")
            // Untuk versi lama, gunakan setRepeating
            alarmManager.setRepeating(
                AlarmManager.RTC_WAKEUP,
                calendar.timeInMillis,
                AlarmManager.INTERVAL_DAY,
                pendingIntent
            )
        }
    }

    /**
     * Membatalkan notifikasi pengingat harian
     */
    fun cancelDailyActivityReminder(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, DailyActivityReminderReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            REQUEST_CODE_DAILY_REMINDER,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(pendingIntent)
    }
}

/**
 * BroadcastReceiver untuk menampilkan notifikasi
 */
class ReminderNotificationReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val reminderText = intent.getStringExtra("reminder_text") ?: "Pengingat kegiatan"
        val reminderDate = intent.getStringExtra("reminder_date")
        val notificationId = intent.getIntExtra("notification_id", ReminderNotificationManager.NOTIFICATION_ID_PREFIX)

        // Intent untuk membuka aplikasi
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            0,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // Build notifikasi
        val notification = NotificationCompat.Builder(context, ReminderNotificationManager.CHANNEL_ID)
            .setSmallIcon(com.penagaya.R.drawable.ic_stat_penagaya)
            .setColor(0xFF027F75.toInt())
            .setContentTitle("Pengingat Kegiatan")
            .setContentText(reminderText)
            .setStyle(NotificationCompat.BigTextStyle().bigText(reminderText))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        // Tampilkan notifikasi
        val notificationManager = NotificationManagerCompat.from(context)
        try {
            notificationManager.notify(notificationId, notification)
        } catch (e: SecurityException) {
            // Permission notifikasi mungkin tidak diberikan
            android.util.Log.e("ReminderNotification", "Tidak dapat menampilkan notifikasi: ${e.message}")
        }
    }
}

/**
 * BroadcastReceiver untuk notifikasi pengingat harian mengisi kegiatan
 */
class DailyActivityReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        // Cek apakah hari ini adalah hari kerja (Senin-Jumat)
        val calendar = Calendar.getInstance()
        val dayOfWeek = calendar.get(Calendar.DAY_OF_WEEK)
        
        // Hanya tampilkan notifikasi jika hari Senin-Jumat (2-6)
        if (dayOfWeek >= Calendar.MONDAY && dayOfWeek <= Calendar.FRIDAY) {
            // Intent untuk membuka aplikasi
            val openIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            }
            val pendingIntent = PendingIntent.getActivity(
                context,
                0,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            // Build notifikasi
            val notification = NotificationCompat.Builder(context, ReminderNotificationManager.CHANNEL_ID)
                .setSmallIcon(com.penagaya.R.drawable.ic_stat_penagaya)
                .setColor(0xFF027F75.toInt())
                .setContentTitle("Pengingat Mengisi Kegiatan")
                .setContentText("Jangan lupa untuk mengisi kegiatan hari ini!")
                .setStyle(NotificationCompat.BigTextStyle().bigText("Jangan lupa untuk mengisi kegiatan harian Anda hari ini."))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setDefaults(NotificationCompat.DEFAULT_ALL)
                .setAutoCancel(true)
                .setContentIntent(pendingIntent)
                .build()

            // Tampilkan notifikasi
            val notificationManager = NotificationManagerCompat.from(context)
            try {
                notificationManager.notify(ReminderNotificationManager.DAILY_REMINDER_NOTIFICATION_ID, notification)
            } catch (e: SecurityException) {
                android.util.Log.e("DailyReminder", "Tidak dapat menampilkan notifikasi: ${e.message}")
            }
        }

        // Jadwalkan ulang untuk hari kerja berikutnya
        ReminderNotificationManager.scheduleDailyActivityReminder(context)
    }
}


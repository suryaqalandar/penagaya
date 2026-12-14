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
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

/**
 * Pengingat presensi Pusaka (hanya mengingatkan; presensi tetap dilakukan sendiri di Pusaka).
 *
 * Jadwal:
 * - Presensi datang: Senin–Jumat pukul 07.00
 * - Presensi pulang: Senin–Kamis pukul 16.00, Jumat pukul 16.30
 * - Tidak ada pengingat pada Sabtu, Minggu, libur nasional, dan cuti bersama (data SKB 3 Menteri, [HolidayUtils]).
 *
 * Mengetuk notifikasi langsung membuka Pusaka di Penagaya.
 * Hanya satu alarm yang dipasang (pengingat berikutnya); setelah berbunyi, alarm berikutnya dipasang lagi.
 */
object PresensiReminder {
    private const val PREFS = "presensi_reminder"
    private const val KEY_ENABLED = "enabled"
    const val CHANNEL_ID = "presensi_channel"
    private const val REQUEST_CODE = 20101
    private const val NOTIFICATION_ID = 20102
    const val EXTRA_KIND = "kind"

    enum class Kind(val title: String, val text: String) {
        DATANG("Waktunya presensi datang", "Ketuk untuk membuka Pusaka dan melakukan presensi datang."),
        PULANG("Waktunya presensi pulang", "Ketuk untuk membuka Pusaka dan melakukan presensi pulang.")
    }

    data class Slot(val at: LocalDateTime, val kind: Kind)

    fun isEnabled(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY_ENABLED, true)

    fun setEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(KEY_ENABLED, enabled).apply()
        if (enabled) schedule(context) else cancel(context)
    }

    /** Hari kerja = Senin–Jumat dan bukan libur nasional / cuti bersama. */
    fun isWorkday(date: LocalDate): Boolean =
        date.dayOfWeek != DayOfWeek.SATURDAY && date.dayOfWeek != DayOfWeek.SUNDAY &&
            HolidayUtils.holidayFor(date) == null

    /** Jam pengingat pada [date] (kosong bila bukan hari kerja). */
    fun slotsOn(date: LocalDate): List<Slot> {
        if (!isWorkday(date)) return emptyList()
        val pulang = if (date.dayOfWeek == DayOfWeek.FRIDAY) LocalTime.of(16, 30) else LocalTime.of(16, 0)
        return listOf(
            Slot(date.atTime(7, 0), Kind.DATANG),
            Slot(date.atTime(pulang), Kind.PULANG)
        )
    }

    /** Pengingat berikutnya setelah [now] (mencari sampai 30 hari ke depan, cukup untuk libur panjang). */
    fun nextSlot(now: LocalDateTime): Slot? {
        for (d in 0..30) {
            val slot = slotsOn(now.toLocalDate().plusDays(d.toLong())).firstOrNull { it.at.isAfter(now) }
            if (slot != null) return slot
        }
        return null
    }

    fun createChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(CHANNEL_ID, "Pengingat Presensi", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "Pengingat presensi datang & pulang di Pusaka pada hari kerja"
                enableVibration(true)
            }
            (context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager).createNotificationChannel(channel)
        }
    }

    private fun alarmIntent(context: Context, kind: Kind?): PendingIntent {
        val intent = Intent(context, PresensiReminderReceiver::class.java).apply { kind?.let { putExtra(EXTRA_KIND, it.name) } }
        return PendingIntent.getBroadcast(
            context, REQUEST_CODE, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    /** Pasang alarm untuk pengingat berikutnya (dipanggil saat aplikasi dibuka, setelah HP menyala ulang, dan setelah alarm berbunyi). */
    fun schedule(context: Context) {
        if (!isEnabled(context)) return
        val slot = nextSlot(LocalDateTime.now()) ?: return
        val triggerAt = slot.at.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pi = alarmIntent(context, slot.kind)
        try {
            val canExact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || am.canScheduleExactAlarms()
            if (canExact) {
                AlarmManagerCompat.setExactAndAllowWhileIdle(am, AlarmManager.RTC_WAKEUP, triggerAt, pi)
            } else {
                // Tanpa izin alarm tepat waktu: bisa terlambat beberapa menit
                AlarmManagerCompat.setAndAllowWhileIdle(am, AlarmManager.RTC_WAKEUP, triggerAt, pi)
            }
            Logger.info("Pengingat presensi ${slot.kind} dijadwalkan ${slot.at}", "PenagayaApp-Presensi")
        } catch (e: Exception) {
            Logger.error("Gagal menjadwalkan pengingat presensi: ${e.message}", "PenagayaApp-Presensi")
        }
    }

    fun cancel(context: Context) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        am.cancel(alarmIntent(context, null))
    }

    fun showNotification(context: Context, kind: Kind) {
        createChannel(context)
        val open = Intent(context, MainActivity::class.java).apply {
            action = ShortcutHelper.ACTION_OPEN_PUSAKA
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentIntent = PendingIntent.getActivity(
            context, REQUEST_CODE + 1, open,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(kind.title)
            .setContentText(kind.text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(kind.text))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(contentIntent)
            .build()
        try {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
        } catch (_: SecurityException) {
            // Izin notifikasi belum diberikan
        }
    }
}

class PresensiReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val kind = intent.getStringExtra(PresensiReminder.EXTRA_KIND)
            ?.let { runCatching { PresensiReminder.Kind.valueOf(it) }.getOrNull() }
        // Periksa ulang: data libur bisa saja diperbarui setelah alarm dipasang
        if (kind != null && PresensiReminder.isEnabled(context) && PresensiReminder.isWorkday(LocalDate.now())) {
            PresensiReminder.showNotification(context, kind)
        }
        PresensiReminder.schedule(context)
    }
}

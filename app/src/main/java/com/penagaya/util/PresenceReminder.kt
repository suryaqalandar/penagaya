package com.penagaya.util

import android.Manifest
import android.app.*
import android.content.*
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import com.penagaya.ui.PresenceActivity
import java.time.*

internal object PresenceSchedule {
    val zone = ZoneId.of("Asia/Jakarta")
    fun next(after: Instant, years: Set<Int>, holiday: (LocalDate) -> Boolean): ZonedDateTime? {
        var day = after.atZone(zone).toLocalDate()
        val last = years.maxOrNull() ?: return null
        while (day.year <= last) {
            if (day.year in years && day.dayOfWeek.value <= 5 && !holiday(day)) {
                val exit = if (day.dayOfWeek == DayOfWeek.FRIDAY) LocalTime.of(16, 30) else LocalTime.of(16, 0)
                for (time in listOf(LocalTime.of(7, 0), exit)) {
                    val event = day.atTime(time).atZone(zone)
                    if (event.toInstant() > after) return event
                }
            }
            day = day.plusDays(1)
        }
        return null
    }
}

class PresenceReminder : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == FIRE) {
            val due = Instant.ofEpochMilli(intent.getLongExtra("due", 0L))
            val now = Instant.now()
            val day = due.atZone(PresenceSchedule.zone).toLocalDate()
            if (!now.isBefore(due) && Duration.between(due, now) < Duration.ofHours(1) &&
                day.year in HolidayUtils.calendarYears() && day.dayOfWeek.value <= 5 && HolidayUtils.holidayFor(day) == null) {
                notifyUser(context, due.atZone(PresenceSchedule.zone).hour == 7)
            }
        }
        schedule(context)
    }

    companion object {
        private const val FIRE = "com.penagaya.PRESENCE_REMINDER"
        private const val CHANNEL = "presence_reminders"
        private const val FLAGS = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE

        @Synchronized fun schedule(context: Context) {
            val alarms = context.getSystemService(AlarmManager::class.java)
            val next = PresenceSchedule.next(Instant.now(), HolidayUtils.calendarYears()) { HolidayUtils.holidayFor(it) != null }
            // Jika kalender belum tersedia, coba lagi esok hari tanpa menampilkan notifikasi.
            val whenMs = (next?.toInstant() ?: LocalDate.now(PresenceSchedule.zone).plusDays(1)
                .atStartOfDay(PresenceSchedule.zone).toInstant()).toEpochMilli()
            val intent = Intent(context, PresenceReminder::class.java).setAction(FIRE)
                .putExtra("due", if (next == null) 0L else whenMs)
            val event = PendingIntent.getBroadcast(context, 4061, intent, FLAGS)
            try {
                if (Build.VERSION.SDK_INT < 31 || alarms.canScheduleExactAlarms()) {
                    alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, whenMs, event)
                    return
                }
            } catch (_: SecurityException) { /* Akses alarm presisi bisa dicabut. */ }
            alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, whenMs, event)
        }

        private fun notifyUser(context: Context, morning: Boolean) {
            val notifications = context.getSystemService(NotificationManager::class.java)
            notifications.createNotificationChannel(NotificationChannel(CHANNEL, "Pengingat presensi Pusaka", NotificationManager.IMPORTANCE_HIGH))
            if (Build.VERSION.SDK_INT >= 33 && context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return
            val open = PendingIntent.getActivity(context, 4062, Intent(context, PresenceActivity::class.java), FLAGS)
            val title = if (morning) "Saatnya presensi masuk" else "Saatnya presensi pulang"
            notifications.notify(4063, NotificationCompat.Builder(context, CHANNEL)
                .setSmallIcon(android.R.drawable.ic_dialog_info).setContentTitle(title)
                .setContentText("Ketuk untuk membuka Presensi di Pusaka.")
                .setContentIntent(open).setAutoCancel(true).addAction(0, "Buka Presensi", open).build())
        }
    }
}

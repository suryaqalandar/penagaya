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
 * Selalu aktif (bawaan), seperti pengingat mengisi kegiatan harian.
 * Hanya satu alarm yang dipasang (pengingat berikutnya); setelah berbunyi, alarm berikutnya dipasang lagi.
 */
object PresensiReminder {
    const val CHANNEL_ID = "presensi_channel"
    private const val REQUEST_CODE = 20101
    private const val NOTIFICATION_ID = 20102
    /** Menit: alarm yang terlambat masih ditampilkan, dan jadwal yang belum tersampaikan ditampilkan saat aplikasi hidup. */
    private const val BATAS_ALARM = 180L
    private const val BATAS_BUKA = 60L

    enum class Kind(val title: String, val text: String) {
        DATANG("Waktunya presensi datang", "Ketuk untuk membuka Pusaka dan melakukan presensi datang."),
        PULANG("Waktunya presensi pulang", "Ketuk untuk membuka Pusaka dan melakukan presensi pulang.")
    }

    data class Slot(val at: LocalDateTime, val kind: Kind)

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

    /** Jam sekarang; diganti hanya di uji. */
    internal var jam: () -> LocalDateTime = { LocalDateTime.now() }

    /**
     * Pengingat yang waktunya sudah tiba pada [now] dan belum lewat lebih dari [batas] menit.
     * Alarm bisa berbunyi sepersekian detik lebih awal, jadi diberi kelonggaran beberapa detik.
     */
    fun dueSlot(now: LocalDateTime, batas: Long = BATAS_ALARM): Slot? =
        slotsOn(now.toLocalDate()).lastOrNull { !it.at.isAfter(now.plusSeconds(5)) }?.takeIf { now.isBefore(it.at.plusMinutes(batas)) }

    /**
     * Tampilkan pengingat yang waktunya tiba, sekali saja untuk tiap jadwal.
     * Jenisnya (datang atau pulang) selalu dihitung dari jam saat itu, tidak pernah dititipkan di alarm: titipan itu tertimpa
     * jadwal berikutnya bila aplikasi hidup bersamaan dengan bunyinya alarm, sehingga pukul 16.00 pernah tampil presensi datang.
     */
    @Synchronized
    fun deliver(context: Context, dariAlarm: Boolean) {
        val slot = dueSlot(jam(), if (dariAlarm) BATAS_ALARM else BATAS_BUKA) ?: return
        val catatan = context.getSharedPreferences("presensi_pengingat", Context.MODE_PRIVATE)
        val terakhir = catatan.getString("terakhir", null)
        // Baru dipasang: jangan menagih jadwal yang lewat sebelum aplikasinya ada
        if (terakhir == "${slot.at}" || terakhir == null && !dariAlarm) return
        if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) return
        catatan.edit().putString("terakhir", "${slot.at}").commit()
        showNotification(context, slot.kind)
    }

    private fun alarmIntent(context: Context): PendingIntent = PendingIntent.getBroadcast(
        context, REQUEST_CODE, Intent(context, PresensiReminderReceiver::class.java),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    /** Pasang alarm untuk pengingat berikutnya (dipanggil saat aplikasi dibuka, setelah HP menyala ulang, dan setelah alarm berbunyi). */
    fun schedule(context: Context) {
        val slot = nextSlot(jam()) ?: return
        val triggerAt = slot.at.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pi = alarmIntent(context)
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
            Logger.error("Gagal menjadwalkan pengingat presensi", e, "PenagayaApp-Presensi")
        }
    }

    fun showNotification(context: Context, kind: Kind) {
        createChannel(context)
        val open = Intent(context, MainActivity::class.java).apply {
            action = ShortcutHelper.ACTION_OPEN_PUSAKA
            putExtra(PusakaLaunch.EXTRA_PAGE, PusakaLaunch.PAGE_PRESENCE)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentIntent = PendingIntent.getActivity(
            context, REQUEST_CODE + 1, open,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_penagaya)
            .setColor(0xFF027F75.toInt())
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
        PresensiReminder.deliver(context, dariAlarm = true)
        PresensiReminder.schedule(context)
    }
}

package com.penagaya.util

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.time.LocalDate
import java.time.LocalDateTime

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class PresensiReminderTest {
    @Before fun setUp() {
        HolidayUtils.init(ApplicationProvider.getApplicationContext())
    }

    @Test fun jadwalHariKerja() {
        // Senin 14 Des 2026
        val senin = PresensiReminder.slotsOn(LocalDate.of(2026, 12, 14))
        assertEquals(listOf("07:00 DATANG", "16:00 PULANG"), senin.map { "${it.at.toLocalTime()} ${it.kind}" })
        // Jumat 18 Des 2026: pulang 16.30
        val jumat = PresensiReminder.slotsOn(LocalDate.of(2026, 12, 18))
        assertEquals(listOf("07:00 DATANG", "16:30 PULANG"), jumat.map { "${it.at.toLocalTime()} ${it.kind}" })
    }

    @Test fun libur() {
        assertTrue(PresensiReminder.slotsOn(LocalDate.of(2026, 12, 19)).isEmpty()) // Sabtu
        assertTrue(PresensiReminder.slotsOn(LocalDate.of(2026, 12, 20)).isEmpty()) // Minggu
        assertTrue(PresensiReminder.slotsOn(LocalDate.of(2026, 12, 24)).isEmpty()) // Kamis, cuti bersama Natal
        assertTrue(PresensiReminder.slotsOn(LocalDate.of(2026, 12, 25)).isEmpty()) // Jumat, libur nasional Natal
        // Setelah Rabu 23 Des pulang (16.00): 24 cuti bersama, 25 libur, 26–27 akhir pekan → Senin 28 Des 07.00
        val next = PresensiReminder.nextSlot(LocalDateTime.of(2026, 12, 23, 16, 0))!!
        assertEquals(LocalDateTime.of(2026, 12, 28, 7, 0), next.at)
        assertEquals(PresensiReminder.Kind.DATANG, next.kind)
    }

    @Test fun berikutnya() {
        val n1 = PresensiReminder.nextSlot(LocalDateTime.of(2026, 12, 14, 6, 0))!!
        assertEquals(LocalDateTime.of(2026, 12, 14, 7, 0), n1.at)
        val n2 = PresensiReminder.nextSlot(LocalDateTime.of(2026, 12, 14, 7, 0))!!
        assertEquals(LocalDateTime.of(2026, 12, 14, 16, 0), n2.at)
        val n3 = PresensiReminder.nextSlot(LocalDateTime.of(2026, 12, 18, 17, 0))!!  // Jumat sore → Senin
        assertEquals(LocalDateTime.of(2026, 12, 21, 7, 0), n3.at)
    }

    private val app get() = ApplicationProvider.getApplicationContext<android.app.Application>()
    private val papan get() = org.robolectric.Shadows.shadowOf(app.getSystemService(android.app.NotificationManager::class.java))
    private val alarm get() = org.robolectric.Shadows.shadowOf(app.getSystemService(android.app.AlarmManager::class.java))
    private fun judul() = papan.allNotifications.map { it.extras.getString(android.app.Notification.EXTRA_TITLE) }
    private fun pada(b: Int, t: Int, j: Int, m: Int, d: Int = 0) { PresensiReminder.jam = { LocalDateTime.of(2026, b, t, j, m, d) } }
    private fun bunyi() = PresensiReminderReceiver().onReceive(app, android.content.Intent())
    @org.junit.After fun pulihkan() { PresensiReminder.jam = { LocalDateTime.now() } }

    /** Kejadian 29 Des 2026: aplikasi hidup tepat saat alarm pulang berbunyi, dan yang tampil malah presensi datang. */
    @Test fun pulangTidakPernahMenjadiDatang() {
        pada(12, 29, 15, 0); PresensiReminder.schedule(app); val pi = alarm.scheduledAlarms.map { it.operation!! }.last { org.robolectric.Shadows.shadowOf(it).savedIntent.component?.className == PresensiReminderReceiver::class.java.name }
        pada(12, 29, 16, 0, 1); PresensiReminder.schedule(app) // aplikasi hidup: jadwal besok menimpa alarm yang sedang berbunyi
        pi.send(); org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
        assertEquals(listOf("Waktunya presensi pulang"), judul())
    }

    /** Satu jadwal satu pengingat, walau alarm dan aplikasi yang baru hidup sama-sama menyampaikannya. */
    @Test fun sekaliTiapJadwal() {
        pada(12, 29, 7, 0); bunyi(); assertEquals(listOf("Waktunya presensi datang"), judul()); app.getSystemService(android.app.NotificationManager::class.java).cancelAll()
        pada(12, 29, 7, 20); PresensiReminder.deliver(app, false); bunyi(); assertTrue(judul().isEmpty())
        // Alarm pulang hilang tertimpa: disampaikan saat aplikasi hidup, lalu tidak diulang
        pada(12, 29, 16, 0, 1); PresensiReminder.deliver(app, false); assertEquals(listOf("Waktunya presensi pulang"), judul()); app.getSystemService(android.app.NotificationManager::class.java).cancelAll(); bunyi(); assertTrue(judul().isEmpty())
        // Alarm berbunyi sedikit lebih awal tetap mengenali jadwalnya
        pada(12, 30, 6, 59, 58); bunyi(); assertEquals(listOf("Waktunya presensi datang"), judul())
    }

    @Test fun tidakMenagihYangSudahLewat() {
        pada(12, 29, 16, 20); PresensiReminder.deliver(app, false); assertTrue("baru dipasang", judul().isEmpty())
        pada(12, 29, 12, 0); bunyi(); assertTrue("sudah jauh lewat", judul().isEmpty()); pada(12, 25, 16, 0); bunyi(); assertTrue("libur", judul().isEmpty())
        // Setiap menit di hari kerja: sore tidak pernah datang, pagi tidak pernah pulang
        for (h in listOf(28, 29, 30, 31)) for (m in 0 until 1440) PresensiReminder.dueSlot(LocalDate.of(2026, 12, h).atStartOfDay().plusMinutes(m.toLong()))?.let { assertEquals(if (m < 720) PresensiReminder.Kind.DATANG else PresensiReminder.Kind.PULANG, it.kind) }
    }
}

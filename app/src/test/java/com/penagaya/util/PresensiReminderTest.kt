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
}

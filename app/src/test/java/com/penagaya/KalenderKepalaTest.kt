package com.penagaya

import com.penagaya.ui.keteranganBulan
import com.penagaya.util.CalendarUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class KalenderKepalaTest {
    private val kini = LocalDate.of(2026, 12, 27)
    @Test fun keterangan() {
        assertEquals(CalendarUtils.formatHijriDate(kini) + ", Ahad Pon", keteranganBulan(YearMonth.of(2026, 12), kini))
        val lain = keteranganBulan(YearMonth.of(2026, 10), kini); assertTrue(lain, " sampai " in lain); assertTrue("tanpa tanggal", lain.first().isLetter())
        assertEquals("tahunnya ditulis sekali", 1, Regex("14\\d\\d").findAll(lain).count())
    }
}

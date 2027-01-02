package com.penagaya.util

import org.junit.Assert.*
import org.junit.Test

/** Kapan pembaruan diperiksa sendiri: jeda 30 menit, dan enam jam sesudah "Nanti". */
class UpdateCheckerTest {
    private val menit = 60_000L; private val jam = 60 * menit; private val kini = 1_000 * jam
    private fun periksa(terakhir: Long, tunda: Long = 0, t: Long = kini) = UpdateChecker.waktunyaMemeriksa(t, terakhir, tunda)

    @Test fun jedaBiasa() { assertTrue(periksa(0)); assertFalse(periksa(kini - 29 * menit)); assertTrue(periksa(kini - 31 * menit)) }
    @Test fun sesudahNanti() {
        val tunda = kini + UpdateChecker.JEDA_NANTI_MS
        assertFalse(periksa(kini, tunda)); assertFalse(periksa(kini, tunda, kini + 5 * jam + 59 * menit)); assertTrue(periksa(kini, tunda, kini + 6 * jam))
    }
    /** Jam HP dimundurkan: tidak tertunda berhari-hari. */
    @Test fun jamDimundurkan() { assertTrue(periksa(kini, kini + 6 * jam, kini - 48 * jam)) }

    @Test fun catatanTanpaBarisVersi() {
        val t = UpdateChecker.bagianTeratas("# Changelog\n\n## Versi 3.2.0 — 2 Januari 2027\n\n### SKP\n* **Satu** hal\n\n## Versi 3.1.0 — 1 Januari 2027\n* Lama\n")
        org.junit.Assert.assertEquals("SKP\n• Satu hal", t)
        org.junit.Assert.assertNull(UpdateChecker.bagianTeratas("kosong"))
    }
}

package com.penagaya.util

import org.junit.Assert.assertTrue
import org.junit.Test

/** Skala halaman mengikuti lebar layar, bukan angka tetap (dulu 0,35: halaman hanya separuh layar saat HP diputar). */
class WebTampilanLebarTest {
    @Test fun skalaMengikutiLayar() {
        assertTrue(WebTampilanLebar.skrip(375f, false).trim().endsWith("})(375.00, 1280, 2000, false);"))
        assertTrue(WebTampilanLebar.skrip(834.6f, true).trim().endsWith("})(834.60, 1280, 2000, true);"))
        // Tablet yang lebih lebar dari 1280: halaman selebar layarnya
        assertTrue(WebTampilanLebar.skrip(1366f, false).trim().endsWith("})(1366.00, 1366, 2000, false);"))
        assertTrue("0.35" !in WebTampilanLebar.skrip(834f, false))
    }
}

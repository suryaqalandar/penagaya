package com.penagaya.util

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.time.LocalDateTime
import java.time.ZoneId

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class StatusBackupTest {
    private val wib = ZoneId.of("Asia/Jakarta")
    private fun ms(t: String) = LocalDateTime.parse(t).atZone(wib).toInstant().toEpochMilli()

    @Test
    fun waktuDibacaSepertiOrangMenyebutnya() {
        val kini = ms("2026-12-31T13:00:00")
        assertEquals("hari ini, 12.46", StatusBackup.kapan(ms("2026-12-31T12:46:00"), kini, wib))
        assertEquals("kemarin, 08.05", StatusBackup.kapan(ms("2026-12-30T08:05:00"), kini, wib))
        assertEquals("3 hari lalu", StatusBackup.kapan(ms("2026-12-28T23:00:00"), kini, wib))
        assertEquals("1 Desember 2026", StatusBackup.kapan(ms("2026-12-01T08:00:00"), kini, wib))
    }

    @Test
    fun gagalSekaliTidakMelupakanLokasi() {
        val s = StatusBackup("content://x").berhasil(1_000, 5, 2)
        assertEquals(KeadaanBackup.NYALA, s.keadaan)
        val g = s.gagal(2_000, java.io.IOException("tidak ada internet"))
        assertEquals(KeadaanBackup.TERHENTI, g.keadaan); assertEquals("content://x", g.uri); assertFalse(g.lokasiHilang)
        assertTrue(g.keterangan(3_000).endsWith("akan dicoba lagi"))
        val h = g.gagal(4_000, SecurityException()); assertTrue(h.lokasiHilang); assertEquals(2_000, h.gagalSejak)
        assertTrue(h.keterangan(5_000).endsWith("pilih lokasi lagi"))
        assertEquals(KeadaanBackup.NYALA, h.berhasil(6_000, 6, 2).keadaan)
        assertEquals(KeadaanBackup.BELUM, StatusBackup().keadaan)
    }

    @Test
    fun statusTersimpanDanTidakMasukBerkasBackup() {
        val c = ApplicationProvider.getApplicationContext<Context>()
        StatusBackup("content://x").berhasil(9_000, 5, 2).gagal(10_000, SecurityException()).simpan(c)
        val s = StatusBackup.baca(c, "content://x")
        assertEquals(9_000, s.terakhir); assertEquals(5, s.aktivitas); assertTrue(s.lokasiHilang)
        assertEquals(KeadaanBackup.BELUM, StatusBackup.baca(c, null).keadaan)
        assertTrue(c.getSharedPreferences("penagaya_prefs", Context.MODE_PRIVATE).all.keys.none { "gagal" in it || "terakhir" in it })
    }

    @Test
    fun berkasLamaYangLebihLengkapTidakLangsungDitimpa() {
        val isi = IsiBackup.dari("""{"userProfile":{},"activities":[{},{},{}],"notes":[{}]}""")!!
        assertEquals(3, isi.aktivitas); assertEquals(1, isi.catatan)
        assertTrue(isi.lebihLengkap(0, 0)); assertTrue(isi.lebihLengkap(3, 0)); assertFalse(isi.lebihLengkap(3, 1)); assertFalse(isi.lebihLengkap(9, 9))
        assertNull(IsiBackup.dari("catatan belanja")); assertNull(IsiBackup.dari("{\"a\":1}")); assertNull(IsiBackup.dari("[1,2]"))
        assertFalse(IsiBackup.dari("")!!.lebihLengkap(0, 0))
    }

    @Test
    fun namaLokasiDikenaliPengguna() {
        assertEquals("Google Drive", StatusBackup.namaLokasi("content://com.google.android.apps.docs.storage/document/a"))
        assertEquals("Penyimpanan HP", StatusBackup.namaLokasi("content://com.android.providers.downloads.documents/document/1"))
        assertEquals("Berkas pilihan Anda", StatusBackup.namaLokasi("content://lain/1"))
    }
}

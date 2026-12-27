package com.penagaya.util

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class NamaPdfEpaTest {
    private val kini = LocalDate.of(2026, 12, 27)
    private fun rinci(s: String) = NamaPdfEpa.nama(s, true, kini)

    @Test fun tanggalKegiatan() {
        assertEquals("01 Januari 2026", rinci("Detail Laporan Harian\nTanggal\nKamis, 1 Januari 2026\nJam 08:00"))
        assertEquals("01 Januari 2026", rinci("Detail Laporan Harian\nTanggal: 2026-01-01"))
        assertEquals("05 Agustus 2026", rinci("Tanggal Kegiatan : 05/08/2026")); assertEquals("09 Oktober 2026", rinci("09 Okt 2026")); assertEquals("09 Mei 2026", rinci("09-May-2026"))
        assertEquals("tanggal dibuat dilewati", "03 Maret 2026", rinci("Tanggal Dibuat 07 Maret 2026\nTanggal Kegiatan 03 Maret 2026"))
        assertEquals("tanpa label: yang pertama", "03 Maret 2026", rinci("Selasa, 03 Maret 2026\nDicetak 07 Maret 2026"))
    }
    @Test fun bukanTanggal() {
        assertEquals("27 Desember 2026", rinci("12 dokumen 2026, nomor 45/99/2026, 31 Februari 2026")); assertEquals("27 Desember 2026", rinci(""))
    }
    @Test fun halamanDaftar() {
        assertEquals("satu tanggal di halaman", "04 April 2026", NamaPdfEpa.nama("04 April 2026 rapat\n04 April 2026 penyuluhan", false, kini))
        assertEquals("banyak tanggal: hari ini", "27 Desember 2026", NamaPdfEpa.nama("04 April 2026\n05 April 2026", false, kini))
    }
}

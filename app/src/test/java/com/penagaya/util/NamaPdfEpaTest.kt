package com.penagaya.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class NamaPdfEpaTest {
    private fun rinci(s: String) = NamaPdfEpa.nama(s, true)

    @Test fun tanggalKegiatan() {
        assertEquals("01 Januari 2026", rinci("Detail Laporan Harian\nTanggal\nKamis, 1 Januari 2026\nJam 08:00"))
        assertEquals("01 Januari 2026", rinci("Detail Laporan Harian\nTanggal: 2026-01-01"))
        assertEquals("05 Agustus 2026", rinci("Tanggal Kegiatan : 05/08/2026")); assertEquals("09 Oktober 2026", rinci("09 Okt 2026")); assertEquals("09 Mei 2026", rinci("09-May-2026")); assertEquals("09 Mei 2026", rinci("Tgl. 09 Mei 2026"))
    }
    /** Berkasnya bukti dukung kegiatan: tanggal cetak dan pencatatan tidak boleh terpakai. */
    @Test fun bukanTanggalCetak() {
        assertEquals("03 Maret 2026", rinci("Dicetak 27 Desember 2026\nTanggal Dibuat 07 Maret 2026\nTanggal Kegiatan 03 Maret 2026"))
        assertEquals("tanpa label", "03 Maret 2026", rinci("Dicetak pada: 01 Februari 2026\nSelasa, 03 Maret 2026\n07 Maret 2026 09:00"))
        assertEquals("kegiatan didahulukan", "03 Maret 2026", rinci("Tanggal Laporan 05 Maret 2026\nTanggal Kegiatan 03 Maret 2026")); assertEquals("05 Maret 2026", rinci("Tanggal Laporan 05 Maret 2026"))
        assertNull(rinci("Dicetak 27 Desember 2026")); assertNull(rinci("12 dokumen 2026, nomor 45/99/2026, 31 Februari 2026")); assertNull(rinci(""))
        assertNull("jam di kepala halaman", NamaPdfEpa.nama("Minggu, 27 Desember 2026 23.56\nDaftar Laporan", false))
    }
    @Test fun halamanDaftar() {
        fun daftar(s: String) = NamaPdfEpa.nama("Minggu, 27 Desember 2026", false, s)
        assertEquals("04 April 2026", daftar("04 April 2026\n04 April 2026")); assertEquals("04 sampai 09 April 2026", daftar("09 April 2026\n04 April 2026"))
        assertEquals("30 April sampai 02 Mei 2026", daftar("30-04-2026\n02-05-2026")); assertEquals("31 Desember 2025 sampai 02 Januari 2026", daftar("2026-01-02\n2025-12-31"))
        assertEquals("tanpa tabel, memakai labelnya", "04 April 2026", NamaPdfEpa.nama("Minggu, 27 Desember 2026\nTanggal: 04 April 2026", false))
    }
}

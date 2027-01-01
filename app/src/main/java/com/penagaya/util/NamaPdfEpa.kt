package com.penagaya.util

import java.time.LocalDate

/** Nama berkas PDF dari e-PA: tanggal kegiatan yang tertulis di laporannya, mis. "01 Januari 2026". Bukan tanggal cetaknya. */
object NamaPdfEpa {
    private val BULAN = listOf(
        listOf("januari", "january", "jan"), listOf("februari", "february", "feb", "peb"), listOf("maret", "march", "mar"), listOf("april", "apr"),
        listOf("mei", "may"), listOf("juni", "june", "jun"), listOf("juli", "july", "jul"), listOf("agustus", "august", "agu", "agt", "ags", "aug"),
        listOf("september", "sep", "sept"), listOf("oktober", "october", "okt", "oct"), listOf("november", "nopember", "nov", "nop"), listOf("desember", "december", "des", "dec")
    )
    private val POLA = Regex("""\b(\d{4})-(\d{2})-(\d{2})\b|\b(\d{1,2})[/.-](\d{1,2})[/.-](\d{4})\b|\b(\d{1,2})[\s./-]+(\p{L}{3,9})[\s.,/-]+(\d{4})\b""")
    private const val PENCATATAN = """di|input|entri|kirim|lahir|unggah|verifikasi|persetujuan|ubah|update|cetak|create"""
    /** Label tanggal kegiatan; tanggal pencatatan dan pencetakan tidak termasuk. */
    private val LABEL = Regex("""(?i)\b(?:tanggal|tgl|pelaksanaan)\b(?!\s*\.?\s*(?:$PENCATATAN))""")
    private val BUKAN = Regex("""(?i)\b(?:dibuat|dicetak|cetak|diinput|dikirim|diunggah|diverifikasi|disetujui|diperbarui|diubah|lahir|created|updated|printed)\b[^\d]{0,30}$""")

    private fun semua(teks: String): List<Pair<Int, LocalDate>> = POLA.findAll(teks).mapNotNull { m ->
        val g = m.groupValues
        val (t, b, h) = when {
            g[1].isNotEmpty() -> Triple(g[1].toInt(), g[2].toInt(), g[3].toInt())
            g[4].isNotEmpty() -> Triple(g[6].toInt(), g[5].toInt(), g[4].toInt())
            else -> Triple(g[9].toInt(), BULAN.indexOfFirst { g[8].lowercase() in it } + 1, g[7].toInt())
        }
        if (t !in 2000..2100) null else try { m.range.first to LocalDate.of(t, b, h) } catch (_: java.time.DateTimeException) { null }
    }.filterNot { (i, _) -> BUKAN.containsMatchIn(teks.substring((i - 45).coerceAtLeast(0), i)) }.toList()

    /** Label yang paling tegas menyebut kegiatan didahulukan daripada "Tanggal" atau "Tanggal Laporan". */
    private val UTAMA = Regex("""(?i)\b(?:(?:tanggal|tgl)\.?\s*(?:kegiatan|pelaksanaan)|pelaksanaan)\b""")
    /** Tanggal yang tertulis tepat sesudah labelnya. */
    private fun berlabel(teks: String): List<LocalDate> = semua(teks).let { ada ->
        fun cari(label: Regex) = label.findAll(teks).mapNotNull { l -> ada.firstOrNull { it.first in l.range.last..l.range.last + 60 }?.second }.toList()
        cari(UTAMA).ifEmpty { cari(LABEL) }
    }

    private fun tulis(t: LocalDate, bulan: Boolean = true, tahun: Boolean = true) = "%02d".format(t.dayOfMonth) + (if (bulan) " ${Skp.bulan(t)}" else "") + if (tahun) " ${t.year}" else ""

    /** Tanggal yang tertulis di nama berkas, mis. "05 Januari 2027" atau "24 Des 2026". */
    fun tanggal(nama: String): LocalDate? = semua(nama).lastOrNull()?.second

    /**
     * Nama berkas dari isi halaman, atau null bila tanggal kegiatannya tidak ditemukan. Tidak pernah memakai tanggal cetak,
     * karena berkasnya menjadi bukti dukung kegiatan itu.
     * [rincian]: teks jendela rincian satu laporan. [tabel]: isi kolom tanggal di halaman daftar; bila berbeda-beda, namanya rentang tanggal.
     */
    fun nama(teks: String, rincian: Boolean, tabel: String = ""): String? {
        if (rincian) return (berlabel(teks).firstOrNull() ?: semua(teks).minOfOrNull { it.second })?.let { tulis(it) } // tanpa label: kegiatan selalu lebih dulu daripada pencatatannya
        val ada = semua(tabel).map { it.second }.ifEmpty { berlabel(teks) }
        val a = ada.minOrNull() ?: return null; val z = ada.max()
        return if (a == z) tulis(a) else tulis(a, a.monthValue != z.monthValue || a.year != z.year, a.year != z.year) + " sampai " + tulis(z)
    }
}

package com.penagaya.util

import java.time.LocalDate

/** Nama berkas PDF dari e-PA: tanggal kegiatan yang tertulis di laporannya, mis. "01 Januari 2026". */
object NamaPdfEpa {
    private val BULAN = listOf(
        listOf("januari", "january", "jan"), listOf("februari", "february", "feb", "peb"), listOf("maret", "march", "mar"), listOf("april", "apr"),
        listOf("mei", "may"), listOf("juni", "june", "jun"), listOf("juli", "july", "jul"), listOf("agustus", "august", "agu", "agt", "ags", "aug"),
        listOf("september", "sep", "sept"), listOf("oktober", "october", "okt", "oct"), listOf("november", "nopember", "nov", "nop"), listOf("desember", "december", "des", "dec")
    )
    private val POLA = Regex("""\b(\d{4})-(\d{2})-(\d{2})\b|\b(\d{1,2})[/.-](\d{1,2})[/.-](\d{4})\b|\b(\d{1,2})[\s./-]+(\p{L}{3,9})[\s.,/-]+(\d{4})\b""")
    /** Tanggal pencatatan bukan tanggal kegiatan. */
    private val LABEL = Regex("""(?i)\btanggal\b(?!\s*(?:di|input|entri|kirim|lahir|lapor|unggah|verifikasi|persetujuan|ubah|update|cetak))""")

    private fun semua(teks: String): List<Pair<Int, LocalDate>> = POLA.findAll(teks).mapNotNull { m ->
        val g = m.groupValues
        val (t, b, h) = when {
            g[1].isNotEmpty() -> Triple(g[1].toInt(), g[2].toInt(), g[3].toInt())
            g[4].isNotEmpty() -> Triple(g[6].toInt(), g[5].toInt(), g[4].toInt())
            else -> Triple(g[9].toInt(), BULAN.indexOfFirst { g[8].lowercase() in it } + 1, g[7].toInt())
        }
        if (t !in 2000..2100) null else try { m.range.first to LocalDate.of(t, b, h) } catch (_: java.time.DateTimeException) { null }
    }.toList()

    /** [rincian]: teks jendela rincian satu laporan. Selain itu halaman biasa, yang tanggalnya dipakai hanya bila cuma ada satu. */
    fun tanggal(teks: String, rincian: Boolean): LocalDate? {
        val ada = semua(teks)
        if (!rincian) return ada.map { it.second }.distinct().singleOrNull()
        return LABEL.findAll(teks).firstNotNullOfOrNull { l -> ada.firstOrNull { it.first in l.range.last..l.range.last + 60 } }?.second ?: ada.firstOrNull()?.second
    }

    fun nama(teks: String, rincian: Boolean, hariIni: LocalDate = LocalDate.now()): String =
        (tanggal(teks, rincian) ?: hariIni).let { "%02d %s %d".format(it.dayOfMonth, Skp.bulan(it), it.year) }
}

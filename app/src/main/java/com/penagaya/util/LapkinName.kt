package com.penagaya.util

import java.util.Calendar

/** Nama berkas ekspor laporan kerja: "Lapkin November 2026". */
object LapkinName {
    private val BULAN = listOf(
        "Januari", "Februari", "Maret", "April", "Mei", "Juni",
        "Juli", "Agustus", "September", "Oktober", "November", "Desember"
    )

    /**
     * [month] 0–11 dan [year] dari filter bulan yang sedang dipilih. Bila tidak ada filter, bulan diambil
     * dari tanggal kegiatan yang diekspor: satu bulan → "Lapkin November 2026", beberapa bulan →
     * "Lapkin Oktober - Desember 2026" (atau "Lapkin Desember 2026 - Januari 2027"); tanpa kegiatan → bulan ini.
     */
    fun of(month: Int?, year: Int?, activityDates: List<Long>, now: Long = System.currentTimeMillis()): String {
        if (month != null && year != null && month in 0..11) return "Lapkin ${BULAN[month]} $year"
        fun ym(t: Long) = Calendar.getInstance().apply { timeInMillis = t }.let { it.get(Calendar.YEAR) * 12 + it.get(Calendar.MONTH) }
        val months = activityDates.map(::ym)
        val first = months.minOrNull() ?: ym(now)
        val last = months.maxOrNull() ?: ym(now)
        fun name(v: Int) = BULAN[v % 12]
        fun yr(v: Int) = v / 12
        return when {
            first == last -> "Lapkin ${name(first)} ${yr(first)}"
            yr(first) == yr(last) -> "Lapkin ${name(first)} - ${name(last)} ${yr(last)}"
            else -> "Lapkin ${name(first)} ${yr(first)} - ${name(last)} ${yr(last)}"
        }
    }
}

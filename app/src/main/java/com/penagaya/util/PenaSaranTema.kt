package com.penagaya.util

import java.time.LocalDate

/** Saran tema di halaman awal Pena AI: hanya menjelang hari besar Islam, paling banyak dua. */
internal object PenaSaranTema {
    data class Saran(val judul: String, val ket: String, val isi: String)
    private class Hari(val bulan: Int, val tanggal: Int, val judul: String, val isi: String)

    const val JARAK = 10
    private val HARI = listOf(
        Hari(1, 1, "Khutbah Tahun Baru Hijriah", "Buatkan khutbah Jumat tentang Tahun Baru Hijriah"),
        Hari(1, 10, "Kultum Hari Asyura", "Buatkan kultum tentang keutamaan hari Asyura"),
        Hari(3, 12, "Khutbah Maulid Nabi", "Buatkan khutbah Jumat tentang Maulid Nabi Muhammad"),
        Hari(7, 1, "Kultum menyambut Rajab", "Buatkan kultum tentang keutamaan bulan Rajab"),
        Hari(7, 27, "Khutbah Isra Mi'raj", "Buatkan khutbah Jumat tentang Isra Mi'raj"),
        Hari(8, 1, "Kultum menyambut Sya'ban", "Buatkan kultum tentang keutamaan bulan Sya'ban"),
        Hari(8, 15, "Kultum Nisfu Sya'ban", "Buatkan kultum tentang malam Nisfu Sya'ban"),
        Hari(9, 1, "Khutbah menyambut Ramadan", "Buatkan khutbah Jumat tentang menyambut bulan Ramadan"),
        Hari(9, 17, "Kultum Nuzulul Qur'an", "Buatkan kultum tentang Nuzulul Qur'an"),
        Hari(10, 1, "Khutbah Idul Fitri", "Buatkan khutbah Idul Fitri"),
        Hari(12, 1, "Kultum awal Dzulhijjah", "Buatkan kultum tentang keutamaan sepuluh hari pertama Dzulhijjah"),
        Hari(12, 10, "Khutbah Idul Adha", "Buatkan khutbah Idul Adha")
    )

    fun saran(hari: LocalDate, hijri: (LocalDate) -> CalendarUtils.HijriDate): List<Saran> = (0..JARAK).mapNotNull { n ->
        val h = hijri(hari.plusDays(n.toLong())); val x = HARI.firstOrNull { it.bulan == h.month && it.tanggal == h.day } ?: return@mapNotNull null
        Saran(x.judul, "${h.day} ${h.monthName.replace("Ramadhan", "Ramadan")}, " + when (n) { 0 -> "hari ini"; 1 -> "besok"; else -> "$n hari lagi" }, x.isi)
    }.take(2)
}

package com.penagaya.util

import android.content.Context
import com.penagaya.util.PenaAi.Mode

/** Panjang jawaban pilihan pengguna. [PENDEK] = perilaku bawaan, tanpa petunjuk tambahan. */
enum class PenaPanjang(val label: String, val note: String) {
    PENDEK("Pendek", "Inti jawaban dan dalilnya"),
    SEDANG("Sedang", "Penjelasan lebih lengkap"),
    PANJANG("Panjang", "Rincian, perbandingan, dan contoh"),
    MENDALAM("Detail dan mendalam", "Tuntas, tetapi lebih lama");

    /** Petunjuk panjang untuk satu jenis tugas; kosong bila tidak berlaku (terjemah, merapikan teks, Lapkin). */
    fun rule(mode: Mode): String {
        if (this == PENDEK || mode == Mode.TERJEMAH || mode == Mode.RAPIKAN || mode == Mode.LAPKIN) return ""
        val size = when (mode) {
            Mode.KHUTBAH -> when (this) {
                SEDANG -> "isi khutbah pertama sekitar 15 menit dibaca (1.300 sampai 1.600 kata)"
                PANJANG -> "isi khutbah pertama sekitar 20 menit dibaca (1.900 sampai 2.200 kata)"
                else -> "isi khutbah pertama sekitar 25 menit dibaca (2.500 sampai 2.800 kata)"
            }
            Mode.KULTUM -> when (this) {
                SEDANG -> "sekitar 10 menit dibawakan (1.000 sampai 1.200 kata)"
                PANJANG -> "sekitar 15 menit dibawakan (1.500 sampai 1.800 kata)"
                else -> "sekitar 25 menit dibawakan (2.500 sampai 2.900 kata)"
            }
            else -> when (this) {
                SEDANG -> "400 sampai 700 kata"
                PANJANG -> "900 sampai 1.500 kata"
                else -> "sekurangnya 1.800 kata, sampai pembahasannya tuntas"
            }
        }
        val depth = when {
            this == SEDANG -> "Jelaskan alasan di balik jawaban dan beri satu contoh nyata."
            this == PANJANG && mode.religious -> "Uraikan alasan dan cara pengambilan dalilnya, perbedaan pendapat yang penting, beberapa contoh nyata, dan penerapannya. Nukil 3 sampai 4 qaul ulama selama sumbernya tepat."
            this == PANJANG -> "Uraikan sebab-akibat, pilihan yang tersedia beserta kelebihan dan kekurangannya, contoh nyata, dan langkah praktis."
            mode == Mode.KHUTBAH || mode == Mode.KULTUM -> "Dalami satu pesan utama dari beberapa sisi: makna ayatnya menurut mufassir, qaul ulama, kisah yang bersumber, keadaan jamaah hari ini, dan amalan yang bisa dimulai. Nukil 4 sampai 6 qaul ulama selama sumbernya tepat."
            mode.religious -> "Bahas sampai ke akarnya: duduk persoalan dan batasan istilah, dalil beserta sisi pendalilannya, pendapat mazhab atau ulama beserta alasannya, pendapat yang mu'tamad, pengecualian dan kasus turunannya, contoh penerapan, lalu ringkasan. Nukil 5 sampai 8 qaul ulama selama sumbernya tepat."
            else -> "Bahas sampai ke akarnya: latar belakang, cara kerja atau sebab-akibat, sudut pandang yang berbeda, kesalahan yang sering terjadi, contoh nyata, langkah rinci, lalu ringkasan."
        }
        return "PANJANG JAWABAN (dipilih pengguna; menggantikan petunjuk panjang lain di atas): $size, di luar teks Arab. $depth " +
            "Panjangnya harus berasal dari isi: jangan mengulang gagasan, berputar-putar, atau menambah klaim yang tidak didukung sumber. Bila bahan yang tepat terbatas, jawaban boleh lebih pendek. " +
            "Bila permintaan menyebut panjang tertentu (misalnya \"singkat\" atau \"7 menit\"), ikuti permintaan itu. Sapaan, hitungan, dan pertanyaan satu fakta tetap dijawab singkat." +
            (if (mode == Mode.JAWAB || mode == Mode.UMUM) " Kalimat pertama tetap langsung menjawab; bagian-bagiannya boleh diberi judul pendek pada baris sendiri." else "")
    }

    /** Jumlah MINIMAL qaul ulama (kitab atau tafsir berbeda) untuk jawaban keagamaan; boleh lebih bila sumbernya mendukung. */
    val minQaul: Int get() = when (this) { PENDEK -> 2; SEDANG -> 3; PANJANG -> 4; MENDALAM -> 5 }

    /** Jawaban panjang memerlukan bahan yang lebih banyak dan beragam. */
    val planNote: String get() = if (this == PANJANG || this == MENDALAM)
        "\n\n(Jawaban akan ditulis panjang dan mendalam: utamakan sumber yang tepat dan cukup untuk setiap sudut bahasan penting, termasuk mazhab lain bila relevan.)" else ""

    companion object {
        private const val PREFS = "pena_ui_prefs"
        private const val KEY = "panjang_jawaban"
        fun load(context: Context): PenaPanjang =
            entries.firstOrNull { it.name == context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, null) } ?: PENDEK
        fun save(context: Context, p: PenaPanjang) { context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, p.name).apply() }
    }
}

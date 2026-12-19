package com.penagaya.util

import android.content.Context

/**
 * Jawaban yang ditulis di aplikasi Gemini lalu ditempel kembali ke Catatan: setiap kutipan Arab (selain ayat
 * dan lafaz baku khutbah) dicocokkan dengan halaman kitab yang dikirim ke Gemini, lalu dengan Maktabah Syamilah.
 * Kutipan yang tidak ditemukan TIDAK dihapus — tulisan itu milik pengguna — tetapi diberi tanda di bawahnya.
 */
object PenaGeminiCheck {
    const val MARK = "[Kutipan ini belum ditemukan di kitab rujukan. Periksa kembali sebelum dipakai.]"

    data class Result(val text: String, val total: Int, val matched: Int, val marked: Int, val unchecked: Int) {
        /** Ringkasan untuk banner Catatan; kosong bila tidak ada kutipan kitab yang diperiksa. */
        val summary: String get() = when {
            total == 0 -> ""
            marked == 0 && unchecked == 0 -> "Semua $total kutipan Arab cocok dengan kitab rujukan."
            else -> buildString {
                append("$total kutipan Arab: $matched cocok dengan kitab")
                if (marked > 0) append(", $marked belum ditemukan (ditandai)")
                if (unchecked > 0) append(", $unchecked belum dapat diperiksa karena situs kitab tidak terjangkau")
                append(".")
            }
        }
    }

    suspend fun check(context: Context, text: String, prepared: PenaAi.Prepared?): Result {
        val quotes = PenaAiSources.arabicQuotes(text, max = 40)
            .filterNot { PenaAiSources.locate(PenaKhutbah.FORMULAS, it) != null }
        if (quotes.isEmpty()) return Result(text, 0, 0, 0, 0)
        // Ayat Al-Qur'an dicocokkan dengan mushaf, bukan dengan kitab
        val kitabQuotes = quotes.filter { q -> PenaAiSources.matchAyah(context, q).let { !(it.checked && it.ref != null) } }
        if (kitabQuotes.isEmpty()) return Result(text, 0, 0, 0, 0)
        val known = prepared?.sourceTexts.orEmpty().drop(1)
        val checked = PenaAiSources.verifyQuotes(context, kitabQuotes, known)
        val marked = mark(text, checked.missing)
        return Result(marked, kitabQuotes.size, kitabQuotes.size - checked.missing.size - checked.unavailable.size, checked.missing.size, checked.unavailable.size)
    }

    /** Tanda diletakkan tepat di bawah baris kutipan yang tidak ditemukan; tanda yang sudah ada tidak digandakan. */
    internal fun mark(text: String, missing: List<String>): String {
        if (missing.isEmpty()) return text
        val bad = missing.map { it.trim() }.toSet()
        val lines = text.lines()
        val out = mutableListOf<String>()
        lines.forEachIndexed { i, line ->
            out += line
            if (line.trim() in bad && lines.getOrNull(i + 1)?.trim() != MARK) out += MARK
        }
        return out.joinToString("\n")
    }
}

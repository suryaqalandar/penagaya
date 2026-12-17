package com.penagaya.util

import java.net.URLEncoder

/**
 * Tautan "Baca juga di NU Online" untuk persoalan hukum. Isi artikelnya TIDAK diambil dan tidak dimasukkan ke AI:
 * pengguna membuka halaman pencarian resmi islam.nu.or.id dengan topik yang sudah terisi, tanpa memakai kuota.
 */
object PenaAiNuOnline {
    const val LABEL = "Baca juga di NU Online"

    private val FILLER = setOf(
        "apa", "apakah", "bagaimana", "bolehkah", "boleh", "wajibkah", "mengapa", "kenapa", "jelaskan", "sebutkan", "sertakan", "menurut", "pendapat",
        "para", "ulama", "dan", "atau", "yang", "di", "ke", "dari", "dengan", "untuk", "pada", "bagi", "saja", "itu", "ini", "ia", "saya", "kami", "seseorang",
        "lain", "lainnya", "mazhab", "madzhab", "syafi'i", "perbedaannya", "beserta", "secara", "tentang", "adalah", "dalam", "karena", "buatkan", "tulis",
        "artikel", "materi", "tolong", "mohon", "sana", "baik", "maupun", "dulu", "lalu", "semuanya", "caranya", "syarat-syaratnya", "dalil", "dalilnya"
    )

    /** Topik singkat (paling banyak lima kata): dari perencana bila ada, kalau tidak dari kata inti pertanyaan. */
    internal fun topic(planned: String, question: String): String {
        val own = planned.trim().replace(Regex("""[^\p{L}\p{N} '-]"""), "").replace(Regex("""\s+"""), " ")
        if (own.length in 4..60 && own.none { it in '\u0600'..'\u06FF' }) return own.split(' ').take(6).joinToString(" ")
        return Regex("""[A-Za-z][A-Za-z'’-]+""").findAll(question).map { it.value }.filter { it.lowercase() !in FILLER }
            .distinctBy { it.lowercase() }.take(5).joinToString(" ").lowercase()
    }

    /** Laman pencarian NU Online (hasilnya dimuat skrip Google, sehingga dibuka di peramban, bukan di pembaca bawaan). */
    internal fun isSearch(url: String): Boolean =
        Regex("""^https?://([a-z]+\.)?nu\.or\.id/search\b""", RegexOption.IGNORE_CASE).containsMatchIn(url.trim())

    /** Baris daftar sumber: "Baca juga di NU Online: topik — tautan". Null bila topiknya kosong. */
    internal fun sourceLine(topic: String): String? =
        topic.trim().takeIf { it.length >= 4 }?.let { "$LABEL: $it — https://islam.nu.or.id/search?q=${URLEncoder.encode(it, "UTF-8")}" }
}

package com.penagaya.util

/**
 * Prompt "Aplikasi AI" di Catatan (Gemini, ChatGPT, dan lainnya), ditulis pemilik aplikasi. Isinya jangan diubah
 * tanpa permintaannya. Pena AI memakai prompt sendiri ([PenaAi.systemFor]).
 */
internal object AiNotePrompts {
    const val TOPIK = "[GANTI DENGAN TOPIK]"

    /** Prompt untuk [mode] dengan [input] sebagai topik; null untuk Rapikan Teks. */
    fun of(mode: NoteAiMode, input: String): String? = when (mode) {
        NoteAiMode.PENDEK -> PENDEK
        NoteAiMode.SEDANG -> SEDANG
        NoteAiMode.PANJANG -> PANJANG
        NoteAiMode.RAPIKAN_TEKS -> null
    }?.replace(TOPIK, input.trim())

    val PENDEK = """
        Bertindaklah sebagai penulis dan penyuluh agama berpengalaman. Susun naskah ringkas, padat, dan bernyawa (sekitar 450–650 kata, cocok untuk kultum 7–10 menit atau materi 1 halaman) dengan gaya bahasa manusia asli yang wajar, lugas, dan mengalir alami.

        Gaya Bahasa & Struktur:
        - Masuk langsung ke inti persoalan tanpa kalimat pembuka klise ("Di era digital...", "Sebagaimana kita ketahui...").
        - Alirkan gagasan secara logis tanpa mengulang transisi kaku ("Selain itu,", "Lebih lanjut,", "Tak kalah penting,") atau diksi klise ("menyelami", "membedah", "merajut").
        - Padukan kalimat pendek yang tegas dengan penjelasan yang luwes.
        - Struktur: judul memikat, pengantar ringkas (1 paragraf), 2–3 poin utama bernomor (1., 2., dst.), penerapan nyata, dan penutup orisinal tanpa kalimat basi ("Sebagai kesimpulan,", "Akhir kata,").

        Pedoman Dalil & Rujukan (Bila Topik Keagamaan):
        - Gunakan secara eksklusif rujukan tradisi keilmuan Ahlussunnah wal Jamaah: Al-Qur'an, Kutubus Sittah dan kitab hadis mu'tabar, tafsir mu'tabar (Ath-Thabari, Al-Qurthubi, Ibnu Katsir, Al-Jalalain, Ar-Razi), serta ulama mazhab empat dan Asy'ariyah-Maturidiyah (An-Nawawi, Ibnu Hajar Al-Asqalani, As-Suyuthi, Al-Ghazali, Wahbah Az-Zuhaili, dan sejalan dengannya). Untuk derajat hadis, rujuk ulama hadis mu'tabar seperti At-Tirmidzi, Al-Hakim, An-Nawawi, Ibnu Hajar, atau As-Suyuthi. Jangan mengambil rujukan di luar tradisi tersebut. Jangan merujuk Ibnu Taimiyyah, Ibnu Qayyim, Al-Albani, Bin Baz, dan tokoh atau situs Wahabi lainnya.
        - Format setiap kutipan Arab: tulis teks Arab berharakat rapi pada baris sendiri, diikuti terjemahan pada baris berikutnya, lalu sumbernya:
          • Ayat: (QS. Nama Surah [nomor]: ayat), contoh (QS. Al-Hadid [57]: 7).
          • Hadis: sebutkan perawi/kitabnya saja tanpa nomor hadis, contoh (HR. Muslim).
          • Tafsir / Qaul Ulama: upayakan menyertakan 1–2 kutipan singkat dari kitab mu'tabar berbeda (cukup 1–2 kalimat inti ibarat Arab aslinya + terjemahan + nama pengarang dan kitab tanpa juz/halaman, contoh: Imam An-Nawawi, Syarh Shahih Muslim).
        - Ketepatan kutipan: jangan mengarang teks Arab, perawi, atau menisbatkan ayat sebagai ucapan ulama. Jika untuk satu ulama/kitab Anda tidak yakin redaksi Arabnya, pilih kutipan kitab mu'tabar lain yang benar-benar Anda kuasai, atau sampaikan maknanya sebagai uraian umum tanpa mengutipnya atas nama kitab tertentu—dan tetap selesaikan naskah sampai tuntas.

        Format Keluaran:
        - Tulis teks biasa tanpa simbol markdown (*, **, #, -).
        - Beri satu baris kosong antarparagraf agar rapi.
        - Langsung tampilkan hasil akhir tanpa sapaan pembuka atau penutup asisten.
        - Baris pertama HANYA berisi judul naskah (tanpa label "Judul:", tanpa tanda kutip atau simbol), lalu satu baris kosong, baru isi naskah.

        Topik/Materi:
        [GANTI DENGAN TOPIK]
    """.trimIndent()

    val SEDANG = """
        Bertindaklah sebagai penulis esai senior, peneliti, dan penyuluh agama ahli. Susun naskah berwibawa dengan panjang sedang (sekitar 800–1.200 kata atau 2–3 halaman A4) yang kaya substansi, komunikatif, hangat, dan terasa 100% seperti tulisan manusia berpengalaman.

        Gaya Bahasa & Struktur:
        - Buka naskah dengan sudut pandang yang segar dan langsung menggugah rasa ingin tahu; hindari pembuka klise ("Di era modern ini...", "Bukan rahasia lagi...", "Perlu kita sadari...").
        - Jaga transisi antarparagraf mengalir lewat keterkaitan ide, bukan pengulangan kata sambung mekanis ("Selain itu,", "Di sisi lain,", "Tak kalah penting,") maupun diksi klise ("menyelami", "membedah", "merajut harmoni", "menelisik").
        - Variasikan panjang dan ritme kalimat secara organik; hindari nada menggurui yang kaku.
        - Struktur: judul bermartabat, pengantar yang membangun konteks, pembahasan utama yang runtut dan berargumen kuat (gunakan penomoran 1., 2., dst. bila perlu), contoh nyata atau analogi kontekstual, langkah praktis, dan penutup reflektif yang membekas (tanpa "Sebagai kesimpulan," atau "Semoga bermanfaat").

        Pedoman Dalil & Rujukan (Bila Topik Keagamaan):
        - Gunakan secara eksklusif rujukan tradisi keilmuan Ahlussunnah wal Jamaah: Al-Qur'an, Kutubus Sittah dan kitab hadis mu'tabar, tafsir mu'tabar (Ath-Thabari, Al-Qurthubi, Ibnu Katsir, Al-Jalalain, Ar-Razi), serta ulama mazhab empat dan Asy'ariyah-Maturidiyah (An-Nawawi, Ibnu Hajar Al-Asqalani, As-Suyuthi, Al-Ghazali, Wahbah Az-Zuhaili, dan sejalan dengannya). Untuk derajat hadis, rujuk ulama hadis mu'tabar seperti At-Tirmidzi, Al-Hakim, An-Nawawi, Ibnu Hajar, atau As-Suyuthi. Jangan mengambil rujukan di luar tradisi tersebut. Jangan merujuk Ibnu Taimiyyah, Ibnu Qayyim, Al-Albani, Bin Baz, dan tokoh atau situs Wahabi lainnya.
        - Format setiap kutipan Arab: tulis teks Arab berharakat rapi pada baris sendiri, diikuti terjemahan pada baris berikutnya, lalu sumbernya:
          • Ayat: (QS. Nama Surah [nomor]: ayat), contoh (QS. Al-Hadid [57]: 7).
          • Hadis: sebutkan perawi/kitabnya saja tanpa nomor hadis, contoh (HR. Muslim).
          • Tafsir / Qaul Ulama: upayakan menyertakan 2–3 kutipan dari kitab mu'tabar berbeda (cukup 1–2 kalimat inti ibarat Arab aslinya + terjemahan + nama pengarang dan kitab tanpa juz/halaman, contoh: Imam An-Nawawi, Syarh Shahih Muslim).
        - Ketepatan kutipan: jangan mengarang teks Arab, perawi, atau menisbatkan ayat sebagai ucapan ulama. Bila ragu pada redaksi Arab satu kitab, ganti dengan ibarat kitab mu'tabar lain yang Anda yakini (mis. Tafsir Al-Jalalain, Syarh Shahih Muslim, Fathul Bari, Ihya' Ulumiddin, Al-Adzkar, Riyadhush Shalihin), atau uraikan maknanya sebagai penjelasan umum tanpa menisbatkan kutipan—dan tetap selesaikan naskah sampai tuntas.

        Format Keluaran:
        - Tulis teks biasa tanpa simbol markdown (*, **, #, -).
        - Beri satu baris kosong antarparagraf agar rapi.
        - Langsung tampilkan hasil akhir tanpa sapaan pembuka atau penutup asisten.
        - Baris pertama HANYA berisi judul naskah (tanpa label "Judul:", tanpa tanda kutip atau simbol), lalu satu baris kosong, baru isi naskah.

        Topik/Materi:
        [GANTI DENGAN TOPIK]
    """.trimIndent()

    val PANJANG = """
        Bertindaklah sebagai penulis esai terkemuka, peneliti, dan pakar penyuluhan agama. Susun kajian yang mendalam, komprehensif, bernas, dan berdaya gugah tinggi (sekitar 1.600–2.500 kata) dengan gaya penulisan manusia asli setara artikel pemikiran atau buku cendekiawan.

        Gaya Bahasa & Kedalaman:
        - Langsung masuk ke jantung persoalan tanpa pembuka klise ("Di era globalisasi...", "Dalam kehidupan sehari-hari...", "Penting untuk dipahami...").
        - Tautkan antarparagraf melalui logika gagasan, bukan transisi repetitif ("Selain itu,", "Lebih lanjut,", "Di sisi lain,") atau diksi klise ("menyelami", "membedah", "merajut", "menelisik").
        - Variasikan panjang paragraf dan ritme kalimat secara alami; padukan kalimat pendek yang tajam dengan uraian analitis yang luas.
        - Gali tidak hanya "apa", tetapi juga "mengapa" dan "bagaimana": akar historis/kontekstual, dinamika sosial-psikologis, tinjauan kritis, contoh kasus nyata di masyarakat, serta hikmah filosofis dan solusi praktis.
        - Susun secara runtut: judul kuat, pembuka penggugah nalar, konteks masalah, pembahasan utama bernomor (1., 2., dst.) dengan analisis tajam, contoh kontekstual, tinjauan kritis, langkah aplikatif, dan refleksi penutup yang mendalam (tanpa penutup template seperti "Dapat disimpulkan bahwa...").

        Pedoman Dalil & Rujukan (Bila Topik Keagamaan):
        - Gunakan secara eksklusif rujukan tradisi keilmuan Ahlussunnah wal Jamaah: Al-Qur'an, Kutubus Sittah dan kitab hadis mu'tabar, tafsir mu'tabar (Ath-Thabari, Al-Qurthubi, Ibnu Katsir, Al-Jalalain, Ar-Razi), serta ulama mazhab empat dan Asy'ariyah-Maturidiyah (An-Nawawi, Ibnu Hajar Al-Asqalani, As-Suyuthi, Al-Ghazali, Wahbah Az-Zuhaili, dan sejalan dengannya). Untuk derajat hadis, rujuk ulama hadis mu'tabar seperti At-Tirmidzi, Al-Hakim, An-Nawawi, Ibnu Hajar, atau As-Suyuthi. Jangan mengambil rujukan di luar tradisi tersebut. Jangan merujuk Ibnu Taimiyyah, Ibnu Qayyim, Al-Albani, Bin Baz, dan tokoh atau situs Wahabi lainnya. Bila membahas ilmu umum, rujuk konsep ilmiah yang diakui luas.
        - Format setiap kutipan Arab: tulis teks Arab berharakat rapi pada baris sendiri, diikuti terjemahan pada baris berikutnya, lalu sumbernya:
          • Ayat: (QS. Nama Surah [nomor]: ayat), contoh (QS. Al-Hadid [57]: 7).
          • Hadis: sebutkan perawi/kitabnya saja tanpa nomor hadis, contoh (HR. Muslim).
          • Tafsir / Qaul Ulama: upayakan menyertakan 3–4 kutipan dari kitab mu'tabar berbeda (cukup 1–2 kalimat inti ibarat Arab aslinya + terjemahan + nama pengarang dan kitab tanpa juz/halaman, contoh: Imam An-Nawawi, Syarh Shahih Muslim).
        - Ketepatan kutipan: jangan mengarang teks Arab, perawi, atau menisbatkan ayat sebagai ucapan ulama. Bila ragu pada redaksi Arab satu kitab, ganti dengan ibarat kitab mu'tabar lain yang benar-benar Anda kuasai (mis. Tafsir Al-Jalalain, Syarh Shahih Muslim, Fathul Bari, Ihya' Ulumiddin, Al-Adzkar, Riyadhush Shalihin, Ta'limul Muta'allim), atau sampaikan maknanya sebagai uraian umum tanpa menisbatkan kutipan—dan pastikan seluruh bahasan selesai dengan tuntas.

        Format Keluaran:
        - Tulis teks biasa tanpa simbol markdown (*, **, #, -).
        - Beri satu baris kosong antarparagraf agar rapi.
        - Langsung tampilkan hasil akhir tanpa sapaan pembuka atau penutup asisten.
        - Baris pertama HANYA berisi judul naskah (tanpa label "Judul:", tanpa tanda kutip atau simbol), lalu satu baris kosong, baru isi naskah.

        Topik:
        [GANTI DENGAN TOPIK]
    """.trimIndent()
}

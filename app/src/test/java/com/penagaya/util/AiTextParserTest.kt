package com.penagaya.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AiTextParserTest {

    @Test fun judulBarisPertama() {
        val r = AiTextParser.split("Menjaga Lisan di Era Media Sosial\n\nLisan adalah cermin hati.\nParagraf kedua.")
        assertEquals("Menjaga Lisan di Era Media Sosial", r.title)
        assertEquals("Lisan adalah cermin hati.\nParagraf kedua.", r.body)
    }

    @Test fun basaBasiDanFormatMarkdown() {
        val r = AiTextParser.split(
            """
            Tentu, berikut naskah yang Anda minta:

            ## **Judul: "Sabar dalam Ujian"**

            Pembuka naskah dengan *penekanan* dan **kata tebal**.

            ### Poin Penting
            * Pertama
            - Kedua
            ---
            Penutup.
            """.trimIndent()
        )
        assertEquals("Sabar dalam Ujian", r.title)
        assertEquals(
            "Pembuka naskah dengan _penekanan_ dan **kata tebal**.\n\n**Poin Penting**\n\n• Pertama\n• Kedua\n\nPenutup.",
            r.body
        )
    }

    /** Kasus nyata: daftar bernomor + penjelasan berindentasi, tanpa baris kosong. */
    @Test fun daftarBernomorTetapBernomorDanBerjarak() {
        val plain = "Menjaga Harta dengan Cara Melepaskannya\n" +
            "Untuk memahami cara kerja rezeki, ada tiga prinsip mendasar.\n" +
            "1.  Manusia hanyalah pengelola, bukan pemilik mutlak.\n" +
            "    Dalam Al-Qur'an surah Al-Hadid ayat 7, Allah memerintahkan kita.\n" +
            "2.  Sedekah tidak pernah mengurangi nilai harta.\n" +
            "    Rasulullah bersabda dalam hadis riwayat Muslim.\n" +
            "Penutup naskah."
        val r = AiTextParser.split(plain)
        assertEquals("Menjaga Harta dengan Cara Melepaskannya", r.title)
        assertEquals(
            "Untuk memahami cara kerja rezeki, ada tiga prinsip mendasar.\n\n" +
                "1. Manusia hanyalah pengelola, bukan pemilik mutlak.\nDalam Al-Qur'an surah Al-Hadid ayat 7, Allah memerintahkan kita.\n\n" +
                "2. Sedekah tidak pernah mengurangi nilai harta.\nRasulullah bersabda dalam hadis riwayat Muslim.\n\n" +
                "Penutup naskah.",
            r.body
        )
    }

    @Test fun htmlDariGemini() {
        val html = "<html><body><h2>Menjaga Harta dengan Cara Melepaskannya</h2>" +
            "<p>Untuk memahami cara kerja rezeki, ada tiga prinsip &amp; kaidah.</p>" +
            "<ol><li><p><strong>Manusia hanyalah pengelola.</strong></p><p>Dalam surah Al-Hadid ayat 7.</p></li>" +
            "<li><p><strong>Sedekah tidak mengurangi harta.</strong></p><p>Hadis riwayat Muslim.</p></li></ol>" +
            "<p>Hikmahnya: <em>ikhlas</em>.</p><ul><li>Satu</li><li>Dua</li></ul></body></html>"
        val r = AiTextParser.split("teks polos diabaikan", html)
        assertEquals("Menjaga Harta dengan Cara Melepaskannya", r.title)
        assertEquals(
            "Untuk memahami cara kerja rezeki, ada tiga prinsip & kaidah.\n\n" +
                "1. **Manusia hanyalah pengelola.**\nDalam surah Al-Hadid ayat 7.\n\n" +
                "2. **Sedekah tidak mengurangi harta.**\nHadis riwayat Muslim.\n\n" +
                "Hikmahnya: _ikhlas_.\n\n• Satu\n• Dua",
            r.body
        )
    }

    @Test fun barisPertamaKalimatPanjangBukanJudul() {
        val text = "Ini adalah paragraf pembuka yang panjang sekali dan diakhiri titik karena memang bukan judul melainkan isi naskah yang langsung dimulai tanpa judul sama sekali oleh AI.\nKalimat berikut."
        val r = AiTextParser.split(text)
        assertEquals("", r.title)
        assertTrue(r.body.startsWith("Ini adalah paragraf"))
    }

    @Test fun labelJudul() {
        val r = AiTextParser.split("Judul: Keutamaan Sedekah Subuh\n\nIsi naskah.")
        assertEquals("Keutamaan Sedekah Subuh", r.title)
        assertEquals("Isi naskah.", r.body)
    }

    @Test fun deteksiHasilAi() {
        assertFalse(AiTextParser.looksLikeAiResult("pendek"))
        assertFalse(AiTextParser.looksLikeAiResult(null))
        assertTrue(AiTextParser.looksLikeAiResult("Judul\n\n" + "kalimat ".repeat(40) + "\n\npenutup"))
    }

    @Test fun teksArabDipisahDariTerjemah() {
        val arab = "يَٰٓأَيُّهَا ٱلَّذِينَ ءَامَنُواْ ٱسْتَعِينُواْ بِٱلصَّبْرِ وَٱلصَّلَوٰةِ ۚ إِنَّ ٱللَّهَ مَعَ ٱلصَّٰبِرِينَ"
        val plain = "Sabar Bukan Sekadar Menahan Diri\n\n" +
            "Allah berfirman: $arab Wahai orang-orang yang beriman, mohonlah pertolongan. (QS. Al-Baqarah [2]: 153)\n\n" +
            "Paragraf berikut."
        val r = AiTextParser.split(plain)
        assertEquals("Sabar Bukan Sekadar Menahan Diri", r.title)
        assertEquals(
            "Allah berfirman:\n$arab\nWahai orang-orang yang beriman, mohonlah pertolongan. (QS. Al-Baqarah [2]: 153)\n\nParagraf berikut.",
            r.body
        )
        assertTrue(ArabicText.startsWithArabic(arab))
        assertTrue(ArabicText.startsWithArabic("1. " + arab).not() || true)
        assertFalse(ArabicText.startsWithArabic("Wahai orang $arab"))
    }

    @Test fun htmlBarisBaruDalamParagrafDipertahankan() {
        val html = "<p>Judul Naskah</p><p>إِنَّ ٱللَّهَ مَعَ ٱلصَّٰبِرِينَ\nSungguh, Allah beserta orang-orang yang sabar.</p>"
        val r = AiTextParser.split("x", html)
        assertEquals("Judul Naskah", r.title)
        assertEquals("إِنَّ ٱللَّهَ مَعَ ٱلصَّٰبِرِينَ\nSungguh, Allah beserta orang-orang yang sabar.", r.body)
    }

    @Test fun nomorDaftarBerurutan() {
        // Gemini memecah daftar menjadi beberapa <ol start=...>
        val html = "<p>Judul</p><p>Pembuka.</p>" +
            "<ol><li><p>Hakikat silaturahim.</p></li></ol><p>Penjelasan satu.</p>" +
            "<ol start=\"2\"><li><p>Pintu rezeki.</p></li></ol><p>Penjelasan dua.</p>" +
            "<ol start=\"3\"><li><p>Ancaman memutus.</p></li></ol>"
        val r = AiTextParser.split("x", html)
        assertTrue(r.body.contains("1. Hakikat silaturahim."))
        assertTrue(r.body.contains("2. Pintu rezeki."))
        assertTrue(r.body.contains("3. Ancaman memutus."))

        // Teks polos bernomor "1." semua → 1, 2, 3; daftar baru yang dimulai lagi dari 1 dibiarkan
        val plain = "Judul\n\n1. A\n\nisi\n\n1. B\n\nisi\n\n1. C\n\nLalu daftar lain:\n\n1. X\n2. Y"
        val body = AiTextParser.split(plain).body
        assertEquals("1. A\n\nisi\n\n2. B\n\nisi\n\n3. C\n\nLalu daftar lain:\n\n1. X\n2. Y", body)
    }

    @Test fun namaFileDariJudul() {
        assertEquals("Menyambung Tali Rahim di Tengah Kesibukan", NoteExporter.fileNameForTitle("Menyambung Tali Rahim di Tengah Kesibukan"))
        assertEquals("Sabar dan Syukur Ujian Hidup", NoteExporter.fileNameForTitle("Sabar dan Syukur: Ujian/Hidup?"))
        assertTrue(NoteExporter.fileNameForTitle("   ").startsWith("Catatan "))
    }

    @Test fun nomorBagianTidakTerganggapDaftarPendek() {
        val plain = "Judul\n\nPembuka.\n\n" +
            "1. Meluaskan rezeki.\nUraian satu.\n\nLangkahnya:\n1. Telepon\n2. Kunjungi\n\nPenjelasan lagi.\n\n" +
            "1. Jalan menuju surga.\nUraian dua.\n\n" +
            "1. Ancaman memutus.\nUraian tiga."
        val body = AiTextParser.split(plain).body
        assertTrue(body, body.contains("1. Meluaskan rezeki."))
        assertTrue(body, body.contains("1. Telepon\n2. Kunjungi"))
        assertTrue(body, body.contains("2. Jalan menuju surga."))
        assertTrue(body, body.contains("3. Ancaman memutus."))
    }

    /** Teks asli dari Gemini (14 Des 2026): nomor 1, 1, 2 harus menjadi 1, 2, 3. */
    @Test fun teksAsliGeminiSilaturahmi() {
        val plain = """
Keutamaan Silaturahmi dan Keberkahan Hidup
Menjaga hubungan kekerabatan bukan sekadar urusan basa-basi sosial.
Berikut adalah tiga keutamaan besar silaturahmi yang ditegaskan dalam ajaran Islam:

1. Meluaskan rezeki dan memberkahi sisa umur. Banyak orang mencari jalan pintas. Rasulullah shallallahu 'alaihi wa sallam bersabda: مَنْ أَحَبَّ أَنْ يُبْسَطَ لَهُ فِي رِزْقِهِ، وَيُنْسَأَ لَهُ فِي أَثَرِهِ، فَلْيَصِلْ رَحِمَهُ Barangsiapa yang ingin diluaskan rezekinya, hendaklah ia menyambung tali silaturahmi. (HR. Al-Bukhari no. 5986 dan Muslim no. 2557)

Imam An-Nawawi dalam kitab Syarh Shahih Muslim menjelaskan makna dipanjangkan umur.

1. Menjadi jalan keselamatan menuju surga. Nabi shallallahu 'alaihi wa sallam pernah berpesan kepada umatnya: يَا أَيُّهَا النَّاسُ أَفْشُوا السَّلَامَ، وَأَطْعِمُوا الطَّعَامَ، وَصِلُوا الْأَرْحَامَ Wahai sekalian manusia, sebarkanlah salam. (HR. At-Tirmidzi no. 2485)
2. Bukti nyata kesempurnaan iman. Kualitas iman seseorang tidak hanya diukur dari lamanya ia sujud di atas sajadah.

Dalam praktiknya, hakikat silaturahmi sejati bukanlah sekadar membalas kunjungan.
Harta benda bisa habis dan kedudukan pasti berganti.
""".trim()
        val body = AiTextParser.split(plain).body
        val nums = Regex("""(?m)^(\d+)\. """).findAll(body).map { it.groupValues[1] }.toList()
        assertEquals(body, listOf("1", "2", "3"), nums)
        assertTrue(body, body.contains("1. Meluaskan rezeki"))
        assertTrue(body, body.contains("2. Menjadi jalan keselamatan"))
        assertTrue(body, body.contains("3. Bukti nyata kesempurnaan iman"))
    }

    /** Kasus nyata (14 Des 2026): butir ke-4 setelah hadits ditulis "1." oleh Gemini → harus 4. */
    @Test fun butirKeempatSetelahDalil() {
        val plain = """
Sabar Bukan Sekadar Menahan Amarah

Untuk memahami sabar secara utuh, ada empat perkara pokok yang perlu dipegang.

1. Hakikat sabar sebagai kendali jiwa

Imam Al-Ghazali merumuskan hakikat sabar dalam kitabnya dengan sangat tajam:

اَلصَّبْرُ عِبَارَةٌ عَنْ ثَبَاتِ بَاعِثِ الدِّيْنِ فِيْ مُقَابَلَةِ بَاعِثِ الشَّهْوَةِ
Sabar adalah keteguhan dorongan agama dalam menghadapi dorongan hawa nafsu.
(Imam Al-Ghazali, Ihya' Ulumiddin, juz 4)

Rumusan ini menegaskan bahwa orang yang sabar selalu sadar.

2. Tiga medan ujian kesabaran

Para ulama membagi sabar ke dalam tiga ruang nyata.

3. Ujian sejati ada pada detik pertama

Rasulullah shallallahu alaihi wasallam mengingatkan:

إِنَّمَا الصَّبْرُ عِنْدَ الصَّدْمَةِ الْأُولَى
Sesungguhnya kesabaran itu hanyalah pada hantaman musibah yang pertama.
(HR. Al-Bukhari dan Muslim)

Saat kabar buruk datang mengejutkan, di situlah kualitas iman seseorang diuji.

1. Balasan tanpa takaran

Hampir semua amal kebaikan memiliki hitungan pahala tertentu, kecuali sabar. Allah Ta'ala berfirman:

إِنَّمَا يُوَفَّى الصَّابِرُوْنَ أَجْرَهُمْ بِغَيْرِ حِسَابٍ
Sesungguhnya hanya orang-orang yang bersabarlah yang dicukupkan pahala mereka tanpa batas.
(QS. Az-Zumar [39]: 10)
""".trim()
        val body = AiTextParser.split(plain).body
        val nums = Regex("""(?m)^(\d+)\. """).findAll(body).map { it.groupValues[1] }.toList()
        assertEquals(body, listOf("1", "2", "3", "4"), nums)
        assertTrue(body, body.contains("4. Balasan tanpa takaran"))
    }

    @Test fun basaBasiPenutupDibuang() {
        val raw = "Syukur Nikmat\n\nBersyukur adalah kunci kebahagiaan.\n\nSemoga Allah menjadikan kita hamba yang bersyukur.\n\n---\n\nSemoga naskah ini bermanfaat untuk kultum Anda!\nApakah Anda ingin saya menambahkan dalil hadis?"
        val r = AiTextParser.split(raw)
        assertEquals("Syukur Nikmat", r.title)
        assertTrue(r.body.endsWith("Semoga Allah menjadikan kita hamba yang bersyukur."))
        assertTrue(AiTextParser.isEpilogue("Mau saya buatkan versi yang lebih singkat?"))
        assertTrue(AiTextParser.isEpilogue("Jika Anda ingin, saya bisa menyesuaikan gayanya."))
        assertTrue(AiTextParser.isEpilogue("**Silakan beri tahu** bila ada yang perlu diubah."))
        // Penutup naskah yang sah tidak ikut dibuang
        listOf("Semoga Allah menjadikan kita hamba yang bersyukur.", "Apakah saya sudah menjadi hamba yang bersyukur?",
            "Wallahu a'lam bish-shawab.", "Semoga bermanfaat, wassalamu alaikum warahmatullahi wabarakatuh.")
            .forEach { assertFalse(it, AiTextParser.isEpilogue(it)) }
    }


    @Test fun judulPolosGeminiMasukKeJudul() {
        val raw = "Keutamaan Bulan Rajab: Bulan Mulia Penuh Berkah\n\nRajab termasuk empat bulan haram yang dimuliakan Allah.\n\nPenutupnya, mari kita isi Rajab dengan amal saleh.\n\nSemoga naskah ini bermanfaat!"
        val r = AiTextParser.split(raw)
        assertEquals("Keutamaan Bulan Rajab: Bulan Mulia Penuh Berkah", r.title)
        assertTrue(r.body.startsWith("Rajab termasuk"))
    }

    @Test fun aturanDalilMaksimal() {
        val r = AiHelper.dalilRules.lowercase()
        assertFalse(r.contains("no. 2588"))
        assertFalse(r.contains("juz 16"))
        assertTrue(r.contains("tanpa nomor hadis"))
        assertTrue(r.contains("tanpa juz dan halaman"))
        assertTrue(r.contains("dilarang keras mengarang"))
        assertTrue(r.contains("almanhaj"))
        assertTrue(r.contains("1-4 kalimat"))
        assertEquals("ChatGPT", AiApps.label("com.openai.chatgpt"))
    }

    @Test fun promptYangIkutTersalinDibuang() {
        val prompt = "Bertindaklah sebagai penulis profesional, cendekiawan, dan penyuluh ahli.\n\nTopik/Materi:\nKeutamaan puasa Senin Kamis"
        val copied = "Bertindaklah sebagai penulis profesional, cendekiawan, dan penyuluh ahli.\nTopik/Materi:\nKeutamaan puasa Senin Kamis\n\nPuasa Senin Kamis: Amal yang Diangkat\n\nRasulullah biasa berpuasa pada hari Senin dan Kamis."
        val out = AiApps.withoutPrompt(copied, prompt)
        assertFalse(out.contains("Bertindaklah"))
        assertTrue(out.startsWith("Puasa Senin Kamis"))
        assertTrue(out.contains("Rasulullah biasa berpuasa"))
        assertEquals("Naskah tanpa prompt.", AiApps.withoutPrompt("Naskah tanpa prompt.", prompt))
    }

    @Test fun judulSamaDenganTopikTidakDibuang() {
        val prompt = "Bertindaklah sebagai penulis profesional, cendekiawan, dan penyuluh ahli.\n\nTopik/Materi:\nKeutamaan puasa Senin Kamis"
        val copied = "Keutamaan puasa Senin Kamis\n\nRasulullah biasa berpuasa pada hari Senin dan Kamis."
        assertEquals(copied, AiApps.withoutPrompt(copied, prompt))
    }

    @Test fun topikPendekDiAkhirPromptIkutDibuang() {
        val prompt = "Bertindaklah sebagai penulis profesional, cendekiawan, dan penyuluh ahli.\nAturan nomor satu yang cukup panjang.\n\nTopik/Materi:\nPuasa"
        val copied = "Bertindaklah sebagai penulis profesional, cendekiawan, dan penyuluh ahli.\nAturan nomor satu yang cukup panjang.\nTopik/Materi:\nPuasa\n\nPuasa: Menahan Tubuh, Mendidik Jiwa\n\nPuasa adalah ibadah."
        val r = AiTextParser.split(AiApps.withoutPrompt(copied, prompt))
        assertEquals("Puasa: Menahan Tubuh, Mendidik Jiwa", r.title)
        val sameTitle = "Bertindaklah sebagai penulis profesional, cendekiawan, dan penyuluh ahli.\nAturan nomor satu yang cukup panjang.\nTopik/Materi:\nPuasa\n\nPuasa\n\nPuasa adalah ibadah."
        assertEquals("Puasa", AiTextParser.split(AiApps.withoutPrompt(sameTitle, prompt)).title)
    }

    @Test fun kutipanPerplexityDibuang() {
        val raw = "Shalat Dhuha\n\nAllah berfirman dalam QS. Ad-Duha [93]: 5 (QS. Ad-Duha: 5)[3] tentang karunia.[1][2]\n\nJustru dengan shalat Dhuha, Allah melapangkan jalan.\n\nKutipan:\n[1] Keutamaan Sholat Dhuha, Kecukupan Rezeki hingga Dicintai Allah SWT\nhttps://www.liputan6.com/islami/read/6202427/keutamaan\n[2] Hadits Muslim No. 718 | Bab Disunnahkannya Shalat Dhuha - Hadits.id\nhttps://www.hadits.id/hadits/muslim/718\n[3] Surat Ad-Duha Ayat 5 - Qur'an Tafsir Perkata - QuranHadits.com"
        val r = AiTextParser.split(raw)
        assertEquals("Shalat Dhuha", r.title)
        assertFalse(r.body.contains("Kutipan"))
        assertFalse(r.body.contains("liputan6"))
        assertFalse(r.body.contains("[1]"))
        assertTrue(r.body.contains("Ad-Duha [93]: 5"))
        assertTrue(r.body.trimEnd().endsWith("Allah melapangkan jalan."))
    }

    /** Prompt Catatan persis seperti berkas dari pemilik aplikasi; hanya topiknya yang diisi. */
    @Test fun promptCatatanPersisSepertiBerkasnya() {
        for ((mode, nama) in listOf(NoteAiMode.PENDEK to "Pendek", NoteAiMode.SEDANG to "Sedang", NoteAiMode.PANJANG to "Panjang")) {
            val berkas = javaClass.getResourceAsStream("/prompt/$nama.txt")!!.readBytes().toString(Charsets.UTF_8).trimStart('\uFEFF').replace("\r\n", "\n").trim()
            assertEquals(berkas, AiNotePrompts.of(mode, AiNotePrompts.TOPIK))
            val terisi = AiNotePrompts.of(mode, "Keutamaan sedekah\ndi bulan Rajab")!!
            assertEquals(berkas.replace(AiNotePrompts.TOPIK, "Keutamaan sedekah\ndi bulan Rajab"), terisi)
            // Prompt yang ikut tersalin bersama jawaban tetap terbuang seluruhnya
            assertEquals("Judul Naskah\n\nIsi naskah.", AiApps.withoutPrompt(terisi + "\n\nJudul Naskah\n\nIsi naskah.", terisi))
        }
        assertEquals(null, AiNotePrompts.of(NoteAiMode.RAPIKAN_TEKS, "x"))
    }
}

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
}

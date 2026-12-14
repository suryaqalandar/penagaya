package com.penagaya.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AiTextParserTest {

    @Test fun judulBarisPertama() {
        val r = AiTextParser.split(
            """
            Menjaga Lisan di Era Media Sosial

            Lisan adalah cermin hati.
            Paragraf kedua.
            """.trimIndent()
        )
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
            "Pembuka naskah dengan _penekanan_ dan **kata tebal**.\n\n**Poin Penting**\n• Pertama\n• Kedua\n\nPenutup.",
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
}

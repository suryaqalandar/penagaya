package com.penagaya.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

@org.junit.runner.RunWith(org.robolectric.RobolectricTestRunner::class)
@org.robolectric.annotation.Config(sdk = [34])
class PenaBahasaTest {
    private val B = PenaBahasa

    @Test fun bahasaYangDiminta() {
        assertEquals("Jawa", B.asked("Buatkan khutbah Jumat bahasa Jawa krama tentang syukur"))
        assertEquals("Jawa", B.asked("Buatkan kultum berbahasa Jawa"))
        assertEquals("Arab", B.asked("Terjemahkan ke bahasa Arab: saya pergi ke masjid"))
        assertEquals("Inggris", B.asked("Please translate this into English"))
        assertNull(B.asked("Tulis artikel tentang keutamaan bahasa Arab"))
        assertNull(B.asked("Apa hukum shalat jamak?"))
        assertEquals("Jawa", B.normalize("bahasa Jawa krama alus")); assertEquals("Indonesia", B.normalize("id"))
        assertEquals("Sasak", B.normalize("Sasak")); assertNull(B.normalize(""))
        assertEquals(PenaAi.Mode.TERJEMAH, PenaAi.guessMode("Terjemahkan ke bahasa Jawa krama alus"))
        assertEquals(PenaAi.Mode.JAWAB, PenaAi.guessMode("Terjemahkan ke bahasa Indonesia ayat kursi dan jelaskan tafsirnya"))
    }

    @Test fun pedomanBahasaTidakBertentangan() {
        val jawa = PenaAi.systemFor(PenaAi.Mode.KHUTBAH, B.JAWA)
        assertTrue(jawa.contains("krama alus") && jawa.contains("krama inggil"))
        assertFalse(jawa.contains("Bahasa Indonesia baku")); assertFalse(jawa.contains("AYAT jangan menulis"))
        val id = PenaAi.systemFor(PenaAi.Mode.JAWAB)
        assertTrue(id.contains("Bahasa Indonesia baku") && id.contains("AYAT jangan menulis") && !id.contains("krama"))
        assertFalse(PenaAi.systemFor(PenaAi.Mode.RAPIKAN).contains("Bahasa Indonesia baku"))
        assertTrue(PenaAi.systemFor(PenaAi.Mode.TERJEMAH, B.ARAB).contains("BAHASA SASARAN: Arab"))
        // Catatan memakai satu jenis perintah: tanpa cara mengutip kedua yang berlawanan
        val task = AiHelper.noteTask("khutbah tentang sabar", NoteAiMode.SEDANG)
        assertFalse(task.contains("ATURAN DALIL"))
        assertEquals(PenaAi.Mode.KHUTBAH, AiHelper.noteMode(PenaAi.Mode.KHUTBAH, NoteAiMode.SEDANG))
        assertEquals(PenaAi.Mode.ARTIKEL, AiHelper.noteMode(PenaAi.Mode.JAWAB, NoteAiMode.PENDEK))
        assertEquals(PenaAi.Mode.RAPIKAN, AiHelper.noteMode(PenaAi.Mode.ARTIKEL, NoteAiMode.RAPIKAN_TEKS))
    }

    @Test fun terjemahAyatMengikutiBahasaJawaban() {
        val raw = "Gusti Allah dhawuh:\n{{AYAT 14:7}}\nArtinya: Menawi sira sami syukur.\n\nUgi:\n{{AYAT 2:152}}\n\nMekaten."
        val text = PenaAiSources.resolveNukil(B.prepareTags(raw, B.JAWA), emptyMap()).text
        assertTrue(text, text.contains("{{AYAT 14:7 ARAB}}") && text.contains("{{AYAT 2:152}}") && text.contains("Artinya: Menawi"))
        val p = PenaAi.Prepared("x", listOf("q"), emptyList(), emptyList(), mode = PenaAi.Mode.JAWAB, bahasa = B.JAWA)
        val final = PenaAi.finalize(text, p)
        assertTrue(final, final.contains("{{AYAT 14:7 ARAB}}\nTegesipun: Menawi"))
        assertEquals(listOf("14:7", "2:152"), PenaAiSources.refsIn(final).map { it.key })
        // Bahasa Indonesia: terjemah Kemenag tetap dari aplikasi
        val id = PenaAiSources.resolveNukil(B.prepareTags(raw, B.ID), emptyMap()).text
        assertTrue(id, id.contains("{{AYAT 14:7}}") && !id.contains("Artinya"))
    }

    @Test fun tulisanArabSendiriBukanKutipan() {
        val t = "طلب العلم يحتاج إلى صبر وصدق. وقال بعضهم «من جد وجد ومن زرع حصد يا ولدي». وهذا واضح."
        assertEquals(listOf("من جد وجد ومن زرع حصد يا ولدي"), B.quotedSegments(t))
        assertEquals("طلب العلم يحتاج إلى صبر وصدق. وهذا واضح.", B.dropSentences(t, B.quotedSegments(t)))
        val q = "ذهبت إلى المسجد مع أبي صباحا"
        assertFalse(PenaAi.claimsSource("Contoh kalimatnya:\n$q\nArtinya: Saya pergi ke masjid.", q))
        assertTrue(PenaAi.claimsSource("Rasulullah bersabda dalam hadis:\n$q\n", q))
    }

    @Test fun bahasaJawabanDinilai() {
        assertTrue(PenaUji.inLanguage("Para jamaah ingkang dipun rahmati Allah, sumangga kita sami syukur dhateng Gusti Allah awit nikmat ingkang sampun dipun paringaken", B.JAWA))
        assertFalse(PenaUji.inLanguage("Jamaah yang dirahmati Allah, marilah kita bersyukur kepada Allah atas nikmat yang telah dilimpahkan dan jangan lupa untuk berdoa", B.JAWA))
        assertTrue(PenaUji.inLanguage("طلب العلم يحتاج إلى الصبر", B.ARAB))
    }
}

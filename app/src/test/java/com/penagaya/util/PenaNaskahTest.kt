package com.penagaya.util

import org.junit.Assert.*
import org.junit.Test

/** Pelajaran dari suntingan pemilik atas khutbah bahasa Jawa (31 Desember 2026). */
@org.junit.runner.RunWith(org.robolectric.RobolectricTestRunner::class)
@org.robolectric.annotation.Config(sdk = [34])
class PenaNaskahTest {
    private val N = PenaNaskah

    @Test fun harakatHanyaBilaHurufnyaSama() {
        val asli = "مضى أمسُكَ الماضي شهيدًا معدلًا"
        assertEquals("مَضَى أَمْسُكَ الْمَاضِي شَهِيدًا مُعَدَّلًا", N.pasangHarakat(asli, "مَضَى أَمْسُكَ الْمَاضِي شَهِيدًا مُعَدَّلًا"))
        // Satu kata diganti AI: kata itu tetap seperti di kitab, yang lain berharakat
        assertEquals("مَضَى أَمْسُكَ الماضي شَهِيدًا مُعَدَّلًا", N.pasangHarakat(asli, "مَضَى أَمْسُكَ الْقَدِيمُ شَهِيدًا مُعَدَّلًا"))
        assertEquals(asli, N.pasangHarakat(asli, "مَضَى أَمْسُكَ شَهِيدًا"))
        assertEquals("فَالْأَشْهُرُ الْفَاضِلَةُ، ذُو الْحِجَّةِ.", N.pasangHarakat("فالأشهر الفاضلة، ذو الحجة.", "فَالْأَشْهُرُ الْفَاضِلَةُ ذُو الْحِجَّةِ"))
    }

    @Test fun nukilanGundulDikenali() {
        val t = "Kados dawuhipun Imam Al-Ghazali:\n\nفالأشهر الفاضلة ذو الحجة والمحرم ورجب وشعبان\n(إحياء علوم الدين — أبو حامد الغزالي، ج ١، ص ٢٣٧)\nArtinya: Dene sasi\n{{AYAT 14:7 ARAB}}\nالْحَمْدُ لِلَّهِ رَبِّ الْعَالَمِينَ"
        assertEquals(listOf("فالأشهر الفاضلة ذو الحجة والمحرم ورجب وشعبان"), N.gundul(t))
        val hasil = N.pasang(t, listOf("فالأشهر الفاضلة ذو الحجة والمحرم ورجب وشعبان" to "X"))
        assertTrue(hasil.contains("\nX\n(إحياء") && hasil.contains("{{AYAT 14:7 ARAB}}"))
    }

    @Test fun baitDitulisPerLarik() {
        assertEquals("مَضَى أَمْسُكَ الْمَاضِي شَهِيدًا مُعَدَّلًا ...\nوَأَعْقَبَهُ يَوْمٌ عَلَيْكَ جَدِيدُ", N.larik("مَضَى أَمْسُكَ الْمَاضِي شَهِيدًا مُعَدَّلًا ... وَأَعْقَبَهُ يَوْمٌ عَلَيْكَ جَدِيدُ"))
        val prosa = "Lajeng ... kita sami syukur"; assertEquals(prosa, N.larik(prosa))
    }

    @Test fun kramaDirapikan() {
        assertEquals("Para jamaah Jumat ingkang dipun rahmati Allah.", N.rapikanJawa("Para jamaah jumah ingkang dipun rahmati Allah."))
        assertEquals("Sasi Rajab ingkang sakniki lumampah, sowan dhumateng Allah Subhanahu wa Ta’ala.", N.rapikanJawa("Sasi Rajab ingkang saiki lumampah, sowan dhumateng Allah Subhanahuma wa Taala."))
        assertEquals("Para ulama salaf rumiyin sampun biasa ndedonga kagem bekal benjing.", N.rapikanJawa("Para ulama salaf biyen sampun biasa ndedonga kanggo bekal besuk."))
        assertEquals("Artinya: Dina kepungkur ingkang sampun liwat boten badhe saged wangsul malih.", N.rapikanJawa("Artinya: Dina kepungkur sing wis liwat ora bakal bisa bali maneh."))
        // Firman Allah kepada hamba-Nya memakai ngoko luhur, dan petikan langsung tidak diubah
        val ayat = "{{AYAT 14:7 ARAB}}\nArtinya: Satuhune menawa sira padha syukur, Gusti Allah bakal nambahi nikmat marang sira."
        assertEquals(ayat, N.rapikanJawa(ayat))
        val paribasan = "Kados paribasan “sapa sing nandur bakal ngundhuh” punika."; assertEquals(paribasan, N.rapikanJawa(paribasan))
        assertEquals("Bisane boten kesingan", N.rapikanJawa("Bisane ora kesingan"))
        assertTrue(N.ngoko("Khutbah bahasa Jawa ngoko")); assertFalse(N.ngoko("Khutbah Jumat bahasa Jawa"))
    }

    @Test fun bacaUlangDijaga() {
        val l = "Kados dawahipun Imam Ibnu al-Mubarrid wonten ing kitab Maʿārif al-Inʿām:"
        assertTrue(N.terimaJawa(l, "Kados dawuhipun Imam Ibnu al-Mubarrid wonten ing kitab Maʿārif al-Inʿām:"))
        assertFalse(N.terimaJawa(l, "Kados dawuhipun Imam Ibnu al-Mubarrid wonten ing kitab Maarif al-Inam punika:"))
        assertFalse(N.terimaJawa("Artinya: Lan nalika Pangeran ngandika", "Lan nalika Pangeran ngandika dhumateng kita"))
        assertFalse(N.terimaJawa("Pramila sumangga kita titeni nikmat", "Maka marilah kita ingat nikmat yang telah diberikan itu"))
        val b = N.butirJawa("Nyuwun Ngaso Nyiapaken Mental\n\nKHUTBAH PERTAMA\n{{KHUTBAH PEMBUKA I}}\nPara jamaah ingkang minulya.\n{{AYAT 14:7 ARAB}}\nArtinya: Satuhune menawa sira syukur.\nنص عربي طويل هنا\nArtinya: Dene sasi ingkang mulya.")
        assertEquals(listOf("judul", "isi", "terjemah ayat", "terjemah nukilan"), b.map { it.jenis })
    }

    @Test fun naskahKhutbahSiapDibaca() {
        val rujukan = "(إحياء علوم الدين — أبو حامد الغزالي، ج ١، ص ٢٣٧)"
        val p = PenaAi.Prepared("x", listOf("q"), emptyList(), emptyList(), mode = PenaAi.Mode.KHUTBAH, bahasa = PenaBahasa.JAWA, labeled = mapOf("K1" to PenaAiSources.Labeled(rujukan, "x", null)))
        val f = PenaAi.finalize("Judul\n\nKHUTBAH PERTAMA\n\n{{AYAT 14:7 ARAB}}\nArtinya: Lan nalika.\n\nفَالْأَشْهُرُ الْفَاضِلَةُ ذُو الْحِجَّةِ\n$rujukan\nArtinya: Dene sasi.", p)
        assertTrue(f, "{{AYAT 14:7 ARAB IMLA}}" in f); assertFalse(f, "ص ٢٣٧" in f); assertTrue(f, "Tegesipun: Dene sasi." in f)
        assertEquals(listOf("14:7"), PenaAiSources.refsIn(f).map { it.key })
        // Artikel dan jawaban tetap memakai rasm mushaf dan rujukan kitabnya
        val a = PenaAi.finalize("{{AYAT 14:7 ARAB}}\nArtinya: Lan.\n\nفَالْأَشْهُرُ الْفَاضِلَةُ ذُو الْحِجَّةِ\n$rujukan\nArtinya: Dene sasi.", p.copy(mode = PenaAi.Mode.ARTIKEL))
        assertTrue(a, "{{AYAT 14:7 ARAB}}" in a && "ص ٢٣٧" in a)
    }

    @Test fun pelajaranMasukPedoman() {
        val s = PenaAi.systemFor(PenaAi.Mode.KHUTBAH, PenaBahasa.JAWA)
        assertTrue("sakniki" in s && "winates" in s && "sira padha syukur" in s)
        assertFalse("sakniki" in PenaAi.systemFor(PenaAi.Mode.KHUTBAH, PenaBahasa.ID))
    }

    @Test fun kataSulitDiganti() {
        assertEquals("Papan ingkang sae kagem nindakaken ibadah, dados tameng rohani lan bab ingkang penting.", N.rapikanJawa("Papan ingkang sae kanggo nggilut ibadah, dados tamper rohani tuwin bab ingkang wigati."))
        val t = "Nyambut Ramadhan\n\nPara jamaah, takwa menika pepadhang sumrambah.\nImam Sumrambah ngendika “sumrambah” makaten.\n{{AYAT 14:7 ARAB}}\nArtinya: Nikmat-Ku sumrambah marang sira."
        val s = N.saringSulit(t, listOf("sumrambah" to "nyebar", "Ramadhan" to "Pasa", "takwa" to "تقوى", "tidakada" to "x", "pepadhang" to "cahya ingkang madhangi manah kita"))
        assertEquals(listOf("sumrambah" to "nyebar"), s)
        val h = N.gantiSulit(t, s)
        assertTrue(h, "pepadhang nyebar." in h && "Imam Sumrambah" in h && "“sumrambah”" in h && "Nikmat-Ku sumrambah" in h && "{{AYAT 14:7 ARAB}}" in h)
    }

    @Test fun pedomanJawaMementingkanKemudahan() {
        for (m in listOf(PenaAi.Mode.KHUTBAH, PenaAi.Mode.JAWAB, PenaAi.Mode.ARTIKEL)) PenaAi.systemFor(m, PenaBahasa.JAWA).let { assertTrue("sekali dengar" in it && "bukan nggilut" in it); assertFalse("penutur asli yang terpelajar" in it) }
        assertTrue("penutur asli yang terpelajar" in PenaAi.systemFor(PenaAi.Mode.JAWAB, PenaBahasa.INGGRIS))
    }
}

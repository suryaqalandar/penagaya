package com.penagaya.util

import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Kesalahan khutbah tahun baru 2027 yang ditemukan pemilik (1 Januari 2027). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class PenaKhutbahTahunBaruTest {
    private val jalalain = "﴿وإذْ تَأَذَّنَ﴾ أعْلَمَ ﴿رَبّكُمْ لَئِنْ شَكَرْتُمْ﴾ نِعْمَتِي بِالتَّوْحِيدِ والطّاعَة ﴿لَأَزِيدَنكُمْ ولَئِنْ كَفَرْتُمْ﴾ جَحَدْتُمْ النِّعْمَة بِالكُفْرِ والمَعْصِيَة لَأُعَذِّبَنكُمْ دَلَّ عَلَيْهِ ﴿إنّ عَذابِي لَشَدِيد﴾"

    @Test fun jalalainMenurutSurah() {
        val t = PenaTafsir.betulkanJalalain("{{AYAT 14:7 TEKS}}\n\nTegesipun: Isi.\n\nImam Jalāluddīn al-Maḥallī lan Imam Jalāluddīn as-Suyūṭī wonten ing Tafsīr al-Jalālayn ngendika:")
        assertTrue(t, t.endsWith("Imam as-Suyuthi wonten ing Tafsīr al-Jalālayn ngendika:"))
        assertEquals("(QS. Al-Hasyr [59]: 18)\n\nImam al-Mahalli menjelaskan:", PenaTafsir.betulkanJalalain("(QS. Al-Hasyr [59]: 18)\n\nImam al-Mahalli dan Imam as-Suyuthi menjelaskan:"))
        // Rujukan kitab sesudah nukilan lebih menentukan daripada ayat di atasnya
        assertTrue("Imam as-Suyuthi ngendika" in PenaTafsir.betulkanJalalain("{{AYAT 59:18}}\n\nImam Jalalain ngendika:\n\nنص\n\n(Tafsir Al-Jalalain atas QS. Ibrahim [14]: 7)"))
        val kitab = "{{AYAT 14:7}}\nTafsir al-Jalalain karya Imam al-Mahalli dan Imam as-Suyuthi."
        assertEquals(kitab, PenaTafsir.betulkanJalalain(kitab))
    }

    @Test fun harakatBolongDikenali() {
        assertEquals(listOf(jalalain), PenaNaskah.gundul("Judul\n\n$jalalain"))
        val lengkap = "أَصْلُ الطَّاعَةِ الْوَرَعُ، وَأَصْلُ الْوَرَعِ التُّقَى، وَأَصْلُ التُّقَى مُحَاسَبَةُ النَّفْسِ، وَمُحَاسَبَةُ النَّفْسِ مِنَ الْخَوْفِ وَالرَّجَاءِ"
        assertEquals(emptyList<String>(), PenaNaskah.gundul(lengkap))
        listOf("الشَّيْخَ", "عَلَى", "هٰذَا", "يَوْمِ", "لِلّٰهِ", "ذِي").forEach { assertFalse(it, PenaNaskah.bolong(it)) }
        listOf("والطّاعَة", "لَأَزِيدَنكُمْ", "رَبّكُمْ", "لَشَدِيد").forEach { assertTrue(it, PenaNaskah.bolong(it)) }
        // Kata yang sudah lengkap tidak diganti usulan AI
        assertEquals("نِعْمَتِي وَالطَّاعَةِ", PenaNaskah.pasangHarakat("نِعْمَتِي والطّاعَة", "نِعْمَتَي وَالطَّاعَةِ"))
    }

    @Test fun sanadTidakDibacakan() {
        val t = PenaNaskah.tanpaSanad("Para ulama dhawuh.\n\nسَمِعْتُ الشَّيْخَ أَبَا عَلِيٍّ الدَّقَّاقَ يَقُولُ: «أَصْلُ الطَّاعَةِ الْوَرَعُ»\n\nTegesipun: Kula mireng Syaikh Abu Ali ad-Daqqaq ngendika, \"pokokipun taat inggih menika wira'i.\"\n\nLajeng.")
        assertEquals("Para ulama dhawuh.\n\nSyaikh Abu Ali ad-Daqqaq ngendika:\n\nأَصْلُ الطَّاعَةِ الْوَرَعُ\n\nTegesipun: Pokokipun taat inggih menika wira'i.\n\nLajeng.", t)
        val biasa = "سَمِعْتُ أَبِي يَقُولُ: نَصٌّ\n\nArtinya: Teks lain."; assertEquals(biasa, PenaNaskah.tanpaSanad(biasa))
    }

    @Test fun tafsirDiBawahAyatnya() {
        val src = PenaAiSources.Labeled("(Tafsir Al-Jalalain atas QS. Ibrahim [14]: 7)", jalalain, null)
        val rows = JSONArray().put(JSONObject().put("no", 1).put("awal", "وإذ تأذن أعلم ربكم").put("pengantar", "Imam as-Suyuthi menjelaskan").put("artinya", "Ingatlah ketika Tuhanmu memberitahukan janji-Nya."))
        val t = PenaAi.insertChosen("Judul\n\n{{AYAT 14:7 TEKS}}\n\nArtinya: Ayat syukur.\n\nPenjelasan.\n\n{{AYAT 3:103 TEKS}}\n\nArtinya: Ayat lain.\n\nPenutup.", listOf(src to jalalain), rows, 1)
        assertTrue(t, t.indexOf("Imam as-Suyuthi menjelaskan") in t.indexOf("Ayat syukur")..t.indexOf("Penjelasan."))
    }

    @Test fun ngokoDanImbuhanDirapikan() {
        val r = PenaNaskah.rapikanJawa("Ngenani ayat mau, syukur menika dudu namung lisan.\nAja ngantos umur kita suda, sumangga ngedohi maksiat.\nAwit saking hidayah-ipun saha ridha-ipun, kito ngintun koreksi dhumateng dhiri.")
        assertEquals("Ngenani ayat wau, syukur menika boten namung lisan.\nSampun ngantos umur kita suda, sumangga nebihi maksiat.\nAwit saking hidayahipun saha ridhanipun, kita niti priksa dhumateng dhiri.", r)
        // Firman Allah tetap ngoko luhur
        val f = "Tegesipun: Menawa sira padha syukur marang nikmat-Ku, iku bakal ditambahi."
        assertEquals(f, PenaNaskah.rapikanJawa(f))
    }

    /** Usulan DeepSeek yang disetujui, beserta pengecualiannya. */
    @Test fun usulanKramaDenganPengecualian() {
        assertEquals("Khatib ngajak dhiri pribadi lan panjenengan sami, amargi dinten menika taun enggal ingkang sae.", PenaNaskah.rapikanJawa("Khatib ngaturi dhiri pribadi lan sliramu podho, krana dina menika taun anyar kang sae."))
        assertEquals("Ngibadah krana Allah manfaatipun ageng.", PenaNaskah.rapikanJawa("Ngibadah krana Allah mupangate ageng."))
        assertEquals("Mbak Dina saking Bali badhe wangsul.", PenaNaskah.rapikanJawa("Mbak Dina saking Bali bakal bali."))
        // Terjemah ayat tetap lugas; hanya ejaan Pangeran yang diluruskan
        val a = "{{AYAT 14:7 TEKS}}\n\nTegesipun: Nalika Pengeranira paring pawarta ing dina kang agung, sira padha syukura krana nikmat."
        assertEquals(a.replace("Pengeranira", "Pangeranira"), PenaNaskah.rapikanJawa(a))
        listOf("krama andhap", "hadis qudsi", "Pangeranira").forEach { assertTrue(it, it in PenaNaskah.PELAJARAN_JAWA) }
        // Yang sengaja tidak dipasang
        assertEquals("Tiyang ingkang boten kiyat siyam.", PenaNaskah.rapikanJawa("Tiyang ingkang boten kiyat siyam."))
    }

    @Test fun sumberYangDinukilSaja() {
        val a = PenaAiSources.Labeled("الزهد الكبير", "باب الورع. أصل الطاعة الورع، وأصل الورع التقى، وأصل التقى محاسبة النفس. انتهى", null)
        val b = PenaAiSources.Labeled("مقالات الإسلاميين", "واختلفوا في الإرجاء على مقالات كثيرة ليس هذا موضعها", null)
        val t = PenaAiSources.Labeled("(Tafsir Ath-Thabari atas QS. Ibrahim [14]: 7)", "القول في تأويل قوله تعالى", null)
        assertEquals(listOf("الزهد الكبير"), PenaNaskah.sumberDinukil("Judul\n\nأَصْلُ الطَّاعَةِ الْوَرَعُ، وَأَصْلُ الْوَرَعِ التُّقَى، وَأَصْلُ التُّقَى مُحَاسَبَةُ النَّفْسِ", listOf(a, b, t)))
        assertTrue(PenaNaskah.samaSumber("(Tafsir Al-Jalalain atas QS. Ibrahim [14]: 7)", "Tafsir Al-Jalalain atas QS. Ibrahim [14]: 7"))
    }

    @Test fun aturanMasukPerintah() { assertTrue("SUSUNAN DALIL" in PenaAi.systemFor(PenaAi.Mode.KHUTBAH)); assertFalse("SUSUNAN DALIL" in PenaAi.systemFor(PenaAi.Mode.JAWAB)) }
}

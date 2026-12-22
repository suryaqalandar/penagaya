package com.penagaya.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Pembersihan akhir jawaban Pena AI, dari temuan laporan uji mutu 22 Des 2026. */
@org.junit.runner.RunWith(org.robolectric.RobolectricTestRunner::class)
@org.robolectric.annotation.Config(sdk = [34])
class PenaCleanProseTest {
    @Test fun kalimatTokohTerlarangDibuang() {
        val t = "Penjelasan tersebut dikuatkan oleh Imam Ibnul Qayyim Al-Jauziyyah dalam kitabnya, yang menguraikan taubat. Allah membuka pintu seluas-luasnya bagi hamba yang ingin memperbaiki diri."
        val out = PenaAi.cleanProse(t)
        assertFalse(out.contains("Qayyim"))
        assertEquals("Allah membuka pintu seluas-luasnya bagi hamba yang ingin memperbaiki diri.", out)
        listOf("Ibnu Taimiyyah berkata", "menurut Ibn al-Qayyim", "dinilai sahih oleh al-Albani", "fatwa Bin Baz", "Syekh Utsaimin", "Muhammad bin Abdul Wahhab")
            .forEach { assertTrue(it, PenaAiPiss.bannedLatin(it)) }
        listOf("Ibnul Jauzi dalam Shaid al-Khathir", "Ibnu Hajar al-Haitami", "Ibnu Qudamah", "Imam al-Baqillani", "Abu Bakar al-Baihaqi")
            .forEach { assertFalse(it, PenaAiPiss.bannedLatin(it)) }
    }

    @Test fun pemisahMarkdownDibuang() {
        val out = PenaAi.cleanProse("Paragraf akhir khutbah pertama.\n\n***\n\nKHUTBAH KEDUA")
        assertEquals("Paragraf akhir khutbah pertama.\n\nKHUTBAH KEDUA", out)
    }

    @Test fun artinyaGandaDirapikan() {
        val out = PenaAi.cleanProse("Artinya: (Pencipta langit) yakni dari tiada.Artinya: (Pencipta langit) yakni dari tiada, menjadikan pasangan.")
        assertEquals("Artinya: (Pencipta langit) yakni dari tiada, menjadikan pasangan.", out)
    }

    @Test fun kataAsingDibuang() {
        assertEquals("Penjelasan:", PenaAi.cleanProse("Penjelasan rutzerklärung:"))
    }

    @Test fun paragrafTerpotongDipangkas() {
        val cut = "Kesulitan disebut dua kali dalam bentuk ma'rifah. Penjelasan ini diperkuat oleh atsar dari sahabat dan penjelasan para"
        assertEquals("Kesulitan disebut dua kali dalam bentuk ma'rifah.", PenaAi.cleanProse(cut))
        val only = "Awal paragraf.\n\nPenjelasan ini diperkuat oleh atsar dari sahabat dan penjelasan para ulama tafsir yang"
        assertEquals("Awal paragraf.", PenaAi.cleanProse(only))
        // Butir daftar dan teks Arab di akhir tidak disentuh
        val list = "Syaratnya:\n1. Hujan harus masih turun saat memulai shalat kedua di masjid yang jauh dari rumah"
        assertEquals(list, PenaAi.cleanProse(list))
        val arab = "Doa penutup:\nرَبَّنَا آتِنَا فِي الدُّنْيَا حَسَنَةً وَفِي الْآخِرَةِ حَسَنَةً وَقِنَا عَذَابَ النَّارِ"
        assertEquals(arab, PenaAi.cleanProse(arab))
    }

    @Test fun judulTafsirThabariBukanNukilan() {
        assertTrue(PenaAiSources.isHeading("• * القول في تأويل قوله: ﴿إِنَّ فِي خَلْقِ السَّمَاوَاتِ وَالأرْضِ﴾"))
    }

    @Test fun ujiTidakMenganggapBarisRujukanSebagaiJudul() {
        val case = PenaUji.CASES.first { it.id == "R1" }
        val answer = "Moderasi beragama di desa tampak dari hubungan bertetangga yang baik antara warga yang berbeda pandangan.\n\n" +
            "الْجِيرَانُ ثَلَاثَةٌ فَمِنْهُمْ مَنْ لَهُ ثَلَاثَةُ حُقُوقٍ وَمِنْهُمْ مَنْ لَهُ حَقَّانِ وَمِنْهُمْ مَنْ لَهُ حَقٌّ وَاحِدٌ\n" +
            "(تنبيه الغافلين بأحاديث سيد الأنبياء والمرسلين للسمرقندي — أبو الليث السمرقندي، ج ١، ص ١٤٢)\n" +
            "Artinya: Tetangga itu ada tiga macam."
        val checks = PenaUji.evaluate(case, answer, case.mode, 2, 6)
        assertTrue(checks.first { it.name == "Nukilan bukan sekadar judul bab" }.ok)
        assertTrue(checks.first { it.name == "Jawaban utuh (tidak terpotong)" }.ok)
    }
}

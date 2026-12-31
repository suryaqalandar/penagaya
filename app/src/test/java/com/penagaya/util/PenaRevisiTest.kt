package com.penagaya.util

import org.junit.Assert.*
import org.junit.Test

/** "Betulkan itu" di obrolan yang sama harus mengubah naskah yang ada, bukan menulis khutbah dan referensi baru. */
@org.junit.runner.RunWith(org.robolectric.RobolectricTestRunner::class)
@org.robolectric.annotation.Config(sdk = [34])
class PenaRevisiTest {
    private val R = PenaRevisi
    private val khutbah = """Nyambut Ramadhan

KHUTBAH PERTAMA

اَلْحَمْدُ لِلّٰهِ نَحْمَدُهُ وَنَسْتَعِينُهُ

Para jamaah, sasi Rajab dados papan kagem nggilut ibadah.

Takwa menika dados tamper rohani.

{{AYAT 14:7 ARAB IMLA}}
Tegesipun: Lan nalika Pangeran ngandika.

فَالْأَشْهُرُ الْفَاضِلَةُ ذُو الْحِجَّةِ وَالْمُحَرَّمُ
Tegesipun: Dene sasi ingkang utami inggih menika Dzulhijjah lan Muharram.

KHUTBAH KEDUA

{{AYAT 33:56 TEKS IMLA}}"""

    @Test fun permintaanMembetulkanDikenali() {
        for (p in listOf("Betulkan itu", "betulkan bahasa Jawanya, banyak kata yang tidak saya mengerti seperti nggilut, tamper", "Bahasa Jawa khutbah tadi sulit dimengerti", "Perbaiki khutbahnya",
            "Tolong ganti kata nggilut", "Terlalu panjang", "Jangan pakai kata sastra", "Kalimat kedua keliru", "Dandani basane", "Hapus paragraf terakhir", "Persingkat khutbahnya", "Ubah judul dan bahasanya"))
            assertEquals(p, PenaRevisi.Niat.YA, R.niat(p))
        for (p in listOf("Buatkan khutbah baru tentang sabar", "Tulis khutbah Jumat bahasa Jawa tentang syukur", "Apa hukum shalat jamak?", "Terima kasih", "Tambahkan dalil hadis tentang syukur", "Ubah menjadi kultum",
            "Jelaskan maksud paragraf kedua", "Perbaiki kesimpulan hukumnya, sebenarnya boleh atau tidak?", "Rapikan teks ini: " + "kata ".repeat(400)))
            assertEquals(p, PenaRevisi.Niat.TIDAK, R.niat(p))
        assertEquals(PenaRevisi.Niat.RAGU, R.niat("Bahasanya kok begitu"))
        assertNull(PenaScopedEdit.target("Ubah judul dan bahasanya")); assertEquals(PenaScopedEdit.Part.TITLE, PenaScopedEdit.target("Ganti judulnya"))
    }

    @Test fun naskahYangDimaksudDitemukan() {
        val lain = "Shalat jamak boleh dilakukan musafir. ".repeat(10); val panjang = khutbah + "\n" + "Isi khutbah. ".repeat(20)
        val t = listOf(PenaAi.Message("user", "Khutbah"), PenaAi.Message("model", panjang), PenaAi.Message("user", "Hukum jamak?"), PenaAi.Message("model", lain))
        assertEquals(panjang, R.naskah(t, "Betulkan khutbah tadi")); assertEquals(lain, R.naskah(t, "Betulkan itu")); assertNull(R.naskah(t.take(1), "Betulkan"))
    }

    @Test fun hanyaBarisYangDimintaBerubah() {
        val b = R.baris(khutbah)
        fun no(awal: String) = b.first { it.teks.startsWith(awal) }.no
        val h = R.pasang(khutbah, PenaRevisi.Usul(ubah = mapOf(no("Para") to "Para jamaah, sasi Rajab dados papan kagem nindakaken ibadah.", no("Takwa") to "Takwa menika dados tameng rohani.")), "betulkan")
        assertEquals(khutbah.replace("nggilut", "nindakaken").replace("tamper", "tameng"), h)
        // Ayat, teks Arab, label, dan rujukan baru dari AI ditolak
        val nakal = PenaRevisi.Usul(ubah = mapOf(no("{{AYAT 14") to "{{AYAT 2:183}}", no("KHUTBAH PERTAMA") to "PEMBUKA", no("اَلْحَمْدُ") to "اَلْحَمْدُ لِلّٰهِ رَبِّ الْعَالَمِينَ",
            no("Takwa") to "Takwa menika tameng (QS. Al-Baqarah [2]: 183).", no("Para") to "Para jamaah, إنما الأعمال بالنيات.", no("Tegesipun: Lan") to "Lan nalika Pangeran ngandika malih."), sisip = mapOf(no("Para") to "Wonten hadis (HR. Muslim) bab puasa."))
        assertEquals(khutbah, R.pasang(khutbah, nakal, "betulkan"))
    }

    @Test fun hapusDanSisip() {
        val b = R.baris(khutbah); fun no(awal: String) = b.first { it.teks.startsWith(awal) }.no
        val h = R.pasang(khutbah, PenaRevisi.Usul(hapus = setOf(no("فَالْ"), no("اَلْحَمْدُ")), sisip = mapOf(no("Takwa") to "Sumangga dipun jagi.")), "hapus nukilan itu")
        assertFalse(h, "الْفَاضِلَةُ" in h || "Dzulhijjah" in h)          // nukilan hilang utuh bersama terjemahnya
        assertTrue(h, "اَلْحَمْدُ" in h && "tamper rohani.\n\nSumangga dipun jagi." in h)   // rukun khutbah tetap ada
        assertEquals(khutbah, R.pasang(khutbah, PenaRevisi.Usul(hapus = b.map { it.no }.toSet()).let { PenaRevisi.Usul(hapus = it.hapus - no("فَالْ")) }, "x"))
    }

    @Test fun harakatBolehDibetulkan() {
        val b = R.baris(khutbah).first { it.teks.startsWith("فَالْ") }
        assertTrue(R.terima(b, "فَالْأَشْهُرُ الْفَاضِلَةُ ذُو الْحِجَّةِ وَالْمُحَرَّمِ", "Harakat al-muharram keliru"))
        assertFalse(R.terima(b, "فَالْأَشْهُرُ الْكَرِيمَةُ ذُو الْحِجَّةِ وَالْمُحَرَّمُ", "Harakatnya keliru"))
        assertTrue(R.terima(b, "فَالْأَشْهُرُ الْكَرِيمَةُ ذُو الْحِجَّةِ وَالْمُحَرَّمُ", "Ganti الفاضلة dengan الكريمة"))
    }
}

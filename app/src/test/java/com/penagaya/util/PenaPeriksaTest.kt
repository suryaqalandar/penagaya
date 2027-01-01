package com.penagaya.util

import com.penagaya.util.PenaPeriksa.Jenis
import org.junit.After
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class PenaPeriksaTest {
    private val c get() = RuntimeEnvironment.getApplication()
    @After fun bersih() { PenaKoreksi.daftar.forEach { PenaKoreksi.hapus(c, it) } }

    private val ayat = "وَإِذْ تَأَذَّنَ رَبُّكُمْ لَئِنْ شَكَرْتُمْ لَأَزِيدَنَّكُمْ ۖ وَلَئِنْ كَفَرْتُمْ إِنَّ عَذَابِي لَشَدِيدٌ"
    private val naskah = """
        Nyiapaken Sangu Takwa

        Para jamaah ingkang dipun rahmati Allah, syukur menika dudu namung lisan, nanging ugi nindakaken sedaya perintahipun saha ninggalaken laranganipun supados gesang kita berkah.

        $ayat

        (QS. Ibrahim [14]: 7)

        Tegesipun: Satuhune menawa sira padha syukur, temen Gusti Allah bakal nambahi nikmat marang sira.

        Ngenani ayat mau, Imam al-Mahalli lan Imam as-Suyuthi nerangaken menawi nikmat kedah dipun syukuri kanthi tauhid lan taat.

        Aja ngantos umur kita suda, lan aja ngantos amal kita kirang, sumangga kita ngedohi maksiat kanthi sabar lan istiqamah ing sedaya wekdal.
    """.trimIndent()

    @Test fun temuanPasti() {
        val t = PenaPeriksa.pasti(naskah)
        val tokoh = t.single { it.jenis == Jenis.TOKOH }
        assertEquals("al-Mahalli lan Imam as-Suyuthi" to "as-Suyuthi", tokoh.tampilLama to tokoh.tampilBaru)
        assertEquals(Triple("Ngenani ayat mau, Imam ", "al-Mahalli lan Imam as-Suyuthi", " nerangaken menawi nikmat kedah dipun syukuri kanthi tauhid lan taat."), PenaPeriksa.konteks(naskah, tokoh)); assertFalse("al-Mahalli" in tokoh.baru)
        val kata = t.filter { it.jenis == Jenis.BAHASA }.associate { it.lama to it.baru }
        assertEquals("sampun ngantos", kata["aja ngantos"]); assertEquals("nebihi", kata["ngedohi"]); assertEquals("wau", kata["mau"])
        assertEquals(1, t.single { it.lama == "aja ngantos" }.letak.size)
        // Terjemah ayat yang lugas tidak ditunjuk
        assertTrue(t.none { it.lama in setOf("bakal", "marang", "menawa") })
        val hasil = t.fold(naskah) { s, x -> PenaPeriksa.pasang(s, x) }
        assertTrue(hasil, "Sampun ngantos umur kita suda, lan sampun ngantos amal" in hasil); assertTrue(hasil, "bakal nambahi nikmat marang sira" in hasil); assertTrue(ayat in hasil)
        assertEquals(hasil, com.penagaya.ui.naskahBetul(naskah, t, t.indices.associateWith { true })); assertEquals(naskah, com.penagaya.ui.naskahBetul(naskah, t, t.indices.associateWith { false }))
    }

    @Test fun ayatDicocokkan() {
        val (i, ref) = PenaPeriksa.barisAyat(naskah).single(); assertEquals("14:7", ref.key); assertEquals(ayat, naskah.lines()[i])
        assertNull(PenaPeriksa.nilaiAyat(i, ayat, ref, ayat))
        val gundul = PenaPeriksa.nilaiAyat(i, "وإذ تأذن ربكم لئن شكرتم لأزيدنكم ولئن كفرتم إن عذابي لشديد", ref, ayat)!!
        assertEquals(Jenis.HARAKAT, gundul.jenis); assertEquals(ayat, gundul.baru)
        val salah = PenaPeriksa.nilaiAyat(i, ayat.replace("لَأَزِيدَنَّكُمْ", "لَأَرْزُقَنَّكُمْ"), ref, ayat)!!
        assertEquals(Jenis.AYAT, salah.jenis); assertEquals("لَأَرْزُقَنَّكُمْ", salah.tampilLama); assertEquals(ayat, salah.baru)
        // Ayat lain sama sekali: hanya ditunjukkan, tidak diganti diam-diam
        assertFalse(PenaPeriksa.nilaiAyat(i, "قُلْ هُوَ اللَّهُ أَحَدٌ اللَّهُ الصَّمَدُ", ref, ayat)!!.bisa)
        listOf("(QS. Ibrahim: 7)" to "14:7", "QS Al-Hasyr 59:18" to "59:18", "(QS. Ali 'Imran [3]: 103)" to "3:103", "Q.S. al-Baqarah (2): 153-154" to "2:153-154", "(HR. Muslim)" to null).forEach { (a, b) -> assertEquals(a, b, PenaPeriksa.rujukanAyat(a)?.key) }
    }

    @Test fun temuanAiDisaring() {
        val b = PenaRevisi.baris("Judul Naskah\n\nPangeranmu mamerangi kalih sira.\n\n$ayat\n\nImam al-Qurthubi ngendika bab syukur.")
        fun t(no: Int, jenis: String, salah: String, betul: String, alasan: String = "Alasan yang cukup jelas") = PenaPeriksa.temuanAi("""{"temuan":[{"no":$no,"jenis":"$jenis","salah":"$salah","betul":"$betul","alasan":"$alasan"}]}""", b)
        assertEquals("paring pawarta", t(2, "arti", "mamerangi", "paring pawarta").single().baru)
        assertEquals(0, t(2, "arti", "tidak ada di naskah", "apa saja").size)          // bukan dari naskah
        assertEquals(0, t(2, "arti", "mamerangi", "paring pawarta (QS. Ibrahim: 7)").size)  // rujukan baru
        assertEquals(0, t(4, "tokoh", "al-Qurthubi", "Ibnu Taimiyyah").size)            // sumber terlarang
        assertFalse(t(3, "arti", "رَبُّكُمْ", "اللَّهُ").single().bisa)                    // teks Arab tidak diganti AI
        assertFalse(t(4, "susunan", "", "", "Penjelasan ini jauh dari ayatnya").single().bisa)
    }

    @Test fun permintaanGantiKata() {
        fun d(s: String) = PenaKoreksi.dari(s)
        assertEquals(listOf("nggilut" to "nindakaken"), d("Kata nggilut ganti nindakaken"))
        assertEquals(listOf("nggilut" to "nindakaken"), d("Tolong ganti kata \"nggilut\" dengan \"nindakaken\"."))
        assertEquals(listOf("tamper" to "tameng rohani"), d("jangan pakai tamper, pakai tameng rohani"))
        assertEquals(listOf("nggilut" to "nindakaken", "wasis" to "pinter"), d("nggilut ganti nindakaken, wasis ganti pinter"))
        listOf("Ganti temanya menjadi syukur", "ganti judul dengan yang lebih singkat", "Betulkan bahasanya", "ganti ayat dengan ayat lain", "Ubah khutbah ini ke bahasa Jawa", "ganti Allah dengan Gusti").forEach { assertNull(it, d(it)) }
    }

    @Test fun koreksiDiingatMenurutBahasa() {
        PenaKoreksi.ingat(c, listOf(PenaKoreksi.Butir("tauhid", "tauhid kang murni", true), PenaKoreksi.Butir("nikmat", "karunia", false)))
        val h = PenaKoreksi.terapkan(naskah)
        assertTrue(h, "kanthi tauhid kang murni" in h); assertFalse("karunia" in h); assertTrue("Terjemah ayat tetap", "bakal nambahi nikmat" in h)
        assertTrue("tauhid → tauhid kang murni" in PenaAi.systemFor(PenaAi.Mode.KHUTBAH, PenaBahasa.JAWA))
        assertEquals(Jenis.KOREKSI, PenaPeriksa.pasti(naskah).first { it.lama == "tauhid" }.jenis)
        // Cadangan digabung, bukan menimpa
        val s = PenaKoreksi.cadangkan(c); PenaKoreksi.hapus(c, PenaKoreksi.daftar.first()); PenaKoreksi.pulihkan(c, s); assertEquals(2, PenaKoreksi.daftar.size)
        PenaKoreksi.pulihkan(c, "rusak"); assertEquals(2, PenaKoreksi.daftar.size)
    }

    /** Perbaikan dari Periksa Naskah: hanya bahasa dan ejaan, dan hanya menjadi pertimbangan, tidak pernah mengganti kata sendiri. */
    @Test fun perbaikanDiingatSebagaiPertimbangan() {
        val asli = naskah; val l = asli.lines(); fun letak(s: String) = listOf(l.indexOfFirst { s in it })
        val t = listOf(
            PenaPeriksa.Temuan(letak("kirang, sumangga"), Jenis.BAHASA, "kirang", "cicir"), PenaPeriksa.Temuan(letak("istiqamah"), Jenis.EJAAN, "istiqamah", "istikamah"),
            PenaPeriksa.Temuan(letak("berkah"), Jenis.ARTI, "berkah", "begja"), PenaPeriksa.Temuan(letak("Satuhune"), Jenis.TERJEMAH, "temen", "yekti"), PenaPeriksa.Temuan(letak("nerangaken"), Jenis.TOKOH, "as-Suyuthi", "al-Mahalli"),
            PenaPeriksa.Temuan(letak("aja ngantos"), Jenis.BAHASA, "aja ngantos", "sampun ngantos", bawaan = true), PenaPeriksa.Temuan(letak("syukuri"), Jenis.SUSUNAN, "syukuri", "", "Saran saja"))
        val b = PenaPeriksa.layakDiingat(asli, t); assertEquals(listOf("kirang", "istiqamah"), b.map { it.lama })
        assertTrue(b.all { !it.selalu && it.jawa }); assertTrue(b[0].contoh, "amal kita cicir, sumangga" in b[0].contoh)
        assertTrue(PenaPeriksa.pasti(asli).filter { it.jenis == Jenis.BAHASA }.all { it.bawaan })

        PenaKoreksi.ingat(c, b + PenaKoreksi.Butir("nikmat", "kanugrahan", true))
        val h = PenaKoreksi.terapkan(asli); assertTrue("Kata yang bergantung kalimat tidak diganti aplikasi", "amal kita kirang" in h); assertTrue("kanugrahan" in h)
        assertTrue(PenaPeriksa.pasti(asli).none { it.lama == "kirang" }); assertTrue(PenaPeriksa.layakDiingat(asli, t).isEmpty())
        val p = PenaKoreksi.perintah(); assertTrue(p, "nikmat → kanugrahan." in p && "pertimbangan, bukan aturan umum" in p && "kirang → cicir, seperti di kalimat \"" in p); assertFalse("kirang → cicir" in p.substringBefore("KOREKSI PENGGUNA YANG"))
        assertEquals("", PenaKoreksi.pertimbangan(jawa = false))
        // Cadangan menyimpan cara pakainya; cadangan lama tetap berarti selalu diganti
        val s = PenaKoreksi.cadangkan(c); PenaKoreksi.daftar.forEach { PenaKoreksi.hapus(c, it) }; PenaKoreksi.pulihkan(c, s); assertEquals(b[0], PenaKoreksi.daftar.first { it.lama == "kirang" })
        PenaKoreksi.pulihkan(c, """[{"lama":"wasis","baru":"pinter","jawa":true}]"""); assertTrue(PenaKoreksi.daftar.first { it.lama == "wasis" }.selalu)
    }
}

package com.penagaya.util

import com.penagaya.util.PenaJadikan.Bentuk
import org.junit.After
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.time.LocalDate

/** Jadikan Bentuk Lain, Sudah Disampaikan, dan Saran Tema. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class PenaFiturTest {
    private val c get() = RuntimeEnvironment.getApplication()
    @After fun bersih() { PenaSampai.daftar.forEach { PenaSampai.hapus(c, it.id) } }

    private val ayat = "وَإِذْ تَأَذَّنَ رَبُّكُمْ لَئِنْ شَكَرْتُمْ لَأَزِيدَنَّكُمْ"
    private val nukilan = "الشُّكْرُ صَرْفُ النِّعْمَةِ فِي الطَّاعَةِ"
    private val naskah = """
        Syukur di Awal Tahun

        KHUTBAH PERTAMA

        الْحَمْدُ لِلّٰهِ رَبِّ الْعَالَمِينَ

        Ma'asyiral muslimin, marilah kita bersyukur atas umur yang masih diberikan. Allah Ta'ala berfirman:

        $ayat

        (QS. Ibrahim [14]: 7)

        Artinya: Jika kamu bersyukur, niscaya Aku akan menambah nikmat kepadamu.

        Imam al-Qurthubi menjelaskan dalam tafsirnya:

        $nukilan

        Artinya: Syukur adalah menggunakan nikmat untuk ketaatan.

        Mari kita pakai tahun baru ini untuk memperbaiki shalat kita.
    """.trimIndent()
    private val blok get() = PenaJadikan.blok(naskah)

    @Test fun dalilDisalinUtuh() {
        assertEquals(2, blok.size); assertTrue(blok[0].ayat); assertFalse(blok[1].ayat)
        assertEquals("Imam al-Qurthubi menjelaskan dalam tafsirnya:", blok[1].pengantar)
        val k = PenaJadikan.kerangka(naskah, blok); assertTrue(k, "{{BLOK 1}}" in k && "{{BLOK 2}}" in k); assertFalse(k, k.any { it in '\u0621'..'\u064A' }); assertFalse("menambah nikmat" in k)
    }

    @Test fun kultumHanyaMemakaiDalilAsal() {
        val raw = "```\nSyukur di Awal Tahun\nJamaah yang dimuliakan Allah, mari bersyukur. Imam al-Ghazali berkata syukur itu tiga. Umur adalah nikmat.\nAllah berfirman:\n{{BLOK 1}}\nوقال بعضهم كذا\nDalam QS. Al-Baqarah: 152 juga disebutkan. Mari perbaiki shalat.\nUlama berkata:\n{{BLOK 2}}\n{{BLOK 2}}\nMulai hari ini, shalatlah di awal waktu.\n```"
        val h = PenaJadikan.susun(raw, Bentuk.KULTUM, naskah, blok)
        assertTrue(h, h.startsWith("Syukur di Awal Tahun\n\n${PenaJadikan.SALAM}")); assertTrue(h, h.endsWith(PenaJadikan.TUTUP)); assertTrue(com.penagaya.ui.isPulpitText(h))
        assertEquals(1, h.split(ayat).size - 1); assertEquals(1, h.split(nukilan).size - 1); assertTrue("Artinya: Syukur adalah menggunakan nikmat untuk ketaatan." in h)
        assertTrue("Imam al-Qurthubi menjelaskan dalam tafsirnya:\n\n$nukilan" in h); assertFalse(h, "Ulama berkata" in h)
        listOf("Ghazali", "Al-Baqarah", "وقال بعضهم", "{{", "```").forEach { assertFalse(it + "\n" + h, it in h) }; assertTrue("Umur adalah nikmat." in h && "Mari perbaiki shalat." in h)
        // AI lupa menaruh dalil: ayatnya tetap dipasang
        assertTrue(ayat in PenaJadikan.susun("Judul\nJamaah, mari bersyukur.\nUmur nikmat.\nMari shalat.", Bentuk.KULTUM, naskah, blok))
    }

    @Test fun poinMemuatSemuaDalilDanUraianTanpaArab() {
        val p = PenaJadikan.susun("Syukur\n1. Umur adalah nikmat.\n{{BLOK 1}}\n2. Perbaiki shalat.", Bentuk.POIN, naskah, blok); assertTrue(p, ayat in p && nukilan in p); assertFalse("Assalamu" in p)
        val u = PenaJadikan.susun("Menyampaikan khutbah bertema syukur di awal tahun.\nMateri menjelaskan QS. Ibrahim: 7 serta penjelasan Imam al-Qurthubi. $ayat {{BLOK 1}} Imam an-Nawawi juga dikutip.", Bentuk.URAIAN, naskah, blok)
        assertEquals("Menyampaikan khutbah bertema syukur di awal tahun. Materi menjelaskan QS. Ibrahim: 7 serta penjelasan Imam al-Qurthubi.", u.trim())
        assertEquals("Khutbah: Syukur di Awal Tahun", PenaJadikan.nama(naskah))
    }

    @Test fun permintaanUbahBentuk() {
        mapOf("Jadikan kultum 7 menit" to Bentuk.KULTUM, "tolong jadikan khutbah ini poin ceramah" to Bentuk.POIN, "ubah menjadi uraian kegiatan" to Bentuk.URAIAN, "Jadikan khutbah tadi menjadi kultum." to Bentuk.KULTUM).forEach { (a, b) -> assertEquals(a, b, PenaJadikan.diminta(a)) }
        listOf("Buatkan kultum tentang sabar", "jadikan kultum tentang sabar untuk remaja", "apa itu poin").forEach { assertNull(it, PenaJadikan.diminta(it)) }
        Bentuk.entries.forEach { assertEquals(it, PenaJadikan.diminta(it.pesan)) }
    }

    @Test fun pernahDisampaikanDiTempatItu() {
        val b = PenaSampai.dari(naskah, "Buatkan khutbah tentang syukur", LocalDate.of(2027, 1, 1)); assertEquals("QS. Ibrahim: 7", b.ayat); assertEquals("Syukur di Awal Tahun", b.tema); assertEquals("", b.tempat)
        PenaSampai.simpan(c, b.copy(tempat = "Masjid Al-Ikhlas"))
        assertEquals(b.id, PenaSampai.pernah("Khutbah tentang syukur untuk Masjid Al-Ikhlas")?.id); assertEquals(b.id, PenaSampai.pernah("buatkan kultum syukur nikmat di masjid al ikhlas")?.id)
        listOf("Khutbah tentang syukur", "Khutbah tentang sabar untuk Masjid Al-Ikhlas", "Khutbah tentang syukur untuk Masjid Baiturrahman", "Apa hukum syukur di Masjid Al-Ikhlas?").forEach { assertNull(it, PenaSampai.pernah(it)) }
        val lain = PenaSampai.ayatLain("Khutbah tentang syukur untuk Masjid Al-Ikhlas.", PenaSampai.daftar.first()); assertEquals("Khutbah tentang syukur untuk Masjid Al-Ikhlas. Gunakan ayat selain QS. Ibrahim: 7.", lain)
        assertEquals(setOf("14:7"), PenaSampai.dihindari(lain)); assertEquals(setOf("14:7", "59:18"), PenaSampai.dihindari("Gunakan ayat selain QS. Ibrahim: 7, QS. Al-Hasyr: 18.")); assertTrue(PenaSampai.dihindari("Khutbah tentang QS. Ibrahim: 7").isEmpty()); assertNull(PenaSampai.pernah(lain))
        val s = PenaSampai.cadangkan(c); PenaSampai.hapus(c, b.id); PenaSampai.pulihkan(c, s); PenaSampai.pulihkan(c, s); assertEquals(1, PenaSampai.daftar.size)
    }

    @Test fun saranHanyaMenjelangHariBesar() {
        // 1 Januari 2027 dianggap 22 Rajab 1448
        fun h(d: LocalDate) = (21 + java.time.temporal.ChronoUnit.DAYS.between(LocalDate.of(2027, 1, 1), d)).toInt().let { CalendarUtils.HijriDate(1448, 7 + it / 30, it % 30 + 1) }
        assertEquals(listOf("Khutbah Isra Mi'raj" to "27 Rajab, 5 hari lagi", "Kultum menyambut Sya'ban" to "1 Sya'ban, 9 hari lagi"), PenaSaranTema.saran(LocalDate.of(2027, 1, 1), ::h).map { it.judul to it.ket })
        assertEquals("27 Rajab, hari ini", PenaSaranTema.saran(LocalDate.of(2027, 1, 6), ::h).first().ket); assertEquals("27 Rajab, besok", PenaSaranTema.saran(LocalDate.of(2027, 1, 5), ::h).first().ket)
        assertTrue(PenaSaranTema.saran(LocalDate.of(2026, 12, 15), { CalendarUtils.HijriDate(1448, 2, it.dayOfMonth.coerceAtMost(29)) }).isEmpty())
        // Sarannya dikenali sebagai permintaan naskah
        (0L..354L).flatMap { PenaSaranTema.saran(LocalDate.of(2027, 1, 1).plusDays(it)) { d -> CalendarUtils.hijriFor(d) } }.distinctBy { it.judul }.also { assertEquals(12, it.size) }.forEach { assertTrue(it.isi, PenaAi.guessMode(it.isi) in setOf(PenaAi.Mode.KHUTBAH, PenaAi.Mode.KULTUM)) }
    }
}

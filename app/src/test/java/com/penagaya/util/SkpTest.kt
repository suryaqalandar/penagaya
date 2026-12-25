package com.penagaya.util

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.background
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.penagaya.PenagayaApplication
import com.penagaya.ui.*
import com.penagaya.ui.theme.PenagayaTheme
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.time.LocalDate

/** Data contoh, bukan data pegawai siapa pun. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = PenagayaApplication::class, qualifiers = "in-rID-w360dp-h780dp-notnight-xhdpi")
class SkpTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    private val out = File("build/screenshots").apply { mkdirs() }
    private val hari = LocalDate.parse("2026-12-25")
    private fun t(s: String) = LocalDate.parse(s)
    private val drive = "https://drive.google.com/drive/folders/"
    private val a1 = "Tersusunnya Rencana Kerja Tahunan dan Rencana Kerja Operasional contoh pada kelompok sasaran"
    private val a2 = "Terkumpulnya data dan bahan bimbingan contoh"
    private val a3 = "Terlaksananya bimbingan atau penyuluhan contoh pada kelompok binaan"

    private fun rhk(no: String, s: String, target: String, k: String = "", l: String = "", w: String = "", url: List<String> = List(3) { drive + "contohAbc?hl=ID" }, aksi: Boolean = true) =
        SkpRhk(no, "Utama", s, if (aksi) "Menyusun contoh" else "", true, listOf(target).filter { aksi }, listOf("Kuantitas" to k, "Kualitas" to l, "Waktu" to w).mapIndexed { i, (n, r) ->
            SkpAspek(n, listOf("49", "100%", "12 Bulan")[i], if (url[i].isBlank()) emptyList() else listOf(SkpBukti("Rencana Kerja contoh", url[i])), r, if (r.isBlank()) "" else Skp.SUMBER) })
    private val kosong = List(3) { "" }

    private fun contoh() = SkpTahun(t("2026-01-01"), t("2026-12-31"), listOf(
        SkpPeriode(t("2026-01-01"), t("2026-03-31"), t("2026-12-30"), "Baik", listOf(rhk("1", a1, "12", "12 berkas", "100%", "3 bulan"), rhk("2", a2, "1", "1 berkas", "100%", "3 bulan"), rhk("3", a3, "6", "6 berkas", "100%", "3 bulan"))),
        SkpPeriode(t("2026-04-01"), t("2026-06-30"), t("2026-12-30"), "Baik", listOf(rhk("1", a1, "12", "9 berkas", "100%", "3 bulan"), rhk("2", a2, "1", "1 berkas", "100%", "3 bulan"), rhk("3", a3, "6", "6 berkas", "100%", "3 bulan"))),
        SkpPeriode(t("2026-07-01"), t("2026-09-30"), t("2026-12-30"), "", listOf(rhk("1", a1, "12", url = kosong), rhk("2", a2, "1", "1 berkas", "", "", url = listOf(drive + "contohAbc", "", "")), rhk("3", a3, "6", "6 berkas", "100%", "3 bulan", url = listOf(drive + "contohAbc", drive + "contohAbc", drive + "folderLain"))))
    ), java.time.ZonedDateTime.of(2026, 12, 25, 8, 47, 0, 0, java.time.ZoneId.systemDefault()).toInstant().toEpochMilli())

    // ---------- Penilaian kelengkapan ----------

    @Test fun periodeBelumDibuat() {
        assertEquals(listOf(t("2026-10-01") to t("2026-12-31")), Skp.belumDibuat(contoh(), hari))
        assertEquals("belum mulai, belum ditagih", emptyList<Any>(), Skp.belumDibuat(contoh(), t("2026-09-30")))
        val bulanan = contoh().copy(periode = (1..11).map { SkpPeriode(LocalDate.of(2026, it, 1), LocalDate.of(2026, it, 1).plusMonths(1).minusDays(1), null, "", null) })
        assertEquals(listOf("Desember"), Skp.belumDibuat(bulanan, hari).map { Skp.namaPeriode(it.first, it.second) })
        val mutasi = contoh().copy(awal = t("2026-07-01"), periode = emptyList())
        assertEquals(listOf("Triwulan 3", "Triwulan 4"), Skp.belumDibuat(mutasi, hari).map { Skp.namaPeriode(it.first, it.second) })
    }

    @Test fun kekuranganTiapRhk() {
        val c = contoh()
        assertTrue(Skp.periksa(c.periode[0]).all { it.kurang.isEmpty() && it.periksa.isEmpty() })
        assertEquals(listOf("Realisasi 9 berkas, target 12"), Skp.periksa(c.periode[1])[0].kurang)
        val q = Skp.periksa(c.periode[2], c.periode)
        assertEquals(listOf("Bukti dukung dan realisasi belum diisi"), q[0].kurang)
        assertEquals(listOf("Bukti dukung Kualitas dan Waktu belum ada", "Realisasi Kualitas dan Waktu masih kosong"), q[1].kurang)
        assertEquals(listOf("Tautan antaraspek tidak sama"), q[2].periksa)
        assertTrue("folder per periode: tautan lama diingatkan", Skp.periksa(c.periode[1], c.periode, folderTetap = false).all { "Tautannya masih milik periode sebelumnya" in it.periksa })
        assertEquals(true, Skp.tebakFolderTetap(c))
    }

    @Test fun tautanDibandingkanKodenya() {
        assertEquals(Skp.kodeTautan(drive + "1pMcontoh_OoD?hl=ID"), Skp.kodeTautan("https://drive.google.com/drive/u/0/folders/1pMcontoh_OoD?usp=sharing"))
        assertNotEquals(Skp.kodeTautan(drive + "1pMcontohA"), Skp.kodeTautan(drive + "1pMcontohB"))
        assertTrue(Skp.tautanWajar(drive + "abc?hl=ID")); assertFalse(Skp.tautanWajar("drive.google")); assertFalse(Skp.tautanWajar("https://drive google.com"))
    }

    @Test fun langkahTanpaMengarangKuantitas() {
        val c = contoh(); val p = c.periode[2]; val r = p.rhk!![0]
        val a = Skp.isianAwal(c, p, r, true)
        assertEquals("", a.realisasi["Kuantitas"]); assertEquals("100%", a.realisasi["Kualitas"]); assertTrue(a.tautanLama)
        assertEquals("", Skp.isianAwal(c, p, r, false).url)
        assertEquals("12 berkas", Skp.usulKuantitas(c, r))
        assertEquals(5, Skp.langkah(r, a, a).size)
        assertEquals(6, Skp.langkah(r, a, a.copy(realisasi = a.realisasi + ("Kuantitas" to "11 berkas"))).size)
        val penuh = c.periode[0].rhk!![0]; val b = Skp.isianAwal(c, c.periode[0], penuh, true)
        assertEquals("yang sudah ada tidak diisi ulang", 0, Skp.langkah(penuh, b, b).size)
        val beda = p.rhk!![2]; val d = Skp.isianAwal(c, p, beda, true)
        assertEquals(listOf("Waktu"), Skp.berbeda(beda, d.url)); assertEquals(0, Skp.langkah(beda, d, d).size)
        assertTrue(Skp.langkah(beda, d, d.copy(ganti = setOf("Waktu"))).single().ganti)
    }

    @Test fun simpananBolakBalik() {
        val s = SkpSemua(listOf(contoh()), "Pemberitahuan contoh", listOf(t("2025-01-01") to t("2025-12-31")))
        assertEquals(s, Skp.dariJson(Skp.keJson(s))); assertEquals(SkpSemua(), Skp.dariJson("rusak"))
        val r = contoh().periode[2].copy(batas = null, rhk = contoh().periode[0].rhk)
        val g = s.gabung(contoh().copy(periode = listOf(r), dibaca = 0L), "x")
        assertEquals(3, g.tahun[0].periode.size); assertEquals(t("2026-12-30"), g.tahun[0].periode[2].batas); assertEquals(contoh().dibaca, g.tahun[0].dibaca)
    }

    /** skp.js tidak boleh punya jalan untuk menekan tombol yang menyimpan, menghapus, atau mengirim. */
    @Test fun skripTidakMenyimpanSendiri() {
        val js = RuntimeEnvironment.getApplication().assets.open("skp/skp.js").bufferedReader().readText()
        val izin = Regex("IZIN = /(.+?)/i;").find(js)!!.groupValues[1]
        listOf("ok", "simpan", "hapus", "kirim ke siasn", "ajukan keberatan", "hapus periode duplikat", "tambah periode penilaian", "submit").forEach { assertFalse(it, Regex(izin, RegexOption.IGNORE_CASE).containsMatchIn(it)) }
        assertEquals("hanya klik() yang menekan tombol", 1, Regex("\\.click\\(").findAll(js).count())
        assertFalse(js.contains("submit()"))
    }

    // ---------- Tampilan ----------

    private fun gambar(nama: String) {
        rule.waitForIdle()
        rule.runOnUiThread {
            val v = rule.activity.window.decorView; val bmp = Bitmap.createBitmap(v.width, v.height, Bitmap.Config.ARGB_8888); v.draw(Canvas(bmp))
            File(out, "$nama.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
    }
    private lateinit var k: SkpKendali
    private fun pasang(gelap: Boolean, data: SkpSemua = SkpSemua(listOf(contoh()), "Pemberitahuan Pemeliharaan contoh. Pemeliharaan berkala berlangsung setiap hari pukul 19.00 WIB hingga 07.00 WIB keesokan harinya. Fitur unduh hanya tersedia pukul 16.00 sampai 19.00 WIB.", listOf(t("2026-01-01") to t("2026-12-31"), t("2025-01-01") to t("2025-12-31")))) {
        k = SkpKendali(RuntimeEnvironment.getApplication(), data, false)
        rule.setContent { PenagayaTheme(darkTheme = gelap) { SkpScreen(k, gelap, hari) {} } }
    }

    private fun jelajah(n: String, gelap: Boolean) {
        pasang(gelap); gambar("skp_${n}_1_daftar")
        rule.onNodeWithText("Triwulan 4 belum dibuat").assertExists(); rule.onNodeWithText("3 perlu dilengkapi").assertDoesNotExist()
        rule.onNodeWithText("Baru tiap periode").performScrollTo(); gambar("skp_${n}_2_daftar_bawah")
        rule.onNodeWithText("Triwulan 3").performScrollTo().performClick(); gambar("skp_${n}_3_rincian")
        rule.onAllNodesWithText("Lengkapi")[0].performScrollTo().performClick(); gambar("skp_${n}_4_siapkan")
        rule.onNodeWithText("5 isian dibuka satu per satu", substring = true).assertExists()
        rule.onNodeWithText("Sesuai target, 12 berkas").performScrollTo().performClick()
        rule.onNodeWithText("6 isian dibuka satu per satu", substring = true).performScrollTo(); gambar("skp_${n}_5_siapkan_bawah")
        rule.onNodeWithText("Isi ke e-Kinerja").performScrollTo().performClick(); rule.waitForIdle()
        assertFalse(k.lembar); assertTrue(k.portal); assertEquals(6, k.tampilan!!.jumlah)
    }
    @Test fun terang() = jelajah("terang", false)
    @Test fun gelap() = jelajah("gelap", true)
    @Test @Config(fontScale = 1.6f) fun hurufBesar() = jelajah("huruf160", false)
    @Test @Config(qualifiers = "in-rID-w1280dp-h800dp-land-notnight-mdpi") fun tablet() = jelajah("tablet", false)
    @Test fun belumPernahDibaca() { pasang(false, SkpSemua()); gambar("skp_kosong"); rule.onNodeWithText("Baca SKP").performClick(); assertTrue(k.portal) }
    @Test fun rhkBedaTautan() {
        pasang(false); rule.onNodeWithText("Triwulan 3").performClick(); rule.onAllNodesWithText("Terlaksananya", substring = true)[0].performScrollTo().performClick()
        rule.onNodeWithText("Tidak ada yang perlu diisi").assertExists(); rule.onNodeWithText("Ganti").performScrollTo().performClick(); gambar("skp_beda_tautan")
        rule.onNodeWithText("1 isian dibuka", substring = true).assertExists()
    }

    @Test fun bilahPenuntun() {
        val l = SkpLangkah("1", a1, "Kuantitas", "bukti", "Rencana Kerja contoh pada kelompok sasaran", drive + "contohAbc")
        val isi = SkpTugas.Isi(hari, hari, hari, hari, listOf(l))
        rule.setContent { PenagayaTheme(darkTheme = false) { Column(Modifier.fillMaxSize().background(Color(0xFFE4EBF0)), verticalArrangement = Arrangement.spacedBy(0.dp)) {
            @androidx.compose.runtime.Composable fun b(s: SkpMesin.Tahap, p: String, i: Int = 0, m: Boolean = false, tugas: SkpTugas = isi, n: Int = 0) = SkpBilah(SkpTampilan(s, p, i, 6, l, m, n), tugas, {}, {}, {}, {}, {})
            b(SkpMesin.Tahap.MASUK, "Masuk dulu dengan akun Anda", tugas = SkpTugas.Baca()); b(SkpMesin.Tahap.JALAN, "Membaca Triwulan 2", tugas = SkpTugas.Baca())
            b(SkpMesin.Tahap.SIAP, ""); b(SkpMesin.Tahap.TERISI, "", 1); b(SkpMesin.Tahap.SIAP, "Belum tersimpan di e-Kinerja", 2, true)
            b(SkpMesin.Tahap.SELESAI, "", 6, n = 6)
        } } }
        gambar("skp_bilah")
    }
}

package com.penagaya.util

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.*
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.penagaya.PenagayaApplication
import com.penagaya.ui.*
import com.penagaya.ui.theme.PenagayaTheme
import java.io.File
import java.time.LocalDate
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Data contoh, bukan data pegawai siapa pun. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = PenagayaApplication::class, qualifiers = "in-rID-w360dp-h780dp-notnight-xhdpi")
class SkpTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    private val out = File("build/screenshots").apply { mkdirs() }
    private val hari = LocalDate.parse("2026-12-25")
    /** Uji tidak pernah membaca Drive sungguhan. */
    init { IsiDrive.ambil = { throw java.io.IOException("uji") } }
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
        assertEquals(listOf("Bukti Dukung dan Realisasi belum diisi"), q[0].kurang)
        assertEquals(listOf("Bukti Dukung Kualitas dan Waktu belum ada", "Realisasi Kualitas dan Waktu masih kosong"), q[1].kurang)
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
        assertEquals("12 berkas", Skp.usulKuantitas(c, p, r))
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
        listOf("ok", "simpan", "hapus", "kirim ke siasn", "ajukan keberatan", "hapus periode duplikat", "ajukan skp", "ajukan", "muat ulang", "close", "submit").forEach { assertFalse(it, Regex(izin, RegexOption.IGNORE_CASE).containsMatchIn(it)) }
        assertEquals("hanya klik() dan tekanOk() yang menekan tombol; pilihOpsi() hanya memilih di daftar RHK atasan", 3, Regex("\\.click\\(").findAll(js).count())
        assertTrue("bukan tombol", js.lines().first { "function pilihOpsi" in it }.let { "'role') !== 'option' || e.closest('button,a')" in it })
        val ok = js.substring(js.indexOf("tekanOk: function"), js.indexOf("sorot: function (no")); assertTrue("isinya dicocokkan dulu", ok.indexOf("isian berubah") in 1 until ok.indexOf(".click(")); assertFalse("periode tetap ditekan pengguna", "'periode'" in ok); assertFalse("SKP baru tetap ditekan pengguna", "'skp'" in ok); assertFalse("RHK baru tetap ditekan pengguna", "'rhk'" in ok)
        assertFalse(js.contains("submit()"))
    }

    /** Tombol dialog portal selalu satu baris, juga di layar sempit dan huruf besar. */
    private fun dialogMasuk(n: String) {
        rule.setContent { PenagayaTheme(darkTheme = false) { com.penagaya.ui.PortalMasukUlangDialog("ASN Digital", true, false, {}, {}) } }; rule.waitForIdle()
        val tinggi = listOf("Batal", "Masuk ulang").map { rule.onNodeWithText(it, useUnmergedTree = true).fetchSemanticsNode().size.height }
        assertTrue("satu baris: $tinggi", kotlin.math.abs(tinggi[0] - tinggi[1]) <= tinggi[0] / 3); gambar("skp_dialog_masuk_$n")
    }
    @Test @Config(qualifiers = "w360dp-h800dp-xxhdpi") fun dialogMasukBiasa() = dialogMasuk("360")
    @Test @Config(qualifiers = "w320dp-h640dp-xhdpi", fontScale = 1.6f) fun dialogMasukSempit() = dialogMasuk("320_huruf160")

    /** Dibersihkan lalu halamannya dibuka, tepat sekali, juga bila perangkat tidak memberi kabar selesai. */
    @Test fun sesiDibersihkanSampaiTuntas() {
        val cm = android.webkit.CookieManager.getInstance(); cm.setCookie("https://kinerja.bkn.go.id/", "SID=lama; Path=/"); var kali = 0
        SesiPortal.bersihkan("bkn.go.id", SesiPortal.BKN) { kali++ }
        org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idleFor(java.time.Duration.ofSeconds(5)); assertEquals(1, kali)
        assertTrue(SesiPortal.BKN.all { java.net.URI(it).host.endsWith(".bkn.go.id") })
    }

    /** e-PA: cache dibersihkan dulu, baru halamannya dimuat; sesi portal lain tidak tersentuh saat e-PA ditutup. */
    @Test fun ePaDibukaSegar() {
        val v = android.webkit.WebView(RuntimeEnvironment.getApplication()); val s = org.robolectric.Shadows.shadowOf(v)
        SesiPortal.bukaSegar(v, "https://simpenais.kemenag.go.id/epa"); assertTrue(s.wasClearCacheCalled()); assertNull("belum dimuat", s.lastLoadedUrl)
        org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idleFor(java.time.Duration.ofSeconds(1)); assertEquals("https://simpenais.kemenag.go.id/epa", s.lastLoadedUrl)
        val cm = android.webkit.CookieManager.getInstance(); cm.setCookie("https://pusaka-v3.kemenag.go.id/", "SID=pusaka; Path=/")
        SesiPortal.hapus("simpenais.kemenag.go.id", listOf("https://simpenais.kemenag.go.id/")); assertTrue("pusaka" in cm.getCookie("https://pusaka-v3.kemenag.go.id/").orEmpty())
    }

    /** Pemantau halaman hanya menghitung: tidak membaca, mencatat, atau mengirim apa pun. */
    @Test fun pemantauHanyaMenghitung() {
        val js = RuntimeEnvironment.getApplication().assets.open("skp/pantau.js").bufferedReader().readText()
        listOf("response", "localStorage", "cookie", "console", ".url", ".click(", "arguments[").forEach { assertFalse(it, it in js) }
        assertTrue(PantauHalaman.ASAL.all { it.endsWith("bkn.go.id") })
    }

    @Test fun setahunDanPekerjaan() {
        val c = contoh()
        assertEquals(listOf(SkpStatus.LENGKAP, SkpStatus.KURANG, SkpStatus.KURANG, SkpStatus.BELUM_ADA, SkpStatus.NANTI), Skp.setahun(c, hari).map { it.status })
        assertEquals("yang sudah dinilai paling belakang", listOf("Triwulan 3", "Triwulan 4", "Triwulan 2"), Skp.pekerjaan(c, hari).map { it.nama })
        assertEquals(listOf("TW 1", "TW 2", "TW 3", "TW 4", "Tahunan"), Skp.setahun(c, hari).map { Skp.namaPendek(it.awal, it.akhir) })
        assertEquals(SkpStatus.NANTI, Skp.setahun(c, t("2026-09-30"))[3].status)
        val bulanan = c.copy(periode = listOf(SkpPeriode(t("2026-01-01"), t("2026-01-31"), null, "", null)))
        assertEquals(13, Skp.setahun(bulanan, hari).size); assertEquals(SkpStatus.BELUM_TERBACA, Skp.setahun(bulanan, hari)[0].status)
    }

    @Test fun capaianSetahun() {
        // Yang dihitung realisasinya, bukan targetnya; periode tahunan tidak ikut dijumlahkan
        val c = Skp.capaian(contoh()); assertEquals(listOf("1", "2", "3"), c.map { it.rhk.no }); assertTrue(c.all { it.sudah < it.setahun })
        val penuh = tercapai(); assertTrue(Skp.capaian(penuh).all { it.sisa <= 0 }); assertEquals(Skp.capaian(penuh).map { it.sudah }, Skp.capaian(penuh.copy(periode = penuh.periode + SkpPeriode(t("2026-01-01"), t("2026-12-31"), null, "", penuh.periode[0].rhk))).map { it.sudah })
    }
    /** Semua triwulan lengkap, dan target setahun tiap RHK sama dengan jumlah realisasinya. */
    private fun tercapai() = lengkap().let { c -> val jumlah = Skp.capaian(c).associate { it.rhk.kunci to Skp.rapi(it.sudah) }
        c.copy(periode = c.periode.map { p -> p.copy(rhk = p.rhk!!.map { r -> r.copy(aspek = r.aspek.map { if (it.aspek == "Kuantitas") it.copy(target = jumlah[r.kunci]!!) else it }) }) }) }
    private fun kepala(n: String, gelap: Boolean) {
        val p = tercapai(); val th = SkpPeriode(t("2026-01-01"), t("2026-12-31"), t("2027-01-15"), "Baik", p.periode[0].rhk!!.map { r -> r.copy(aspek = r.aspek.map { if (it.aspek == "Kuantitas") it.copy(realisasi = it.target) else it }) })
        pasang(gelap, SkpSemua(listOf(p))); rule.onNodeWithText("Tinggal Tahunan (Final)").assertExists(); rule.onNodeWithText("4 dari 5 periode sudah lengkap").assertExists(); rule.onNodeWithText("Semua target tercapai").assertExists(); gambar("skp_kepala_${n}_1_tinggal_final")
        rule.runOnUiThread { ganti(SkpSemua(listOf(p.copy(periode = p.periode + th))), hari) }; rule.waitForIdle(); rule.onNodeWithText("SKP 2026 Lengkap").assertExists(); gambar("skp_kepala_${n}_2_lengkap")
        rule.onNodeWithText("Rincian RHK").performScrollTo().performClick(); rule.waitForIdle(); assertTrue(rule.onAllNodesWithText("Tercapai").fetchSemanticsNodes().isNotEmpty()); gambar("skp_kepala_${n}_3_rincian")
        rule.runOnUiThread { ganti(SkpSemua(listOf(p.copy(periode = p.periode.take(2)))), t("2026-06-20")) }; rule.waitForIdle(); rule.onNodeWithText("Sejauh Ini Lengkap").assertExists(); rule.onNodeWithText("2 dari 5 periode sudah lengkap").assertExists(); gambar("skp_kepala_${n}_4_sejauh_ini")
    }
    @Test fun kepalaTerang() = kepala("terang", false)
    @Test fun kepalaGelap() = kepala("gelap", true)

    @Test fun targetSetahun() {
        val x = Skp.targetSetahun(contoh(), hari)!!
        assertEquals("Triwulan 4", x.untuk!!.nama); assertEquals(13.0, x.isi.first { it.rhk.no == "1" }.sisa, 0.0)
        // Keempat triwulan sudah ada: 12 + 12 + 12 + 13 = 49, tidak ada yang dilaporkan untuk rencana 1
        val tw4 = SkpPeriode(t("2026-10-01"), t("2026-12-31"), null, "", listOf(rhk("1", a1, "13"), rhk("2", a2, "46"), rhk("3", a3, "31")))
        assertNull(Skp.targetSetahun(contoh().copy(periode = contoh().periode + tw4), hari))
        val kurang = tw4.copy(rhk = listOf(rhk("1", a1, "12"), rhk("2", a2, "46"), rhk("3", a3, "31")))
        assertEquals(listOf("1" to 1.0), Skp.targetSetahun(contoh().copy(periode = contoh().periode + kurang), hari)!!.isi.map { it.rhk.no to it.sisa })
        assertNull("dua periode belum ada: belum bisa dihitung", Skp.targetSetahun(contoh().copy(periode = contoh().periode.take(2)), hari))
    }

    @Test fun yangDitungguDanCatatan() {
        val c = contoh(); val p = c.periode[2]; val r = p.rhk!![0]; val i = Skp.isianAwal(c, p, r, true)
        assertEquals(listOf("jumlah"), Skp.menunggu(p, r, i)); assertEquals(listOf("tautan Bukti Dukung", "jumlah"), Skp.menunggu(p, r, Skp.isianAwal(c, p, r, false)))
        assertEquals("13 berkas", Skp.ubahAngka("12 berkas", 1)); assertEquals("0 berkas", Skp.ubahAngka("0 berkas", -1)); assertEquals("sesuai", Skp.ubahAngka("sesuai", 1))
        assertEquals("3 bulan", Skp.usul(c, p, r, r.aspek[2]))
        val catatan = p.copy(rhk = listOf(r.copy(aspek = r.aspek.map { it.copy(catatan = "Lengkapi bukti") })))
        assertEquals(listOf("Lengkapi bukti"), Skp.catatanAtasan(catatan).map { it.second })
        listOf("2026-01-10", "2026-05-05", "2026-12-25").forEach { h -> val d = Skp.contoh(t(h)).tahun[0]; assertTrue(h, Skp.pekerjaan(d, t(h)).any { it.status == SkpStatus.KURANG }) }
    }

    // ---------- Membuat periode dan periode tahunan ----------

    private fun tw4(k: String = "13 berkas") = SkpPeriode(t("2026-10-01"), t("2026-12-31"), t("2026-12-30"), "", listOf(rhk("1", a1, "13", k, "100%", "3 bulan"), rhk("2", a2, "1", "1 berkas", "100%", "3 bulan"), rhk("3", a3, "6", "6 berkas", "100%", "3 bulan")))
    private fun lengkap() = contoh().let { c -> c.copy(periode = listOf(c.periode[0], c.periode[0].copy(awal = t("2026-04-01"), akhir = t("2026-06-30")), c.periode[0].copy(awal = t("2026-07-01"), akhir = t("2026-09-30"), nilai = ""), tw4())) }

    @Test fun rencanaAksiPeriodeBaru() {
        val u = Skp.usulAksi(contoh(), t("2026-10-01"), t("2026-12-31"), hari)
        assertEquals("sisa target setahun", listOf("13", "46", "31"), u.map { it.target }); assertEquals("Menyusun contoh", u[0].aksi)
        val l = Skp.langkahBuat(t("2026-10-01"), t("2026-12-31"), u); assertEquals(listOf("periode", "aksi", "aksi", "aksi"), l.map { it.jenis })
        assertEquals(3, Skp.langkahBuat(t("2026-10-01"), t("2026-12-31"), u.map { if (it.rhk.no == "2") it.copy(aksi = "") else it }).size)
        // Periodenya sudah ada dan sebagian rencana aksinya terisi: hanya yang kosong diusulkan
        val c = contoh().let { it.copy(periode = it.periode + tw4().copy(rhk = listOf(rhk("1", a1, "13"), rhk("2", a2, "", aksi = false)))) }
        assertEquals("yang belum ada di periodenya ditawarkan, menunggu dipilih", listOf("2" to false, "3" to true), Skp.usulAksi(c, t("2026-10-01"), t("2026-12-31"), hari).map { it.rhk.no to it.lewat })
        assertTrue("tahunan tidak punya usulan rencana aksi", Skp.usulAksi(contoh(), t("2026-01-01"), t("2026-12-31"), hari).isEmpty())
    }

    @Test fun pilihanPeriodeDikenali() {
        fun cocok(a: String, z: String, s: String) = Regex(Skp.polaPeriode(t(a), t(z)), RegexOption.IGNORE_CASE).containsMatchIn(s)
        assertTrue(cocok("2026-10-01", "2026-12-31", "Triwulan 4")); assertTrue(cocok("2026-10-01", "2026-12-31", "TRIWULAN IV")); assertFalse(cocok("2026-10-01", "2026-12-31", "Triwulan 1")); assertFalse(cocok("2026-01-01", "2026-03-31", "Triwulan II"))
        assertTrue(cocok("2026-01-01", "2026-12-31", "Penilaian Akhir / Tahunan")); assertFalse(cocok("2026-01-01", "2026-12-31", "Triwulan 4")); assertTrue(cocok("2026-04-01", "2026-04-30", "April 2026"))
    }

    @Test fun periodeTahunan() {
        assertEquals("TW 4 belum ada: jangan ditagih dulu", SkpStatus.NANTI, Skp.setahun(contoh(), hari).last().status)
        assertEquals(SkpStatus.BELUM_ADA, Skp.setahun(lengkap(), hari).last().status); assertEquals(listOf("Periode Tahunan (Final)"), Skp.pekerjaan(lengkap(), hari).map { it.nama })
        assertEquals("TW 4 ada tetapi belum lengkap di awal triwulan", SkpStatus.NANTI, Skp.setahun(lengkap().let { it.copy(periode = it.periode.dropLast(1) + tw4("")) }, t("2026-10-05")).last().status)
        val th = SkpPeriode(t("2026-01-01"), t("2026-12-31"), null, "", listOf(rhk("1", a1, "", url = kosong, aksi = false), rhk("2", a2, "", url = kosong, aksi = false), rhk("3", a3, "", url = kosong, aksi = false)))
        val c = lengkap().let { it.copy(periode = it.periode + th) }; val r = th.rhk!![0]
        assertEquals("rencana aksi tidak wajib di periode tahunan", listOf("Bukti Dukung dan Realisasi belum diisi"), Skp.periksa(th)[0].kurang)
        assertEquals("49 berkas", Skp.jumlahSetahun(c, r, "Kuantitas")); assertEquals(49.0, Skp.targetPeriode(th, r)!!, 0.0)
        val i = Skp.isianAwal(c, th, r, true); assertEquals("", i.realisasi["Kuantitas"]); assertEquals("100%", i.realisasi["Kualitas"]); assertEquals("12 bulan", i.realisasi["Waktu"]); assertTrue(i.tautanLama)
        assertEquals(listOf("jumlah"), Skp.menunggu(th, r, i))
        assertNull("ada triwulan kosong: jangan dijumlahkan", Skp.jumlahSetahun(c.copy(periode = c.periode.map { if (it.awal == t("2026-10-01")) tw4("") else it }), r, "Kuantitas"))
        assertNull("baru tiga triwulan", Skp.jumlahSetahun(contoh(), contoh().periode[0].rhk!![0], "Kuantitas"))
        assertEquals("sebelum yang lain lengkap, tahunan di belakang", "Periode Tahunan (Final)", Skp.pekerjaan(c.copy(periode = c.periode.map { if (it.awal == t("2026-10-01")) tw4("9 berkas") else it }), hari).last().nama)
        assertEquals(c, Skp.dariJson(Skp.keJson(SkpSemua(listOf(c)))).tahun[0])
    }

    private fun alurBuat(n: String, gelap: Boolean) {
        pasang(gelap); rule.onNodeWithText("Tahunan (Final)").assertExists(); rule.onNodeWithText("Kurang 2").assertExists(); rule.onNodeWithText("Buat").performScrollTo().performClick(); gambar("skp_buat_${n}_1_tw4")
        rule.onAllNodesWithText("Buat Triwulan 4").assertCountEquals(2); rule.onNodeWithText("4 formulir, Anda tinggal menekan OK.").assertExists()
        rule.onAllNodesWithContentDescription("Kurangi target")[0].performScrollTo().performClick(); rule.onNodeWithText("12").assertExists()
        rule.onNodeWithText("Data/Bahan Bimbingan").performScrollTo().performClick(); rule.onNodeWithText("Lewati").performScrollTo().performClick(); rule.onNodeWithText("Dilewati", substring = true).assertExists(); rule.onNodeWithText("Ambil").assertExists(); rule.onNodeWithText("2 dari 3 RHK diambil").assertExists()
        rule.onNodeWithText("3 formulir, Anda tinggal menekan OK.").assertExists()
        // Mengosongkan tulisan bukan berarti melewati: kotaknya tetap terbuka untuk diketik ulang
        rule.onNodeWithText("RKT/RKO").performScrollTo().performClick(); rule.onNodeWithText("Ubah Tulisan").performScrollTo().performClick()
        val kotak = rule.onNodeWithContentDescription("Rencana Aksi RKT/RKO"); kotak.performScrollTo().performTextClearance(); rule.waitForIdle()
        rule.onNodeWithText("Rencana Aksi belum diisi").assertExists(); kotak.assertExists(); rule.onNodeWithText("2 formulir, Anda tinggal menekan OK.").assertExists(); rule.onNodeWithText("RKT/RKO menunggu Rencana Aksi.").assertExists(); gambar("skp_buat_${n}_2_ubah")
        kotak.performTextInput("Menyusun rencana baru"); rule.waitForIdle(); rule.onNodeWithText("3 formulir, Anda tinggal menekan OK.").assertExists()
        rule.onNode(hasText("Buat Triwulan 4") and hasClickAction()).performClick(); rule.waitForIdle()
        val m = k.mesin!!.tugas as SkpTugas.BuatPeriode; assertEquals(listOf("" to "Triwulan 4", "1" to "Menyusun rencana baru", "3" to "Menyusun contoh"), m.langkah.map { it.no to it.satu }); assertEquals("12", m.langkah[1].dua)
        rule.runOnUiThread { k.hapusData() }; assertTrue(k.drafAksi.isEmpty()); assertNull(k.buatPilih)
    }
    @Test fun buatTerang() = alurBuat("terang", false)
    @Test @Config(fontScale = 1.6f) fun buatHurufBesar() = alurBuat("huruf160", true)

    private fun alurTahunan(n: String, gelap: Boolean) {
        val th = SkpPeriode(t("2026-01-01"), t("2026-12-31"), t("2027-01-15"), "", listOf(rhk("1", a1, "", url = kosong, aksi = false), rhk("2", a2, "", url = kosong, aksi = false), rhk("3", a3, "", url = kosong, aksi = false)))
        pasang(gelap, SkpSemua(listOf(lengkap().let { it.copy(periode = it.periode + th) }))); gambar("skp_tahunan_${n}_1_utama")
        rule.onNodeWithText("Lengkapi Tahunan (Final)").assertExists(); rule.onNodeWithText("Lengkapi Sekarang").performClick(); gambar("skp_tahunan_${n}_2_periksa")
        rule.onNodeWithText("Pakai 49").performScrollTo(); rule.onNodeWithText("Pakai Jumlah Triwulan untuk 3 RHK").performScrollTo().performClick(); gambar("skp_tahunan_${n}_3_siap")
        rule.onNodeWithText("Isi 3 RHK Sekaligus").performClick(); rule.waitForIdle(); assertEquals(18, k.tampilan!!.jumlah); assertEquals("RKT/RKO", k.tampilan!!.rhk)
        assertEquals(listOf("49 berkas", "100%", "12 bulan"), (k.mesin!!.tugas as SkpTugas.Isi).langkah.filter { it.no == "1" && it.jenis == "realisasi" }.map { it.satu })
    }
    @Test fun tahunanTerang() = alurTahunan("terang", false)
    @Test fun tahunanGelap() = alurTahunan("gelap", true)
    @Test fun buatTahunan() { pasang(false, SkpSemua(listOf(lengkap()))); rule.onNodeWithText("Buat Sekarang").performClick(); gambar("skp_tahunan_buat"); rule.onNodeWithText("1 formulir, Anda tinggal menekan OK.").assertExists() }

    // ---------- Sebutan RHK dan periode yang baru dibuat ----------

    private fun sebut(vararg s: String) = s.mapIndexed { i, x -> rhk("${i + 1}", x, "1") }.let { l -> Skp.sebutan(l).let { m -> l.map { m[it.kunci] } } }

    @Test fun sebutanRhkMudahDikenali() {
        assertEquals(listOf("RKT/RKO", "Data/Bahan Bimbingan", "Bimluh Contoh"), sebut(a1, a2, a3))
        assertEquals(listOf("Materi Bimbingan", "Konsultasi Perorangan", "Laporan Bimbingan", "RKO", "Penyuluhan Kelompok Binaan"),
            sebut("Penyusunan materi bimbingan", "Terlaksananya konsultasi perorangan", "Tersusunnya laporan pelaksanaan bimbingan", "Tersusunnya Rencana Kerja Operasional (RKO)", "Penyuluhan pada kelompok binaan"))
        // Susunan yang biasa pada SKP penyuluh: semuanya muat satu baris
        assertEquals(listOf("RKT/RKO", "Data/Bahan/Informasi", "Bimluh Keagamaan", "Bimluh Kerukunan", "Publikasi Bimluh", "Monev Pelayanan", "Pendampingan/Mediasi"),
            sebut("Tersusunnya Rencana Kerja Tahunan dan Rencana Kerja Operasional", "Terkumpulnya data, bahan, dan informasi", "Terlaksananya bimbingan atau penyuluhan keagamaan dan pembangunan", "Terlaksananya bimbingan atau penyuluhan kerukunan", "Terlaksananya publikasi bimbingan atau penyuluhan", "Terlaksananya monitoring dan evaluasi pelayanan", "Terlaksananya pendampingan dan mediasi"))
        assertEquals("yang bermula sama dibedakan", listOf("Bimluh Tatap Muka", "Bimluh Media Sosial"), sebut("Terlaksananya bimbingan atau penyuluhan tatap muka", "Terlaksananya bimbingan atau penyuluhan melalui media sosial"))
        assertEquals("tulisan sama persis tetap satu", 1, sebut("Materi", "Materi").toSet().size); assertEquals(listOf("Materi", "Materi A"), sebut("Materi", "Materi A"))
        assertEquals(listOf("1"), sebut("()"))
        // Nama yang dulu terpotong atau tidak menyebut pokoknya
        assertEquals(listOf("Pembentukan Kelompok Sasaran", "Kebutuhan Kerjasama", "Kerjasama Lintas Sektoral", "Pengembangan Model/Metode", "Pelayanan Konseling", "Anggota Tim Penilai"),
            sebut("Terlaksananya bimbingan pembentukan dan/ atau membentuk kelompok sasaran bimbingan atau penyuluhan keagamaan", "Terindentifikasinya kebutuhan kerjasama lintas sektoral bimbingan atau penyuluhan", "Terlaksananya kerjasama lintas sektoral bimbingan atau penyuluhan",
                "Terlaksananya pengembangan pelaksanaan tugas model/metode/program bimbingan atau Penyuluhan keagamaan", "Terlaksananya pelayanan konseling atau informasi Kategori I", "Menjadi anggota Tim Penilai/Tim Uji Kompetensi"))
    }

    @Test fun sebutanUntukJabatanLain() {
        assertEquals(listOf("Pemeriksaan Berkas", "Data BMN", "Layanan Selesai", "Surat Masuk/Keluar", "Penilaian Belajar"),
            sebut("Terlaksananya pemeriksaan berkas calon pengantin", "Tersedianya data barang milik negara", "80% layanan selesai tepat waktu", "Terkelolanya surat masuk dan surat keluar", "Terlaksananya penilaian hasil belajar peserta didik"))
    }

    /** Nomornya persis seperti di SKP walau tidak berurutan, dan warnanya tetap sama di periode lain. */
    @Test fun nomorDanWarnaRhk() {
        val c = contoh(); val l = c.periode[0].rhk!!
        fun periode(p: SkpPeriode, vararg x: Pair<Int, String>) = p.copy(rhk = x.map { (i, no) -> l[i].copy(no = no) })
        val t = c.copy(periode = listOf(periode(c.periode[0], 2 to "7", 0 to "3"), periode(c.periode[1], 0 to "3", 1 to "12", 2 to "7")))
        assertEquals(mapOf(l[2].kunci to 6, l[0].kunci to 2, l[1].kunci to 11), Skp.warna(t))
        val kembar = Skp.warna(c.copy(periode = listOf(periode(c.periode[0], 0 to "1", 1 to "1", 2 to "2")))); assertEquals("nomor kembar tetap beda warna", 3, kembar.values.toSet().size)
        assertTrue("cukup untuk SKP yang panjang", com.penagaya.ui.JUMLAH_PASTEL >= 20)
        pasang(false, SkpSemua(listOf(t))); rule.runOnUiThread { k.periodePilih = t.periode[0].awal to t.periode[0].akhir }; rule.waitForIdle()
        rule.onAllNodesWithText("sudah lengkap", substring = true).let { if (it.fetchSemanticsNodes().isNotEmpty() && rule.onAllNodesWithContentDescription("Nomor 7").fetchSemanticsNodes().isEmpty()) it[0].performClick() }; rule.waitForIdle(); listOf("Nomor 7", "Nomor 3").forEach { rule.onNodeWithContentDescription(it).assertExists() }; gambar("skp_nomor")
    }

    @Test fun namaBisaDiganti() {
        pasang(false); rule.onNodeWithText("Lengkapi Sekarang").performClick(); rule.onNodeWithText("RKT/RKO").performScrollTo().performClick(); rule.onNodeWithText("Ubah Nama").performScrollTo().performClick()
        val n = rule.onNodeWithContentDescription("Nama RHK"); n.performTextClearance(); rule.waitForIdle(); val r = contoh().periode[0].rhk!![0]; assertEquals("dikosongkan: kembali ke bawaan", "RKT/RKO", k.nama(r))
        n.performTextInput("Tugas Saya"); rule.waitForIdle(); rule.onNodeWithText("RHK Tugas Saya").assertExists(); gambar("skp_khas_1_ubah"); rule.onNodeWithText("Tutup").performScrollTo().performClick(); rule.waitForIdle()
        gambar("skp_khas_2_hasil"); assertEquals("tersimpan di perangkat", mapOf(r.kunci to SkpKhas("Tugas Saya")), SkpSimpanan.baca(RuntimeEnvironment.getApplication()).khas)
        assertTrue("dipakai juga di pengingat", "Tugas Saya" in SkpPengingat.pesan(k.data, t("2026-12-27"))!!.isi); assertEquals("tidak hilang saat dibaca ulang", k.data.khas, k.data.gabung(contoh(), "").khas); assertEquals(a1, k.data.tahun[0].periode[0].rhk!![0].rhk)
        rule.onNodeWithText("Ubah Nama").performScrollTo().performClick(); rule.onNodeWithText("Kembalikan ke Bawaan").performScrollTo().performClick(); rule.waitForIdle(); assertEquals("RKT/RKO", k.nama(r)); assertTrue(k.data.khas.isEmpty())
        rule.onNodeWithText("Tutup").performScrollTo().performClick(); rule.waitForIdle(); assertTrue(SkpSimpanan.baca(RuntimeEnvironment.getApplication()).khas.isEmpty())
    }
    /** Data dari versi uji sebelumnya masih menyimpan ikon: namanya tetap terpakai, ikonnya diabaikan. */
    @Test fun khasLamaTetapTerbaca() {
        val lama = Skp.keJson(SkpSemua(listOf(contoh()))).let { org.json.JSONObject(it).put("khas", org.json.JSONObject("""{"a":{"nama":"Tugas","ikon":"surat"},"b":{"nama":"","ikon":"data"}}""")).toString() }
        assertEquals(mapOf("a" to SkpKhas("Tugas")), Skp.dariJson(lama).khas)
    }

    /** Kartu, tombol, dan kendali tiap baris berada di garis yang sama. */
    @Test fun tepinyaLurus() {
        fun tepi(n: androidx.compose.ui.test.SemanticsNodeInteraction) = n.getUnclippedBoundsInRoot().let { it.left.value to it.right.value }
        fun semua(d: String) = rule.onAllNodesWithContentDescription(d).let { l -> List(l.fetchSemanticsNodes().size) { tepi(l[it]) } }
        pasang(false)
        rule.onNodeWithText("Buat").performScrollTo().performClick(); rule.waitForIdle()
        assertEquals("kurang", listOf(230f to 264f), semua("Kurangi target").distinct()); assertEquals("tambah", listOf(296f to 330f), semua("Tambah target").distinct()); assertEquals(3, semua("Tambah target").size)
        tepi(rule.onNode(hasText("Buat Triwulan 4") and hasClickAction())).let { (a, b) -> assertEquals("tombol utama", 16f, a, 1f); assertEquals(344f, b, 1f) }
        rule.runOnUiThread { k.buatPilih = null; k.periodePilih = t("2026-07-01") to t("2026-09-30") }; rule.waitForIdle()
        assertEquals("tombol di baris", 230f to 330f, tepi(rule.onNodeWithText("Pakai 12"))); assertEquals(230f to 330f, semua("Kurangi jumlah")[0].first to semua("Tambah jumlah")[0].second)
    }

    @Test fun periodeBaruLangsungDikenali() {
        val s = SkpSemua(listOf(contoh())); val skp = t("2026-01-01") to t("2026-12-31"); val daftar = contoh().periode.map { it.copy(rhk = null) } + SkpPeriode(t("2026-10-01"), t("2026-12-31"), t("2026-12-30"), "", null)
        val (d, baru) = s.tambahPeriode(skp, daftar); assertEquals(listOf("Triwulan 4"), baru.map { it.nama }); assertNotNull("bacaan lama tidak hilang", d.tahun[0].periode[0].rhk)
        assertTrue(Skp.pekerjaan(d.tahun[0], hari).any { it.nama == "Triwulan 4" && it.status == SkpStatus.BELUM_TERBACA }); assertTrue(d.tambahPeriode(skp, daftar).second.isEmpty())
        assertEquals("masa SKP tidak tertulis di halaman", d, s.tambahPeriode(null, daftar).first)
        assertTrue("SKP yang belum pernah dibaca tidak disentuh", s.tambahPeriode(t("2025-01-01") to t("2025-12-31"), daftar).second.isEmpty())
        pasang(false, SkpSemua(listOf(d.tahun[0].copy(periode = d.tahun[0].periode.filter { it.nama != "Triwulan 3" }.map { if (it.nama == "Triwulan 4") it else it.copy(nilai = "Baik") } + contoh().periode[0].copy(awal = t("2026-07-01"), akhir = t("2026-09-30"))))))
        rule.onNodeWithText("Periksa Triwulan 4").assertExists(); gambar("skp_baru_terlihat"); rule.onNodeWithText("Baca Sekarang").performClick(); rule.waitForIdle(); assertTrue(k.mesin!!.tugas is SkpTugas.Baca)
    }

    // ---------- Target setahun sudah terpenuhi ----------

    /** RHK dengan target setahun 1 berkas. */
    private fun sekali(k: String = "", url: List<String> = if (k.isBlank()) kosong else List(3) { drive + "contohAbc" }, target: String = "", aksi: Boolean = target.isNotBlank()) =
        rhk("4", "Terlaksananya pendampingan dan mediasi", target, k, if (k.isBlank()) "" else "100%", if (k.isBlank()) "" else "3 bulan", url, aksi).let { r -> r.copy(aspek = r.aspek.mapIndexed { i, a -> if (i == 0) a.copy(target = "1") else a }) }
    /** Selesai di triwulan 2; triwulan 1 dan 3 tidak memakainya. [tiga]: keadaan RHK itu di triwulan 3. */
    private fun sekaliSetahun(tiga: SkpRhk = sekali()) = contoh().let { c -> c.copy(periode = c.periode.zip(listOf(sekali(), sekali("1 berkas", target = "1"), tiga)) { p, r -> p.copy(rhk = p.rhk!! + r) }) }

    @Test fun targetTerpenuhiTidakDitagihLagi() {
        val c = sekaliSetahun(); fun hasil(i: Int, x: SkpTahun = c) = Skp.periksa(x.periode[i], x.periode).last()
        listOf(0, 2).forEach { assertTrue(hasil(it).cukup); assertTrue(hasil(it).kurang.isEmpty()) }; assertFalse("yang mengerjakannya tetap biasa", hasil(1).cukup)
        assertEquals("tidak menambah hitungan kurang", Skp.setahun(contoh(), hari).map { it.kurang }, Skp.setahun(c, hari).map { it.kurang }); assertEquals(listOf("1", "2"), Skp.rhkKurang(c, c.periode[2]).map { it.no })
        assertTrue("rencana aksinya terlanjur ada tetapi belum diisi", hasil(2, sekaliSetahun(sekali(target = "1"))).cukup)
        val mulai = sekaliSetahun(sekali("1 berkas", listOf(drive + "contohAbc", "", ""), "1")); assertFalse("yang sudah mulai diisi harus dilengkapi", hasil(2, mulai).cukup); assertTrue(hasil(2, mulai).kurang.isNotEmpty())
        val belum = c.copy(periode = c.periode.map { p -> p.copy(rhk = p.rhk!!.dropLast(1) + sekali()) }); assertTrue("belum pernah dikerjakan: tetap ditagih", belum.periode.indices.none { hasil(it, belum).cukup })
        assertTrue("sebelas dari 49 belum cukup", Skp.periksa(c.periode[2], c.periode)[0].kurang.isNotEmpty())
    }

    @Test fun targetTerpenuhiTidakDiusulkan() {
        val u = Skp.usulAksi(sekaliSetahun(), t("2026-10-01"), t("2026-12-31"), hari); assertEquals(listOf(false, false, false, true), u.map { it.cukup }); assertTrue(u[3].lewat)
        assertEquals("periode dan tiga RHK", 4, Skp.langkahBuat(t("2026-10-01"), t("2026-12-31"), u).size); assertEquals(listOf("13", "46", "31"), u.take(3).map { it.target })
        assertEquals(listOf("1", "2", "3"), Skp.targetSetahun(sekaliSetahun(), hari)!!.isi.map { it.rhk.no })
        // Belum dikerjakan sama sekali: masih kurang 1
        val belum = contoh().let { c -> c.copy(periode = c.periode.map { it.copy(rhk = it.rhk!! + sekali()) }) }
        assertEquals(1.0, Skp.targetSetahun(belum, hari)!!.isi.last().sisa, 0.0); assertEquals("1", Skp.usulAksi(belum, t("2026-10-01"), t("2026-12-31"), hari).last().target)
    }

    @Test fun waktuTidakMelebihiPeriodenya() {
        val a = t("2026-10-01"); val z = t("2026-12-31")
        assertEquals(listOf("3 bulan", "3 Bulan", "2 bulan", "tepat waktu", "20 hari", ""), listOf("12 bulan", "12 Bulan", "2 bulan", "tepat waktu", "20 hari", "").map { Skp.waktuWajar(it, a, z) }); assertEquals("12 bulan", Skp.waktuWajar("12 bulan", t("2026-01-01"), z))
        // Realisasi Waktu triwulan yang terlanjur tertulis 12 bulan tidak dibawa ke triwulan berikutnya, dan setahun tetap 12 bulan
        fun ubah(c: SkpTahun, w: String) = c.copy(periode = c.periode.map { p -> p.copy(rhk = p.rhk?.map { r -> r.copy(aspek = r.aspek.map { if (it.aspek == "Waktu" && it.realisasi.isNotBlank()) it.copy(realisasi = w) else it }) }) })
        val c = ubah(lengkap(), "12 bulan"); val p = c.periode.first { it.awal == a }; val r = p.rhk!![0]; val k = r.copy(aspek = r.aspek.map { it.copy(realisasi = "") })
        assertEquals("3 bulan", Skp.isianAwal(c, p, k, true).realisasi["Waktu"]); assertEquals("12 bulan", Skp.jumlahSetahun(c, r, "Waktu")); assertEquals("4 kali 2 bulan", "8 bulan", Skp.jumlahSetahun(ubah(lengkap(), "2 bulan"), r, "Waktu"))
        val th = SkpPeriode(t("2026-01-01"), z, null, "", listOf(k)); assertEquals("12 bulan", Skp.usul(c, th, k, k.aspek.first { it.aspek == "Waktu" })); assertEquals("12 bulan", Skp.isianAwal(c, th, k, true).realisasi["Waktu"])
    }
    /** Tiap triwulan boleh mengambil sebagian RHK saja, asal setahun terpenuhi semua. */
    @Test fun triwulanBolehMengambilSebagianRhk() {
        fun x(no: String, s: String, setahun: String, isi: String) = SkpRhk(no, "Utama", s, "Melaksanakan $s", true, listOf(isi.substringBefore(" ")), listOf("Kuantitas" to isi, "Kualitas" to "100%", "Waktu" to "3 bulan").mapIndexed { i, (n, v) -> SkpAspek(n, listOf(setahun, "100%", "12 Bulan")[i], listOf(SkpBukti("Contoh", "https://drive.google.com/drive/folders/contohFolder")), v, "Bukti Dukung") })
        fun q(a: String, z: String, vararg l: SkpRhk) = SkpPeriode(t(a), t(z), null, "", l.toList())
        val tetap = x("1", "Bimbingan contoh", "40", "10 kegiatan"); val dua = "Bimbingan perkawinan contoh"; val akhir = "Kerja sama contoh"
        val tiga = listOf(q("2026-01-01", "2026-03-31", tetap, x("2", dua, "2", "1 kegiatan")), q("2026-04-01", "2026-06-30", tetap), q("2026-07-01", "2026-09-30", tetap))
        val th = SkpTahun(t("2026-01-01"), t("2026-12-31"), tiga, 0L); val h = t("2026-12-29"); val r2 = tiga[0].rhk!![1]
        // Triwulan 4 belum dibuat: yang hanya ada di Triwulan 1 tetap ditawarkan, dengan sisa setahunnya
        assertEquals(listOf("Bimbingan contoh" to "10", dua to "1"), Skp.usulAksi(th, t("2026-10-01"), t("2026-12-31"), h).map { it.rhk.rhk to it.target })
        assertEquals(listOf(10.0, 1.0), Skp.targetSetahun(th, h)!!.isi.map { it.sisa })
        val penuh = th.copy(periode = tiga + q("2026-10-01", "2026-12-31", tetap, x("2", dua, "2", "1 kegiatan"), x("3", akhir, "1", "1 kegiatan")))
        assertEquals("2 kegiatan", Skp.jumlahSetahun(penuh, r2, "Kuantitas")); assertEquals("6 bulan", Skp.jumlahSetahun(penuh, r2, "Waktu")); assertEquals("40 kegiatan", Skp.jumlahSetahun(penuh, tetap, "Kuantitas"))
        assertEquals("hanya di triwulan terakhir", "1 kegiatan", Skp.jumlahSetahun(penuh, penuh.periode[3].rhk!![2], "Kuantitas")); assertNull(Skp.targetSetahun(penuh, h)); assertTrue(Skp.setahun(penuh, h).filter { !it.tahunan }.all { it.status == SkpStatus.LENGKAP })
        // Yang belum dibaca tetap tidak ditebak, dan yang kurang tetap diberitahukan
        assertNull(Skp.jumlahSetahun(penuh.copy(periode = penuh.periode.mapIndexed { i, p -> if (i == 1) p.copy(rhk = null) else p }), r2, "Kuantitas"))
        val kurang = th.copy(periode = tiga + q("2026-10-01", "2026-12-31", tetap)); assertEquals(listOf(dua to 1.0), Skp.targetSetahun(kurang, h)!!.isi.map { it.rhk.rhk to it.sisa }); assertEquals(1.0, Skp.capaian(kurang)[1].sisa, 0.0)
        assertNull("tidak ada di mana pun", Skp.jumlahSetahun(kurang, x("9", "RHK lain contoh", "1", "1 kegiatan"), "Kuantitas"))
    }
    // ---------- Semua RHK di Detil SKP ----------

    private val rhkLain = listOf("Terpetakannya isu aktual contoh", "Terlaksananya kerja sama lintas sektor contoh", "Terlaksananya forum ilmiah contoh")
    private fun asli(no: Int, s: String, n: String, bagian: String = "Utama") = SkpRhk("$no", bagian, s, "", false, emptyList(), listOf(SkpAspek("Kuantitas", n, emptyList(), "", ""), SkpAspek("Kualitas", "100%", emptyList(), "", ""), SkpAspek("Waktu", "12 Bulan", emptyList(), "", "")))
    /** Detil SKP bernomor lain dari triwulannya: e-Kinerja menomori ulang yang diambil. */
    private val susunan = listOf(asli(1, a1, "49"), asli(2, rhkLain[0], "1"), asli(3, a2, "4"), asli(4, a3, "24"), asli(5, rhkLain[1], "2"), asli(6, rhkLain[2], "8", "Tambahan"))
    private fun denganSusunan(c: SkpTahun = contoh()) = c.copy(susunan = susunan)

    @Test fun semuaRhkDitawarkan() {
        val c = denganSusunan(); assertEquals("tersimpan", c, Skp.dariJson(Skp.keJson(SkpSemua(listOf(c)))).tahun[0]); assertEquals(susunan.map { it.kunci }, Skp.rhkSetahun(c).map { it.kunci })
        assertEquals(listOf("2", "5", "6"), Skp.belumDiambil(c).map { it.no }); assertTrue("triwulan terakhir belum ada: belum perlu diingatkan", Skp.terlewat(c, hari).isEmpty())
        assertTrue("belum pernah membaca Detil SKP", Skp.belumDiambil(contoh()).isEmpty()); assertTrue(Skp.belumDiambil(c.copy(periode = c.periode.map { it.copy(rhk = null) })).isEmpty())
        // Triwulan baru: semuanya ditawarkan, urut nomor SKP, yang belum pernah diambil memakai sisa setahunnya
        val u = Skp.usulAksi(c, t("2026-10-01"), t("2026-12-31"), hari); assertEquals(listOf("1", "2", "3", "4", "5", "6"), u.map { it.rhk.no }); assertTrue(u.none { it.lewat }); assertEquals(listOf("1", "2", "8"), u.filter { it.rhk.rhk in rhkLain }.map { it.target }); assertEquals(rhkLain[0], u[1].aksi)
        // Belum ada triwulan satu pun: target setahun dibagi rata
        val baru = SkpTahun(t("2026-01-01"), t("2026-12-31"), emptyList(), 1L, susunan); assertEquals(listOf("13", "1", "1", "6", "1", "2"), Skp.usulAksi(baru, t("2026-01-01"), t("2026-03-31"), t("2026-02-01")).map { it.target })
        // Triwulan yang sudah berisi: tambahannya menunggu dipilih, dan yang sudah ada tidak dobel
        val q = c.periode[2]; assertEquals(rhkLain, Skp.bisaDiambil(c, q).map { it.rhk }); val l = Skp.usulAksi(c, q.awal, q.akhir, hari); assertEquals(rhkLain, l.map { it.rhk.rhk }); assertTrue(l.all { it.lewat && !it.cukup })
        val ambil = Skp.langkahBuat(q.awal, q.akhir, l.map { if (it.rhk.no == "5") it.copy(lewat = false) else it }); assertEquals(listOf("periode", "aksi"), ambil.map { it.jenis }); assertEquals(rhkLain[1], ambil[1].rhk)
        assertTrue(Skp.bisaDiambil(c, SkpPeriode(t("2026-01-01"), t("2026-12-31"), null, "", emptyList())).isEmpty())
        // Bacaan berikutnya yang gagal membuka Detil SKP tidak menghapus yang sudah diketahui
        assertEquals(susunan, SkpSemua(listOf(c)).gabung(contoh(), "").tahun[0].susunan); assertEquals(susunan, SkpSemua(listOf(c)).gabung(SkpTahun(c.awal, c.akhir, listOf(q), 0L), "").tahun[0].susunan)
    }
    /** Jumlah dan bunyi RHK berbeda di tiap pengguna: satu saja, puluhan, berbunyi kembar, dan berakhiran seperti jenis RHK. */
    @Test fun rhkPenggunaLain() {
        val mulai = t("2026-01-01") to t("2026-12-31"); val q4 = t("2026-10-01") to t("2026-12-31")
        listOf(1, 4, 38).forEach { n ->
            val x = SkpTahun(mulai.first, mulai.second, emptyList(), 1L, (1..n).map { asli(it, "Terlaksananya asuhan keperawatan ruang contoh $it", "${it * 4}") })
            val u = Skp.usulAksi(x, q4.first, q4.second, hari); assertEquals(n, u.size); assertEquals("nama tidak kembar", n, Skp.sebutan(x).values.distinct().size); assertEquals(n, Skp.warna(x).values.distinct().size); assertEquals(n + 1, Skp.langkahBuat(q4.first, q4.second, u).size)
        }
        // Dua RHK berbunyi sama: tetap dua, di penyimpanan, usulan, langkah, dan folder
        val nilai = "Terlaksananya penilaian belajar contoh"; val bersama = "Terlaksananya latihan upacara bersama"
        val sus = Skp.dariJson(Skp.keJson(SkpSemua(listOf(SkpTahun(mulai.first, mulai.second, emptyList(), 1L, listOf(asli(1, nilai, "2"), asli(2, bersama, "4"), asli(3, nilai, "24").copy(ulang = 1))))))).tahun[0].susunan
        assertEquals(listOf(0, 0, 1), sus.map { it.ulang }); assertEquals(3, sus.map { it.kunci }.distinct().size); assertEquals(3, sus.map { FolderDrive.tanda(it) }.distinct().size)
        // Triwulan 1 hanya mengambil yang kedua: dikenali dari target setahunnya
        val p = SkpPeriode(t("2026-01-01"), t("2026-03-31"), null, "", listOf(asli(1, bersama, "4").copy(target = listOf("1"), aksi = "x", adaAksi = true), asli(2, nilai, "24").copy(target = listOf("6"), aksi = "y", adaAksi = true)))
        val g = SkpSemua().gabung(SkpTahun(mulai.first, mulai.second, listOf(p), 1L, sus), "").tahun[0]; assertEquals(listOf(0, 1), g.periode[0].rhk!!.map { it.ulang }); assertEquals(listOf("1"), Skp.belumDiambil(g).map { it.no })
        assertEquals(g, Skp.dariJson(Skp.keJson(SkpSemua(listOf(g)))).tahun[0]); assertEquals("nama dibedakan", 3, Skp.sebutan(g).values.distinct().size)
        val l = Skp.langkahBuat(q4.first, q4.second, Skp.usulAksi(g, q4.first, q4.second, hari)); assertEquals(listOf(0, 0, 0, 1), l.map { it.ulang })
        val aksi = listOf(asli(1, nilai, "2").copy(rencana = listOf(SkpAksi(nilai, "2"))), asli(3, nilai, "24").copy(ulang = 1)); assertTrue(l[1].tersimpan(aksi)); assertFalse("yang kedua belum", l[3].copy(satu = nilai).tersimpan(aksi))
        // "bersama" di ujung kalimat bukan jenis RHK; bila di Detil SKP jenisnya ikut tertulis, disamakan dengan periodenya
        assertEquals(listOf(bersama, nilai), Skp.samakan(listOf(asli(1, bersama, "4"), asli(2, "$nilai Individu", "24")), listOf(asli(1, bersama, "4"), asli(2, nilai, "24"))).map { it.rhk })
    }
    /** Detil SKP dibaca paling akhir, dan kegagalannya tidak merusak bacaan yang sudah jadi. */
    @Test fun mesinMembacaDetilSkp() {
        val c = contoh(); val rentang = listOf(t("2026-01-01") to t("2026-12-31"))
        fun hal(j: String, p: List<SkpPeriode> = emptyList(), r: List<SkpRhk>? = null, z: Pair<java.time.LocalDate, java.time.LocalDate>? = null, s: List<SkpRhk>? = null) = SkpHalaman(j, false, if (j == "DAFTAR" || j == "PENILAIAN") rentang else emptyList(), p, r, listOfNotNull(z), null, "", susunan = s)
        class Uji { val js = mutableListOf<String>(); var hasil: SkpTahun? = null; var pada = 0L; val m = SkpMesin(SkpTugas.Baca(t("2026-01-01")), hari) { x, _ -> hasil = x }
            fun jalan(h: SkpHalaman, n: Int = 12) = repeat(n) { pada += 400; val x = m.terima(h, pada); if (x is SkpPerintah.Js) { js += x.js; m.jawaban(x, "ok", pada) } }
            fun sampaiDetil(): Uji { c.periode.forEach { p -> jalan(hal("PENILAIAN", c.periode)); jalan(hal("BUKTI", r = p.rhk, z = p.awal to p.akhir)) }; assertNotEquals("masih membaca Detil SKP", SkpMesin.Tahap.SELESAI, m.tahap); assertEquals(3, hasil!!.periode.count { it.rhk != null }); assertEquals("menu()", js.last()); jalan(hal("DAFTAR")); assertEquals("bukaDetil('2026-01-01','2026-12-31')", js.last()); return this } }
        Uji().sampaiDetil().apply { jalan(hal("DETIL", s = susunan)); assertEquals(SkpMesin.Tahap.SELESAI, m.tahap); assertEquals(susunan, hasil!!.susunan); assertEquals(c.periode.map { it.rhk }, hasil!!.periode.map { it.rhk }) }
        Uji().sampaiDetil().apply { jalan(hal("DETIL", s = listOf(asli(1, "RHK milik SKP lain", "1")))); assertEquals(SkpMesin.Tahap.SELESAI, m.tahap); assertTrue("bukan SKP ini", hasil!!.susunan.isEmpty()) }
        listOf("SESI", "KELUAR", "MASUK").forEach { j -> Uji().sampaiDetil().apply { jalan(hal(j)); assertEquals(j, SkpMesin.Tahap.SELESAI, m.tahap); assertFalse(m.sesiHabis); assertEquals(3, hasil!!.periode.count { it.rhk != null }) } }
        Uji().sampaiDetil().apply { jalan(hal("DAFTAR"), 200); assertEquals("tidak pernah terbuka", SkpMesin.Tahap.SELESAI, m.tahap); assertFalse(m.sesiHabis) }
        // Tugas lain yang dimulai dari Detil SKP tetap menemukan jalannya
        val js = mutableListOf<String>(); val m = SkpMesin(SkpTugas.BuatPeriode(t("2026-01-01"), t("2026-12-31"), t("2026-10-01"), t("2026-12-31"), listOf(SkpLangkah("", "", "", "periode", "Triwulan 4", ""))), hari) { _, _ -> }
        (1..12).forEach { val x = m.terima(hal("DETIL", s = susunan), it * 400L); if (x is SkpPerintah.Js) js += x.js }; assertEquals("menu()", js.last())
    }
    private fun alurSemuaRhk(n: String, gelap: Boolean) {
        val x = denganSusunan(); pasang(gelap, SkpSemua(listOf(x))); rule.runOnUiThread { k.buatPilih = t("2026-10-01") to t("2026-12-31") }; rule.waitForIdle()
        rule.onNodeWithText("6 dari 6 RHK diambil").assertExists(); rule.onNodeWithText("7 formulir, Anda tinggal menekan OK.").assertExists(); gambar("skp_semua_${n}_1_buat")
        rule.onNodeWithText("Lewati Semua").performScrollTo().performClick(); rule.waitForIdle(); rule.onNodeWithText("0 dari 6 RHK diambil").assertExists(); rule.onNodeWithText("Ambil paling sedikit satu RHK.").assertExists(); gambar("skp_semua_${n}_2_kosong")
        rule.onNodeWithText("Ambil Semua").assertExists(); listOf(1, 3).forEach { rule.onAllNodesWithText("Ambil")[it].performScrollTo().performClick(); rule.waitForIdle() }; rule.onNodeWithText("2 dari 6 RHK diambil").assertExists(); rule.onNodeWithText("3 formulir, Anda tinggal menekan OK.").assertExists(); rule.onNodeWithText("Lewati Semua").performScrollTo(); gambar("skp_semua_${n}_3_dua")
        assertEquals("nomor asli di Detil SKP", "4", k.nomor(contoh().periode[0].rhk!![2])); assertEquals("nomor di halamannya tidak diubah", "3", x.periode[0].rhk!![2].no)
        // Semua triwulan ada, tetapi tiga RHK belum pernah diambil: diingatkan sebelum Tahunan (Final)
        val penuh = lengkap().copy(susunan = susunan); rule.runOnUiThread { k.buatPilih = null; k.drafAksi.clear(); ganti(SkpSemua(listOf(penuh)), hari) }; rule.waitForIdle()
        rule.onNodeWithText("Ambil RHK yang Terlewat").assertExists(); rule.onNodeWithText("3 RHK belum diambil").assertExists(); gambar("skp_semua_${n}_4_terlewat"); rule.onNodeWithText("Rincian RHK").performScrollTo().performClick(); rule.waitForIdle(); rule.onNodeWithText("Belum diambil, setahun 8").performScrollTo(); gambar("skp_semua_${n}_5_rincian"); kembali()
        rule.onNodeWithText("Pilih RHK").performScrollTo().performClick(); rule.waitForIdle(); assertEquals(t("2026-10-01") to t("2026-12-31"), k.buatPilih); rule.onNodeWithText("0 dari 3 RHK diambil").assertExists(); rule.onNodeWithText("Isi Rencana Aksi").assertExists(); gambar("skp_semua_${n}_6_ambil"); rule.onNodeWithText("Ambil Semua").performScrollTo().performClick(); rule.waitForIdle(); rule.onNodeWithText("Isi 3 Rencana Aksi").assertExists()
        rule.runOnUiThread { k.buatPilih = null; k.periodePilih = t("2026-10-01") to t("2026-12-31") }; rule.waitForIdle(); rule.onNodeWithText("Ambil 3 RHK Lain").performScrollTo(); gambar("skp_semua_${n}_7_periode"); rule.onNodeWithText("Ambil 3 RHK Lain").performClick(); rule.waitForIdle(); assertEquals(t("2026-10-01") to t("2026-12-31"), k.buatPilih)
        rule.runOnUiThread { k.buatPilih = null; k.periodePilih = null; k.buatPilih = t("2026-01-01") to t("2026-12-31") }; rule.waitForIdle(); rule.onNodeWithText("Belum diambil di triwulan mana pun", substring = true).assertExists(); rule.onNodeWithText("Buat Tahunan (Final)").assertExists(); gambar("skp_semua_${n}_8_tahunan")
    }
    @Test fun semuaRhkTerang() = alurSemuaRhk("terang", false)
    @Test @Config(fontScale = 1.6f) fun semuaRhkHurufBesar() = alurSemuaRhk("huruf160", true)
    @Test fun jumlahSetahunMelewatiYangTidakPerluDiisi() {
        val c = lengkap().let { c -> c.copy(periode = c.periode.mapIndexed { i, p -> p.copy(rhk = p.rhk!! + if (i == 1) sekali("1 berkas", target = "1") else sekali()) }) }
        assertEquals("1 berkas", Skp.jumlahSetahun(c, sekali(), "Kuantitas")); assertEquals("sekali jadi, bukan 12 bulan", "3 bulan", Skp.jumlahSetahun(c, sekali(), "Waktu")); assertTrue(Skp.setahun(c, hari).filter { !it.tahunan }.all { it.status == SkpStatus.LENGKAP })
        assertFalse("periode tahunan tetap diisi", Skp.cukup(c.periode, SkpPeriode(t("2026-01-01"), t("2026-12-31"), null, "", null), sekali()))
    }

    @Test fun terpenuhiDipisahkan() {
        pasang(false, SkpSemua(listOf(sekaliSetahun().let { c -> c.copy(periode = c.periode.map { if (it.nama == "Triwulan 2") it.copy(rhk = it.rhk!!.map { r -> if (r.no == "1") rhk("1", a1, "12", "12 berkas", "100%", "3 bulan") else r }) else it }) })))
        rule.onNodeWithText("Lengkapi Sekarang").performClick(); rule.onAllNodesWithText("Pendampingan/Mediasi").assertCountEquals(0)
        rule.onNodeWithText("1 RHK sudah memenuhi target setahun").performScrollTo().performClick(); rule.onNodeWithText("Pendampingan/Mediasi").performScrollTo().assertExists(); gambar("skp_cukup_1_isi")
        rule.runOnUiThread { k.periodePilih = null; k.buatPilih = t("2026-10-01") to t("2026-12-31") }; rule.waitForIdle()
        rule.onNodeWithText("4 formulir, Anda tinggal menekan OK.").assertExists(); rule.onNodeWithText("1 RHK sudah memenuhi target setahun").performScrollTo().performClick(); rule.onNodeWithText("Pendampingan/Mediasi").performScrollTo().performClick(); rule.onNodeWithText(sekali().rhk).assertExists(); gambar("skp_cukup_2_buat")
        rule.onNodeWithText("Ambil").performScrollTo().performClick(); rule.onNodeWithText("5 formulir, Anda tinggal menekan OK.").assertExists()
    }

    // ---------- OK Otomatis ----------

    private fun hal(form: String?, realisasi: String = "") = SkpHalaman("BUKTI", false, emptyList(), emptyList(), listOf(rhk("1", a1, "12", realisasi, "100%", "3 bulan")), listOf(t("2026-07-01") to t("2026-09-30")), form, "")
    private inner class Uji(otomatis: Boolean) {
        val m = SkpMesin(SkpTugas.Isi(t("2026-01-01"), t("2026-12-31"), t("2026-07-01"), t("2026-09-30"), listOf(SkpLangkah("1", a1, "Kuantitas", "realisasi", "12 berkas", Skp.SUMBER))), hari, otomatis) { _, _ -> }
        var pada = 0L; val js = mutableListOf<String>()
        fun jalan(h: SkpHalaman, lama: Long, jawab: (String) -> String = { "ok" }) { val z = pada + lama; while (pada < z) { pada += 400; val p = m.terima(h, pada); if (p is SkpPerintah.Js) { js += p.js.substringBefore("("); m.jawaban(p, jawab(p.js), pada) } } }
        fun terisi() { jalan(hal(null), 3_000); jalan(hal("realisasi"), 1_200); assertEquals(SkpMesin.Tahap.TERISI, m.tahap) }
    }

    @Test fun okOtomatisHanyaBilaDinyalakan() {
        Uji(false).apply { terisi(); jalan(hal("realisasi"), 30_000); assertFalse("tekanOk" in js); assertFalse(m.akanMenekan); assertEquals(SkpMesin.Tahap.TERISI, m.tahap) }
        Uji(true).apply { terisi(); assertTrue(m.akanMenekan); jalan(hal("realisasi"), 3_000); assertEquals(1, js.count { it == "tekanOk" }); jalan(hal(null, "12 berkas"), 2_000); assertEquals(SkpMesin.Tahap.SELESAI, m.tahap); assertEquals(setOf(0), m.tersimpan) }
    }
    @Test fun okOtomatisMenyerahkanBilaRagu() {
        Uji(true).apply { terisi(); jalan(hal("realisasi"), 9_000) { if (it.startsWith("tekanOk")) "isian berubah" else "ok" }; assertFalse(m.akanMenekan); assertTrue("sendiri" in m.pesan); assertEquals(1, js.count { it == "tekanOk" }) }
        Uji(true).apply { terisi(); jalan(hal("realisasi"), 40_000); assertEquals("tidak menekan dua kali", 1, js.count { it == "tekanOk" }); assertFalse("formulir tidak tertutup: serahkan", m.akanMenekan) }
        Uji(true).apply { terisi(); m.jeda(); jalan(hal("realisasi"), 9_000); assertFalse("dijeda sebelum ditekan", "tekanOk" in js) }
        Uji(true).apply { terisi(); jalan(hal("realisasi"), 3_000); jalan(hal(null, "99 berkas"), 12_000); assertTrue("yang tersimpan lain: berhenti", m.tersimpan.isEmpty()); assertTrue(m.jeda); assertEquals(SkpMesin.Tahap.SIAP, m.tahap) }
    }
    private fun ujiTombol(rhk: List<String>, tutup: Set<String>, muncul: Long = Long.MAX_VALUE): SkpMesin {
        val isi = rhk.mapIndexed { i, x -> rhk("${i + 1}", x, "1") }; val siap = mutableSetOf<String>(); var form: String? = null; var pada = 0L
        val m = SkpMesin(SkpTugas.Isi(t("2026-01-01"), t("2026-12-31"), t("2026-07-01"), t("2026-09-30"), rhk.mapIndexed { i, x -> SkpLangkah("${i + 1}", x, "Kuantitas", "realisasi", "1 berkas", Skp.SUMBER) }), hari, true) { _, _ -> }
        while (pada < 120_000 && m.tahap !in setOf(SkpMesin.Tahap.SELESAI, SkpMesin.Tahap.GAGAL)) {
            pada += 400; val h = SkpHalaman("BUKTI", false, emptyList(), emptyList(), isi.map { r -> if (r.rhk in siap) r.copy(aspek = r.aspek.mapIndexed { i, a -> if (i == 0) a.copy(realisasi = "1 berkas", sumber = Skp.SUMBER) else a }) else r }, listOf(t("2026-07-01") to t("2026-09-30")), form, "")
            val p = m.terima(h, pada) as? SkpPerintah.Js ?: continue; val x = m.kini!!.rhk
            m.jawaban(p, if (p.js.startsWith("bukaForm(")) { if (x in tutup && pada < muncul) "tanpa tombol" else { form = "realisasi"; "ok" } } else { if (p.js.startsWith("tekanOk(")) { siap += x; form = null }; "ok" }, pada)
        }
        return m
    }
    @Test fun tanpaTombolDilewati() {
        val l = listOf(a1, a2, a3, "Terlaksananya layanan informasi")
        ujiTombol(l, setOf(a1)).let { m -> assertEquals(SkpMesin.Tahap.SELESAI, m.tahap); assertEquals(setOf(0), m.tanpaTombol); assertEquals("yang lain tetap terisi", setOf(1, 2, 3), m.tersimpan) }
        ujiTombol(l, setOf(a1), 5_000).let { m -> assertTrue("tombolnya menyusul", m.tanpaTombol.isEmpty()); assertEquals(4, m.tersimpan.size) }
        ujiTombol(l, l.toSet()).let { m -> assertEquals("periodenya yang belum bisa diisi", SkpMesin.Tahap.GAGAL, m.tahap); assertTrue("tidak menampilkan tombol" in m.pesan); assertEquals(0, m.indeks); assertTrue(m.tersimpan.isEmpty()); m.cobaLagi(); assertEquals(SkpMesin.Tahap.JALAN, m.tahap) }
    }
    @Test fun tanpaTombolTerlihatDiDaftar() {
        pasang(false); rule.runOnUiThread { k.tanpaTombol = setOf(Triple(t("2026-07-01"), t("2026-09-30"), contoh().periode[2].rhk!![0].kunci)) }; rule.onNodeWithText("Lengkapi Sekarang").performClick()
        rule.onNodeWithText("Tombol isiannya tidak ada di e-Kinerja").assertExists(); gambar("skp_tanpa_tombol")
        rule.onAllNodesWithText("Pakai 12").assertCountEquals(0); rule.onNodeWithText("Coba Lagi").performClick(); rule.waitForIdle(); rule.onNodeWithText("Pakai 12").performClick(); rule.waitForIdle(); rule.onNodeWithText("Isi 2 RHK Sekaligus").assertExists()
        // Yang tidak punya tombol tidak ikut dihitung
        val kunci = contoh().periode[2].rhk!!.map { Triple(t("2026-07-01"), t("2026-09-30"), it.kunci) }
        rule.runOnUiThread { k.tanpaTombol = setOf(kunci[1]) }; rule.waitForIdle(); rule.onNodeWithText("Isi 1 RHK").assertExists(); rule.onNodeWithText("1 RHK tanpa tombol tidak diikutkan.", substring = true).assertExists()
        rule.runOnUiThread { k.tanpaTombol = setOf(kunci[0], kunci[1]) }; rule.waitForIdle(); rule.onNodeWithText("Belum Ada yang Siap").assertExists(); rule.onAllNodesWithText("Jumlah Berkas").assertCountEquals(0)
        // Pengisian berikutnya hanya memperbarui RHK yang ikut diisi; pembacaan ulang menghapus semuanya
        val l = listOf(SkpLangkah("1", a1, "Kuantitas", "realisasi", "12 berkas", ""), SkpLangkah("3", a3, "Kuantitas", "realisasi", "6 berkas", ""))
        rule.runOnUiThread { k.catatTombol(SkpTugas.Isi(t("2026-01-01"), t("2026-12-31"), t("2026-07-01"), t("2026-09-30"), l), listOf(l[1])) }; assertEquals(setOf(kunci[1], kunci[2]), k.tanpaTombol)
        rule.runOnUiThread { k.mulai(SkpTugas.Baca(t("2026-01-01"))) }; assertTrue(k.tanpaTombol.isEmpty())
    }
    /** Tidak adanya tombol sudah ketahuan saat SKP dibaca, sebelum pengisian dimulai. */
    @Test fun tanpaTombolDariBacaan() {
        fun data(vararg no: String) = contoh().let { c -> c.copy(periode = c.periode.mapIndexed { i, p -> if (i < 2) p else p.copy(rhk = p.rhk!!.map { r -> if (r.no in no) r.copy(aspek = r.aspek.map { it.copy(tombol = !it.kosong) }) else r }) }) }
        val satu = data("2"); assertEquals("tersimpan", satu, Skp.dariJson(Skp.keJson(SkpSemua(listOf(satu)))).tahun[0]); assertTrue("data lama tanpa keterangan tombol", Skp.dariJson(Skp.keJson(SkpSemua(listOf(contoh())))).tahun[0].periode[2].rhk!!.all { r -> r.aspek.all { it.tombol } })
        pasang(false, SkpSemua(listOf(data("1", "2")))); rule.onNodeWithText("Lengkapi Sekarang").performClick()
        // Semuanya tanpa tombol: dikatakan sekali saja
        rule.onNodeWithText("e-Kinerja tidak menampilkan tombol isian di periode ini.", substring = true).assertExists(); rule.onAllNodesWithText("Tombol isiannya tidak ada di e-Kinerja").assertCountEquals(0); rule.onNodeWithText("2 RHK tanpa tombol tidak diikutkan.").assertExists(); gambar("skp_tanpa_tombol_semua")
        rule.onAllNodesWithText("Coba Lagi")[0].performClick(); rule.waitForIdle(); rule.onNodeWithText("Pakai 12").assertExists(); rule.onNodeWithText("Tombol isiannya tidak ada di e-Kinerja").assertExists()
        rule.onNodeWithText("Pakai 12").performClick(); rule.waitForIdle(); rule.onNodeWithText("Isi 1 RHK").assertExists(); rule.onNodeWithText("1 RHK tanpa tombol tidak diikutkan.", substring = true).assertExists()
    }
    @Test fun layarMenyalaHanyaSaatBekerja() {
        listOf(SkpMesin.Tahap.JALAN, SkpMesin.Tahap.MEMBUKA, SkpMesin.Tahap.MEMASTIKAN, SkpMesin.Tahap.SIAP).forEach { assertTrue("$it", tp(it).bekerja) }
        listOf(SkpMesin.Tahap.MASUK, SkpMesin.Tahap.GAGAL, SkpMesin.Tahap.SELESAI, SkpMesin.Tahap.TERISI).forEach { assertFalse("$it", tp(it).bekerja) }
        assertTrue("OK Otomatis", tp(SkpMesin.Tahap.TERISI).copy(otomatis = true).bekerja); assertFalse("dijeda", tp(SkpMesin.Tahap.SIAP, j = true).bekerja); assertFalse("menunggu pengguna", tp(SkpMesin.Tahap.SIAP, m = true).bekerja)
    }

    // ---------- Sesi masuk yang habis tanpa pemberitahuan ----------

    @Test fun halamanBerputarDikenali() {
        val a = "https://asndigital.bkn.go.id/beranda"; val sso = "https://sso.contoh.bkn.go.id/realms/x/auth?state="; val k = "https://kinerja.contoh.bkn.go.id/"
        fun JejakHalaman.lempar(n: Int, mulai: Long, jeda: Long = 6_000): Boolean { var h = catat(a, true, mulai); for (i in 1..n) { val t = mulai + i * jeda; catat(k, false, t - 900); catat(sso + i, false, t - 500); h = catat("$a?x=$i", true, t) }; return h }
        assertFalse("sekali dilempar masih wajar, misalnya sesudah masuk", JejakHalaman().lempar(1, 0)); assertTrue("dua kali dilempar kembali", JejakHalaman().lempar(2, 0)); assertFalse("berjauhan waktunya", JejakHalaman().lempar(2, 0, 45_000))
        JejakHalaman().apply { lempar(1, 0); mulaiLagi(); assertFalse("pengguna kembali sendiri", lempar(1, 8_000)) }
        // Masuk biasa: halaman masuk, lalu dua layanan lewat SSO yang sama
        JejakHalaman().apply { listOf(a to false, sso to false, sso to true, a to false, a to true, k to false, sso to false, k to false, k to true).forEachIndexed { i, (u, t) -> assertFalse("$i", catat(u, t, i * 700L)) } }
        // Berpindah di dalam satu layanan
        JejakHalaman().apply { (0..7).forEach { assertFalse(catat(if (it % 2 == 0) k + "daftar" else k + "bukti", true, it * 4_000L)) } }
        JejakHalaman().apply { val h = (0..9).map { catat(if (it % 2 == 0) k else k + "login", true, it * 1_000L) }; assertTrue("berputar cepat di satu situs", h.any { it }) }
        JejakHalaman().apply { catat(sso + "rahasia", true, 0); assertTrue("parameternya tidak dicatat", dilalui.none { "rahasia" in it || "?" in it }); assertFalse(catat("about:blank", true, 1)); assertFalse(catat(null, true, 2)) }
    }
    @Test fun cookieHanyaMilikSatuLayanan() {
        assertEquals("SID=; Max-Age=0; Path=/realms/x/; Secure", SesiPortal.penghapus("SID=abc=; path=/realms/x/; secure; httponly")); assertEquals("T=; Max-Age=0; Path=/; Domain=.bkn.go.id; Secure", SesiPortal.penghapus("T=1; Domain=.bkn.go.id; Path=/")); assertNull(SesiPortal.penghapus(""))
        val cm = android.webkit.CookieManager.getInstance(); cm.setCookie("https://asndigital.bkn.go.id/", "sesi=1"); cm.setCookie("https://portal.contoh.go.id/", "lain=1")
        SesiPortal.hapus("bkn.go.id", listOf("https://asndigital.bkn.go.id/", "https://portal.contoh.go.id/", "https://palsubkn.go.id/")); assertTrue("portal lain tidak tersentuh", "lain=1" in cm.getCookie("https://portal.contoh.go.id/").orEmpty())
    }
    /** Perbarui yang ditekan saat halaman bukti masih terbuka tetap membaca semua periode, tidak langsung dianggap selesai. */
    @Test fun perbaruiDariHalamanBukti() {
        val c = contoh(); val nilai = SkpHalaman("PENILAIAN", false, listOf(t("2026-01-01") to t("2026-12-31")), c.periode.map { it.copy(rhk = null) }, null, emptyList(), null, "")
        val m = SkpMesin(SkpTugas.Baca(t("2026-01-01")), hari) { _, _ -> }; val js = mutableListOf<String>(); var pada = 0L
        fun jalan(h: SkpHalaman) = repeat(10) { pada += 400; val x = m.terima(h, pada); if (x is SkpPerintah.Js) { js += x.js; m.jawaban(x, "ok", pada) } }
        jalan(hal(null)); assertTrue(js.last().startsWith("kembali")); assertNotEquals(SkpMesin.Tahap.SELESAI, m.tahap); jalan(nilai); assertEquals(3, m.jumlahPeriode); assertEquals("bukaPeriode('2026-01-01','2026-03-31')", js.last())
    }
    @Test fun mesinBerhentiSaatSesiHabis() {
        val nilai = SkpHalaman("PENILAIAN", false, listOf(t("2026-01-01") to t("2026-12-31")), contoh().periode, null, emptyList(), null, ""); fun kosong(j: String) = SkpHalaman(j, false, emptyList(), emptyList(), null, emptyList(), null, "")
        fun mesin() = SkpMesin(SkpTugas.Baca(), hari) { _, _ -> }
        fun SkpMesin.jalan(mulai: Long, vararg l: SkpHalaman): Long { var p = mulai; l.forEach { h -> repeat(12) { p += 400; val x = terima(h, p); if (x is SkpPerintah.Js) jawaban(x, "ok", p) } }; return p }
        // Menu SKP ditekan, tetapi selalu dilempar kembali ke beranda
        mesin().apply { var p = 0L; repeat(8) { p = jalan(p, kosong("LAIN"), kosong("LUAR")) }; assertEquals(SkpMesin.Tahap.GAGAL, tahap); assertTrue(sesiHabis); assertTrue("sesi" in pesan.lowercase()); cobaLagi(); assertFalse(sesiHabis); assertEquals(SkpMesin.Tahap.JALAN, tahap) }
        // Diminta masuk di tengah pekerjaan: dikatakan, lalu dilanjutkan sesudah masuk
        mesin().apply { var p = jalan(0, nilai, kosong("MASUK")); assertEquals(SkpMesin.Tahap.MASUK, tahap); assertTrue(terputus); assertTrue(pesan.startsWith("Sesi masuk habis")); p = jalan(p, nilai); assertFalse(terputus); assertEquals(SkpMesin.Tahap.JALAN, tahap) }
        mesin().apply { jalan(0, kosong("MASUK")); assertFalse("masuk pertama kali bukan terputus", terputus) }
        mesin().apply { jalan(0, nilai, kosong("SESI")); assertTrue(sesiHabis) }
        // Kejadian 29 Des 2026: ASN Digital tampak masuk, tetapi e-Kinerja menolak lalu melempar kembali. Cukup sekali, jangan dibiarkan berputar
        mesin().apply { jalan(0, kosong("LUAR"), kosong("KELUAR")); assertEquals(SkpMesin.Tahap.MASUK, tahap); assertFalse(sesiHabis) }
        mesin().apply { jalan(0, kosong("LUAR"), kosong("KELUAR"), kosong("LUAR")); assertEquals(SkpMesin.Tahap.GAGAL, tahap); assertTrue(sesiHabis); assertTrue("Masuk ulang" in pesan) }
        // Halaman itu juga lewat sekejap saat masuk yang wajar: tidak dianggap gagal
        mesin().apply { val p = jalan(0, kosong("LUAR"), kosong("KELUAR"), nilai); assertEquals(SkpMesin.Tahap.JALAN, tahap); jalan(p, kosong("KELUAR"), kosong("LUAR")); assertEquals(SkpMesin.Tahap.MASUK, tahap); assertTrue(terputus) }
        // Datanya masih dimuat: tidak ada yang ditekan
        mesin().apply { val sibuk = SkpHalaman("PENILAIAN", true, nilai.skp, nilai.periode, null, emptyList(), null, ""); repeat(20) { assertTrue(terima(sibuk, it * 400L) is SkpPerintah.Tunggu) }; var ada = false; repeat(4) { if (terima(nilai, 8_000L + it * 400) is SkpPerintah.Js) ada = true }; assertTrue(ada) }
    }
    @Test fun penandaSesiHabis() {
        penanda(false, listOf(tp(SkpMesin.Tahap.GAGAL, "Halaman terus kembali dan tidak sampai ke tujuan. Sesi masuk Anda sepertinya habis.").copy(sesiHabis = true) to isi10), 0)
        rule.onNodeWithText("Masuk Ulang").assertExists(); rule.onAllNodesWithText("Coba Lagi").assertCountEquals(0); gambar("skp_penanda_8_sesi")
    }
    @Test fun dialogMasukUlang() {
        var ya = 0; rule.setContent { PenagayaTheme(darkTheme = false) { com.penagaya.ui.PortalMasukUlangDialog("ASN Digital", true, false, { ya++ }, {}) } }
        rule.onNodeWithText("Sesi masuk sepertinya habis").assertExists(); gambar("asn_masuk_ulang"); rule.onNodeWithText("Masuk ulang").performClick(); assertEquals(1, ya)
    }

    /** Periode tahunan: yang diusulkan jumlah triwulannya, bukan target setahun. */
    @Test fun usulanTahunanDariJumlahTriwulan() {
        val th = SkpPeriode(t("2026-01-01"), t("2026-12-31"), t("2027-01-15"), "", listOf(rhk("1", a1, "", url = kosong, aksi = false)))
        fun data(x: String) = lengkap().let { c -> c.copy(periode = c.periode.map { if (it.awal == t("2026-10-01")) tw4(x) else it } + th) }
        val r = th.rhk!![0]; val semua = Skp.jumlahSetahun(data("9 berkas"), r, "Kuantitas")!!; assertFalse("contohnya memang di bawah target", semua == "49 berkas")
        assertEquals(semua, Skp.usul(data("9 berkas"), th, r, r.aspek[0])); assertNull("ada triwulan kosong", Skp.usul(data(""), th, r, r.aspek[0]))
        pasang(false, SkpSemua(listOf(data("9 berkas")))); rule.runOnUiThread { k.periodePilih = th.awal to th.akhir }; rule.waitForIdle()
        // Kekurangan dari target setahun terlihat sebelum diisi, dan tetap boleh diisi
        val n = Skp.angka(semua)!!; rule.onNodeWithText("Kurang ${Skp.rapi(49 - n)} dari 49").assertExists(); gambar("skp_final_kurang"); rule.onNodeWithText("Pakai ${Skp.rapi(n)}").performClick(); rule.waitForIdle(); rule.onNodeWithText("Kurang ${Skp.rapi(49 - n)} dari 49").assertExists(); rule.onNodeWithText("Isi 1 RHK").assertExists()
        rule.runOnUiThread { k.draf.clear(); k.rhkPilih = "1" to a1 }; rule.waitForIdle(); rule.onNodeWithText("Target 49").assertExists()
        gambar("skp_final_usul"); rule.onAllNodesWithText("Sesuai Target, 49 berkas").assertCountEquals(0); rule.onNodeWithText("Jumlah Triwulan, $semua").performScrollTo().performClick(); rule.waitForIdle()
        rule.onNodeWithContentDescription("Realisasi Kuantitas").assert(hasText(semua))
    }
    @Test fun isianPanjangTidakTerpotong() {
        pasang(false); rule.onNodeWithText("Pastikan berkasnya sudah ada di Drive. Ketuk nama RHK untuk mengubah tautannya.").assertDoesNotExist(); rule.onNodeWithText("Lengkapi Sekarang").performClick()
        rule.onNodeWithText("Ketuk nama RHK untuk mengubah tautannya.", substring = true).assertExists(); gambar("skp_petunjuk"); rule.onNodeWithText("RKT/RKO").performScrollTo().performClick()
        fun kolom() = rule.onNodeWithContentDescription("Realisasi Kuantitas")
        fun lebar() = kolom().getUnclippedBoundsInRoot().let { (it.right - it.left).value }
        kolom().performScrollTo().performClick(); kolom().performTextInput("12"); rule.waitForIdle(); assertEquals(100f, lebar(), 1f)
        kolom().performTextInput(" Laporan Kegiatan"); rule.waitForIdle(); assertTrue("kolomnya turun dan melebar", lebar() > 250f); kolom().assertIsFocused(); gambar("skp_isian_panjang")
        rule.runOnUiThread { k.rhkPilih = null }; rule.waitForIdle(); rule.onAllNodesWithText("Ketuk nama RHK", substring = true).assertCountEquals(0)
    }
    /** Satuan yang agak panjang: ketiga kolom melebar bersama dan tetap sejajar, tidak turun sendirian. */
    @Test fun kolomTetapSejajar() {
        pasang(false); rule.runOnUiThread { k.periodePilih = t("2026-07-01") to t("2026-09-30"); k.rhkPilih = "1" to a1 }; rule.waitForIdle()
        fun tepi() = listOf("Kuantitas", "Kualitas", "Waktu").map { n -> rule.onNodeWithContentDescription("Realisasi $n").getUnclippedBoundsInRoot().let { it.left.value to it.right.value } }.distinct()
        val kolom = rule.onNodeWithContentDescription("Realisasi Kuantitas")
        listOf("27 dokumentasi", "120 laporan", "9 berkas").forEachIndexed { i, s -> kolom.performTextReplacement(s); rule.waitForIdle(); assertEquals(s, 1, tepi().size); assertTrue("$s tetap di kanan", tepi()[0].first > 170f); gambar("skp_kolom_${i + 1}") }
        kolom.performTextReplacement("27 laporan kegiatan bimbingan"); rule.waitForIdle(); assertEquals("turun bersama", 1, tepi().size); assertTrue(tepi()[0].first < 60f); gambar("skp_kolom_4_panjang")
    }
    /** Angka penghitung bisa diketik langsung; satuannya tetap, dan dikosongkan berarti angka semula. */
    @Test fun jumlahBisaDiketik() {
        assertEquals("46 berkas", Skp.gantiAngka("12 berkas", "46")); assertEquals("7 berkas", Skp.gantiAngka("12 berkas", "007")); assertEquals("0 berkas", Skp.gantiAngka("12 berkas", "0")); assertEquals("12 berkas", Skp.gantiAngka("12 berkas", "")); assertEquals("2,5 berkas", Skp.gantiAngka("12 berkas", "2,5"))
        pasang(false); rule.onNodeWithText("Lengkapi Sekarang").performClick(); rule.onNodeWithText("Pakai 12").performClick(); rule.waitForIdle()
        fun ketik() = rule.onNodeWithContentDescription("Ketik jumlah")
        rule.onNodeWithText("12").performClick(); rule.waitForIdle(); ketik().assertIsFocused(); ketik().performTextReplacement("46"); rule.waitForIdle(); gambar("skp_ketik_jumlah")
        assertEquals("selebar penghitungnya", 100f, ketik().getUnclippedBoundsInRoot().let { (it.right - it.left).value } + 20f, 1f)
        ketik().performTextReplacement("abc"); ketik().assert(hasText("46")); ketik().performImeAction(); rule.waitForIdle(); ketik().assertDoesNotExist(); rule.onNodeWithText("46").performClick(); rule.waitForIdle()
        ketik().performTextReplacement(""); ketik().performImeAction(); rule.waitForIdle(); rule.onNodeWithText("46").assertExists(); assertEquals(2, rule.onAllNodesWithContentDescription("Tambah jumlah").fetchSemanticsNodes().size)
        rule.onNodeWithText("Isi 2 RHK Sekaligus").performClick(); rule.waitForIdle(); assertTrue((k.mesin!!.tugas as SkpTugas.Isi).langkah.any { it.satu == "46 berkas" })
    }
    @Test fun targetBuatBisaDiketik() {
        pasang(false); rule.onNodeWithText("Buat").performScrollTo().performClick(); rule.waitForIdle(); rule.onNodeWithText("46").performScrollTo().performClick(); rule.waitForIdle()
        rule.onNodeWithContentDescription("Ketik target").performTextReplacement("20"); rule.onNodeWithContentDescription("Ketik target").performImeAction(); rule.waitForIdle(); rule.onNodeWithText("20").assertExists()
        rule.onNode(hasText("Buat Triwulan 4") and hasClickAction()).performClick(); rule.waitForIdle(); assertTrue((k.mesin!!.tugas as SkpTugas.BuatPeriode).langkah.any { it.dua == "20" })
    }
    @Test fun yangMenungguDisebutkan() {
        val j = listOf("jumlah"); assertEquals("", Skp.kalimatMenunggu(emptyList())); assertEquals("A menunggu jumlahnya.", Skp.kalimatMenunggu(listOf("A" to j))); assertEquals("A dan B menunggu jumlahnya.", Skp.kalimatMenunggu(listOf("A" to j, "B" to j)))
        assertEquals("A dan 2 lainnya menunggu jumlahnya.", Skp.kalimatMenunggu(listOf("A" to j, "B" to j, "C" to j))); assertEquals("A menunggu tautan Drive dan jumlahnya.", Skp.kalimatMenunggu(listOf("A" to listOf("tautan Bukti Dukung", "jumlah")))); assertEquals("A dan B belum siap diisi.", Skp.kalimatMenunggu(listOf("A" to j, "B" to listOf("Rencana Aksi"))))
    }
    /** Dari satu RHK langsung ke RHK berikutnya yang belum lengkap; target yang ditulis milik periodenya. */
    @Test fun rhkBerikutnya() {
        pasang(false); rule.onNodeWithText("Lengkapi Sekarang").performClick(); rule.onNodeWithText("RKT/RKO").performScrollTo().performClick(); rule.waitForIdle()
        rule.onNodeWithText("Target 12").assertExists(); rule.onNodeWithText("Target 100%").assertExists(); rule.onNodeWithText("Setahun 12 bulan").assertExists(); rule.onAllNodesWithText("Target Triwulan 3", substring = true).assertCountEquals(0)
        rule.onNodeWithText("RHK Berikutnya").performClick(); rule.waitForIdle(); assertEquals("2" to a2, k.rhkPilih); rule.onNodeWithText("RHK Berikutnya").assertDoesNotExist(); rule.onNodeWithText("Selesai").performClick(); rule.waitForIdle(); assertNull(k.rhkPilih)
        // Yang sudah lengkap dibuka satu-satu, tidak diajak ke RHK lain
        rule.runOnUiThread { k.rhkPilih = "3" to a3 }; rule.waitForIdle(); rule.onNodeWithText("RHK Berikutnya").assertDoesNotExist()
    }

    // ---------- Folder dari Drive ----------

    @Test fun tautanDriveDibakukan() {
        val f = drive + "1AbCdEfGhIj"
        listOf("$f?usp=sharing", "$f?hl=ID", "https://drive.google.com/drive/u/0/folders/1AbCdEfGhIj", "https://drive.google.com/drive/mobile/folders/0Induk12345/1AbCdEfGhIj?sort=13", "https://drive.google.com/drive/mobile/u/1/folders/1AbCdEfGhIj#x").forEach { assertEquals(it, f, Skp.tautanDrive(it)) }
        assertEquals("$f?resourcekey=0-abc", Skp.tautanDrive("$f?usp=sharing&resourcekey=0-abc"))
        assertEquals("https://drive.google.com/file/d/1AbCdEfGhIj/view", Skp.tautanDrive("https://drive.google.com/file/d/1AbCdEfGhIj/view?usp=drivesdk")); assertEquals("https://docs.google.com/document/d/1AbCdEfGhIj/edit", Skp.tautanDrive("https://docs.google.com/document/u/0/d/1AbCdEfGhIj/edit?tab=t.0"))
        listOf("https://drive.google.com/drive/my-drive", "https://drive.google.com/drive/mobile/home", "https://drive.google.com/", "https://accounts.google.com/signin", "https://contoh.go.id/folders/1AbCdEfGhIj", "", "drive").forEach { assertNull(it, Skp.tautanDrive(it)) }
        val (h, _) = PilihDrive.periksa("$f?x=1", "Triwulan 4 - Google Drive", ""); assertEquals(PilihDrive.Hasil(f, "Triwulan 4"), h)
        assertTrue("belum membuka folder", "Buka dulu" in PilihDrive.periksa("https://drive.google.com/drive/my-drive", "Drive Saya", "").second); assertTrue("Masuk dulu" in PilihDrive.periksa("https://accounts.google.com/x", "", "").second)
        assertTrue("alamatnya belum berpindah dari folder pembuka", PilihDrive.periksa("$f?x=1", "", f).let { (a, p) -> a == null && "Folder Utama" in p })
    }
    /** Folder tiap triwulan: [b] untuk triwulan 1, 2, dan 3, sama di ketiga RHK kecuali RHK 1 yang selalu tetap. */
    private fun berganti(vararg b: String) = contoh().let { c -> c.copy(periode = b.mapIndexed { i, x -> SkpPeriode(t("2026-0${i * 3 + 1}-01"), t("2026-0${i * 3 + 1}-01").plusMonths(3).minusDays(1), t("2026-12-30"), if (i < b.size - 1) "Baik" else "",
        listOf(rhk("1", a1, "12", "12 berkas", "100%", "3 bulan"), rhk("2", a2, "1", "1 berkas", "100%", "3 bulan", List(3) { drive + x }), rhk("3", a3, "6", "6 berkas", "100%", "3 bulan", List(3) { drive + x }))) } + tw4().copy(rhk = listOf(a1 to "13", a2 to "1", a3 to "6").mapIndexed { i, (r, n) -> rhk("${i + 1}", r, n, url = kosong) })) }
    @Test fun folderBergantiDikenaliTiapRhk() {
        val c = berganti("folderSatu", "folderDua1", "folderTiga"); val p = c.periode.last(); assertEquals(listOf(false, true, true), p.rhk!!.map { Skp.folderBerganti(c, p, it) })
        assertEquals("Triwulan 3" to drive + "folderTiga", Skp.folderTerakhir(c, p, p.rhk!![1])!!.let { it.first.nama to it.second }); assertEquals(listOf("3"), Skp.sefolder(c, p, p.rhk!![1]).map { it.no }); assertTrue(Skp.sefolder(c, p, p.rhk!![0]).isEmpty())
        val sekali = berganti("folderSatu", "folderDua1", "folderDua1"); assertFalse("pindah folder sekali, lalu tetap", Skp.folderBerganti(sekali, sekali.periode.last(), sekali.periode.last().rhk!![1]))
    }
    @Test fun folderLamaTidakDipasangBilaBerganti() {
        RuntimeEnvironment.getApplication().getSharedPreferences("skp", 0).edit().clear().commit(); val c = berganti("folderSatu", "folderDua1", "folderTiga"); val p = c.periode.last()
        pasang(false, SkpSemua(listOf(c))); rule.runOnUiThread { k.aturFolder(true, false); k.periodePilih = p.awal to p.akhir }; rule.waitForIdle()
        rule.onAllNodesWithText("Pilih Folder").assertCountEquals(2); rule.onNodeWithText("Pakai 13").performClick(); rule.waitForIdle(); rule.onNodeWithText("Folder Anda berganti tiap triwulan, padahal pilihannya Satu Folder untuk Setahun.").assertExists(); gambar("skp_folder_1_berganti")
        rule.onNodeWithText("Tetap Sama").performClick(); rule.waitForIdle(); rule.onAllNodesWithText("Pilih Folder").assertCountEquals(0); rule.onNodeWithText("Tetap Sama").assertDoesNotExist(); rule.onNodeWithText("13").assertExists()
        assertEquals(drive + "folderTiga", k.isianAwal(c, p, p.rhk!![1]).url)
        rule.runOnUiThread { k.aturFolder(false, false) }; rule.waitForIdle(); rule.onAllNodesWithText("Pilih Folder").assertCountEquals(3); assertEquals("jumlah yang sudah dipilih tidak hilang", "13 berkas", k.draf.values.single().realisasi["Kuantitas"]); assertEquals("", k.draf.values.single().url)
    }
    @Test fun pilihFolderDariDrive() {
        val c = berganti("folderSatu", "folderDua1", "folderTiga"); val p = c.periode.last(); pasang(false, SkpSemua(listOf(c))); rule.runOnUiThread { k.aturFolder(false, false); k.periodePilih = p.awal to p.akhir }; rule.waitForIdle()
        rule.onAllNodesWithText("Pilih Folder")[1].performClick(); rule.waitForIdle(); assertEquals(SkpKendali.Tujuan.Rhk(p.awal to p.akhir, "2", a2), k.tujuan)
        assertEquals(PilihDrive.BERANDA, org.robolectric.Shadows.shadowOf(rule.activity).nextStartedActivity.dataString)
        // Peramban mengirim alamat halaman yang sedang terbuka
        val balik = android.content.Intent(rule.activity, PilihDriveReceiver::class.java).setData(android.net.Uri.parse("https://drive.google.com/drive/mobile/folders/0Induk12345/1BaruContoh?sort=1")).putExtra(android.content.Intent.EXTRA_SUBJECT, "Triwulan 4 - Google Drive")
        rule.runOnUiThread { PilihDrive.terima(rule.activity, balik) }; rule.waitForIdle(); assertNull(k.tujuan); assertNull(PilihDrive.hasil)
        rule.onNodeWithText("Pakai Juga untuk RHK Lain?").assertExists(); gambar("skp_folder_2_juga"); rule.onNodeWithText("Pakai Juga").performClick(); rule.waitForIdle()
        assertEquals(setOf(drive + "1BaruContoh"), k.draf.values.map { it.url }.toSet()); assertEquals(2, k.draf.size); rule.onAllNodesWithText("Pilih Folder").assertCountEquals(1)
        rule.runOnUiThread { k.rhkPilih = "2" to a2 }; rule.waitForIdle(); rule.onNodeWithText("Triwulan 4").performScrollTo().assertExists(); rule.onNodeWithText("Pilih Lagi").assertExists(); gambar("skp_folder_3_terpasang")
        rule.runOnUiThread { k.rhkPilih = "1" to a1 }; rule.waitForIdle(); rule.onNodeWithText("Pilih di Drive").performScrollTo().assertExists(); gambar("skp_folder_4_kosong"); rule.onNodeWithText("Pakai Folder Triwulan 3").performScrollTo().performClick(); rule.waitForIdle(); rule.onNodeWithText("Buka").assertExists()
    }
    /** Cadangan: tautan yang disalin dari aplikasi Drive terpasang sendiri saat pengguna kembali; bila tidak ada, ditunjukkan caranya. */
    @Test fun folderDariPapanKlip() {
        val c = berganti("folderSatu", "folderDua1", "folderTiga"); val p = c.periode.last(); pasang(false, SkpSemua(listOf(c))); rule.runOnUiThread { k.aturFolder(false, false); k.periodePilih = p.awal to p.akhir }; rule.waitForIdle()
        fun pergi(isi: () -> Unit) { rule.activityRule.scenario.moveToState(androidx.lifecycle.Lifecycle.State.STARTED); isi(); rule.activityRule.scenario.moveToState(androidx.lifecycle.Lifecycle.State.RESUMED); org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idleFor(java.time.Duration.ofSeconds(1)); rule.waitForIdle() }
        rule.onAllNodesWithText("Pilih Folder")[0].performClick(); rule.waitForIdle(); pergi {}
        rule.onNodeWithText("Belum Ada Folder yang Dipilih").assertExists(); gambar("skp_folder_5_cadangan"); rule.onNodeWithText("Buka Aplikasi Drive").performClick(); rule.waitForIdle(); assertNotNull(k.tujuan)
        assertNull("yang disalin sebelumnya tidak dibaca", PilihDrive.papanKlip(rule.activity, Long.MAX_VALUE))
        pergi { (rule.activity.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager).let { m -> m.setPrimaryClip(android.content.ClipData.newPlainText("x", "Lihat ${drive}1SalinContoh?usp=sharing"))
            // Robolectric memakai jam sejak menyala; perangkat asli memakai jam dinding
            m.primaryClipDescription!!.let { org.robolectric.util.ReflectionHelpers.callInstanceMethod<Any?>(it, "setTimestamp", org.robolectric.util.ReflectionHelpers.ClassParameter.from(Long::class.javaPrimitiveType, System.currentTimeMillis() + 5_000)) } } }
        assertNull(k.tujuan); assertEquals(drive + "1SalinContoh", k.draf.values.single().url)
        // Batal lagi: caranya sudah pernah dijelaskan, jadi cukup pesan singkat
        rule.onAllNodesWithText("Pilih Folder")[0].performClick(); rule.waitForIdle(); (rule.activity.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager).setPrimaryClip(android.content.ClipData.newPlainText("x", "bukan tautan"))
        pergi {}; rule.onNodeWithText("Belum Ada Folder yang Dipilih").assertDoesNotExist(); assertNull(k.tujuan); rule.onNodeWithText("Belum ada folder yang dipilih").assertExists()
    }

    // ---------- Cocokkan folder dari Folder Utama ----------

    private val namaFolder = listOf("1. RKT DAN RKO 2026", "10. PELAYANAN KONSULTASI KEAGAMAAN DAN PEMBANGUNAN", "11. MONITORING DAN EVALUASI PELAYANAN KONSULTASI KEAGAMAAN DAN PEMBANGUNAN", "18. BIMWIN CATIN", "2. DATA-BAHAN-INFORMASI BIMBINGAN PENYULUHAN",
        "3. PEMETAAN ISU AKTUAL SOSIAL KEAGAMAAN", "5. BIMBINGAN-PENYULUHAN KEAGAMAAN DAN PEMBANGUNAN", "6. BIMBINGAN-PENYULUHAN KERUKUNAN UMAT DAN MODERASI BERAGAMA", "8. PUBLIKASI BIMBINGAN-PENYULUHAN KEAGAMAAN DAN PEMBANGUNAN MELALUI MEDIA SOSIAL")
    /** Bentuk halaman daftar folder Drive; alamatnya karangan. */
    private fun halaman(l: List<String>) = "<html><head><title>SKP 2026</title></head><body>" + l.mapIndexed { i, n -> """<div class="flip-entry" id="entry-1Contoh000$i" tabindex="0" role="link"><div class="flip-entry-info"><a href="https://drive.google.com/drive/folders/1Contoh000$i" target="_blank"><div class="flip-entry-list-icon"><div aria-label="Folder" class="x"></div></div><div class="flip-entry-title">${n.replace("&", "&amp;").replace("'", "&#39;")}</div></a></div><div class="flip-entry-last-modified"><div>Apr 13</div></div></div>""" }.joinToString("") +
        """<div class="flip-entry"><a href="https://drive.google.com/file/d/1BerkasContoh/view?usp=drive_web" target="_blank"><div class="flip-entry-title">RKT 2026.pdf</div></a></div></body></html>"""
    @Test fun isiFolderDibaca() {
        val l = IsiDrive.urai(halaman(namaFolder + "Sema'an & Rutinan")); assertEquals("berkas tidak ikut", namaFolder.size + 1, l.size)
        assertEquals("urut menurut nomornya", listOf(1, 2, 3, 5, 6, 8, 10, 11, 18, null), l.map { it.nomor }); assertEquals("Sema'an & Rutinan", l.last().nama); assertEquals(drive + "1Contoh0000", l.first().url); assertTrue(IsiDrive.urai("<html>Sign in</html>").isEmpty())
        assertEquals("https://drive.google.com/embeddedfolderview?id=1AbCdEfGhIj&resourcekey=0-abc", IsiDrive.alamat(drive + "1AbCdEfGhIj?resourcekey=0-abc")); assertNull(IsiDrive.alamat("https://drive.google.com/file/d/1AbCdEfGhIj/view"))
        fun baca(kode: Int): IsiDrive.Hasil { IsiDrive.ambil = { kode to halaman(namaFolder) }; return kotlinx.coroutines.runBlocking { IsiDrive.baca(drive + "1AbCdEfGhIj") } }
        assertEquals(namaFolder.size, (baca(200) as IsiDrive.Hasil.Ada).folder.size); assertEquals(IsiDrive.Hasil.Terkunci, baca(401)); assertEquals(IsiDrive.Hasil.TidakAda, baca(404)); assertEquals(IsiDrive.Hasil.Gagal, baca(500))
        IsiDrive.ambil = { throw java.io.IOException("putus") }; assertEquals(IsiDrive.Hasil.Gagal, kotlinx.coroutines.runBlocking { IsiDrive.baca(drive + "1AbCdEfGhIj") })
    }
    private fun rhkSaja(vararg s: String) = s.mapIndexed { i, x -> rhk("${i + 1}", x, "3", url = kosong) }
    @Test fun rhkDicocokkanLewatKatanya() {
        val f = IsiDrive.urai(halaman(namaFolder))
        fun pasangan(vararg s: String) = rhkSaja(*s).let { l -> CocokFolder.cocokkan(l, f).let { h -> l.map { h.getValue(it.kunci).folder?.nomor } } }
        assertEquals(listOf(1, 2, 3, 5, 6, 8, 10, 11, 18), pasangan("Tersusunnya Rencana Kerja Tahunan dan Rencana Kerja Operasional bimbingan atau penyuluhan", "Terkumpulnya data dan bahan bimbingan atau penyuluhan", "Terlaksananya pemetaan isu aktual sosial keagamaan",
            "Terlaksananya bimbingan atau penyuluhan keagamaan dan pembangunan pada kelompok binaan", "Terlaksananya bimbingan penyuluhan kerukunan umat dan moderasi beragama", "Terlaksananya publikasi bimbingan atau penyuluhan melalui media sosial", "Terlaksananya pelayanan konsultasi keagamaan dan pembangunan", "Tersusunnya laporan monitoring dan evaluasi pelayanan konsultasi keagamaan", "Terlaksananya Bimbingan Perkawinan bagi Calon Pengantin"))
        assertEquals("tidak dipaksakan", listOf(null, null), pasangan("Terlaksananya konsultasi", "Terkelolanya arsip surat masuk dan surat keluar"))
        val ragu = CocokFolder.cocokkan(rhkSaja("Terlaksananya konsultasi"), f).values.single(); assertEquals(listOf(10, 11), ragu.calon.map { it.nomor })
        // Kata-katanya tidak cukup, tetapi nomor folder terbukti mengikuti nomor RHK
        val u = IsiDrive.urai(halaman(listOf("1. RKT DAN RKO 2026", "2. DATA-BAHAN-INFORMASI BIMBINGAN PENYULUHAN", "3. PEMETAAN ISU AKTUAL SOSIAL KEAGAMAAN", "4. FORUM ILMIAH", "5. BIMBINGAN-PENYULUHAN KEAGAMAAN DAN PEMBANGUNAN")))
        fun nomor(l: List<SkpRhk>) = CocokFolder.cocokkan(l, u).let { h -> l.map { h.getValue(it.kunci).folder?.nomor } }
        val kajian = "Terlaksananya kajian bimbingan atau penyuluhan agama"
        assertEquals(listOf(1, 2, 3, 4), nomor(rhkSaja(a1, "Terkumpulnya data dan bahan bimbingan atau penyuluhan", "Terlaksananya pemetaan isu aktual sosial keagamaan", kajian)))
        // Hanya satu RHK yang belum bertautan: buktinya dari RHK lain yang foldernya sudah diketahui
        val satu = rhkSaja("Hasil pertama", "Hasil kedua", "Hasil ketiga", kajian); val pasti = satu.take(3).mapIndexed { i, x -> x.kunci to u[i] }.toMap()
        assertEquals(4, CocokFolder.cocokkan(satu, u, pasti).getValue(satu[3].kunci).folder?.nomor); assertNull(CocokFolder.cocokkan(satu, u).getValue(satu[3].kunci).folder?.takeIf { it.nomor == 4 })
        assertNull("nomornya tidak seirama: jangan ditebak", nomor(rhkSaja("Terlaksananya pemetaan isu aktual sosial keagamaan", a1, "Terkumpulnya data dan bahan bimbingan atau penyuluhan", "Terkelolanya surat masuk")).last())
        // Profesi lain, folder tanpa nomor
        val g = listOf("Perangkat Ajar", "Jadwal dan Jurnal Mengajar", "Penilaian Siswa", "Dokumentasi").mapIndexed { i, n -> IsiDrive.Folder(n, drive + "1Guru0000$i") }; val h = rhkSaja("Terlaksananya penilaian hasil belajar siswa", "Terlaksananya pemeriksaan kesehatan pasien")
        assertEquals(listOf("Penilaian Siswa", null), h.map { CocokFolder.cocokkan(h, g).getValue(it.kunci).folder?.nama })
    }
    private val b1 = "Terlaksananya pelayanan konsultasi keagamaan dan pembangunan"; private val b2 = "Terlaksananya bimbingan atau penyuluhan"; private val b3 = "Terlaksananya publikasi bimbingan atau penyuluhan melalui media sosial"; private val b4 = "Terlaksananya konsultasi"
    /** Triwulan pertama: belum ada tautan sama sekali. */
    private fun baru() = SkpTahun(t("2026-01-01"), t("2026-12-31"), listOf(SkpPeriode(t("2026-01-01"), t("2026-03-31"), t("2026-12-30"), "", listOf(a1, "Terkumpulnya data dan bahan bimbingan atau penyuluhan", b1, b3, b4, "Terkelolanya surat masuk").mapIndexed { i, s -> rhk("${i + 1}", s, "3", url = kosong) })), 1L)
    private fun tunggu(periksa: () -> Unit) { val batas = System.currentTimeMillis() + 20_000; while (true) { rule.waitForIdle(); org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle(); try { periksa(); return } catch (e: AssertionError) { if (System.currentTimeMillis() > batas) throw e; Thread.sleep(40) } } }
    private fun cocokkan(n: String, gelap: Boolean) {
        val c = baru(); val p = c.periode[0]; pasang(gelap, SkpSemua(listOf(c))); IsiDrive.ambil = { 200 to halaman(namaFolder) }
        // Peramban tidak selalu mengirim nama foldernya; diambil dari halamannya
        rule.runOnUiThread { k.pilihFolder(rule.activity, SkpKendali.Tujuan.Utama(2026)); PilihDrive.hasil = PilihDrive.Hasil(drive + "1IndukContoh", "") }
        tunggu { rule.onNodeWithText("9 folder di dalamnya").assertExists() }; gambar("skp_cocok_${n}_1_utama"); rule.onNodeWithText("Cocokkan dengan RHK").performScrollTo().performClick()
        tunggu { rule.onNodeWithText("Pasang di 4 RHK").assertExists() }; rule.onNodeWithText("2 RHK belum dipilih foldernya.").assertExists(); rule.onNodeWithText(b4).assertExists(); rule.onNodeWithText("Dari Folder Utama SKP 2026. Ketuk RHK untuk mengganti foldernya.").assertExists(); gambar("skp_cocok_${n}_2_periksa")
        assertTrue("belum ada yang dipasang", k.folderRhk.isEmpty())
        // Yang meragukan dipilih sendiri; barisnya tetap di tempatnya
        rule.onNodeWithText("11. MONITORING DAN EVALUASI PELAYANAN KONSULTASI KEAGAMAAN DAN PEMBANGUNAN").performScrollTo().performClick(); rule.waitForIdle(); rule.onNodeWithText("Pasang di 5 RHK").assertExists()
        rule.onNodeWithText("1. RKT DAN RKO 2026").performScrollTo().performClick(); rule.waitForIdle(); gambar("skp_cocok_${n}_3_ganti"); rule.onNodeWithText("3. PEMETAAN ISU AKTUAL SOSIAL KEAGAMAAN").performScrollTo().performClick(); rule.waitForIdle(); rule.onNodeWithText("3. PEMETAAN ISU AKTUAL SOSIAL KEAGAMAAN").assertExists()
        gambar("skp_cocok_${n}_4_dipilih"); rule.onNodeWithText("Pasang di 5 RHK").performClick(); rule.waitForIdle(); assertNull(k.cocok)
        assertEquals(listOf(3, null, 10, 8, 11, null).drop(2).take(3), p.rhk!!.drop(2).take(3).map { r -> namaFolder[k.isianAwal(c, p, r).url.takeLast(1).toInt()].substringBefore('.').toInt() }); assertEquals("", k.isianAwal(c, p, p.rhk!![5]).url)
        rule.runOnUiThread { k.periodePilih = p.awal to p.akhir }; rule.waitForIdle(); rule.onAllNodesWithText("Pilih Folder").assertCountEquals(1); gambar("skp_cocok_${n}_5_terpasang")
        rule.runOnUiThread { k.rhkPilih = "3" to b1 }; rule.waitForIdle(); rule.onNodeWithText("10. PELAYANAN KONSULTASI KEAGAMAAN DAN PEMBANGUNAN").performScrollTo().assertExists()
        // Tetap ada sesudah aplikasi dibuka lagi, dan gugur bila Folder Utama berganti
        assertEquals(5, SkpKendali(RuntimeEnvironment.getApplication(), SkpSemua(listOf(c)), false).folderRhk.size); rule.runOnUiThread { k.aturFolderUtama(drive + "1IndukLain", 2026) }; assertTrue(k.folderRhk.isEmpty())
    }
    @Test fun cocokkanTerang() = cocokkan("terang", false)
    @Test @Config(fontScale = 1.6f) fun cocokkanHurufBesar() = cocokkan("huruf160", true)
    @Test @Config(qualifiers = "in-rID-w800dp-h1280dp-xhdpi") fun cocokkanTablet() = cocokkan("tablet", false)
    /** Yang sudah punya tautan tidak ditawarkan dan tidak ditimpa. */
    @Test fun tautanLamaTidakDitimpa() {
        val c = berganti("folderSatu", "folderSatu", "folderSatu"); val p = c.periode.last(); pasang(false, SkpSemua(listOf(c))); IsiDrive.ambil = { 200 to halaman(namaFolder) }
        rule.runOnUiThread { k.aturFolderUtama(drive + "1IndukContoh", 2026); k.bukaCocok(c) }; tunggu { rule.onNodeWithText("Semua RHK sudah punya tautan, jadi belum ada yang perlu dicocokkan.").assertExists() }; rule.onNodeWithText("3 RHK sudah punya tautan").assertExists(); gambar("skp_cocok_semua_punya")
        rule.onAllNodesWithText("Pasang", substring = true).assertCountEquals(0); assertEquals(drive + "folderSatu", k.isianAwal(c, p, p.rhk!![1]).url)
        // Kebiasaan folder berbeda tiap triwulan: triwulan 4 kosong, jadi ditawarkan
        rule.runOnUiThread { k.cocok = null; k.aturFolder(false, false) }; assertEquals(3, k.perluFolder(c).size); rule.runOnUiThread { k.periodePilih = p.awal to p.akhir }; rule.waitForIdle(); rule.onNodeWithText("Cocokkan Folder untuk 3 RHK").assertExists(); gambar("skp_cocok_di_periode"); assertFalse("triwulan lain sudah punya folder: bukan SKP baru", k.folderBelumAda(c))
    }
    /** Cukup sekali setahun dan sudah dikerjakan di triwulan 2: triwulan 1 dan 3 yang kosong bukan alasan menawarkan folder. */
    @Test fun rhkYangSudahCukupTidakDitawarkan() {
        val c = sekaliSetahun(); pasang(false, SkpSemua(listOf(c))); assertTrue(Skp.cukup(c.periode, c.periode[0], c.periode[0].rhk!!.last())); assertTrue(k.perluFolder(c).isEmpty())
        val belum = c.copy(periode = c.periode.map { p -> p.copy(rhk = p.rhk!!.dropLast(1) + sekali()) }); assertEquals("belum pernah dikerjakan: tetap ditawarkan", 1, k.perluFolder(belum).size)
    }
    @Test fun folderUtamaTerkunci() {
        pasang(false, SkpSemua(listOf(baru()))); IsiDrive.ambil = { 401 to "" }; rule.runOnUiThread { k.aturFolderUtama(drive + "1IndukContoh", 2026); k.bukaFolder = true }
        tunggu { rule.onNodeWithText("Belum dibagikan lewat link").assertExists() }; rule.onNodeWithText("Cocokkan dengan RHK").assertDoesNotExist(); gambar("skp_cocok_terkunci")
    }

    // ---------- Perbaikan kecil ----------

    @Test fun namaBuktiKosongTidakLolos() {
        val c = contoh(); val p = c.periode[2]; val r = p.rhk!![0]; val i = Skp.isianAwal(c, p, r, true).let { it.copy(realisasi = it.realisasi + ("Kuantitas" to "12 berkas")) }
        assertTrue(Skp.menunggu(p, r, i).isEmpty()); assertEquals(listOf("Nama Bukti Dukung"), Skp.menunggu(p, r, i.copy(nama = " "))); assertEquals(listOf("Sumber Data"), Skp.menunggu(p, r, i.copy(sumber = "")))
        pasang(false); rule.runOnUiThread { k.periodePilih = p.awal to p.akhir; k.rhkPilih = "1" to a1 }; rule.waitForIdle()
        rule.onNodeWithText("Keterangan Bukti").performScrollTo().performClick(); rule.waitForIdle(); rule.onNodeWithContentDescription("Nama Bukti Dukung").performScrollTo().performTextReplacement(""); rule.waitForIdle()
        rule.onNodeWithText("Keterangan Bukti").performScrollTo().performClick(); rule.waitForIdle(); rule.onNodeWithText("Nama Bukti Dukung masih kosong").assertExists(); rule.onNodeWithText("Sudah terisi, jarang perlu diubah").assertDoesNotExist(); gambar("skp_nama_kosong_1_ubah")
        rule.runOnUiThread { k.rhkPilih = null }; rule.waitForIdle(); rule.onNodeWithText("Lengkapi").assertExists(); gambar("skp_nama_kosong_2_periksa")
    }
    /** Yang tampil nama foldernya, bukan alamatnya. Namanya dibaca sendiri bila foldernya dibagikan lewat link. */
    private fun namaFolderDiRhk(n: String, gelap: Boolean) {
        IsiDrive.ambil = { if ("contohAbc" in it) 200 to "<html><head><title>1. RKT dan RKO 2026</title></head><body></body></html>" else throw java.io.IOException("putus") }
        pasang(gelap); rule.runOnUiThread { k.periodePilih = t("2026-07-01") to t("2026-09-30"); k.rhkPilih = "1" to a1 }; rule.waitForIdle(); rule.mainClock.advanceTimeBy(500); tunggu { rule.onNodeWithText("1. RKT dan RKO 2026").assertExists() }
        rule.onNodeWithText("Dari Triwulan 2").assertExists(); rule.onAllNodesWithText("https://", substring = true).assertCountEquals(0); rule.onNodeWithText("Bukti Dukung di Google Drive").performScrollTo(); rule.onNodeWithText("Tempel").performScrollTo(); gambar("skp_nama_folder_$n")
        assertEquals("diingat", "1. RKT dan RKO 2026", k.namaFolder(drive + "contohAbc")); rule.onNodeWithText("Keterangan Bukti").performScrollTo().performClick(); rule.waitForIdle(); rule.onNodeWithContentDescription("Sumber Data").performScrollTo(); gambar("skp_keterangan_bukti_$n")
        rule.onNodeWithText("1. RKT dan RKO 2026").performScrollTo().performClick(); rule.waitForIdle(); rule.onNodeWithContentDescription("Tautan bukti").assertIsFocused().performTextReplacement(drive + "folderBaru"); rule.waitForIdle()
        rule.onNodeWithContentDescription("Tautan bukti").assertExists(); assertEquals(drive + "folderBaru", k.draf.values.single().url)
        rule.onNodeWithContentDescription("Sumber Data").performScrollTo().performClick(); rule.waitForIdle(); rule.onNodeWithText("Folder Google Drive").assertExists(); rule.onNodeWithText("Tautan sudah terpasang").assertExists()
    }
    @Test fun namaFolderDiRhkTerang() = namaFolderDiRhk("terang", false)
    @Test @Config(fontScale = 1.6f) fun namaFolderDiRhkHurufBesar() = namaFolderDiRhk("huruf160", true)

    /** Mengetuk angka tidak membuat tombol utama naik turun, dan pesan singkat tidak menutupinya. */
    @Test fun bilahBawahTetap() {
        pasang(false); rule.runOnUiThread { k.periodePilih = t("2026-07-01") to t("2026-09-30") }; rule.waitForIdle()
        fun atas(s: String) = rule.onNode(hasText(s) and hasClickAction()).getUnclippedBoundsInRoot().top.value
        val a = atas("Isi 1 RHK"); rule.onNodeWithText("Pakai 12").performClick(); rule.waitForIdle(); assertEquals(a, atas("Isi 2 RHK Sekaligus"), 0.6f)
        com.penagaya.ui.PortalSnack.show("Folder terpasang di 2 RHK"); rule.waitForIdle(); gambar("skp_pesan_di_atas_bilah")
        assertTrue("pesan di atas sakelar dan tombol", rule.onNodeWithText("Folder terpasang di 2 RHK").getUnclippedBoundsInRoot().bottom < rule.onNodeWithText("OK Otomatis").getUnclippedBoundsInRoot().top)
    }
    /** Perbarui di lembar Pengumuman berupa tombol yang sama dengan di halaman depan, dan tanda bacanya rapi. */
    @Test fun lembarPengumuman() {
        assertEquals("Pemberitahuan Contoh\nSampai 31 Januari 2027, setiap hari pukul 19.00 WIB.", Skp.rapikanPengumuman("Pemberitahuan Contoh\nSampai 31  Januari 2027 , setiap hari pukul 19.00 WIB ."))
        assertEquals("Unduh PDF pukul 16.00–19.00 WIB.\nBaris – kedua", Skp.rapikanPengumuman("Unduh PDF pukul 16.00 – 19.00 WIB .\nBaris – kedua"))
        pasang(false, SkpSemua(listOf(contoh()), "Pemberitahuan Pemeliharaan Contoh\nPemeliharaan berkala berlangsung sampai 31 Januari 2027 , setiap hari pukul 19.00 WIB hingga 07.00 WIB keesokan harinya .\nSelama periode pemeliharaan, fitur unduh Excel dan PDF hanya tersedia setiap hari pukul 16.00 – 19.00 WIB ."))
        rule.waitForIdle(); val depan = rule.onNodeWithText("Perbarui").getUnclippedBoundsInRoot(); rule.onNodeWithContentDescription("Menu SKP").performClick(); rule.waitForIdle(); rule.onNodeWithText("Pengumuman e-Kinerja").performClick(); rule.waitForIdle(); gambar("skp_pengumuman")
        val lembar = rule.onNode(hasText("Perbarui") and hasAnyAncestor(isDialog())).getUnclippedBoundsInRoot(); assertEquals((depan.right - depan.left).value, (lembar.right - lembar.left).value, 0.6f); assertEquals((depan.bottom - depan.top).value, (lembar.bottom - lembar.top).value, 0.6f)
    }
    /** Pembuka tidak punya panah kembali, jadi tombol bawaan perangkat harus mengeluarkan pengguna dari SKP. */
    @Test fun pembukaKembaliBawaan() {
        ganti(SkpSemua(), hari); var keluar = 0; rule.setContent { PenagayaTheme(darkTheme = false) { val (x, h) = layar!!; SkpScreen(x, false, h) { keluar++ } } }; rule.waitForIdle()
        rule.onNodeWithText("Baca SKP 2026").assertExists(); rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }; rule.waitForIdle(); assertEquals(1, keluar)
    }
    @Test fun pembukaGelap() { pasang(true, SkpSemua()); gambar("skp_pembuka_gelap"); rule.onNodeWithText("Mulai").performClick(); rule.waitForIdle(); assertTrue(k.portal) }
    @Test @Config(fontScale = 1.6f) fun pembukaHurufBesar() { pasang(false, SkpSemua()); gambar("skp_pembuka_huruf160") }
    @Test fun tenggatDiMenuUtama() {
        val d = SkpSemua(listOf(contoh().let { c -> c.copy(periode = c.periode.map { if (it.nilai.isBlank()) it.copy(batas = t("2026-10-20")) else it }) }))
        fun m(s: String) = Skp.ringkasMenu(d, t(s))
        assertEquals("Triwulan 3 perlu dilengkapi", m("2026-10-12")); assertEquals("Triwulan 3 perlu dilengkapi, batas 7 hari lagi", m("2026-10-13")); assertEquals("Triwulan 3 perlu dilengkapi, batas besok", m("2026-10-19"))
        assertEquals("Triwulan 3 perlu dilengkapi, batas hari ini", m("2026-10-20")); assertEquals("Triwulan 3 perlu dilengkapi, batasnya sudah lewat", m("2026-10-21")); assertEquals("Periksa dan Lengkapi SKP", Skp.ringkasMenu(SkpSemua(), t("2026-10-20")))
    }
    /** Bilah di halaman Drive hanya memakai tampilan yang diizinkan RemoteViews. */
    @Test fun bilahDrive() {
        val c = RuntimeEnvironment.getApplication(); val v = android.widget.RemoteViews(c.packageName, com.penagaya.R.layout.drive_bilah).apply { setTextViewText(com.penagaya.R.id.drive_untuk, "Buka folder untuk RHK Pelayanan Konsultasi") }.apply(c, android.widget.FrameLayout(c))
        v.measure(android.view.View.MeasureSpec.makeMeasureSpec(720, android.view.View.MeasureSpec.EXACTLY), 0); v.layout(0, 0, 720, v.measuredHeight); val b = Bitmap.createBitmap(720, v.measuredHeight, Bitmap.Config.ARGB_8888); v.draw(Canvas(b)); File(out, "skp_folder_6_bilah.png").outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) }
        assertTrue(v.measuredHeight in 120..200); assertTrue(v.findViewById<android.view.View>(com.penagaya.R.id.drive_pakai).let { it.measuredHeight >= 96 && it.right <= 720 })
    }

    // ---------- Menu kotak empat ----------

    private fun menu(n: String, gelap: Boolean) {
        pasang(gelap); fun buka(s: String) { rule.onNodeWithContentDescription("Menu SKP").performClick(); rule.waitForIdle(); rule.onNodeWithText(s).performClick(); rule.waitForIdle() }
        rule.onNodeWithContentDescription("Menu SKP").performClick(); rule.waitForIdle(); listOf("1 Baru", "Belum Dibaca", "Setahun", "Nyala").forEach { rule.onNodeWithText(it).assertExists() }; gambar("skp_menu_${n}_1"); rule.onNodeWithText("Pengingat SKP").performClick(); rule.waitForIdle()
        rule.onNodeWithText("Berikutnya, 27 Desember 2026").assertExists(); gambar("skp_menu_${n}_2_pengingat"); rule.onNodeWithText("Ingatkan Batas SKP").performClick(); rule.waitForIdle(); assertFalse(SkpPengingat.aktif(rule.activity)); rule.onAllNodesWithText("Berikutnya, ", substring = true).assertCountEquals(0); rule.onNodeWithText("Ingatkan Batas SKP").performClick(); rule.onNodeWithText("Tutup").performClick(); rule.waitForIdle()
        buka("Pengumuman e-Kinerja"); rule.onNodeWithText("Dibaca hari ini, 08.47, bisa sudah berubah.").assertExists(); gambar("skp_menu_${n}_3_pengumuman"); rule.onNodeWithText("Tutup").performClick(); rule.waitForIdle()
        buka("Folder Google Drive"); gambar("skp_menu_${n}_4_folder"); rule.onNodeWithText("Tutup").performClick(); rule.waitForIdle()
        buka("Arti Istilah"); gambar("skp_menu_${n}_5_istilah"); rule.onNodeWithText("Tutup").performClick(); rule.waitForIdle()
        buka("Hapus Ringkasan"); gambar("skp_menu_${n}_6_hapus"); rule.onNodeWithText("Batal").performClick(); rule.waitForIdle()
        buka("Catatan Atasan"); gambar("skp_menu_${n}_7_catatan"); rule.onNode(hasText("Lengkapi bukti dukungnya", substring = true) and hasAnyAncestor(isDialog()) and hasClickAction()).performClick(); rule.waitForIdle(); assertEquals("2" to a2, k.rhkPilih); assertEquals("Triwulan 3", contoh().periode.first { it.awal == k.periodePilih!!.first }.nama)
    }
    @Test fun menuTerang() = menu("terang", false)
    @Test @Config(fontScale = 1.6f) fun menuHurufBesar() = menu("huruf160", true)
    @Test fun folderUtama() {
        pasang(false); rule.runOnUiThread { k.pilihFolder(rule.activity, SkpKendali.Tujuan.Utama(2026)); PilihDrive.hasil = PilihDrive.Hasil(drive + "1IndukContoh", "SKP 2026 Saya") }; rule.waitForIdle(); assertEquals(drive + "1IndukContoh", k.folderUtama(thn(2026)))
        tunggu { rule.onNodeWithText("Isinya belum terbaca, periksa internet Anda").assertExists() }; rule.onNodeWithText("SKP 2026 Saya").assertExists(); rule.onNodeWithText("Cocokkan dengan RHK").assertDoesNotExist(); gambar("skp_folder_7_utama")
        org.robolectric.Shadows.shadowOf(rule.activity).let { while (it.nextStartedActivity != null) Unit }; rule.runOnUiThread { k.pilihFolder(rule.activity, SkpKendali.Tujuan.Rhk(t("2026-07-01") to t("2026-09-30"), "1", a1)) }; assertEquals("dibuka dari Folder Utama", drive + "1IndukContoh", org.robolectric.Shadows.shadowOf(rule.activity).nextStartedActivity.dataString)
        rule.runOnUiThread { k.tujuan = null }; rule.onNodeWithText("Kosongkan").performClick(); rule.waitForIdle(); assertEquals("", k.folderUtama(thn(2026)))
    }

    // ---------- Laporan pengisian ----------

    private fun tugasIsi() = SkpTugas.Isi(t("2026-01-01"), t("2026-12-31"), t("2026-07-01"), t("2026-09-30"), listOf("1" to a1, "2" to a2, "3" to a3).flatMap { (n, x) -> listOf("Kuantitas", "Kualitas", "Waktu").flatMap { a -> listOf(SkpLangkah(n, x, a, "bukti", "Contoh", drive + "contohAbc"), SkpLangkah(n, x, a, "realisasi", "1", Skp.SUMBER)) } })
    @Test fun hitunganLaporan() {
        val g = tugasIsi(); assertEquals(18, g.langkah.size)
        SkpLaporan(g, (0..17).toSet(), emptySet(), 18).apply { assertTrue(semua); assertFalse(berhenti); assertEquals(3, rhkSelesai); assertTrue(belum.isEmpty()) }
        SkpLaporan(g, (0..17).toSet() - setOf(8, 9, 10, 11), setOf(8, 9, 10, 11), 18).apply { assertFalse(semua); assertFalse(berhenti); assertEquals(2, rhkSelesai); assertEquals(listOf("Kualitas dan Waktu, tombolnya tidak ada di e-Kinerja"), belum.map { it.keterangan }); assertEquals("2", belum[0].no) }
        SkpLaporan(g, (0..7).toSet() - 1, emptySet(), 8).apply { assertTrue(berhenti); assertEquals(0, rhkSelesai); assertEquals("yang belum dicoba cukup dihitung", listOf("Kuantitas, dilewati"), belum.map { it.keterangan }); assertEquals(g.langkah.drop(8), (sisa as SkpTugas.Isi).langkah) }
    }
    @Test fun laporanDariMesin() {
        val l = listOf(a1, a2, a3, "Terlaksananya layanan informasi")
        ujiTombol(l, setOf(a1)).laporan()!!.apply { assertEquals(3, tersimpan.size); assertFalse(berhenti); assertEquals(listOf("1"), belum.map { it.no }) }
        assertNull("berhenti sebelum ada yang tersimpan", ujiTombol(l, l.toSet()).laporan())
        ujiTombol(l, l.drop(1).toSet()).laporan()!!.apply { assertTrue(berhenti); assertEquals(setOf(0), tersimpan); assertTrue("sebabnya disebut", "tombol isian" in sebab); assertFalse("tombolnya bernama Lanjutkan", "Coba Lagi" in sebab); assertEquals(3, (sisa as SkpTugas.Isi).langkah.size) }
    }
    private fun laporan(n: String, gelap: Boolean, l: SkpLaporan) { pasang(gelap); rule.runOnUiThread { k.periodePilih = t("2026-07-01") to t("2026-09-30"); k.laporan = l }; rule.waitForIdle(); gambar(n) }
    @Test fun laporanSemua() { laporan("skp_laporan_1_semua", false, SkpLaporan(tugasIsi(), (0..17).toSet(), emptySet(), 18)); rule.onNodeWithText("Semua Tersimpan").assertExists(); rule.onNodeWithText("18 isian untuk 3 RHK").assertExists(); rule.onNodeWithText("Selesai").performClick(); rule.waitForIdle(); assertNull(k.laporan) }
    @Test fun laporanSebagian() { laporan("skp_laporan_2_sebagian", false, SkpLaporan(tugasIsi(), (0..17).toSet() - setOf(8, 9, 10, 11), setOf(8, 9, 10, 11), 18)); rule.onNodeWithText("14 dari 18 Tersimpan").assertExists(); rule.onNodeWithText("2 RHK selesai, 1 belum").assertExists(); rule.onNodeWithText("Lanjutkan").assertDoesNotExist(); rule.onNodeWithText("Tutup").assertExists() }
    @Test fun laporanBerhenti() {
        laporan("skp_laporan_3_berhenti", true, SkpLaporan(tugasIsi(), (0..7).toSet(), emptySet(), 8)); rule.onNodeWithText("Berhenti di 8 dari 18").assertExists(); rule.onNodeWithText("1 RHK selesai, 2 belum").assertExists()
        rule.onNodeWithText("Lanjutkan").performClick(); rule.waitForIdle(); assertNull(k.laporan); assertEquals(tugasIsi().langkah.drop(8), k.mesin!!.langkah); assertTrue(k.portal)
        rule.runOnUiThread { k.akhiri() }; assertNull("belum ada yang tersimpan: tidak ada laporan", k.laporan); assertNull(k.mesin)
    }
    @Test @Config(fontScale = 1.6f) fun laporanHurufBesar() { laporan("skp_laporan_4_huruf160", false, SkpLaporan(tugasIsi(), (0..5).toSet(), setOf(6, 7), 12, "Tombol isiannya disembunyikan e-Kinerja di ukuran layar ini. Coba putar layar, lalu Coba Lagi.")); rule.onNodeWithText("Lanjutkan").assertExists() }

    /** Selama mengetik, bilah bawah tidak memakan tempat. */
    @Test fun bilahSembunyiSaatMengetik() {
        pasang(false); rule.onNodeWithText("Lengkapi Sekarang").performClick(); rule.onNodeWithText("Isi 1 RHK").assertExists()
        fun papan(tinggi: Int) { rule.runOnUiThread { androidx.core.view.ViewCompat.dispatchApplyWindowInsets((rule.activity.findViewById<android.view.ViewGroup>(android.R.id.content)).getChildAt(0), androidx.core.view.WindowInsetsCompat.Builder().setInsets(androidx.core.view.WindowInsetsCompat.Type.ime(), androidx.core.graphics.Insets.of(0, 0, 0, tinggi)).setVisible(androidx.core.view.WindowInsetsCompat.Type.ime(), tinggi > 0).build()) }; rule.waitForIdle() }
        papan(600); rule.onAllNodesWithText("Isi 1 RHK").assertCountEquals(0); papan(0); rule.onNodeWithText("Isi 1 RHK").assertExists()
    }
    @Test @Config(fontScale = 1.2f) fun jalurHurufAgakBesar() { pasang(false); rule.onNodeWithText("Kurang 2").assertExists(); gambar("skp_huruf120_utama") }

    /** Kejadian nyata: keterangan kegagalan tertimpa "Membuka Triwulan 4" sesudah halamannya dibuka ulang. */
    @Test fun keteranganGagalTidakTertinggal() {
        Uji(false).apply { jalan(hal(null), 8_000) { if (it.startsWith("bukaForm")) "tidak ada" else "ok" }; assertTrue(m.manual); assertTrue("Tombolnya" in m.pesan)
            jalan(SkpHalaman("PENILAIAN", false, listOf(t("2026-01-01") to t("2026-12-31")), contoh().periode, null, emptyList(), null, ""), 2_000); jalan(hal(null), 2_000); assertFalse(m.manual); assertTrue(m.pesan.isBlank()); assertTrue("menunggu Lanjutkan", m.jeda) }
    }
    private fun alurOk(n: String, gelap: Boolean) {
        pasang(gelap); rule.onNodeWithText("Lengkapi Sekarang").performClick(); rule.onNodeWithText("OK Otomatis").performClick(); gambar("skp_ok_${n}_1_tanya")
        rule.onNodeWithText("Batal").performClick(); assertFalse(k.okOtomatis); rule.onNodeWithText("OK Otomatis").performClick(); rule.onNodeWithText("Nyalakan").performClick(); rule.waitForIdle(); assertTrue(k.okOtomatis)
        rule.onNodeWithText("OK ditekan otomatis", substring = true).assertExists(); gambar("skp_ok_${n}_2_nyala"); assertTrue("diingat", SkpKendali(RuntimeEnvironment.getApplication(), SkpSemua(), false).okOtomatis)
        rule.onNodeWithText("OK Otomatis").performClick(); rule.waitForIdle(); assertFalse(k.okOtomatis)
    }
    @Test fun okTerang() = alurOk("terang", false)
    @Test @Config(fontScale = 1.6f) fun okHurufBesar() = alurOk("huruf160", true)
    @Test fun penandaOkOtomatis() { penanda(false, listOf(tp(SkpMesin.Tahap.TERISI, i = 1).copy(otomatis = true) to isi10), 0); rule.onAllNodesWithText("OK 2/10").assertCountEquals(0); rule.onNodeWithText("Jeda").assertExists(); gambar("skp_penanda_6_otomatis") }

    // ---------- Pengingat ----------

    @Test fun isiPengingat() {
        val s = SkpSemua(listOf(contoh()))
        assertNull(SkpPengingat.pesan(s, t("2026-12-25")))
        val a = SkpPengingat.pesan(s, t("2026-12-27"))!!; assertEquals("SKP Triwulan 3 belum lengkap", a.judul); assertEquals("2 RHK Triwulan 3 belum lengkap (RKT/RKO dan Data/Bahan Bimbingan), batasnya 3 hari lagi.", a.isi)
        val b = SkpPengingat.pesan(s, t("2026-12-24"))!!; assertEquals("SKP Triwulan 4 belum dibuat", b.judul); assertEquals("Triwulan 4 berakhir 7 hari lagi.", b.isi)
        assertNull("sudah dinilai tidak ditagih", SkpPengingat.pesan(SkpSemua(listOf(contoh().copy(periode = contoh().periode.take(2)))), t("2026-09-27"))?.takeIf { "Triwulan 2" in it.isi })
        assertEquals(java.time.LocalDateTime.of(2026, 12, 27, 8, 10), SkpPengingat.berikutnya(s, java.time.LocalDateTime.of(2026, 12, 25, 11, 0)))
        assertNull(SkpPengingat.berikutnya(SkpSemua(), java.time.LocalDateTime.of(2026, 12, 25, 11, 0)))
        SkpPengingat.tampilkan(RuntimeEnvironment.getApplication(), a)
        val nm = RuntimeEnvironment.getApplication().getSystemService(android.app.NotificationManager::class.java); assertEquals("SKP Triwulan 3 belum lengkap", nm.activeNotifications.single().notification.extras.getString("android.title"))
    }


    // ---------- SKP tahun baru ----------

    private val thn27 = t("2027-01-01") to t("2027-12-31")
    private fun induk(status: String = "PERSETUJUAN", a: String = "2026-01-01", z: String = "2026-12-31", p: String = "Kuantitatif") = SkpInduk(t(a), t(z), status, p, status == "PERSETUJUAN")
    private fun data26(c: SkpTahun = berat()) = SkpSemua(listOf(c), "", listOf(c.awal to c.akhir, t("2025-01-01") to t("2025-12-31")), induk = listOf(induk()))
    private fun data27(status: String, p: String = "Kuantitatif") = data26().denganInduk(listOf(induk(status, "2027-01-01", "2027-12-31", p), induk()))

    @Test fun kapanSkpBaruDitawarkan() {
        val s = data26()
        assertNull(Skp.tahunKosong(s, hari)); assertEquals(2027, Skp.tahunKosong(s, t("2027-01-02"))); assertNull("belum pernah dibaca", Skp.tahunKosong(SkpSemua(), t("2027-01-02")))
        assertFalse("Desember belum bisa", Skp.bisaBuat(s, hari)); assertFalse(Skp.bisaBuat(s, t("2026-12-31"))); assertTrue(Skp.bisaBuat(s, t("2027-01-01"))); assertFalse("sudah dibuat", Skp.bisaBuat(data27("DRAF"), t("2027-01-02")))
        assertNull("yang masih disusun tidak dibuat lagi", Skp.tahunKosong(data27("DRAF"), t("2027-01-02"))); assertEquals(2028, Skp.tahunBuat(data27("DRAF"), t("2027-01-02")))
        assertEquals("Kuantitatif", Skp.pendekatanTerakhir(s)?.pendekatan); assertNull(Skp.pendekatanTerakhir(SkpSemua()))
        // Pindah tugas di tengah tahun: SKP berikutnya mulai sesudah yang lama berakhir
        val pindah = SkpSemua(listOf(SkpTahun(t("2026-01-01"), t("2026-06-30"), emptyList(), 1L))); assertEquals(2026, Skp.tahunBuat(pindah, t("2026-07-05"))); assertTrue(Skp.bisaBuat(pindah, t("2026-07-05"))); assertEquals(t("2026-07-01"), Skp.awalBuat(pindah, 2026))
        assertNull(Skp.salahPeriodeSkp(s, thn27.first, thn27.second)); assertNotNull("sudah ada", Skp.salahPeriodeSkp(s, t("2026-07-01"), t("2026-12-31"))); assertNotNull(Skp.salahPeriodeSkp(s, t("2027-05-01"), t("2027-04-01"))); assertNotNull(Skp.salahPeriodeSkp(s, t("2027-01-01"), t("2028-12-31")))
    }

    @Test fun skpDisusunSampaiDisetujui() {
        listOf("DRAF" to SkpInduk.Tahap.DRAF, "Pengajuan" to SkpInduk.Tahap.PENGAJUAN, "PERSETUJUAN" to SkpInduk.Tahap.SETUJU).forEach { (s, h) -> assertEquals(h, induk(s).tahap) }
        val d = data27("DRAF"); assertEquals(d, Skp.dariJson(Skp.keJson(d))); val b = d.tahun[0]; assertEquals("2027", b.nama)
        assertEquals("DRAF", Skp.disiapkan(d, b)?.status)
        val sah = d.denganInduk(listOf(induk("PERSETUJUAN", "2027-01-01", "2027-12-31"), induk())); assertNull(Skp.disiapkan(sah, b)); assertEquals(2, sah.tahun.size)
        // Rencana Aksi tahun baru boleh diusulkan dari tahun lalu, bila RHK-nya sama
        val baru = b.copy(periode = listOf(SkpPeriode(t("2027-01-01"), t("2027-03-31"), null, "", listOf(rhk("1", a1, "", url = kosong, aksi = false)))))
        assertEquals(listOf("Menyusun contoh" to "12"), Skp.usulAksi(baru, t("2027-01-01"), t("2027-03-31"), t("2027-02-01"), contoh()).map { it.aksi to it.target }); assertEquals("tanpa tahun lalu: target setahun dibagi rata", "13", Skp.usulAksi(baru, t("2027-01-01"), t("2027-03-31"), t("2027-02-01")).single().target)
    }

    @Test fun pengingatSkpBaru() {
        val s = data26(contoh()); assertEquals("SKP 2027 belum dibuat", SkpPengingat.pesan(s, t("2027-01-07"))?.judul); assertNull(SkpPengingat.pesan(s, t("2027-01-08")))
        assertEquals(java.time.LocalDate.of(2027, 1, 2), SkpPengingat.berikutnya(s, java.time.LocalDateTime.of(2026, 12, 31, 9, 0))?.toLocalDate()); assertNull(SkpPengingat.pesan(data27("DRAF"), t("2027-01-07"))?.takeIf { "2027 belum" in it.judul })
    }

    /** OK-nya tidak pernah ditekan Penagaya walau OK Otomatis menyala, dan SKP yang sudah ada tidak dibuat dobel. */
    @Test fun mesinMembuatSkp() {
        fun daftar(l: List<SkpInduk>, form: String? = null) = SkpHalaman("DAFTAR", false, l.filter { it.nilai }.map { it.awal to it.akhir }, emptyList(), null, emptyList(), form, "", induk = l)
        val js = mutableListOf<String>(); var pada = 0L; val m = SkpMesin(SkpTugas.BuatSkp(thn27.first, thn27.second, "Kualitatif"), hari, true) { _, _ -> }
        fun SkpMesin.jalan(h: SkpHalaman, lama: Long, jawab: String = "ok") { val z = pada + lama; while (pada < z) { pada += 400; val p = terima(h, pada); if (p is SkpPerintah.Js) { js += p.js; jawaban(p, if (p.js.startsWith("isi(")) jawab else "ok", pada) } } }
        m.jalan(daftar(listOf(induk())), 3_000); m.jalan(daftar(listOf(induk()), "skp"), 15_000); assertEquals(SkpMesin.Tahap.TERISI, m.tahap); assertFalse(m.akanMenekan); assertTrue(js.none { "tekanOk" in it }); assertTrue(js.last().let { "awal:'2027-01-01',akhir:'2027-12-31'" in it && "Kualitatif" in it })
        m.jalan(daftar(listOf(induk(), induk("DRAF", "2027-01-01", "2027-12-31", "Kualitatif"))), 3_000); assertEquals(SkpMesin.Tahap.SELESAI, m.tahap); assertEquals(1, m.tersimpan.size)
        js.clear(); val dua = SkpMesin(SkpTugas.BuatSkp(thn27.first, thn27.second, "Kualitatif"), hari, true) { _, _ -> }; dua.jalan(daftar(listOf(induk("DRAF", "2027-01-01", "2027-12-31"))), 5_000); assertEquals(SkpMesin.Tahap.SELESAI, dua.tahap); assertTrue("tidak membuka formulir", js.none { "form" in it })
        // Daftar pilihan yang tidak bisa diisi: diserahkan ke pengguna
        val tiga = SkpMesin(SkpTugas.BuatSkp(thn27.first, thn27.second, "Kualitatif"), hari, true) { _, _ -> }; tiga.jalan(daftar(listOf(induk())), 3_000); tiga.jalan(daftar(listOf(induk()), "skp"), 2_000, "pilih sendiri"); assertEquals("Tanggalnya sudah terisi. Pilih Pendekatan Kualitatif sendiri, lalu tekan OK", tiga.pesan)
    }

    /** Susunan RHK ke Detil SKP: RHK atasan dan OK-nya milik pengguna, yang sudah ada dilewati, dan SKP yang sudah diajukan tidak disentuh. */
    @Test fun mesinMengisiSusunan() {
        val isi = listOf("Kuantitas" to SkpIndikator("Jumlah", "4 laporan"), "Kualitas" to SkpIndikator("Mutu", "100%"), "Waktu" to SkpIndikator("Lama", "12 bulan")).toMap()
        val l = SkpSusun.langkah(listOf(SkpRencana("Tersusunnya  laporan satu", false, isi), SkpRencana("Terlaksananya rapat dua", true, isi)), mapOf("Konsekuensi" to " Satu\n\n Dua ", "Dukungan Sumber Daya" to "Ada"))
        assertEquals(listOf("rhk", "rhk") + List(6) { "indikator" } + listOf("lampiran", "lampiran"), l.map { it.jenis }); assertEquals(listOf("Utama", "Tambahan"), l.take(2).map { it.dua }); assertEquals("Satu\nDua", l.last().satu); assertEquals("Tersusunnya laporan satu", l[0].satu)
        assertEquals("tanpa indikator", 4, SkpSusun.langkah(listOf(SkpRencana("A b", false, isi), SkpRencana("A b", false, isi)), mapOf("Konsekuensi" to "x", "Dukungan Sumber Daya" to "y"), true).size); assertEquals(listOf(0, 1), SkpSusun.langkah(listOf(SkpRencana("A b", false, isi), SkpRencana("A b", false, isi)), emptyMap(), true).map { it.ulang })
        val daftar = { s: String -> SkpHalaman("DAFTAR", false, emptyList(), emptyList(), null, emptyList(), null, "", induk = listOf(induk(s, "2027-01-01", "2027-12-31"))) }
        val lamp = mutableMapOf("dukungansumberdaya" to listOf("sudah ada"), "skemapertanggungjawaban" to emptyList<String>(), "konsekuensi" to emptyList())
        fun detil(r: List<SkpRhk>, form: String? = null, atasan: String? = null, masa: Pair<LocalDate, LocalDate> = thn27) = SkpHalaman("DETIL", false, emptyList(), emptyList(), null, emptyList(), form, "", susunan = r, atasan = r.map { "b. Rasio" }, lampiran = lamp.toMap(), masa = masa, formAtasan = atasan)
        fun r(no: String, x: String, vararg a: String) = SkpRhk(no, "", x, "", false, emptyList(), a.map { SkpAspek(it, "1", emptyList(), "", "") })
        val js = mutableListOf<String>(); var pada = 0L; val m = SkpMesin(SkpTugas.Susun(thn27.first, thn27.second, l), hari, true) { _, _ -> }
        fun SkpMesin.jalan(h: SkpHalaman, lama: Long) { val z = pada + lama; while (pada < z) { pada += 400; val p = terima(h, pada); if (p is SkpPerintah.Js) { js += p.js; jawaban(p, if (p.js.startsWith("pilihAtasan")) "tunggu" else "ok", pada) } } }
        m.jalan(daftar("DRAFT"), 1_500); assertEquals("bukaDetil('2027-01-01','2027-12-31')", js.last())
        m.jalan(detil(emptyList()), 6_000); assertTrue(js.toString(), js.containsAll(listOf("sorotRhkBaru()", "formRhk()"))); js.clear()
        m.jalan(detil(emptyList(), "rhk", ""), 20_000); assertEquals(listOf("isi('rhk',{rhk:\"Tersusunnya laporan satu\",jenis:\"Utama\"})"), js); assertTrue(m.perluAtasan); assertFalse("RHK tidak pernah di-OK Penagaya", m.akanMenekan); assertEquals("Pilih RHK atasan yang sesuai, lalu tekan OK", m.pesan)
        m.jalan(detil(emptyList(), "rhk", "b. Rasio"), 1_500); assertFalse(m.perluAtasan); js.clear()
        // Bunyinya diubah pengguna di formulir: indikatornya tetap menemukan RHK itu
        val satu = r("1", "Tersusunnya laporan satu yang diubah"); m.jalan(detil(listOf(satu)), 4_000); assertEquals(1, m.indeks); assertTrue("formRhk()" in js); js.clear()
        m.jalan(detil(listOf(satu), "rhk", ""), 2_000); assertTrue(js.toString(), js.last() == "pilihAtasan(\"b. Rasio\")"); m.jalan(detil(listOf(satu), "rhk", "b. Rasio"), 1_500); assertEquals("RHK atasan disamakan dengan RHK sebelumnya. Periksa, lalu tekan OK", m.pesan); assertTrue(js.none { "tekanOk" in it }); js.clear()
        val dua = r("2", "Terlaksananya rapat dua", "Kuantitas", "Kualitas", "Waktu"); m.jalan(detil(listOf(satu, dua)), 4_000); assertEquals(2, m.indeks); assertTrue(js.toString(), "formIndikator(\"Tersusunnya laporan satu yang diubah\",0)" in js); js.clear()
        m.jalan(detil(listOf(satu, dua), "indikator"), 4_000); assertTrue(m.akanMenekan); assertEquals(1, js.count { it.startsWith("tekanOk('indikator',{aspek:\"Kuantitas\",indikator:\"Jumlah\",target:\"4 laporan\"") })
        // Sisanya sudah ada di halaman: dilewati tanpa membuka formulir; Lampiran yang sudah berisi tidak disentuh
        js.clear(); m.jalan(detil(listOf(satu.copy(aspek = dua.aspek), dua)), 12_000); assertEquals(l.lastIndex, m.indeks); assertEquals(listOf("sorotLampiran(\"Konsekuensi\")", "formLampiran(\"Konsekuensi\")"), js.filter { "mpiran" in it }); assertTrue(js.none { "formIndikator" in it })
        m.jalan(detil(listOf(satu.copy(aspek = dua.aspek), dua), "lampiran"), 4_000); lamp["konsekuensi"] = listOf("Satu", "Dua"); m.jalan(detil(listOf(satu.copy(aspek = dua.aspek), dua)), 3_000)
        assertEquals(SkpMesin.Tahap.SELESAI, m.tahap); assertEquals(l.size, m.tersimpan.size); assertTrue(m.laporan()!!.semua); assertEquals(2, m.laporan()!!.rhkSelesai)
        fun gagal(vararg h: SkpHalaman) = SkpMesin(SkpTugas.Susun(thn27.first, thn27.second, l), hari, true) { _, _ -> }.also { x -> js.clear(); h.forEach { x.jalan(it, 9_000) } }.also { assertEquals(SkpMesin.Tahap.GAGAL, it.tahap); assertTrue(js.none { j -> "form" in j }) }.pesan
        assertEquals("SKP 2027 sudah diajukan, jadi tidak bisa diisi lagi.", gagal(daftar("PENGAJUAN"))); assertEquals("SKP 2027 belum ada di e-Kinerja. Buat SKP-nya dulu.", gagal(SkpHalaman("DAFTAR", false, emptyList(), emptyList(), null, emptyList(), null, "", induk = listOf(induk()))))
        assertEquals("Detil SKP yang terbuka bukan SKP 2027. Pengisian dihentikan.", gagal(daftar("DRAF"), detil(emptyList(), masa = t("2026-01-01") to t("2026-12-31"))))
    }

    /** Dari susunan yang lengkap sampai laporannya, diperiksa teks dan tombolnya di tiap halaman. */
    private fun alurIsikan(n: String, gelap: Boolean = false) {
        pasang(gelap, data27("DRAF")); fun u(f: () -> Unit) { rule.runOnUiThread(f); rule.waitForIdle() }; u { ganti(data27("DRAF"), t("2027-01-05")) }
        rule.onNodeWithText("Mulai Menyusun").assertExists(); rule.onNodeWithText("Langkah 1 dari 5").assertExists(); rule.onNodeWithText("Terbuka sesudah langkah 1 selesai").assertExists(); rule.onAllNodesWithText("Buka Detil SKP").assertCountEquals(0); audit("isikan_${n}_0_kosong")
        val isi = mapOf("Kuantitas" to SkpIndikator("Jumlah", "12 dokumen"), "Kualitas" to SkpIndikator("Mutu", "100%"), "Waktu" to SkpIndikator("Lama", "12 bulan"))
        u { listOf(a1, a3, "Terlaksananya rapat koordinasi lintas sektor").forEachIndexed { i, x -> k.tambahRencana(2027); k.aturRencana(2027, i, SkpRencana(x, i == 2, isi)) }; k.susunKe = null }; rule.onNodeWithText("Lanjutkan Menyusun").assertExists(); rule.onNodeWithText("Lampiran belum lengkap").assertExists(); rule.onNode(hasText("Isikan ke e-Kinerja") and hasClickAction()).performScrollTo().performClick(); rule.onNodeWithText("Selesaikan langkah 1 dulu: Lampiran belum lengkap").assertExists(); assertNull("masih terkunci", k.siapIsi); audit("isikan_${n}_1_belum")
        u { SkpSusun.LAMPIRAN.forEach { k.aturLampiran(2027, it, SkpSusun.TEMPLATE_LAMPIRAN.getValue(it)) } }; rule.onNodeWithText("3 RHK dan Lampiran sudah siap").assertExists(); audit("isikan_${n}_2_siap")
        rule.onNodeWithText("3 RHK dan Lampiran lengkap").performScrollTo().performClick(); rule.waitForIdle(); audit("isikan_${n}_3_susun"); rule.onNodeWithText("Isikan ke e-Kinerja").performClick(); rule.waitForIdle()
        rule.onNodeWithText("3 RHK, 9 indikator, dan Lampiran.").assertExists(); audit("isikan_${n}_4_lembar"); rule.onNodeWithText("Mulai").performClick(); rule.waitForIdle(); val tg = k.mesin!!.tugas as SkpTugas.Susun; assertEquals(15, tg.langkah.size); assertEquals(thn27, tg.awal to tg.akhir); assertNull(k.siapIsi); assertNull(k.susunTahun)
        u { k.berhenti(); k.portal = false; k.lembar = true; k.laporan = k.catatSusun(SkpLaporan(tg, setOf(0, 1, 3, 4, 5, 6, 7, 8, 12), emptySet(), 14, "Belum tersimpan di e-Kinerja")) }; rule.onNodeWithText("RHK-nya belum masuk").assertExists(); audit("isikan_${n}_5_sebagian"); assertEquals("diperiksa lagi dari awal", tg, k.laporan!!.sisa)
        // Ditutup: sisanya tetap disebut, bisa dilanjutkan, dan yang tersimpan sebelumnya tidak hilang dari hitungan
        u { k.laporan = null }; rule.onNodeWithText("9 dari 15 isian sudah tersimpan").assertExists(); rule.onNodeWithText("6 isian belum tersimpan").assertExists(); audit("isikan_${n}_5b_sisa"); rule.onNodeWithText("Selesaikan Sisanya").performClick(); rule.waitForIdle(); rule.onNodeWithText("Lanjutkan").assertExists(); audit("isikan_${n}_5c_lembar")
        u { k.catatSusun(SkpLaporan(tg, setOf(0, 2), emptySet(), 3)) }; assertEquals(10, k.sisaSusun(2027)!!.tersimpan.size); assertEquals("tersimpan", 10, SkpKendali(RuntimeEnvironment.getApplication(), data27("DRAF"), false).sisaSusun(2027)!!.tersimpan.size)
        rule.onNodeWithText("Tandai Selesai").performScrollTo().performClick(); rule.waitForIdle(); rule.onNodeWithText("Tandai Selesai?").assertExists(); rule.onAllNodesWithText("Lanjutkan").assertCountEquals(0); audit("isikan_${n}_5d_tandai"); rule.onNodeWithText("Batal").performClick(); rule.waitForIdle(); rule.onAllNodesWithText("Tandai Selesai?").assertCountEquals(0); rule.onNodeWithText("Lanjutkan").assertExists(); u { k.siapIsi = null }; assertFalse(k.sudahDiisikan(2027))
        u { k.laporan = k.catatSusun(SkpLaporan(tg, tg.langkah.indices.toSet(), emptySet(), 15)) }; assertNull(k.sisaSusun(2027)); assertTrue(k.sudahDiisikan(2027)); rule.onNodeWithText("3 RHK, 9 indikator, dan Lampiran").assertExists(); audit("isikan_${n}_6_semua")
        u { k.laporan = null }; rule.onNodeWithText("Ajukan SKP 2027").assertExists(); rule.onNodeWithText("Semuanya sudah diisikan").assertExists(); audit("isikan_${n}_7_ajukan"); u { k.aturRencana(2027, 0, SkpRencana(a2, false, isi)) }; rule.onNodeWithText("3 RHK dan Lampiran sudah siap").assertExists(); lapor("isikan_$n")
    }
    @Test fun isikanTerang() = alurIsikan("terang")
    @Test fun isikanGelap() = alurIsikan("gelap", true)
    @Test @Config(qualifiers = "in-rID-w320dp-h568dp-notnight-xhdpi") fun isikan320() = alurIsikan("a320")
    @Test @Config(qualifiers = "in-rID-w320dp-h568dp-notnight-xhdpi", fontScale = 1.3f) fun isikan320Huruf130() = alurIsikan("a320_h130", true)
    @Test @Config(fontScale = 1.6f) fun isikanHuruf160() = alurIsikan("b360_h160")
    @Test @Config(fontScale = 2f) fun isikanHuruf200() = alurIsikan("b360_h200", true)
    @Test @Config(qualifiers = "in-rID-w780dp-h360dp-land-notnight-xhdpi") fun isikanMendatar() = alurIsikan("d780_lanskap")
    @Test @Config(qualifiers = "in-rID-w800dp-h1280dp-notnight-mdpi") fun isikanTablet() = alurIsikan("f800_tablet")

    private fun lengkapi() {
        val isi = mapOf("Kuantitas" to SkpIndikator("Jumlah", "12 dokumen"), "Kualitas" to SkpIndikator("Mutu", "100%"), "Waktu" to SkpIndikator("Lama", "12 bulan"))
        listOf(a1, a3).forEachIndexed { i, x -> k.tambahRencana(2027); k.aturRencana(2027, i, SkpRencana(x, false, isi)) }; k.susunKe = null; SkpSusun.LAMPIRAN.forEach { k.aturLampiran(2027, it, "Contoh") }
    }
    private fun alurBaru(n: String, gelap: Boolean) {
        pasang(gelap, data26()); rule.onAllNodesWithText("Siapkan").assertCountEquals(0); rule.onNodeWithContentDescription("Menu SKP").performClick(); rule.waitForIdle(); rule.onAllNodesWithText("Buat SKP 2027").assertCountEquals(0); gambar("skp_baru_${n}_0_desember")
        rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }; rule.waitForIdle()
        rule.runOnUiThread { ganti(data26(), t("2027-01-05")) }; rule.waitForIdle(); rule.onNodeWithText("Susun RHK SKP 2027").assertExists(); gambar("skp_baru_${n}_1_kosong")
        // SKP belum bisa dibuat sebelum RHK-nya tuntas: dari halaman maupun dari menu
        rule.onNode(hasText("Buat SKP") and hasClickAction()).performScrollTo().performClick(); rule.onNodeWithText("Selesaikan langkah 1 dulu: belum ada RHK").assertExists(); assertNull(k.rancangan)
        rule.onNodeWithContentDescription("Menu SKP").performClick(); rule.waitForIdle(); rule.onNodeWithText("Terkunci").assertExists(); gambar("skp_baru_${n}_1b_menu"); rule.onNodeWithText("Buat SKP 2027").performClick(); rule.waitForIdle(); assertNull(k.rancangan)
        // Jalan untuk yang mengisi sendiri, dan jalan kembalinya
        rule.onNodeWithContentDescription("Menu SKP").performClick(); rule.waitForIdle(); rule.onNodeWithText("Isi RHK Sendiri di e-Kinerja").performClick(); rule.waitForIdle(); gambar("skp_baru_${n}_1c_sendiri"); rule.onNodeWithText("Isi Sendiri").performClick(); rule.waitForIdle(); assertTrue(k.isiSendiri(2027)); rule.onNodeWithText("Langkah 2 dari 5").assertExists(); rule.onNodeWithText("Dilewati").assertExists(); rule.onNodeWithText("Anda isi sendiri").assertExists(); gambar("skp_baru_${n}_1d_langkah2")
        rule.runOnUiThread { ganti(data27("DRAF"), t("2027-01-05")) }; rule.waitForIdle(); rule.onNodeWithText("Isi RHK SKP 2027").assertExists(); rule.onNodeWithText("Buka Detil SKP").assertExists(); gambar("skp_baru_${n}_1e_isi_sendiri"); rule.onNodeWithContentDescription("Menu SKP").performClick(); rule.waitForIdle(); rule.onNodeWithText("Susun di Penagaya").performClick(); rule.waitForIdle(); rule.onNodeWithText("Mulai Menyusun").assertExists()
        // Tuntas: langsung diantar ke langkah 2, juga dari halaman Susun RHK
        rule.runOnUiThread { ganti(data26(), t("2027-01-05")); lengkapi() }; rule.waitForIdle(); rule.onNodeWithText("Langkah 2 dari 5").assertExists(); gambar("skp_baru_${n}_1f_tuntas"); rule.runOnUiThread { k.susunTahun = 2027 }; rule.waitForIdle(); rule.onNodeWithText("Langkah 1 selesai, lanjut ke langkah 2.").assertExists(); gambar("skp_baru_${n}_1g_susun"); rule.onNodeWithText("Buat SKP 2027").performClick(); rule.waitForIdle(); assertNotNull(k.rancangan); rule.runOnUiThread { k.rancangan = null }; rule.waitForIdle()
        rule.onNodeWithText("Buat Sekarang").performClick(); rule.waitForIdle(); rule.onNodeWithText("Dipakai di 2026").assertExists(); gambar("skp_baru_${n}_2_buat")
        rule.onNodeWithText("Kualitatif").performScrollTo().performClick(); assertEquals("Kualitatif", k.rancangan?.pendekatan); rule.onNodeWithText("Ubah").performScrollTo().performClick(); gambar("skp_baru_${n}_3_ubah")
        rule.runOnUiThread { k.rancangan = k.rancangan!!.copy(awal = t("2026-07-01")) }; rule.onNodeWithText("Awal dan akhirnya harus di tahun yang sama.").assertExists()
        rule.runOnUiThread { k.siapkanSkp(t("2027-01-05")) }; rule.onNode(hasText("Buat SKP") and hasClickAction() or (hasText("Buat SKP 2027") and hasClickAction())).performClick(); assertEquals(SkpTugas.BuatSkp(thn27.first, thn27.second, "Kuantitatif"), k.mesin?.tugas)
        rule.runOnUiThread { ganti(data27("DRAF"), t("2027-01-05")) }; rule.waitForIdle(); gambar("skp_baru_${n}_4_disusun"); rule.onAllNodesWithText("Salin").assertCountEquals(0); rule.onAllNodesWithText("RHK di SKP 2026").assertCountEquals(0)
        rule.onNodeWithText("Langkah 3 dari 5").assertExists()
        rule.runOnUiThread { ganti(data27("PENGAJUAN"), t("2027-01-05")) }; rule.waitForIdle(); rule.onNodeWithText("Menunggu Persetujuan").assertExists(); rule.onNodeWithText("Terbuka sesudah disetujui atasan").assertExists(); gambar("skp_baru_${n}_6_diajukan")
    }
    @Test fun baruTerang() = alurBaru("terang", false)
    @Test @Config(fontScale = 1.6f) fun baruHurufBesar() = alurBaru("huruf160", true)

    @Test fun tahunLaluTetapBisaDibuka() {
        pasang(false, data26()); rule.runOnUiThread { ganti(data26(), t("2027-01-05")) }; rule.waitForIdle(); rule.onNodeWithText("SKP 2026").performClick(); rule.waitForIdle(); rule.onNodeWithText("Tahunan (Final)").assertExists(); rule.onNodeWithText("Siapkan").performScrollTo(); gambar("skp_baru_tahun_lalu")
        rule.runOnUiThread { lengkapi() }; rule.onNodeWithContentDescription("Menu SKP").performClick(); rule.waitForIdle(); rule.onNodeWithText("Buat SKP 2027").performClick(); rule.waitForIdle(); assertEquals(thn27, k.rancangan?.let { it.awal to it.akhir })
    }

    // ---------- Menyusun RHK tahun baru ----------

    /** Susun RHK tidak menawarkan tahun yang masih jauh: sesudah SKP tahun ini diajukan, baru muncul lagi Oktober. */
    @Test fun kapanSusunRhkTampil() {
        fun ada(s: SkpSemua, h: String, n: Int = 0) = SkpSusun.tampil(s, t(h), n)
        val s27 = data27("PERSETUJUAN")
        assertTrue(ada(data26(), "2026-12-29")); assertTrue("belum dibuat", ada(data26(), "2027-01-05")); assertTrue("masih draf", ada(data27("DRAF"), "2027-02-10"))
        listOf("PENGAJUAN", "PERSETUJUAN").forEach { assertFalse(it, ada(data27(it), "2027-02-10")) }; assertFalse(ada(s27, "2027-09-30")); assertTrue(ada(s27, "2027-10-01")); assertEquals(2028, SkpSusun.tahun(s27, t("2027-10-01")))
        assertTrue("yang terlanjur disusun tetap bisa dibuka", ada(s27, "2027-02-10", 2))
        assertEquals("2026", thn(2026).namaRingkas); assertEquals("Sep–Des 2023", SkpTahun(t("2023-09-01"), t("2023-12-31"), emptyList(), 0L).namaRingkas); assertEquals("Des 2023", SkpTahun(t("2023-12-01"), t("2023-12-31"), emptyList(), 0L).namaRingkas)
    }
    private fun menuTahun(n: String, h: String, status: String, ada: Boolean) {
        val lama = t("2023-09-01") to t("2023-12-31")
        val d = if (status.isEmpty()) data26() else data27(status).let { it.copy(tahun = listOf(it.tahun[0].copy(awal = t("2027-01-01"), akhir = t("2027-12-31"))) + it.tahun) }
        pasang(false, d.copy(ada = d.ada + lama)); rule.runOnUiThread { ganti(d.copy(ada = d.ada + lama), t(h)) }; rule.waitForIdle(); rule.onNodeWithContentDescription("Menu SKP").performClick(); rule.waitForIdle()
        rule.onNodeWithText("SKP Sep–Des 2023").assertExists(); assertEquals(if (ada) 1 else 0, rule.onAllNodesWithText("Susun RHK", substring = true).fetchSemanticsNodes().size); gambar("skp_menu_tahun_$n")
    }
    @Test @Config(qualifiers = "w360dp-h800dp-xxhdpi") fun menuTahunDesember() = menuTahun("desember", "2026-12-29", "", true)
    @Test @Config(qualifiers = "w360dp-h800dp-xxhdpi") fun menuTahunMaret() = menuTahun("maret", "2027-03-01", "PERSETUJUAN", false)

    @Test fun tahunYangDisusun() {
        assertEquals("tahun ini sudah ada: tahun depan", 2027, SkpSusun.tahun(data26(), hari)); assertEquals("belum pernah dibaca, akhir tahun", 2027, SkpSusun.tahun(SkpSemua(), hari)); assertEquals(2027, SkpSusun.tahun(SkpSemua(), t("2027-02-01")))
        assertEquals("masih Draf", 2027, SkpSusun.tahun(data27("DRAF"), t("2027-01-05"))); assertEquals(2027, SkpSusun.tahun(data26(), t("2027-01-05")))
        val l = listOf(SkpRencana(a1, false, mapOf("Kuantitas" to SkpIndikator("Jumlah", "49 dokumen"), "Kualitas" to SkpIndikator("Sesuai", "100%"), "Waktu" to SkpIndikator("Lama", "12 bulan"))), SkpRencana(a3, true, mapOf("Kuantitas" to SkpIndikator("Jumlah", "5 laporan"))), SkpRencana(a2))
        val b = SkpSusun.dariJson(SkpSusun.keJson(mapOf(2027 to l))).getValue(2027); assertEquals(l[0], b[0]); assertEquals("susunan versi lama yang belum diisi mendapat indikator dari RHK-nya", SkpSusun.gantiRhk(SkpSusun.baru(), a2), b[2]); assertEquals(SkpIndikator("Jumlah", "5 laporan"), b[1].aspek("Kuantitas"))
        val ganti = SkpSusun.gantiRhk(SkpSusun.baru(), a1).let { it.copy(indikator = it.indikator + ("Kuantitas" to SkpIndikator("Jumlah naskah", "")) + ("Waktu" to SkpIndikator())) }; assertEquals("yang diganti atau dikosongkan sendiri tidak dikembalikan", listOf(ganti), SkpSusun.dariJson(SkpSusun.keJson(mapOf(2027 to listOf(ganti))))[2027])
        assertTrue("belum disentuh", SkpSusun.baru().kosong); assertFalse(SkpSusun.baru().copy(rhk = a1).kosong); assertEquals("Target belum diisi", SkpSusun.ket(SkpSusun.baru().copy(rhk = a1))); assertEquals(SkpSusun.ASPEK, SkpSusun.UMUM.keys.toList()); assertTrue(SkpSusun.UMUM.values.none { x -> listOf("RHK", "penyuluh", "bimbingan").any { it in x.lowercase() || it in x } })
         assertEquals(listOf("Setahun 49 dokumen", "Kualitas dan Waktu belum lengkap", "Indikator belum diisi"), l.map(SkpSusun::ket)); assertEquals("3 RHK, 2 belum lengkap", SkpSusun.ringkas(l, emptyMap()))
        assertEquals(emptyMap<Int, Any>(), SkpSusun.dariJson("rusak"))
    }
    /** Indikator tersusun dari bunyi RHK, untuk jabatan apa pun. */
    @Test fun indikatorDariRhk() {
        fun periksa(rhk: String, vararg h: String) = assertEquals(rhk, h.toList(), SkpSusun.ASPEK.map { SkpSusun.indikator(rhk).getValue(it) })
        periksa("Tersusunnya materi bimbingan atau penyuluhan bagi kelompok sasaran", "Jumlah materi bimbingan atau penyuluhan bagi kelompok sasaran yang disusun", "Persentase materi bimbingan atau penyuluhan yang sesuai ketentuan", "Jangka waktu penyelesaian materi bimbingan atau penyuluhan")
        periksa(" Terlaksananya  asesmen hasil belajar siswa di kelas VII. ", "Jumlah asesmen hasil belajar siswa di kelas VII yang dilaksanakan", "Persentase asesmen hasil belajar siswa yang sesuai ketentuan", "Jangka waktu penyelesaian asesmen hasil belajar siswa")
        periksa("TERSEDIANYA Laporan Barang Milik Negara", "Jumlah Laporan Barang Milik Negara yang disediakan", "Persentase Laporan Barang Milik Negara yang sesuai ketentuan", "Jangka waktu penyelesaian Laporan Barang Milik Negara")
        periksa("Penyusunan 12 laporan bulanan", "Jumlah laporan bulanan yang disusun", "Persentase laporan bulanan yang sesuai ketentuan", "Jangka waktu penyelesaian laporan bulanan")
        periksa("Melaksanakan asuhan keperawatan pada pasien rawat inap", "Jumlah asuhan keperawatan pada pasien rawat inap yang dilaksanakan", "Persentase asuhan keperawatan yang sesuai ketentuan", "Jangka waktu penyelesaian asuhan keperawatan")
        periksa("Diterbitkannya surat keputusan yang akurat", "Jumlah surat keputusan yang diterbitkan", "Persentase surat keputusan yang sesuai ketentuan", "Jangka waktu penyelesaian surat keputusan")
        listOf("", "Tersusunnya", "Tersusunnya ", "Meningkatnya kepuasan masyarakat", "Terlaksananya dan terdokumentasinya kegiatan", "Tersusun dan terlaksananya program", "Terlaksananya dengan baik upacara", "Tersusunnya a").forEach { assertEquals(it, SkpSusun.UMUM, SkpSusun.indikator(it)) }
        assertEquals("terlalu panjang untuk kolomnya", true, SkpSusun.indikator("Tersusunnya laporan pada " + "satuan kerja ".repeat(35)).values.all { it.length <= 300 })
        // Mengikuti selama diketik, dan berhenti begitu diubah pengguna
        var r = SkpSusun.baru(); "Tersusunnya laporan bulanan".indices.forEach { r = SkpSusun.gantiRhk(r, "Tersusunnya laporan bulanan".take(it + 1)) }; assertEquals(SkpSusun.indikator("Tersusunnya laporan bulanan"), r.indikator.mapValues { it.value.indikator })
        r = r.copy(indikator = r.indikator + ("Kualitas" to SkpIndikator("Kalimat sendiri", "100%")) + ("Waktu" to SkpIndikator("", "12 bulan"))); val x = SkpSusun.gantiRhk(r, "Terlaksananya rapat")
        assertEquals(listOf("Jumlah rapat yang dilaksanakan", "Kalimat sendiri", ""), SkpSusun.ASPEK.map { x.aspek(it).indikator }); assertEquals("12 bulan", x.aspek("Waktu").target); assertTrue(SkpSusun.gantiRhk(SkpSusun.gantiRhk(SkpSusun.baru(), "Tersusunnya laporan"), "").kosong)
        // Susunan dari versi sebelumnya ikut menyesuaikan
        val lama = """{"2027":[{"rhk":"Tersusunnya laporan","tambahan":false,"aspek":{"Kuantitas":{"indikator":"Jumlah hasil kerja yang diselesaikan","target":"4 laporan"},"Kualitas":{"indikator":"Persentase kesesuaian hasil kerja dengan ketentuan yang berlaku","target":"100%"},"Waktu":{"indikator":"Punya sendiri","target":""}}}]}"""
        assertEquals(listOf("Jumlah laporan yang disusun", "Persentase laporan yang sesuai ketentuan", "Punya sendiri"), SkpSusun.dariJson(lama).getValue(2027).single().let { l -> SkpSusun.ASPEK.map { l.aspek(it).indikator } })
    }
    /** Lampiran wajib: tanpa ketiga bagiannya, susunannya belum dianggap lengkap. */
    @Test fun lampiranWajib() {
        val penuh = SkpSusun.LAMPIRAN.associateWith { "Butir pertama\nButir kedua" }; val l = listOf(SkpRencana(a1, false, SkpSusun.ASPEK.associateWith { SkpIndikator("Contoh", "4 laporan") }))
        assertEquals(listOf("Dukungan Sumber Daya", "Skema Pertanggungjawaban", "Konsekuensi"), SkpSusun.LAMPIRAN)
        assertEquals(SkpSusun.LAMPIRAN, SkpSusun.TEMPLATE_LAMPIRAN.keys.toList()); assertTrue("cocok untuk semua jabatan", SkpSusun.TEMPLATE_LAMPIRAN.values.none { x -> listOf("PAI", "KUA", "penyuluh", "keagamaan").any { it in x } })
        assertEquals("Belum diisi", SkpSusun.ketLampiran(emptyMap())); assertEquals("Belum diisi", SkpSusun.ketLampiran(mapOf("Konsekuensi" to " \n "))); assertEquals("1 dari 3 bagian terisi", SkpSusun.ketLampiran(mapOf("Dukungan Sumber Daya" to "Contoh"))); assertEquals("Sudah lengkap", SkpSusun.ketLampiran(penuh))
        assertEquals("1 RHK lengkap, Lampiran belum", SkpSusun.ringkas(l, penuh - "Konsekuensi")); assertEquals("1 RHK dan Lampiran lengkap", SkpSusun.ringkas(l, penuh)); assertEquals("Belum ada RHK", SkpSusun.ringkas(emptyList(), penuh))
        assertEquals("barisnya utuh", mapOf(2027 to penuh), SkpSusun.lampiranDariJson(SkpSusun.lampiranKeJson(mapOf(2027 to penuh, 2028 to mapOf("Konsekuensi" to ""))))); assertTrue(SkpSusun.lampiranDariJson("rusak").isEmpty()); assertTrue(SkpSusun.lampiranDariJson(null).isEmpty())
    }
    private fun alurLampiran(n: String, gelap: Boolean) {
        pasang(gelap); rule.runOnUiThread { k.susunTahun = 2027 }; rule.waitForIdle(); rule.onAllNodesWithText("Lampiran").assertCountEquals(0)
        rule.runOnUiThread { listOf(a1, a3).forEachIndexed { i, x -> k.tambahRencana(2027); k.aturRencana(2027, i, SkpRencana(x, false, SkpSusun.ASPEK.associateWith { SkpIndikator("Contoh", "4 laporan") })) }; k.tutupRencana(2027) }; rule.waitForIdle()
        rule.onNodeWithText("Tinggal mengisi Lampiran.").assertExists(); gambar("skp_lampiran_${n}_1_belum"); rule.onNodeWithText("Lengkapi").performScrollTo().performClick(); rule.waitForIdle(); rule.onNodeWithText("Lampiran SKP 2027").assertExists(); gambar("skp_lampiran_${n}_2_kosong")
        rule.onNodeWithContentDescription("Dukungan Sumber Daya").performTextInput("Perangkat kerja contoh\nDukungan administrasi contoh"); rule.waitForIdle(); kembali(); assertFalse(k.susunLampiran); assertEquals("kembali ke daftar, bukan keluar", 2027, k.susunTahun)
        rule.onNodeWithText("1 dari 3 bagian terisi").performScrollTo(); gambar("skp_lampiran_${n}_3_sebagian"); rule.onNodeWithText("Lengkapi").performScrollTo().performClick(); rule.waitForIdle()
        rule.onNodeWithText("Pakai Template").performScrollTo().performClick(); rule.waitForIdle(); assertEquals("tulisan sendiri tidak tertimpa", SkpSusun.TEMPLATE_LAMPIRAN + ("Dukungan Sumber Daya" to "Perangkat kerja contoh\nDukungan administrasi contoh"), k.lampiran(2027)); rule.onAllNodesWithText("Pakai Template").assertCountEquals(0)
        rule.onNodeWithContentDescription("Skema Pertanggungjawaban").performScrollTo().performTextReplacement("Laporan bulanan"); rule.waitForIdle(); assertEquals("tetap bisa diubah", "Laporan bulanan", k.lampiran(2027)["Skema Pertanggungjawaban"]); gambar("skp_lampiran_${n}_4_terisi")
        rule.onNodeWithText("Selesai").performClick(); rule.waitForIdle(); rule.onNodeWithText("Sudah lengkap").performScrollTo(); rule.onAllNodesWithText("Lengkapi").assertCountEquals(0); rule.onAllNodesWithText("Tinggal mengisi Lampiran.").assertCountEquals(0); gambar("skp_lampiran_${n}_5_lengkap")
        assertEquals("tersimpan", k.lampiran(2027), SkpKendali(RuntimeEnvironment.getApplication(), SkpSemua(), false).lampiran(2027)); rule.runOnUiThread { k.susunUrut = true }; rule.waitForIdle(); rule.onAllNodesWithText("Lampiran").assertCountEquals(0)
        rule.runOnUiThread { k.hapusData() }; assertEquals("menghapus ringkasan tidak menghapus Lampiran", 3, k.lampiran(2027).size)
    }
    @Test fun lampiranTerang() = alurLampiran("terang", false)
    @Test @Config(fontScale = 1.6f) fun lampiranHurufBesar() = alurLampiran("huruf160", true)
    private fun kembali() { rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }; rule.waitForIdle() }
    private fun alurSusun(n: String, gelap: Boolean) {
        pasang(gelap); rule.onNodeWithContentDescription("Menu SKP").performClick(); rule.waitForIdle(); rule.onNodeWithText("Susun RHK 2027").performScrollTo().performClick(); rule.waitForIdle()
        rule.onNodeWithText("Belum Ada RHK").assertExists(); gambar("skp_susun_${n}_1_kosong")
        rule.onNodeWithText("Tambah RHK").performClick(); rule.waitForIdle(); rule.onNodeWithText("Isi Rencana Hasil Kerja dulu.").assertExists(); gambar("skp_susun_${n}_2_formulir"); rule.onAllNodesWithText("Hapus RHK Ini").assertCountEquals(0)
        kembali(); rule.onNodeWithText("Belum Ada RHK").assertExists(); assertTrue("formulir kosong tidak disimpan", k.susun(2027).isEmpty())
        rule.onNodeWithText("Tambah RHK").performClick(); rule.waitForIdle(); rule.onNodeWithContentDescription("Rencana Hasil Kerja").performTextInput(a1); rule.waitForIdle()
        listOf("Kuantitas" to "49 dokumen", "Kualitas" to "100%", "Waktu" to "12 bulan").forEach { (a, v) ->
            rule.onNodeWithText(a).performScrollTo().performClick(); rule.waitForIdle(); rule.onNodeWithContentDescription("Indikator $a").assertTextEquals(SkpSusun.indikator(a1).getValue(a)); if (a == "Kualitas") rule.onNodeWithContentDescription("Indikator $a").performTextReplacement("Contoh yang diukur"); rule.waitForIdle(); rule.onAllNodesWithText("Ikuti RHK").assertCountEquals(if (a == "Kualitas") 1 else 0); if (a == "Kualitas") { rule.onNodeWithText("Ikuti RHK").performScrollTo(); gambar("skp_susun_${n}_3b_diubah") }; rule.onNodeWithContentDescription("Target $a").performTextInput(v); rule.waitForIdle(); if (a == "Kuantitas") gambar("skp_susun_${n}_3_indikator"); rule.onNodeWithText(a).performScrollTo().performClick(); rule.waitForIdle() }
        rule.onNodeWithText("Rencana Hasil Kerja").performScrollTo(); gambar("skp_susun_${n}_4_terisi"); rule.onNodeWithText("Hapus RHK Ini").performScrollTo(); gambar("skp_susun_${n}_5_terisi_bawah"); rule.onNodeWithText("Selesai").performClick(); rule.waitForIdle()
        assertEquals("49 dokumen", k.susun(2027).single().aspek("Kuantitas").target); assertEquals(listOf(SkpSusun.indikator(a1)["Kuantitas"], "Contoh yang diukur", SkpSusun.indikator(a1)["Waktu"]), SkpSusun.ASPEK.map { k.susun(2027).single().aspek(it).indikator }); rule.onNodeWithText("Setahun 49 dokumen").assertExists()
        rule.runOnUiThread { k.tambahRencana(2027); k.aturRencana(2027, 1, SkpSusun.gantiRhk(SkpSusun.baru(), a3)); k.tutupRencana(2027); k.tambahRencana(2027); k.aturRencana(2027, 2, SkpRencana("Terlaksananya rapat koordinasi lintas sektor", true, mapOf("Kuantitas" to SkpIndikator("Jumlah rapat", "6 kali")))); k.tutupRencana(2027) }; rule.waitForIdle()
        rule.onNodeWithText("3 RHK").assertExists(); gambar("skp_susun_${n}_6_daftar"); assertEquals("tersimpan di perangkat", 3, SkpKendali(RuntimeEnvironment.getApplication(), SkpSemua(), false).susun(2027).size)
        rule.onAllNodesWithText("Lengkapi")[0].performScrollTo().performClick(); rule.waitForIdle(); assertEquals(1, k.susunKe); rule.onNodeWithText("Hapus RHK Ini").performScrollTo().performClick(); rule.waitForIdle(); rule.onNodeWithText("Hapus RHK 2?").assertExists(); gambar("skp_susun_${n}_7_hapus"); rule.onNodeWithText("Hapus").performClick(); rule.waitForIdle()
        rule.onNodeWithText("2 RHK").assertExists(); kembali(); assertNull(k.susunTahun); rule.runOnUiThread { k.hapusData() }; assertEquals("menghapus ringkasan tidak menghapus susunan", 2, k.susun(2027).size)
    }
    private fun alurUrut(n: String, gelap: Boolean) {
        pasang(gelap); rule.runOnUiThread { k.susunTahun = 2027 }; rule.waitForIdle(); rule.onAllNodesWithText("Ubah Urutan").assertCountEquals(0); rule.onNodeWithText("Tambah RHK").performClick(); rule.waitForIdle()
        rule.onNodeWithText("Tambah Lagi").assertIsNotEnabled(); listOf(a1, a3, "Terlaksananya rapat koordinasi lintas sektor").forEachIndexed { i, x ->
            rule.onNodeWithText("RHK ${i + 1}").assertExists(); rule.onNodeWithContentDescription("Rencana Hasil Kerja").performScrollTo().performTextInput(x); rule.waitForIdle(); if (i == 0) gambar("skp_urut_${n}_1_cepat")
            rule.onNodeWithText("100%").performScrollTo().performClick(); rule.onNodeWithText(if (i == 2) "3 bulan" else "12 bulan").performScrollTo().performClick(); rule.waitForIdle(); rule.onAllNodesWithText("3 bulan").assertCountEquals(0); if (i == 0) gambar("skp_urut_${n}_2_terpasang")
            rule.onNodeWithText(if (i == 2) "Selesai" else "Tambah Lagi").performClick(); rule.waitForIdle() }
        assertEquals(listOf("12 bulan", "12 bulan", "3 bulan"), k.susun(2027).map { it.aspek("Waktu").target }); assertTrue(k.susun(2027).all { it.kurang == listOf("Kuantitas") && it.aspek("Kualitas").target == "100%" }); gambar("skp_urut_${n}_3_daftar")
        rule.onNodeWithText("Ubah Urutan").performScrollTo().performClick(); rule.waitForIdle(); rule.onNodeWithText("Ubah Urutan RHK").assertExists(); rule.onNodeWithContentDescription("Naikkan RHK 1").assertIsNotEnabled(); rule.onNodeWithContentDescription("Turunkan RHK 3").assertIsNotEnabled(); gambar("skp_urut_${n}_4_urut")
        rule.onNodeWithContentDescription("Naikkan RHK 3").performScrollTo().performClick(); rule.waitForIdle(); rule.onNodeWithContentDescription("Naikkan RHK 2").performScrollTo().performClick(); rule.waitForIdle(); assertEquals(listOf("Terlaksananya rapat koordinasi lintas sektor", a1, a3), k.susun(2027).map { it.rhk }); gambar("skp_urut_${n}_5_pindah")
        rule.onNodeWithText("Selesai").performClick(); rule.waitForIdle(); rule.onNodeWithText("Tambah RHK").assertExists(); assertEquals("tersimpan", k.susun(2027), SkpKendali(RuntimeEnvironment.getApplication(), SkpSemua(), false).susun(2027))
        // Tombol kembali menutup mode urutan dulu; RHK yang bukan terakhir tidak menawarkan Tambah Lagi
        rule.runOnUiThread { k.susunUrut = true }; rule.waitForIdle(); kembali(); assertFalse(k.susunUrut); assertEquals(2027, k.susunTahun); rule.runOnUiThread { k.susunKe = 0 }; rule.waitForIdle(); rule.onAllNodesWithText("Tambah Lagi").assertCountEquals(0)
    }
    @Test fun urutTerang() = alurUrut("terang", false)
    @Test @Config(fontScale = 1.6f) fun urutHurufBesar() = alurUrut("huruf160", true)
    /** Dari edaran sampai masuk Susun RHK, diperiksa teks dan tombolnya di tiap halaman. */
    private fun alurAmbil(n: String, gelap: Boolean = false) {
        pasang(gelap); fun u(f: () -> Unit) { rule.runOnUiThread(f); rule.waitForIdle() }; fun ketuk(s: String) { rule.onNodeWithText(s).performScrollTo().performClick(); rule.waitForIdle() }
        u { k.susunTahun = 2027 }; audit("ambil_${n}_0_kosong"); rule.onNodeWithText("Ambil dari Berkas").performClick(); rule.waitForIdle(); rule.onNodeWithText("Ambil RHK dari Berkas").assertExists(); audit("ambil_${n}_1_masuk")
        u { k.ambil!!.galat = "Berkas ini format lama atau memakai kata sandi. Simpan ulang sebagai .xlsx atau .docx tanpa kata sandi." }; audit("ambil_${n}_1b_galat")
        u { k.ambil!!.terima("2027 URAIAN TUGAS CONTOH DAN MATRIK RENCANA AKSI.xlsx", BerkasTabel.baca(BerkasContoh.edaran().inputStream())) }; rule.onNodeWithText("Pilih Jenjang").assertExists(); audit("ambil_${n}_2_jenjang")
        ketuk("Jenjang Satu"); rule.onNodeWithText("0 dari 7 RHK diambil").assertExists(); audit("ambil_${n}_3_pilih"); ketuk("Pakai"); rule.onNodeWithText("Dipakai sebagai target setahun.").assertExists()
        rule.onNodeWithContentDescription("Nomor yang diambil").performScrollTo().performTextInput("1.1-1.3, 3.2, 9"); rule.waitForIdle(); rule.onNodeWithText("Nomor 9 tidak ada di daftar.").assertExists(); rule.onNodeWithText("4 dari 7 RHK diambil").assertExists(); audit("ambil_${n}_4_nomor")
        rule.onNodeWithContentDescription("Ambil RHK 2.1").performScrollTo().assertIsOff().performClick(); rule.waitForIdle(); assertEquals("1.1-2.1, 3.2", k.ambil!!.nomor); rule.onNodeWithContentDescription("Ambil RHK 1.2").performScrollTo().performClick(); rule.waitForIdle(); assertEquals("1.1, 1.3, 2.1, 3.2", k.ambil!!.nomor); audit("ambil_${n}_5_bawah")
        rule.onNodeWithText("Masukkan 4 RHK").performClick(); rule.waitForIdle(); assertNull(k.ambil); assertEquals(listOf("1.1", "1.3", "2.1", "3.2"), k.susun(2027).map { it.asal }); assertEquals(listOf("", "135 Dokumen Laporan Bimbingan", "60 Dokumen 4 Jenjang Satu", "48 Dokumen 7 Jenjang Satu"), k.susun(2027).map { it.aspek("Kuantitas").target })
        u { PortalSnack.show("4 RHK masuk ke Susun RHK") }; audit("ambil_${n}_6_susun"); rule.onNodeWithText("3 RHK belum diambil").performScrollTo(); audit("ambil_${n}_7_susun_bawah"); rule.onAllNodesWithText("Ambil dari Berkas").assertCountEquals(0)
        u { k.susunKe = 0 }; rule.onNodeWithText("Di daftar tertulis", substring = true).performScrollTo(); audit("ambil_${n}_8_catatan"); kembali()
        assertEquals("tersimpan", 7, SkpKendali(RuntimeEnvironment.getApplication(), SkpSemua(), false).daftarRhk(2027)!!.butir.size)
        ketuk("Daftar RHK dari Berkas"); rule.onNodeWithText("0 dari 3 RHK diambil").assertExists(); rule.onAllNodesWithText("Sudah ada di Susun RHK").assertCountEquals(4); audit("ambil_${n}_9_lagi"); ketuk("Ganti Daftar"); rule.onNodeWithText("Ambil RHK dari Berkas").assertExists(); kembali(); rule.onNodeWithText("Pilih RHK").assertExists(); kembali(); assertNull(k.ambil); assertEquals(2027, k.susunTahun)
        // Tempelan dengan baris yang terpotong
        u { k.bukaAmbil(2027); k.ambil!!.gantiDaftar(); k.ambil!!.teks = "1. Tersusunnya laporan triwulan\n2. Terlaksananya rapat\nkoordinasi internal\n5. Terlaksananya pelatihan contoh" }; rule.onNodeWithText("3 RHK terbaca.").assertExists(); audit("ambil_${n}_10_tempel"); rule.onNodeWithText("Lanjut").performClick(); rule.waitForIdle()
        audit("ambil_${n}_11_tempelan"); ketuk("Pisahkan"); rule.onNodeWithText("0 dari 4 RHK diambil").assertExists(); ketuk("Ambil Semua"); rule.onNodeWithText("Masukkan 4 RHK").assertExists(); ketuk("Lewati Semua"); rule.onNodeWithText("Masukkan RHK").assertIsNotEnabled()
        // Dua lembar yang sama-sama berisi RHK, lalu berkas tanpa judul yang dikenali
        u { k.ambil!!.gantiDaftar(); k.ambil!!.terima("a.xlsx", BerkasTabel.baca(BerkasContoh.edaranLama().inputStream()) + BerkasTabel.baca(BerkasContoh.edaran().inputStream())) }; rule.onNodeWithText("Pilih Lembar").assertExists(); audit("ambil_${n}_12_lembar"); kembali()
        u { k.ambil!!.terima("b.docx", BerkasTabel.baca(BerkasContoh.docx(listOf(listOf("Kode", "Kegiatan", "Keterangan"), listOf("a", "Tersusunnya laporan bulanan contoh", "Dikerjakan setiap akhir bulan"), listOf("b", "Terlaksananya rapat koordinasi contoh", "Dikerjakan setiap triwulan sekali"))).inputStream())) }; rule.onNodeWithText("Pilih Kolom RHK").assertExists(); audit("ambil_${n}_13_kolom"); ketuk("Kegiatan"); rule.onNodeWithText("0 dari 2 RHK diambil").assertExists()
        // Menghapus daftarnya: dari halaman pilih, lalu dari kartunya. RHK yang sudah diambil tetap ada
        u { k.bukaAmbil(2027) }; rule.onNodeWithText("Hapus Daftar").performClick(); rule.waitForIdle(); rule.onNodeWithText("Hapus Daftar dari Berkas?").assertExists(); audit("ambil_${n}_14_hapus"); rule.onNodeWithText("Batal").performClick(); rule.waitForIdle(); assertNotNull(k.daftarRhk(2027)); u { k.ambil = null }
        rule.onNodeWithContentDescription("Hapus daftar RHK dari berkas").performScrollTo().performClick(); rule.waitForIdle(); rule.onNodeWithText("Hapus").performClick(); rule.waitForIdle(); assertNull(k.daftarRhk(2027)); assertEquals(4, k.susun(2027).size); rule.onNodeWithText("Ambil dari Berkas").assertExists(); audit("ambil_${n}_15_bersih")
        assertNull("tersimpan", SkpKendali(RuntimeEnvironment.getApplication(), SkpSemua(), false).daftarRhk(2027))
        // Semua RHK-nya dihapus, tetapi daftarnya masih ada
        u { k.bukaAmbil(2027); k.ambil!!.teks = "1. Tersusunnya laporan triwulan\n2. Terlaksananya rapat koordinasi"; k.ambil!!.lanjutTeks(); k.ambil!!.semua(true, emptySet()); k.masukkanRencana(k.ambil!!); repeat(6) { k.hapusRencana(2027, 0) }; }; rule.onNodeWithText("Belum Ada RHK").assertExists(); audit("ambil_${n}_16_kosong_berdaftar")
        rule.onNodeWithContentDescription("Hapus daftar RHK dari berkas").performScrollTo().performClick(); rule.waitForIdle(); rule.onNodeWithText("Daftarnya bisa diambil lagi dari berkasnya.").assertExists(); rule.onNodeWithText("Hapus").performClick(); rule.waitForIdle(); rule.onNodeWithText("Ambil dari Berkas").assertExists()
        lapor("ambil_$n")
    }
    @Test fun ambilTerang() = alurAmbil("terang")
    @Test fun ambilGelap() = alurAmbil("gelap", true)
    @Test @Config(qualifiers = "in-rID-w320dp-h568dp-notnight-xhdpi") fun ambil320() = alurAmbil("a320")
    @Test @Config(qualifiers = "in-rID-w320dp-h568dp-notnight-xhdpi", fontScale = 1.3f) fun ambil320Huruf130() = alurAmbil("a320_h130", true)
    @Test @Config(fontScale = 1.6f) fun ambilHuruf160() = alurAmbil("b360_h160")
    @Test @Config(fontScale = 2f) fun ambilHuruf200() = alurAmbil("b360_h200", true)
    @Test @Config(qualifiers = "in-rID-w780dp-h360dp-land-notnight-xhdpi") fun ambilMendatar() = alurAmbil("d780_lanskap")
    @Test @Config(qualifiers = "in-rID-w800dp-h1280dp-notnight-mdpi") fun ambilTablet() = alurAmbil("f800_tablet")
    @Test fun susunTerang() = alurSusun("terang", false)
    @Test @Config(fontScale = 1.6f) fun susunHurufBesar() = alurSusun("huruf160", true)

    // ---------- Membuat folder di Drive ----------

    /** Drive tiruan: mencatat yang diminta; [putus]: permintaan ke berapa yang sambungannya terputus sesudah foldernya jadi. */
    private class DriveTiruan(var putus: Int = -1) {
        val folder = linkedMapOf<String, Pair<String, String?>>(); val izin = mutableListOf<String>(); var n = 0; val tanda = mutableMapOf<String, Pair<String, String>>(); val sampah = mutableSetOf<String>(); var seri = 0
        fun jawab(alamat: String, isi: String?, kunci: String): Pair<Int, String> {
            if (kunci == "habis") return 401 to "{}"
            if ("generateIds" in alamat) return 200 to """{"ids":[${(1..Regex("count=(\\d+)").find(alamat)!!.groupValues[1].toInt()).joinToString(",") { "\"contohId${seri + it}\"" }}]}""".also { seri += 100 }
            if ("?q=" in alamat) { val q = java.net.URLDecoder.decode(alamat, "UTF-8"); assertTrue("trashed=false" in q); val y = Regex("value='(\\w+)'").find(q)!!.groupValues[1]
                return 200 to org.json.JSONObject().put("files", org.json.JSONArray(folder.filter { (id, _) -> id !in sampah && tanda[id]?.first == y }.map { (id, f) -> org.json.JSONObject().put("id", id).put("name", f.first).put("appProperties", org.json.JSONObject().put("skp", y).put("rhk", tanda.getValue(id).second)) })).toString() }
            if (isi == null) alamat.substringAfter("/files/").substringBefore('?').let { id -> return if (id !in folder) 404 to "{}" else 200 to """{"id":"$id","trashed":${id in sampah}}""" }
            if ("/permissions" in alamat) { izin += alamat.substringAfter("/files/").substringBefore('/') + isi; return 200 to "{}" }
            val o = org.json.JSONObject(isi); val id = o.getString("id"); if (id in folder) return 409 to "{}"
            folder[id] = o.getString("name") to o.optJSONArray("parents")?.getString(0); tanda[id] = o.getJSONObject("appProperties").let { it.getString("skp") to it.getString("rhk") }; if (++n == putus) throw java.io.IOException("putus"); return 200 to "{}"
        }
    }
    /** Urutannya sama dengan di rilis: susun RHK, SKP-nya jadi, baru foldernya dibuat dari RHK itu. */
    private fun alurFolder(n: String, gelap: Boolean) {
        val d = DriveTiruan(putus = 3); FolderDrive.kirim = d::jawab; val kunci = ArrayDeque(listOf("habis", "baru", "baru", "baru")); IzinDrive.lupakan = { _, _ -> }; IzinDrive.minta = { IzinDrive.Hasil.Ada(kunci.removeFirst()) }
        pasang(gelap, SkpSemua()); rule.onAllNodesWithText("Khusus APK Uji").assertCountEquals(0)
        rule.runOnUiThread { listOf(a1, a3, "Terlaksananya rapat koordinasi lintas sektor").forEachIndexed { i, x -> k.tambahRencana(2027); k.aturRencana(2027, i, SkpRencana(x, false, mapOf("Kuantitas" to SkpIndikator("Jumlah", "49 dokumen")))) }; k.tutupRencana(2027) }; rule.waitForIdle()
        rule.onAllNodesWithText("SKP 2027").assertCountEquals(0); gambar("skp_drive_${n}_1_pembuka"); rule.runOnUiThread { k.bukaUji(2027) }; rule.waitForIdle(); rule.onNodeWithText("Uji coba dari RHK Anda").assertExists(); gambar("skp_drive_${n}_2_skp")
        rule.onNodeWithText("Lengkapi Sekarang").assertDoesNotExist(); rule.onNodeWithText("Buat Folder di Drive").assertDoesNotExist(); rule.onNodeWithText("3 RHK belum punya folder di Drive").assertExists()
        rule.onNodeWithText("Buat Folder").performClick(); rule.waitForIdle(); gambar("skp_drive_${n}_3_periksa")
        rule.onNodeWithText("2. $a3").performScrollTo().performClick(); rule.waitForIdle(); rule.onNodeWithContentDescription("Nama Folder").performTextReplacement("2. Bimluh 2027"); rule.waitForIdle(); gambar("skp_drive_${n}_4_nama")
        rule.onNodeWithText("Buat 4 Folder").performClick(); tunggu { rule.onNodeWithText("Lanjutkan").assertExists() }; rule.onNodeWithText("Tidak tersambung ke Google Drive. Periksa internet, lalu coba lagi.").assertExists(); gambar("skp_drive_${n}_5_putus")
        rule.onNodeWithText("Lanjutkan").performClick(); tunggu { rule.onNodeWithText("Bagikan ke Atasan").assertExists() }; gambar("skp_drive_${n}_6_jadi")
        assertEquals("tidak ada yang dobel", listOf("SKP 2027", "1. $a1", "2. Bimluh 2027", "3. Terlaksananya rapat koordinasi lintas sektor"), d.folder.values.map { it.first }); assertEquals(listOf(null, "contohId1", "contohId1", "contohId1"), d.folder.values.map { it.second })
        assertTrue("belum dibagikan tanpa diminta", d.izin.isEmpty()); rule.onNodeWithText("Bagikan ke Atasan").performClick(); tunggu { rule.onNodeWithText("Selesai").assertExists() }; assertEquals(1, d.izin.size); assertTrue(d.izin[0].startsWith("contohId1") && "reader" in d.izin[0] && "anyone" in d.izin[0]); gambar("skp_drive_${n}_7_dibagikan")
        rule.onNodeWithText("Selesai").performClick(); rule.waitForIdle(); rule.onNodeWithText("Lengkapi Sekarang").assertExists(); gambar("skp_drive_${n}_7b_utama"); rule.onAllNodesWithText("Buat Folder di Drive").assertCountEquals(0); assertEquals(3, k.folderRhk.size); rule.runOnUiThread { val p = k.tampil.tahun[0].periode[0]; k.periodePilih = p.awal to p.akhir }; rule.waitForIdle(); rule.onAllNodesWithText("Pilih Folder").assertCountEquals(0); gambar("skp_drive_${n}_8_triwulan")
        kembali(); kembali(); assertNull(k.contoh); assertEquals("ditandai uji coba, tidak terpakai di SKP yang sebenarnya", setOf("uji2027"), d.tanda.values.map { it.first }.toSet()); assertEquals("uji coba tidak meninggalkan apa pun", "", k.folderUtama(thn(2027))); assertTrue(k.folderRhk.isEmpty()); assertEquals("", SkpKendali(RuntimeEnvironment.getApplication(), SkpSemua(), false).folderUtama(thn(2027))); assertEquals(3, k.susun(2027).size); rule.onNodeWithText("Baca SKP 2026").assertExists()
    }
    @Test fun folderDriveTerang() = alurFolder("terang", false)
    @Test @Config(fontScale = 1.6f) fun folderDriveHurufBesar() = alurFolder("huruf160", true)
    /** Sungguhan: hanya RHK yang belum punya folder, tautannya langsung terpasang, dan Folder Utama buatan Penagaya dipakai lagi. */
    @Test fun folderDriveTerpasang() {
        val d = DriveTiruan(); FolderDrive.kirim = d::jawab; IzinDrive.minta = { IzinDrive.Hasil.Ada("baru") }; val c = baru(); pasang(false, SkpSemua(listOf(c))); val perlu = k.perluFolder(c).size; assertTrue(perlu > 0)
        rule.runOnUiThread { k.bukaFolder = true }; rule.waitForIdle(); gambar("skp_drive_dialog"); rule.onNodeWithText("Buatkan Folder untuk $perlu RHK").performScrollTo().performClick(); rule.waitForIdle()
        rule.onNodeWithText("Buat ${perlu + 1} Folder").performClick(); tunggu { rule.onNodeWithText("Bagikan ke Atasan").assertExists() }; gambar("skp_drive_terpasang")
        assertEquals(drive + "contohId1", k.folderUtama(c)); assertEquals("SKP 2026", k.namaFolder(k.folderUtama(c))); assertEquals(perlu, k.folderRhk.size); assertTrue(k.folderRhk.values.all { it.startsWith(drive + "contohId") })
        rule.runOnUiThread { k.siapkanFolder(c) }; assertEquals("dipakai lagi", "contohId1", k.folder!!.utama?.id); rule.runOnUiThread { k.siapkanFolder(c.copy(awal = t("2027-01-01"), akhir = t("2027-12-31"))) }; assertNull("tahun berikutnya punya Folder Utama sendiri", k.folder!!.utama)
    }
    private fun thn(y: Int) = SkpTahun(LocalDate.of(y, 1, 1), LocalDate.of(y, 12, 31), emptyList(), 0L)
    private fun buatFolder(f: PembuatFolder) = kotlinx.coroutines.runBlocking { try { f.buat("baru") } catch (_: FolderDrive.Galat) {} }.also { k.pasangBuatan(f) }
    /** Terputus di tengah lalu halamannya ditutup: yang sudah jadi tercatat, sisanya masih ditawarkan, dan tidak ada yang dobel. */
    @Test fun folderDriveTerputusTidakDobel() {
        val d = DriveTiruan(putus = 3); FolderDrive.kirim = d::jawab; val c = baru(); pasang(false, SkpSemua(listOf(c))); val semua = k.perluFolder(c).size; assertTrue(k.folderBelumAda(c))
        rule.runOnUiThread { k.siapkanFolder(c) }; rule.runOnUiThread { buatFolder(k.folder!!); k.folder = null }; rule.waitForIdle()
        assertEquals("folder pertama tercatat", 1, k.folderRhk.size); assertTrue("sisanya masih ditawarkan", k.folderBelumAda(c)); rule.onNodeWithText("${semua - 1} RHK belum punya folder").performScrollTo(); gambar("skp_drive_sisa")
        // Seperti sesudah aplikasi ditutup: hanya catatan di perangkat dan penanda di Drive yang tersisa
        rule.runOnUiThread { ganti(SkpSemua(listOf(c)), hari); k.siapkanFolder(c); buatFolder(k.folder!!) }; rule.waitForIdle()
        assertEquals("satu Folder Utama dan satu folder tiap RHK", semua + 1, d.folder.size); assertEquals(semua, k.folderRhk.size); assertFalse(k.folderBelumAda(c)); assertEquals(d.folder.size, d.folder.values.map { it.first }.toSet().size)
        // Ringkasan dihapus lalu dibaca lagi: folder yang sama dikenali, tidak dibuat ulang
        rule.runOnUiThread { k.hapusData(); ganti(SkpSemua(listOf(c)), hari); k.siapkanFolder(c); buatFolder(k.folder!!) }; assertEquals(semua + 1, d.folder.size); assertEquals(semua, k.folderRhk.size)
    }
    /** Folder Utama dibuang ke Sampah atau dihapus: dibuat lagi dari awal, bukan ditolak. */
    @Test fun folderDriveTerhapusDibuatLagi() {
        val d = DriveTiruan(); FolderDrive.kirim = d::jawab; val c = baru(); pasang(false, SkpSemua(listOf(c))); val semua = k.perluFolder(c); rule.runOnUiThread { k.siapkanFolder(c); buatFolder(k.folder!!) }
        val lama = k.folderRhk.values.toSet(); d.sampah += d.folder.keys.toSet(); rule.runOnUiThread { k.folder = PembuatFolder("SKP 2026", semua.take(1), c, FolderDrive.Folder("contohId1", "SKP 2026")); buatFolder(k.folder!!) }
        assertEquals("yang mati dilepas, yang baru dipasang", 1, k.folderRhk.size); assertTrue(k.folderRhk.values.none { it in lama }); assertEquals(semua.size - 1, k.tanpaFolder(c).size); assertTrue(k.folderBelumAda(c))
        rule.runOnUiThread { k.siapkanFolder(c); buatFolder(k.folder!!) }; assertEquals(semua.size, k.folderRhk.size); assertEquals("satu Folder Utama yang hidup", 1, d.tanda.count { (id, x) -> id !in d.sampah && x.second == FolderDrive.UTAMA }); assertTrue(k.tanpaFolder(c).isEmpty())
    }
    @Test fun folderUtamaTiapTahunTerpisah() {
        val app = RuntimeEnvironment.getApplication(); val c = baru(); pasang(false, SkpSemua(listOf(c))); app.getSharedPreferences("skp", 0).edit().putString("folder_utama", drive + "1IndukLama").commit()
        rule.runOnUiThread { ganti(SkpSemua(listOf(c)), hari) }; assertEquals("dari versi sebelumnya", drive + "1IndukLama", k.folderUtama(c)); assertEquals("", k.folderUtama(thn(2027)))
        val b = c.copy(awal = t("2027-01-01"), akhir = t("2027-12-31")); val r = Skp.rhkSetahun(c)[0]; fun cocok(x: SkpTahun, id: String) = k.pasangFolder(x, PencocokFolder(listOf(r), emptyList()).also { it.pilihan[r.kunci] = IsiDrive.Folder("1. Contoh", drive + id) })
        rule.runOnUiThread { cocok(c, "contohLama"); cocok(b, "contohBaru"); k.aturFolderUtama(drive + "1IndukBaru", 2027) }
        assertEquals("pasangan 2026 tetap", drive + "contohLama", k.folderCocok(c, r)); assertEquals("pasangan 2027 gugur", "", k.folderCocok(b, r)); assertEquals(drive + "1IndukLama", k.folderUtama(c)); assertEquals(drive + "1IndukBaru", SkpKendali(app, SkpSemua(listOf(c)), false).folderUtama(b))
    }
    @Test fun susunanIkutCadangan() {
        val app = RuntimeEnvironment.getApplication(); app.getSharedPreferences("skp", 0).edit().clear().commit(); assertEquals("", SkpSusun.cadangkan(app)); val a = SkpSusun.gantiRhk(SkpSusun.baru(), a1); val b = SkpSusun.gantiRhk(SkpSusun.baru(), a2)
        k = SkpKendali(app, SkpSemua(), false); k.tambahRencana(2027); k.aturRencana(2027, 0, a); val isi = SkpSusun.cadangkan(app)
        app.getSharedPreferences("skp", 0).edit().clear().commit(); SkpSusun.pulihkan(app, isi); assertEquals(listOf(a), SkpKendali(app, SkpSemua(), false).susun(2027))
        SkpSusun.pulihkan(app, SkpSusun.keJson(mapOf(2028 to listOf(b)))); SkpSusun.pulihkan(app, ""); SkpSusun.pulihkan(app, "rusak"); SkpKendali(app, SkpSemua(), false).let { assertEquals("tahun lain tidak hilang", listOf(a), it.susun(2027)); assertEquals(listOf(b), it.susun(2028)) }
        val lama = mapOf("Konsekuensi" to "Contoh"); assertEquals("", SkpSusun.cadangkanLampiran(app)); k = SkpKendali(app, SkpSemua(), false); k.aturLampiran(2027, "Konsekuensi", "Contoh"); val berkas = SkpSusun.cadangkanLampiran(app); app.getSharedPreferences("skp", 0).edit().clear().commit()
        SkpSusun.pulihkanLampiran(app, SkpSusun.lampiranKeJson(mapOf(2028 to lama))); SkpSusun.pulihkanLampiran(app, berkas); SkpSusun.pulihkanLampiran(app, ""); SkpSusun.pulihkanLampiran(app, "rusak"); SkpKendali(app, SkpSemua(), false).let { assertEquals(lama, it.lampiran(2027)); assertEquals("tahun lain tidak hilang", lama, it.lampiran(2028)) }
    }
    // ---------- Simpan PDF ke folder RHK ----------
    private fun pdfContoh() = java.io.File(RuntimeEnvironment.getApplication().cacheDir, "contoh.pdf").apply { writeText("%PDF-1.4\n" + "contoh isi ".repeat(20)) }
    /** Drive tiruan untuk berkas: [putus] = sambungan putus sesudah berkasnya sebenarnya sudah masuk. */
    private inner class BerkasTiruan(val folder: Set<String>, var putus: Boolean = false) {
        val isi = linkedMapOf<String, Pair<String, String>>(); var kirim = 0; var nomor = 0; var putusKe = 0
        fun pasang() {
            FolderDrive.kirim = { alamat, _, kunci -> when {
                kunci == "habis" -> 401 to "{}"
                "generateIds" in alamat -> 200 to """{"ids":[${(1..Regex("count=(\\d+)").find(alamat)!!.groupValues[1].toInt()).joinToString(",") { "\"berkas${++nomor}\"" }}]}"""
                "?q=" in alamat -> { val q = java.net.URLDecoder.decode(alamat, "UTF-8"); val f = Regex("'(\\w+)' in parents").find(q)!!.groupValues[1]; 200 to org.json.JSONObject().put("files", org.json.JSONArray(isi.filter { it.value.second == f }.map { org.json.JSONObject().put("id", it.key).put("name", it.value.first) })).toString() }
                else -> alamat.substringAfter("/files/").substringBefore('?').let { if (it in folder) 200 to """{"id":"$it","trashed":false}""" else 404 to "{}" }
            } }
            FolderDrive.kirimBerkas = { ket, b, _ -> val o = org.json.JSONObject(ket); val id = o.getString("id"); kirim++; assertTrue(b.length() > 0); assertEquals("application/pdf", o.getString("mimeType"))
                if (kirim == putusKe) throw java.io.IOException("putus"); if (id in isi) 409 to "{}" else { isi[id] = o.getString("name") to o.getJSONArray("parents").getString(0); if (putus) { putus = false; throw java.io.IOException("putus") }; 200 to "{}" } }
        }
    }
    private fun pasangPdf(gelap: Boolean, c: SkpTahun?, b: BerkasPdf, hari: LocalDate, milik: Map<String, String> = emptyMap(), pilihan: Map<String, String> = emptyMap(), tutup: () -> Unit = {}) {
        val app = RuntimeEnvironment.getApplication(); val x = app.getSharedPreferences("skp", 0).edit().clear()
        if (c != null) x.putString("folder_rhk", org.json.JSONObject((milik + pilihan).map { (r, id) -> "${c.awal}|$r" to drive + id }.toMap()).toString()).putStringSet("folder_milik", milik.values.map { Skp.kodeTautan(drive + it) }.toSet())
        x.commit(); k = SkpKendali(app, SkpSemua(listOfNotNull(c)), false)
        rule.setContent { com.penagaya.ui.theme.PenagayaTheme(darkTheme = gelap) { androidx.compose.foundation.layout.Box(androidx.compose.ui.Modifier.fillMaxSize().background(androidx.compose.ui.graphics.Color(if (gelap) 0xFF05090D else 0xFF6C7A85)).padding(16.dp), contentAlignment = androidx.compose.ui.Alignment.Center) { com.penagaya.ui.SimpanPdfIsi(k, b, gelap, hari, tutup) } } }; rule.waitForIdle()
    }
    private fun alurPdf(n: String, gelap: Boolean = false) {
        // FileProvider mengingat folder sementara uji sebelumnya
        androidx.core.content.FileProvider::class.java.getDeclaredField("sCache").apply { isAccessible = true }.let { (it.get(null) as MutableMap<*, *>).clear() }
        val c = baru(); val rhk = Skp.rhkSetahun(c); val milik = rhk.dropLast(1).mapIndexed { i, r -> r.kunci to "folder$i" }.toMap(); val d = BerkasTiruan(milik.values.toSet(), putus = true).also { it.pasang() }; IzinDrive.lupakan = { _, _ -> }; val kunci = ArrayDeque(listOf("habis", "baru")); IzinDrive.minta = { IzinDrive.Hasil.Ada(kunci.removeFirstOrNull() ?: "baru") }
        val b = BerkasPdf(pdfContoh(), "05 Nov 2026.pdf", "Dari e-PA", LocalDate.of(2026, 11, 5), cetak = {}); var tutup = 0
        pasangPdf(gelap, c, b, LocalDate.of(2026, 11, 6), milik, mapOf(rhk.last().kunci to "pilihanSaya")) { tutup++ }
        rule.onNodeWithText("05 Nov 2026.pdf").assertExists(); rule.onNodeWithText("Simpan di Tempat Lain").assertExists(); audit("pdf_${n}_1_awal")
        rule.onAllNodesWithText("Kirim ke Folder", substring = true).assertCountEquals(0); rule.onNodeWithText("Pilih RHK").performScrollTo().performClick(); rule.waitForIdle(); audit("pdf_${n}_2_daftar"); rule.onNodeWithText(k.nama(rhk[0])).performScrollTo().performClick(); rule.waitForIdle(); rule.onAllNodesWithText("Lewat aplikasi Drive").assertCountEquals(0); audit("pdf_${n}_3_dipilih")
        rule.onNodeWithContentDescription("Ubah nama berkas").performScrollTo().performClick(); rule.waitForIdle(); rule.onNodeWithContentDescription("Nama Berkas").performTextReplacement("05 November 2026"); rule.waitForIdle(); rule.onNodeWithText("05 November 2026.pdf").assertExists(); audit("pdf_${n}_4_nama"); rule.onNodeWithContentDescription("Selesai mengubah nama").performClick(); rule.waitForIdle()
        rule.onNodeWithText("Kirim ke Folder", substring = true).performScrollTo().performClick(); tunggu { rule.onNodeWithText("Coba Lagi").assertExists() }; rule.onNodeWithText("Tidak tersambung ke Google Drive. Periksa internet, lalu coba lagi.").assertExists(); rule.onNodeWithText("Simpan di Tempat Lain").assertExists(); audit("pdf_${n}_5_putus")
        rule.onNodeWithText("Coba Lagi").performScrollTo().performClick(); tunggu { rule.onNodeWithText("Sudah di Drive").assertExists() }; audit("pdf_${n}_6_terkirim")
        assertEquals("sekali saja walau dicoba lagi", mapOf("berkas1" to ("05 November 2026.pdf" to "folder0")), d.isi.toMap()); assertEquals(rhk[0].kunci, k.rhkKirim)
        rule.onNodeWithText("Selesai").performScrollTo().performClick(); assertEquals(1, tutup)
        rule.runOnUiThread { b.daftar[0].hasil = ""; b.tahap = BerkasPdf.Tahap.PILIH }; rule.waitForIdle(); rule.onNodeWithText(k.nama(rhk[0])).assertExists(); rule.onNodeWithText("Ganti").performScrollTo().performClick(); rule.waitForIdle(); rule.onNodeWithText(k.nama(rhk.last())).performScrollTo().performClick(); rule.waitForIdle()
        rule.onNodeWithText("Lanjut di Drive").assertExists(); rule.onNodeWithText("Lewat aplikasi Drive").assertExists(); audit("pdf_${n}_7_pilihan")
        rule.onNodeWithText("Lanjut di Drive").performScrollTo().performClick(); rule.waitForIdle(); val i = org.robolectric.Shadows.shadowOf(rule.activity).nextStartedActivity; assertEquals("com.google.android.apps.docs", i.`package`); assertEquals("application/pdf", i.type); rule.onNodeWithText("Lanjutkan di Drive").assertExists(); audit("pdf_${n}_8_dibawa"); lapor("pdf_$n")
    }
    @Test fun pdfBiasa() = alurPdf("b360")
    @Test fun pdfGelap() = alurPdf("b360_gelap", true)
    @Test @Config(qualifiers = "in-rID-w320dp-h568dp-notnight-xhdpi") fun pdf320() = alurPdf("a320")
    @Test @Config(qualifiers = "in-rID-w320dp-h568dp-notnight-xhdpi", fontScale = 1.3f) fun pdf320Huruf130() = alurPdf("a320_h130", true)
    @Test @Config(fontScale = 1.6f) fun pdfHuruf160() = alurPdf("b360_h160")
    @Test @Config(fontScale = 2f) fun pdfHuruf200() = alurPdf("b360_h200", true)
    @Test @Config(qualifiers = "in-rID-w780dp-h360dp-land-notnight-xhdpi") fun pdfMendatar() = alurPdf("d780_lanskap")
    @Test @Config(qualifiers = "in-rID-w800dp-h1280dp-notnight-mdpi") fun pdfTablet() = alurPdf("f800_tablet")
    /** Beberapa PDF sekaligus: terputus di tengah, dilanjutkan tanpa dobel, lalu terhitung di RHK-nya. */
    private fun alurBanyakPdf(n: String, gelap: Boolean = false) {
        val c = baru(); val rhk = Skp.rhkSetahun(c); val milik = rhk.mapIndexed { i, r -> r.kunci to "folder$i" }.toMap(); val d = BerkasTiruan(milik.values.toSet()).also { it.pasang(); it.putusKe = 3 }; IzinDrive.minta = { IzinDrive.Hasil.Ada("baru") }
        val b = BerkasPdf(listOf("05 November 2026", "Undangan rapat koordinasi lintas sektor", "12 November 2026", "12 November 2026", "20 November 2026", "Salah pilih").map { SatuPdf(pdfContoh(), it, null) }, "Dibagikan ke Penagaya")
        pasangPdf(gelap, c, b, LocalDate.of(2026, 11, 21), milik); rule.onNodeWithText("Simpan 6 PDF").assertExists(); rule.onNodeWithText("Salah pilih.pdf").assertDoesNotExist(); audit("pdfb_${n}_1_awal")
        rule.onNodeWithText("Lihat 3 Lainnya").performScrollTo().performClick(); rule.waitForIdle(); rule.onAllNodesWithContentDescription("Ubah nama berkas")[5].performScrollTo().performClick(); rule.waitForIdle(); audit("pdfb_${n}_2_ubah"); rule.onNodeWithText("Keluarkan").performScrollTo().performClick(); rule.waitForIdle(); rule.onNodeWithText("Simpan 5 PDF").assertExists()
        rule.onNodeWithText("Pilih RHK").performScrollTo().performClick(); rule.waitForIdle(); rule.onNodeWithText(k.nama(rhk[1])).performScrollTo().performClick(); rule.waitForIdle()
        rule.onNodeWithText("Kirim ke Folder", substring = true).performScrollTo().performClick(); tunggu { rule.onNodeWithText("Coba Lagi").assertExists() }; rule.onNodeWithText("2 dari 5 PDF sudah masuk.", substring = true).assertExists(); rule.onAllNodesWithText("Ganti").assertCountEquals(0); audit("pdfb_${n}_3_putus")
        rule.onNodeWithText("Coba Lagi").performScrollTo().performClick(); tunggu { rule.onNodeWithText("Sudah di Drive").assertExists() }; rule.onNodeWithText("5 PDF masuk ke folder", substring = true).assertExists(); audit("pdfb_${n}_4_terkirim"); lapor("pdfb_$n")
        assertEquals(listOf("05 November 2026.pdf", "Undangan rapat koordinasi lintas sektor.pdf", "12 November 2026.pdf", "12 November 2026 (2).pdf", "20 November 2026.pdf"), d.isi.values.map { it.first }); assertEquals(setOf("folder1"), d.isi.values.map { it.second }.toSet())
    }
    @Test fun pdfBanyakBiasa() = alurBanyakPdf("b360")
    @Test @Config(qualifiers = "in-rID-w320dp-h568dp-notnight-xhdpi", fontScale = 1.3f) fun pdfBanyak320Huruf130() = alurBanyakPdf("a320_h130", true)
    @Test @Config(fontScale = 2f) fun pdfBanyakHuruf200() = alurBanyakPdf("b360_h200")
    @Test @Config(qualifiers = "in-rID-w780dp-h360dp-land-notnight-xhdpi") fun pdfBanyakMendatar() = alurBanyakPdf("d780_lanskap")
    @Test @Config(qualifiers = "in-rID-w800dp-h1280dp-notnight-mdpi") fun pdfBanyakTablet() = alurBanyakPdf("f800_tablet")

    /** Bentuk isi satu folder bukti dukung; nama berkasnya meniru cara orang menamainya, alamatnya karangan. */
    private fun isiFolder(kode: String, berkas: List<Pair<String, String>>, folder: List<String> = emptyList()) = "<html><head><title>x</title></head><body>" + folder.mapIndexed { i, n -> """<div class="flip-entry"><div class="flip-entry-info"><a href="https://drive.google.com/drive/folders/${kode}Sub$i" target="_blank"><div class="flip-entry-title">$n</div></a></div><div class="flip-entry-last-modified"><div>4/13/26</div></div></div>""" }.joinToString("") +
        berkas.mapIndexed { i, (n, u) -> """<div class="flip-entry"><div class="flip-entry-info"><a href="${if (n.endsWith(".pptx")) "https://docs.google.com/presentation/d/${kode}Berkas$i/edit" else "https://drive.google.com/file/d/${kode}Berkas$i/view?usp=drive_web"}" target="_blank"><div class="flip-entry-thumb"></div><div class="flip-entry-title">$n</div></a></div><div class="flip-entry-last-modified"><div>$u</div></div></div>""" }.joinToString("") + "</body></html>"
    private fun hitunganBukti(n: String, gelap: Boolean = false) {
        val c = baru(); val rhk = Skp.rhkSetahun(c); val app = RuntimeEnvironment.getApplication(); java.io.File(app.noBackupFilesDir, "bukti_drive.json").delete(); var ambil = 0; var mati = false
        val halaman = mutableMapOf(
            "folderNol" to (200 to isiFolder("folderNol", listOf("1-12-26.pdf" to "12/26/26", "Bukti_Dukung_05012026.pdf" to "7/19/26", "IMG_20260209_101500.jpg" to "7/19/26", "Video kegiatan.mp4" to "2/3/26", "Materi 3 Maret 2026.pptx" to "7/19/26", "Foto tanpa tanggal.png" to ""), listOf("Triwulan 2"))),
            "folderNolSub0" to (200 to isiFolder("folderNolSub0", listOf("Daftar hadir.jpg" to "7/19/26", "Bukti_Dukung_02032026 (1).pdf" to "7/19/26"))),
            "folderSatu" to (200 to isiFolder("folderSatu", emptyList())), "folderDua" to (401 to ""))
        IsiDrive.ambil = { a -> ambil++; if (mati) throw java.io.IOException("putus"); assertTrue("bahasanya ditetapkan supaya tanggalnya pasti", a.endsWith("&hl=en")); halaman[a.substringAfter("id=").substringBefore('&')] ?: (500 to "") }
        pasang(gelap, SkpSemua(listOf(c))); app.getSharedPreferences("skp", 0).edit().putString("folder_rhk", org.json.JSONObject(listOf("folderNol", "folderSatu", "folderDua", "folderGagal").mapIndexed { i, f -> "${c.awal}|${rhk[i].kunci}" to drive + f }.toMap()).toString()).commit()
        rule.runOnUiThread { ganti(SkpSemua(listOf(c)), t("2026-05-20")) }; rule.waitForIdle(); assertNull("belum dibaca, jadi tidak ditulis nol", k.jumlahBukti(c, rhk[0])); val p = c.periode[0]
        rule.runOnUiThread { k.periodePilih = p.awal to p.akhir }; tunggu { rule.onNodeWithText("5 berkas Triwulan 1").assertExists() }; rule.onNodeWithText("Belum ada berkas Triwulan 1").assertExists(); tunggu { rule.onNodeWithText("Foldernya belum bisa dibuka lewat link").assertExists() }; rule.onAllNodesWithText("dikenali dari tanggal di namanya", substring = true).assertCountEquals(1); audit("bukti_${n}_1_triwulan")
        assertEquals("semua format dan isi subfolder", 8, k.jumlahBukti(c, rhk[0])); assertEquals(0, k.jumlahBukti(c, rhk[1])); assertNull(k.jumlahBukti(c, rhk[2])); assertTrue(k.buktiTertutup(c, rhk[2])); assertNull("gagal dibaca: tidak diketahui", k.jumlahBukti(c, rhk[3])); assertFalse(k.buktiTertutup(c, rhk[3]))
        assertEquals("subfolder Triwulan 2 berlaku untuk nama tanpa tanggal", 1, k.jumlahBukti(c, rhk[0], t("2026-04-01"), t("2026-06-30"))); assertEquals(1, k.jumlahBukti(c, rhk[0], t("2026-10-01"), t("2026-12-31"))); assertEquals("periode tahunan: semuanya", 8, k.jumlahBukti(c, rhk[0], c.awal, c.akhir))
        rule.runOnUiThread { k.periodePilih = null }; rule.waitForIdle(); val dulu = ambil; rule.onNodeWithText("Rincian RHK").performScrollTo().performClick(); tunggu { rule.onNodeWithText("8 berkas di Drive").assertExists() }; rule.onNodeWithText("Belum ada berkas di Drive").assertExists(); audit("bukti_${n}_2_rincian"); assertTrue("yang baru dibaca tidak dibaca ulang", ambil - dulu <= 1)
        rule.onNodeWithText(k.nama(rhk[0])).performScrollTo().performClick(); rule.waitForIdle(); listOf("Triwulan 1: 5 berkas", "Triwulan 2: 1 berkas", "Lainnya: 2 berkas").forEach { rule.onNodeWithText(it).assertExists() }; audit("bukti_${n}_3_rinci"); lapor("bukti_$n")
        // Tanpa internet: hitungan terakhir tetap tampil, juga sesudah aplikasi dibuka lagi
        mati = true; kotlinx.coroutines.runBlocking { k.segarkanBukti(c, semua = true) }; assertEquals(8, k.jumlahBukti(c, rhk[0])); val baru = SkpKendali(app, SkpSemua(listOf(c)), false); assertEquals(8, baru.jumlahBukti(c, rhk[0])); assertEquals(5, baru.jumlahBukti(c, rhk[0], p.awal, p.akhir)); assertTrue(baru.buktiTertutup(c, rhk[2]))
        mati = false; halaman["folderNol"] = 200 to isiFolder("folderNol", listOf("1-12-26.pdf" to "12/26/26")); kotlinx.coroutines.runBlocking { k.segarkanBukti(c, semua = true) }; assertEquals("yang dihapus di Drive tidak dihitung lagi", 1, k.jumlahBukti(c, rhk[0]))
        // Ganti HP: pasangan folder ikut cadangan, yang sudah ada di HP baru tidak tertimpa
        app.getSharedPreferences("skp", 0).edit().putStringSet("folder_milik", setOf(Skp.kodeTautan(drive + "folderNol"))).commit(); val isi = SkpSusun.cadangkanFolder(app); app.getSharedPreferences("skp", 0).edit().clear().commit(); assertEquals("", SkpSusun.cadangkanFolder(app)); assertNull(SkpKendali(app, SkpSemua(listOf(c)), false).folderKirim(c, rhk[0]))
        app.getSharedPreferences("skp", 0).edit().putString("folder_rhk", org.json.JSONObject(mapOf("${c.awal}|${rhk[1].kunci}" to drive + "baruDiHp")).toString()).commit(); SkpSusun.pulihkanFolder(app, isi); SkpSusun.pulihkanFolder(app, "")
        SkpKendali(app, SkpSemua(listOf(c)), false).let { x -> assertEquals("folderNol", x.folderKirim(c, rhk[0])); assertEquals(drive + "baruDiHp", x.folderCocok(c, rhk[1])); assertEquals(drive + "folderDua", x.folderCocok(c, rhk[2])); assertNull(x.folderKirim(c, rhk[2])) }
    }
    @Test fun tanggalBerkasDikenali() {
        fun baca(s: String) = TanggalBerkas.nama(s, 2026)?.toString()
        mapOf("1-12-26.pdf" to "2026-12-01", "Bukti_Dukung_01042026.pdf" to "2026-04-01", "Bukti_Dukung_03032026~1.pdf" to "2026-03-03", "Bukti_Dukung_10032026 (1).pdf" to "2026-03-10", "Bukti_Dukung_20122026-2.pdf" to "2026-12-20", "Screenshot_2026-04-14-13-28-53-139_com.contoh.android-edit.jpg" to "2026-04-14", "IMG_20260105_093000.jpg" to "2026-01-05", "VID-20261231-WA0001.mp4" to "2026-12-31",
            "05 Januari 2026.pdf" to "2026-01-05", "24 Des 2026 (2).pdf" to "2026-12-24", "RKO Februari 2026.docx" to "2026-02-01", "RKO_Agustus.pdf" to "2026-08-01", "7 Mei.jpg" to "2026-05-07", "31-2-26.pdf" to null, "Undangan rapat.pdf" to null, "Materi marhaban.pptx" to null, "1250 berkas.pdf" to null).forEach { (s, h) -> assertEquals(s, h, baca(s)) }
        fun folder(s: String) = TanggalBerkas.folder(s, 2026)?.toString()
        assertEquals("2026-04-01", folder("TW II")); assertEquals("2026-10-01", folder("Triwulan 4")); assertEquals("2025-07-01", folder("TW 3 2025")); assertEquals("2026-03-01", folder("Maret")); assertNull(folder("Foto"))
        val h = t("2026-05-20"); fun ubah(s: String) = TanggalBerkas.diubah(s, h)?.toString()
        assertEquals("2026-04-13", ubah("4/13/26")); assertEquals("2026-04-14", ubah("14/4/26")); assertEquals("2026-04-13", ubah("Apr 13")); assertEquals("2025-12-30", ubah("Dec 30")); assertEquals("2026-05-20", ubah("9:36 AM")); assertNull(ubah(""))
    }
    @Test fun buktiBiasa() = hitunganBukti("b360")
    @Test fun buktiGelap() = hitunganBukti("b360_gelap", true)
    @Test @Config(qualifiers = "in-rID-w320dp-h568dp-notnight-xhdpi", fontScale = 1.3f) fun bukti320Huruf130() = hitunganBukti("a320_h130", true)
    @Test @Config(fontScale = 2f) fun buktiHuruf200() = hitunganBukti("b360_h200")
    @Test @Config(qualifiers = "in-rID-w800dp-h1280dp-notnight-mdpi") fun buktiTablet() = hitunganBukti("f800_tablet")
    /** Tanggal kegiatannya di tahun yang belum punya RHK: diberi tahu, dan RHK terakhir tidak dipilihkan. */
    @Test fun pdfTahunLain() {
        val c = baru(); val r = Skp.rhkSetahun(c)[0]; val b = BerkasPdf(pdfContoh(), "05 Januari 2027", "Dari Bukti Dukung", LocalDate.of(2027, 1, 5), dilihat = true); pasangPdf(false, c, b, LocalDate.of(2027, 1, 5), mapOf(r.kunci to "f"))
        rule.runOnUiThread { k.ingatKirim(r) }; rule.onNodeWithText("tetapi SKP 2027 belum punya RHK di Penagaya", substring = true).assertExists(); rule.onNodeWithText("Pilih RHK").assertExists(); rule.onAllNodesWithText("Lihat Isinya").assertCountEquals(0); audit("pdf_tahun_lain"); lapor("pdf_tahun_lain")
    }
    /** Tanpa tanggal di namanya: tidak disebut kegiatan hari ini, dan RHK terakhir baru dipilihkan bila SKP-nya tahun berjalan. */
    @Test fun pdfTanpaTanggal() {
        val c = baru(); pasangPdf(false, c, BerkasPdf(pdfContoh(), "Undangan.pdf", "Dibagikan ke Penagaya", null), LocalDate.of(2027, 1, 5))
        rule.onNodeWithText("Nama berkasnya tidak memuat tanggal kegiatan. Pastikan kegiatannya termasuk SKP ${SimpanPdf.tahun(SkpSemua(listOf(c)), LocalDate.of(2027, 1, 5))!!.nama}.").assertExists(); rule.onAllNodesWithText("Kegiatannya", substring = true).assertCountEquals(0); rule.onNodeWithText("Pilih RHK").assertExists(); audit("pdf_tanpa_tanggal"); lapor("pdf_tanpa_tanggal")
    }
    @Test fun pdfTanpaTanggalTahunBerjalan() { pasangPdf(false, baru(), BerkasPdf(pdfContoh(), "Undangan.pdf", "Dibagikan ke Penagaya", null), LocalDate.of(2026, 11, 21)); rule.onNodeWithText("Pilih RHK").assertExists(); rule.onAllNodesWithText("tidak memuat tanggal", substring = true).assertCountEquals(0) }
    @Test fun pdfTanpaRhk() { pasangPdf(false, null, BerkasPdf(pdfContoh(), "Undangan.pdf", "Dibagikan ke Penagaya", null), hari); rule.onNodeWithText("Simpan di Tempat Lain").assertExists(); rule.onNodeWithText("RHK Anda belum terbaca", substring = true).assertExists(); audit("pdf_tanpa_rhk"); lapor("pdf_tanpa_rhk") }
    /** Foldernya sudah dihapus di Drive, dan dua kegiatan di tanggal yang sama. */
    @Test fun pdfFolderHilangDanNamaSama() {
        val d = BerkasTiruan(setOf("ada")).also { it.pasang() }; fun kirim(n: String, f: String) = BerkasPdf(pdfContoh(), n, "", null).let { b -> kotlinx.coroutines.runBlocking { try { b.kirim("baru", f); b.daftar[0].hasil } catch (e: FolderDrive.Galat) { e.message } } }
        assertTrue(kirim("05 Jan 2027", "hilang")!!.startsWith("Folder RHK ini tidak ditemukan")); assertEquals(0, d.kirim); assertEquals("05 Jan 2027.pdf", kirim("05 Jan 2027", "ada")); assertEquals("05 Jan 2027 (2).pdf", kirim("05 Jan 2027.pdf", "ada")); assertEquals("05 Jan 2027 (3).pdf", kirim("05 Jan 2027", "ada")); assertEquals(3, d.isi.size)
        assertEquals("Rapat 5 1 2027", SimpanPdf.rapikan(" Rapat 5/1/2027.PDF ")); assertEquals("", SimpanPdf.rapikan(".pdf")); assertEquals(LocalDate.of(2027, 1, 5), NamaPdfEpa.tanggal("05 Jan 2027 (2).pdf")); assertNull(NamaPdfEpa.tanggal("Undangan rapat.pdf"))
    }
    @Test fun pdfDibagikan() {
        val app = RuntimeEnvironment.getApplication(); val b = SimpanPdf.terima(app, listOf(android.net.Uri.fromFile(pdfContoh()))); assertNotNull(b); assertTrue(b!!.daftar.single().isi.exists())
        val palsu = java.io.File(app.cacheDir, "palsu.pdf").apply { writeText("<html>bukan pdf, tetapi bernama pdf</html>") }; assertNull(SimpanPdf.terima(app, listOf(android.net.Uri.fromFile(palsu))))
        assertEquals("yang bukan PDF dilewati", listOf("contoh.pdf"), SimpanPdf.terima(app, listOf(palsu, pdfContoh()).map { android.net.Uri.fromFile(it) })!!.daftar.map { it.namaBerkas })
    }
    /** Kebiasaan foldernya ditanyakan sebelum dibuat; yang berbeda tiap triwulan tidak dibuatkan dan tidak ditagih lagi. */
    private fun pilihKebiasaan(n: String, gelap: Boolean = false) {
        val c = baru(); pasang(gelap, SkpSemua(listOf(c))); assertTrue(k.folderBelumAda(c)); rule.runOnUiThread { k.siapkanFolder(c) }; rule.waitForIdle(); rule.onNodeWithText("Satu Folder untuk Setahun").assertIsSelected(); audit("biasa_${n}_1_setahun")
        rule.onNodeWithText("Folder Berbeda Tiap Triwulan").performScrollTo().performClick(); rule.waitForIdle(); rule.onAllNodesWithText("Folder RHK").assertCountEquals(0); audit("biasa_${n}_2_triwulan"); rule.onNodeWithText("Pakai Pilihan Ini").performClick(); rule.waitForIdle()
        assertNull(k.folder); assertEquals(false, k.folderPilihan); assertFalse("tidak ditagih lagi", k.folderBelumAda(c)); rule.onAllNodesWithText("Buat Folder Dulu").assertCountEquals(0); val p = c.periode.last { x -> x.rhk.orEmpty().isNotEmpty() }; rule.runOnUiThread { k.periodePilih = p.awal to p.akhir }; rule.waitForIdle(); audit("biasa_${n}_3_periode")
        rule.runOnUiThread { k.periodePilih = null; k.bukaFolder = true }; rule.waitForIdle(); rule.onNodeWithText("Folder Berbeda Tiap Triwulan").assertIsSelected(); rule.onAllNodesWithText("Buatkan Folder", substring = true).assertCountEquals(0); audit("biasa_${n}_4_lembar"); lapor("biasa_$n")
    }
    @Test fun biasaTerang() = pilihKebiasaan("terang")
    @Test fun biasaGelap() = pilihKebiasaan("gelap", true)
    @Test @Config(qualifiers = "in-rID-w320dp-h568dp-notnight-xhdpi", fontScale = 1.3f) fun biasa320() = pilihKebiasaan("a320_h130")
    @Test @Config(fontScale = 2f) fun biasaHuruf200() = pilihKebiasaan("b360_h200")
    @Test @Config(qualifiers = "in-rID-w780dp-h360dp-land-notnight-xhdpi") fun biasaMendatar() = pilihKebiasaan("d780_lanskap")
    @Test fun folderDriveDitolak() {
        IzinDrive.minta = { IzinDrive.Hasil.Gagal("Izin Google belum diberikan.") }; val c = baru(); pasang(false, SkpSemua(listOf(c))); val tulisan = "Buat ${k.perluFolder(c).size + 1} Folder"; rule.runOnUiThread { k.siapkanFolder(c) }; rule.waitForIdle(); rule.onNodeWithText(tulisan).performClick(); tunggu { rule.onNodeWithText("Izin Google belum diberikan.").assertExists() }
        rule.onNodeWithText(tulisan).assertExists(); kembali(); assertNull(k.folder)
        assertEquals("3. Terlaksananya rapat", FolderDrive.nama(SkpRhk("3.", "", " Terlaksananya \n rapat. ", "", false, emptyList(), emptyList())))
    }

    private fun kualitatif(isi: String = "") = SkpRhk("1", "Utama", a1, "Menyusun contoh", true, listOf("Tersusun tepat waktu"), listOf(
        SkpAspek("Indikator 1", "Rencana kerja tersusun lengkap dan disetujui paling lambat akhir triwulan", emptyList(), isi, if (isi.isBlank()) "" else Skp.SUMBER), SkpAspek("Indikator 2", "Rencana kerja dipakai seluruh kelompok sasaran", emptyList(), isi, if (isi.isBlank()) "" else Skp.SUMBER)))
    @Test fun rhkKualitatif() {
        val c = contoh().copy(periode = listOf(SkpPeriode(t("2026-01-01"), t("2026-03-31"), t("2026-12-30"), "", listOf(kualitatif())))); val p = c.periode[0]; val r = p.rhk!![0]
        assertTrue(Skp.kualitatif(r)); assertFalse(Skp.kualitatif(contoh().periode[0].rhk!![0])); assertNull("uraian tidak dikarang", Skp.usul(c, p, r, r.aspek[0]))
        pasang(false, SkpSemua(listOf(c))); rule.runOnUiThread { k.periodePilih = p.awal to p.akhir }; gambar("skp_kualitatif_1_isi"); rule.runOnUiThread { k.rhkPilih = r.no to r.rhk }; rule.waitForIdle(); rule.onNodeWithText("Rencana kerja dipakai seluruh kelompok sasaran").assertExists()
        rule.onNodeWithContentDescription("Realisasi Indikator 2").performScrollTo().performTextInput("Rencana kerja sudah dipakai oleh delapan kelompok sasaran di wilayah binaan contoh"); gambar("skp_kualitatif_2_rhk")
        val i = k.draf.values.single(); assertEquals(listOf("tautan Bukti Dukung", "Indikator 1"), Skp.menunggu(p, r, i))
    }

    // ---------- Tampilan ----------

    private fun gambar(nama: String) {
        rule.waitForIdle()
        rule.runOnUiThread {
            val main = rule.activity.window.decorView; val bmp = Bitmap.createBitmap(main.width, main.height, Bitmap.Config.ARGB_8888); val c = Canvas(bmp)
            val g = Class.forName("android.view.WindowManagerGlobal"); val inst = g.getMethod("getInstance").invoke(null)
            @Suppress("UNCHECKED_CAST") val akar = (g.getDeclaredField("mViews").apply { isAccessible = true }.get(inst) as List<android.view.View>)
            for ((n, v) in akar.withIndex()) { if (n == 1) c.drawColor(0x66000000); val l = IntArray(2); v.getLocationOnScreen(l); c.save(); c.translate(l[0].toFloat(), l[1].toFloat()); v.draw(c); c.restore() }
            File(out, "$nama.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
    }
    private lateinit var k: SkpKendali
    @org.junit.Before fun bersih() { IsiDrive.ambil = { 500 to "" }; val c = PortalSnack::class.java.getDeclaredMethod("setMessage", String::class.java); c.isAccessible = true; c.invoke(PortalSnack, null as String?) }
    private fun pasang(gelap: Boolean, data: SkpSemua = SkpSemua(listOf(contoh().let { c -> c.copy(periode = c.periode.map { p -> p.copy(rhk = p.rhk!!.map { r -> if (r.no == "2" && p.nilai.isBlank()) r.copy(aspek = r.aspek.map { it.copy(catatan = "Lengkapi bukti dukungnya") }) else r }) }) }), "Pemberitahuan contoh. Pemeliharaan berkala setiap hari pukul 19.00 WIB.", listOf(t("2026-01-01") to t("2026-12-31"), t("2025-01-01") to t("2025-12-31")))) {
        RuntimeEnvironment.getApplication().getSharedPreferences("skp", 0).edit().clear().commit()
        ganti(data, hari)
        rule.setContent { PenagayaTheme(darkTheme = gelap) { val (x, h) = layar!!; androidx.compose.runtime.key(x) { SkpScreen(x, gelap, h) {} } } }
    }
    private var layar by androidx.compose.runtime.mutableStateOf<Pair<SkpKendali, LocalDate>?>(null)
    /** Isi dan tanggal halaman SKP yang sedang tampil. */
    private fun ganti(data: SkpSemua, h: LocalDate) { k = SkpKendali(RuntimeEnvironment.getApplication(), data, false); layar = k to h }

    /** Efek sentuh memenuhi kotaknya: bidang ketuk tiap baris selebar tombol di bawahnya, dan tepi kotak serta sekitar tombolnya ikut bisa diketuk. */
    @Test fun sentuhPenuhSampaiTepi() {
        pasang(false, SkpSemua()); rule.runOnUiThread { listOf(a1, a2).forEachIndexed { i, x -> k.tambahRencana(2027); k.aturRencana(2027, i, SkpSusun.baru().copy(rhk = x)) }; k.susunKe = null; k.susunTahun = 2027 }; rule.waitForIdle()
        fun batas(m: androidx.compose.ui.test.SemanticsMatcher) = rule.onNode(m).fetchSemanticsNode().boundsInRoot
        val baris = batas(androidx.compose.ui.test.SemanticsMatcher("RHK 1") { n -> n.config.firstOrNull { it.key == androidx.compose.ui.semantics.SemanticsActions.OnClick }?.let { (it.value as androidx.compose.ui.semantics.AccessibilityAction<*>).label } == "Buka RHK 1" }); val tombol = batas(androidx.compose.ui.test.hasText("Ubah Urutan"))
        assertEquals(tombol.left, baris.left, 1f); assertEquals(tombol.right, baris.right, 1f)
        rule.onAllNodesWithText("Lengkapi")[0].fetchSemanticsNode().boundsInRoot.let { assertTrue("tombolnya di dalam bidang barisnya", it.right < baris.right && it.top > baris.top) }
        rule.onRoot().performTouchInput { click(androidx.compose.ui.geometry.Offset(baris.right - 3f, baris.center.y)) }; rule.waitForIdle(); assertEquals("tepi kanan, di luar tombol", 0, k.susunKe)
    }
    private fun jelajah(n: String, gelap: Boolean) {
        pasang(gelap); gambar("skp_${n}_1_utama")
        rule.onAllNodesWithText("Berikutnya").assertCountEquals(0); rule.onNodeWithText("Perbarui").performScrollTo(); gambar("skp_${n}_2_utama_bawah")
        rule.onNodeWithText("1 Catatan Baru").assertExists(); rule.onNodeWithText("Rincian RHK").performScrollTo().performClick(); rule.waitForIdle(); gambar("skp_${n}_3_rincian")
        rule.onAllNodesWithText("Data/Bahan Bimbingan")[0].performScrollTo().performClick(); rule.onNodeWithText(a2).assertExists(); rule.onNodeWithText("Target untuk Triwulan 4", substring = true).assertExists()
        rule.onNodeWithText("Lengkapi bukti dukungnya").performScrollTo().performClick(); rule.waitForIdle(); assertEquals("2" to a2, k.rhkPilih)
        fun mundur() { rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }; rule.waitForIdle() }
        mundur(); mundur(); rule.onNodeWithText("Target Setahun").assertExists(); mundur(); rule.onAllNodesWithText("Catatan Baru", substring = true).assertCountEquals(0)
        rule.onNodeWithText("Lengkapi Sekarang").performScrollTo().performClick(); gambar("skp_${n}_4_periksa")
        rule.onNodeWithText("Isi 1 RHK").assertExists(); rule.onNodeWithText("RKT/RKO menunggu jumlahnya.").assertExists(); rule.onNodeWithContentDescription("Nomor 2, siap diisi").assertExists(); rule.onNodeWithContentDescription("Nomor 1").assertExists()
        rule.onNodeWithText("Tinggal Kualitas dan Waktu").assertExists(); rule.onNodeWithText("Pakai 12").performScrollTo().performClick()
        rule.onNodeWithText("Isi 2 RHK Sekaligus").assertExists(); rule.onNodeWithText("10 formulir", substring = true).assertExists(); rule.onAllNodesWithText("menunggu", substring = true).assertCountEquals(0); rule.onNodeWithContentDescription("Nomor 1, siap diisi").assertExists()
        rule.onAllNodesWithContentDescription("Kurangi jumlah")[0].performScrollTo().performClick(); rule.onNodeWithText("11").assertExists(); gambar("skp_${n}_5_periksa_siap")
        rule.onNodeWithText("RKT/RKO").performScrollTo().performClick(); gambar("skp_${n}_6_ubah"); rule.onNodeWithText("Keterangan Bukti").performScrollTo().performClick(); rule.onNodeWithContentDescription("Sumber Data").performScrollTo(); gambar("skp_${n}_7_ubah_bawah"); rule.onNodeWithText("Selesai").performClick()
        rule.onNodeWithText("11").assertExists()
        rule.onNodeWithText("Isi 2 RHK Sekaligus").performClick(); rule.waitForIdle()
        assertFalse(k.lembar); assertTrue(k.portal); assertEquals(10, k.tampilan!!.jumlah); assertEquals("11 berkas", (k.mesin!!.tugas as SkpTugas.Isi).langkah[1].satu)
    }
    @Test fun terang() = jelajah("terang", false)
    @Test fun gelap() = jelajah("gelap", true)
    @Test @Config(fontScale = 1.6f) fun hurufBesar() = jelajah("huruf160", false)
    @Test @Config(qualifiers = "in-rID-w1280dp-h800dp-land-notnight-mdpi") fun tablet() = jelajah("tablet", false)

    @Test fun pertamaKali() {
        pasang(false, SkpSemua()); gambar("skp_pembuka")
        listOf("Arti Istilah", "Lihat Contoh Hasilnya", "SKP").forEach { rule.onNodeWithText(it).assertDoesNotExist() }; rule.onNodeWithContentDescription("Kembali").assertDoesNotExist()
        rule.onNodeWithText("Baca SKP 2026").assertExists(); listOf("Triwulan 1", "Triwulan 4", "Tahunan (Final)").forEach { rule.onNodeWithText(it).assertExists() }; rule.runOnUiThread { k.contoh = Skp.contoh(hari) }; rule.waitForIdle(); gambar("skp_contoh"); rule.onNodeWithText("Ini contoh, bukan SKP Anda").assertExists()
        rule.onNodeWithText("Perbarui").performScrollTo().performClick(); rule.waitForIdle(); assertFalse("contoh tidak membuka portal", k.portal)
        rule.onNodeWithText("Tutup Contoh").performClick(); rule.onNodeWithText("Mulai").performScrollTo().performClick(); assertTrue(k.portal)
    }
    @Test fun menuDanFolder() {
        pasang(false); rule.onNodeWithContentDescription("Menu SKP").performClick(); gambar("skp_menu"); rule.onAllNodesWithText("Perbarui").assertCountEquals(2); rule.onNodeWithText("Folder Google Drive").performClick(); gambar("skp_folder")
        rule.onNodeWithText("Folder Berbeda Tiap Triwulan").performClick(); rule.onNodeWithText("Tutup").performClick(); rule.onNodeWithText("Lengkapi Sekarang").performScrollTo().performClick()
        rule.onAllNodesWithText("Pilih Folder")[0].assertExists()
    }
    @Test fun rhkBedaTautan() {
        pasang(false); rule.onNodeWithText("Lengkapi Sekarang").performClick(); rule.onNodeWithText("1 RHK sudah lengkap").performScrollTo().performClick()
        rule.onNodeWithText("Bimluh Contoh").performScrollTo().performClick(); rule.onNodeWithText("Ganti").performScrollTo().performClick(); rule.onNodeWithText("Selesai").performClick()
        rule.onNodeWithText("Isi 2 RHK Sekaligus").assertExists(); gambar("skp_beda_tautan")
    }

    /** Penanda kecil di header: tidak menutupi halaman, keterangannya baru muncul saat diketuk. */
    private fun penanda(gelap: Boolean, daftar: List<Pair<SkpTampilan, SkpTugas>>, buka: Int) {
        rule.setContent { PenagayaTheme(darkTheme = gelap) { Column(Modifier.fillMaxSize().background(Color(0xFF2B5D8C))) {
            daftar.forEachIndexed { i, (t, u) ->
                var info by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(i == buka) }
                PortalHeader("ASN Digital", gelap, false, 1f, false, {}, {}, {}, applyStatusBarInset = false, accent = PortalAccents.Asn, indikator = { SkpPenanda(t, u, gelap, info, { info = it }, {}, {}, {}, {}, {}) }) {}
                androidx.compose.foundation.layout.Spacer(Modifier.height(14.dp))
            }
        } } }
    }
    private val lk = SkpLangkah("1", a1, "Kuantitas", "bukti", "Rencana Kerja contoh pada kelompok sasaran", drive + "contohAbc")
    private val isi10 = SkpTugas.Isi(hari, hari, hari, hari, listOf(lk))
    private fun tp(s: SkpMesin.Tahap, p: String = "", i: Int = 0, m: Boolean = false, j: Boolean = false, n: Int = 10) = SkpTampilan(s, p, i, n, lk, m, 0, j, 1, 3, "RKT/RKO")

    @Test fun penandaHeader() {
        penanda(false, listOf(tp(SkpMesin.Tahap.MASUK, "Buka layanan e-Kinerja seperti biasa") to SkpTugas.Baca(), tp(SkpMesin.Tahap.JALAN) to SkpTugas.Baca(), tp(SkpMesin.Tahap.TERISI, i = 1) to isi10,
            tp(SkpMesin.Tahap.SIAP, i = 2, j = true) to isi10, tp(SkpMesin.Tahap.GAGAL, "x") to isi10), -1)
        gambar("skp_penanda_1"); rule.onAllNodesWithText("Batal").assertCountEquals(0)
        rule.onAllNodesWithContentDescription("Keterangan SKP, SKP")[0].performClick(); rule.onNodeWithText("Batal").assertExists(); gambar("skp_penanda_2_masuk")
    }
    @Test fun penandaTerisi() { penanda(false, listOf(tp(SkpMesin.Tahap.TERISI, i = 1) to isi10), 0); rule.onNodeWithText("OK 2/10").assertExists(); rule.onNodeWithContentDescription("Keterangan SKP, Tekan OK, 2 dari 10").assertExists(); rule.onNodeWithText("Jeda").assertExists(); rule.onNodeWithText("RKT/RKO").assertExists(); rule.onNodeWithText("Kuantitas: Bukti Dukung").assertExists(); rule.onNodeWithText("Sudah terisi, tekan OK").assertExists(); rule.onNodeWithText("2 dari 10").assertExists(); gambar("skp_penanda_3_terisi") }
    @Test fun penandaPilihAtasan() {
        val x = SkpLangkah("3", "Terlaksananya rapat koordinasi lintas sektor", "", "rhk", "Terlaksananya rapat koordinasi lintas sektor", "Utama"); val tg = SkpTugas.Susun(hari, hari, listOf(x))
        fun tp(s: String, p: Boolean) = SkpTampilan(SkpMesin.Tahap.TERISI, s, 2, 66, x, false, 2, rhk = "Rapat Koordinasi", warna = 2, perluAtasan = p) to tg
        penanda(false, listOf(tp("Pilih RHK atasan yang sesuai, lalu tekan OK", true), tp("x", false)), 0); rule.onNodeWithText("Pilih 3/66").assertExists(); rule.onNodeWithText("OK 3/66").assertExists(); rule.onNodeWithText("Pilih RHK atasan yang sesuai, lalu tekan OK").assertExists(); rule.onNodeWithText("Tambah RHK").assertExists(); gambar("skp_penanda_9_atasan")
    }
    /** Selalu ada jalan berhenti, juga saat formulir baru dibuka atau disimpan dalam mode manual. */
    @Test fun penandaMembuka() { penanda(false, listOf(tp(SkpMesin.Tahap.MEMBUKA, i = 1) to isi10), 0); rule.onNodeWithText("Berhenti").assertExists(); rule.onAllNodesWithText("Jeda").assertCountEquals(0); gambar("skp_penanda_7_membuka") }
    @Test fun penandaMemastikan() { penanda(false, listOf(tp(SkpMesin.Tahap.MEMASTIKAN, i = 1) to isi10), 0); rule.onNodeWithText("Berhenti").assertExists() }
    /** Formulir yang diserahkan ke pengguna: alasannya terbaca utuh, dan nama RHK-nya tetap di atas. */
    @Test fun penandaDiserahkan() { val p = "Isiannya berbeda dari yang disiapkan. Periksa, lalu tekan OK sendiri"; penanda(false, listOf(tp(SkpMesin.Tahap.TERISI, p, 1) to isi10), 0); rule.onNodeWithText(p).assertExists(); rule.onNodeWithText("RKT/RKO").assertExists(); gambar("skp_penanda_9_diserahkan") }
    /** Membuat periode bukan milik satu RHK: tidak bernomor, dan keadaannya tetap terbaca walau formulirnya hanya satu. */
    @Test fun penandaBuatPeriode() { penanda(false, listOf(tp(SkpMesin.Tahap.TERISI, n = 1).copy(kini = SkpLangkah("", "", "", "periode", "Triwulan 4", ""), rhk = "") to isi10), 0); rule.onNodeWithText("Membuat Triwulan 4").assertExists(); rule.onNodeWithText("Sudah terisi, tekan OK").assertExists(); rule.onAllNodesWithContentDescription("Nomor", substring = true).assertCountEquals(0) }
    @Test fun penandaFormulirTerakhir() { penanda(true, listOf(tp(SkpMesin.Tahap.TERISI, i = 9) to isi10), 0); rule.onAllNodesWithText("Jeda").assertCountEquals(0); rule.onNodeWithText("Berhenti").assertExists(); gambar("skp_penanda_5_terakhir") }
    @Test @Config(fontScale = 1.6f) fun penandaGagal() { penanda(true, listOf(tp(SkpMesin.Tahap.SIAP, "Belum tersimpan di e-Kinerja", 2, true, true) to isi10), 0); rule.onNodeWithText("Coba Lagi").assertExists(); gambar("skp_penanda_4_gagal") }

    // ---------- Semua ukuran layar dan huruf ----------

    /** Sepuluh RHK dengan sebutan panjang, nomor dua angka, dan jumlah besar: keadaan terberat yang wajar. */
    private fun berat() = SkpTahun(t("2026-01-01"), t("2026-12-31"), run {
        val nama = listOf("Tersusunnya Rencana Kerja Tahunan dan Rencana Kerja Operasional pada kelompok sasaran", "Terkumpulnya data dan bahan bimbingan kelompok sasaran", "Terlaksananya bimbingan atau penyuluhan tatap muka pada kelompok binaan", "Terlaksananya bimbingan atau penyuluhan melalui media sosial", "Terlaksananya pelayanan konsultasi perorangan", "Terlaksananya pendampingan dan mediasi masyarakat",
            "Tersusunnya laporan evaluasi pelaksanaan kegiatan pegawai", "Terkelolanya barang milik negara satuan kerja", "Terlaksananya rapat koordinasi lintas sektor kecamatan", "Terlayaninya pengaduan masyarakat dengan tepat waktu")
        val target = listOf(12, 1, 135, 36, 45, 3, 1, 1250, 6, 24)
        fun p(a: String, z: String, isi: Int, nilai: String) = SkpPeriode(t(a), t(z), t("2026-12-30"), nilai, nama.mapIndexed { i, s -> val ada = i < isi; rhk("${i + 1}", s, "${target[i]}", if (ada) "${target[i]} berkas" else "", if (ada) "100%" else "", if (ada) "3 bulan" else "", if (ada) List(3) { drive + "folder$a" + i } else kosong).let { r -> r.copy(aspek = r.aspek.mapIndexed { n, x -> if (n == 0) x.copy(target = "${target[i] * 4 + 1}", catatan = if (!ada && i == 8) "Lengkapi bukti dukung dan sesuaikan jumlahnya dengan laporan bulanan" else "") else x }) } })
        listOf(p("2026-01-01", "2026-03-31", 10, "Baik"), p("2026-04-01", "2026-06-30", 10, "Baik"), p("2026-07-01", "2026-09-30", 4, ""))
    }, contoh().dibaca)
    private val temuan = mutableListOf<String>()
    /** Teks yang terpotong, dan apa pun yang bisa diketuk tetapi keluar layar atau terlalu kecil. */
    private fun audit(n: String) {
        gambar(n); val rapat = rule.density.density
        val akar = rule.onAllNodes(isRoot(), true).fetchSemanticsNodes()
        akar.forEach { r ->
            val lebar = r.size.width
            fun jalan(x: androidx.compose.ui.semantics.SemanticsNode) {
                val c = x.config; val b = x.boundsInRoot; val teks = c.getOrNull(androidx.compose.ui.semantics.SemanticsProperties.Text)?.joinToString()?.take(60).orEmpty()
                val sunting = c.getOrNull(androidx.compose.ui.semantics.SemanticsProperties.EditableText) != null
                if (!sunting) c.getOrNull(androidx.compose.ui.semantics.SemanticsActions.GetTextLayoutResult)?.action?.let { g ->
                    val l = mutableListOf<androidx.compose.ui.text.TextLayoutResult>(); g(l); l.firstOrNull()?.let { h ->
                        val baris = (0 until h.lineCount); val isi = h.layoutInput.text.text
                        if (baris.any { h.isLineEllipsized(it) } || h.multiParagraph.didExceedMaxLines || (h.lineCount == 1 && h.multiParagraph.maxIntrinsicWidth > x.size.width + 2f)) temuan += "$n | terpotong | $teks"
                        // Kata yang terpenggal di tengah: barisnya berakhir di antara dua huruf
                        baris.drop(1).map { h.getLineStart(it) }.firstOrNull { p -> p in 1 until isi.length && isi[p - 1].isLetterOrDigit() && isi[p].isLetterOrDigit() }?.let { p -> temuan += "$n | terpenggal | $teks di '${isi.substring((p - 6).coerceAtLeast(0), p)}'" }
                    }
                }
                if (x.size.width > 0 && b.width > 0 && (x.positionInRoot.x < -1 || x.positionInRoot.x + x.size.width > lebar + 1) && (teks.isNotBlank() || c.contains(androidx.compose.ui.semantics.SemanticsActions.OnClick))) temuan += "$n | keluar layar | $teks ${x.positionInRoot.x / rapat}+${x.size.width / rapat}"
                if (c.contains(androidx.compose.ui.semantics.SemanticsActions.OnClick) && (x.size.height / rapat < 39.5f || x.size.width / rapat < 31.5f)) temuan += "$n | kecil | $teks ${c.getOrNull(androidx.compose.ui.semantics.SemanticsProperties.ContentDescription)} ${x.size.width / rapat}x${x.size.height / rapat}"
                x.children.forEach(::jalan)
            }
            jalan(r)
        }
    }
    /** Memang diringkas: isian yang disalin lewat tombolnya, cuplikan catatan yang punya tombol Baca, dan judul portal pada huruf terbesar. */
    private fun wajar(s: String) = "terpotong |" in s && listOf("| https://", "| Contoh nama", "| Lengkapi bukti dukung").any { it in s } || ("h200" in s && s.endsWith("| ASN Digital"))
    private fun lapor(n: String) { val l = temuan.distinct().filterNot(::wajar); File(out, "ukuran_$n.txt").writeText(l.joinToString("\n")); assertTrue(l.joinToString("\n"), l.isEmpty()) }
    private fun langkah(n: String, f: () -> Unit) { try { f(); rule.waitForIdle() } catch (e: Throwable) { temuan += "$n | gagal | ${e.message?.lineSequence()?.firstOrNull()}" } }
    private fun ukuran(n: String, gelap: Boolean = false) {
        val b = berat(); pasang(gelap, SkpSemua(listOf(b), "Pemberitahuan contoh. Pemeliharaan berkala setiap hari pukul 19.00 WIB.", listOf(t("2026-01-01") to t("2026-12-31"), t("2025-01-01") to t("2025-12-31")))); val q = b.periode[2]
        fun u(f: () -> Unit) { rule.runOnUiThread(f); rule.waitForIdle() }
        audit("ukuran_${n}_01_utama"); langkah(n) { rule.onNodeWithText("Perbarui").performScrollTo(); audit("ukuran_${n}_02_utama_bawah") }
        langkah("$n rincian") { rule.onNodeWithText("Rincian RHK").performScrollTo().performClick(); audit("ukuran_${n}_02b_rincian"); rule.onNodeWithText("Catatan Atasan").performScrollTo(); audit("ukuran_${n}_02c_rincian_bawah"); rule.onAllNodesWithContentDescription("Kembali").assertCountEquals(0); rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }; rule.waitForIdle(); rule.onNodeWithText("Rincian RHK").performScrollTo(); rule.onNodeWithText("Target dan Catatan").assertExists() }
        listOf("Catatan Atasan", "Folder Google Drive", "Pengingat SKP", "Arti Istilah").forEachIndexed { i, s -> langkah("$n $s") {
            rule.onNodeWithContentDescription("Menu SKP").performClick(); rule.waitForIdle(); if (i == 0) audit("ukuran_${n}_03_menu"); rule.onNode(hasText(s) and hasClickAction()).performScrollTo(); rule.onNode(hasText(s) and hasClickAction()).performClick(); rule.waitForIdle(); audit("ukuran_${n}_0${4 + i}_${s.substringBefore(' ').lowercase()}"); rule.onNodeWithText("Tutup").performClick() } }
        u { k.periodePilih = q.awal to q.akhir }; audit("ukuran_${n}_10_isi"); u { q.rhk!!.drop(4).forEach { r -> k.isianAwal(b, q, r).let { i -> k.draf[Triple(q.awal, q.akhir, r)] = i.copy(url = drive + "baruContoh", realisasi = i.realisasi + ("Kuantitas" to "${r.target[0]} berkas")) } } }; audit("ukuran_${n}_11_isi_siap")
        langkah(n) { rule.onNodeWithText("4 RHK sudah lengkap").performScrollTo(); audit("ukuran_${n}_12_isi_bawah") }
        u { k.rhkPilih = "8" to q.rhk!![7].rhk }; audit("ukuran_${n}_13_rhk"); langkah(n) { rule.onNodeWithText("Keterangan Bukti").performScrollTo(); audit("ukuran_${n}_14_rhk_bawah") }
        u { k.rhkPilih = null; k.periodePilih = null; k.buatPilih = t("2026-10-01") to t("2026-12-31") }; audit("ukuran_${n}_15_buat"); langkah(n) { rule.onAllNodesWithContentDescription("Nomor 1")[0].performClick(); audit("ukuran_${n}_16_buat_rinci"); rule.onNodeWithText("Lewati Semua").performScrollTo().performClick(); audit("ukuran_${n}_16b_buat_lewati") }
        val l = q.rhk!!.flatMap { r -> r.aspek.flatMap { a -> listOf(SkpLangkah(r.no, r.rhk, a.aspek, "bukti", "x", drive), SkpLangkah(r.no, r.rhk, a.aspek, "realisasi", "1", "")) } }
        u { k.buatPilih = null; k.laporan = SkpLaporan(SkpTugas.Isi(b.awal, b.akhir, q.awal, q.akhir, l), (0..40).toSet() - (12..15).toSet() - (30..33).toSet(), (12..15).toSet(), 41) }; audit("ukuran_${n}_17_laporan")
        u { k.laporan = null; k.hapusData() }; audit("ukuran_${n}_18_pembuka")
        lapor(n)
    }
    private fun ukuranBaru(n: String, gelap: Boolean = false) {
        pasang(gelap, data26()); fun u(f: () -> Unit) { rule.runOnUiThread(f); rule.waitForIdle() }
        u { ganti(data26(), t("2027-01-05")) }; audit("ukuran_${n}_31_kosong"); u { k.tahunPilih = t("2026-01-01") }; langkah(n) { rule.onNodeWithText("Siapkan").performScrollTo(); audit("ukuran_${n}_30_tahun_lalu") };  u { k.siapkanSkp(t("2027-01-05")) }; audit("ukuran_${n}_32_buat"); langkah(n) { rule.onNodeWithText("Ubah").performClick(); audit("ukuran_${n}_33_ubah"); rule.onNodeWithText("Buka Profil e-Kinerja").performScrollTo(); audit("ukuran_${n}_34_bawah") }
        u { ganti(data27("DRAF"), t("2027-01-05")) }; audit("ukuran_${n}_35_disusun"); langkah(n) { rule.onNodeWithText("Perbarui").performScrollTo(); audit("ukuran_${n}_36_rhk") }
        val aspek = mapOf("Kuantitas" to SkpIndikator("Jumlah dokumen rencana kerja yang disusun dan disetujui", "1250 dokumentasi"), "Kualitas" to SkpIndikator("Kesesuaian dokumen dengan pedoman", ""))
        u { k.susunTahun = 2027 }; audit("ukuran_${n}_40_susun_kosong"); u { berat().periode[0].rhk!!.forEachIndexed { i, r -> k.tambahRencana(2027); k.aturRencana(2027, i, SkpRencana(r.rhk, i > 7, if (i == 0) SkpSusun.ASPEK.associateWith { SkpIndikator("Contoh", "1250 dokumentasi") } else if (i % 2 == 0) emptyMap() else aspek)) }; k.tutupRencana(2027) }; audit("ukuran_${n}_41_susun_daftar")
        langkah(n) { rule.onAllNodesWithText("Lengkapi")[8].performScrollTo(); audit("ukuran_${n}_42_susun_bawah"); rule.onNodeWithText("Lampiran").performScrollTo(); audit("ukuran_${n}_42b_lampiran") }; u { k.susunLampiran = true }; audit("ukuran_${n}_42c_lampiran_kosong"); u { SkpSusun.LAMPIRAN.forEach { k.aturLampiran(2027, it, "Dukungan perangkat kerja dan administrasi supaya pelaporan tepat waktu\nButir kedua") } }; langkah(n) { rule.onNodeWithContentDescription("Konsekuensi").performScrollTo(); audit("ukuran_${n}_42d_lampiran_terisi") }; u { k.susunLampiran = false }; langkah(n) { rule.onNodeWithText("Sudah lengkap").performScrollTo(); audit("ukuran_${n}_42e_lampiran_lengkap") }; u { k.susunKe = 1 }; audit("ukuran_${n}_43_susun_formulir"); langkah(n) { rule.onNodeWithText("Hapus RHK Ini").performScrollTo(); audit("ukuran_${n}_44_susun_formulir_bawah"); rule.onNodeWithText("Kualitas").performScrollTo().performClick(); rule.waitForIdle(); audit("ukuran_${n}_45_indikator") }
        u { k.susunKe = null; k.susunTahun = null; k.folder = PembuatFolder("SKP 2027", berat().periode[0].rhk!!, berat()) }; audit("ukuran_${n}_46_folder"); u { k.folder!!.gagal = "Tidak tersambung ke Google Drive. Periksa internet, lalu coba lagi." }; audit("ukuran_${n}_47_folder_gagal"); langkah(n) { rule.onNodeWithText("Ketuk", substring = true).assertDoesNotExist(); rule.onNodeWithText("SKP 2027").performScrollTo().performClick(); rule.waitForIdle(); audit("ukuran_${n}_48_folder_nama") }
        u { k.folder = null; k.susunTahun = 2027; k.susunUrut = true }; audit("ukuran_${n}_51_urut"); u { k.tambahRencana(2027); k.aturRencana(2027, k.susun(2027).lastIndex, SkpSusun.baru().copy(rhk = "Terlaksananya rapat")) }; langkah(n) { audit("ukuran_${n}_52_tambah_lagi"); rule.onNodeWithText("3 bulan").performScrollTo(); audit("ukuran_${n}_53_target") }
        u { k.folder = null; ganti(SkpSemua(), t("2026-12-28")) }; langkah(n) { audit("ukuran_${n}_49_pembuka") }; u { k.bukaUji(2027) }; langkah(n) { rule.onNodeWithText("Buat Folder Dulu").assertExists(); audit("ukuran_${n}_50_uji_skp") }
        u { ganti(data27("PENGAJUAN", "Kualitatif"), t("2027-01-05")) }; audit("ukuran_${n}_37_diajukan"); lapor("${n}_baru")
    }
    @Test @Config(qualifiers = "in-rID-w320dp-h568dp-notnight-xhdpi") fun baru320() = ukuranBaru("a320")
    @Test @Config(fontScale = 1.3f) fun baru360Huruf130() = ukuranBaru("b360_h130", true)
    @Test @Config(fontScale = 2f) fun baru360Huruf200() = ukuranBaru("b360_h200")
    @Test @Config(qualifiers = "in-rID-w780dp-h360dp-land-notnight-xhdpi") fun baruHpMendatar() = ukuranBaru("d780_lanskap")
    @Test @Config(qualifiers = "in-rID-w1280dp-h800dp-land-notnight-mdpi") fun baruTablet() = ukuranBaru("g1280_tablet")
    @Test @Config(qualifiers = "in-rID-w320dp-h568dp-notnight-xhdpi") fun ukuran320() = ukuran("a320")
    @Test @Config(qualifiers = "in-rID-w320dp-h568dp-notnight-xhdpi", fontScale = 1.3f) fun ukuran320Huruf130() = ukuran("a320_h130")
    @Test @Config(fontScale = 1.15f) fun ukuran360Huruf115() = ukuran("b360_h115")
    @Test @Config(fontScale = 1.3f) fun ukuran360Huruf130() = ukuran("b360_h130", true)
    @Test @Config(fontScale = 2f) fun ukuran360Huruf200() = ukuran("b360_h200")
    @Test @Config(qualifiers = "in-rID-w411dp-h891dp-notnight-xhdpi") fun ukuran411() = ukuran("c411")
    @Test @Config(qualifiers = "in-rID-w780dp-h360dp-land-notnight-xhdpi") fun ukuranHpMendatar() = ukuran("d780_lanskap")
    @Test @Config(qualifiers = "in-rID-w673dp-h841dp-notnight-hdpi") fun ukuranLipat() = ukuran("e673_lipat")
    @Test @Config(qualifiers = "in-rID-w800dp-h1280dp-notnight-mdpi") fun ukuranTabletTegak() = ukuran("f800_tablet")
    @Test @Config(qualifiers = "in-rID-w1280dp-h800dp-land-notnight-mdpi") fun ukuranTabletMendatar() = ukuran("g1280_tablet", true)
    private fun ukuranPenanda(n: String) {
        val rl = SkpLangkah("10", a3, "Kuantitas", "bukti", "Contoh nama bukti dukung", drive + "contohAbc"); fun x(s: SkpMesin.Tahap, p: String = "", m: Boolean = false, j: Boolean = false, o: Boolean = false) = SkpTampilan(s, p, 11, 70, rl, m, 0, j, 1, 3, "Pelayanan Konsultasi", o)
        penanda(false, listOf(x(SkpMesin.Tahap.TERISI) to isi10, x(SkpMesin.Tahap.SIAP, "Tombolnya tidak ditemukan. Buka formulirnya sendiri, lalu salin isiannya.", true, true) to isi10, x(SkpMesin.Tahap.GAGAL, "Tombol isiannya disembunyikan e-Kinerja di ukuran layar ini. Coba putar layar, lalu Coba Lagi.") to isi10), -1); audit("ukuran_${n}_20_header")
        listOf(0, 1, 2).forEach { i -> langkah("$n penanda $i") { rule.onAllNodes(hasContentDescription("Keterangan SKP", substring = true))[i].performClick(); rule.waitForIdle(); audit("ukuran_${n}_2${i + 1}_penanda"); rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() } } }
        lapor("${n}_penanda")
    }
    @Test @Config(qualifiers = "in-rID-w320dp-h568dp-notnight-xhdpi") fun penanda320() = ukuranPenanda("a320")
    @Test @Config(fontScale = 2f) fun penandaHuruf200() = ukuranPenanda("b360_h200")
    @Test @Config(qualifiers = "in-rID-w1280dp-h800dp-land-notnight-mdpi") fun penandaTablet() = ukuranPenanda("g1280_tablet")
}

package com.penagaya.util

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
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

    @Test fun setahunDanPekerjaan() {
        val c = contoh()
        assertEquals(listOf(SkpStatus.LENGKAP, SkpStatus.KURANG, SkpStatus.KURANG, SkpStatus.BELUM_ADA), Skp.setahun(c, hari).map { it.status })
        assertEquals("yang sudah dinilai paling belakang", listOf("Triwulan 3", "Triwulan 4", "Triwulan 2"), Skp.pekerjaan(c, hari).map { it.nama })
        assertEquals(listOf("TW 1", "TW 2", "TW 3", "TW 4"), Skp.setahun(c, hari).map { Skp.namaPendek(it.awal, it.akhir) })
        assertEquals(SkpStatus.NANTI, Skp.setahun(c, t("2026-09-30"))[3].status)
        val bulanan = c.copy(periode = listOf(SkpPeriode(t("2026-01-01"), t("2026-01-31"), null, "", null)))
        assertEquals(12, Skp.setahun(bulanan, hari).size); assertEquals(SkpStatus.BELUM_TERBACA, Skp.setahun(bulanan, hari)[0].status)
    }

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
        assertEquals(listOf("jumlah"), Skp.menunggu(r, i)); assertEquals(listOf("tautan bukti", "jumlah"), Skp.menunggu(r, Skp.isianAwal(c, p, r, false)))
        assertEquals("13 berkas", Skp.ubahAngka("12 berkas", 1)); assertEquals("0 berkas", Skp.ubahAngka("0 berkas", -1)); assertEquals("sesuai", Skp.ubahAngka("sesuai", 1))
        assertEquals("3 bulan", Skp.usul(c, p, r, r.aspek[2]))
        val catatan = p.copy(rhk = listOf(r.copy(aspek = r.aspek.map { it.copy(catatan = "Lengkapi bukti") })))
        assertEquals(listOf("Lengkapi bukti"), Skp.catatanAtasan(catatan).map { it.second })
        listOf("2026-01-10", "2026-05-05", "2026-12-25").forEach { h -> val d = Skp.contoh(t(h)).tahun[0]; assertTrue(h, Skp.pekerjaan(d, t(h)).any { it.status == SkpStatus.KURANG }) }
    }

    // ---------- Aktivitas dan pengingat ----------

    private fun ak(n: String, tgl: String, u: String = "") = SkpAktivitas(n, u, t(tgl))
    private val tempat = listOf("Bimbingan Majelis Taklim Masjid Contoh A", "Bimbingan Majelis Taklim Mushalla Contoh B", "Melaksanakan Bimbingan Majelis Taklim Contoh C")
    private fun catatan() = (0 until 9).map { ak(tempat[it % 3], "2026-08-%02d".format(it + 1), "Penyuluhan pada kelompok binaan") } +
        (0 until 5).map { ak(tempat[0], "2026-11-%02d".format(it + 1), "Penyuluhan pada kelompok binaan") } + ak("Menyusun Rencana Kerja Tahunan", "2026-07-02", "Rencana kerja operasional") + ak("Rapat koordinasi contoh", "2026-07-03", "Rapat")

    @Test fun aktivitasSejenisDigabung() {
        val j = SkpCocok.jenis(catatan()); assertEquals("g:bimbingan majelis taklim", j[0].kunci); assertEquals(14, j[0].jumlah); assertEquals(3, j[0].nama.size); assertEquals("Bimbingan Majelis Taklim", j[0].judul)
        assertEquals("laksana", SkpCocok.akar("melaksanakan")); assertEquals("laksana", SkpCocok.akar("terlaksananya"))
        val r = contoh().periode[2].rhk!!
        assertEquals("3", SkpCocok.usul(j[0], r)?.no); assertEquals("1", SkpCocok.usul(j.first { it.judul.startsWith("Menyusun") }, r)?.no)
        assertNull("tidak yakin: jangan mengusulkan", SkpCocok.usul(j.first { it.judul.startsWith("Rapat") }, r))
    }

    @Test fun hanyaYangDipastikanDihitung() {
        val c = contoh(); val p3 = c.periode[2]; val r = p3.rhk!![2]; val l = catatan()
        assertEquals(0, SkpCocok.milik(l, emptyMap(), r, p3.awal, p3.akhir).size)
        val p = mapOf("g:bimbingan majelis taklim" to r.kunci)
        assertEquals(9, SkpCocok.milik(l, p, r, p3.awal, p3.akhir).size)
        assertEquals("satu nama dikecualikan", 6, SkpCocok.milik(l, p + (SkpCocok.kunciNama(tempat[1]) to SkpCocok.BUKAN), r, p3.awal, p3.akhir).size)
        assertEquals(listOf("Menyusun Rencana Kerja Tahunan", "Rapat koordinasi contoh"), SkpCocok.belumDicocokkan(l, p).map { it.judul }.sorted())
        // Triwulan 4 belum dibuat: targetnya sisa setahun, 49 - 18 = 31
        val (q, m) = SkpCocok.kemajuan(c, l, p, hari)!!; assertEquals("Triwulan 4", q.nama); assertEquals(5, m.single().ada); assertEquals(31.0, m.single().target, 0.0)
        assertNull(SkpCocok.kemajuan(c, l, emptyMap(), hari))
        SkpCocok.simpan(RuntimeEnvironment.getApplication(), p); assertEquals(p, SkpCocok.baca(RuntimeEnvironment.getApplication()))
    }

    @Test fun isiPengingat() {
        val s = SkpSemua(listOf(contoh())); val p = mapOf("g:bimbingan majelis taklim" to contoh().periode[2].rhk!![2].kunci)
        assertNull(SkpPengingat.pesan(s, emptyList(), emptyMap(), t("2026-12-25")))
        val a = SkpPengingat.pesan(s, emptyList(), emptyMap(), t("2026-12-27"))!!; assertEquals("SKP Triwulan 3 belum lengkap", a.judul); assertEquals("2 rencana Triwulan 3 belum lengkap, batasnya 3 hari lagi.", a.isi)
        val b = SkpPengingat.pesan(s, catatan(), p, t("2026-12-24"))!!; assertTrue(b.isi, "Triwulan 4 berakhir 7 hari lagi." in b.isi && "Rencana 3 kurang 26 kegiatan" in b.isi)
        assertNull("sudah dinilai tidak ditagih", SkpPengingat.pesan(SkpSemua(listOf(contoh().copy(periode = contoh().periode.take(2)))), emptyList(), emptyMap(), t("2026-09-27"))?.takeIf { "Triwulan 2" in it.isi })
        assertEquals(java.time.LocalDateTime.of(2026, 12, 27, 8, 10), SkpPengingat.berikutnya(s, java.time.LocalDateTime.of(2026, 12, 25, 11, 0)))
        assertNull(SkpPengingat.berikutnya(SkpSemua(), java.time.LocalDateTime.of(2026, 12, 25, 11, 0)))
        SkpPengingat.tampilkan(RuntimeEnvironment.getApplication(), a)
        val nm = RuntimeEnvironment.getApplication().getSystemService(android.app.NotificationManager::class.java); assertEquals("SKP Triwulan 3 belum lengkap", nm.activeNotifications.single().notification.extras.getString("android.title"))
    }

    private fun alurAktivitas(n: String, gelap: Boolean) {
        pasang(gelap); rule.runOnUiThread { k.aktivitas = catatan() }
        rule.onNodeWithText("3 jenis aktivitas belum", substring = true).performScrollTo(); gambar("skp_ak_${n}_1_utama"); rule.onAllNodesWithText("Cocokkan")[0].performClick(); gambar("skp_ak_${n}_2_cocok")
        rule.onNodeWithText("Pakai 2 usulan sekaligus").performClick(); rule.onNodeWithText("Pilih rencana").performScrollTo().performClick(); gambar("skp_ak_${n}_3_pilih"); rule.onNodeWithText("Bukan bagian SKP").performScrollTo().performClick()
        rule.onNodeWithText("Atur per nama").performScrollTo().performClick(); gambar("skp_ak_${n}_4_cocok_selesai"); rule.onNodeWithContentDescription("Kembali").performClick()
        rule.onNodeWithText("Triwulan 4 sejauh ini").performScrollTo(); rule.onNodeWithText("Dihitung dari aktivitas", substring = true).performScrollTo(); gambar("skp_ak_${n}_5_maju")
        rule.onNodeWithText("Lengkapi sekarang").performScrollTo().performClick(); rule.onNodeWithText("Lihat 1 aktivitas").performScrollTo(); gambar("skp_ak_${n}_6_periksa")
        rule.onNodeWithText("1 sesuai catatan").performScrollTo().performClick(); rule.onNodeWithText("Isi 2 rencana sekaligus").assertExists()
        rule.onNodeWithText("Lihat 1 aktivitas").performScrollTo().performClick(); rule.onNodeWithText("Menyusun Rencana Kerja Tahunan").assertExists(); gambar("skp_ak_${n}_7_lihat")
    }
    @Test fun aktivitasTerang() = alurAktivitas("terang", false)
    @Test fun aktivitasGelap() = alurAktivitas("gelap", true)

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
    @org.junit.Before fun bersih() { val c = PortalSnack::class.java.getDeclaredMethod("setMessage", String::class.java); c.isAccessible = true; c.invoke(PortalSnack, null as String?) }
    private fun pasang(gelap: Boolean, data: SkpSemua = SkpSemua(listOf(contoh().let { c -> c.copy(periode = c.periode.map { p -> p.copy(rhk = p.rhk!!.map { r -> if (r.no == "2" && p.nilai.isBlank()) r.copy(aspek = r.aspek.map { it.copy(catatan = "Lengkapi bukti dukungnya") }) else r }) }) }), "Pemberitahuan contoh. Pemeliharaan berkala setiap hari pukul 19.00 WIB.", listOf(t("2026-01-01") to t("2026-12-31"), t("2025-01-01") to t("2025-12-31")))) {
        RuntimeEnvironment.getApplication().getSharedPreferences("skp", 0).edit().clear().commit()
        k = SkpKendali(RuntimeEnvironment.getApplication(), data, false)
        rule.setContent { PenagayaTheme(darkTheme = gelap) { SkpScreen(k, gelap, hari) {} } }
    }

    private fun jelajah(n: String, gelap: Boolean) {
        pasang(gelap); gambar("skp_${n}_1_utama")
        rule.onNodeWithText("Perbarui").performScrollTo(); gambar("skp_${n}_2_utama_bawah")
        rule.onNodeWithText("Baca").performScrollTo().performClick(); gambar("skp_${n}_3_catatan"); rule.onNodeWithText("Tutup").performClick()
        rule.onAllNodesWithText("Catatan di 1 rencana").assertCountEquals(0)
        rule.onNodeWithText("Lengkapi sekarang").performScrollTo().performClick(); gambar("skp_${n}_4_periksa")
        rule.onNodeWithText("Isi rencana 2").assertExists(); rule.onNodeWithText("Rencana 1 menunggu jumlah", substring = true).assertExists()
        rule.onNodeWithText("12 sesuai target").performScrollTo().performClick()
        rule.onNodeWithText("Isi 2 rencana sekaligus").assertExists(); rule.onNodeWithText("10 formulir", substring = true).assertExists()
        rule.onAllNodesWithContentDescription("Kurangi jumlah")[0].performScrollTo().performClick(); rule.onNodeWithText("11").assertExists(); gambar("skp_${n}_5_periksa_siap")
        rule.onAllNodesWithText("Ubah")[0].performScrollTo().performClick(); gambar("skp_${n}_6_ubah"); rule.onNodeWithText("Selesai").performClick()
        rule.onNodeWithText("11").assertExists()
        rule.onNodeWithText("Isi 2 rencana sekaligus").performClick(); rule.waitForIdle()
        assertFalse(k.lembar); assertTrue(k.portal); assertEquals(10, k.tampilan!!.jumlah); assertEquals("11 berkas", (k.mesin!!.tugas as SkpTugas.Isi).langkah[1].satu)
    }
    @Test fun terang() = jelajah("terang", false)
    @Test fun gelap() = jelajah("gelap", true)
    @Test @Config(fontScale = 1.6f) fun hurufBesar() = jelajah("huruf160", false)
    @Test @Config(qualifiers = "in-rID-w1280dp-h800dp-land-notnight-mdpi") fun tablet() = jelajah("tablet", false)

    @Test fun pertamaKali() {
        pasang(false, SkpSemua()); gambar("skp_pembuka")
        rule.onNodeWithText("Arti istilah").performScrollTo().performClick(); gambar("skp_istilah"); rule.onNodeWithText("Tutup").performClick()
        rule.onNodeWithText("Lihat contoh hasilnya").performClick(); gambar("skp_contoh"); rule.onNodeWithText("Ini contoh, bukan SKP Anda").assertExists()
        rule.onNodeWithText("Perbarui").performScrollTo().performClick(); rule.waitForIdle(); assertFalse("contoh tidak membuka portal", k.portal)
        rule.onNodeWithText("Tutup contoh").performClick(); rule.onNodeWithText("Mulai").performScrollTo().performClick(); assertTrue(k.portal)
    }
    @Test fun menuDanFolder() {
        pasang(false); rule.onNodeWithContentDescription("Pilihan SKP").performClick(); gambar("skp_menu"); rule.onNodeWithText("Folder Google Drive").performClick(); gambar("skp_folder")
        rule.onNodeWithText("Baru tiap periode").performClick(); rule.onNodeWithText("Tutup").performClick(); rule.onNodeWithText("Lengkapi sekarang").performScrollTo().performClick()
        rule.onAllNodesWithText("Tautan Drive belum ada")[0].assertExists()
    }
    @Test fun rhkBedaTautan() {
        pasang(false); rule.onNodeWithText("Lengkapi sekarang").performClick(); rule.onNodeWithText("1 rencana sudah lengkap").performScrollTo().performClick()
        rule.onNodeWithText("Terlaksananya", substring = true).performScrollTo().performClick(); rule.onNodeWithText("Ganti").performScrollTo().performClick(); rule.onNodeWithText("Selesai").performClick()
        rule.onNodeWithText("Isi 2 rencana sekaligus").assertExists(); gambar("skp_beda_tautan")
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
    private fun tp(s: SkpMesin.Tahap, p: String = "", i: Int = 0, m: Boolean = false, j: Boolean = false, n: Int = 10) = SkpTampilan(s, p, i, n, lk, m, 0, j, 1, 3)

    @Test fun penandaHeader() {
        penanda(false, listOf(tp(SkpMesin.Tahap.MASUK, "Buka layanan e-Kinerja seperti biasa") to SkpTugas.Baca(), tp(SkpMesin.Tahap.JALAN) to SkpTugas.Baca(), tp(SkpMesin.Tahap.TERISI, i = 1) to isi10,
            tp(SkpMesin.Tahap.SIAP, i = 2, j = true) to isi10, tp(SkpMesin.Tahap.GAGAL, "x") to isi10), -1)
        gambar("skp_penanda_1"); rule.onAllNodesWithText("Batal").assertCountEquals(0)
        rule.onAllNodesWithContentDescription("Keterangan SKP, SKP")[0].performClick(); rule.onNodeWithText("Batal").assertExists(); gambar("skp_penanda_2_masuk")
    }
    @Test fun penandaTerisi() { penanda(false, listOf(tp(SkpMesin.Tahap.TERISI, i = 1) to isi10), 0); rule.onNodeWithText("Jeda").assertExists(); gambar("skp_penanda_3_terisi") }
    @Test @Config(fontScale = 1.6f) fun penandaGagal() { penanda(true, listOf(tp(SkpMesin.Tahap.SIAP, "Belum tersimpan di e-Kinerja", 2, true, true) to isi10), 0); rule.onNodeWithText("Coba lagi").assertExists(); gambar("skp_penanda_4_gagal") }
}

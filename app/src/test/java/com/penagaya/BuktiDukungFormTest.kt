package com.penagaya

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.net.Uri
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isPopup
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performTextReplacement
import kotlinx.coroutines.flow.first
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.itextpdf.kernel.pdf.PdfDocument
import com.itextpdf.kernel.pdf.PdfReader
import com.itextpdf.kernel.pdf.canvas.parser.PdfTextExtractor
import com.penagaya.data.BuktiDukungTemplate
import com.penagaya.data.TemplatePreferences
import com.penagaya.data.database.entity.UserProfile
import com.penagaya.ui.BuktiDukungForm
import com.penagaya.ui.IsianBuktiDukung
import com.penagaya.ui.JenisBukti
import com.penagaya.ui.theme.PenagayaTheme
import com.penagaya.util.BuktiDukungExporter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File

/** Formulir dan PDF Bukti Dukung. Hasil: app/build/screenshots/bukti/ */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = PenagayaApplication::class)
class BuktiDukungFormTest {
    @get:Rule val rule = createEmptyComposeRule()
    private val out = File("build/screenshots/bukti").apply { mkdirs() }
    private val context get() = ApplicationProvider.getApplicationContext<Context>()
    private val profil = UserProfile(
        name = "Ahmad Fauzi, S.Ag.", nip = "198501012010011001", position = "Penyuluh Agama Islam Ahli Pertama", rank = "Penata Muda", group = "III/a",
        pejabatKuaName = "Drs. H. Mahmud Yusuf, M.Ag.", pejabatKuaNip = "197001011995031001", lokasi = "Trenggalek", jabatanPegawai = "Penyuluh Agama Islam"
    )

    private fun foto(w: Int = 1600, h: Int = 1200): Uri {
        val b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888); val c = Canvas(b); val p = Paint()
        c.drawColor(Color.rgb(233, 223, 200)); p.color = Color.rgb(138, 90, 60); c.drawRect(0f, h * 0.7f, w.toFloat(), h.toFloat(), p)
        p.color = Color.rgb(15, 118, 110); c.drawRect(w * 0.35f, h * 0.12f, w * 0.65f, h * 0.4f, p)
        return Uri.fromFile(File(context.cacheDir, "foto_$w.jpg").apply { outputStream().use { b.compress(Bitmap.CompressFormat.JPEG, 90, it) } })
    }

    private fun isi(i: IsianBuktiDukung) = i.apply {
        jenis = JenisBukti.UMUM; isiDariProfil(profil); sasaran = "Majelis Taklim Al-Hidayah"; alamat = "RT 01/RW 02, Ngantru, Kec. Trenggalek, Kab. Trenggalek"
        waktu = "08.00 - 10.00"; materi = "Keutamaan sedekah dan kepedulian sosial"; tanggalMillis = 1_798_000_000_000L
    }

    private fun ttd(nama: String) = File(context.filesDir, nama).outputStream().use { o ->
        val b = Bitmap.createBitmap(480, 210, Bitmap.Config.ARGB_8888)
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(30, 58, 138); strokeWidth = 8f; style = Paint.Style.STROKE }
        Canvas(b).drawPath(android.graphics.Path().apply { moveTo(30f, 150f); cubicTo(100f, -20f, 140f, 40f, 110f, 180f); cubicTo(200f, 40f, 250f, 60f, 220f, 170f); cubicTo(300f, 60f, 380f, 80f, 450f, 90f) }, p)
        b.compress(Bitmap.CompressFormat.PNG, 100, o)
    }

    private fun pdf(nama: String, i: IsianBuktiDukung, p: UserProfile? = profil, ttd: Boolean = true): Pair<Int, List<String>> {
        val o = ByteArrayOutputStream()
        BuktiDukungExporter.export(context, i.data(), p, i.foto, ttd, ttd, o)
        File(out, "$nama.pdf").writeBytes(o.toByteArray())
        val d = PdfDocument(PdfReader(ByteArrayInputStream(o.toByteArray())))
        return (d.numberOfPages to (1..d.numberOfPages).map { PdfTextExtractor.getTextFromPage(d.getPage(it)) }).also { d.close() }
    }

    @Test fun pdfRapiSatuHalaman() {
        ttd("signature_atasan.png"); ttd("signature_pegawai.png")
        val (hal, teks) = pdf("pdf_1_biasa", isi(IsianBuktiDukung()).apply { foto = foto() })
        assertEquals(1, hal)
        for (t in listOf("Kepala KUA Trenggalek", "Penyuluh Agama Islam", "Pangkat/Golongan", "Sasaran/Binaan", "Desember 2026"))
            assertTrue("$t tidak ada:\n${teks[0]}", teks[0].contains(t))
        // Nama Lengkap Pegawai di Profil kosong: nama dan NIP dari formulir dipakai, jadi tertulis di tabel dan di tanda tangan
        assertEquals(2, Regex("Ahmad Fauzi").findAll(teks[0]).count())
        assertEquals(2, Regex("198501012010011001").findAll(teks[0]).count())
        assertEquals(1, pdf("pdf_2_tanpa-foto-ttd", isi(IsianBuktiDukung()), ttd = false).first)
        assertEquals(1, pdf("pdf_3_foto-tegak", isi(IsianBuktiDukung()).apply { foto = foto(1200, 1600) }).first)
        val panjang = isi(IsianBuktiDukung()).apply { foto = foto(); materi = "Pentingnya menjaga silaturahmi dan kepedulian sosial di tengah masyarakat. ".repeat(12).trim() }
        val (hp, tp) = pdf("pdf_4_materi-panjang", panjang)
        assertEquals(1, hp); assertTrue(tp[0].contains("Mengetahui Atasan Langsung"))
        // Sangat panjang: boleh dua halaman, tetapi tidak ada isi yang hilang
        val sangat = isi(IsianBuktiDukung()).apply { materi = "Pentingnya menjaga silaturahmi dan kepedulian sosial. ".repeat(60) + "AKHIR" }
        val (hs, ts) = pdf("pdf_5_sangat-panjang", sangat)
        assertTrue(hs >= 2); assertTrue(ts.joinToString().contains("AKHIR"))
    }

    @Test fun namaBerkasHanyaTanggal() {
        fun n(y: Int, m: Int, d: Int) = IsianBuktiDukung().apply { tanggalMillis = java.util.Calendar.getInstance().apply { set(y, m - 1, d, 8, 0) }.timeInMillis }.namaBerkas()
        assertEquals("24 Des 2026.pdf", n(2026, 12, 24)); assertEquals("5 Agu 2026.pdf", n(2026, 8, 5)); assertEquals("1 Mei 2027.pdf", n(2027, 5, 1))
    }

    @Test fun jabatanAtasanMengikutiProfil() {
        fun j(a: String, l: String = "Trenggalek") = BuktiDukungExporter.jabatanAtasan(a, l)
        assertEquals("Kepala KUA Trenggalek", j(""))
        assertEquals("Kepala KUA Trenggalek", j("Kepala KUA"))
        assertEquals("Plt. Kepala KUA Trenggalek", j("Plt. Kepala KUA"))
        assertEquals("Plt. Kepala KUA Pogalan", j("Plt. Kepala KUA Pogalan"))
        assertEquals("Kepala Seksi Bimas Islam", j("Kepala Seksi Bimas Islam"))
        assertEquals("Kepala KUA", j("", ""))
        assertEquals("Kepala KUA Trenggalek", j("", "Kecamatan Trenggalek"))
    }

    @Test fun jabatanPegawaiMengikutiProfil() {
        val guru = profil.copy(position = "Guru Ahli Muda", jabatanPegawai = "Guru Pendidikan Agama Islam")
        val (_, teks) = pdf("pdf_6_guru", IsianBuktiDukung().apply { jenis = JenisBukti.UMUM; isiDariProfil(guru) }, guru, ttd = false)
        assertTrue(teks[0].contains("Guru Pendidikan Agama Islam")); assertTrue(!teks[0].contains("Penyuluh Agama Islam"))
        assertEquals("Guru Ahli Muda", BuktiDukungExporter.jabatanPegawai("", "Guru Ahli Muda"))
    }

    @Test fun templateMenyimpanJenisDanYangLamaTetapTerbaca() {
        val a = isi(IsianBuktiDukung()).apply { jenis = JenisBukti.MANUAL; judulManual = "JUDUL"; subjudulManual = "Sub" }
        fun ulang(t: BuktiDukungTemplate) = TemplatePreferences.bacaJson(TemplatePreferences.tulisJson(listOf(t))).single()
        val b = IsianBuktiDukung().apply { terapkan(ulang(a.jadiTemplate("x"))) }
        assertEquals(JenisBukti.MANUAL, b.jenis); assertEquals("JUDUL", b.data().judul); assertEquals(a.materi, b.materi)
        // Tersimpan oleh APK rilis 2.0 sampai 2.0.3: nama kolom berupa huruf, belum ada jenis
        val t = TemplatePreferences.bacaJson(LAMA).also { assertEquals(2, it.size) }
        val c = IsianBuktiDukung().apply { jenis = JenisBukti.KHUSUS; terapkan(t[0]) }
        assertEquals(JenisBukti.KHUSUS, c.jenis)
        assertEquals(listOf("Majelis Lama", "Ngares", "19.00", "Fikih", "Terlampir"), listOf(c.sasaran, c.alamat, c.waktu, c.materi, c.keterangan))
        assertEquals("Kedua", t[1].name); assertEquals("", t[1].materi)
        assertEquals(t, TemplatePreferences.bacaJson(TemplatePreferences.tulisJson(t)))
        assertTrue(TemplatePreferences.bacaJson("rusak{").isEmpty()); assertTrue(TemplatePreferences.bacaJson(null).isEmpty())
    }

    @Test fun templateLamaBisaDipilihDariFormulir() {
        kotlinx.coroutines.runBlocking { TemplatePreferences.restoreTemplatesJson(context, LAMA) }
        ActivityScenario.launch(ComponentActivity::class.java).use { sc ->
            val isian = IsianBuktiDukung()
            sc.onActivity { a -> a.setContent { PenagayaTheme(darkTheme = false) { BuktiDukungForm(isian, profil, false, true, false, true, false, {}, {}, {}, {}, {}, {}) } } }
            rule.onNodeWithText("Template").performClick()
            rule.waitUntil(5000) { rule.onAllNodesWithText("Rutin Lama").fetchSemanticsNodes().isNotEmpty() }
            rule.onNodeWithText("Rutin Lama").performClick(); rule.waitForIdle()
            assertEquals("Majelis Lama", isian.sasaran)
            assertTrue(rule.onAllNodesWithText("Majelis Lama").fetchSemanticsNodes().isNotEmpty())
        }
    }

    @Test fun namaTemplateTerisiOtomatisDariSasaran() {
        assertEquals("Binaan Umum", IsianBuktiDukung().apply { jenis = JenisBukti.UMUM }.namaTemplateBawaan)
        assertEquals("Al-Falah Ngantru", IsianBuktiDukung().apply { sasaran = "  Al-Falah\n Ngantru " }.namaTemplateBawaan)
        fun tersimpan() = kotlinx.coroutines.runBlocking { TemplatePreferences.getTemplates(context).first() }.map { it.name }
        kotlinx.coroutines.runBlocking { TemplatePreferences.restoreTemplatesJson(context, "[]") }
        ActivityScenario.launch(ComponentActivity::class.java).use { sc ->
            val isian = isi(IsianBuktiDukung())
            sc.onActivity { a -> a.setContent { PenagayaTheme(darkTheme = false) { BuktiDukungForm(isian, profil, false, true, false, true, false, {}, {}, {}, {}, {}, {}) } } }
            fun simpan(ubah: () -> Unit) {
                val n = tersimpan().size
                rule.onNodeWithContentDescription("Simpan isian sebagai template").performClick(); rule.waitForIdle()
                ubah(); rule.waitForIdle()
                rule.onNodeWithText("Simpan").performClick()
                rule.waitUntil(5000) { tersimpan().size == n + 1 }; rule.waitForIdle()
            }
            fun kolom() = rule.onNode(hasSetTextAction() and hasAnyAncestor(isDialog()))
            simpan { kolom().assert(hasText("Majelis Taklim Al-Hidayah")) }
            simpan { rule.onNodeWithContentDescription("Hapus teks").performClick() }
            simpan { kolom().performTextReplacement("Rutinan Kamis") }
        }
        assertEquals(listOf("Majelis Taklim Al-Hidayah", "Majelis Taklim Al-Hidayah", "Rutinan Kamis"), tersimpan().sorted())
    }

    /** Jenis kegiatan kosong dulu; kolom lain, template, dan pratinjau baru terbuka sesudah jenisnya dipilih. */
    @Test fun kolomTerkunciSampaiJenisDipilih() {
        for ((i, q) in listOf("in-rID-w360dp-h800dp-port-notnight-xxhdpi", "in-rID-w320dp-h568dp-port-notnight-xhdpi", "in-rID-w780dp-h360dp-land-notnight-xxhdpi", "in-rID-w360dp-h800dp-port-notnight-xxhdpi").withIndex()) {
            RuntimeEnvironment.setQualifiers(q); RuntimeEnvironment.setFontScale(if (i == 1) 1.3f else 1f); val gelap = i == 3
            ActivityScenario.launch(ComponentActivity::class.java).use { sc ->
                val isian = IsianBuktiDukung(); var pratinjau = 0
                sc.onActivity { a -> a.setContent { PenagayaTheme(darkTheme = gelap) { BuktiDukungForm(isian, profil, gelap, true, false, true, false, {}, {}, {}, {}, {}, { pratinjau++ }) } } }
                rule.waitForIdle(); org.junit.Assert.assertNull(isian.jenis); gambar(sc, "terkunci_${i}_awal")
                val kolom = listOf("Sasaran/binaan", "Alamat", "Waktu", "Materi/tema", "Keterangan")
                for (k in kolom) rule.onNodeWithContentDescription(k).assertIsNotEnabled()
                rule.onNodeWithContentDescription("Alamat").performScrollTo().performClick(); rule.waitForIdle()
                assertEquals("Pilih jenis kegiatan dulu", org.robolectric.shadows.ShadowToast.getTextOfLatestToast()); org.robolectric.shadows.ShadowToast.reset()
                rule.onNodeWithText("Tanggal").performScrollTo().performClick(); rule.waitForIdle(); rule.onAllNodes(isDialog()).assertCountEquals(0)
                rule.onNodeWithText("Pratinjau PDF").performClick(); rule.onNodeWithContentDescription("Simpan isian sebagai template").performClick(); rule.waitForIdle()
                assertEquals(0, pratinjau); rule.onAllNodes(isDialog()).assertCountEquals(0); assertEquals("Pilih jenis kegiatan dulu", org.robolectric.shadows.ShadowToast.getTextOfLatestToast())
                rule.onNodeWithText("Pilih jenis kegiatan").performScrollTo().performClick(); rule.waitForIdle(); rule.onNode(hasText("Binaan Khusus") and hasAnyAncestor(isPopup())).performClick(); rule.waitForIdle()
                assertEquals(JenisBukti.KHUSUS, isian.jenis); for (k in kolom) rule.onNodeWithContentDescription(k).assertIsEnabled()
                rule.onNodeWithContentDescription("Alamat").performScrollTo().performTextReplacement("Ngantru"); assertEquals("Ngantru", isian.alamat)
                rule.onNodeWithText("Pratinjau PDF").performClick(); rule.waitForIdle(); assertEquals(1, pratinjau); gambar(sc, "terkunci_${i}_terbuka")
                isian.reset(); rule.waitForIdle(); rule.onNodeWithText("Pilih jenis kegiatan").assertExists()
            }
        }
        RuntimeEnvironment.setFontScale(1f)
    }

    @Test fun semuaJenisKegiatanBisaDipilih() {
        for ((q, nama) in listOf("in-rID-w360dp-h800dp-port-notnight-xxhdpi" to "tegak", "in-rID-w780dp-h360dp-land-notnight-xxhdpi" to "lanskap")) {
            RuntimeEnvironment.setQualifiers(q)
            ActivityScenario.launch(ComponentActivity::class.java).use { sc ->
                val isian = IsianBuktiDukung()
                sc.onActivity { a -> a.setContent { PenagayaTheme(darkTheme = false) { BuktiDukungForm(isian, profil, false, true, false, true, false, {}, {}, {}, {}, {}, {}) } } }
                for (j in JenisBukti.entries.drop(1) + JenisBukti.UMUM) {
                    rule.onNode(hasText(if (isian.jenis == null) "Pilih jenis kegiatan" else "Jenis kegiatan")).performScrollTo().performClick(); rule.waitForIdle()
                    val pilihan = rule.onNode(hasText(j.nama) and hasAnyAncestor(isPopup()))
                    if (j == JenisBukti.KHUSUS) {
                        for (k in JenisBukti.entries) rule.onNode(hasText(k.nama) and hasAnyAncestor(isPopup())).assertExists()
                        rule.onNode(isPopup()).fetchSemanticsNode().root.let { r ->
                            val v = (r as androidx.compose.ui.platform.ViewRootForTest).view.rootView
                            val b = Bitmap.createBitmap(v.width, v.height, Bitmap.Config.ARGB_8888); v.draw(Canvas(b))
                            File(out, "menu_jenis_$nama.png").outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) }
                        }
                    }
                    pilihan.performScrollTo().performClick(); rule.waitForIdle()
                    assertEquals(j, isian.jenis)
                    rule.onAllNodes(isPopup()).assertCountEquals(0)
                    if (j == JenisBukti.MANUAL) assertTrue(rule.onAllNodesWithText("Judul laporan").fetchSemanticsNodes().isNotEmpty())
                }
            }
        }
    }

    private val LAMA = """[{"a":"1","b":"Rutin Lama","c":"Majelis Lama","d":"Ngares","e":"19.00","f":"Fikih","g":"Terlampir"},{"a":"2","b":"Kedua","c":"S"}]"""

    @Test fun tampilanDiBeberapaUkuran() {
        for ((w, h, dpi) in listOf(Triple(280, 653, "xxhdpi"), Triple(360, 800, "xxhdpi"), Triple(436, 970, "xxhdpi"), Triple(915, 412, "xxhdpi"), Triple(777, 1163, "xhdpi"), Triple(1163, 777, "xhdpi")))
            for (gelap in listOf(false, true)) for (huruf in if (gelap) listOf(1f) else listOf(1f, 1.3f)) {
                RuntimeEnvironment.setQualifiers("in-rID-w${w}dp-h${h}dp-${if (w > h) "land" else "port"}-notnight-$dpi")
                RuntimeEnvironment.setFontScale(huruf)
                ActivityScenario.launch(ComponentActivity::class.java).use { sc ->
                    val isian = isi(IsianBuktiDukung()).apply { foto = foto() }
                    sc.onActivity { a -> a.setContent { PenagayaTheme(darkTheme = gelap) { BuktiDukungForm(isian, profil, gelap, true, false, true, false, {}, {}, {}, {}, {}, {}) } } }
                    rule.waitForIdle()
                    val nama = "form_${w}x${h}_${if (gelap) "gelap" else "terang"}_${(huruf * 100).toInt()}"
                    gambar(sc, "${nama}_atas")
                    if (w == 360) { rule.onNodeWithText("Ubah").performClick(); rule.waitForIdle(); gambar(sc, "${nama}_identitas"); rule.onNodeWithText("Tutup").performClick() }
                    rule.onNodeWithText("Belum ada tanda tangan").performScrollTo()
                    rule.waitUntil(5000) { rule.onAllNodesWithText("Ganti").fetchSemanticsNodes().isNotEmpty() }
                    Thread.sleep(400); rule.waitForIdle()
                    gambar(sc, "${nama}_bawah")
                }
            }
    }

    private fun gambar(sc: ActivityScenario<ComponentActivity>, nama: String) = sc.onActivity { a ->
        val v = a.window.decorView
        val b = Bitmap.createBitmap(v.width, v.height, Bitmap.Config.ARGB_8888); v.draw(Canvas(b))
        File(out, "$nama.png").outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }
}

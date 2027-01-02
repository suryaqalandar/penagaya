package com.penagaya

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.dp
import com.penagaya.ui.*
import com.penagaya.ui.theme.PenagayaTheme
import com.penagaya.util.PenaKoreksi
import com.penagaya.util.PenaPeriksa
import com.penagaya.util.PenaPeriksa.Jenis
import com.penagaya.util.PenaPeriksa.Temuan
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** Halaman fitur Pena AI di berbagai ukuran: app/build/screenshots/penafitur-*.png */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "in-rID-w384dp-h832dp-notnight-xhdpi", application = android.app.Application::class)
class PenaFiturScreenshotTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    private fun layar(nama: String, gelap: Boolean = false, judul: String? = null, isi: @Composable ColumnScope.(PenaWarna) -> Unit) {
        rule.setContent { PenagayaTheme(darkTheme = gelap, forceFontDark = gelap) {
            val w = remember { PenaWarna(gelap) }
            if (judul != null) PenaPageIsi(judul, "Pena AI", gelap, sempit = true, actions = { PageAction(Icons.Default.Close, "Tutup", w.teks) {} }) { isi(w) }
            else Column(Modifier.fillMaxSize().background(if (gelap) Color(0xFF0F172A) else Color(0xFFFBFBFD)).padding(top = 24.dp)) { isi(w) }
        } }
        rule.waitForIdle(); foto(nama)
    }
    private fun foto(nama: String) = rule.runOnIdle {
        val v = rule.activity.window.decorView; val b = Bitmap.createBitmap(v.width, v.height, Bitmap.Config.ARGB_8888); v.draw(Canvas(b))
        File("build/screenshots").mkdirs(); File("build/screenshots/penafitur-$nama.png").outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private val asli = "Nyiapaken Sangu Takwa\n\nAllah Ta'ala mamerangi kita bilih nikmat menika badhe dipun tambah menawi kita syukur. Sumangga kita enget.\n\nنِعْمَتِي بِالتَّوْحِيدِ والطّاعَة\n\nNgenani ayat mau, Imam al-Mahalli lan Imam as-Suyuthi nerangaken bab syukur.\n\nAja ngantos umur kita muspra tanpa amal.\n\n(QS. Ali 'Imran: 103)"
    private val temuan = listOf(
        Temuan(listOf(2), Jenis.ARTI, "mamerangi", "paring pawarta dhateng", "Mamerangi berarti memerangi. Yang dimaksud memberitahukan."),
        Temuan(listOf(4), Jenis.HARAKAT, "نِعْمَتِي بِالتَّوْحِيدِ والطّاعَة", "نِعْمَتِي بِالتَّوْحِيدِ وَالطَّاعَةِ", "Harakatnya belum lengkap. Gantinya diusulkan AI, periksa kembali sebelum dibacakan.", "والطّاعَة", "وَالطَّاعَةِ"),
        Temuan(listOf(6), Jenis.TOKOH, asli.lines()[6], asli.lines()[6].replace("al-Mahalli lan Imam ", ""), "Di Tafsir Al-Jalalain, al-Baqarah sampai al-Isra' ditulis as-Suyuthi, selebihnya al-Mahalli.", "al-Mahalli lan Imam as-Suyuthi", "as-Suyuthi"),
        Temuan(listOf(10), Jenis.SUSUNAN, "QS. Ali 'Imran: 103", "", "Ayat tentang persatuan ini kurang cocok dengan tema muhasabah."),
        Temuan(listOf(8, 9), Jenis.BAHASA, "aja ngantos", "sampun ngantos", bawaan = true)
    )
    private val hasil = PenaPeriksa.Hasil(temuan, ayatCocok = 5)

    private val naskah = "Nyiapaken Sangu Takwa\n\nKHUTBAH PERTAMA\n\nPara jamaah ingkang dipun rahmati Allah, puji saha syukur kita unjukaken dhumateng ngarsa dalem Allah Subhanahu wa Ta'ala."
    private val PN = "Periksa Naskah"
    private fun masukan(nama: String, teks: String, gelap: Boolean = false, sibuk: Boolean = false, galat: String? = null) = layar(nama, gelap, PN) { MasukanPeriksa(teks, {}, sibuk, galat, it, {}, {}, {}, {}) }
    @Test fun masukanKosong() { masukan("1-kosong", ""); rule.onNodeWithText("Tempel").assertIsDisplayed(); rule.onNodeWithText("Periksa").assertDoesNotExist() }
    @Test fun masukanIsi() {
        var t by mutableStateOf(naskah); layar("1a-isi", judul = PN) { MasukanPeriksa(t, { b -> t = b }, false, null, it, {}, {}, {}, {}) }
        rule.onNodeWithText("Periksa").assertIsEnabled(); rule.onNodeWithText("Kosongkan").performClick(); rule.waitForIdle(); foto("1b-dikosongkan")
        rule.onNodeWithText("Kembalikan naskah tadi").performClick(); rule.waitForIdle(); org.junit.Assert.assertEquals(naskah, t)
    }
    @Test fun masukanPendek() { masukan("1c-pendek", "Syukur nikmat", gelap = true); rule.onNodeWithText("Periksa").assertIsNotEnabled() }
    @Test fun masukanGalat() = masukan("1d-galat", naskah, galat = "Kuota Gemini sedang habis. Coba lagi nanti.")
    @Test fun masukanSibuk() { rule.mainClock.autoAdvance = false; masukan("1e-sibuk", naskah, sibuk = true) }
    @Config(sdk = [34], qualifiers = "in-rID-w800dp-h360dp-land-notnight-xhdpi", application = android.app.Application::class) @Test fun masukanMendatar() = masukan("1f-mendatar", naskah)
    @Config(sdk = [34], qualifiers = "in-rID-w320dp-h568dp-notnight-xhdpi", application = android.app.Application::class, fontScale = 1.6f) @Test fun masukanKecilBesar() = masukan("1g-kecil-160", "")

    @Composable private fun ColumnScope.Hasil(h: PenaPeriksa.Hasil, p: Map<Int, Boolean>, w: PenaWarna, obrolan: Boolean = true, ubah: (Map<Int, Boolean>) -> Unit = {}) = HasilPeriksa(h, asli, p, w, ubah, {}, {}, {}, {}, if (obrolan) ({}) else null, {})
    private fun temuanLayar(nama: String, gelap: Boolean = false, obrolan: Boolean = true) {
        var p by mutableStateOf<Map<Int, Boolean>>(emptyMap())
        layar(nama, gelap, PN) { Hasil(hasil, p, it, obrolan) { b -> p = b } }
        rule.onNodeWithText("5 temuan").assertIsDisplayed(); rule.onNodeWithText("Betulkan Semua (4)").performClick(); rule.waitForIdle()
        // Saran tanpa pengganti tidak ikut dianggap dibetulkan
        org.junit.Assert.assertEquals(setOf(0, 1, 2, 4), p.keys); p = p + (3 to false); rule.waitForIdle(); foto("$nama-selesai")
        rule.onNodeWithText("Selesai").assertIsDisplayed(); rule.onNodeWithText(if (obrolan) "Pakai di Obrolan" else "Simpan ke Catatan").assertIsDisplayed()
        rule.onAllNodesWithText("Urungkan").onFirst().performClick(); rule.waitForIdle(); org.junit.Assert.assertFalse(0 in p)
    }
    @Test fun temuanTerang() = temuanLayar("2-temuan")
    @Test fun temuanGelap() = temuanLayar("2b-temuan-gelap", gelap = true, obrolan = false)
    @Config(sdk = [34], qualifiers = "in-rID-w320dp-h568dp-notnight-xhdpi", application = android.app.Application::class) @Test fun temuanKecil() = temuanLayar("2c-temuan-kecil", obrolan = false)
    @Config(sdk = [34], qualifiers = "in-rID-w800dp-h360dp-land-notnight-xhdpi", application = android.app.Application::class) @Test fun temuanMendatar() = layar("2e-temuan-mendatar", judul = PN) { Hasil(hasil, emptyMap(), it) }
    @Config(sdk = [34], qualifiers = "in-rID-w800dp-h1280dp-notnight-mdpi", application = android.app.Application::class) @Test fun temuanTablet() = layar("2f-temuan-tablet", judul = PN) { Hasil(hasil, emptyMap(), it) }
    @Config(sdk = [34], qualifiers = "in-rID-w360dp-h800dp-notnight-xhdpi", application = android.app.Application::class, fontScale = 1.6f) @Test fun temuanHurufBesar() = layar("2d-temuan-160", judul = PN) { Hasil(hasil, mapOf(0 to true), it) }
    @Test fun bersih() { layar("3-bersih", judul = PN) { Hasil(PenaPeriksa.Hasil(emptyList(), 3), emptyMap(), it, false) }; rule.onNodeWithText("Lihat Naskah").assertIsDisplayed() }
    @Test fun belumLengkap() { layar("3b-belum-lengkap", judul = PN) { Hasil(PenaPeriksa.Hasil(emptyList(), 0, ayatTidakTerbaca = true), emptyMap(), it, false) }; rule.onNodeWithText("Periksa Ulang").assertIsDisplayed() }
    private val catatan = (1..8).map { com.penagaya.data.database.entity.Note(it.toLong(), listOf("Khutbah Syukur", "Kultum Menjaga Lisan", "", "Materi Bimwin tentang Lima Pilar Keluarga Sakinah untuk Calon Pengantin")[it % 4], "Para jamaah ingkang dipun rahmati Allah, sumangga kita njagi lisan saking ghibah saha goroh ing sadinten-dinten.", "", "", updatedAt = 1000L * it) }
    @Test fun pilihCatatan() { layar("3c-catatan", judul = "Pilih Catatan") { PilihCatatan(catatan, it) {} }; rule.onNode(hasSetTextAction()).performTextInput("bimwin"); rule.waitForIdle(); rule.onAllNodesWithText("Kultum Menjaga Lisan").assertCountEquals(0) }

    private val CONTOH = "Ngenani ayat wau, Imam as-Suyuthi nerangaken bab syukur."
    private val kata = listOf("nggilut" to "nindakaken", "tamper" to "tameng rohani", "wasis" to "pinter", "ngupadi kasarasan" to "ngupados kesarasan lahir batos").map { PenaKoreksi.Butir(it.first, it.second, true) } + PenaKoreksi.Butir("mau", "wau", true, false, CONTOH)
    @Test fun tawaran() { var diingat = false; layar("4-tawaran") { Box(Modifier.padding(20.dp)) { TawaranIngat(listOf(kata[0], kata[3]), it, {}) { diingat = true } } }; rule.onNodeWithText("Ingat").performClick(); org.junit.Assert.assertTrue(diingat) }
    private fun koreksi(nama: String, gelap: Boolean = false) {
        val c = rule.activity; PenaKoreksi.ingat(c, kata)
        try {
            layar(nama, gelap, "Koreksi Saya") { IsiKoreksi(it, {}, {}) }
            rule.onNodeWithContentDescription("Hapus koreksi nggilut").performClick(); rule.waitForIdle(); rule.onNodeWithContentDescription("nggilut menjadi nindakaken").assertDoesNotExist(); foto("$nama-dihapus")
            rule.onNodeWithText("Urungkan").performClick(); rule.waitForIdle(); rule.onNodeWithContentDescription("nggilut menjadi nindakaken").assertExists()
        } finally { PenaKoreksi.daftar.forEach { PenaKoreksi.hapus(c, it) } }
    }
    @Test fun koreksiTerang() = koreksi("5-koreksi")
    @Config(sdk = [34], qualifiers = "in-rID-w320dp-h568dp-notnight-xhdpi", application = android.app.Application::class, fontScale = 1.6f) @Test fun koreksiKecilBesar() = koreksi("5b-koreksi-kecil-160", true)
    private fun ingatPeriksa(nama: String, gelap: Boolean = false) {
        val naskahJawa = "Njagi Lisan\n\nPara jamaah ingkang dipun rahmati Allah, sumangga kita njagi lisan saking ghibah saha goroh, awit menika badhe ngrisak amal kita sedaya.\n\nSampun ngantos umur kita muspra tanpa amal ingkang sae ing ngarsanipun Allah."
        val t = listOf(Temuan(listOf(2), Jenis.BAHASA, "ngrisak", "ngrusak"), Temuan(listOf(4), Jenis.EJAAN, "muspra", "muspro"), Temuan(listOf(2), Jenis.ARTI, "goroh", "dora"))
        var p by mutableStateOf<Map<Int, Boolean>>(emptyMap()); val c = rule.activity
        try {
            layar(nama, gelap, PN) { HasilPeriksa(PenaPeriksa.Hasil(t), naskahJawa, p, it, { b -> p = b }, {}, {}, {}, {}, {}, {}) }
            rule.onAllNodesWithText("Ingat untuk seterusnya?").assertCountEquals(0); rule.onNodeWithText("Betulkan Semua (3)").performClick(); rule.waitForIdle()
            rule.onNodeWithText("Ingat untuk seterusnya?").assertIsDisplayed(); rule.onAllNodes(isToggleable()).assertCountEquals(2); rule.onAllNodes(isOn()).assertCountEquals(0); rule.onNodeWithText("Ingat").assertIsNotEnabled()
            rule.onAllNodes(isToggleable()).onFirst().performClick(); rule.waitForIdle(); foto("$nama-dicentang")
            rule.onNodeWithText("Ingat (1)").performScrollTo().performClick(); rule.waitForIdle(); rule.onAllNodesWithText("Ingat untuk seterusnya?").assertCountEquals(0)
            org.junit.Assert.assertEquals(listOf("ngrisak" to false), PenaKoreksi.daftar.map { it.lama to it.selalu })
        } finally { PenaKoreksi.daftar.forEach { PenaKoreksi.hapus(c, it) } }
    }
    @Test fun ingatDariPeriksa() = ingatPeriksa("10-ingat")
    @Config(sdk = [34], qualifiers = "in-rID-w360dp-h800dp-notnight-xhdpi", application = android.app.Application::class, fontScale = 1.6f) @Test fun ingatDariPeriksaBesar() = ingatPeriksa("10b-ingat-160", true)
    @Test fun formCara() { var b: PenaKoreksi.Butir? = null; layar("5g-form-cara", judul = "Ubah Koreksi") { FormKoreksi(kata.last(), it) { x -> b = x } }; rule.onNodeWithText("Selalu diganti").performClick(); rule.onNodeWithText("Simpan").performClick(); org.junit.Assert.assertEquals(kata.last().copy(selalu = true), b) }
    @Test fun formCaraGelap() = layar("5h-form-cara-gelap", true, "Ubah Koreksi") { FormKoreksi(kata.last(), it) {} }
    @Test fun koreksiKosong() = layar("5c-koreksi-kosong", judul = "Koreksi Saya") { IsiKoreksi(it, {}, {}) }
    @Test fun formKoreksi() {
        var b: PenaKoreksi.Butir? = null; layar("5d-form", judul = "Tambah Koreksi") { FormKoreksi(PenaKoreksi.Butir("", "", true), it) { x -> b = x } }
        rule.onNodeWithText("Simpan").assertIsNotEnabled(); rule.onNodeWithText("Kata yang dihindari").performTextInput("wigati"); rule.onNodeWithText("Gantinya").performTextInput("wigati"); rule.waitForIdle(); foto("5e-form-salah")
        rule.onNodeWithText("Gantinya masih sama dengan kata lama.").assertIsDisplayed(); rule.onNodeWithText("Gantinya").performTextReplacement("penting"); rule.onNodeWithText("Naskah Indonesia").performScrollTo().performClick(); rule.onNodeWithText("Simpan").performScrollTo().performClick()
        org.junit.Assert.assertEquals(PenaKoreksi.Butir("wigati", "penting", false), b)
    }
    @Config(sdk = [34], qualifiers = "in-rID-w320dp-h568dp-notnight-xhdpi", application = android.app.Application::class, fontScale = 1.6f) @Test fun formKoreksiBesar() = layar("5f-form-160", true, "Tambah Koreksi") { FormKoreksi(kata[3], it) {} }

    private fun butir(t: String, a: String, m: String, d: Long) = com.penagaya.util.PenaSampai.Butir(t, t, a, m, java.time.LocalDate.of(2027, 1, 1).toEpochDay() - d)
    private val sampai = listOf(butir("Syukur lan Muhasabah", "QS. Ibrahim: 7, QS. Al-Hasyr: 18", "Masjid Al-Ikhlas", 0), butir("Nyambut Sasi Rajab", "QS. At-Taubah: 36", "Masjid Baiturrahman", 21), butir("Njagi Lisan", "", "Masjid Al-Ikhlas", 56))
    @Test fun jadikan() { var b: com.penagaya.util.PenaJadikan.Bentuk? = null; layar("6-jadikan") { w -> IsiJadikan(w) { b = it } }; rule.onNodeWithText("Uraian Aktivitas").performClick(); org.junit.Assert.assertEquals(com.penagaya.util.PenaJadikan.Bentuk.URAIAN, b) }
    @Test fun peringatan() { layar("7-peringatan") { Box(Modifier.padding(20.dp)) { PeringatanSampai(sampai[0], it, {}, {}, {}) } } }
    @Test fun peringatanGelap() { layar("7b-peringatan-gelap", true) { Box(Modifier.padding(20.dp)) { PeringatanSampai(sampai[0], it, {}, {}, {}) } } }
    @Test fun daftarSampai() { layar("8-sampai", judul = "Sudah Disampaikan") { IsiSampai(sampai, it, {}, {}, {}, {}) }; rule.onNodeWithContentDescription("Hapus catatan Njagi Lisan").performClick(); rule.waitForIdle(); foto("8a-dihapus"); rule.onNodeWithText("Urungkan").assertIsDisplayed() }
    @Config(sdk = [34], qualifiers = "in-rID-w360dp-h800dp-notnight-xhdpi", application = android.app.Application::class, fontScale = 1.6f)
    @Test fun daftarSampaiBesar() { layar("8b-sampai-160", true, "Sudah Disampaikan") { IsiSampai(sampai, it, {}, {}, {}, {}) } }
    @Test fun catatSampai() {
        var hasil: com.penagaya.util.PenaSampai.Butir? = null
        layar("9-catat", judul = "Catat Sudah Disampaikan") { IsiCatatSampai(sampai[0].copy(tempat = ""), listOf("Masjid Al-Ikhlas", "Masjid Baiturrahman", "MT. At-Taubah"), it) { b -> hasil = b } }
        rule.onNodeWithText("Simpan").assertIsNotEnabled(); rule.onNodeWithText("Masjid Baiturrahman").performClick(); rule.onNodeWithText("Simpan").performClick(); org.junit.Assert.assertEquals("Masjid Baiturrahman", hasil?.tempat)
    }
    @Test fun sampaiKosong() = layar("8c-sampai-kosong", judul = "Sudah Disampaikan") { IsiSampai(emptyList(), it, {}, {}, {}, {}) }
    @Config(sdk = [34], qualifiers = "in-rID-w800dp-h360dp-land-notnight-xhdpi", application = android.app.Application::class) @Test fun sampaiMendatar() = layar("8d-sampai-mendatar", judul = "Sudah Disampaikan") { IsiSampai(sampai, it, {}, {}, {}, {}) }
    @Config(sdk = [34], qualifiers = "in-rID-w320dp-h568dp-notnight-xhdpi", application = android.app.Application::class, fontScale = 1.6f) @Test fun catatBesar() = layar("9b-catat-160", true, "Ubah Catatan") { IsiCatatSampai(sampai[0], listOf("Masjid Baiturrahman"), it) {} }
    @Config(sdk = [34], qualifiers = "in-rID-w320dp-h568dp-notnight-xhdpi", application = android.app.Application::class, fontScale = 1.6f) @Test fun peringatanBesar() = layar("7c-peringatan-160") { Box(Modifier.padding(20.dp)) { PeringatanSampai(sampai[0], it, {}, {}, {}) } }
    @Config(sdk = [34], qualifiers = "in-rID-w320dp-h568dp-notnight-xhdpi", application = android.app.Application::class, fontScale = 1.6f) @Test fun jadikanBesar() = layar("6b-jadikan-160", true) { w -> IsiJadikan(w) {} }
}

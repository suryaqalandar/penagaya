package com.penagaya

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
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

    private fun layar(nama: String, gelap: Boolean = false, isi: @Composable ColumnScope.(PenaWarna) -> Unit) {
        rule.setContent { PenagayaTheme(darkTheme = gelap, forceFontDark = gelap) { Column(Modifier.fillMaxSize().background(if (gelap) Color(0xFF0F172A) else Color(0xFFFBFBFD)).padding(top = 24.dp)) { isi(remember { PenaWarna(gelap) }) } } }
        rule.waitForIdle(); foto(nama)
    }
    private fun foto(nama: String) = rule.runOnIdle {
        val v = rule.activity.window.decorView; val b = Bitmap.createBitmap(v.width, v.height, Bitmap.Config.ARGB_8888); v.draw(Canvas(b))
        File("build/screenshots").mkdirs(); File("build/screenshots/penafitur-$nama.png").outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private val temuan = listOf(
        Temuan(listOf(1), Jenis.ARTI, "mamerangi", "paring pawarta", "\"Mamerangi\" berarti memerangi. Yang dimaksud: memberitahukan."),
        Temuan(listOf(2), Jenis.HARAKAT, "نِعْمَتِي بِالتَّوْحِيدِ والطّاعَة", "نِعْمَتِي بِالتَّوْحِيدِ وَالطَّاعَةِ", "Harakatnya belum lengkap. Gantinya diusulkan AI, periksa kembali sebelum dibacakan.", "والطّاعَة", "وَالطَّاعَةِ"),
        Temuan(listOf(5), Jenis.SUSUNAN, "QS. Ali 'Imran: 103", "", "Ayat tentang persatuan ini kurang cocok dengan tema muhasabah."),
        Temuan(listOf(1, 7), Jenis.BAHASA, "aja ngantos", "sampun ngantos")
    )
    private val hasil = PenaPeriksa.Hasil(temuan, ayatCocok = 5)

    private val naskah = "Nyiapaken Sangu Takwa\n\nKHUTBAH PERTAMA\n\nPara jamaah ingkang dipun rahmati Allah, puji saha syukur kita unjukaken dhumateng ngarsa dalem Allah Subhanahu wa Ta'ala."
    @Test fun masukan() { layar("1-masukan") { MasukanPeriksa(naskah, {}, false, null, it, {}, {}, {}, {}) }; rule.onNodeWithText("Periksa").assertIsEnabled() }
    @Test fun masukanKosongGalat() { layar("1b-kosong", gelap = true) { MasukanPeriksa("", {}, false, "Kuota Gemini sedang habis. Coba lagi nanti.", it, {}, null, {}, {}) }; rule.onNodeWithText("Periksa").assertIsNotEnabled() }

    private fun temuanLayar(nama: String, gelap: Boolean = false) {
        var p by mutableStateOf<Map<Int, Boolean>>(emptyMap())
        layar(nama, gelap) { HasilPeriksa(hasil, naskah, p, it, { b -> p = b }, {}, {}, {}) }
        rule.onNodeWithText("4 temuan").assertIsDisplayed(); rule.onNodeWithText("Betulkan Semua (3)").performClick(); rule.waitForIdle(); foto("$nama-sesudah")
        // Saran tanpa pengganti tidak ikut dianggap dibetulkan
        org.junit.Assert.assertEquals(setOf(0, 1, 3), p.keys); rule.onNodeWithText("Pakai di Obrolan").assertIsDisplayed()
        rule.onAllNodesWithText("Urungkan").onFirst().performClick(); rule.waitForIdle(); org.junit.Assert.assertFalse(0 in p)
    }
    @Test fun temuanTerang() = temuanLayar("2-temuan")
    @Test fun temuanGelap() = temuanLayar("2b-temuan-gelap", gelap = true)
    @Config(sdk = [34], qualifiers = "in-rID-w320dp-h568dp-notnight-xhdpi", application = android.app.Application::class)
    @Test fun temuanKecil() = temuanLayar("2c-temuan-kecil")
    @Config(sdk = [34], qualifiers = "in-rID-w360dp-h800dp-notnight-xhdpi", application = android.app.Application::class, fontScale = 1.6f)
    @Test fun temuanHurufBesar() { layar("2d-temuan-160") { HasilPeriksa(hasil, naskah, emptyMap(), it, {}, {}, {}, {}) } }
    @Test fun bersih() { layar("3-bersih") { HasilPeriksa(PenaPeriksa.Hasil(emptyList(), 3), naskah, emptyMap(), it, {}, {}, {}, null) }; rule.onNodeWithText("Simpan ke Catatan").assertIsDisplayed() }

    private val kata = listOf("nggilut" to "nindakaken", "tamper" to "tameng rohani", "wasis" to "pinter").map { PenaKoreksi.Butir(it.first, it.second, true) }
    @Test fun tawaran() { var diingat = false; layar("4-tawaran") { Box(Modifier.padding(20.dp)) { TawaranIngat(kata.take(1), it, {}) { diingat = true } } }; rule.onNodeWithText("Ingat").performClick(); org.junit.Assert.assertTrue(diingat) }
    @Test fun koreksi() {
        val c = rule.activity; PenaKoreksi.ingat(c, kata)
        try {
            layar("5-koreksi") { IsiKoreksi(it) }
            rule.onNodeWithContentDescription("Hapus koreksi wasis").performClick(); rule.waitForIdle(); rule.onNodeWithText("wasis").assertDoesNotExist()
            rule.onNodeWithText("Tambah Koreksi").performClick(); rule.waitForIdle(); rule.onNodeWithText("Simpan").assertIsNotEnabled(); foto("5b-tambah")
            rule.onNodeWithText("Kata yang dihindari").performTextInput("wigati"); rule.onNodeWithText("Gantinya").performTextInput("penting"); rule.onNodeWithText("Simpan").performClick(); rule.waitForIdle()
            org.junit.Assert.assertEquals(PenaKoreksi.Butir("wigati", "penting", true), PenaKoreksi.daftar.first())
        } finally { PenaKoreksi.daftar.forEach { PenaKoreksi.hapus(c, it) } }
    }

    private fun butir(t: String, a: String, m: String, d: Long) = com.penagaya.util.PenaSampai.Butir(t, t, a, m, java.time.LocalDate.of(2027, 1, 1).toEpochDay() - d)
    private val sampai = listOf(butir("Syukur lan Muhasabah", "QS. Ibrahim: 7, QS. Al-Hasyr: 18", "Masjid Al-Ikhlas", 0), butir("Nyambut Sasi Rajab", "QS. At-Taubah: 36", "Masjid Baiturrahman", 21), butir("Njagi Lisan", "", "Masjid Al-Ikhlas", 56))
    @Test fun jadikan() { var b: com.penagaya.util.PenaJadikan.Bentuk? = null; layar("6-jadikan") { w -> IsiJadikan(w) { b = it } }; rule.onNodeWithText("Uraian Aktivitas").performClick(); org.junit.Assert.assertEquals(com.penagaya.util.PenaJadikan.Bentuk.URAIAN, b) }
    @Test fun peringatan() { layar("7-peringatan") { Box(Modifier.padding(20.dp)) { PeringatanSampai(sampai[0], it, {}, {}, {}) } } }
    @Test fun peringatanGelap() { layar("7b-peringatan-gelap", true) { Box(Modifier.padding(20.dp)) { PeringatanSampai(sampai[0], it, {}, {}, {}) } } }
    @Test fun daftarSampai() { layar("8-sampai") { IsiSampai(sampai, it, {}, {}, {}) } }
    @Config(sdk = [34], qualifiers = "in-rID-w360dp-h800dp-notnight-xhdpi", application = android.app.Application::class, fontScale = 1.6f)
    @Test fun daftarSampaiBesar() { layar("8b-sampai-160", true) { IsiSampai(sampai, it, {}, {}, {}) } }
    @Test fun catatSampai() {
        var hasil: com.penagaya.util.PenaSampai.Butir? = null
        layar("9-catat") { IsiCatatSampai(sampai[0].copy(tempat = ""), listOf("Masjid Al-Ikhlas", "Masjid Baiturrahman", "MT. At-Taubah"), it) { b -> hasil = b } }
        rule.onNodeWithText("Simpan").assertIsNotEnabled(); rule.onNodeWithText("Masjid Baiturrahman").performClick(); rule.onNodeWithText("Simpan").performClick(); org.junit.Assert.assertEquals("Masjid Baiturrahman", hasil?.tempat)
    }
}

package com.penagaya

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.penagaya.ui.IsiPembaruan
import com.penagaya.util.UpdateChecker
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** Tangkapan jendela pembaruan di berbagai layar, dan huruf Amiri untuk ayat (tanda waqaf dan madd). */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "in-rID-w360dp-h900dp-notnight-xhdpi", application = PenagayaApplication::class)
class PembaruanScreenshotTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    private val info = UpdateChecker.UpdateInfo("v3.1.0", "Penagaya v3.1.0", "• Status backup selalu terlihat\n• Catatan bisa dibaca di Mode Mimbar\n• PDF disimpan langsung ke folder RHK", "", "", 6_790_696, "2 Januari 2027", "k")

    private fun potret(nama: String, isi: @androidx.compose.runtime.Composable () -> Unit) {
        rule.setContent(isi); rule.waitForIdle()
        val v = rule.activity.window.decorView; val b = Bitmap.createBitmap(v.width, v.height, Bitmap.Config.ARGB_8888); v.draw(Canvas(b))
        File("build/screenshots").mkdirs(); File("build/screenshots/$nama.png").outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }
    private fun kotak(nama: String, gelap: Boolean = false, tombol: String = "Perbarui Sekarang", info: UpdateChecker.UpdateInfo = this.info) {
        potret("pembaruan-$nama") { Box(Modifier.fillMaxSize().background(Color(0xFF667077)), contentAlignment = Alignment.Center) { IsiPembaruan(info, "3.0.0", gelap, {}, {}) } }
        rule.onNodeWithText(tombol).assertIsDisplayed(); rule.onNodeWithText("Nanti").assertIsDisplayed()
    }

    @Test fun tersedia() = kotak("1-tersedia")
    @Test fun gelap() = kotak("2-gelap", gelap = true)
    @Test fun hurufBesar() { RuntimeEnvironment.setFontScale(1.6f); kotak("3-huruf-160", tombol = "Perbarui") }
    @Config(sdk = [34], qualifiers = "in-rID-w640dp-h320dp-land-notnight-xhdpi", application = PenagayaApplication::class)
    @Test fun mendatar() = kotak("4-mendatar")
    @Config(sdk = [34], qualifiers = "in-rID-w320dp-h568dp-notnight-xhdpi", application = PenagayaApplication::class)
    @Test fun kecil() = kotak("5-kecil")

    /** Catatan perubahan yang sebenarnya: panjang, tepinya memudar, dan bisa digulir sampai akhir. */
    private val panjang get() = info.copy(notes = UpdateChecker.bagianTeratas(File("../CHANGELOG.md").readText())!!)
    @Test fun panjang() {
        kotak("6-panjang", info = panjang); val akhir = rule.onNodeWithText(panjang.notes.lines().first { it.isNotBlank() }, substring = true)
        akhir.performTouchInput { repeat(12) { swipeUp() } }; rule.waitForIdle()
        val v = rule.activity.window.decorView; val b = Bitmap.createBitmap(v.width, v.height, Bitmap.Config.ARGB_8888); v.draw(Canvas(b)); File("build/screenshots/pembaruan-7-panjang-bawah.png").outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }
    @Test fun panjangGelap() = kotak("8-panjang-gelap", gelap = true, info = panjang)

    /** Play Protect: Penagaya tidak boleh bisa memasang aplikasi lain. */
    @Test fun tanpaIzinMemasang() {
        val izin = rule.activity.packageManager.getPackageInfo(rule.activity.packageName, android.content.pm.PackageManager.GET_PERMISSIONS).requestedPermissions.orEmpty().toList()
        org.junit.Assert.assertTrue("android.permission.INTERNET" in izin); org.junit.Assert.assertFalse("android.permission.REQUEST_INSTALL_PACKAGES" in izin)
    }

    /** Menunggu beranda, "Nanti" berarti enam jam, dan Perbarui Sekarang membuka halaman unduh di peramban. */
    @Test fun alurPemberitahuan() {
        val c = rule.activity; val p = c.getSharedPreferences("update_checker_prefs", 0); val layar = com.penagaya.ui.PembaruanLayar
        p.edit().clear().putLong("last_check_ms", System.currentTimeMillis()).commit()
        var beranda by androidx.compose.runtime.mutableStateOf(false)
        try {
            rule.setContent { com.penagaya.ui.PemberitahuanPembaruan(beranda, false, jendelaAktif = true) }
            rule.runOnUiThread { layar.tawarkan(c, info.copy(tag = "v9.9.0"), langsung = false) }
            rule.mainClock.advanceTimeBy(2000); rule.onNodeWithText("Nanti").assertDoesNotExist()
            beranda = true; rule.mainClock.advanceTimeBy(2000); rule.waitForIdle()
            rule.onNodeWithText("Penagaya 9.9.0 Tersedia").assertIsDisplayed(); rule.onNodeWithText("Lewati Versi Ini").assertDoesNotExist()
            rule.onNodeWithText("Nanti").performClick(); rule.waitForIdle()
            rule.onNodeWithText("Nanti").assertDoesNotExist()
            val sisa = p.getLong("tunda_sampai_ms", 0) - System.currentTimeMillis()
            org.junit.Assert.assertTrue("$sisa", sisa in 6 * 3_600_000L - 60_000..6 * 3_600_000L)

            rule.runOnUiThread { layar.tawarkan(c, info, langsung = true) }
            rule.waitForIdle(); org.junit.Assert.assertEquals(0L, p.getLong("tunda_sampai_ms", 0))
            rule.onNodeWithText("Perbarui Sekarang").performClick(); rule.waitForIdle()
            val i = org.robolectric.Shadows.shadowOf(c).nextStartedActivity
            org.junit.Assert.assertEquals(android.content.Intent.ACTION_VIEW, i.action); org.junit.Assert.assertEquals(UpdateChecker.HALAMAN_UNDUH, i.dataString)
            rule.onNodeWithText("Nanti").assertDoesNotExist(); org.junit.Assert.assertTrue(p.getLong("tunda_sampai_ms", 0) > 0)
        } finally { layar.info = null; layar.terbuka = false; layar.antre = false }
    }

    @Test fun hurufAyat() = potret("amiri-ayat") {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Column(Modifier.fillMaxSize().background(Color.White).padding(20.dp)) {
                for (t in listOf("إِنَّ ٱللَّهَ وَمَلَٰٓئِكَتَهُۥ يُصَلُّونَ عَلَى ٱلنَّبِيِّۚ يَٰٓأَيُّهَا ٱلَّذِينَ ءَامَنُواْ صَلُّواْ عَلَيۡهِ وَسَلِّمُواْ تَسۡلِيمًا",
                    "إِنَّ ٱللَّهَ يَأۡمُرُ بِٱلۡعَدۡلِ وَٱلۡإِحۡسَٰنِ وَإِيتَآيِٕ ذِي ٱلۡقُرۡبَىٰ وَيَنۡهَىٰ عَنِ ٱلۡفَحۡشَآءِ وَٱلۡمُنكَرِ وَٱلۡبَغۡيِۚ يَعِظُكُمۡ لَعَلَّكُمۡ تَذَكَّرُونَ",
                    "أَشْهَدُ أَنْ لَا إِلٰهَ إِلَّا اللهُ وَحْدَهُ لَا شَرِيكَ لَهُ، الْأَرْضِ وَالْآخِرَةِ",
                    "اَلْحَمْدُ لِلّٰهِ نَحْمَدُهُ وَنَسْتَعِينُهُ وَنَسْتَغْفِرُهُ، وَأَشْهَدُ أَنَّ سَيِّدَنَا مُحَمَّدًا عَبْدُهُ وَرَسُولُهُ، عِبَادَ اللهِ، ثَنَاؤُهُ عَلَيْهِ بِذِكْرِ إِحْسَانِهِ إِلَيْهِ"))
                    Text(t, fontFamily = com.penagaya.util.ArabicText.amiri, fontSize = (23 * 1.35f).sp, lineHeight = (23 * 2.7f).sp, color = Color(0xFF0B1220), modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp))
            }
        }
    }
}

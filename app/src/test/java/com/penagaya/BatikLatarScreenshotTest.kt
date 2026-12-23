package com.penagaya

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.penagaya.ui.BatikLatar
import com.penagaya.ui.BatikLatarDrawn
import com.penagaya.ui.theme.PenagayaTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/**
 * Latar yang digambar kode di berbagai ukuran layar. Hasil: app/build/screenshots/latar_*.png
 * Geometri kubah diuji untuk ratusan kombinasi lebar, tinggi, dan kerapatan.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = PenagayaApplication::class)
class BatikLatarScreenshotTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    private val out = File("build/screenshots").apply { mkdirs() }

    @Test fun kubahUtuhDiSemuaUkuran() {
        val densities = listOf(0.75f, 1f, 1.5f, 2f, 2.625f, 2.75f, 3f, 3.5f, 4f)
        for (d in densities) for (wDp in 240..1400 step 40) for (hDp in 240..1400 step 40) {
            val w = wDp * d; val h = hDp * d
            val a = BatikLatar.arch(w, h, d)
            val ctx = "w=${wDp}dp h=${hDp}dp d=$d"
            assertTrue("kubah melebihi lebar ($ctx)", a.width <= w + 0.5f && a.left >= -0.5f)
            assertTrue("kubah di tengah ($ctx)", kotlin.math.abs(a.left * 2 + a.width - w) < 1f)
            assertTrue("kubah terlalu tinggi ($ctx)", a.baseY <= h * BatikLatar.MAX_ARCH_HEIGHT_FRACTION + 1f)
            val stroke = BatikLatar.STROKE_DP * d
            assertTrue("puncak kubah terpotong ($ctx)", a.peakY - stroke / 2 >= -stroke)
            assertTrue("kubah terlalu kecil ($ctx)", a.baseY >= minOf(60f * d, h * 0.12f))
        }
    }

    @Test @Config(qualifiers = "w320dp-h568dp-mdpi") fun hpKecil() = shot("latar_01_hp-kecil-320x568-mdpi")
    @Test @Config(qualifiers = "w360dp-h640dp-xhdpi") fun hp169() = shot("latar_02_hp-16x9-360x640-xhdpi")
    @Test @Config(qualifiers = "w360dp-h800dp-xxhdpi") fun hp209() = shot("latar_03_hp-20x9-360x800-xxhdpi")
    @Test @Config(qualifiers = "w436dp-h970dp-xxhdpi") fun hpPengguna() = shot("latar_04_hp-1200x2670")
    @Test @Config(qualifiers = "w436dp-h970dp-xxhdpi-night") fun hpPenggunaGelap() = shot("latar_05_hp-1200x2670-gelap", dark = true)
    @Test @Config(qualifiers = "w384dp-h960dp-xxxhdpi") fun hp219() = shot("latar_06_hp-21x9-384x960-xxxhdpi")
    @Test @Config(qualifiers = "w280dp-h653dp-xxhdpi") fun hpSempit() = shot("latar_07_layar-sempit-280x653")
    @Test @Config(qualifiers = "w673dp-h841dp-xxhdpi") fun lipatTerbuka() = shot("latar_08_lipat-terbuka-673x841")
    @Test @Config(qualifiers = "w800dp-h1280dp-hdpi") fun tablet() = shot("latar_09_tablet-800x1280-hdpi")
    @Test @Config(qualifiers = "w915dp-h412dp-land-xxhdpi") fun hpLanskap() = shot("latar_10_hp-lanskap-915x412")
    @Test @Config(qualifiers = "w915dp-h412dp-land-xxhdpi-night") fun hpLanskapGelap() = shot("latar_11_hp-lanskap-gelap", dark = true)
    @Test @Config(qualifiers = "w1280dp-h800dp-land-mdpi") fun tabletLanskap() = shot("latar_12_tablet-lanskap-1280x800")
    @Test @Config(qualifiers = "w320dp-h320dp-hdpi") fun persegi() = shot("latar_13_layar-persegi-320x320")

    private fun shot(name: String, dark: Boolean = false) {
        rule.setContent { PenagayaTheme(darkTheme = dark) { BatikLatarDrawn(isDarkTheme = dark) } }
        rule.waitForIdle()
        val v = rule.activity.window.decorView
        val bmp = Bitmap.createBitmap(v.width, v.height, Bitmap.Config.ARGB_8888)
        v.draw(Canvas(bmp))
        File(out, "$name.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }
}

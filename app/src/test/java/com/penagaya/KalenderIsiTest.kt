package com.penagaya

import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.penagaya.ui.KalenderKepala
import com.penagaya.ui.KisiKalender
import com.penagaya.ui.LiburSebulan
import com.penagaya.ui.SkpWarna
import com.penagaya.ui.theme.PenagayaTheme
import com.penagaya.util.CalendarUtils
import com.penagaya.util.HolidayUtils
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.time.LocalDate
import java.time.YearMonth

/** Kisi kalender dan daftar libur. Hasil: app/build/screenshots/kalender_*.png */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "in-rID-w360dp-h780dp-notnight-xxhdpi", application = PenagayaApplication::class)
class KalenderIsiTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    private val out = File("build/screenshots").apply { mkdirs() }
    private val kini = LocalDate.of(2026, 12, 28)
    private var diketuk: LocalDate? = null

    @Before fun data() { val c = ApplicationProvider.getApplicationContext<android.content.Context>(); CalendarUtils.init(c); HolidayUtils.init(c) }

    private fun gambar(nama: String, bulan: YearMonth, gelap: Boolean = false, periksa: () -> Unit = {}) {
        val w = SkpWarna(gelap); fun t(vararg n: Int) = n.map { bulan.atDay(it) }.toSet()
        rule.setContent { PenagayaTheme(darkTheme = gelap) { Column(Modifier.fillMaxSize().background(w.latar)) {
            KalenderKepala(bulan, kini, gelap, {}, {}, {}, {})
            Column(Modifier.padding(horizontal = 12.dp)) {
                KisiKalender(bulan, kini, bulan.atDay(9), t(1, 2, 3, 4, 7, 8, 9, 10, 11, 14, 15, 16, 24, 28), t(9, 11, 24, 28), w, 0L, Modifier.padding(top = 16.dp)) { diketuk = it }
                LiburSebulan(HolidayUtils.holidaysIn(bulan), gelap)
            }
        } } }
        rule.waitForIdle(); periksa(); rule.waitForIdle()
        val v = rule.activity.window.decorView; val b = android.graphics.Bitmap.createBitmap(v.width, v.height, android.graphics.Bitmap.Config.ARGB_8888)
        rule.runOnUiThread { v.draw(android.graphics.Canvas(b)) }
        File(out, "$nama.png").outputStream().use { b.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
    }
    private val desember = YearMonth.of(2026, 12); private val maret = YearMonth.of(2026, 3)

    @Test fun terang() = gambar("kalender_1_terang", desember) {
        rule.onNodeWithContentDescription("Kamis Kliwon, 24", substring = true).assertHasClickAction().performClick()
        assertEquals(LocalDate.of(2026, 12, 24), diketuk)
        rule.onNodeWithContentDescription("Hari ini, Senin Wage, 28", substring = true).assertHasClickAction()
    }
    @Test fun gelap() = gambar("kalender_2_gelap", desember, gelap = true)
    @Test fun idulfitri() = gambar("kalender_3_idulfitri", maret)
    @Test @Config(qualifiers = "in-rID-w320dp-h780dp-notnight-xhdpi", fontScale = 1.5f) fun sempitHurufBesar() = gambar("kalender_4_sempit_huruf150", maret)
    /** Keterangan bulan terpanjang tidak boleh terpotong. */
    @Test @Config(qualifiers = "in-rID-w320dp-h780dp-notnight-xhdpi", fontScale = 1.5f) fun sempitPergantianTahun() = gambar("kalender_7_sempit_pergantian-tahun", YearMonth.of(2026, 6))
    @Test @Config(qualifiers = "in-rID-w320dp-h780dp-notnight-xhdpi", fontScale = 1.5f) fun sempitJumadal() = gambar("kalender_8_sempit_jumadal", YearMonth.of(2026, 11))
    @Test @Config(qualifiers = "in-rID-w800dp-h1280dp-notnight-xhdpi") fun tablet() = gambar("kalender_5_tablet", maret, gelap = true)
    @Test @Config(qualifiers = "in-rID-w360dp-h900dp-notnight-xxhdpi") fun enamBaris() = gambar("kalender_6_enam-baris", YearMonth.of(2026, 5))
}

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
import com.penagaya.ui.gabungLibur
import com.penagaya.ui.theme.PenagayaTheme
import com.penagaya.util.CalendarUtils
import com.penagaya.util.HolidayUtils
import com.penagaya.util.HolidayUtils.Type.CUTI_BERSAMA
import com.penagaya.util.HolidayUtils.Type.LIBUR_NASIONAL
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

    @Test fun liburBernamaSamaDigabung() {
        fun h(b: Int, t: Int, j: HolidayUtils.Type, n: String) = HolidayUtils.Holiday(LocalDate.of(2026, b, t), j, n)
        val natal = gabungLibur(listOf(h(12, 24, CUTI_BERSAMA, "Kelahiran Yesus Kristus"), h(12, 25, LIBUR_NASIONAL, "Kelahiran Yesus Kristus"))).single()
        assertEquals(listOf("Kam 24, Cuti Bersama", "Jum 25, Libur Nasional"), natal.keterangan.map { it.second })
        val id = listOf(20 to CUTI_BERSAMA, 21 to LIBUR_NASIONAL, 22 to LIBUR_NASIONAL, 23 to CUTI_BERSAMA, 24 to CUTI_BERSAMA, 25 to CUTI_BERSAMA)
        val hasil = gabungLibur(listOf(h(3, 19, LIBUR_NASIONAL, "Nyepi")) + id.map { (t, j) -> h(3, t, j, "Idulfitri") })
        assertEquals(listOf("Nyepi", "Idulfitri"), hasil.map { it.nama })
        assertEquals(listOf("Jum 20, Cuti Bersama", "Sab 21 dan Ahad 22, Libur Nasional", "Sen 23 sampai Rab 25, Cuti Bersama"), hasil[1].keterangan.map { it.second })
    }

    private fun gambar(nama: String, bulan: YearMonth, gelap: Boolean = false, periksa: () -> Unit = {}) {
        val w = SkpWarna(gelap); fun t(vararg n: Int) = n.map { bulan.atDay(it) }.toSet()
        rule.setContent { PenagayaTheme(darkTheme = gelap) { Column(Modifier.fillMaxSize().background(w.latar)) {
            KalenderKepala(bulan, kini, gelap, {}, {}, {}, {})
            Column(Modifier.padding(horizontal = 12.dp)) {
                KisiKalender(bulan, kini, bulan.atDay(9), t(1, 2, 3, 4, 7, 8, 9, 10, 11, 14, 15, 16, 24, 28), t(9, 11, 24, 28), w, 0L, Modifier.padding(top = 16.dp)) { diketuk = it }
                LiburSebulan(HolidayUtils.holidaysIn(bulan), w)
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
    /** Keterangan bulan dan nama bulan Hijriah terpanjang tidak boleh terpotong. */
    @Test @Config(qualifiers = "in-rID-w320dp-h780dp-notnight-xhdpi", fontScale = 1.5f) fun sempitPergantianTahun() = gambar("kalender_7_sempit_pergantian-tahun", YearMonth.of(2026, 6))
    @Test @Config(qualifiers = "in-rID-w320dp-h780dp-notnight-xhdpi", fontScale = 1.5f) fun sempitJumadal() = gambar("kalender_8_sempit_jumadal", YearMonth.of(2026, 11))
    @Test @Config(qualifiers = "in-rID-w800dp-h1280dp-notnight-xhdpi") fun tablet() = gambar("kalender_5_tablet", maret, gelap = true)
    @Test @Config(qualifiers = "in-rID-w360dp-h900dp-notnight-xxhdpi") fun enamBaris() = gambar("kalender_6_enam-baris", YearMonth.of(2026, 5))
}

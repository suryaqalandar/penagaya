package com.penagaya.util

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.penagaya.PenagayaApplication
import com.penagaya.ui.*
import com.penagaya.ui.theme.PenagayaTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** Tombol kembali dan menu mengambang di portal saat HP mendatar. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = PenagayaApplication::class, qualifiers = "in-rID-w834dp-h375dp-land-notnight-xhdpi")
class PortalMengambangTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    private val out = File("build/screenshots").apply { mkdirs() }
    private var kembali = 0; private var halaman = 0
    private var menu by mutableStateOf(false)

    private fun pasang(gelap: Boolean, kunci: String? = "asn", akun: Boolean = false) {
        rule.setContent { PenagayaTheme(darkTheme = gelap) {
            Column(Modifier.fillMaxSize()) {
                PortalHeader("ASN Digital", gelap, false, 1f, menu, { kembali++ }, { menu = true }, { menu = false }, accent = PortalAccents.Asn, mengambang = kunci) {
                    PortalMenuAccount("199001012020121001", gelap) {}
                    PortalMenuDivider(gelap)
                    PortalQuickActions {
                        PortalQuickTile(Icons.Outlined.Refresh, "Muat ulang", gelap) {}
                        PortalQuickTile(Icons.Outlined.PictureAsPdf, "PDF", gelap) {}
                        PortalQuickTile(Icons.Outlined.Link, "Salin tautan", gelap) {}
                    }
                    PortalMenuRow(Icons.Outlined.OpenInBrowser, "Buka di browser", gelap) {}
                    PortalMenuDivider(gelap)
                    PortalMenuRow(Icons.Outlined.Computer, "Tampilan desktop", gelap, status = "Aktif", statusOn = true) {}
                    PortalMenuRow(Icons.Outlined.TableChart, "Tabel penuh", gelap, status = "Aktif", statusOn = true) {}
                    PortalMenuRow(Icons.Outlined.Shield, "Mode privat", gelap, status = "Mati") {}
                    PortalMenuDivider(gelap)
                    PortalMenuRow(Icons.Outlined.DeleteOutline, "Hapus cache", gelap, destructive = true) {}
                }
                Box(Modifier.fillMaxSize().background(Color.White).testTag("halaman").clickable { halaman++ }) {
                    Text("Halaman e-Kinerja", color = Color.Black, modifier = Modifier.align(Alignment.Center))
                    PortalFillAccountButton(akun, gelap, Modifier.align(Alignment.BottomStart), accent = PortalAccents.Asn, mengambang = kunci) {}
                }
            }
        } }
        rule.waitForIdle()
    }

    private fun gambar(nama: String) {
        rule.waitForIdle()
        rule.runOnUiThread {
            val main = rule.activity.window.decorView
            val bmp = Bitmap.createBitmap(main.width, main.height, Bitmap.Config.ARGB_8888); val c = Canvas(bmp)
            val g = Class.forName("android.view.WindowManagerGlobal"); val inst = g.getMethod("getInstance").invoke(null)
            @Suppress("UNCHECKED_CAST") val akar = (g.getDeclaredField("mViews").apply { isAccessible = true }.get(inst) as List<android.view.View>)
            for (v in akar) { val l = IntArray(2); v.getLocationOnScreen(l); c.save(); c.translate(l[0].toFloat(), l[1].toFloat()); v.draw(c); c.restore() }
            File(out, "$nama.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
    }

    @Test fun halamanPenuhDanTombolBerfungsi() {
        pasang(gelap = true, akun = true)
        val h = rule.onNodeWithTag("halaman").getUnclippedBoundsInRoot()
        assertEquals("halaman mulai dari tepi atas", 0f, h.top.value, 0.5f); assertEquals(375f, h.bottom.value - h.top.value, 1f)
        gambar("portal_mengambang_1_gelap")
        rule.onNodeWithContentDescription("Kembali").performClick(); assertEquals(1, kembali); assertEquals(0, halaman)
        // Di luar tombol, sentuhan tetap sampai ke halaman
        rule.onNodeWithTag("halaman").performTouchInput { click(Offset(20.dp.toPx(), 60.dp.toPx())) }; assertEquals(1, halaman)
        // Tombol "Isi akun tersimpan" tidak bertumpuk
        val akun = rule.onNodeWithText("Isi akun tersimpan").getUnclippedBoundsInRoot(); val tombol = rule.onNodeWithContentDescription("Menu lainnya").getUnclippedBoundsInRoot()
        assertTrue(akun.left > tombol.right)
        rule.mainClock.autoAdvance = false; rule.mainClock.advanceTimeBy(6000); gambar("portal_mengambang_2_redup"); rule.mainClock.autoAdvance = true
    }

    @Test fun menuDiSamping() {
        pasang(gelap = false)
        rule.onNodeWithContentDescription("Menu lainnya").performClick(); rule.waitForIdle()
        rule.onNodeWithText("Tabel penuh").assertIsDisplayed()
        gambar("portal_mengambang_3_menu")
    }

    @Test fun digeserDanDiingat() {
        pasang(gelap = true, kunci = "uji")
        val awal = rule.onNodeWithContentDescription("Kembali").getUnclippedBoundsInRoot()
        rule.onNodeWithContentDescription("Kembali").performTouchInput {
            down(center); advanceEventTime(800); repeat(10) { moveBy(Offset(40.dp.toPx(), (-15).dp.toPx())); advanceEventTime(16) }; up()
        }
        rule.waitForIdle()
        val akhir = rule.onNodeWithContentDescription("Kembali").getUnclippedBoundsInRoot()
        assertTrue("bergeser ke kanan: $awal -> $akhir", akhir.left > awal.left + 300.dp); assertTrue(akhir.top < awal.top - 100.dp)
        assertEquals("menggeser tidak dihitung ketukan", 0, kembali)
        val p = rule.activity.getSharedPreferences("portal_tombol", 0); assertTrue(p.contains("uji_x") && p.getFloat("uji_x", 0f) > 0.3f)
        gambar("portal_mengambang_4_digeser")
    }

    @Test fun portalLainTetapBerheader() {
        pasang(gelap = false, kunci = null)
        rule.onNodeWithText("ASN Digital").assertIsDisplayed()
        assertTrue(rule.onNodeWithTag("halaman").getUnclippedBoundsInRoot().top >= 48.dp)
    }

    @Test @Config(qualifiers = "in-rID-w375dp-h834dp-port-notnight-xhdpi") fun tegakTetapBerheader() {
        pasang(gelap = false)
        rule.onNodeWithText("ASN Digital").assertIsDisplayed()
    }
}

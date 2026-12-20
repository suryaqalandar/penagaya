package com.penagaya

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Computer
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Draw
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.OpenInBrowser
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.penagaya.ui.PortalFillAccountButton
import com.penagaya.ui.PortalHeader
import com.penagaya.ui.PortalMenuAccount
import com.penagaya.ui.PortalMenuDivider
import com.penagaya.ui.PortalMenuRow
import com.penagaya.ui.maskNip
import com.penagaya.ui.theme.PenagayaTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** Header bersih portal + menu daftar mengambang. Hasil: app/build/screenshots/portal_header_*.png */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "in-rID-w360dp-h780dp-notnight-xxhdpi", application = PenagayaApplication::class)
class PortalHeaderScreenshotTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    private val out = File("build/screenshots").apply { mkdirs() }

    @Test fun samaranNip() = assertEquals("1991 •••• •••• 1027", maskNip("199108142023211027"))

    @Test fun menuTerang() = shot("portal_header_1_menu-terang", dark = false, menu = true)
    @Test fun menuGelap() = shot("portal_header_2_menu-gelap", dark = true, menu = true)
    @Test fun halamanMasuk() = shot("portal_header_3_masuk", dark = false, menu = false)

    @Composable private fun Screen(dark: Boolean, menu: Boolean) {
        Box(Modifier.fillMaxSize().background(if (dark) Color(0xFF0F1316) else Color(0xFFF3F4F6))) {
            Column {
                PortalHeader(
                    title = "SSO Kemenag", isDark = dark, isLoading = !menu, progress = 0.45f, menuOpen = menu,
                    onBack = {}, onMenu = {}, onDismissMenu = {}
                ) {
                    PortalMenuAccount("199108142023211027", dark) {}
                    PortalMenuDivider(dark)
                    PortalMenuRow(Icons.Outlined.Draw, "Kolom \"Mengetahui\"", dark) {}
                    PortalMenuRow(Icons.Outlined.Refresh, "Muat ulang", dark) {}
                    PortalMenuRow(Icons.Outlined.PictureAsPdf, "Simpan PDF", dark) {}
                    PortalMenuRow(Icons.Outlined.Link, "Salin tautan", dark) {}
                    PortalMenuRow(Icons.Outlined.OpenInBrowser, "Buka di browser", dark) {}
                    PortalMenuDivider(dark)
                    PortalMenuRow(Icons.Outlined.Computer, "Tampilan desktop", dark, status = "Mati") {}
                    PortalMenuRow(Icons.Outlined.Shield, "Mode privat", dark, status = "Aktif", statusOn = true) {}
                    PortalMenuDivider(dark)
                    PortalMenuRow(Icons.Outlined.DeleteOutline, "Hapus cache", dark, destructive = true) {}
                }
            }
            PortalFillAccountButton(!menu, dark, Modifier.align(Alignment.BottomCenter)) {}
        }
    }

    private fun shot(name: String, dark: Boolean, menu: Boolean) {
        rule.setContent { PenagayaTheme(darkTheme = dark) { Screen(dark, menu) } }
        rule.waitForIdle(); rule.mainClock.advanceTimeBy(800); rule.waitForIdle()
        val main = rule.activity.window.decorView
        val bmp = Bitmap.createBitmap(main.width, main.height, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        for (r in roots().filter { it.isShown && it.width > 0 }.ifEmpty { listOf(main) }) {
            val l = IntArray(2); r.getLocationOnScreen(l); c.save(); c.translate(l[0].toFloat(), l[1].toFloat()); r.draw(c); c.restore()
        }
        File(out, "$name.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Suppress("UNCHECKED_CAST")
    private fun roots(): List<android.view.View> = try {
        val w = Class.forName("android.view.WindowManagerGlobal"); val i = w.getMethod("getInstance").invoke(null)
        (w.getDeclaredField("mViews").apply { isAccessible = true }.get(i) as List<android.view.View>).toList()
    } catch (_: Throwable) { emptyList() }
}

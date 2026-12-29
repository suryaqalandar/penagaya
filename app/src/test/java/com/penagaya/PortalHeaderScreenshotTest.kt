package com.penagaya

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import com.penagaya.ui.PortalQuickActions
import com.penagaya.ui.PortalQuickTile
import androidx.compose.material.icons.outlined.Computer
import androidx.compose.material.icons.outlined.ViewAgenda
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Draw
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.ListAlt
import androidx.compose.material.icons.outlined.OpenInBrowser
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Password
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
import androidx.compose.ui.unit.dp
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
    @Test fun menuEpa() = shot("portal_header_4_menu-epa", dark = false, menu = true, epa = true)
    @Test fun menuEpaGelap() = shot("portal_header_5_menu-epa-gelap", dark = true, menu = true, epa = true)

    /** Lima portal dengan motifnya masing-masing, dalam keadaan memuat dan selesai. */
    private fun banner(nama: String, gelap: Boolean) = shotOf(nama, dark = gelap) { d ->
        val a = com.penagaya.ui.PortalAccents
        Column(Modifier.fillMaxSize().background(if (d) Color(0xFF0F1316) else Color(0xFFF3F4F6)), verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(24.dp)) {
            listOf("ASN Digital" to a.Asn, "SSO Kemenag" to a.Sso, "e-PA" to a.Epa, "Pusaka" to a.Pusaka, "Pi7" to a.Pi7).forEachIndexed { i, (t, w) -> PortalHeader(t, d, i % 2 == 0, .6f, false, {}, {}, {}, accent = w) {} }
        }
    }
    @Test fun bannerTerang() = banner("portal_banner_1_terang", false)
    @Test fun bannerGelap() = banner("portal_banner_2_gelap", true)
    @Test @Config(qualifiers = "in-rID-w800dp-h1280dp-notnight-xhdpi") fun bannerTablet() = banner("portal_banner_3_tablet", false)
    @Test @Config(qualifiers = "in-rID-w320dp-h568dp-notnight-xhdpi", fontScale = 1.5f) fun bannerKecilHurufBesar() = banner("portal_banner_4_kecil_huruf150", false)

    private fun kodeOtp(nama: String, gelap: Boolean) = shotOf(nama, dark = gelap) { d -> androidx.compose.runtime.CompositionLocalProvider(com.penagaya.ui.LocalPortalAccent provides com.penagaya.ui.PortalAccents.Asn) {
        Box(Modifier.fillMaxSize().background(if (d) Color(0xFF0A0F1D) else Color(0xFFF1F5F9))) {
            Column { PortalHeader("ASN Digital", d, false, 1f, true, {}, {}, {}, accent = com.penagaya.ui.PortalAccents.Asn) {
                PortalMenuRow(Icons.Outlined.Computer, "Tampilan desktop", d, status = "Mati", onClick = {})
                PortalMenuRow(Icons.Outlined.ViewAgenda, "Tampilan ringkas", d, status = "Aktif", statusOn = true, onClick = {})
                PortalMenuRow(Icons.Outlined.Password, "Bantuan kode OTP", d, status = "Aktif", statusOn = true, onClick = {})
                PortalMenuRow(Icons.Outlined.Shield, "Mode privat", d, status = "Aktif", statusOn = true, onClick = {})
            } }
            PortalFillAccountButton(true, d, Modifier.align(Alignment.BottomCenter), com.penagaya.ui.PortalAccents.Asn, teks = "Buka Authenticator", ikon = Icons.Outlined.OpenInNew) {}
        }
    } }
    @Test fun kodeOtpTerang() = kodeOtp("portal_otp_1_terang", false)
    @Test @Config(fontScale = 1.5f) fun kodeOtpHurufBesar() = kodeOtp("portal_otp_2_huruf150", true)

    @Test fun akun() = shotOf("portal_inner_1_akun") { d -> Base(d) { com.penagaya.ui.PortalAccountDialog("e-PA", "199108142023211027", "rahasia", d, {}, { _, _ -> }, { _, _ -> }, {}) } }
    @Test fun template() = shotOf("portal_inner_2_template") { d -> Base(d) {
        com.penagaya.ui.EpaTemplateSheet(
            listOf("Bimbingan Tatap Muka:::Melaksanakan bimbingan dan penyuluhan agama Islam kepada jamaah binaan.", "Konsultasi Agama:::Memberikan layanan konsultasi keagamaan.", "Bimwin Catin"),
            listOf("Masjid Al-Falah, RT 019 RW 005, Ngares, Trenggalek", "KUA Kecamatan Trenggalek"),
            { r -> val p = r.split(":::", limit = 2); p[0] to p.getOrElse(1) { p[0] } }, d, {}, {}, {}
        ) } }
    @Test fun lokasi() = shotOf("portal_inner_3_lokasi") { d -> Base(d) {
        com.penagaya.ui.EpaLocationSheet(listOf("Masjid Al-Falah, RT 019 RW 005, Ngares, Trenggalek", "KUA Kecamatan Trenggalek"), "Masjid Al-Falah, RT 019 RW 005, Ngares, Trenggalek", d, {}, {}, {}, {}, {})
    } }
    @Test fun keluarGelap() = shotOf("portal_inner_4_keluar-gelap", dark = true) { d -> Base(d) { com.penagaya.ui.ModernExitDialog(d, "SSO Kemenag", {}, {}) } }
    @Test fun gagalMuat() = shotOf("portal_inner_5_gagal") { d -> Base(d) {
        com.penagaya.ui.PortalErrorScreen("ASN Digital", "", isOffline = true, isDark = d) {}
        androidx.compose.runtime.LaunchedEffect(Unit) { com.penagaya.ui.PortalSnack.show("Tautan disalin") }
        Box(Modifier.fillMaxSize()) { com.penagaya.ui.PortalSnackHost(d, Modifier.align(Alignment.BottomCenter)) }
    } }

    @Composable private fun Base(dark: Boolean, content: @Composable () -> Unit) {
        Box(Modifier.fillMaxSize().background(if (dark) Color(0xFF0F1316) else Color(0xFFF3F4F6))) {
            Column {
                PortalHeader(title = "e-PA", isDark = dark, isLoading = false, progress = 0f, menuOpen = false, onBack = {}, onMenu = {}, onDismissMenu = {}, accent = com.penagaya.ui.PortalAccents.Epa) {}
                Box(Modifier.fillMaxSize()) {
                    androidx.compose.runtime.CompositionLocalProvider(com.penagaya.ui.LocalPortalAccent provides com.penagaya.ui.PortalAccents.Epa) { content() }
                }
            }
        }
    }

    private fun shotOf(name: String, dark: Boolean = false, body: @Composable (Boolean) -> Unit) {
        rule.setContent { PenagayaTheme(darkTheme = dark) { body(dark) } }
        capture(name)
    }

    @Composable private fun Screen(dark: Boolean, menu: Boolean, epa: Boolean) {
        val accent = if (epa) com.penagaya.ui.PortalAccents.Epa else com.penagaya.ui.PortalAccents.Sso
        Box(Modifier.fillMaxSize().background(if (dark) Color(0xFF0F1316) else Color(0xFFF3F4F6))) {
            Column {
                PortalHeader(
                    title = if (epa) "e-PA" else "SSO Kemenag", isDark = dark, isLoading = !menu, progress = 0.45f, menuOpen = menu,
                    onBack = {}, onMenu = {}, onDismissMenu = {}, accent = accent
                ) {
                    PortalMenuAccount("199108142023211027", dark) {}
                    PortalMenuDivider(dark)
                    PortalQuickActions {
                        PortalQuickTile(Icons.Outlined.Refresh, "Muat ulang", dark) {}
                        PortalQuickTile(Icons.Outlined.PictureAsPdf, "PDF", dark) {}
                        PortalQuickTile(Icons.Outlined.Link, "Salin tautan", dark) {}
                    }
                    if (epa) PortalMenuRow(Icons.Outlined.ListAlt, "Template kegiatan", dark) {}
                    else PortalMenuRow(Icons.Outlined.Draw, "Kolom \"Mengetahui\"", dark) {}
                    PortalMenuRow(Icons.Outlined.OpenInBrowser, "Buka di browser", dark) {}
                    PortalMenuDivider(dark)
                    PortalMenuRow(Icons.Outlined.Computer, "Tampilan desktop", dark, status = "Mati") {}
                    PortalMenuRow(Icons.Outlined.Shield, "Mode privat", dark, status = "Aktif", statusOn = true) {}
                    PortalMenuDivider(dark)
                    PortalMenuRow(Icons.Outlined.DeleteOutline, "Hapus cache", dark, destructive = true) {}
                }
            }
            PortalFillAccountButton(!menu, dark, Modifier.align(Alignment.BottomCenter), accent = accent) {}
        }
    }

    private fun shot(name: String, dark: Boolean, menu: Boolean, epa: Boolean = false) {
        rule.setContent { PenagayaTheme(darkTheme = dark) { Screen(dark, menu, epa) } }
        capture(name)
    }

    private fun capture(name: String) {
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

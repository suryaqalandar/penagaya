package com.penagaya

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.penagaya.ui.AnchoredDropdownMenu
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/**
 * Menu titik tiga yang panjang (seperti menu Pusaka) harus terbuka DI BAWAH tombolnya,
 * tidak menutupi tombol itu. "sebelum" = DropdownMenu bawaan, "sesudah" = AnchoredDropdownMenu.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "in-rID-w360dp-h780dp-notnight-xxhdpi", application = PenagayaApplication::class)
class MenuPositionTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val outDir = File("build/screenshots").apply { mkdirs() }

    @Test fun menuSesudah() = run("sesudah", fixed = true)
    @Test fun menuSebelum() = run("sebelum", fixed = false)

    private fun run(label: String, fixed: Boolean) {
        var anchor = Rect.Zero
        rule.setContent {
            Column(Modifier.fillMaxSize().background(Color(0xFFEEF2FF))) {
                Spacer(Modifier.height(40.dp))
                Row(Modifier.fillMaxWidth().padding(12.dp)) {
                    Box(Modifier.size(36.dp).background(Color.Gray))
                    Spacer(Modifier.weight(1f))
                    Box(Modifier.size(36.dp).background(Color.Red).onGloballyPositioned { anchor = it.boundsInWindow() }) {
                        if (fixed) AnchoredDropdownMenu(true, {}, Modifier.width(320.dp), containerColor = Color.White) { Items() }
                        else DropdownMenu(true, {}, Modifier.width(320.dp), containerColor = Color.White) { Items() }
                    }
                }
            }
        }
        rule.waitForIdle(); rule.mainClock.advanceTimeBy(1000); rule.waitForIdle()

        val roots = rootViews().filter { it.isShown && it.width > 0 }
        val popup = roots.last { it !== rule.activity.window.decorView }
        val loc = IntArray(2); popup.getLocationOnScreen(loc)
        val main = rule.activity.window.decorView
        val bmp = Bitmap.createBitmap(main.width, main.height, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        for (r in roots) {
            val l = IntArray(2); r.getLocationOnScreen(l)
            c.save(); c.translate(l[0].toFloat(), l[1].toFloat()); r.draw(c); c.restore()
        }
        File(outDir, "menu-titik-tiga__$label.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        val info = "$label: tombol bawah=${anchor.bottom}, menu atas=${loc[1]}, menu bawah=${loc[1] + popup.height}, layar=${main.height}"
        File(outDir, "menu-titik-tiga__$label.txt").writeText(info + "\n")
        println(info)
        if (fixed) {
            assertTrue("Menu menutupi tombol: $info", loc[1] >= anchor.bottom)
            assertTrue("Menu keluar layar: $info", loc[1] + popup.height <= main.height)
        }
    }

    @Composable
    private fun Items() {
        repeat(14) { i -> DropdownMenuItem(text = { Text("Menu nomor ${i + 1}\nketerangan singkat") }, onClick = {}) }
    }

    @Suppress("UNCHECKED_CAST")
    private fun rootViews(): List<View> {
        val wmg = Class.forName("android.view.WindowManagerGlobal")
        val inst = wmg.getMethod("getInstance").invoke(null)
        val f = wmg.getDeclaredField("mViews").apply { isAccessible = true }
        return (f.get(inst) as List<View>).toList()
    }
}

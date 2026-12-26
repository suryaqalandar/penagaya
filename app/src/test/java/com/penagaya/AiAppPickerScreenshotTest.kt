package com.penagaya

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.penagaya.ui.AiAppGrid
import com.penagaya.ui.theme.PenagayaTheme
import com.penagaya.util.AiApps
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** Kisi pemilih aplikasi AI. Hasil: app/build/screenshots/ai_picker_*.png */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-xxhdpi", application = PenagayaApplication::class)
class AiAppPickerScreenshotTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    private val choices = AiApps.KNOWN.mapIndexed { i, ai -> AiApps.Choice(ai, installed = i < 3, icon = null) }

    @Test fun terang() = shot("ai_picker_terang", false)
    @Test fun gelap() = shot("ai_picker_gelap", true)

    private fun shot(name: String, dark: Boolean) {
        rule.setContent {
            PenagayaTheme(darkTheme = dark) {
                Box(Modifier.fillMaxSize().background(if (dark) Color(0xFF0F172A) else Color(0xFFE5E7EB)).padding(24.dp)) {
                    Surface(shape = RoundedCornerShape(28.dp), color = if (dark) Color(0xFF111827) else Color(0xFFF1EDF5)) {
                        AiAppGrid(choices, "ai.perplexity.app.android", dark, Modifier.padding(20.dp)) {}
                    }
                }
            }
        }
        rule.waitForIdle()
        val v = rule.activity.window.decorView
        val bmp = Bitmap.createBitmap(v.width, v.height, Bitmap.Config.ARGB_8888)
        v.draw(Canvas(bmp))
        File("build/screenshots").apply { mkdirs() }.resolve("$name.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }
}

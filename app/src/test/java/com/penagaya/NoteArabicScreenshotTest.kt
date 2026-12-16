package com.penagaya

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.penagaya.util.AiTextParser
import com.penagaya.util.MarkdownUtils
import com.penagaya.util.MarkdownVisualTransformation
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** Tangkapan layar catatan berisi teks Arab: paragraf Arab harus rata kanan & terpisah dari terjemah. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "in-rID-w360dp-h900dp-notnight-xxhdpi", application = PenagayaApplication::class)
class NoteArabicScreenshotTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    @Test fun catatanArab() {
        val arab = "يَٰٓأَيُّهَا ٱلَّذِينَ ءَامَنُواْ ٱسْتَعِينُواْ بِٱلصَّبْرِ وَٱلصَّلَوٰةِ ۚ إِنَّ ٱللَّهَ مَعَ ٱلصَّٰبِرِينَ"
        val pasted = AiTextParser.split(
            "Sabar Bukan Sekadar Menahan Diri\n\n$arab Wahai orang-orang yang beriman, mohonlah pertolongan kepada Allah dengan sabar dan salat. (QS. Al-Baqarah [2]: 153)\n\n" +
                "Imam Al-Ghazali dalam kitab **Ihya' Ulumiddin** membagi kesabaran ke dalam tiga pilar:\n\n1. Sabar dalam menjalankan ketaatan.\nIbadah membutuhkan konsistensi."
        ).body
        rule.setContent {
            Column(Modifier.fillMaxSize().background(Color(0xFFF7F5F0)).padding(16.dp)) {
                Text("Tampilan (kartu catatan):", fontSize = 12.sp, color = Color.Gray)
                Text(MarkdownUtils.parseMarkdown(pasted, Color(0xFF3F3A3C)), style = TextStyle(fontFamily = com.penagaya.ui.theme.AppFonts.reading, fontSize = 17.sp, lineHeight = 26.sp, textAlign = TextAlign.Start))
                Text("Editor:", fontSize = 12.sp, color = Color.Gray, modifier = Modifier.padding(top = 16.dp))
                TextField(
                    value = TextFieldValue(pasted), onValueChange = {},
                    textStyle = TextStyle(fontFamily = com.penagaya.ui.theme.AppFonts.reading, fontSize = 17.sp, lineHeight = 26.sp, textAlign = TextAlign.Start),
                    visualTransformation = MarkdownVisualTransformation(Color(0xFF3F3A3C)),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
        rule.waitForIdle()
        val v = rule.activity.window.decorView
        val bmp = Bitmap.createBitmap(v.width, v.height, Bitmap.Config.ARGB_8888)
        v.draw(Canvas(bmp))
        File("build/screenshots").mkdirs()
        File("build/screenshots/catatan-arab.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    /** Tidak boleh ada baris kosong ekstra di sekitar paragraf Arab. */
    @Test fun tanpaBarisKosongEkstra() {
        val arab = "إِنَّ ٱللَّهَ مَعَ ٱلصَّٰبِرِينَ"
        val text = "Satu\n$arab\nDua\n\nTiga"
        var lines = -1
        rule.setContent {
            Text(
                MarkdownUtils.parseMarkdown(text, Color.Black),
                style = TextStyle(fontSize = 14.sp, lineHeight = 20.sp),
                modifier = Modifier.fillMaxWidth(),
                onTextLayout = { lines = it.lineCount }
            )
        }
        rule.waitForIdle()
        // Satu / arab / Dua / (kosong) / Tiga = 5 baris
        org.junit.Assert.assertEquals(5, lines)
    }
}

package com.penagaya

import androidx.activity.ComponentActivity
import androidx.compose.material3.Text
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.ParagraphStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.Column
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** Probe: apakah '\n' di batas ParagraphStyle menambah baris kosong? (hasil ditulis ke build/screenshots/probe.txt) */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = PenagayaApplication::class)
class ParagraphProbeTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    @Test fun probe() {
        val text = "AAA\nBBB\nCCC"
        fun build(start: Int, end: Int?): AnnotatedString = buildAnnotatedString {
            append(text)
            if (end != null) addStyle(ParagraphStyle(lineHeight = 2.em, textAlign = TextAlign.Right), start, end)
        }
        val cases = linkedMapOf(
            "tanpa gaya" to build(0, null),
            "gaya [4,7) tanpa \\n" to build(4, 7),
            "gaya [4,8) dengan \\n" to build(4, 8),
        )
        val results = linkedMapOf<String, TextLayoutResult>()
        rule.setContent {
            Column {
                cases.forEach { (k, v) ->
                    Text(v, style = TextStyle(fontSize = 20.sp, lineHeight = 30.sp), onTextLayout = { results[k] = it })
                }
            }
        }
        rule.waitForIdle()
        val sb = StringBuilder()
        results.forEach { (k, r) ->
            sb.append("$k: lines=${r.lineCount} tops=" + (0 until r.lineCount).joinToString { "%.0f".format(r.getLineTop(it)) } + " height=${r.size.height}\n")
        }
        File("build/screenshots").mkdirs()
        File("build/screenshots/probe.txt").writeText(sb.toString())
        println(sb)
    }
}

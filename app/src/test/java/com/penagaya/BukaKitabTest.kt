package com.penagaya

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.penagaya.ui.SourcesCard
import com.penagaya.util.PenaAi
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** Tombol "Buka kitab" di kartu sumber harus membuka halaman kitab (dialog), bukan diam saja. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], application = PenagayaApplication::class)
class BukaKitabTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @Test fun ketukBukaKitabMembukaHalaman() {
        val text = "Jawaban.\n\n${PenaAi.SOURCES_HEADER}\n• التبيان في آداب حملة القرآن — النووي, juz 1, hlm. 47 — https://turath.io/book/1711?page=2000"
        val items = PenaAi.parseSources(text)
        rule.setContent {
            var page by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf<Pair<Int, Int>?>(null) }
            page?.let { (b, p) -> com.penagaya.ui.KitabPageDialog(b, p, false, Color.Black, Color.Gray) { page = null } }
            LazyColumn(Modifier.fillMaxSize()) {
                item {
                    Surface(color = Color.White) {
                        Box(Modifier.padding(14.dp)) {
                            Column {
                                SelectionContainer { Text("Isi jawaban") }
                                SourcesCard(items, false, Color.Black, Color.Gray, Color.LightGray) { page = it }
                            }
                        }
                    }
                }
            }
        }
        rule.onNodeWithText("Buka kitab").performClick()
        rule.waitForIdle()
        val n = rule.onAllNodesWithText("Situs ↗").fetchSemanticsNodes().size
        assertTrue("Dialog halaman kitab tidak muncul", n > 0)
    }
}

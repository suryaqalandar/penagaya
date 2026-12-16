package com.penagaya.util

import android.webkit.WebView
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Text
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.core.view.descendants
import org.robolectric.shadows.ShadowDialog
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.penagaya.ui.SourcesCard
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], qualifiers = "w360dp-h640dp")
class PenaAiSourceLinksTest {
    @get:Rule val compose = createComposeRule()

    @Test fun setiapSumberDanMenuKetigaBisaDibukaSetelahJawabanPanjang() {
        val sources = (1..8).map { i ->
            PenaAi.SourceItem("كتاب رقم $i", "Juz 1 · Hlm. $i", "https://shamela.ws/book/123/$i", true)
        }
        compose.setContent {
            LazyColumn {
                item {
                    androidx.compose.foundation.layout.Column {
                        Text("Jawaban panjang\n".repeat(150))
                        SourcesCard(sources, false, Color.Black, Color.Gray, Color.LightGray)
                    }
                }
            }
        }
        compose.onNodeWithText("Lihat sumber (8)").performScrollTo().performTouchInput { click() }
        fun openReader(url: String) {
            compose.onNodeWithText(if ("turath" in url) "Membuka Turath…" else "Membuka Maktabah Syamilah…").assertIsDisplayed()
            compose.runOnIdle {
                val dialog = ShadowDialog.getLatestDialog()
                val webView = (dialog.window!!.decorView as android.view.ViewGroup).descendants.filterIsInstance<WebView>().single()
                assertEquals(url, shadowOf(webView).lastLoadedUrl)
            }
            // Tanpa panah kembali: tombol kembali HP membawa pengguna ke daftar sumber
            compose.runOnIdle { (ShadowDialog.getLatestDialog() as androidx.activity.ComponentDialog).onBackPressedDispatcher.onBackPressed() }
            compose.waitForIdle()
        }
        for ((index, source) in sources.withIndex()) {
            compose.onNode(hasScrollToIndexAction() and hasAnyAncestor(isDialog())).performScrollToIndex(index)
            val row = hasAnyDescendant(hasText(source.title)) and hasClickAction()
            compose.onNode(hasText("Buka kitab ↗") and hasAnyAncestor(row), useUnmergedTree = true)
                .performTouchInput { click() }
            openReader(source.url!!)
            if (index == 2) {
                compose.onNode(hasText("Lainnya ▾") and hasAnyAncestor(row), useUnmergedTree = true)
                    .performTouchInput { click() }
                compose.onNodeWithText("Turath").performTouchInput { click() }
                openReader("https://turath.io/book/123?page=3")
            }
        }
    }
}

package com.penagaya.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

@org.junit.runner.RunWith(org.robolectric.RobolectricTestRunner::class)
@org.robolectric.annotation.Config(sdk = [34])
class PenaAiTest {
    @Test fun pilihModelFlashTerbaru() {
        val names = listOf(
            "models/gemini-2.5-flash", "models/gemini-3.0-flash", "models/gemini-3.0-flash-lite",
            "models/gemini-3.5-flash-preview-09", "models/gemini-3.0-pro", "models/gemini-3.0-flash-image",
            "models/gemini-embedding-001", "models/gemini-flash-latest"
        )
        assertEquals("gemini-3.5-flash-preview-09", PenaAi.pickModel(names))
        assertEquals("gemini-3.5-flash-preview-09", PenaAi.pickModel(listOf("models/gemini-3.5-flash-preview-09", "models/gemini-2.0-flash-lite")))
        assertEquals(null, PenaAi.pickModel(listOf("models/gemini-3.0-pro")))
    }

    @Test fun potonganJawabanTanpaBagianBerpikir() {
        val json = """{"candidates":[{"content":{"role":"model","parts":[{"text":"rencana...","thought":true},{"text":"Sabar adalah "},{"text":"kekuatan."}]}}]}"""
        assertEquals("Sabar adalah kekuatan.", PenaAi.chunkText(json))
        assertEquals("", PenaAi.chunkText("""{"usageMetadata":{}}"""))
        assertEquals("", PenaAi.chunkText("bukan json"))
    }

    @Test fun judulObrolan() {
        assertEquals("Apa dalil keutamaan silaturahmi?", PenaAi.Store.titleFor("Apa dalil keutamaan silaturahmi?\nlengkap"))
        assertTrue(PenaAi.Store.titleFor("x".repeat(100)).endsWith("…"))
        assertEquals("Obrolan baru", PenaAi.Store.titleFor("  "))
    }

    @Test fun urutanModelCadangan() {
        val names = listOf("models/gemini-3.0-flash", "models/gemini-2.5-flash", "models/gemini-3.5-flash-preview-09",
            "models/gemini-3.0-flash-lite", "models/gemini-3.0-pro", "models/gemini-2.0-flash")
        assertEquals(listOf("gemini-3.5-flash-preview-09", "gemini-3.0-flash", "gemini-3.0-flash-lite", "gemini-2.5-flash", "gemini-2.0-flash"), PenaAi.rankModels(names))
    }

    @Test fun modelPenggantiDariPesan404() {
        val msg = "This model models/gemini-2.5-flash is no longer available to new users. Please update your code to use models/gemini-3.5-flash-lite for the latest features and improvements."
        assertEquals("gemini-3.5-flash-lite", PenaAi.suggestedModel(msg, "gemini-2.5-flash"))
        assertEquals(null, PenaAi.suggestedModel("Not found", "gemini-2.5-flash"))
    }

    @Test fun urutanClaudeDanChatGpt() {
        assertEquals(listOf("claude-sonnet-5-5", "claude-haiku-5-5"),
            PenaAi.rankClaude(listOf("claude-opus-5-5", "claude-sonnet-4-5-20250929", "claude-sonnet-5-5", "claude-haiku-4-5", "claude-haiku-5-5")))
        assertEquals(listOf("gpt-6.2-sol", "gpt-6.2-astra"),
            PenaAi.rankOpenAi(listOf("gpt-6.2-astra", "gpt-6.2-sol", "gpt-5.5", "gpt-5.5-pro", "gpt-realtime-2.1", "gpt-image-2", "gpt-5.4-mini-2026-03-17")))
        val k = PenaAi.Keys(claude = " ", gemini = "g", openai = "o")
        assertEquals(listOf(PenaAi.Provider.GEMINI, PenaAi.Provider.OPENAI), k.ordered().map { it.first })
    }

    @Test fun sumberTidakIkutKeCatatan() {
        val t = "Judul\n\nIsi.\n\n" + PenaAi.SOURCES_HEADER + "\n• Kitab — https://app.turath.io/book/1?page=2"
        assertEquals("Judul\n\nIsi.", PenaAi.withoutSources(t))
        assertEquals("Tanpa sumber", PenaAi.withoutSources("Tanpa sumber"))
    }
}

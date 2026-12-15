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
        assertEquals("gemini-3.0-flash", PenaAi.pickModel(names))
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
        assertEquals(listOf("gemini-3.0-flash", "gemini-2.5-flash", "gemini-3.5-flash-preview-09", "gemini-3.0-flash-lite"), PenaAi.rankModels(names))
    }
}

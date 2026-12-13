package com.penagaya

import com.penagaya.util.MarkdownUtils
import org.junit.Test
import org.junit.Assert.*

class ExampleUnitTest {
    @Test
    fun testCombinedFormatting() {
        val testInputs = listOf(
            "**_<u>Fokus Utama Perubahan pada Prompt Ini:</u>_**",
            "<u>_**Fokus Utama Perubahan pada Prompt Ini:**_</u>",
            "**<u>_Fokus Utama Perubahan pada Prompt Ini:_</u>**",
            "_**<u>Fokus Utama Perubahan pada Prompt Ini:</u>**_",
            "<i><u>Fokus Utama Perubahan pada Prompt Ini:</u></i>",
            "<b><i><u>Fokus Utama Perubahan pada Prompt Ini:</u></i></b>",
            "***<u>Fokus Utama Perubahan pada Prompt Ini:</u>***"
        )
        val expectedClean = "Fokus Utama Perubahan pada Prompt Ini:"

        for (input in testInputs) {
            val result = MarkdownUtils.parseMarkdownStructure(input)
            println("INPUT:  $input")
            println("CLEAN:  '${result.cleanText}'")
            println("SPANS:  ${result.spans}")
            assertEquals("Clean text mismatch for input: $input", expectedClean, result.cleanText)
            assertFalse("Result contains raw tags: '${result.cleanText}'", result.cleanText.contains("<") || result.cleanText.contains(">") || result.cleanText.contains("*") || result.cleanText.contains("_"))
            assertTrue("Expected at least 2 styles for $input", result.spans.size >= 2)
        }
    }

    @Test
    fun testGeminiCopyNormalization() {
        val geminiRawText = """
            Berikut adalah poin-poin penting:
            *   Poin pertama dengan spasi ekstra dari Gemini
            *   Poin kedua dengan sub-poin:
                *   Sub-poin tingkat 1
                *   Sub-poin tingkat 2
            -   Poin ketiga memakai strip
            +   Poin keempat memakai plus
            1.   Langkah pertama penomoran
            2.   Langkah kedua penomoran
            **3.**  Langkah ketiga dengan angka tebal
            - [ ] Checklist tugas belum selesai
            - [x] Checklist tugas sudah selesai
        """.trimIndent()

        val normalized = MarkdownUtils.normalizeListFormatting(geminiRawText)
        println("NORMALIZED OUTPUT:\n$normalized")

        // Assert bullets are normalized cleanly
        assertTrue(normalized.contains("• Poin pertama dengan spasi ekstra dari Gemini"))
        assertTrue(normalized.contains("• Poin kedua dengan sub-poin:"))
        assertTrue(normalized.contains("  • Sub-poin tingkat 1"))
        assertTrue(normalized.contains("• Poin ketiga memakai strip"))
        assertTrue(normalized.contains("• Poin keempat memakai plus"))
        assertTrue(normalized.contains("1. Langkah pertama penomoran"))
        assertTrue(normalized.contains("2. Langkah kedua penomoran"))
        assertTrue(normalized.contains("3. Langkah ketiga dengan angka tebal"))
        assertTrue(normalized.contains("☐ Checklist tugas belum selesai"))
        assertTrue(normalized.contains("☑ Checklist tugas sudah selesai"))

        // Ensure awkward Gemini spacing (*   or 1.   ) is eliminated
        assertFalse(normalized.contains("*   "))
        assertFalse(normalized.contains("1.   "))
    }
}
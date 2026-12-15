package com.penagaya.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.assertFalse
import org.junit.Test

@org.junit.runner.RunWith(org.robolectric.RobolectricTestRunner::class)
@org.robolectric.annotation.Config(sdk = [34])
class PenaAiNuOnlineTest {
    @Test fun hanyaRubrikKeislaman() {
        assertEquals(
            "https://islam.nu.or.id/bahtsul-masail/gula-atau-susu-terkena-kotoran-cecak-Nar3Z",
            PenaAiNuOnline.normalize("https://www.nu.or.id/bahtsul-masail/gula-atau-susu-terkena-kotoran-cecak-Nar3Z.")
        )
        assertNull(PenaAiNuOnline.normalize("https://nu.or.id/nasional/berita-politik-abcde12345"))
        assertNull(PenaAiNuOnline.normalize("https://contoh.com/bahtsul-masail/abcdefghijk"))
        assertNull(PenaAiNuOnline.normalize("https://islam.nu.or.id/bahtsul-masail"))
    }

    @Test fun isiArtikelTanpaMenu() {
        val body = "Jawaban panjang tentang najis cecak. ".repeat(10)
        val html = """
            <html><head><meta property="og:title" content="Gula Terkena Kotoran Cecak, Bagaimana?"></head><body>
            <nav>Menu</nav>
            <div class="w-full detail-style" id="detail-content"><p><strong>Pertanyaan</strong></p>
            <p>Apa hukumnya?</p><p>Baca Juga</p><p>Judul lain</p><p>$body</p><p>Wallahu a'lam.</p>
            <p>Tags</p><p>najis</p><p>Terpopuler</p><p>Berita lain</p></div></body></html>
        """.trimIndent()
        val a = PenaAiNuOnline.parseArticle(html, "https://islam.nu.or.id/bahtsul-masail/x-Nar3Z")!!
        assertEquals("Gula Terkena Kotoran Cecak, Bagaimana?", a.title)
        assertTrue(a.text.startsWith("Pertanyaan"))
        assertTrue(a.text.contains("Wallahu a'lam."))
        assertFalse(a.text.contains("Terpopuler"))
        assertFalse(a.text.contains("Judul lain"))
    }
}

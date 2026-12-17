package com.penagaya.util

import org.junit.Test

/** SEMENTARA: memanggil situs asli untuk melihat mutu hasil. */
@org.junit.runner.RunWith(org.robolectric.RobolectricTestRunner::class)
@org.robolectric.annotation.Config(sdk = [34])
class PissLangsungTest {
    @Test fun langsung() = kotlinx.coroutines.runBlocking {
        val c = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        val out = java.io.File("build/screenshots").apply { mkdirs() }.resolve("_piss.txt")
        val soal = mapOf(
            "F1" to listOf("safar hari jumat", "bepergian jumat", "bepergian hari jumat sebelum zawal"), "F2" to listOf("zakat fitrah uang", "zakat fitri uang"),
            "F3" to listOf("harta istri suami", "utang suami istri", "tabungan istri utang suami"), "F4" to listOf("jamak shalat hujan", "menjamak shalat hujan"),
            "F5" to listOf("batal wudu istri", "sentuh wudu istri"), "F6" to listOf("pahala bacaan mayit", "tahlilan pahala mayit", "sedekah mayit"),
            "F7" to listOf("qadha shalat", "qadha shalat ditinggalkan"), "F8" to listOf("ziarah makam nabi", "tawassul nabi"),
            "A1" to listOf("istiwa arsy", "Allah tempat arah"), "A2" to listOf("tawassul orang saleh", "tawassul nabi"), "K1" to listOf("hasad", "penyakit hasad"),
            "R2" to listOf("hak kewajiban istri", "kewajiban suami istri"), "M1" to listOf("syarat sah jumat", "syarat shalat jumat"))
        out.writeText("")
        for ((id, f) in soal) try {
            val a = PenaAiPiss.search(c, f); val t = PenaAiPiss.trace(c, a)
            out.appendText("== $id $f\n" + a.joinToString("") { "  P ${it.title} | ${it.text.length} huruf, ${it.ibarat.size} ibarat | ${it.url}\n     ${it.text.take(260).replace('\n', ' ')}\n" } +
                t.joinToString("") { "    K ${it.citation}\n" } + "    ${PenaAiSources.TurathPace.summary()}\n")
        } catch (e: Exception) { out.appendText("== $id GAGAL $e\n") }
    }
}

package com.penagaya.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

@org.junit.runner.RunWith(org.robolectric.RobolectricTestRunner::class)
@org.robolectric.annotation.Config(sdk = [34])
class PenaMnemonicTest {
    private val daftar = listOf(
        "agnes-3.0-flash", "deepseek-v4.1-flash", "deepseek-v4.1-flash-1017", "deepseek-v4.1-flash-1017-fast",
        "deepseek-v4.1-flash-1017-jb", "deepseek-v4.1-flash-1214", "deepseek-v4.1-flash-1214-fast",
        "deepseek-v4.1-flash-1214-jb", "deepseek-v4.1-flash-fast", "sensenova-6.9-flash"
    )

    @Test fun versiTerbaruDuluTanpaFastDanJb() = assertEquals(
        listOf("deepseek-v4.1-flash-1214", "deepseek-v4.1-flash-1017", "deepseek-v4.1-flash"),
        PenaAi.rankMnemonic(daftar)
    )

    @Test fun kunciTersimpanTerpisahDanIkutUrutan() {
        val k = PenaAi.Keys(mnemonic = "sk-contohKunciMnemonic01")
        assertEquals(listOf(PenaAi.Provider.MNEMONIC to "sk-contohKunciMnemonic01"), k.ordered())
        assertTrue(PenaAi.Provider.MNEMONIC.looksLikeKey("sk-bRmContohKunciTZFe123"))
        assertFalse(PenaAi.Provider.MNEMONIC.looksLikeKey("sk-ant-bukanKunciMnemonic"))
    }

    @Test fun badanPermintaanFormatOpenAiBiasa() {
        val b = PenaAi.mnemonicBody("deepseek-v4.1-flash-1017", listOf(PenaAi.Message("user", "Assalamualaikum")), "sistem", json = false)
        assertEquals("deepseek-v4.1-flash-1017", b.getString("model"))
        assertFalse(b.has("thinking")); assertFalse(b.has("reasoning_effort"))
        assertEquals(2, b.getJSONArray("messages").length())
    }
}

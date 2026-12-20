package com.penagaya.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

@org.junit.runner.RunWith(org.robolectric.RobolectricTestRunner::class)
@org.robolectric.annotation.Config(sdk = [34])
class PenaMnemonicTest {
    @Test fun modelBawaanDidahulukan() = assertEquals(
        listOf("deepseek-v4.1-flash-1017", "deepseek-v4.2-flash"),
        PenaAi.rankMnemonic(listOf("gpt-x", "deepseek-v4.2-flash", "deepseek-v4.1-flash-1017"))
    )

    @Test fun tanpaModelBawaanPakaiFlashTerbaru() =
        assertEquals(listOf("deepseek-v4.2-flash"), PenaAi.rankMnemonic(listOf("deepseek-v4.2-flash", "llama")).take(1))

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

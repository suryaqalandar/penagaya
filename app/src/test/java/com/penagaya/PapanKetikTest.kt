package com.penagaya

import android.view.WindowManager.LayoutParams
import androidx.activity.ComponentActivity
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.penagaya.ui.PapanKetikTanpaGeser
import com.penagaya.ui.PenaAiScreen
import com.penagaya.ui.theme.PenagayaTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** Kejadian 29 Des 2026: papan ketik terbuka di Pena AI, seluruh layar tergeser dan sapaannya menabrak jam. */
@RunWith(AndroidJUnit4::class)
class PapanKetikTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    private fun geser() = rule.activity.window.attributes.softInputMode and LayoutParams.SOFT_INPUT_MASK_ADJUST

    private fun bertumpuk(diharapkan: Int) {
        val semula = geser(); val satu = mutableStateOf(true); val dua = mutableStateOf(false)
        rule.setContent { if (satu.value) PapanKetikTanpaGeser(); if (dua.value) PapanKetikTanpaGeser() }
        rule.waitForIdle(); assertEquals(diharapkan, geser())
        // Berpindah halaman: yang baru sudah terpasang sebelum yang lama ditutup
        rule.runOnUiThread { dua.value = true }; rule.waitForIdle(); rule.runOnUiThread { satu.value = false }; rule.waitForIdle(); assertEquals(diharapkan, geser())
        rule.runOnUiThread { dua.value = false }; rule.waitForIdle(); assertEquals("dikembalikan untuk halaman lain", semula, geser())
    }
    @Test @Config(sdk = [34]) fun androidBaru() = bertumpuk(LayoutParams.SOFT_INPUT_ADJUST_NOTHING)
    @Suppress("DEPRECATION")
    @Test @Config(sdk = [29]) fun androidLama() = bertumpuk(LayoutParams.SOFT_INPUT_ADJUST_RESIZE)

    @Test @Config(sdk = [34]) fun penaAi() {
        com.penagaya.util.PenaGate.setUnlocked(rule.activity, true)
        rule.setContent { PenagayaTheme(darkTheme = true) { PenaAiScreen(true, {}) {} } }; rule.waitForIdle(); assertEquals(LayoutParams.SOFT_INPUT_ADJUST_NOTHING, geser())
    }
}

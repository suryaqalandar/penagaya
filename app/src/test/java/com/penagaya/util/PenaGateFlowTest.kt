package com.penagaya.util

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** Alur gerbang Pena AI tanpa menuliskan kata sandi yang benar di kode tes. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class PenaGateFlowTest {
    private val context get() = ApplicationProvider.getApplicationContext<Context>()

    @Before fun kunci() = PenaGate.setUnlocked(context, false)
    @After fun bersih() = PenaGate.setUnlocked(context, false)

    @Test fun kataSandiSalahTidakMembuka() {
        assertEquals(PenaGate.Result.Wrong, PenaGate.tryUnlock(context, "bukan-kata-sandinya".toCharArray()))
        assertEquals(PenaGate.Result.Wrong, PenaGate.tryUnlock(context, CharArray(0)))
        assertFalse(PenaGate.unlocked(context).value)
    }

    @Test fun limaKaliSalahDijeda() {
        repeat(4) { assertEquals(PenaGate.Result.Wrong, PenaGate.tryUnlock(context, "salah$it".toCharArray())) }
        assertTrue(PenaGate.tryUnlock(context, "salah4".toCharArray()) is PenaGate.Result.Paused)
        assertTrue(PenaGate.pauseLeftMs(context) > 0)
        // Selama jeda, percobaan apa pun ditolak tanpa dicocokkan
        assertTrue(PenaGate.tryUnlock(context, "apa-saja".toCharArray()) is PenaGate.Result.Paused)
    }
}

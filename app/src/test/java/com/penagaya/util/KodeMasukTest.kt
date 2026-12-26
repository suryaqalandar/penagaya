package com.penagaya.util

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class KodeMasukTest {
    @Test fun hanyaEnamAngka() {
        assertEquals("123456", KodeMasuk.angka("123 456")); assertEquals("012345", KodeMasuk.angka(" 012345 ")); assertEquals("123456", KodeMasuk.angka("123\u00A0456"))
        listOf(null, "", "12345", "1234567", "12a456", "Kode 123456", "12 3456", "1980010112").forEach { assertNull("$it", KodeMasuk.angka(it)) }
        assertThrows(IllegalArgumentException::class.java) { KodeMasuk.isi("1';alert(1)") }
    }

    @Test fun dibukaSekaliTiapMasuk() {
        val k = KodeMasuk()
        assertFalse("halaman sandi", k.catat("\"bukan\"", true, 1)); assertTrue(k.catat("\"kode\"", true, 100)); assertEquals(100L, k.sejak)
        assertFalse("periksa ulang", k.catat("\"kode\"", true, 200)); assertFalse("kode ditolak, halaman sama", k.catat("\"kode\"", true, 300)); assertEquals("kode yang baru disalin tetap berlaku", 100L, k.sejak)
        k.catat("\"bukan\"", true, 400); assertTrue("masuk lagi", k.catat("\"kode\"", true, 500))
        val g = KodeMasuk(); assertFalse("bersama kata sandi", g.catat("\"gabung\"", true, 1)); assertTrue(g.tampil)
        val m = KodeMasuk(); assertFalse("dimatikan", m.catat("\"kode\"", false, 1)); assertTrue(m.tampil); assertFalse(KodeMasuk().catat(null, true, 1))
    }

    @Test fun klipLamaTidakDipakai() {
        val c = Robolectric.buildActivity(Activity::class.java).setup().get(); val m = c.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        m.setPrimaryClip(ClipData.newPlainText("", "654 321")); val t = m.primaryClipDescription!!.timestamp
        assertEquals("654321", KodeMasuk.papanKlip(c, t)); assertNull("disalin sebelum halamannya muncul", KodeMasuk.papanKlip(c, t + 1))
        KodeMasuk.bersihkanKlip(c); assertNull(KodeMasuk.papanKlip(c, 0))
        m.setPrimaryClip(ClipData.newPlainText("", "teks lain")); assertNull(KodeMasuk.papanKlip(c, 0))
    }

    @Test fun membukaAuthenticator() {
        val a = Robolectric.buildActivity(Activity::class.java).setup().get(); assertFalse(KodeMasuk.terpasang(a)); assertFalse(KodeMasuk.buka(a))
        val n = ComponentName(KodeMasuk.PAKET, "x.Utama"); shadowOf(a.packageManager).apply { addActivityIfNotPresent(n); addIntentFilterForActivity(n, IntentFilter(Intent.ACTION_MAIN).apply { addCategory(Intent.CATEGORY_LAUNCHER) }) }
        assertTrue(KodeMasuk.terpasang(a)); assertTrue(KodeMasuk.buka(a)); val i = shadowOf(a).nextStartedActivity
        assertEquals(KodeMasuk.PAKET, i.component?.packageName ?: i.`package`); assertEquals("di atas Penagaya, bukan tugas lain", 0, i.flags and Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    /** Skripnya hanya mengisi: tidak ada yang menekan tombol atau mengirim formulir. */
    @Test fun skripTidakMasukSendiri() { listOf(KodeMasuk.PERIKSA, KodeMasuk.isi("123456")).forEach { s -> listOf("click", "submit", "fetch", "XMLHttp", "console", "Bridge").forEach { assertFalse(it, it in s) } } }
}

package com.penagaya.util

import android.app.Application
import android.content.Context
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.util.concurrent.atomic.AtomicInteger

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], application = Application::class)
class PemicuBackupTest {
    @Test fun hanyaYangDicadangkan() {
        val c: Context = RuntimeEnvironment.getApplication(); val n = AtomicInteger(); val s = CoroutineScope(Dispatchers.Default); val skp = c.getSharedPreferences("skp", Context.MODE_PRIVATE)
        fun jeda() = repeat(20) { shadowOf(android.os.Looper.getMainLooper()).idle(); Thread.sleep(50) }
        s.launch { PemicuBackup.perubahan(c, 200).collect { n.incrementAndGet() } }; jeda(); assertEquals("saat dibuka tidak menulis apa pun", 0, n.get())
        skp.edit().putString("ringkasan", "x").commit(); jeda(); assertEquals("ringkasan SKP tidak dicadangkan", 0, n.get())
        repeat(3) { skp.edit().putString("lampiran", "isi $it").commit() }; jeda(); assertEquals("beberapa perubahan beruntun satu kali saja", 1, n.get())
        skp.edit().putString("folder_rhk", "{\"a\":\"b\"}").commit(); jeda(); assertEquals(2, n.get())
        c.getSharedPreferences("pena_koreksi", Context.MODE_PRIVATE).edit().putString("daftar", "[1]").commit(); jeda(); assertEquals(3, n.get())
        c.getSharedPreferences("pena_sampai", Context.MODE_PRIVATE).edit().putString("daftar", "[1]").commit(); jeda(); assertEquals(4, n.get())
        val tpl = com.penagaya.data.ActivityWorkTemplatePreferences; tpl.getTemplates(c); jeda(); assertEquals("template bawaan tidak memicu backup", 4, n.get())
        tpl.deleteTemplate(c, "def_min_1"); jeda(); assertEquals(5, n.get())
        s.cancel()
    }
}

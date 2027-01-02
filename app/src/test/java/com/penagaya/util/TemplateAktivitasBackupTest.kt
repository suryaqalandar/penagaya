package com.penagaya.util

import android.app.Application
import android.content.Context
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.penagaya.data.ActivityWorkTemplate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import com.penagaya.data.ActivityWorkTemplatePreferences as T

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], application = Application::class)
class TemplateAktivitasBackupTest {
    private val c: Context get() = RuntimeEnvironment.getApplication()
    private fun hpBaru() { c.getSharedPreferences("activity_work_templates_prefs", Context.MODE_PRIVATE).edit().clear().commit() }

    @Test fun pindahHp() {
        assertEquals("belum pernah dibuka", "", T.cadangkan(c)); val awal = T.getTemplates(c); assertEquals("masih bawaan", "", T.cadangkan(c))
        val buatan = ActivityWorkTemplate("buatan", "SENIN", "Madin \"Al-Falah\"", "Baris satu\nBaris dua", "Madin"); val ubah = awal.first { it.id == "def_kond_1" }.copy(activityName = "Bimwin")
        T.addTemplate(c, buatan); T.updateTemplate(c, ubah); T.deleteTemplate(c, "def_min_1"); val lama = T.getTemplates(c); val isi = T.cadangkan(c)
        hpBaru(); T.pulihkan(c, isi); assertEquals("isi dan urutannya sama persis", lama, T.getTemplates(c)); T.pulihkan(c, isi); assertEquals("dipulihkan dua kali tidak dobel", lama, T.getTemplates(c))
        hpBaru(); T.addTemplate(c, ActivityWorkTemplate("lain", "RABU", "Baru di HP ini", "")); T.addTemplate(c, buatan.copy(id = "kembar")); T.updateTemplate(c, awal.first { it.id == "def_kond_2" }.copy(activityName = "Diubah di HP ini"))
        T.pulihkan(c, isi); val l = T.getTemplates(c); assertEquals(1, l.count { it.activityName == buatan.activityName }); assertTrue(l.any { it.id == "lain" }); assertEquals("Bimwin", l.first { it.id == "def_kond_1" }.activityName); assertEquals("Diubah di HP ini", l.first { it.id == "def_kond_2" }.activityName); assertFalse("yang dihapus tetap terhapus", l.any { it.id == "def_min_1" })
    }
    @Test fun isiRusakAtauKosong() {
        val awal = T.getTemplates(c); T.pulihkan(c, ""); T.pulihkan(c, "[]"); T.pulihkan(c, "[{\"hari\":\"X\",\"kegiatan\":\"a\"}]"); runCatching { T.pulihkan(c, "rusak") }; assertEquals(awal, T.getTemplates(c))
    }
}

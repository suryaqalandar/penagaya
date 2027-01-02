package com.penagaya.data

import android.content.Context
import androidx.core.content.edit
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.util.Calendar
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

enum class ActivityDayKey(val code: String, val displayName: String, val chipLabel: String) {
    KONDISIONAL("KONDISIONAL", "Kondisional", "⭐ Kondisional"),
    SENIN("SENIN", "Senin", "Senin"),
    SELASA("SELASA", "Selasa", "Selasa"),
    RABU("RABU", "Rabu", "Rabu"),
    KAMIS("KAMIS", "Kamis", "Kamis"),
    JUMAT("JUMAT", "Jumat", "Jumat"),
    SABTU("SABTU", "Sabtu", "Sabtu"),
    MINGGU("MINGGU", "Minggu", "Minggu");

    companion object {
        fun fromCalendarDay(dayOfWeekInt: Int): ActivityDayKey {
            return when (dayOfWeekInt) {
                Calendar.MONDAY -> SENIN
                Calendar.TUESDAY -> SELASA
                Calendar.WEDNESDAY -> RABU
                Calendar.THURSDAY -> KAMIS
                Calendar.FRIDAY -> JUMAT
                Calendar.SATURDAY -> SABTU
                Calendar.SUNDAY -> MINGGU
                else -> SENIN
            }
        }
    }
}

data class ActivityWorkTemplate(
    val id: String = UUID.randomUUID().toString(),
    val dayKey: String, // KONDISIONAL, SENIN, SELASA, RABU, KAMIS, JUMAT, SABTU, MINGGU
    val activityName: String,
    val workDescription: String,
    val category: String = ""
)

object ActivityWorkTemplatePreferences {
    private const val PREFS_NAME = "activity_work_templates_prefs"
    private const val KEY_TEMPLATES = "saved_activity_templates_v3"
    private val gson = Gson()

    fun getDefaultTemplates(): List<ActivityWorkTemplate> {
        return listOf(
            // --- KONDISIONAL (Semua kegiatan non-majelis taklim / fleksibel) ---
            ActivityWorkTemplate(
                id = "def_kond_1",
                dayKey = ActivityDayKey.KONDISIONAL.code,
                activityName = "Bimbingan Perkawinan (Bimwin) Calon Pengantin di KUA",
                workDescription = "Memberikan bimbingan perkawinan dan pembekalan ketahanan keluarga sakinah kepada calon pengantin (Bimwin Catin) di KUA.",
                category = "Bimwin"
            ),
            ActivityWorkTemplate(
                id = "def_kond_2",
                dayKey = ActivityDayKey.KONDISIONAL.code,
                activityName = "Layanan Konsultasi Keagamaan Masyarakat di KUA",
                workDescription = "Memberikan layanan konsultasi, bimbingan, dan penjelasan hukum serta solusi persoalan keagamaan kepada masyarakat di KUA.",
                category = "Konsultasi"
            ),
            ActivityWorkTemplate(
                id = "def_kond_3",
                dayKey = ActivityDayKey.KONDISIONAL.code,
                activityName = "Pengukuran dan Kalibrasi Arah Kiblat [Nama Tempat]",
                workDescription = "Melaksanakan pengukuran dan penetapan arah kiblat di [Nama Tempat] bersama pengurus dan tim KUA.",
                category = "Kiblat"
            ),
            ActivityWorkTemplate(
                id = "def_kond_4",
                dayKey = ActivityDayKey.KONDISIONAL.code,
                activityName = "Pembacaan Doa pada Acara [Nama Acara]",
                workDescription = "Menghadiri serta memimpin pembacaan doa pada kegiatan [Nama Acara] di lingkungan kecamatan/desa.",
                category = "Doa"
            ),
            ActivityWorkTemplate(
                id = "def_kond_5",
                dayKey = ActivityDayKey.KONDISIONAL.code,
                activityName = "Pelaksanaan Tugas Dinas Khusus / Disposisi Atasan",
                workDescription = "Melaksanakan tugas dinas khusus berdasarkan arahan dan disposisi Kepala KUA dalam rangka [Uraian Kegiatan].",
                category = "Disposisi"
            ),
            ActivityWorkTemplate(
                id = "def_kond_6",
                dayKey = ActivityDayKey.KONDISIONAL.code,
                activityName = "Apel Pagi dan Rapat Koordinasi KUA",
                workDescription = "Mengikuti apel pagi bersama dan rapat koordinasi mingguan tugas kepenyuluhan agama Islam di lingkungan KUA.",
                category = "Koordinasi"
            ),
            ActivityWorkTemplate(
                id = "def_kond_7",
                dayKey = ActivityDayKey.KONDISIONAL.code,
                activityName = "Penyusunan Rencana Kerja Bimbingan dan Penyuluhan",
                workDescription = "Menyusun rencana kerja, materi bimbingan, dan jadwal kepenyuluhan tatap muka untuk satu pekan ke depan.",
                category = "Perencanaan"
            ),
            ActivityWorkTemplate(
                id = "def_kond_8",
                dayKey = ActivityDayKey.KONDISIONAL.code,
                activityName = "Koordinasi Pembinaan Keagamaan Lintas Sektoral",
                workDescription = "Melaksanakan koordinasi dan sinergi program pembinaan keagamaan bersama instansi lintas sektoral tingkat kecamatan/desa.",
                category = "Lintas Sektor"
            ),
            ActivityWorkTemplate(
                id = "def_kond_9",
                dayKey = ActivityDayKey.KONDISIONAL.code,
                activityName = "Penyuluhan Moderasi Beragama [Nama Majelis/Kelompok]",
                workDescription = "Melaksanakan bimbingan dan penyuluhan agama Islam materi Moderasi Beragama dan wawasan kebangsaan kepada jamaah [Nama Majelis/Kelompok] secara tatap muka.",
                category = "Moderasi"
            ),
            ActivityWorkTemplate(
                id = "def_kond_10",
                dayKey = ActivityDayKey.KONDISIONAL.code,
                activityName = "Pembinaan Lembaga Keagamaan / Kelompok Khusus",
                workDescription = "Melaksanakan pembinaan mental spiritual dan bimbingan keagamaan kepada kelompok sasaran binaan khusus.",
                category = "Kelompok Khusus"
            ),
            ActivityWorkTemplate(
                id = "def_kond_11",
                dayKey = ActivityDayKey.KONDISIONAL.code,
                activityName = "Penyuluhan Zakat dan Wakaf [Nama Majelis/Kelompok]",
                workDescription = "Melaksanakan bimbingan dan penyuluhan agama Islam materi literasi Zakat, Infaq, Sedekah, dan Wakaf kepada jamaah [Nama Majelis/Kelompok] secara tatap muka.",
                category = "Zakat Wakaf"
            ),
            ActivityWorkTemplate(
                id = "def_kond_12",
                dayKey = ActivityDayKey.KONDISIONAL.code,
                activityName = "Pembinaan Badan Kesejahteraan Masjid (BKM)",
                workDescription = "Melaksanakan pembinaan pengelolaan manajemen kemakmuran masjid bersama takmir masjid binaan.",
                category = "BKM"
            ),
            ActivityWorkTemplate(
                id = "def_kond_13",
                dayKey = ActivityDayKey.KONDISIONAL.code,
                activityName = "Bimbingan dan Penyuluhan Melalui Media Sosial",
                workDescription = "Menyusun, membuat narasi materi, dan mempublikasikan konten bimbingan/penyuluhan agama Islam melalui media sosial.",
                category = "Media Sosial"
            ),
            ActivityWorkTemplate(
                id = "def_kond_14",
                dayKey = ActivityDayKey.KONDISIONAL.code,
                activityName = "Pembinaan Keagamaan Remaja Masjid (Remas)",
                workDescription = "Melaksanakan bimbingan akhlak, pembinaan rohani, dan kepemimpinan Islam bagi generasi muda dan remaja masjid binaan.",
                category = "Remaja Masjid"
            ),
            ActivityWorkTemplate(
                id = "def_kond_15",
                dayKey = ActivityDayKey.KONDISIONAL.code,
                activityName = "Kegiatan Pengabdian Masyarakat dan Kerjasama Sosial Keagamaan",
                workDescription = "Terlibat aktif dalam kegiatan pembinaan sosial keagamaan dan gotong royong bersama masyarakat di lingkungan binaan.",
                category = "Pengabdian"
            ),
            ActivityWorkTemplate(
                id = "def_kond_16",
                dayKey = ActivityDayKey.KONDISIONAL.code,
                activityName = "Mengikuti Diskusi / Halaqah Ilmiah Keagamaan",
                workDescription = "Mengikuti forum kajian ilmiah, musyawarah hukum Islam, dan peningkatan kompetensi kepenyuluhan bersama kolega penyuluh.",
                category = "Forum Ilmiah"
            ),

            // --- SENIN (Hanya Majelis Taklim) ---
            ActivityWorkTemplate(
                id = "def_sen_1",
                dayKey = ActivityDayKey.SENIN.code,
                activityName = "Bimbingan Majelis Taklim [Nama Majelis]",
                workDescription = "Melaksanakan bimbingan dan penyuluhan agama Islam materi pembinaan keagamaan kepada jamaah [Nama Majelis] secara tatap muka.",
                category = "Majelis Taklim"
            ),

            // --- SELASA (Hanya Majelis Taklim) ---
            ActivityWorkTemplate(
                id = "def_sel_1",
                dayKey = ActivityDayKey.SELASA.code,
                activityName = "Bimbingan Majelis Taklim [Nama Majelis]",
                workDescription = "Melaksanakan bimbingan dan penyuluhan agama Islam materi pembinaan keagamaan kepada jamaah [Nama Majelis] secara tatap muka.",
                category = "Majelis Taklim"
            ),

            // --- RABU (Hanya Majelis Taklim) ---
            ActivityWorkTemplate(
                id = "def_rab_1",
                dayKey = ActivityDayKey.RABU.code,
                activityName = "Bimbingan Majelis Taklim [Nama Majelis]",
                workDescription = "Melaksanakan bimbingan dan penyuluhan agama Islam materi pembinaan keagamaan kepada jamaah [Nama Majelis] secara tatap muka.",
                category = "Majelis Taklim"
            ),

            // --- KAMIS (Hanya Majelis Taklim) ---
            ActivityWorkTemplate(
                id = "def_kam_1",
                dayKey = ActivityDayKey.KAMIS.code,
                activityName = "Bimbingan Majelis Taklim [Nama Majelis]",
                workDescription = "Melaksanakan bimbingan dan penyuluhan agama Islam materi pembinaan keagamaan kepada jamaah [Nama Majelis] secara tatap muka.",
                category = "Majelis Taklim"
            ),

            // --- JUMAT (Majelis Taklim + Khutbah Jumat) ---
            ActivityWorkTemplate(
                id = "def_jum_1",
                dayKey = ActivityDayKey.JUMAT.code,
                activityName = "Pelaksanaan Khutbah Salat Jumat dan Pembinaan Jamaah",
                workDescription = "Menyampaikan khutbah salat Jumat serta memberikan bimbingan keagamaan kepada jamaah masjid binaan.",
                category = "Khutbah"
            ),
            ActivityWorkTemplate(
                id = "def_jum_2",
                dayKey = ActivityDayKey.JUMAT.code,
                activityName = "Bimbingan Majelis Taklim [Nama Majelis]",
                workDescription = "Melaksanakan bimbingan dan penyuluhan agama Islam materi pembinaan keagamaan kepada jamaah [Nama Majelis] secara tatap muka.",
                category = "Majelis Taklim"
            ),

            // --- SABTU (Hanya Majelis Taklim) ---
            ActivityWorkTemplate(
                id = "def_sab_1",
                dayKey = ActivityDayKey.SABTU.code,
                activityName = "Bimbingan Majelis Taklim [Nama Majelis]",
                workDescription = "Melaksanakan bimbingan dan penyuluhan agama Islam materi pembinaan keagamaan kepada jamaah [Nama Majelis] secara tatap muka.",
                category = "Majelis Taklim"
            ),

            // --- MINGGU (Hanya Majelis Taklim) ---
            ActivityWorkTemplate(
                id = "def_min_1",
                dayKey = ActivityDayKey.MINGGU.code,
                activityName = "Bimbingan Majelis Taklim [Nama Majelis]",
                workDescription = "Melaksanakan bimbingan dan penyuluhan agama Islam materi pembinaan keagamaan kepada jamaah [Nama Majelis] secara tatap muka.",
                category = "Majelis Taklim"
            )
        )
    }

    fun getTemplates(context: Context): List<ActivityWorkTemplate> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val rawJson = prefs.getString(KEY_TEMPLATES, null)
        if (rawJson.isNullOrBlank()) {
            val defaults = getDefaultTemplates()
            saveTemplates(context, defaults)
            return defaults
        }
        return try {
            val type = object : TypeToken<List<ActivityWorkTemplate>>() {}.type
            val list = gson.fromJson<List<ActivityWorkTemplate>>(rawJson, type)
            if (list.isNullOrEmpty()) {
                val defaults = getDefaultTemplates()
                saveTemplates(context, defaults)
                defaults
            } else {
                list
            }
        } catch (_: Exception) {
            val defaults = getDefaultTemplates()
            saveTemplates(context, defaults)
            defaults
        }
    }

    fun saveTemplates(context: Context, list: List<ActivityWorkTemplate>) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit {
            putString(KEY_TEMPLATES, gson.toJson(list))
        }
    }

    fun addTemplate(context: Context, template: ActivityWorkTemplate): List<ActivityWorkTemplate> {
        val current = getTemplates(context).toMutableList()
        current.add(0, template)
        saveTemplates(context, current)
        return current
    }

    fun updateTemplate(context: Context, template: ActivityWorkTemplate): List<ActivityWorkTemplate> {
        val current = getTemplates(context).toMutableList()
        val index = current.indexOfFirst { it.id == template.id }
        if (index != -1) {
            current[index] = template
            saveTemplates(context, current)
        }
        return current
    }

    fun deleteTemplate(context: Context, templateId: String): List<ActivityWorkTemplate> {
        val current = getTemplates(context).toMutableList()
        current.removeAll { it.id == templateId }
        saveTemplates(context, current)
        return current
    }

    fun moveTemplateDay(context: Context, templateId: String, newDayKey: String): List<ActivityWorkTemplate> {
        val current = getTemplates(context).toMutableList()
        val index = current.indexOfFirst { it.id == templateId }
        if (index != -1) {
            current[index] = current[index].copy(dayKey = newDayKey)
            saveTemplates(context, current)
        }
        return current
    }

    fun copyTemplateToDay(context: Context, templateId: String, targetDayKey: String): List<ActivityWorkTemplate> {
        val current = getTemplates(context).toMutableList()
        val source = current.firstOrNull { it.id == templateId }
        if (source != null) {
            val copied = source.copy(
                id = UUID.randomUUID().toString(),
                dayKey = targetDayKey
            )
            current.add(0, copied)
            saveTemplates(context, current)
        }
        return current
    }

    /** Untuk berkas backup; kosong selama masih sama dengan bawaan. Nama kolomnya ditulis sendiri, karena nama kolom Gson di APK rilis disingkat dan bisa berbeda antarversi. */
    fun cadangkan(context: Context): String {
        if (context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getString(KEY_TEMPLATES, null).isNullOrBlank()) return ""
        val l = getTemplates(context); if (l == getDefaultTemplates()) return ""
        return JSONArray(l.map { JSONObject().put("id", it.id).put("hari", it.dayKey).put("kegiatan", it.activityName).put("uraian", it.workDescription).put("kategori", it.category) }).toString()
    }

    /** Isi cadangan didahulukan. Template yang dibuat atau diubah di HP ini tetap ada, dan template bawaan yang sudah dihapus di cadangan tidak muncul lagi. */
    fun pulihkan(context: Context, isi: String) {
        val baru = JSONArray(isi.ifBlank { return }).let { a -> List(a.length()) { a.getJSONObject(it) } }
            .filter { o -> o.optString("kegiatan").isNotBlank() && ActivityDayKey.values().any { it.code == o.optString("hari") } }
            .map { ActivityWorkTemplate(it.optString("id").ifBlank { UUID.randomUUID().toString() }, it.getString("hari"), it.getString("kegiatan"), it.optString("uraian"), it.optString("kategori")) }
        if (baru.isEmpty()) return
        val bawaan = getDefaultTemplates().associateBy { it.id }; val disini = getTemplates(context); val milik = disini.filter { it != bawaan[it.id] }.associateBy { it.id }
        val hasil = baru.map { b -> if (b == bawaan[b.id]) milik[b.id] ?: b else b }
        fun sama(a: ActivityWorkTemplate, b: ActivityWorkTemplate) = a.id == b.id || a.dayKey == b.dayKey && a.activityName == b.activityName && a.workDescription == b.workDescription
        saveTemplates(context, milik.values.filter { m -> hasil.none { sama(it, m) } } + hasil)
    }

    fun resetToDefaults(context: Context): List<ActivityWorkTemplate> {
        val defaults = getDefaultTemplates()
        saveTemplates(context, defaults)
        return defaults
    }
}


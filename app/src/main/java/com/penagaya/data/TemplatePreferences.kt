package com.penagaya.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.first
import com.google.gson.JsonArray
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import java.util.UUID

val Context.templateDataStore by preferencesDataStore(name = "template_prefs")

data class BuktiDukungTemplate(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val sasaranBinaan: String,
    val alamat: String,
    val tanggal: String,
    val waktu: String,
    val materi: String,
    val keterangan: String,
    /** Jenis kegiatan dan judul manual; null pada template lama. */
    val jenis: String? = null,
    val judul: String? = null,
    val subjudul: String? = null
)

object TemplatePreferences {
    private val TEMPLATES_KEY = stringPreferencesKey("bukti_dukung_templates")
    
    /**
     * Baca template satu per satu tanpa refleksi. Gson yang mengisi langsung ke kelas tidak aman di APK rilis: R8
     * menyingkat nama kolom dan membuang pemeriksaan null, sehingga template lama (belum punya jenis) membuat crash.
     * Aplikasi sampai versi 2.0.3 menyimpan kolomnya sebagai huruf a, b, c, dan seterusnya; keduanya dibaca di sini.
     */
    internal fun bacaJson(json: String?): List<BuktiDukungTemplate> {
        val daftar = try { JsonParser.parseString(json ?: "[]") as? JsonArray } catch (_: Exception) { null } ?: return emptyList()
        return daftar.mapNotNull { el ->
            val o = el as? JsonObject ?: return@mapNotNull null
            fun ambil(nama: String, huruf: String): String? =
                listOf(nama, huruf).firstNotNullOfOrNull { k -> o.get(k)?.takeIf { it.isJsonPrimitive }?.asString }
            BuktiDukungTemplate(
                id = ambil("id", "a") ?: UUID.randomUUID().toString(),
                name = ambil("name", "b") ?: "Tanpa nama",
                sasaranBinaan = ambil("sasaranBinaan", "c").orEmpty(),
                alamat = ambil("alamat", "d").orEmpty(),
                tanggal = "",
                waktu = ambil("waktu", "e").orEmpty(),
                materi = ambil("materi", "f").orEmpty(),
                keterangan = ambil("keterangan", "g").orEmpty(),
                jenis = ambil("jenis", "h"),
                judul = ambil("judul", "i"),
                subjudul = ambil("subjudul", "j")
            )
        }
    }

    internal fun tulisJson(daftar: List<BuktiDukungTemplate>): String = JsonArray().apply {
        daftar.forEach { t ->
            add(JsonObject().apply {
                addProperty("id", t.id); addProperty("name", t.name); addProperty("sasaranBinaan", t.sasaranBinaan)
                addProperty("alamat", t.alamat); addProperty("waktu", t.waktu); addProperty("materi", t.materi)
                addProperty("keterangan", t.keterangan)
                t.jenis?.let { addProperty("jenis", it) }; t.judul?.let { addProperty("judul", it) }; t.subjudul?.let { addProperty("subjudul", it) }
            })
        }
    }.toString()

    suspend fun saveTemplate(context: Context, template: BuktiDukungTemplate) {
        context.templateDataStore.edit { prefs ->
            val currentJson = prefs[TEMPLATES_KEY] ?: "[]"
            val templates = bacaJson(currentJson).toMutableList()
            
            // Cek jika sudah ada berdasarkan ID, update jika ada, tambah baru jika tidak
            val index = templates.indexOfFirst { it.id == template.id }
            if (index != -1) {
                templates[index] = template
            } else {
                templates.add(template)
            }
            
            prefs[TEMPLATES_KEY] = tulisJson(templates)
        }
    }
    
    suspend fun deleteTemplate(context: Context, templateId: String) {
        context.templateDataStore.edit { prefs ->
            val currentJson = prefs[TEMPLATES_KEY] ?: "[]"
            val templates = bacaJson(currentJson).toMutableList()
            
            templates.removeAll { it.id == templateId }
            prefs[TEMPLATES_KEY] = tulisJson(templates)
        }
    }
    
    fun getTemplates(context: Context): Flow<List<BuktiDukungTemplate>> {
        return context.templateDataStore.data.map { prefs ->
            bacaJson(prefs[TEMPLATES_KEY])
        }
    }

    suspend fun getTemplatesJsonForBackup(context: Context): String {
        return try {
            val prefs = context.templateDataStore.data.first()
            prefs[TEMPLATES_KEY] ?: "[]"
        } catch (_: Exception) { "[]" }
    }

    suspend fun restoreTemplatesJson(context: Context, json: String) {
        try {
            context.templateDataStore.edit { prefs ->
                prefs[TEMPLATES_KEY] = json
            }
        } catch (_: Exception) {}
    }
}

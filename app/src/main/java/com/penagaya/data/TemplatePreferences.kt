package com.penagaya.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.first
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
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
    private val gson = Gson()
    private val TEMPLATES_KEY = stringPreferencesKey("bukti_dukung_templates")
    
    suspend fun saveTemplate(context: Context, template: BuktiDukungTemplate) {
        context.templateDataStore.edit { prefs ->
            val currentJson = prefs[TEMPLATES_KEY] ?: "[]"
            val type = object : TypeToken<List<BuktiDukungTemplate>>() {}.type
            val templates: MutableList<BuktiDukungTemplate> = try {
                val parsedList: List<BuktiDukungTemplate> = gson.fromJson(currentJson, type)
                parsedList.toMutableList()
            } catch (e: Exception) {
                mutableListOf()
            }
            
            // Cek jika sudah ada berdasarkan ID, update jika ada, tambah baru jika tidak
            val index = templates.indexOfFirst { it.id == template.id }
            if (index != -1) {
                templates[index] = template
            } else {
                templates.add(template)
            }
            
            prefs[TEMPLATES_KEY] = gson.toJson(templates)
        }
    }
    
    suspend fun deleteTemplate(context: Context, templateId: String) {
        context.templateDataStore.edit { prefs ->
            val currentJson = prefs[TEMPLATES_KEY] ?: "[]"
            val type = object : TypeToken<List<BuktiDukungTemplate>>() {}.type
            val templates: MutableList<BuktiDukungTemplate> = try {
                val parsedList: List<BuktiDukungTemplate> = gson.fromJson(currentJson, type)
                parsedList.toMutableList()
            } catch (e: Exception) {
                mutableListOf()
            }
            
            templates.removeAll { it.id == templateId }
            prefs[TEMPLATES_KEY] = gson.toJson(templates)
        }
    }
    
    fun getTemplates(context: Context): Flow<List<BuktiDukungTemplate>> {
        return context.templateDataStore.data.map { prefs ->
            val json = prefs[TEMPLATES_KEY] ?: "[]"
            try {
                val type = object : TypeToken<List<BuktiDukungTemplate>>() {}.type
                gson.fromJson<List<BuktiDukungTemplate>>(json, type) ?: emptyList()
            } catch (e: Exception) {
                emptyList()
            }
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

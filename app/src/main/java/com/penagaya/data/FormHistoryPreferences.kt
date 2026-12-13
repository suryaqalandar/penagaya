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

val Context.formHistoryDataStore by preferencesDataStore(name = "form_history_prefs")

object FormHistoryPreferences {
    private val gson = Gson()
    private const val MAX_HISTORY_SIZE = 10 // Maksimal 10 history per field
    
    // Keys untuk setiap field
    private val FIELD_NAME = "field_name"
    private val FIELD_NIP = "field_nip"
    private val FIELD_POSITION = "field_position"
    private val FIELD_RANK = "field_rank"
    private val FIELD_GROUP = "field_group"
    private val FIELD_PEJABAT_KUA_NAME = "field_pejabat_kua_name"
    private val FIELD_PEJABAT_KUA_NIP = "field_pejabat_kua_nip"
    private val FIELD_PEJABAT_KUA_JABATAN = "field_pejabat_kua_jabatan"
    private val FIELD_LOKASI = "field_lokasi"
    private val FIELD_PENYULUH_NAME = "field_penyuluh_name"
    private val FIELD_PENYULUH_NIP = "field_penyuluh_nip"
    private val FIELD_ALAMAT = "field_alamat"
    private val FIELD_MATERI = "field_materi"
    private val FIELD_KETERANGAN = "field_keterangan"
    private val FIELD_KELOMPOK_BINAAN = "field_kelompok_binaan"
    private val FIELD_NAMA_KUA = "field_nama_kua"
    private val FIELD_NIP_KUA = "field_nip_kua"
    private val FIELD_ACTIVITY_NAME = "field_activity_name"
    private val FIELD_WORK_DESCRIPTION = "field_work_description"
    
    /**
     * Menyimpan input baru ke history field tertentu
     */
    suspend fun saveFieldHistory(context: Context, fieldKey: String, value: String) {
        if (value.isBlank()) return
        
        val key = stringPreferencesKey(fieldKey)
        context.formHistoryDataStore.edit { prefs ->
            val currentJson = prefs[key] ?: "[]"
            val type = object : TypeToken<List<String>>() {}.type
            val history: MutableList<String> = try {
                val parsedList: List<String> = gson.fromJson(currentJson, type)
                parsedList.toMutableList()
            } catch (e: Exception) {
                mutableListOf()
            }
            
            // Hapus jika sudah ada (untuk memindahkan ke atas)
            history.remove(value)
            // Tambahkan di awal
            history.add(0, value)
            // Batasi ukuran history
            if (history.size > MAX_HISTORY_SIZE) {
                history.removeAt(history.size - 1)
            }
            
            prefs[key] = gson.toJson(history)
        }
    }
    
    /**
     * Mengambil history untuk field tertentu
     */
    fun getFieldHistory(context: Context, fieldKey: String): Flow<List<String>> {
        val key = stringPreferencesKey(fieldKey)
        return context.formHistoryDataStore.data.map { prefs ->
            val json = prefs[key] ?: "[]"
            try {
                val type = object : TypeToken<List<String>>() {}.type
                gson.fromJson<List<String>>(json, type) ?: emptyList()
            } catch (e: Exception) {
                emptyList()
            }
        }
    }
    
    /**
     * Helper functions untuk field-field spesifik
     */
    suspend fun saveName(context: Context, value: String) = saveFieldHistory(context, FIELD_NAME, value)
    suspend fun saveNip(context: Context, value: String) = saveFieldHistory(context, FIELD_NIP, value)
    suspend fun savePosition(context: Context, value: String) = saveFieldHistory(context, FIELD_POSITION, value)
    suspend fun saveRank(context: Context, value: String) = saveFieldHistory(context, FIELD_RANK, value)
    suspend fun saveGroup(context: Context, value: String) = saveFieldHistory(context, FIELD_GROUP, value)
    suspend fun savePejabatKuaName(context: Context, value: String) = saveFieldHistory(context, FIELD_PEJABAT_KUA_NAME, value)
    suspend fun savePejabatKuaNip(context: Context, value: String) = saveFieldHistory(context, FIELD_PEJABAT_KUA_NIP, value)
    suspend fun savePejabatKuaJabatan(context: Context, value: String) = saveFieldHistory(context, FIELD_PEJABAT_KUA_JABATAN, value)
    suspend fun saveLokasi(context: Context, value: String) = saveFieldHistory(context, FIELD_LOKASI, value)
    suspend fun savePenyuluhName(context: Context, value: String) = saveFieldHistory(context, FIELD_PENYULUH_NAME, value)
    suspend fun savePenyuluhNip(context: Context, value: String) = saveFieldHistory(context, FIELD_PENYULUH_NIP, value)
    suspend fun saveAlamat(context: Context, value: String) = saveFieldHistory(context, FIELD_ALAMAT, value)
    suspend fun saveMateri(context: Context, value: String) = saveFieldHistory(context, FIELD_MATERI, value)
    suspend fun saveKeterangan(context: Context, value: String) = saveFieldHistory(context, FIELD_KETERANGAN, value)
    suspend fun saveKelompokBinaan(context: Context, value: String) = saveFieldHistory(context, FIELD_KELOMPOK_BINAAN, value)
    suspend fun saveNamaKua(context: Context, value: String) = saveFieldHistory(context, FIELD_NAMA_KUA, value)
    suspend fun saveNipKua(context: Context, value: String) = saveFieldHistory(context, FIELD_NIP_KUA, value)
    suspend fun saveActivityName(context: Context, value: String) = saveFieldHistory(context, FIELD_ACTIVITY_NAME, value)
    suspend fun saveWorkDescription(context: Context, value: String) = saveFieldHistory(context, FIELD_WORK_DESCRIPTION, value)
    
    fun getNameHistory(context: Context): Flow<List<String>> = getFieldHistory(context, FIELD_NAME)
    fun getNipHistory(context: Context): Flow<List<String>> = getFieldHistory(context, FIELD_NIP)
    fun getPositionHistory(context: Context): Flow<List<String>> = getFieldHistory(context, FIELD_POSITION)
    fun getRankHistory(context: Context): Flow<List<String>> = getFieldHistory(context, FIELD_RANK)
    fun getGroupHistory(context: Context): Flow<List<String>> = getFieldHistory(context, FIELD_GROUP)
    fun getPejabatKuaNameHistory(context: Context): Flow<List<String>> = getFieldHistory(context, FIELD_PEJABAT_KUA_NAME)
    fun getPejabatKuaNipHistory(context: Context): Flow<List<String>> = getFieldHistory(context, FIELD_PEJABAT_KUA_NIP)
    fun getPejabatKuaJabatanHistory(context: Context): Flow<List<String>> = getFieldHistory(context, FIELD_PEJABAT_KUA_JABATAN)
    fun getLokasiHistory(context: Context): Flow<List<String>> = getFieldHistory(context, FIELD_LOKASI)
    fun getPenyuluhNameHistory(context: Context): Flow<List<String>> = getFieldHistory(context, FIELD_PENYULUH_NAME)
    fun getPenyuluhNipHistory(context: Context): Flow<List<String>> = getFieldHistory(context, FIELD_PENYULUH_NIP)
    fun getAlamatHistory(context: Context): Flow<List<String>> = getFieldHistory(context, FIELD_ALAMAT)
    fun getMateriHistory(context: Context): Flow<List<String>> = getFieldHistory(context, FIELD_MATERI)
    fun getKeteranganHistory(context: Context): Flow<List<String>> = getFieldHistory(context, FIELD_KETERANGAN)
    fun getKelompokBinaanHistory(context: Context): Flow<List<String>> = getFieldHistory(context, FIELD_KELOMPOK_BINAAN)
    fun getNamaKuaHistory(context: Context): Flow<List<String>> = getFieldHistory(context, FIELD_NAMA_KUA)
    fun getNipKuaHistory(context: Context): Flow<List<String>> = getFieldHistory(context, FIELD_NIP_KUA)
    fun getActivityNameHistory(context: Context): Flow<List<String>> = getFieldHistory(context, FIELD_ACTIVITY_NAME)
    fun getWorkDescriptionHistory(context: Context): Flow<List<String>> = getFieldHistory(context, FIELD_WORK_DESCRIPTION)

    /**
     * Mengambil seluruh data riwayat isian form untuk backup
     */
    suspend fun getAllHistoryForBackup(context: Context): Map<String, String> {
        return try {
            val prefs = context.formHistoryDataStore.data.first()
            prefs.asMap().mapKeys { it.key.name }.mapValues { it.value.toString() }
        } catch (_: Exception) {
            emptyMap()
        }
    }

    /**
     * Me-restore seluruh data riwayat isian form dari backup
     */
    suspend fun restoreAllHistoryFromBackup(context: Context, historyMap: Map<*, *>) {
        try {
            context.formHistoryDataStore.edit { prefs ->
                historyMap.forEach { (k, v) ->
                    if (k != null && v != null) {
                        prefs[stringPreferencesKey(k.toString())] = v.toString()
                    }
                }
            }
        } catch (_: Exception) {}
    }
}


package com.penagaya.util

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart

/** Memberi tahu backup otomatis bila data yang tersimpan di SharedPreferences berubah: susunan dan folder RHK, Lampiran, template aktivitas, Koreksi Saya, dan Sudah Disampaikan. */
object PemicuBackup {
    /** Hanya yang ikut dicadangkan. Ringkasan SKP dari e-Kinerja di tempat yang sama tidak dihitung. */
    internal fun isi(c: Context): List<String> = listOf(SkpSusun.cadangkan(c), SkpSusun.cadangkanFolder(c), SkpSusun.cadangkanLampiran(c), PenaKoreksi.cadangkan(c), PenaSampai.cadangkan(c), com.penagaya.data.ActivityWorkTemplatePreferences.cadangkan(c))

    /** Ditunggu sampai [jeda] tanpa perubahan, supaya mengetik panjang tidak menulis backup berkali-kali. */
    @OptIn(FlowPreview::class)
    fun perubahan(c: Context, jeda: Long = 4_000): Flow<Unit> = callbackFlow {
        val simpanan = listOf("skp", "pena_koreksi", "pena_sampai", "activity_work_templates_prefs").map { c.getSharedPreferences(it, Context.MODE_PRIVATE) }
        val pendengar = SharedPreferences.OnSharedPreferenceChangeListener { _, _ -> trySend(Unit) }
        simpanan.forEach { it.registerOnSharedPreferenceChangeListener(pendengar) }
        awaitClose { simpanan.forEach { it.unregisterOnSharedPreferenceChangeListener(pendengar) } }
    }.conflate().debounce(jeda).onStart { emit(Unit) }.map { isi(c) }.distinctUntilChanged().drop(1).map { }.flowOn(Dispatchers.Default)
}

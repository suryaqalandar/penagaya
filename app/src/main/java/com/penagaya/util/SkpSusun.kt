package com.penagaya.util

import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

/** Satu aspek pada RHK yang sedang disusun, sama seperti formulir Tambah Indikator di e-Kinerja. */
data class SkpIndikator(val indikator: String = "", val target: String = "") {
    val kosong get() = indikator.isBlank() && target.isBlank()
    val lengkap get() = indikator.isNotBlank() && target.isNotBlank()
}

/** Satu RHK yang disusun pengguna sebelum diisikan ke e-Kinerja. [tambahan]: Jenis RHK Tambahan, bukan Utama. */
data class SkpRencana(val rhk: String = "", val tambahan: Boolean = false, val indikator: Map<String, SkpIndikator> = emptyMap()) {
    val kosong get() = rhk.isBlank() && indikator.values.all { it.kosong }
    /** Aspek yang indikator atau targetnya belum ada. */
    val kurang get() = SkpSusun.ASPEK.filter { indikator[it]?.lengkap != true }
    fun aspek(a: String) = indikator[a] ?: SkpIndikator()
    /** Dalam bentuk RHK biasa, untuk sebutan pendeknya. */
    fun rhk(no: Int) = SkpRhk("$no", if (tambahan) "Tambahan" else "Utama", rhk, "", false, emptyList(), emptyList())
}

/** RHK tahun berikutnya yang disusun dari kosong. Tersimpan di perangkat; belum menyentuh e-Kinerja. */
object SkpSusun {
    val ASPEK = listOf("Kuantitas", "Kualitas", "Waktu")

    /** Tahun yang disusun: SKP yang masih Draf, atau tahun yang SKP-nya belum ada. Menjelang akhir tahun, yang belum pernah membaca SKP-nya menyiapkan tahun depan. */
    fun tahun(s: SkpSemua, hariIni: LocalDate): Int =
        s.tahun.filter { Skp.disiapkan(s, it)?.tahap == SkpInduk.Tahap.DRAF }.maxOfOrNull { it.awal.year }
            ?: if (s.tahun.isEmpty() && s.ada.isEmpty() && hariIni.monthValue >= 10) hariIni.year + 1 else Skp.tahunBuat(s, hariIni)

    /** Keterangan di baris RHK: targetnya, atau yang masih kosong. */
    fun ket(r: SkpRencana): String = r.kurang.let { l -> when {
        l.isEmpty() -> "Setahun ${r.aspek("Kuantitas").target.trim()}"
        r.indikator.values.all { it.kosong } -> "Indikator belum diisi"
        else -> "${Skp.gabung(l)} belum lengkap"
    } }
    fun ringkas(l: List<SkpRencana>): String = l.count { it.kurang.isNotEmpty() }.let { n -> if (l.isEmpty()) "Belum ada RHK" else if (n == 0) "${l.size} RHK, semua lengkap" else "${l.size} RHK, $n belum lengkap" }

    fun keJson(x: Map<Int, List<SkpRencana>>): String = JSONObject().also { o -> x.filterValues { it.isNotEmpty() }.forEach { (y, l) ->
        o.put("$y", JSONArray(l.map { r -> JSONObject().put("rhk", r.rhk).put("tambahan", r.tambahan).put("aspek", JSONObject().also { a -> r.indikator.filterValues { !it.kosong }.forEach { (n, i) -> a.put(n, JSONObject().put("indikator", i.indikator).put("target", i.target)) } }) }))
    } }.toString()
    fun dariJson(s: String?): Map<Int, List<SkpRencana>> = try {
        JSONObject(s ?: "{}").let { o -> o.keys().asSequence().associate { y -> y.toInt() to o.getJSONArray(y).daftar { r ->
            val a = r.optJSONObject("aspek") ?: JSONObject()
            SkpRencana(r.optString("rhk"), r.optBoolean("tambahan"), a.keys().asSequence().associateWith { n -> a.getJSONObject(n).let { SkpIndikator(it.optString("indikator"), it.optString("target")) } })
        }.filterNot { it.kosong } } }
    } catch (_: Exception) { emptyMap() }
}

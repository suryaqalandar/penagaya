package com.penagaya.util

import android.content.Context
import android.location.Location
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.json.JSONArray
import org.json.JSONObject

/**
 * RT/RW yang pernah diisi/dikoreksi pengguna, disimpan per titik lokasi.
 *
 * Data peta (Google/OSM/BPS) tidak memuat RT/RW untuk sebagian besar wilayah, jadi cara
 * paling andal adalah: isi sekali, lalu dipakai otomatis setiap kali memotret dalam
 * radius [RADIUS_M] dari titik itu. Bila ada beberapa titik dalam radius, yang terdekat dipakai.
 */
object RtRwStore {
    const val RADIUS_M = 100f
    private const val PREFS = "rt_rw_store"
    private const val KEY = "points"
    private const val MAX_POINTS = 1000

    data class Point(val latitude: Double, val longitude: Double, val number: String, val savedAt: Long)

    @Volatile private var cache: MutableList<Point>? = null

    private val _changes = MutableStateFlow(0)
    /** Bertambah setiap ada RT/RW disimpan/dihapus; dipakai untuk memicu cadangan otomatis. */
    val changes: StateFlow<Int> = _changes

    private fun load(context: Context): MutableList<Point> {
        cache?.let { return it }
        val raw = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, null)
        val list = fromJson(raw).toMutableList()
        cache = list
        return list
    }

    internal fun toJson(list: List<Point>): String {
        val arr = JSONArray()
        list.forEach { p -> arr.put(JSONObject().put("lat", p.latitude).put("lng", p.longitude).put("n", p.number).put("t", p.savedAt)) }
        return arr.toString()
    }

    internal fun fromJson(raw: String?): List<Point> {
        val list = mutableListOf<Point>()
        runCatching {
            val arr = JSONArray(raw ?: "[]")
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val n = o.optString("n")
                if (n.isBlank() || !o.has("lat") || !o.has("lng")) continue
                list.add(Point(o.getDouble("lat"), o.getDouble("lng"), n, o.optLong("t")))
            }
        }
        return list
    }

    /**
     * Gabungkan data cadangan ke data yang ada: titik yang berdekatan (≤ 25 m) memakai yang
     * paling baru disimpan; titik lain ditambahkan. Data di HP tidak dihapus.
     */
    internal fun merge(existing: List<Point>, incoming: List<Point>): MutableList<Point> {
        val out = existing.toMutableList()
        for (p in incoming.sortedBy { it.savedAt }) {
            val near = nearestIn(out, p.latitude, p.longitude, 25f)
            when {
                near == null -> out.add(p)
                p.savedAt > near.savedAt -> { out.remove(near); out.add(p) }
            }
        }
        out.sortBy { it.savedAt }
        while (out.size > MAX_POINTS) out.removeAt(0)
        return out
    }

    private fun persist(context: Context, list: List<Point>) {
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, toJson(list)).apply()
        _changes.value = _changes.value + 1
    }

    /** Semua RT/RW tersimpan, untuk berkas cadangan (Backup). */
    @Synchronized
    fun exportJson(context: Context): String = toJson(load(context))

    /** Pulihkan dari berkas cadangan (Restore), digabung dengan data yang sudah ada. Mengembalikan jumlah titik. */
    @Synchronized
    fun importJson(context: Context, raw: String?): Int {
        val incoming = fromJson(raw)
        if (incoming.isEmpty()) return 0
        val merged = merge(load(context), incoming)
        cache = merged
        persist(context, merged)
        return incoming.size
    }

    internal fun nearestIn(points: List<Point>, lat: Double, lng: Double, radius: Float = RADIUS_M): Point? {
        val d = FloatArray(1)
        var best: Point? = null
        var bestDist = Float.MAX_VALUE
        for (p in points) {
            Location.distanceBetween(lat, lng, p.latitude, p.longitude, d)
            if (d[0] <= radius && d[0] < bestDist) { best = p; bestDist = d[0] }
        }
        return best
    }

    /** RT/RW tersimpan terdekat dalam radius, atau null. */
    @Synchronized
    fun find(context: Context, lat: Double, lng: Double): String? {
        if (lat == 0.0 && lng == 0.0) return null
        return nearestIn(load(context), lat, lng)?.number
    }

    /** Simpan untuk titik ini. Titik lama yang sangat dekat (≤ 25 m) diganti. */
    @Synchronized
    fun save(context: Context, lat: Double, lng: Double, number: String) {
        if (number.isBlank()) return
        val list = load(context)
        nearestIn(list, lat, lng, 25f)?.let { list.remove(it) }
        list.add(Point(lat, lng, number, System.currentTimeMillis()))
        while (list.size > MAX_POINTS) list.removeAt(0)
        persist(context, list)
    }

    /** Hapus koreksi terdekat (tombol Reset), sehingga kembali ke RT/RW otomatis. */
    @Synchronized
    fun remove(context: Context, lat: Double, lng: Double) {
        val list = load(context)
        nearestIn(list, lat, lng)?.let { list.remove(it); persist(context, list) }
    }
}

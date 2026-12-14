package com.penagaya.util

import android.content.Context
import androidx.compose.runtime.mutableIntStateOf
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.time.LocalDate
import java.time.YearMonth

/**
 * Hari Libur Nasional & Cuti Bersama sesuai SKB 3 Menteri (Menag, Menaker, MenPANRB).
 *
 * Data di docs/libur-skb.json (repo GitHub), salinannya di assets/libur_skb.json.
 * Diperbarui dari GitHub paling sering sekali sehari, sehingga SKB tahun baru
 * atau revisi SKB cukup ditambahkan ke file JSON tanpa build ulang aplikasi.
 */
object HolidayUtils {

    enum class Type(val label: String) { LIBUR_NASIONAL("Libur Nasional"), CUTI_BERSAMA("Cuti Bersama") }

    data class Holiday(val date: LocalDate, val type: Type, val name: String)

    private const val REMOTE_URL =
        "https://raw.githubusercontent.com/suryaqalandar/penagaya/main/docs/libur-skb.json"
    private const val ASSET_NAME = "libur_skb.json"
    private const val PREFS = "libur_skb_prefs"
    private const val KEY_JSON = "json"
    private const val KEY_LAST_FETCH = "last_fetch_ms"
    private const val FETCH_INTERVAL_MS = 24L * 60 * 60 * 1000

    @Volatile private var byDate: Map<LocalDate, Holiday> = emptyMap()

    /** Bertambah setiap data berganti; baca di Compose agar tampilan ikut diperbarui. */
    val dataVersion = mutableIntStateOf(0)

    fun init(context: Context) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val cached = prefs.getString(KEY_JSON, null)?.let { parse(it) }?.takeIf { it.isNotEmpty() }
        val loaded = cached ?: runCatching {
            context.assets.open(ASSET_NAME).bufferedReader().use { parse(it.readText()) }
        }.getOrDefault(emptyMap())
        apply(loaded)
    }

    /** Panggil dari background thread. */
    fun refreshFromNetwork(context: Context, force: Boolean = false) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val now = System.currentTimeMillis()
        if (!force && now - prefs.getLong(KEY_LAST_FETCH, 0L) < FETCH_INTERVAL_MS) return
        try {
            val conn = (URL(REMOTE_URL).openConnection() as HttpURLConnection).apply {
                connectTimeout = 8000
                readTimeout = 8000
                setRequestProperty("User-Agent", "Penagaya-Android")
            }
            val text = try {
                if (conn.responseCode !in 200..299) return
                conn.inputStream.bufferedReader().use { it.readText() }
            } finally {
                conn.disconnect()
            }
            val parsed = parse(text)
            if (parsed.isNotEmpty()) {
                prefs.edit().putString(KEY_JSON, text).putLong(KEY_LAST_FETCH, now).apply()
                apply(parsed)
            } else {
                prefs.edit().putLong(KEY_LAST_FETCH, now).apply()
            }
        } catch (e: Exception) {
            Logger.warning("Gagal memperbarui data libur SKB: ${e.message}", "HolidayUtils")
        }
    }

    private fun parse(json: String): Map<LocalDate, Holiday> = try {
        val arr = JSONObject(json).getJSONArray("hari")
        (0 until arr.length()).mapNotNull { i ->
            val o = arr.getJSONObject(i)
            val date = runCatching { LocalDate.parse(o.optString("tanggal")) }.getOrNull()
            val type = when (o.optString("jenis").lowercase()) {
                "libur" -> Type.LIBUR_NASIONAL
                "cuti" -> Type.CUTI_BERSAMA
                else -> null
            }
            val name = o.optString("nama")
            if (date != null && type != null && name.isNotBlank()) Holiday(date, type, name) else null
        }.associateBy { it.date }
    } catch (_: Exception) {
        emptyMap()
    }

    private fun apply(data: Map<LocalDate, Holiday>) {
        if (data != byDate) {
            byDate = data
            dataVersion.intValue++
        }
    }

    fun calendarYears(): Set<Int> = byDate.keys.mapTo(mutableSetOf()) { it.year }

    fun holidayFor(date: LocalDate): Holiday? = byDate[date]

    fun holidaysIn(month: YearMonth): List<Holiday> =
        byDate.values.filter { YearMonth.from(it.date) == month }.sortedBy { it.date }
}

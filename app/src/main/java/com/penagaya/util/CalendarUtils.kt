package com.penagaya.util

import android.content.Context
import androidx.compose.runtime.mutableIntStateOf
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.time.LocalDate
import java.time.ZoneId
import java.time.chrono.HijrahDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoField
import java.time.temporal.ChronoUnit
import java.util.Locale

/**
 * Kalender Masehi, Hijriah, dan Pasaran Jawa.
 *
 * Tanggal Hijriah mengikuti pengumuman awal bulan Lembaga Falakiyah PBNU (NU Online).
 * Data awal bulan disimpan di docs/kalender-nu.json (repo GitHub) dan salinannya ikut di
 * assets/kalender_nu.json. Aplikasi mengambil versi terbaru dari GitHub paling sering
 * sekali sehari, sehingga cukup file JSON itu yang diperbarui setiap ada pengumuman baru.
 *
 * - Tanggal yang tercakup data NU  : dihitung langsung dari tanggal 1 bulan tersebut.
 * - Setelah bulan NU terakhir      : perkiraan Ummul Qura yang diselaraskan dengan bulan NU terakhir.
 * - Sebelum data NU                : Ummul Qura + koreksi offset dari pengaturan pengguna.
 */
object CalendarUtils {

    private val idLocale: Locale = Locale("id", "ID")
    @Volatile private var hijriOffsetDays: Long = 0

    private const val REMOTE_URL =
        "https://raw.githubusercontent.com/suryaqalandar/penagaya/main/docs/kalender-nu.json"
    private const val ASSET_NAME = "kalender_nu.json"
    private const val PREFS = "kalender_nu_prefs"
    private const val KEY_JSON = "json"
    private const val KEY_LAST_FETCH = "last_fetch_ms"
    private const val FETCH_INTERVAL_MS = 24L * 60 * 60 * 1000

    val hijriMonthNames = arrayOf(
        "Muharram", "Safar", "Rabiul Awal", "Rabiul Akhir", "Jumadal Ula", "Jumadal Akhirah",
        "Rajab", "Sya'ban", "Ramadhan", "Syawal", "Dzulqa'dah", "Dzulhijjah"
    )

    data class HijriDate(val year: Int, val month: Int, val day: Int) {
        val monthName: String get() = hijriMonthNames[(month - 1).coerceIn(0, 11)]
    }

    private data class MonthStart(val year: Int, val month: Int, val start: LocalDate)

    @Volatile private var nuMonths: List<MonthStart> = emptyList()

    /** Bertambah setiap data NU berganti; baca di Compose agar tampilan ikut diperbarui. */
    val dataVersion = mutableIntStateOf(0)

    fun todayLocalDate(): LocalDate = LocalDate.now(ZoneId.systemDefault())

    fun formatIndonesianDate(date: LocalDate): String {
        val formatter = DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", idLocale)
        return date.format(formatter)
    }

    fun setHijriOffsetDays(offsetDays: Long) { hijriOffsetDays = offsetDays }
    fun getHijriOffsetDays(): Long = hijriOffsetDays

    // ===================== Data NU =====================

    /** Muat data dari cache (hasil unduhan terakhir) atau bawaan APK. Cepat, aman dipanggil di onCreate. */
    fun init(context: Context) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val cached = prefs.getString(KEY_JSON, null)
        val loaded = cached?.let { parse(it) }?.takeIf { it.isNotEmpty() }
            ?: runCatching {
                context.assets.open(ASSET_NAME).bufferedReader().use { parse(it.readText()) }
            }.getOrDefault(emptyList())
        apply(loaded)
    }

    /** Ambil data terbaru dari GitHub (maks. sekali sehari). Panggil dari background thread. */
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
            // Hanya pakai data unduhan bila tidak lebih sedikit dari yang sudah ada
            if (parsed.isNotEmpty() && parsed.size >= nuMonths.size) {
                prefs.edit().putString(KEY_JSON, text).putLong(KEY_LAST_FETCH, now).apply()
                apply(parsed)
            } else {
                prefs.edit().putLong(KEY_LAST_FETCH, now).apply()
            }
        } catch (e: Exception) {
            Logger.warning("Gagal memperbarui kalender NU: ${e.message}", "CalendarUtils")
        }
    }

    private fun parse(json: String): List<MonthStart> = try {
        val arr = JSONObject(json).getJSONArray("bulan")
        (0 until arr.length()).mapNotNull { i ->
            val o = arr.getJSONObject(i)
            val y = o.optInt("tahun")
            val m = o.optInt("bulan")
            val start = runCatching { LocalDate.parse(o.optString("awal")) }.getOrNull()
            if (y > 0 && m in 1..12 && start != null) MonthStart(y, m, start) else null
        }.sortedBy { it.start }
    } catch (_: Exception) {
        emptyList()
    }

    private fun apply(months: List<MonthStart>) {
        if (months != nuMonths) {
            nuMonths = months
            dataVersion.intValue++
        }
    }

    // ===================== Konversi =====================

    fun hijriFor(date: LocalDate): HijriDate {
        val months = nuMonths
        if (months.isNotEmpty() && !date.isBefore(months.first().start)) {
            val idx = months.indexOfLast { !it.start.isAfter(date) }
            val ms = months[idx]
            val dayIndex = ChronoUnit.DAYS.between(ms.start, date).toInt() // 0-based
            val isLast = idx == months.lastIndex
            if (!isLast || dayIndex < 29) {
                return HijriDate(ms.year, ms.month, dayIndex + 1)
            }
            // Melewati bulan NU terakhir: Ummul Qura diselaraskan dengan awal bulan NU terakhir
            val shift = alignmentShift(ms)
            return fromUmmalQura(date.minusDays(shift))
        }
        // Sebelum data NU: Ummul Qura + koreksi pengguna
        return fromUmmalQura(date, hijriOffsetDays)
    }

    /** Selisih hari antara awal bulan versi NU dan versi Ummul Qura untuk bulan yang sama. */
    private fun alignmentShift(ms: MonthStart): Long = try {
        val uqStart = LocalDate.from(HijrahDate.of(ms.year, ms.month, 1))
        ChronoUnit.DAYS.between(uqStart, ms.start)
    } catch (_: Exception) {
        0L
    }

    private fun fromUmmalQura(date: LocalDate, plusDays: Long = 0): HijriDate = try {
        val h = HijrahDate.from(date).plus(plusDays, ChronoUnit.DAYS)
        HijriDate(h.get(ChronoField.YEAR), h.get(ChronoField.MONTH_OF_YEAR), h.get(ChronoField.DAY_OF_MONTH))
    } catch (_: Exception) {
        HijriDate(0, 1, 1)
    }

    fun formatHijriDate(date: LocalDate): String {
        val h = hijriFor(date)
        return "${h.day} ${h.monthName} ${h.year}"
    }

    fun hijriDayOfMonth(date: LocalDate): Int = hijriFor(date).day

    // ===================== Pasaran Jawa =====================

    private val pasaranNames = arrayOf("Legi", "Pahing", "Pon", "Wage", "Kliwon")

    // Hitung pasaran berdasarkan Julian Day Number (JDN)
    // JDN = d + (153*m + 2)/5 + 365*y + y/4 - y/100 + y/400 - 32045
    // dengan: a = (14 - month)/12; y = year + 4800 - a; m = month + 12*a - 3
    // Index pasaran = JDN mod 5 dengan urutan: Legi, Pahing, Pon, Wage, Kliwon
    fun javanesePasaran(date: LocalDate): String {
        val year = date.year
        val month = date.monthValue
        val day = date.dayOfMonth

        val a = (14 - month) / 12
        val y = year + 4800 - a
        val m = month + 12 * a - 3

        val jdn = day + (153 * m + 2) / 5 + 365 * y + y / 4 - y / 100 + y / 400 - 32045
        val index = Math.floorMod(jdn, 5)
        return pasaranNames[index]
    }
}

package com.penagaya.util

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/**
 * Pemakaian Pena AI per penyedia, dihitung sendiri oleh aplikasi (penyedia tidak memberi tahu sisa kuota
 * lewat API key). Gemini memakai hari kuota Google (tengah malam waktu Pasifik, ±15.00 WIB);
 * Claude, SandBase, dan ChatGPT memakai hari kalender setempat.
 */
object PenaAiUsage {
    private const val PREFS = "pena_ai_usage"
    private val PACIFIC: ZoneId = ZoneId.of("America/Los_Angeles")

    enum class State { OK, PER_MINUTE, DAILY, EMPTY }

    data class Snapshot(
        val requests: Int,
        val tokens: Long,
        val state: State,
        /** Waktu pulih (epoch ms) untuk PER_MINUTE / DAILY; 0 bila tidak diketahui. */
        val until: Long
    )

    private val _changes = MutableStateFlow(0)
    val changes: StateFlow<Int> = _changes

    private fun zoneOf(p: PenaAi.Provider): ZoneId = if (p == PenaAi.Provider.GEMINI) PACIFIC else ZoneId.systemDefault()

    internal fun dayKey(p: PenaAi.Provider, now: Long): String =
        Instant.ofEpochMilli(now).atZone(zoneOf(p)).toLocalDate().toString()

    /** Awal hari kuota berikutnya (epoch ms). */
    internal fun nextReset(p: PenaAi.Provider, now: Long): Long {
        val z = zoneOf(p)
        val d: LocalDate = Instant.ofEpochMilli(now).atZone(z).toLocalDate().plusDays(1)
        return d.atStartOfDay(z).toInstant().toEpochMilli()
    }

    private fun prefs(c: Context) = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    /** Sidik kunci (bukan kuncinya) agar pemakaian tiap kunci dicatat terpisah. */
    internal fun fingerprint(key: String): String =
        java.security.MessageDigest.getInstance("SHA-256").digest(key.trim().toByteArray())
            .take(6).joinToString("") { "%02x".format(it) }

    private fun slot(p: PenaAi.Provider, key: String?) = if (key.isNullOrBlank()) p.name else "${p.name}_${fingerprint(key)}"

    /** Kunci sedang tidak bisa dipakai (kuota harian/saldo habis, atau batas per menit penuh). */
    fun isBlocked(context: Context, p: PenaAi.Provider, key: String, now: Long = System.currentTimeMillis()): Boolean =
        get(context, p, now, key).let { s ->
            // Saldo habis dicoba lagi tiap 30 menit, siapa tahu sudah diisi ulang
            if (s.state == State.EMPTY) s.until > now else s.state != State.OK
        }

    // Model yang servernya penuh atau macet diistirahatkan sebentar (hanya di memori)
    private val cooling = java.util.concurrent.ConcurrentHashMap<String, Long>()
    fun cool(model: String, now: Long = System.currentTimeMillis(), minutes: Int = 4) { cooling.merge(model, now + minutes * 60_000L) { a, b -> maxOf(a, b) } }

    /**
     * Server model penuh (5xx): istirahat 4, lalu 10, lalu 15 menit bila sesudah istirahat masih penuh. Penolakan yang datang
     * bersamaan dihitung satu kali. Model yang sudah menjawab lagi kembali ke 4 menit ([recovered]).
     */
    private val busySteps = java.util.concurrent.ConcurrentHashMap<String, Int>()
    @Synchronized
    fun coolBusy(model: String, now: Long = System.currentTimeMillis()) {
        if (isCooling(model, now)) return
        val step = busySteps.merge(model, 1, Int::plus) ?: 1
        cool(model, now, when (step) { 1 -> 4; 2 -> 10; else -> 15 })
    }
    fun recovered(model: String) { busySteps.remove(model) }
    fun isCooling(model: String, now: Long = System.currentTimeMillis()): Boolean = (cooling[model] ?: 0L) > now
    private val sandBaseLimits = java.util.concurrent.ConcurrentHashMap<Pair<String, String>, Long>()
    fun rateLimitSandBase(key: String, model: String, now: Long = System.currentTimeMillis()) {
        sandBaseLimits[fingerprint(key) to model] = now + 60_000L
    }
    fun isSandBaseRateLimited(key: String, model: String, now: Long = System.currentTimeMillis()): Boolean =
        (sandBaseLimits[fingerprint(key) to model] ?: 0L) > now

    internal fun warmUp() {
        cooling.clear()
        busySteps.clear()
        sandBaseLimits.clear()
    }

    // Kuota Gemini dihitung per model: Flash bisa habis sementara Flash-Lite di kunci yang sama masih bisa dipakai
    private fun modelSlot(key: String, model: String) = "m_${fingerprint(key)}_$model"

    fun isModelBlocked(context: Context, key: String, model: String, now: Long = System.currentTimeMillis()): Boolean =
        prefs(context).getLong(modelSlot(key, model), 0) > now

    fun blockModel(context: Context, key: String, model: String, state: State, now: Long = System.currentTimeMillis()) {
        val until = if (state == State.PER_MINUTE) now + 60_000L else nextReset(PenaAi.Provider.GEMINI, now)
        prefs(context).edit().putLong(modelSlot(key, model), until).apply()
        _changes.value++
    }

    /** Catat satu jawaban yang berhasil; sekaligus menghapus status "habis/penuh". */
    @Synchronized
    fun record(context: Context, p: PenaAi.Provider, tokens: Long, now: Long = System.currentTimeMillis(), key: String? = null) {
        val sp = prefs(context)
        val n = slot(p, key)
        val day = dayKey(p, now)
        val sameDay = sp.getString("${n}_day", null) == day
        sp.edit()
            .putString("${n}_day", day)
            .putInt("${n}_req", (if (sameDay) sp.getInt("${n}_req", 0) else 0) + 1)
            .putLong("${n}_tok", (if (sameDay) sp.getLong("${n}_tok", 0) else 0) + tokens.coerceAtLeast(0))
            .remove("${n}_state").remove("${n}_until")
            .apply()
        _changes.value++
    }

    /** Catat penolakan karena kuota/batas. */
    fun block(context: Context, p: PenaAi.Provider, state: State, now: Long = System.currentTimeMillis(), key: String? = null) {
        val n = slot(p, key)
        val until = when (state) {
            State.PER_MINUTE -> now + 60_000L
            State.DAILY -> nextReset(p, now)
            State.EMPTY -> now + 30 * 60_000L
            else -> 0L
        }
        prefs(context).edit().putString("${n}_state", state.name).putLong("${n}_until", until).apply()
        _changes.value++
    }

    fun get(context: Context, p: PenaAi.Provider, now: Long = System.currentTimeMillis(), key: String? = null): Snapshot {
        val sp = prefs(context)
        val n = slot(p, key)
        val sameDay = sp.getString("${n}_day", null) == dayKey(p, now)
        var state = runCatching { State.valueOf(sp.getString("${n}_state", null) ?: "OK") }.getOrDefault(State.OK)
        val until = sp.getLong("${n}_until", 0)
        if ((state == State.PER_MINUTE || state == State.DAILY) && until in 1..now) state = State.OK
        return Snapshot(
            requests = if (sameDay) sp.getInt("${n}_req", 0) else 0,
            tokens = if (sameDay) sp.getLong("${n}_tok", 0) else 0,
            state = state,
            until = if (state == State.OK) 0 else until
        )
    }

    /** "850", "48,3 rb", "1,2 jt". */
    fun formatTokens(t: Long): String = when {
        t < 1_000 -> "$t"
        t < 1_000_000 -> String.format(java.util.Locale("in", "ID"), "%.1f rb", t / 1_000.0).replace(",0 ", " ")
        else -> String.format(java.util.Locale("in", "ID"), "%.1f jt", t / 1_000_000.0).replace(",0 ", " ")
    }

    /** Jam setempat, mis. "15.00". */
    fun clock(ms: Long): String =
        Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("HH.mm"))

    fun usageUrl(p: PenaAi.Provider): String = when (p) {
        PenaAi.Provider.GEMINI -> "https://aistudio.google.com/usage"
        PenaAi.Provider.CLAUDE -> "https://console.anthropic.com/settings/billing"
        PenaAi.Provider.OPENAI -> "https://platform.openai.com/usage"
        PenaAi.Provider.SANDBASE -> "https://www.sandbase.ai/console/usage"
        // Sisa kuota Mnemonic Router dilihat lewat bot Telegram-nya (menu Key Saya)
        PenaAi.Provider.MNEMONIC -> ""
    }
}

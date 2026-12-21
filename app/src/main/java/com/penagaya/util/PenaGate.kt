package com.penagaya.util

import android.content.Context
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import java.security.MessageDigest
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

/**
 * Gerbang Pena AI: fitur hanya terbuka di HP yang sudah diizinkan Pengembang Penagaya.
 *
 * Kata sandi pembuka tidak disimpan di kode sumber; yang disimpan hanya hasil PBKDF2-HMAC-SHA256
 * (dengan garam) untuk dicocokkan. Status "terbuka" disimpan per HP dan tidak ikut cadangan.
 */
object PenaGate {
    private const val PREFS = "pena_gate"
    private const val KEY_UNLOCKED = "terbuka"
    private const val KEY_FAILS = "gagal"
    private const val KEY_LOCK_UNTIL = "jeda_sampai"

    private const val ITERATIONS = 120_000
    private val SALT = hex("185c1eeda56a0a23f4eabfbae44a1e34")
    private val EXPECTED = hex("4328b41843dd08e22edddc3e4c60e3bf871170d31242ed6530cf73e9600657ce")

    /** Sesudah 5 kali salah, percobaan dijeda 30 detik (bertambah tiap 5 kali salah berikutnya). */
    private const val FAILS_PER_PAUSE = 5
    private const val PAUSE_MS = 30_000L

    private var state: MutableState<Boolean>? = null

    /** Status terbuka/terkunci sebagai state Compose (dibagi oleh Pena AI dan editor Catatan). */
    fun unlocked(context: Context): MutableState<Boolean> =
        state ?: mutableStateOf(prefs(context).getBoolean(KEY_UNLOCKED, false)).also { state = it }

    /** Sisa jeda (ms) sebelum boleh mencoba lagi; 0 bila boleh. */
    fun pauseLeftMs(context: Context): Long =
        (prefs(context).getLong(KEY_LOCK_UNTIL, 0L) - System.currentTimeMillis()).coerceAtLeast(0L)

    sealed interface Result {
        data object Opened : Result
        data object Wrong : Result
        data class Paused(val seconds: Long) : Result
    }

    /** Cocokkan kata sandi. Kata sandi tidak pernah dicatat atau disimpan. */
    fun tryUnlock(context: Context, password: CharArray): Result {
        val left = pauseLeftMs(context)
        if (left > 0) return Result.Paused((left + 999) / 1000)
        if (password.isEmpty()) return Result.Wrong
        val bytes = String(password).toByteArray(Charsets.UTF_8)
        val ok = try {
            MessageDigest.isEqual(pbkdf2Sha256(bytes, SALT, ITERATIONS, EXPECTED.size), EXPECTED)
        } finally {
            bytes.fill(0)
        }
        val p = prefs(context)
        return if (ok) {
            p.edit().putBoolean(KEY_UNLOCKED, true).putInt(KEY_FAILS, 0).remove(KEY_LOCK_UNTIL).apply()
            unlocked(context).value = true
            Result.Opened
        } else {
            val fails = p.getInt(KEY_FAILS, 0) + 1
            val e = p.edit().putInt(KEY_FAILS, fails)
            if (fails % FAILS_PER_PAUSE == 0) {
                val pause = PAUSE_MS * (fails / FAILS_PER_PAUSE)
                e.putLong(KEY_LOCK_UNTIL, System.currentTimeMillis() + pause)
                e.apply()
                Result.Paused(pause / 1000)
            } else {
                e.apply()
                Result.Wrong
            }
        }
    }

    /** Mengunci atau membuka gerbang secara langsung (dipakai tes dan pengaturan pengembang). */
    fun setUnlocked(context: Context, open: Boolean) {
        prefs(context).edit().putBoolean(KEY_UNLOCKED, open).putInt(KEY_FAILS, 0).remove(KEY_LOCK_UNTIL).apply()
        unlocked(context).value = open
    }

    /** Diisi saat gerbang baru dibuka, agar layar Pena AI langsung membuka halaman Kunci API. */
    var openKeySetup: Boolean = false

    /** PBKDF2 dengan HMAC-SHA256 (RFC 8018), ditulis langsung agar penanganan huruf jelas (UTF-8). Kata sandi tidak boleh kosong. */
    internal fun pbkdf2Sha256(password: ByteArray, salt: ByteArray, iterations: Int, length: Int): ByteArray {
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(SecretKeySpec(password, "HmacSHA256"))
        val out = ByteArray(length)
        var block = 1
        var pos = 0
        while (pos < length) {
            mac.update(salt)
            mac.update(byteArrayOf((block ushr 24).toByte(), (block ushr 16).toByte(), (block ushr 8).toByte(), block.toByte()))
            var u = mac.doFinal()
            val t = u.copyOf()
            repeat(iterations - 1) {
                u = mac.doFinal(u)
                for (i in t.indices) t[i] = (t[i].toInt() xor u[i].toInt()).toByte()
            }
            val n = minOf(t.size, length - pos)
            System.arraycopy(t, 0, out, pos, n)
            pos += n
            block++
        }
        return out
    }

    private fun prefs(context: Context) = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private fun hex(s: String) = ByteArray(s.length / 2) { s.substring(it * 2, it * 2 + 2).toInt(16).toByte() }
}

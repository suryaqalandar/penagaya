package com.penagaya.util

import android.content.Context
import android.os.Build
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

/**
 * Memeriksa rilis terbaru Penagaya di GitHub Releases.
 *
 * Rilis dianggap lebih baru bila:
 * 1. nomor versi pada tag lebih tinggi (v2.1 > 2.0), atau
 * 2. versi sama tetapi nomor build (versionCode, dari teks "(build N)" di catatan rilis) lebih tinggi, atau
 * 3. versi & build sama tetapi APK di rilis diunggah setelah aplikasi ini terakhir dipasang/diperbarui
 *    (rilis ulang dengan nomor versi yang sama).
 */
object UpdateChecker {
    private const val REPO = "suryaqalandar/penagaya"
    private const val API_LATEST = "https://api.github.com/repos/$REPO/releases/latest"
    private const val CHANGELOG_URL = "https://raw.githubusercontent.com/$REPO/main/CHANGELOG.md"
    private const val PREFS = "update_checker_prefs"
    private const val KEY_LAST_CHECK = "last_check_ms"
    private const val KEY_SKIPPED = "skipped_release_key"
    // Cek otomatis setiap aplikasi dibuka/kembali ke layar, paling sering tiap 30 menit
    private const val AUTO_CHECK_INTERVAL_MS = 30L * 60 * 1000
    private const val REBUILD_MARGIN_MS = 30L * 60 * 1000

    data class UpdateInfo(
        val tag: String,
        val title: String,
        val notes: String,
        val pageUrl: String,
        val apkUrl: String,
        val apkName: String,
        val apkSizeBytes: Long,
        val publishedLabel: String,
        val releaseKey: String,
        /** Sidik jari berkas dari GitHub; kosong bila tidak dicantumkan. */
        val apkSha256: String = ""
    )

    sealed class Result {
        data class Available(val info: UpdateInfo) : Result()
        data class UpToDate(val latestTag: String) : Result()
        object Skipped : Result()
        data class Failed(val message: String) : Result()
    }

    /**
     * @param manual true bila pengguna menekan "Cek Pembaruan": abaikan jeda 12 jam & versi yang dilewati.
     */
    suspend fun check(context: Context, manual: Boolean): Result = withContext(Dispatchers.IO) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val now = System.currentTimeMillis()
        if (!manual && now - prefs.getLong(KEY_LAST_CHECK, 0L) < AUTO_CHECK_INTERVAL_MS) {
            return@withContext Result.Skipped
        }

        try {
            val release = JSONObject(httpGet(API_LATEST))
            prefs.edit().putLong(KEY_LAST_CHECK, now).apply()

            val tag = release.optString("tag_name")
            val body = release.optString("body")
            val asset = pickAsset(release) ?: return@withContext Result.Failed("APK tidak ditemukan di rilis $tag")
            val assetUpdatedMs = parseIsoTime(asset.optString("updated_at"))
            val releaseKey = "$tag@${asset.optString("updated_at")}"

            val newer = isNewer(context, tag, body, assetUpdatedMs)
            // Build debug dan APK uji: "Cek Pembaruan" selalu menampilkan dialog agar unduhannya bisa dicoba
            val debugPreview = !newer && manual && (isDebugBuild(context) || com.penagaya.BuildConfig.UJI)
            if (!newer && !debugPreview) {
                UnduhPembaruan.bersihkan(context)
                return@withContext Result.UpToDate(tag)
            }
            if (!manual && prefs.getString(KEY_SKIPPED, null) == releaseKey) {
                return@withContext Result.Skipped
            }

            val notes = fetchChangelogSection() ?: cleanMarkdown(body)
            Result.Available(
                UpdateInfo(
                    tag = tag,
                    title = release.optString("name").ifBlank { "Penagaya $tag" } +
                        if (debugPreview) " (percobaan)" else "",
                    notes = notes,
                    pageUrl = release.optString("html_url"),
                    apkUrl = asset.optString("browser_download_url"),
                    apkName = asset.optString("name"),
                    apkSizeBytes = asset.optLong("size"),
                    publishedLabel = formatDate(assetUpdatedMs),
                    releaseKey = releaseKey,
                    apkSha256 = asset.optString("digest").substringAfter("sha256:", "")
                )
            )
        } catch (e: Exception) {
            Logger.warning("Gagal memeriksa pembaruan: ${e.message}", "UpdateChecker")
            Result.Failed("Tidak dapat terhubung ke server pembaruan. Periksa koneksi internet.")
        }
    }

    fun skip(context: Context, info: UpdateInfo) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(KEY_SKIPPED, info.releaseKey).apply()
    }

    private fun isDebugBuild(context: Context): Boolean =
        (context.applicationInfo.flags and android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE) != 0

    private fun isNewer(context: Context, tag: String, body: String, assetUpdatedMs: Long): Boolean {
        val pkg = context.packageManager.getPackageInfo(context.packageName, 0)
        val localVersion = (pkg.versionName ?: "0").substringBefore("-") // "2.0-debug" -> "2.0"
        val localCode = if (Build.VERSION.SDK_INT >= 28) pkg.longVersionCode else @Suppress("DEPRECATION") pkg.versionCode.toLong()

        val versionCompare = compareVersions(tag.removePrefix("v").removePrefix("V"), localVersion)
        if (versionCompare != 0) return versionCompare > 0

        val remoteBuild = Regex("""\(build\s+(\d+)\)""").find(body)?.groupValues?.get(1)?.toLongOrNull()
        if (remoteBuild != null && remoteBuild != localCode) return remoteBuild > localCode

        return assetUpdatedMs > 0 && assetUpdatedMs > pkg.lastUpdateTime + REBUILD_MARGIN_MS
    }

    private fun compareVersions(a: String, b: String): Int {
        val pa = a.split('.').map { it.filter(Char::isDigit).toIntOrNull() ?: 0 }
        val pb = b.split('.').map { it.filter(Char::isDigit).toIntOrNull() ?: 0 }
        for (i in 0 until maxOf(pa.size, pb.size)) {
            val diff = pa.getOrElse(i) { 0 } - pb.getOrElse(i) { 0 }
            if (diff != 0) return diff
        }
        return 0
    }

    /** Selalu pilih APK universal (bisa dipasang di semua HP); APK sesuai arsitektur HP hanya cadangan. */
    private fun pickAsset(release: JSONObject): JSONObject? {
        val assets = release.optJSONArray("assets") ?: return null
        val apks = (0 until assets.length()).map { assets.getJSONObject(it) }
            .filter { it.optString("name").endsWith(".apk", ignoreCase = true) }
        val abi = Build.SUPPORTED_ABIS.firstOrNull().orEmpty()
        return apks.firstOrNull { it.optString("name").contains("universal", ignoreCase = true) }
            ?: apks.firstOrNull { abi.isNotEmpty() && it.optString("name").contains(abi) }
            ?: apks.firstOrNull()
    }

    /** Ambil bagian teratas CHANGELOG.md (pembaruan terbaru) sebagai catatan pembaruan. */
    private fun fetchChangelogSection(): String? = try {
        val text = httpGet(CHANGELOG_URL)
        val start = text.indexOf("\n## ")
        if (start < 0) null else {
            val rest = text.substring(start + 1)
            val end = listOf(rest.indexOf("\n---"), rest.indexOf("\n## ", 4)).filter { it > 0 }.minOrNull() ?: rest.length
            cleanMarkdown(rest.substring(0, end)).takeIf { it.isNotBlank() }
        }
    } catch (_: Exception) {
        null
    }

    private fun cleanMarkdown(md: String): String = md.lines().joinToString("\n") { line ->
        line.replace(Regex("""\[([^\]]+)]\([^)]+\)"""), "$1")
            .replace("**", "")
            .replace("`", "")
            .replace(Regex("""^#{1,6}\s*"""), "")
            .replace(Regex("""^\s*[*-]\s+"""), "• ")
    }.replace(Regex("\n{3,}"), "\n\n").trim()

    private fun httpGet(url: String): String {
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 8000
            readTimeout = 8000
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("User-Agent", "Penagaya-Android")
        }
        try {
            if (conn.responseCode !in 200..299) throw IllegalStateException("HTTP ${conn.responseCode}")
            return conn.inputStream.bufferedReader().use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }

    private fun parseIsoTime(value: String): Long = try {
        SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }.parse(value)?.time ?: 0L
    } catch (_: Exception) {
        0L
    }

    private fun formatDate(ms: Long): String = if (ms <= 0) "" else
        SimpleDateFormat("d MMMM yyyy, HH:mm", Locale.forLanguageTag("id-ID")).format(ms)
}

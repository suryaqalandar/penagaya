package com.penagaya.util

import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.print.PrintAttributes
import android.print.PrintManager
import android.provider.MediaStore
import android.util.Base64
import android.util.Log
import android.webkit.CookieManager
import android.webkit.JavascriptInterface
import android.webkit.MimeTypeMap
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.widget.Toast
import androidx.core.app.NotificationCompat
import com.penagaya.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLDecoder
import java.security.SecureRandom
import java.security.cert.X509Certificate
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.net.ssl.HttpsURLConnection
import javax.net.ssl.SSLContext
import javax.net.ssl.TrustManager
import javax.net.ssl.X509TrustManager

/**
 * Helper terpadu dan tangguh untuk pengunduhan (download) dan pengunggahan (upload) berkas
 * pada semua portal web dalam aplikasi (SSO Kemenag, ASN Digital, Pusaka v3, e-PA SIMPENAIS, Pi7).
 *
 * Mendukung:
 * 1. Unduhan HTTP/HTTPS dengan injeksi Cookie sesi, SSL bypass, pengalihan (redirect), dan Referer otomatis.
 * 2. Unduhan Blob URL (blob:https://...) via JavaScript bridge ekstraksi FileReader Base64.
 * 3. Unduhan Data URL (data:application/...).
 * 4. Deteksi otomatis format berkas melalui Magic Bytes (Excel .xlsx, .xls, PDF .pdf, Word .docx, .doc, CSV, ZIP, Gambar).
 * 5. Parsing akurat nama berkas dari header Content-Disposition (RFC 5987 / UTF-8 dan quoted).
 * 6. Penyimpanan fleksibel melalui Storage Access Framework (SAF) dan fallback otomatis ke folder Downloads publik.
 * 7. Pembuatan Intent File Chooser tangguh untuk pengunggahan (upload) dokumen, foto, dan berkas lainnya.
 */
object WebDownloadHelper {

    private const val TAG = "WebDownloadHelper"
    private const val NOTIFICATION_CHANNEL_ID = "portal_web_download_channel"
    private const val NOTIFICATION_CHANNEL_NAME = "Unduhan Berkas Web"

    data class PreparedDownload(
        val tempFile: File,
        val fileName: String,
        val mimeType: String
    )

    data class DetectedFileType(
        val extension: String,
        val mimeType: String
    )

    // Callbacks untuk penanganan Blob asinkron
    private var pendingBlobCallback: ((PreparedDownload) -> Unit)? = null
    private var pendingBlobErrorCallback: ((String) -> Unit)? = null
    private var pendingBlobDefaultPrefix: String = "Berkas"

    /**
     * Memastikan notification channel untuk unduhan web telah dibuat
     */
    fun createDownloadNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                NOTIFICATION_CHANNEL_ID,
                NOTIFICATION_CHANNEL_NAME,
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Notifikasi berkas yang diunduh dari portal web"
                enableLights(true)
                setShowBadge(true)
            }
            val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.createNotificationChannel(channel)
        }
    }

    /**
     * Memeriksa apakah suatu URL mengarah ke berkas fisik yang harus diunduh
     * (HANYA mendeteksi berkas berekstensi nyata atau parameter unduhan eksplisit,
     * JANGAN PERNAH mendeteksi kata umum seperti 'rekap', 'laporan', 'unduh' agar halaman web tidak tertahan)
     */
    fun isDownloadableUrl(url: String): Boolean {
        val lower = url.lowercase(Locale.getDefault())
        if (lower.startsWith("blob:") || lower.startsWith("data:")) return true

        val cleanPath = try {
            val u = URL(url)
            u.path.lowercase(Locale.getDefault())
        } catch (_: Exception) {
            lower.split("?")[0].split("#")[0]
        }

        val extensions = listOf(
            ".pdf", ".xlsx", ".xls", ".doc", ".docx", ".zip", ".csv",
            ".rar", ".7z", ".tar", ".gz", ".apk", ".txt", ".rtf",
            ".jpg", ".jpeg", ".png"
        )
        if (extensions.any { cleanPath.endsWith(it) }) return true

        // Hanya parameter query yang secara eksplisit meminta pengunduhan berkas fisik
        val explicitParams = listOf(
            "export=excel", "export=xlsx", "export=pdf", "export=csv",
            "format=xlsx", "format=pdf", "format=csv", "format=excel",
            "download=true", "download=1", "action=download", "do=download"
        )
        return explicitParams.any { lower.contains(it) }
    }

    /**
     * Membuat intent pemilih berkas (upload) yang universal dan komprehensif.
     * Menggunakan Intent.createChooser yang memadukan ACTION_GET_CONTENT (Google Drive, File Manager, Cloud)
     * dan ACTION_PICK (Galeri HP bawaan, Google Photos, dan penampil media lainnya)
     * sehingga pengguna bebas memilih dari Galeri HP manapun, Pengelola Berkas, maupun Google Drive.
     */
    fun createFileChooserIntent(
        fileChooserParams: WebChromeClient.FileChooserParams?,
        title: String = "Pilih dari Galeri, Drive, atau Berkas"
    ): Intent {
        try {
            val isMultiple = fileChooserParams?.mode == WebChromeClient.FileChooserParams.MODE_OPEN_MULTIPLE
            val rawAcceptTypes = fileChooserParams?.acceptTypes?.filter { !it.isNullOrBlank() } ?: emptyList()

            // Normalisasi accept types menjadi format MIME standar
            val normalizedTypes = rawAcceptTypes.flatMap { type ->
                type.split(",").map { it.trim().lowercase(Locale.getDefault()) }
            }.filter { it.isNotBlank() }.map { clean ->
                when {
                    clean == ".jpg" || clean == ".jpeg" -> "image/jpeg"
                    clean == ".png" -> "image/png"
                    clean == ".webp" -> "image/webp"
                    clean == ".gif" -> "image/gif"
                    clean == ".pdf" -> "application/pdf"
                    clean == ".doc" -> "application/msword"
                    clean == ".docx" -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
                    clean == ".xls" -> "application/vnd.ms-excel"
                    clean == ".xlsx" -> "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
                    clean.startsWith(".") -> MimeTypeMap.getSingleton().getMimeTypeFromExtension(clean.removePrefix(".")) ?: "*/*"
                    else -> clean
                }
            }.distinct()

            val isOnlyImage = normalizedTypes.isNotEmpty() && normalizedTypes.all { it.startsWith("image/") }
            val canBeImage = normalizedTypes.isEmpty() || isOnlyImage || normalizedTypes.any { it.startsWith("image/") || it == "*/*" }
            val primaryMime = when {
                normalizedTypes.isEmpty() -> "*/*"
                normalizedTypes.size == 1 -> normalizedTypes[0]
                isOnlyImage -> "image/*"
                else -> "*/*"
            }

            // 1. Intent Utama: ACTION_GET_CONTENT (Membuka Google Drive, File Manager, dan Cloud Storage)
            val getContentIntent = Intent(Intent.ACTION_GET_CONTENT).apply {
                addCategory(Intent.CATEGORY_OPENABLE)
                type = primaryMime
                if (normalizedTypes.size > 1) {
                    putExtra(Intent.EXTRA_MIME_TYPES, normalizedTypes.toTypedArray())
                }
                if (isMultiple) {
                    putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true)
                }
            }

            val extraIntents = mutableListOf<Intent>()

            // 2. Tambahkan Galeri bawaan HP (Samsung Gallery, Xiaomi Gallery, Google Photos, dll) via ACTION_PICK
            if (canBeImage) {
                try {
                    val galleryIntent = Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI).apply {
                        type = "image/*"
                        if (isMultiple) {
                            putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true)
                        }
                    }
                    extraIntents.add(galleryIntent)
                } catch (_: Exception) {}
            }

            // 3. Bungkus dalam Chooser Dialog agar pengguna dapat memilih aplikasi yang diinginkan
            val chooserTitle = when {
                isOnlyImage -> "Pilih Foto (Galeri, Drive, atau Berkas)"
                normalizedTypes.contains("application/pdf") -> "Pilih Dokumen PDF (Drive atau Berkas)"
                else -> title
            }

            val chooserIntent = Intent.createChooser(getContentIntent, chooserTitle)
            if (extraIntents.isNotEmpty()) {
                chooserIntent.putExtra(Intent.EXTRA_INITIAL_INTENTS, extraIntents.toTypedArray())
            }

            return chooserIntent
        } catch (e: Exception) {
            // Fallback darurat jika ada kendala pembuatan chooser
            return fileChooserParams?.createIntent() ?: Intent(Intent.ACTION_GET_CONTENT).apply {
                addCategory(Intent.CATEGORY_OPENABLE)
                type = "*/*"
            }
        }
    }

    /**
     * Mem-parsing hasil pemilihan berkas (upload) dari onActivityResult
     */
    fun parseFileChooserResult(resultCode: Int, intent: Intent?): Array<Uri>? {
        if (resultCode != android.app.Activity.RESULT_OK || intent == null) return null

        val uriList = mutableListOf<Uri>()

        // 1. Coba parse via parseResult resmi
        try {
            val parsed = WebChromeClient.FileChooserParams.parseResult(resultCode, intent)
            if (parsed != null && parsed.isNotEmpty()) {
                return parsed
            }
        } catch (_: Exception) {}

        // 2. Coba parse clipData (jika pengguna memilih beberapa berkas)
        val clipData = intent.clipData
        if (clipData != null && clipData.itemCount > 0) {
            for (i in 0 until clipData.itemCount) {
                val itemUri = clipData.getItemAt(i).uri
                if (itemUri != null && !uriList.contains(itemUri)) {
                    uriList.add(itemUri)
                }
            }
        }

        // 3. Coba parse data tunggal
        val singleUri = intent.data
        if (singleUri != null && !uriList.contains(singleUri)) {
            uriList.add(singleUri)
        }

        return if (uriList.isNotEmpty()) uriList.toTypedArray() else null
    }

    /**
     * Mendeteksi tipe berkas sebenarnya dari Magic Bytes data
     */
    fun detectFileType(
        bytes: ByteArray,
        length: Int,
        suggestedMime: String? = null,
        suggestedHeader: String? = null
    ): DetectedFileType {
        if (length >= 4) {
            // PDF: %PDF
            if (bytes[0] == 0x25.toByte() && bytes[1] == 0x50.toByte() && bytes[2] == 0x44.toByte() && bytes[3] == 0x46.toByte()) {
                return DetectedFileType(".pdf", "application/pdf")
            }

            // JPEG: \xFF\xD8\xFF
            if (bytes[0] == 0xFF.toByte() && bytes[1] == 0xD8.toByte() && bytes[2] == 0xFF.toByte()) {
                return DetectedFileType(".jpg", "image/jpeg")
            }

            // PNG: \x89PNG
            if (bytes[0] == 0x89.toByte() && bytes[1] == 0x50.toByte() && bytes[2] == 0x4E.toByte() && bytes[3] == 0x47.toByte()) {
                return DetectedFileType(".png", "image/png")
            }

            // ZIP / Office OpenXML: PK\x03\x04
            if (bytes[0] == 0x50.toByte() && bytes[1] == 0x4B.toByte() && bytes[2] == 0x03.toByte() && bytes[3] == 0x04.toByte()) {
                val headerString = String(bytes, 0, minOf(length, 2048), Charsets.ISO_8859_1)
                return if (headerString.contains("xl/", ignoreCase = true) ||
                    suggestedHeader?.contains(".xlsx", ignoreCase = true) == true ||
                    suggestedMime?.contains("excel", ignoreCase = true) == true ||
                    suggestedMime?.contains("spreadsheet", ignoreCase = true) == true
                ) {
                    DetectedFileType(".xlsx", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")
                } else if (headerString.contains("word/", ignoreCase = true) ||
                    suggestedHeader?.contains(".docx", ignoreCase = true) == true ||
                    suggestedMime?.contains("word", ignoreCase = true) == true
                ) {
                    DetectedFileType(".docx", "application/vnd.openxmlformats-officedocument.wordprocessingml.document")
                } else if (suggestedHeader?.contains(".zip", ignoreCase = true) == true ||
                    suggestedMime?.contains("zip", ignoreCase = true) == true
                ) {
                    DetectedFileType(".zip", "application/zip")
                } else {
                    DetectedFileType(".xlsx", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")
                }
            }

            // OLE Compound Document: \xD0\xCF\x11\xE0 (Excel .xls / Word .doc lama)
            if (bytes[0] == 0xD0.toByte() && bytes[1] == 0xCF.toByte() && bytes[2] == 0x11.toByte() && bytes[3] == 0xE0.toByte()) {
                return if (suggestedHeader?.contains(".xls", ignoreCase = true) == true || suggestedMime?.contains("excel", ignoreCase = true) == true) {
                    DetectedFileType(".xls", "application/vnd.ms-excel")
                } else {
                    DetectedFileType(".doc", "application/msword")
                }
            }
        }

        val headerLower = (suggestedHeader ?: "").lowercase(Locale.getDefault())
        val mimeLower = (suggestedMime ?: "").lowercase(Locale.getDefault())

        if (headerLower.endsWith(".xlsx") || mimeLower.contains("spreadsheetml") || mimeLower.contains("excel")) {
            return DetectedFileType(".xlsx", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")
        }
        if (headerLower.endsWith(".xls") || mimeLower.contains("ms-excel")) {
            return DetectedFileType(".xls", "application/vnd.ms-excel")
        }
        if (headerLower.endsWith(".pdf") || mimeLower.contains("pdf")) {
            return DetectedFileType(".pdf", "application/pdf")
        }
        if (headerLower.endsWith(".docx") || mimeLower.contains("wordprocessingml") || mimeLower.contains("word")) {
            return DetectedFileType(".docx", "application/vnd.openxmlformats-officedocument.wordprocessingml.document")
        }
        if (headerLower.endsWith(".doc") || mimeLower.contains("msword")) {
            return DetectedFileType(".doc", "application/msword")
        }
        if (headerLower.endsWith(".csv") || mimeLower.contains("csv")) {
            return DetectedFileType(".csv", "text/csv")
        }
        if (headerLower.endsWith(".zip") || mimeLower.contains("zip")) {
            return DetectedFileType(".zip", "application/zip")
        }
        if (headerLower.endsWith(".jpg") || headerLower.endsWith(".jpeg") || mimeLower.contains("jpeg")) {
            return DetectedFileType(".jpg", "image/jpeg")
        }
        if (headerLower.endsWith(".png") || mimeLower.contains("png")) {
            return DetectedFileType(".png", "image/png")
        }

        return DetectedFileType(".xlsx", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")
    }

    /**
     * Memecahkan nama berkas dari Content-Disposition, URL, atau MIME Type
     */
    fun resolveFileName(
        url: String,
        contentDisposition: String?,
        mimeType: String?,
        fallbackExt: String = ".xlsx",
        defaultPrefix: String = "Berkas"
    ): String {
        var extractedName: String? = null

        // 1. Ekstrak dari Content-Disposition
        if (!contentDisposition.isNullOrBlank()) {
            val utf8Regex = Regex("""filename\*\s*=\s*(?:UTF-8|utf-8)''([^;\r\n]+)""", RegexOption.IGNORE_CASE)
            utf8Regex.find(contentDisposition)?.let { match ->
                val encoded = match.groupValues[1].trim()
                try {
                    val decoded = URLDecoder.decode(encoded, "UTF-8")
                    if (decoded.isNotBlank()) extractedName = sanitizeFileName(decoded)
                } catch (_: Exception) {}
            }

            if (extractedName.isNullOrBlank()) {
                val quotedRegex = Regex("""filename\s*=\s*"([^"]+)"""", RegexOption.IGNORE_CASE)
                quotedRegex.find(contentDisposition)?.let { match ->
                    val name = match.groupValues[1].trim()
                    if (name.isNotBlank()) extractedName = sanitizeFileName(name)
                }
            }

            if (extractedName.isNullOrBlank()) {
                val unquotedRegex = Regex("""filename\s*=\s*([^;\r\n\s]+)""", RegexOption.IGNORE_CASE)
                unquotedRegex.find(contentDisposition)?.let { match ->
                    val name = match.groupValues[1].trim()
                    if (name.isNotBlank()) extractedName = sanitizeFileName(name)
                }
            }
        }

        // 2. Ekstrak dari URL path jika mengandung nama berkas berekstensi valid
        val knownExts = listOf(".xlsx", ".xls", ".pdf", ".docx", ".doc", ".zip", ".csv", ".jpg", ".png")
        if (extractedName.isNullOrBlank() && (url.startsWith("http://") || url.startsWith("https://"))) {
            try {
                val path = URL(url).path
                val lastSegment = path.substringAfterLast('/')
                val cleanSegment = lastSegment.split("?")[0].trim()
                if (knownExts.any { cleanSegment.lowercase(Locale.getDefault()).endsWith(it) }) {
                    extractedName = sanitizeFileName(cleanSegment)
                }
            } catch (_: Exception) {}
        }

        // 3. Tentukan ekstensi target
        val targetExt = if (fallbackExt.isNotBlank()) {
            fallbackExt
        } else if (url.contains("excel", ignoreCase = true) || mimeType?.contains("excel", ignoreCase = true) == true || mimeType?.contains("spreadsheet", ignoreCase = true) == true) {
            ".xlsx"
        } else if (url.contains("pdf", ignoreCase = true) || mimeType?.contains("pdf", ignoreCase = true) == true) {
            ".pdf"
        } else if (url.contains("word", ignoreCase = true) || mimeType?.contains("word", ignoreCase = true) == true) {
            ".docx"
        } else {
            ".xlsx"
        }

        // 4. Bersihkan nama hasil ekstraksi
        if (!extractedName.isNullOrBlank()) {
            var clean = extractedName!!
            if (clean.lowercase(Locale.getDefault()).endsWith(".bin")) {
                clean = clean.substring(0, clean.length - 4).trim()
            }
            if (clean.equals("downloadfile", ignoreCase = true) || clean.isBlank()) {
                clean = ""
            }
            val uuidRegex = Regex("""^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$""")
            if (uuidRegex.matches(clean)) {
                clean = ""
            }

            if (clean.isNotBlank()) {
                val hasValidExt = knownExts.any { clean.lowercase(Locale.getDefault()).endsWith(it) }
                return if (hasValidExt) clean else "$clean$targetExt"
            }
        }

        // 5. Fallback ke prefix portal dengan stempel waktu
        val timeStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
        return "${defaultPrefix}_$timeStamp$targetExt"
    }

    private fun sanitizeFileName(fileName: String): String {
        var clean = fileName.replace(Regex("""[\\/:*?"<>|\r\n\t]"""), "_").trim()
        if (clean.startsWith("\"") && clean.endsWith("\"") && clean.length > 2) {
            clean = clean.substring(1, clean.length - 1)
        }
        return if (clean.isBlank()) "Berkas_Unduhan.xlsx" else clean
    }

    fun resolveMimeType(contentType: String?, fileName: String? = null): String {
        if (!contentType.isNullOrBlank()) {
            val clean = contentType.split(";")[0].trim().lowercase(Locale.getDefault())
            val genericMimes = listOf(
                "application/octet-stream",
                "binary/octet-stream",
                "application/x-download",
                "application/download",
                "application/unknown",
                "*/*"
            )
            if (clean.isNotBlank() && clean !in genericMimes) {
                return clean
            }
        }
        if (!fileName.isNullOrBlank()) {
            val ext = File(fileName).extension.lowercase(Locale.getDefault())
            when (ext) {
                "xlsx" -> return "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
                "xls" -> return "application/vnd.ms-excel"
                "pdf" -> return "application/pdf"
                "docx" -> return "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
                "doc" -> return "application/msword"
                "zip" -> return "application/zip"
                "csv" -> return "text/csv"
                "jpg", "jpeg" -> return "image/jpeg"
                "png" -> return "image/png"
            }
            val fromExt = MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext)
            if (!fromExt.isNullOrBlank() && fromExt !in listOf("application/octet-stream", "binary/octet-stream")) {
                return fromExt
            }
        }
        return "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
    }

    /**
     * Mengunduh berkas langsung ke folder Downloads publik perangkat
     * tanpa memunculkan dialog SAF yang mengganggu alur pengguna.
     * Mendukung: HTTP/HTTPS (dengan sesi cookies & SSL bypass), blob: URL, dan data: URL.
     */
    fun downloadDirect(
        context: Context,
        url: String,
        userAgent: String? = null,
        contentDisposition: String? = null,
        mimeType: String? = null,
        webView: WebView? = null,
        defaultPrefix: String = "Berkas"
    ) {
        val trimmedUrl = url.trim()

        if (trimmedUrl.startsWith("data:")) {
            handleDataUrlDirect(context, trimmedUrl, defaultPrefix)
            return
        }

        if (trimmedUrl.startsWith("blob:")) {
            if (webView != null) {
                pendingBlobCallback = null
                pendingBlobErrorCallback = null
                pendingBlobDefaultPrefix = defaultPrefix

                val suggestedName = resolveFileName(trimmedUrl, contentDisposition, mimeType, defaultPrefix = defaultPrefix)
                Toast.makeText(context, "Mengekstrak unduhan: $suggestedName...", Toast.LENGTH_SHORT).show()

                val jsScript = """
                    (function() {
                        try {
                            var blobUrl = '$trimmedUrl';
                            fetch(blobUrl)
                                .then(function(res) { return res.blob(); })
                                .then(function(blob) {
                                    var reader = new FileReader();
                                    reader.onloadend = function() {
                                        var base64data = reader.result;
                                        if (window.WebBlobBridge) {
                                            window.WebBlobBridge.onBlobExtracted(base64data, '$suggestedName');
                                        }
                                    };
                                    reader.readAsDataURL(blob);
                                })
                                .catch(function(err) {
                                    if (window.WebBlobBridge) {
                                        window.WebBlobBridge.onBlobError(err.toString());
                                    }
                                });
                        } catch(e) {
                            if (window.WebBlobBridge) {
                                window.WebBlobBridge.onBlobError(e.toString());
                            }
                        }
                    })();
                """.trimIndent()

                webView.evaluateJavascript(jsScript, null)
            } else {
                Toast.makeText(context, "Tidak dapat memproses unduhan berkas blob", Toast.LENGTH_SHORT).show()
            }
            return
        }

        val estimatedName = resolveFileName(trimmedUrl, contentDisposition, mimeType, defaultPrefix = defaultPrefix)
        Toast.makeText(context, "Memulai unduhan: $estimatedName...", Toast.LENGTH_SHORT).show()

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val tempFile = File(context.cacheDir, "web_dl_${System.currentTimeMillis()}.tmp")
                var serverDisposition: String? = contentDisposition
                var serverContentType: String? = mimeType

                var currentUrl = trimmedUrl
                var connection: HttpURLConnection? = null
                var redirectCount = 0
                val maxRedirects = 7
                val cookieManager = CookieManager.getInstance()

                val refererOrigin = try {
                    val u = URL(trimmedUrl)
                    "${u.protocol}://${u.host}/"
                } catch (_: Exception) {
                    "https://kemenag.go.id/"
                }

                while (redirectCount < maxRedirects) {
                    val u = URL(currentUrl)
                    connection = (u.openConnection() as HttpURLConnection).apply {
                        connectTimeout = 30000
                        readTimeout = 60000
                        instanceFollowRedirects = false

                        val ua = if (!userAgent.isNullOrBlank()) {
                            userAgent
                        } else {
                            "Mozilla/5.0 (Linux; Android 10; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36"
                        }
                        setRequestProperty("User-Agent", ua)

                        val cookies = cookieManager.getCookie(currentUrl)
                        if (!cookies.isNullOrEmpty()) {
                            setRequestProperty("Cookie", cookies)
                        }

                        setRequestProperty("Accept", "text/html,application/xhtml+xml,application/xml,application/pdf,application/vnd.openxmlformats-officedocument.spreadsheetml.sheet,application/vnd.ms-excel,application/vnd.openxmlformats-officedocument.wordprocessingml.document,application/msword,*/*;q=0.9")
                        setRequestProperty("Referer", refererOrigin)
                        setRequestProperty("Accept-Encoding", "identity")

                        if (this is HttpsURLConnection) {
                            configureSsl(this)
                        }
                    }

                    val responseCode = connection.responseCode
                    if (responseCode in 300..399) {
                        val newLocation = connection.getHeaderField("Location")
                        if (!newLocation.isNullOrEmpty()) {
                            currentUrl = if (newLocation.startsWith("http://") || newLocation.startsWith("https://")) {
                                newLocation
                            } else {
                                URL(u, newLocation).toString()
                            }
                            redirectCount++
                            connection.disconnect()
                            continue
                        }
                    }

                    if (responseCode !in 200..299) {
                        connection.disconnect()
                        throw Exception("Server merespons kode HTTP $responseCode")
                    }

                    break
                }

                if (connection == null) {
                    throw Exception("Gagal membuat koneksi unduhan ke server")
                }

                serverDisposition = connection.getHeaderField("Content-Disposition") ?: serverDisposition
                serverContentType = connection.contentType ?: serverContentType

                tempFile.outputStream().use { out ->
                    connection.inputStream.use { input ->
                        input.copyTo(out)
                        out.flush()
                    }
                }

                if (!tempFile.exists() || tempFile.length() == 0L) {
                    tempFile.delete()
                    throw Exception("Berkas kosong atau tidak tersedia dari server")
                }

                val sampleBytes = ByteArray(2048)
                val readLen = tempFile.inputStream().use { it.read(sampleBytes) }
                if (readLen <= 0) {
                    tempFile.delete()
                    throw Exception("Berkas unduhan tidak memiliki data.")
                }

                val isHtmlTarget = trimmedUrl.lowercase(Locale.getDefault()).endsWith(".html") || trimmedUrl.lowercase(Locale.getDefault()).endsWith(".htm")
                if (readLen >= 10 && !isHtmlTarget) {
                    val htmlCheck = String(sampleBytes, 0, minOf(readLen, 250), Charsets.UTF_8).lowercase(Locale.getDefault())
                    if (htmlCheck.contains("<!doctype html") || htmlCheck.contains("<html")) {
                        tempFile.delete()
                        throw Exception("Sesi login berakhir atau berkas tidak tersedia di server.")
                    }
                }

                val detected = detectFileType(sampleBytes, readLen, serverContentType, serverDisposition)
                val finalName = resolveFileName(currentUrl, serverDisposition, detected.mimeType, detected.extension, defaultPrefix)

                val prepared = PreparedDownload(tempFile, finalName, detected.mimeType)
                savePreparedDownloadToPublicDownloads(context, prepared)
            } catch (e: Exception) {
                Log.e(TAG, "Gagal mengunduh berkas langsung", e)
                withContext(Dispatchers.Main) {
                    Toast.makeText(context, "Gagal mengunduh: ${e.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    private fun handleDataUrlDirect(context: Context, dataUrl: String, defaultPrefix: String = "Berkas") {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val commaIndex = dataUrl.indexOf(',')
                if (commaIndex == -1) throw Exception("Format data URL tidak valid")
                val base64Data = dataUrl.substring(commaIndex + 1)
                val decodedBytes = Base64.decode(base64Data, Base64.DEFAULT)

                val tempFile = File(context.cacheDir, "web_dl_${System.currentTimeMillis()}.tmp")
                tempFile.outputStream().use { it.write(decodedBytes) }

                val detected = detectFileType(decodedBytes, decodedBytes.size, null, null)
                val finalName = resolveFileName("data:", null, detected.mimeType, detected.extension, defaultPrefix)

                savePreparedDownloadToPublicDownloads(context, PreparedDownload(tempFile, finalName, detected.mimeType))
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    Toast.makeText(context, "Gagal memproses data berkas: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    /**
     * Mempersiapkan unduhan: mengunduh ke cache terlebih dahulu untuk mendeteksi tipe berkas,
     * ukuran sebenarnya, nama berkas, dan MIME type sebelum diserahkan ke SAF atau Downloads.
     */
    fun prepareDownload(
        context: Context,
        url: String,
        userAgent: String? = null,
        contentDisposition: String? = null,
        mimeType: String? = null,
        webView: WebView? = null,
        defaultPrefix: String = "Rekap",
        onPrepared: (PreparedDownload) -> Unit,
        onError: (String) -> Unit
    ) {
        val trimmedUrl = url.trim()

        // 1. Tangani Data URL
        if (trimmedUrl.startsWith("data:")) {
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val commaIndex = trimmedUrl.indexOf(',')
                    if (commaIndex == -1) throw Exception("Format data URL tidak valid")
                    val base64Data = trimmedUrl.substring(commaIndex + 1)
                    val decodedBytes = Base64.decode(base64Data, Base64.DEFAULT)

                    val tempFile = File(context.cacheDir, "web_dl_${System.currentTimeMillis()}.tmp")
                    tempFile.outputStream().use { it.write(decodedBytes) }

                    val detected = detectFileType(decodedBytes, decodedBytes.size, mimeType, contentDisposition)
                    val finalName = resolveFileName(trimmedUrl, contentDisposition, detected.mimeType, detected.extension, defaultPrefix)

                    withContext(Dispatchers.Main) {
                        onPrepared(PreparedDownload(tempFile, finalName, detected.mimeType))
                    }
                } catch (e: Exception) {
                    withContext(Dispatchers.Main) {
                        onError("Gagal memproses berkas data: ${e.message}")
                    }
                }
            }
            return
        }

        // 2. Tangani Blob URL via JavaScript Bridge
        if (trimmedUrl.startsWith("blob:")) {
            if (webView != null) {
                pendingBlobCallback = onPrepared
                pendingBlobErrorCallback = onError
                pendingBlobDefaultPrefix = defaultPrefix

                val suggestedName = resolveFileName(trimmedUrl, contentDisposition, mimeType, defaultPrefix = defaultPrefix)
                Toast.makeText(context, "Mengekstrak berkas: $suggestedName...", Toast.LENGTH_SHORT).show()

                val jsScript = """
                    (function() {
                        try {
                            var blobUrl = '$trimmedUrl';
                            fetch(blobUrl)
                                .then(function(res) { return res.blob(); })
                                .then(function(blob) {
                                    var reader = new FileReader();
                                    reader.onloadend = function() {
                                        var base64data = reader.result;
                                        if (window.WebBlobBridge) {
                                            window.WebBlobBridge.onBlobExtracted(base64data, '$suggestedName');
                                        }
                                    };
                                    reader.readAsDataURL(blob);
                                })
                                .catch(function(err) {
                                    if (window.WebBlobBridge) {
                                        window.WebBlobBridge.onBlobError(err.toString());
                                    }
                                });
                        } catch(e) {
                            if (window.WebBlobBridge) {
                                window.WebBlobBridge.onBlobError(e.toString());
                            }
                        }
                    })();
                """.trimIndent()

                webView.evaluateJavascript(jsScript, null)
            } else {
                onError("Tidak dapat memproses berkas blob tanpa WebView aktif")
            }
            return
        }

        // 3. Tangani HTTP / HTTPS dengan Cookie & SSL Session
        Toast.makeText(context, "Mempersiapkan unduhan berkas...", Toast.LENGTH_SHORT).show()

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val tempFile = File(context.cacheDir, "web_dl_${System.currentTimeMillis()}.tmp")
                var serverDisposition: String? = contentDisposition
                var serverContentType: String? = mimeType

                var currentUrl = trimmedUrl
                var connection: HttpURLConnection? = null
                var redirectCount = 0
                val maxRedirects = 7
                val cookieManager = CookieManager.getInstance()

                // Ekstrak origin untuk Referer otomatis
                val refererOrigin = try {
                    val u = URL(trimmedUrl)
                    "${u.protocol}://${u.host}/"
                } catch (_: Exception) {
                    "https://kemenag.go.id/"
                }

                while (redirectCount < maxRedirects) {
                    val u = URL(currentUrl)
                    connection = (u.openConnection() as HttpURLConnection).apply {
                        connectTimeout = 30000
                        readTimeout = 60000
                        instanceFollowRedirects = false

                        val ua = if (!userAgent.isNullOrBlank()) {
                            userAgent
                        } else {
                            "Mozilla/5.0 (Linux; Android 10; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36"
                        }
                        setRequestProperty("User-Agent", ua)

                        val cookies = cookieManager.getCookie(currentUrl)
                        if (!cookies.isNullOrEmpty()) {
                            setRequestProperty("Cookie", cookies)
                        }

                        setRequestProperty("Accept", "text/html,application/xhtml+xml,application/xml,application/pdf,application/vnd.openxmlformats-officedocument.spreadsheetml.sheet,application/vnd.ms-excel,application/vnd.openxmlformats-officedocument.wordprocessingml.document,application/msword,*/*;q=0.9")
                        setRequestProperty("Referer", refererOrigin)
                        setRequestProperty("Accept-Encoding", "identity")

                        if (this is HttpsURLConnection) {
                            configureSsl(this)
                        }
                    }

                    val responseCode = connection.responseCode
                    if (responseCode in 300..399) {
                        val newLocation = connection.getHeaderField("Location")
                        if (!newLocation.isNullOrEmpty()) {
                            currentUrl = if (newLocation.startsWith("http://") || newLocation.startsWith("https://")) {
                                newLocation
                            } else {
                                URL(u, newLocation).toString()
                            }
                            redirectCount++
                            connection.disconnect()
                            continue
                        }
                    }

                    if (responseCode !in 200..299) {
                        connection.disconnect()
                        throw Exception("Server merespons kode HTTP $responseCode")
                    }

                    break
                }

                if (connection == null) {
                    throw Exception("Gagal membuat koneksi unduhan ke server")
                }

                serverDisposition = connection.getHeaderField("Content-Disposition") ?: serverDisposition
                serverContentType = connection.contentType ?: serverContentType

                tempFile.outputStream().use { out ->
                    connection.inputStream.use { input ->
                        input.copyTo(out)
                        out.flush()
                    }
                }

                if (!tempFile.exists() || tempFile.length() == 0L) {
                    tempFile.delete()
                    throw Exception("Berkas yang diterima kosong (0 B). Silakan coba lagi.")
                }

                val sampleBytes = ByteArray(2048)
                val readLen = tempFile.inputStream().use { it.read(sampleBytes) }
                if (readLen <= 0) {
                    tempFile.delete()
                    throw Exception("Berkas unduhan tidak memiliki data (0 B).")
                }

                // Cek jika server mengembalikan halaman HTML login atau error
                if (readLen >= 10) {
                    val htmlCheck = String(sampleBytes, 0, minOf(readLen, 250), Charsets.UTF_8).lowercase(Locale.getDefault())
                    if ((htmlCheck.contains("<!doctype html") || htmlCheck.contains("<html")) && !trimmedUrl.endsWith(".html")) {
                        tempFile.delete()
                        throw Exception("Sesi login berakhir atau berkas tidak tersedia. Silakan muat ulang halaman.")
                    }
                }

                val detected = detectFileType(sampleBytes, readLen, serverContentType, serverDisposition)
                val finalName = resolveFileName(currentUrl, serverDisposition, detected.mimeType, detected.extension, defaultPrefix)

                withContext(Dispatchers.Main) {
                    onPrepared(PreparedDownload(tempFile, finalName, detected.mimeType))
                }
            } catch (e: Exception) {
                Log.e(TAG, "Gagal menyiapkan unduhan berkas", e)
                withContext(Dispatchers.Main) {
                    onError(e.message ?: "Gagal mengunduh berkas")
                }
            }
        }
    }

    /**
     * Menyimpan berkas yang telah disiapkan ke Uri SAF yang dipilih pengguna
     */
    fun savePreparedDownloadToUri(
        context: Context,
        prepared: PreparedDownload,
        targetUri: Uri
    ) {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                if (!prepared.tempFile.exists() || prepared.tempFile.length() == 0L) {
                    prepared.tempFile.delete()
                    try { context.contentResolver.delete(targetUri, null, null) } catch (_: Exception) {}
                    throw Exception("Berkas sementara kosong atau tidak ditemukan")
                }

                val outputStream = context.contentResolver.openOutputStream(targetUri)
                    ?: throw Exception("Tidak dapat membuka akses penyimpanan ke lokasi tujuan")

                outputStream.use { out ->
                    prepared.tempFile.inputStream().use { input ->
                        input.copyTo(out)
                        out.flush()
                    }
                }
                prepared.tempFile.delete()

                withContext(Dispatchers.Main) {
                    showDownloadNotificationForUri(
                        context = context,
                        targetUri = targetUri,
                        fileName = prepared.fileName,
                        mimeType = prepared.mimeType
                    )
                    Toast.makeText(context, "Berkas berhasil disimpan: ${prepared.fileName}", Toast.LENGTH_LONG).show()
                }
            } catch (e: Exception) {
                Log.e(TAG, "Gagal menyimpan berkas ke lokasi tujuan", e)
                prepared.tempFile.delete()
                try { context.contentResolver.delete(targetUri, null, null) } catch (_: Exception) {}
                withContext(Dispatchers.Main) {
                    Toast.makeText(context, "Gagal menyimpan berkas: ${e.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    /**
     * Menyimpan berkas yang telah disiapkan langsung ke folder publik Downloads
     * (Digunakan saat SAF dibatalkan oleh pengguna atau untuk unduhan langsung)
     */
    fun savePreparedDownloadToPublicDownloads(
        context: Context,
        prepared: PreparedDownload
    ) {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                if (!prepared.tempFile.exists() || prepared.tempFile.length() == 0L) {
                    prepared.tempFile.delete()
                    return@launch
                }

                val savedUri: Uri = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    val values = ContentValues().apply {
                        put(MediaStore.MediaColumns.DISPLAY_NAME, prepared.fileName)
                        put(MediaStore.MediaColumns.MIME_TYPE, prepared.mimeType)
                        put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
                    }
                    val uri = context.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                        ?: throw Exception("Gagal membuat entri berkas di Downloads")
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        prepared.tempFile.inputStream().use { input ->
                            input.copyTo(out)
                            out.flush()
                        }
                    } ?: throw Exception("Gagal menulis ke folder Downloads")
                    uri
                } else {
                    val downloadsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
                    if (!downloadsDir.exists()) downloadsDir.mkdirs()
                    val file = File(downloadsDir, prepared.fileName)
                    file.outputStream().use { out ->
                        prepared.tempFile.inputStream().use { input ->
                            input.copyTo(out)
                            out.flush()
                        }
                    }
                    MediaScannerConnection.scanFile(context, arrayOf(file.absolutePath), arrayOf(prepared.mimeType), null)
                    Uri.fromFile(file)
                }

                prepared.tempFile.delete()

                withContext(Dispatchers.Main) {
                    showDownloadNotificationForUri(
                        context = context,
                        targetUri = savedUri,
                        fileName = prepared.fileName,
                        mimeType = prepared.mimeType
                    )
                    Toast.makeText(context, "Berkas disimpan di folder Unduhan: ${prepared.fileName}", Toast.LENGTH_LONG).show()
                }
            } catch (e: Exception) {
                Log.e(TAG, "Gagal menyimpan berkas ke Downloads publik", e)
                prepared.tempFile.delete()
                withContext(Dispatchers.Main) {
                    Toast.makeText(context, "Gagal menyimpan berkas: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    /**
     * Memproses data Blob yang telah diekstrak via JavaScript Bridge
     */
    fun handlePendingBlobExtracted(context: Context, base64Data: String, suggestedName: String? = null) {
        val onPrepared = pendingBlobCallback
        val onError = pendingBlobErrorCallback
        val prefix = pendingBlobDefaultPrefix

        pendingBlobCallback = null
        pendingBlobErrorCallback = null

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val commaIndex = base64Data.indexOf(',')
                val rawBase64 = if (commaIndex != -1) base64Data.substring(commaIndex + 1) else base64Data
                val decodedBytes = Base64.decode(rawBase64, Base64.DEFAULT)

                val tempFile = File(context.cacheDir, "web_dl_${System.currentTimeMillis()}.tmp")
                tempFile.outputStream().use { it.write(decodedBytes) }

                val detected = detectFileType(decodedBytes, decodedBytes.size, null, suggestedName)
                val finalName = resolveFileName("blob:", suggestedName, detected.mimeType, detected.extension, prefix)

                withContext(Dispatchers.Main) {
                    if (onPrepared != null) {
                        onPrepared(PreparedDownload(tempFile, finalName, detected.mimeType))
                    } else {
                        savePreparedDownloadToPublicDownloads(context, PreparedDownload(tempFile, finalName, detected.mimeType))
                    }
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    if (onError != null) {
                        onError("Gagal memproses data berkas blob: ${e.message}")
                    } else {
                        Toast.makeText(context, "Gagal memproses berkas blob: ${e.message}", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }
    }

    /**
     * Memproses error Blob dari JavaScript Bridge
     */
    fun handlePendingBlobError(errorMsg: String) {
        val onError = pendingBlobErrorCallback
        pendingBlobCallback = null
        pendingBlobErrorCallback = null
        onError?.invoke("Gagal mengekstrak berkas blob: $errorMsg")
    }

    /**
     * Menampilkan notifikasi Android saat unduhan selesai dengan aksi buka berkas
     */
    fun showDownloadNotificationForUri(
        context: Context,
        targetUri: Uri,
        fileName: String,
        mimeType: String
    ) {
        try {
            createDownloadNotificationChannel(context)

            val openIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(targetUri, mimeType)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }

            val pendingIntent = PendingIntent.getActivity(
                context,
                fileName.hashCode(),
                Intent.createChooser(openIntent, "Buka Berkas Unduhan"),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val notification = NotificationCompat.Builder(context, NOTIFICATION_CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_stat_penagaya)
                .setColor(0xFF027F75.toInt())
                .setContentTitle("Berkas Selesai Diunduh")
                .setContentText(fileName)
                .setStyle(NotificationCompat.BigTextStyle().bigText("$fileName\nBerkas telah berhasil disimpan. Ketuk untuk membuka."))
                .setContentIntent(pendingIntent)
                .setAutoCancel(true)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .build()

            val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.notify(fileName.hashCode(), notification)
        } catch (e: Exception) {
            Log.w(TAG, "Gagal menampilkan notifikasi unduhan: ${e.message}")
        }
    }

    @SuppressLint("CustomX509TrustManager", "TrustAllX509TrustManager")
    private fun configureSsl(https: HttpsURLConnection) {
        try {
            val trustAllCerts = arrayOf<TrustManager>(object : X509TrustManager {
                override fun checkClientTrusted(chain: Array<out X509Certificate>?, authType: String?) {}
                override fun checkServerTrusted(chain: Array<out X509Certificate>?, authType: String?) {}
                override fun getAcceptedIssuers(): Array<X509Certificate> = arrayOf()
            })

            val sslContext = SSLContext.getInstance("TLS").apply {
                init(null, trustAllCerts, SecureRandom())
            }

            https.sslSocketFactory = sslContext.socketFactory
            https.setHostnameVerifier { _, _ -> true }
        } catch (e: Exception) {
            Log.w(TAG, "Gagal mengonfigurasi TrustAll SSL: ${e.message}")
        }
    }

    const val PRINT_INTERCEPTOR_SCRIPT = """
        (function() {
            if (window._printInterceptorInstalled) return;
            window._printInterceptorInstalled = true;

            // 1. Override window.print untuk membuka menu cetak Android / Simpan PDF
            window.print = function() {
                if (window.AndroidPrintBridge) {
                    window.AndroidPrintBridge.printWebPage();
                }
            };

            // 2. Mencegat klik tombol atau tautan yang bertindak sebagai pencetak
            document.addEventListener('click', function(e) {
                try {
                    var target = e.target;
                    if (!target) return;
                    var el = target.closest('button, a, input[type="button"], input[type="submit"], [role="button"]');
                    if (!el) return;

                    var text = (el.innerText || el.value || el.textContent || '').trim().toLowerCase();
                    var onclickAttr = (el.getAttribute('onclick') || '').toLowerCase();
                    var hrefAttr = (el.getAttribute('href') || '').toLowerCase();
                    var idAttr = (el.id || '').toLowerCase();
                    var classAttr = (el.className || '').toLowerCase();

                    var isPrint = text === 'print' || text === 'cetak' ||
                                  text.startsWith('print ') || text.startsWith('cetak ') ||
                                  onclickAttr.indexOf('print') !== -1 || onclickAttr.indexOf('cetak') !== -1 ||
                                  hrefAttr.indexOf('print') !== -1 || hrefAttr.indexOf('cetak') !== -1 ||
                                  idAttr === 'print' || idAttr === 'btnprint' || idAttr === 'btn-print' ||
                                  classAttr.indexOf('btn-print') !== -1;

                    if (isPrint) {
                        setTimeout(function() {
                            if (window.AndroidPrintBridge) {
                                window.AndroidPrintBridge.printWebPage();
                            }
                        }, 100);
                    }
                } catch(err) {}
            }, true);
        })();
    """

    private var lastPrintTime = 0L

    /**
     * Membuka dialog cetak native Android Print Spooler untuk mencetak halaman atau menyimpan sebagai PDF (Save as PDF)
     */
    fun printWebPage(context: Context, webView: WebView?, documentName: String = "Dokumen_Web") {
        if (webView == null) {
            Toast.makeText(context, "Halaman web belum siap untuk dicetak", Toast.LENGTH_SHORT).show()
            return
        }

        val now = System.currentTimeMillis()
        if (now - lastPrintTime < 1500L) {
            return
        }
        lastPrintTime = now

        try {
            val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager
            if (printManager == null) {
                Toast.makeText(context, "Layanan Cetak (Print Service) tidak tersedia di perangkat ini", Toast.LENGTH_SHORT).show()
                return
            }

            val rawTitle = webView.title?.trim()
            val cleanTitle = if (!rawTitle.isNullOrBlank() && !rawTitle.startsWith("http", ignoreCase = true)) {
                rawTitle.replace(Regex("[^a-zA-Z0-9_ -]"), "_").take(40).trim()
            } else {
                "${documentName}_${SimpleDateFormat("yyyyMMdd_HHmm", Locale.getDefault()).format(Date())}"
            }

            val printAdapter = webView.createPrintDocumentAdapter(cleanTitle)
            val printAttributes = PrintAttributes.Builder()
                .setMediaSize(PrintAttributes.MediaSize.ISO_A4)
                .setResolution(PrintAttributes.Resolution("pdf_print", "Resolusi PDF", 300, 300))
                .setMinMargins(PrintAttributes.Margins.NO_MARGINS)
                .build()

            printManager.print(cleanTitle, printAdapter, printAttributes)
            Toast.makeText(context, "Membuka menu cetak (Pilih 'Simpan sebagai PDF')...", Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            Log.e(TAG, "Gagal memproses cetak PDF: ${e.message}", e)
            Toast.makeText(context, "Gagal memproses cetak: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    /**
     * Bridge JavaScriptInterface untuk menerima pemanggilan window.print() dari WebView
     */
    class WebPrintBridge(
        private val context: Context,
        private val webView: WebView,
        private val documentName: String = "Dokumen_Web"
    ) {
        @JavascriptInterface
        fun printWebPage() {
            (context as? android.app.Activity)?.runOnUiThread {
                printWebPage(context, webView, documentName)
            }
        }
    }
}

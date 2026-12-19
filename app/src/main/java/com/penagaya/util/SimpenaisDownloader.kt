package com.penagaya.util

import android.annotation.SuppressLint
import android.app.DownloadManager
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
import android.provider.MediaStore
import android.util.Base64
import android.util.Log
import android.webkit.CookieManager
import android.webkit.MimeTypeMap
import android.webkit.URLUtil
import android.webkit.WebView
import android.widget.Toast
import androidx.core.app.NotificationCompat
import androidx.core.content.FileProvider
import com.penagaya.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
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

object SimpenaisDownloader {

    private const val TAG = "SimpenaisDownloader"
    private const val DOWNLOAD_CHANNEL_ID = "epa_download_channel"
    private const val DOWNLOAD_CHANNEL_NAME = "Unduhan e-PA SIMPENAIS"

    private var pendingBlobTargetUri: Uri? = null
    private var pendingBlobFileName: String? = null
    private var pendingBlobCallback: ((PreparedDownload) -> Unit)? = null
    private var pendingBlobErrorCallback: ((String) -> Unit)? = null

    data class PreparedDownload(
        val tempFile: File,
        val fileName: String,
        val mimeType: String
    )

    data class DetectedFileType(
        val extension: String,
        val mimeType: String
    )

    data class DownloadResult(
        val fileName: String,
        val file: File,
        val contentUri: Uri,
        val mimeType: String
    )

    /**
     * Memastikan notification channel untuk unduhan telah dibuat
     */
    fun createDownloadNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                DOWNLOAD_CHANNEL_ID,
                DOWNLOAD_CHANNEL_NAME,
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Notifikasi berkas yang diunduh dari e-PA SIMPENAIS"
                enableLights(true)
                setShowBadge(true)
            }
            val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.createNotificationChannel(channel)
        }
    }

    /**
     * Metode unduhan umum (fallback langsung ke folder Downloads)
     */
    fun download(
        context: Context,
        url: String,
        userAgent: String? = null,
        contentDisposition: String? = null,
        mimeType: String? = null,
        webView: WebView? = null
    ) {
        val fileName = resolveFileName(url, contentDisposition, mimeType)
        val resolvedMime = resolveMimeType(mimeType, fileName)

        val trimmedUrl = url.trim()
        if (trimmedUrl.startsWith("data:")) {
            handleDataUrl(context, trimmedUrl, fileName)
            return
        }

        if (trimmedUrl.startsWith("blob:")) {
            if (webView != null) {
                handleBlobUrl(
                    context = context,
                    webView = webView,
                    blobUrl = trimmedUrl,
                    suggestedName = fileName,
                    mimeType = resolvedMime
                )
            } else {
                Toast.makeText(context, "Tidak dapat memproses berkas blob", Toast.LENGTH_SHORT).show()
            }
            return
        }

        Toast.makeText(context, "Memulai unduhan: $fileName...", Toast.LENGTH_SHORT).show()

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val savedUri: Uri = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    val values = ContentValues().apply {
                        put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                        put(MediaStore.MediaColumns.MIME_TYPE, resolvedMime)
                        put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
                    }
                    val uri = context.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                        ?: throw Exception("Gagal membuat berkas di direktori Downloads")
                    performHttpDownloadToUri(context, uri, trimmedUrl, userAgent)
                    uri
                } else {
                    val downloadsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
                    if (!downloadsDir.exists()) downloadsDir.mkdirs()
                    val file = File(downloadsDir, fileName)
                    file.outputStream().use { out ->
                        performHttpDownloadToStream(out, trimmedUrl, userAgent)
                    }
                    MediaScannerConnection.scanFile(context, arrayOf(file.absolutePath), arrayOf(resolvedMime), null)
                    Uri.fromFile(file)
                }

                withContext(Dispatchers.Main) {
                    showDownloadNotificationForUri(context, savedUri, fileName, resolvedMime)
                    Toast.makeText(context, "Unduhan selesai: $fileName", Toast.LENGTH_LONG).show()
                }
            } catch (e: Exception) {
                Log.e(TAG, "Gagal mengunduh berkas", e)
                withContext(Dispatchers.Main) {
                    Toast.makeText(context, "Gagal mengunduh berkas: ${e.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    /**
     * Mengunduh berkas langsung ke Uri yang dipilih pengguna (Storage Access Framework)
     */
    fun downloadToUri(
        context: Context,
        targetUri: Uri,
        url: String,
        userAgent: String? = null,
        fileName: String,
        mimeType: String? = null,
        webView: WebView? = null
    ) {
        val trimmedUrl = url.trim()

        if (trimmedUrl.startsWith("data:")) {
            handleDataUrlToUri(
                context = context,
                targetUri = targetUri,
                dataUrl = trimmedUrl,
                fileName = fileName
            )
            return
        }

        if (trimmedUrl.startsWith("blob:")) {
            if (webView != null) {
                pendingBlobTargetUri = targetUri
                pendingBlobFileName = fileName
                handleBlobUrl(
                    context = context,
                    webView = webView,
                    blobUrl = trimmedUrl,
                    suggestedName = fileName,
                    mimeType = mimeType
                )
            } else {
                Toast.makeText(context, "Tidak dapat memproses berkas blob", Toast.LENGTH_SHORT).show()
            }
            return
        }

        Toast.makeText(context, "Menyimpan ke lokasi yang dipilih...", Toast.LENGTH_SHORT).show()

        CoroutineScope(Dispatchers.IO).launch {
            try {
                performHttpDownloadToUri(
                    context = context,
                    targetUri = targetUri,
                    urlStr = trimmedUrl,
                    userAgent = userAgent
                )

                withContext(Dispatchers.Main) {
                    val resolvedMime = resolveMimeType(mimeType, fileName)
                    showDownloadNotificationForUri(
                        context = context,
                        targetUri = targetUri,
                        fileName = fileName,
                        mimeType = resolvedMime
                    )
                    Toast.makeText(context, "Berkas berhasil disimpan: $fileName", Toast.LENGTH_LONG).show()
                }
            } catch (e: Exception) {
                Log.e(TAG, "Gagal mengunduh berkas ke Uri tujuan", e)
                withContext(Dispatchers.Main) {
                    val msg = e.message ?: "Gagal mengunduh berkas"
                    Toast.makeText(context, "Gagal menyimpan berkas: $msg", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    /**
     * Memeriksa magic bytes pada awal berkas untuk mendeteksi tipe berkas sebenarnya
     * (misal: Word .docx PK\x03\x04 + word/, PDF %PDF, Excel .xlsx PK\x03\x04 + xl/, dll.)
     */
    fun detectFileType(
        bytes: ByteArray,
        length: Int,
        suggestedMime: String? = null,
        suggestedHeader: String? = null
    ): DetectedFileType {
        if (length >= 4) {
            // PDF Magic Bytes: %PDF
            if (bytes[0] == 0x25.toByte() && bytes[1] == 0x50.toByte() && bytes[2] == 0x44.toByte() && bytes[3] == 0x46.toByte()) {
                return DetectedFileType(".pdf", "application/pdf")
            }

            // JPEG Magic Bytes: \xFF\xD8\xFF
            if (bytes[0] == 0xFF.toByte() && bytes[1] == 0xD8.toByte() && bytes[2] == 0xFF.toByte()) {
                return DetectedFileType(".jpg", "image/jpeg")
            }

            // PNG Magic Bytes: \x89PNG
            if (bytes[0] == 0x89.toByte() && bytes[1] == 0x50.toByte() && bytes[2] == 0x4E.toByte() && bytes[3] == 0x47.toByte()) {
                return DetectedFileType(".png", "image/png")
            }

            // ZIP / Office OpenXML Magic Bytes: PK\x03\x04
            if (bytes[0] == 0x50.toByte() && bytes[1] == 0x4B.toByte() && bytes[2] == 0x03.toByte() && bytes[3] == 0x04.toByte()) {
                val headerString = String(bytes, 0, minOf(length, 2048), Charsets.ISO_8859_1)
                return if (headerString.contains("word/", ignoreCase = true) ||
                    suggestedHeader?.contains(".docx", ignoreCase = true) == true ||
                    suggestedMime?.contains("word", ignoreCase = true) == true) {
                    DetectedFileType(".docx", "application/vnd.openxmlformats-officedocument.wordprocessingml.document")
                } else if (headerString.contains("xl/", ignoreCase = true) ||
                    suggestedHeader?.contains(".xlsx", ignoreCase = true) == true ||
                    suggestedMime?.contains("excel", ignoreCase = true) == true ||
                    suggestedMime?.contains("spreadsheet", ignoreCase = true) == true) {
                    DetectedFileType(".xlsx", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")
                } else if (suggestedHeader?.contains(".zip", ignoreCase = true) == true ||
                    suggestedMime?.contains("zip", ignoreCase = true) == true) {
                    DetectedFileType(".zip", "application/zip")
                } else {
                    DetectedFileType(".docx", "application/vnd.openxmlformats-officedocument.wordprocessingml.document")
                }
            }

            // OLE Compound Document: \xD0\xCF\x11\xE0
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

        if (headerLower.endsWith(".docx") || mimeLower.contains("wordprocessingml")) {
            return DetectedFileType(".docx", "application/vnd.openxmlformats-officedocument.wordprocessingml.document")
        }
        if (headerLower.endsWith(".doc") || mimeLower.contains("msword")) {
            return DetectedFileType(".doc", "application/msword")
        }
        if (headerLower.endsWith(".pdf") || mimeLower.contains("pdf")) {
            return DetectedFileType(".pdf", "application/pdf")
        }
        if (headerLower.endsWith(".xlsx") || mimeLower.contains("spreadsheetml")) {
            return DetectedFileType(".xlsx", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")
        }
        if (headerLower.endsWith(".xls") || mimeLower.contains("ms-excel")) {
            return DetectedFileType(".xls", "application/vnd.ms-excel")
        }
        if (headerLower.endsWith(".zip") || mimeLower.contains("zip")) {
            return DetectedFileType(".zip", "application/zip")
        }
        if (headerLower.endsWith(".csv") || mimeLower.contains("csv")) {
            return DetectedFileType(".csv", "text/csv")
        }
        if (headerLower.endsWith(".jpg") || headerLower.endsWith(".jpeg") || mimeLower.contains("jpeg")) {
            return DetectedFileType(".jpg", "image/jpeg")
        }
        if (headerLower.endsWith(".png") || mimeLower.contains("png")) {
            return DetectedFileType(".png", "image/png")
        }

        return DetectedFileType(".docx", "application/vnd.openxmlformats-officedocument.wordprocessingml.document")
    }

    /**
     * Mengunduh berkas laporan ke cache terlebih dahulu untuk mendeteksi format sebenarnya
     * (Word .docx, PDF .pdf, Excel .xlsx) serta membaca Content-Disposition server
     */
    fun prepareDownload(
        context: Context,
        url: String,
        userAgent: String? = null,
        contentDisposition: String? = null,
        mimeType: String? = null,
        webView: WebView? = null,
        onPrepared: (PreparedDownload) -> Unit,
        onError: (String) -> Unit
    ) {
        val trimmedUrl = url.trim()

        if (trimmedUrl.startsWith("data:")) {
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val commaIndex = trimmedUrl.indexOf(',')
                    if (commaIndex == -1) throw Exception("Format data URL tidak valid")
                    val base64Data = trimmedUrl.substring(commaIndex + 1)
                    val decodedBytes = Base64.decode(base64Data, Base64.DEFAULT)

                    val tempFile = File(context.cacheDir, "epa_dl_${System.currentTimeMillis()}.tmp")
                    tempFile.outputStream().use { it.write(decodedBytes) }

                    val detected = detectFileType(decodedBytes, decodedBytes.size, mimeType, contentDisposition)
                    val finalName = resolveFileName(trimmedUrl, contentDisposition, detected.mimeType, detected.extension)

                    withContext(Dispatchers.Main) {
                        onPrepared(PreparedDownload(tempFile, finalName, detected.mimeType))
                    }
                } catch (e: Exception) {
                    withContext(Dispatchers.Main) {
                        onError("Gagal memproses berkas: ${e.message}")
                    }
                }
            }
            return
        }

        if (trimmedUrl.startsWith("blob:")) {
            if (webView != null) {
                pendingBlobCallback = onPrepared
                pendingBlobErrorCallback = onError
                handleBlobUrl(
                    context = context,
                    webView = webView,
                    blobUrl = trimmedUrl,
                    suggestedName = "Laporan_ePA",
                    mimeType = mimeType
                )
            } else {
                onError("Tidak dapat memproses berkas blob")
            }
            return
        }

        Toast.makeText(context, "Menyiapkan berkas laporan...", Toast.LENGTH_SHORT).show()

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val tempFile = File(context.cacheDir, "epa_dl_${System.currentTimeMillis()}.tmp")
                var serverDisposition: String? = contentDisposition
                var serverContentType: String? = mimeType

                var currentUrl = trimmedUrl
                var connection: HttpURLConnection? = null
                var redirectCount = 0
                val maxRedirects = 6
                val cookieManager = CookieManager.getInstance()

                while (redirectCount < maxRedirects) {
                    val u = URL(currentUrl)
                    connection = (u.openConnection() as HttpURLConnection).apply {
                        connectTimeout = 30000
                        readTimeout = 45000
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

                        setRequestProperty("Accept", "text/html,application/xhtml+xml,application/xml,application/pdf,application/vnd.openxmlformats-officedocument.wordprocessingml.document,application/msword,application/vnd.ms-excel,application/vnd.openxmlformats-officedocument.spreadsheetml.sheet,*/*;q=0.9")
                        setRequestProperty("Referer", "https://simpenais.kemenag.go.id/")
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
                    throw Exception("Gagal membuat koneksi unduhan")
                }

                serverDisposition = connection.getHeaderField("Content-Disposition") ?: serverDisposition
                serverContentType = connection.contentType ?: serverContentType

                tempFile.outputStream().use { out ->
                    connection.inputStream.use { input ->
                        input.copyTo(out)
                        out.flush()
                    }
                }

                // Cek apakah berkas yang terunduh kosong (0 byte)
                if (!tempFile.exists() || tempFile.length() == 0L) {
                    tempFile.delete()
                    throw Exception("Berkas yang diterima dari server kosong (0 B). Silakan coba lagi.")
                }

                // Cek magic bytes dari file yang terunduh
                val sampleBytes = ByteArray(2048)
                val readLen = tempFile.inputStream().use { it.read(sampleBytes) }

                if (readLen <= 0) {
                    tempFile.delete()
                    throw Exception("Berkas unduhan tidak memiliki data (0 B). Silakan coba lagi.")
                }

                // Deteksi jika server mengembalikan halaman HTML error
                if (readLen >= 10) {
                    val htmlCheck = String(sampleBytes, 0, minOf(readLen, 250), Charsets.UTF_8).lowercase(Locale.getDefault())
                    if (htmlCheck.contains("<!doctype html") || htmlCheck.contains("<html")) {
                        tempFile.delete()
                        throw Exception("Sesi e-PA kedaluwarsa atau berkas tidak tersedia. Silakan muat ulang halaman.")
                    }
                }

                val detected = detectFileType(sampleBytes, readLen, serverContentType, serverDisposition)
                val finalName = resolveFileName(currentUrl, serverDisposition, detected.mimeType, detected.extension)

                withContext(Dispatchers.Main) {
                    onPrepared(PreparedDownload(tempFile, finalName, detected.mimeType))
                }
            } catch (e: Exception) {
                Log.e(TAG, "Gagal menyiapkan unduhan", e)
                withContext(Dispatchers.Main) {
                    onError(e.message ?: "Gagal mengunduh berkas laporan")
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
                    try {
                        context.contentResolver.delete(targetUri, null, null)
                    } catch (_: Exception) {}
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
                try {
                    context.contentResolver.delete(targetUri, null, null)
                } catch (_: Exception) {}
                withContext(Dispatchers.Main) {
                    Toast.makeText(context, "Gagal menyimpan berkas: ${e.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    /**
     * Memproses data blob yang telah diekstrak ke Uri tujuan yang dipilih pengguna
     */
    fun handlePendingBlobExtracted(context: Context, base64Data: String, suggestedName: String? = null) {
        val onPrepared = pendingBlobCallback
        val onError = pendingBlobErrorCallback
        pendingBlobCallback = null
        pendingBlobErrorCallback = null

        val uri = pendingBlobTargetUri
        pendingBlobTargetUri = null
        pendingBlobFileName = null

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val commaIndex = base64Data.indexOf(',')
                val rawBase64 = if (commaIndex != -1) base64Data.substring(commaIndex + 1) else base64Data
                val decodedBytes = Base64.decode(rawBase64, Base64.DEFAULT)

                val tempFile = File(context.cacheDir, "epa_dl_${System.currentTimeMillis()}.tmp")
                tempFile.outputStream().use { it.write(decodedBytes) }

                val detected = detectFileType(decodedBytes, decodedBytes.size, null, suggestedName)
                val finalName = resolveFileName("blob:", suggestedName, detected.mimeType, detected.extension)

                withContext(Dispatchers.Main) {
                    if (onPrepared != null) {
                        onPrepared(PreparedDownload(tempFile, finalName, detected.mimeType))
                    } else if (uri != null) {
                        savePreparedDownloadToUri(context, PreparedDownload(tempFile, finalName, detected.mimeType), uri)
                    } else {
                        handleDataUrl(context, base64Data, finalName)
                    }
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    if (onError != null) {
                        onError("Gagal memproses berkas blob: ${e.message}")
                    } else {
                        Toast.makeText(context, "Gagal memproses berkas: ${e.message}", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }
    }

    /**
     * Unduhan HTTP/HTTPS langsung ke OutputStream umum
     */
    private fun performHttpDownloadToStream(
        out: java.io.OutputStream,
        urlStr: String,
        userAgent: String?
    ) {
        var currentUrl = urlStr
        var connection: HttpURLConnection? = null
        var redirectCount = 0
        val maxRedirects = 6

        val cookieManager = CookieManager.getInstance()

        while (redirectCount < maxRedirects) {
            val u = URL(currentUrl)
            connection = (u.openConnection() as HttpURLConnection).apply {
                connectTimeout = 30000
                readTimeout = 45000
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

                setRequestProperty("Accept", "text/html,application/xhtml+xml,application/xml,application/pdf,application/vnd.ms-excel,application/vnd.openxmlformats-officedocument.spreadsheetml.sheet,*/*;q=0.9")
                setRequestProperty("Referer", "https://simpenais.kemenag.go.id/")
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
            throw Exception("Gagal membuat koneksi unduhan")
        }

        connection.inputStream.use { input ->
            input.copyTo(out)
            out.flush()
        }
    }

    /**
     * Unduhan HTTP/HTTPS langsung ke OutputStream dari Uri tujuan
     */
    private fun performHttpDownloadToUri(
        context: Context,
        targetUri: Uri,
        urlStr: String,
        userAgent: String?
    ) {
        val outputStream = context.contentResolver.openOutputStream(targetUri)
            ?: throw Exception("Tidak dapat membuka akses penyimpanan ke lokasi tujuan")

        outputStream.use { out ->
            performHttpDownloadToStream(out, urlStr, userAgent)
        }
    }

    /**
     * Menangani data: URL langsung ke Uri tujuan yang dipilih pengguna
     */
    fun handleDataUrlToUri(
        context: Context,
        targetUri: Uri,
        dataUrl: String,
        fileName: String
    ) {
        try {
            val commaIndex = dataUrl.indexOf(',')
            if (commaIndex == -1) {
                Toast.makeText(context, "Format data berkas tidak valid", Toast.LENGTH_SHORT).show()
                return
            }

            val base64Data = dataUrl.substring(commaIndex + 1)
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val decodedBytes = Base64.decode(base64Data, Base64.DEFAULT)
                    val outputStream = context.contentResolver.openOutputStream(targetUri)
                        ?: throw Exception("Tidak dapat membuka lokasi penyimpanan tujuan")

                    outputStream.use { out ->
                        out.write(decodedBytes)
                        out.flush()
                    }

                    withContext(Dispatchers.Main) {
                        showDownloadNotificationForUri(
                            context = context,
                            targetUri = targetUri,
                            fileName = fileName,
                            mimeType = resolveMimeType(null, fileName)
                        )
                        Toast.makeText(context, "Berkas berhasil disimpan: $fileName", Toast.LENGTH_LONG).show()
                    }
                } catch (e: Exception) {
                    withContext(Dispatchers.Main) {
                        Toast.makeText(context, "Gagal menyimpan berkas: ${e.message}", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        } catch (e: Exception) {
            Toast.makeText(context, "Format berkas error: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    /**
     * Menangani data: URL sebagai fallback penyimpanan ke folder Downloads perangkat
     */
    fun handleDataUrl(
        context: Context,
        dataUrl: String,
        suggestedName: String? = null
    ) {
        try {
            val commaIndex = dataUrl.indexOf(',')
            if (commaIndex == -1) {
                Toast.makeText(context, "Format berkas tidak valid", Toast.LENGTH_SHORT).show()
                return
            }

            val header = dataUrl.substring(0, commaIndex)
            val base64Data = dataUrl.substring(commaIndex + 1)
            val mimeType = if (header.contains(":") && header.contains(";")) {
                header.substring(header.indexOf(':') + 1, header.indexOf(';'))
            } else {
                "application/pdf"
            }

            val fileName = resolveFileName("data:", suggestedName, mimeType)

            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val decodedBytes = Base64.decode(base64Data, Base64.DEFAULT)

                    val savedUri: Uri = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        val values = ContentValues().apply {
                            put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                            put(MediaStore.MediaColumns.MIME_TYPE, mimeType)
                            put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
                        }
                        val uri = context.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                            ?: throw Exception("Gagal membuat berkas di direktori Downloads")
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(decodedBytes)
                            out.flush()
                        } ?: throw Exception("Gagal membuka stream penulisan berkas")
                        uri
                    } else {
                        val downloadsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
                        if (!downloadsDir.exists()) downloadsDir.mkdirs()
                        val file = File(downloadsDir, fileName)
                        file.outputStream().use { out ->
                            out.write(decodedBytes)
                            out.flush()
                        }
                        MediaScannerConnection.scanFile(context, arrayOf(file.absolutePath), arrayOf(mimeType), null)
                        Uri.fromFile(file)
                    }

                    withContext(Dispatchers.Main) {
                        showDownloadNotificationForUri(
                            context = context,
                            targetUri = savedUri,
                            fileName = fileName,
                            mimeType = mimeType
                        )
                        Toast.makeText(context, "Berkas berhasil diunduh: $fileName", Toast.LENGTH_LONG).show()
                    }
                } catch (e: Exception) {
                    withContext(Dispatchers.Main) {
                        Toast.makeText(context, "Gagal menyimpan berkas: ${e.message}", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        } catch (e: Exception) {
            Toast.makeText(context, "Gagal memproses berkas: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    /**
     * Menangani blob: URL via evaluasi JavaScript di WebView
     */
    private fun handleBlobUrl(
        context: Context,
        webView: WebView,
        blobUrl: String,
        suggestedName: String?,
        mimeType: String?
    ) {
        val fileName = resolveFileName(blobUrl, suggestedName, mimeType)
        Toast.makeText(context, "Mengekstrak berkas: $fileName...", Toast.LENGTH_SHORT).show()

        val jsScript = """
            (function() {
                try {
                    var blobUrl = '$blobUrl';
                    fetch(blobUrl)
                        .then(function(res) { return res.blob(); })
                        .then(function(blob) {
                            var reader = new FileReader();
                            reader.onloadend = function() {
                                var base64data = reader.result;
                                if (window.SimpenaisNativeDownloader) {
                                    window.SimpenaisNativeDownloader.onBlobExtracted(base64data, '$fileName');
                                }
                            };
                            reader.readAsDataURL(blob);
                        })
                        .catch(function(err) {
                            if (window.SimpenaisNativeDownloader) {
                                window.SimpenaisNativeDownloader.onBlobError(err.toString());
                            }
                        });
                } catch(e) {
                    if (window.SimpenaisNativeDownloader) {
                        window.SimpenaisNativeDownloader.onBlobError(e.toString());
                    }
                }
            })();
        """.trimIndent()

        webView.evaluateJavascript(jsScript, null)
    }

    /**
     * Menampilkan notifikasi Android untuk berkas yang disimpan di Uri tujuan
     */
    private fun showDownloadNotificationForUri(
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
                Intent.createChooser(openIntent, "Buka Berkas Laporan"),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val notification = NotificationCompat.Builder(context, DOWNLOAD_CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_stat_penagaya)
                .setColor(0xFF027F75.toInt())
                .setContentTitle("Laporan Selesai Diunduh")
                .setContentText(fileName)
                .setStyle(NotificationCompat.BigTextStyle().bigText("$fileName\nTersimpan di lokasi yang Anda pilih. Ketuk untuk membuka."))
                .setContentIntent(pendingIntent)
                .setAutoCancel(true)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .build()

            val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.notify(fileName.hashCode(), notification)
        } catch (e: Exception) {
            Log.w(TAG, "Gagal menampilkan notifikasi: ${e.message}")
        }
    }

    /**
     * Memecahkan nama berkas dari Content-Disposition, URL, atau MIME Type.
     * Secara bawaan mendukung format laporan e-PA (.docx, .pdf, atau .xlsx).
     */
    fun resolveFileName(
        url: String,
        contentDisposition: String?,
        mimeType: String?,
        fallbackExt: String = ".docx"
    ): String {
        var extractedName: String? = null

        // 1. Coba ekstrak nama berkas dari Content-Disposition jika disediakan server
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

        // 2. Coba ekstrak dari URL path jika memiliki nama berkas dengan ekstensi yang valid
        val knownExts = listOf(".docx", ".doc", ".pdf", ".xlsx", ".xls", ".zip", ".csv", ".jpg", ".png")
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

        // 3. Tentukan ekstensi
        val targetExt = if (fallbackExt.isNotBlank()) {
            fallbackExt
        } else if (url.contains("excel", ignoreCase = true) || mimeType?.contains("excel", ignoreCase = true) == true) {
            ".xlsx"
        } else if (url.contains("pdf", ignoreCase = true) || mimeType?.contains("pdf", ignoreCase = true) == true) {
            ".pdf"
        } else {
            ".docx"
        }

        // 4. Jika ada nama berkas yang diekstrak, bersihkan dan buang ekstensi .bin
        if (!extractedName.isNullOrBlank()) {
            var clean = extractedName!!
            // Hapus akhiran .bin jika ada
            if (clean.lowercase(Locale.getDefault()).endsWith(".bin")) {
                clean = clean.substring(0, clean.length - 4).trim()
            }
            // Hapus nama generic bawaan Android/browser
            if (clean.equals("downloadfile", ignoreCase = true) || clean.isBlank()) {
                clean = ""
            }
            // Periksa jika nama berkas hanya berupa UUID sistem
            val uuidRegex = Regex("""^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$""")
            if (uuidRegex.matches(clean)) {
                clean = ""
            }

            if (clean.isNotBlank()) {
                val hasValidExt = knownExts.any { clean.lowercase(Locale.getDefault()).endsWith(it) }
                return if (hasValidExt) clean else "$clean$targetExt"
            }
        }

        // 5. Fallback ke nama resmi laporan e-PA dengan stempel waktu
        val timeStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
        return "Laporan_ePA_$timeStamp$targetExt"
    }

    private fun sanitizeFileName(fileName: String): String {
        var clean = fileName.replace(Regex("""[\\/:*?"<>|\r\n\t]"""), "_").trim()
        if (clean.startsWith("\"") && clean.endsWith("\"") && clean.length > 2) {
            clean = clean.substring(1, clean.length - 1)
        }
        return if (clean.isBlank()) "Laporan_ePA.pdf" else clean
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
                "pdf" -> return "application/pdf"
                "xlsx" -> return "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
                "xls" -> return "application/vnd.ms-excel"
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
        return "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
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
}

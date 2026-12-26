package com.penagaya.util

import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.Base64
import android.util.Log
import android.webkit.CookieManager
import android.webkit.URLUtil
import android.webkit.WebView
import android.widget.Toast
import androidx.core.app.NotificationCompat
import com.penagaya.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.SecureRandom
import java.security.cert.X509Certificate
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.net.ssl.HttpsURLConnection
import javax.net.ssl.SSLContext
import javax.net.ssl.TrustManager
import javax.net.ssl.X509TrustManager

object Pi7Downloader {

    private const val TAG = "Pi7Downloader"
    private const val DOWNLOAD_CHANNEL_ID = "pi7_download_channel"
    private const val DOWNLOAD_CHANNEL_NAME = "Unduhan Pi7 Image Tool"

    private var pendingBlobCallback: ((PreparedDownload) -> Unit)? = null
    private var pendingBlobErrorCallback: ((String) -> Unit)? = null

    data class PreparedDownload(
        val tempFile: File,
        val fileName: String,
        val mimeType: String
    )

    fun createDownloadNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                DOWNLOAD_CHANNEL_ID,
                DOWNLOAD_CHANNEL_NAME,
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Notifikasi berkas yang diunduh dari Pi7 Image Tool"
                enableLights(true)
                setShowBadge(true)
            }
            val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.createNotificationChannel(channel)
        }
    }

    /**
     * Mendeteksi tipe berkas sebenarnya dari Magic Bytes atau MIME type
     * Mengembalikan Pair(MIME type, ekstensi file tanpa titik)
     */
    fun detectActualFileType(
        bytes: ByteArray,
        suggestedMime: String? = null,
        suggestedName: String? = null
    ): Pair<String, String> {
        val len = bytes.size
        if (len >= 4) {
            // ZIP Magic Bytes: PK\x03\x04
            if (bytes[0] == 0x50.toByte() && bytes[1] == 0x4B.toByte() && bytes[2] == 0x03.toByte() && bytes[3] == 0x04.toByte()) {
                return Pair("application/zip", "zip")
            }

            // PNG Magic Bytes: \x89PNG
            if (bytes[0] == 0x89.toByte() && bytes[1] == 0x50.toByte() && bytes[2] == 0x4E.toByte() && bytes[3] == 0x47.toByte()) {
                return Pair("image/png", "png")
            }

            // JPEG Magic Bytes: \xFF\xD8\xFF
            if (bytes[0] == 0xFF.toByte() && bytes[1] == 0xD8.toByte() && bytes[2] == 0xFF.toByte()) {
                return Pair("image/jpeg", "jpg")
            }

            // PDF Magic Bytes: %PDF
            if (bytes[0] == 0x25.toByte() && bytes[1] == 0x50.toByte() && bytes[2] == 0x44.toByte() && bytes[3] == 0x46.toByte()) {
                return Pair("application/pdf", "pdf")
            }

            // WebP Magic Bytes: RIFF....WEBP
            if (len >= 12 &&
                bytes[0] == 0x52.toByte() && bytes[1] == 0x49.toByte() && bytes[2] == 0x46.toByte() && bytes[3] == 0x46.toByte() &&
                bytes[8] == 0x57.toByte() && bytes[9] == 0x45.toByte() && bytes[10] == 0x42.toByte() && bytes[11] == 0x50.toByte()
            ) {
                return Pair("image/webp", "webp")
            }
        }

        // Fallback jika magic bytes tidak dikenali: gunakan MIME type atau suggested name
        val mimeLower = (suggestedMime ?: "").lowercase(Locale.getDefault())
        val nameLower = (suggestedName ?: "").lowercase(Locale.getDefault())

        if (mimeLower.contains("zip") || nameLower.endsWith(".zip")) {
            return Pair("application/zip", "zip")
        }
        if (mimeLower.contains("png") || nameLower.endsWith(".png")) {
            return Pair("image/png", "png")
        }
        if (mimeLower.contains("webp") || nameLower.endsWith(".webp")) {
            return Pair("image/webp", "webp")
        }
        if (mimeLower.contains("pdf") || nameLower.endsWith(".pdf")) {
            return Pair("application/pdf", "pdf")
        }
        if (mimeLower.contains("jpeg") || mimeLower.contains("jpg") || nameLower.endsWith(".jpg") || nameLower.endsWith(".jpeg")) {
            return Pair("image/jpeg", "jpg")
        }

        return Pair("image/jpeg", "jpg")
    }

    /**
     * Memformat nama berkas yang bersih dan berekstensi tepat
     */
    fun sanitizeAndFormatFileName(
        rawSuggested: String?,
        actualExt: String,
        prefix: String = "Pi7_Image"
    ): String {
        val timeStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
        val cleanInput = rawSuggested?.trim() ?: ""

        if (cleanInput.isNotBlank() &&
            !cleanInput.equals("downloadfile", ignoreCase = true) &&
            !cleanInput.endsWith(".bin", ignoreCase = true)
        ) {
            val nameWithoutExt = if (cleanInput.contains(".")) cleanInput.substringBeforeLast(".") else cleanInput
            val existingExt = if (cleanInput.contains(".")) cleanInput.substringAfterLast(".").lowercase(Locale.getDefault()) else ""

            val safeBaseName = nameWithoutExt.replace(Regex("""[\\/:*?"<>|\r\n\t]"""), "_").trim()
            if (safeBaseName.isNotBlank()) {
                val finalExt = if (existingExt.isBlank() || existingExt == "bin" || (existingExt == "jpg" && actualExt != "jpg")) {
                    actualExt
                } else {
                    existingExt
                }
                return "$safeBaseName.$finalExt"
            }
        }

        return "${prefix}_$timeStamp.$actualExt"
    }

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
        val trimmed = url.trim()

        if (trimmed.startsWith("blob:")) {
            extractBlobDownload(
                context = context,
                blobUrl = trimmed,
                contentDisposition = contentDisposition,
                webView = webView,
                onSuccess = onPrepared,
                onError = onError
            )
            return
        }

        if (trimmed.startsWith("data:")) {
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val prepared = extractDataUriDownload(context, trimmed, contentDisposition)
                    withContext(Dispatchers.Main) {
                        onPrepared(prepared)
                    }
                } catch (e: Exception) {
                    withContext(Dispatchers.Main) {
                        onError("Gagal mengolah data gambar: ${e.message}")
                    }
                }
            }
            return
        }

        // Standard HTTP / HTTPS Download
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val prepared = downloadToTempFile(
                    context = context,
                    url = trimmed,
                    userAgent = userAgent,
                    contentDisposition = contentDisposition,
                    mimeType = mimeType
                )
                withContext(Dispatchers.Main) {
                    onPrepared(prepared)
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error downloading Pi7 file: ${e.message}", e)
                withContext(Dispatchers.Main) {
                    onError("Gagal mengunduh berkas: ${e.message}")
                }
            }
        }
    }

    private fun extractDataUriDownload(
        context: Context,
        dataUri: String,
        contentDisposition: String? = null
    ): PreparedDownload {
        val commaIndex = dataUri.indexOf(',')
        if (commaIndex == -1) throw IllegalArgumentException("Format data URI tidak valid")

        val header = dataUri.substring(0, commaIndex)
        val dataPart = dataUri.substring(commaIndex + 1)

        val headerMime = if (header.contains(";")) {
            header.substringAfter("data:").substringBefore(";")
        } else {
            "image/jpeg"
        }

        val bytes = Base64.decode(dataPart, Base64.DEFAULT)
        val (actualMime, actualExt) = detectActualFileType(bytes, headerMime, contentDisposition)

        val rawName = if (!contentDisposition.isNullOrBlank()) {
            URLUtil.guessFileName("", contentDisposition, actualMime)
        } else null

        val fileName = sanitizeAndFormatFileName(rawName, actualExt)
        val tempFile = File.createTempFile("pi7_data_", ".$actualExt", context.cacheDir)
        FileOutputStream(tempFile).use { it.write(bytes) }

        return PreparedDownload(tempFile, fileName, actualMime)
    }

    private fun downloadToTempFile(
        context: Context,
        url: String,
        userAgent: String?,
        contentDisposition: String?,
        mimeType: String?
    ): PreparedDownload {
        var currentUrl = url
        var connection: HttpURLConnection? = null
        var redirectCount = 0
        val maxRedirects = 6
        val cookieManager = CookieManager.getInstance()

        while (redirectCount < maxRedirects) {
            val u = URL(currentUrl)
            connection = (u.openConnection() as HttpURLConnection).apply {
                connectTimeout = 30000
                readTimeout = 30000
                instanceFollowRedirects = false

                if (!userAgent.isNullOrBlank()) {
                    setRequestProperty("User-Agent", userAgent)
                }
                val cookies = cookieManager.getCookie(currentUrl)
                if (!cookies.isNullOrBlank()) {
                    setRequestProperty("Cookie", cookies)
                }
                setRequestProperty("Referer", "https://image.pi7.org/")
                setRequestProperty("Accept", "*/*")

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
                throw java.io.IOException("Server merespon dengan kode: $responseCode")
            }

            break
        }

        if (connection == null) {
            throw java.io.IOException("Gagal membuat koneksi unduhan ke server")
        }

        val finalDisposition = contentDisposition ?: connection.getHeaderField("Content-Disposition")
        val serverMime = mimeType?.takeIf { it.isNotBlank() && it != "*/*" }
            ?: connection.contentType?.substringBefore(";")?.trim()

        val tempFile = File.createTempFile("pi7_dl_", ".tmp", context.cacheDir)
        connection.inputStream.use { input ->
            FileOutputStream(tempFile).use { output ->
                input.copyTo(output)
            }
        }

        val sampleBytes = ByteArray(2048)
        val readLen = tempFile.inputStream().use { it.read(sampleBytes) }
        val actualBytes = if (readLen > 0) sampleBytes.copyOf(readLen) else ByteArray(0)

        val (actualMime, actualExt) = detectActualFileType(actualBytes, serverMime, finalDisposition)
        val guessedName = URLUtil.guessFileName(currentUrl, finalDisposition, actualMime)
        val fileName = sanitizeAndFormatFileName(guessedName, actualExt)

        return PreparedDownload(tempFile, fileName, actualMime)
    }

    private fun extractBlobDownload(
        context: Context,
        blobUrl: String,
        contentDisposition: String? = null,
        webView: WebView?,
        onSuccess: (PreparedDownload) -> Unit,
        onError: (String) -> Unit
    ) {
        if (webView == null) {
            onError("WebView tidak aktif untuk mengunduh blob")
            return
        }

        pendingBlobCallback = onSuccess
        pendingBlobErrorCallback = onError

        val defaultName = if (!contentDisposition.isNullOrBlank()) {
            URLUtil.guessFileName("", contentDisposition, "image/jpeg").takeIf {
                it.isNotBlank() && it != "downloadfile" && !it.endsWith(".bin")
            }
        } else null
            ?: run {
                val timeStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
                "Pi7_Image_$timeStamp.jpg"
            }

        val jsCode = """
            (function() {
                try {
                    var xhr = new XMLHttpRequest();
                    xhr.open('GET', '$blobUrl', true);
                    xhr.responseType = 'blob';
                    xhr.onload = function(e) {
                        if (this.status == 200 || this.status == 0) {
                            var blob = this.response;
                            var reader = new FileReader();
                            reader.readAsDataURL(blob);
                            reader.onloadend = function() {
                                var base64data = reader.result;
                                if (window.Pi7NativeDownloader) {
                                    window.Pi7NativeDownloader.onBlobExtracted(base64data, '$defaultName');
                                } else if (window.WebBlobBridge) {
                                    window.WebBlobBridge.onBlobExtracted(base64data, '$defaultName');
                                }
                            };
                        } else {
                            if (window.Pi7NativeDownloader) {
                                window.Pi7NativeDownloader.onBlobError('Gagal membaca blob: HTTP ' + this.status);
                            } else if (window.WebBlobBridge) {
                                window.WebBlobBridge.onBlobError('Gagal membaca blob: HTTP ' + this.status);
                            }
                        }
                    };
                    xhr.onerror = function() {
                        if (window.Pi7NativeDownloader) {
                            window.Pi7NativeDownloader.onBlobError('Gagal mengunduh berkas blob');
                        } else if (window.WebBlobBridge) {
                            window.WebBlobBridge.onBlobError('Gagal mengunduh berkas blob');
                        }
                    };
                    xhr.send();
                } catch(e) {
                    if (window.Pi7NativeDownloader) {
                        window.Pi7NativeDownloader.onBlobError(e.toString());
                    } else if (window.WebBlobBridge) {
                        window.WebBlobBridge.onBlobError(e.toString());
                    }
                }
            })();
        """.trimIndent()

        Handler(Looper.getMainLooper()).post {
            webView.evaluateJavascript(jsCode, null)
        }
    }

    fun handlePendingBlobExtracted(context: Context, base64Data: String, suggestedFileName: String) {
        val callback = pendingBlobCallback
        val errorCallback = pendingBlobErrorCallback
        pendingBlobCallback = null
        pendingBlobErrorCallback = null

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val commaIndex = base64Data.indexOf(',')
                val rawData = if (commaIndex != -1) base64Data.substring(commaIndex + 1) else base64Data
                val headerMime = if (commaIndex != -1 && base64Data.startsWith("data:")) {
                    base64Data.substringAfter("data:").substringBefore(";")
                } else {
                    "image/jpeg"
                }

                val bytes = Base64.decode(rawData, Base64.DEFAULT)
                val (actualMime, actualExt) = detectActualFileType(bytes, headerMime, suggestedFileName)
                val cleanFileName = sanitizeAndFormatFileName(suggestedFileName, actualExt)

                val tempFile = File.createTempFile("pi7_blob_", ".$actualExt", context.cacheDir)
                FileOutputStream(tempFile).use { it.write(bytes) }

                val prepared = PreparedDownload(tempFile, cleanFileName, actualMime)
                withContext(Dispatchers.Main) {
                    if (callback != null) {
                        callback.invoke(prepared)
                    } else {
                        tempFile.delete()
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error handling blob extraction", e)
                withContext(Dispatchers.Main) {
                    errorCallback?.invoke("Gagal menyimpan berkas blob: ${e.message}")
                }
            }
        }
    }

    fun handlePendingBlobError(errorMsg: String) {
        val errorCallback = pendingBlobErrorCallback
        pendingBlobCallback = null
        pendingBlobErrorCallback = null
        Handler(Looper.getMainLooper()).post {
            errorCallback?.invoke(errorMsg)
        }
    }

    fun savePreparedDownloadToUri(
        context: Context,
        prepared: PreparedDownload,
        targetUri: Uri
    ) {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                context.contentResolver.openOutputStream(targetUri)?.use { output ->
                    prepared.tempFile.inputStream().use { input ->
                        input.copyTo(output)
                    }
                }
                prepared.tempFile.delete()

                withContext(Dispatchers.Main) {
                    Toast.makeText(context, "Berkas berhasil disimpan: ${prepared.fileName}", Toast.LENGTH_LONG).show()
                    showDownloadNotification(context, prepared.fileName, targetUri, prepared.mimeType)
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error writing download to URI", e)
                prepared.tempFile.delete()
                withContext(Dispatchers.Main) {
                    Toast.makeText(context, "Gagal menyimpan berkas: ${e.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    private fun showDownloadNotification(
        context: Context,
        fileName: String,
        uri: Uri,
        mimeType: String
    ) {
        createDownloadNotificationChannel(context)

        val openIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, mimeType)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

        val pendingIntent = PendingIntent.getActivity(
            context,
            System.currentTimeMillis().toInt(),
            Intent.createChooser(openIntent, "Buka Berkas").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, DOWNLOAD_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_penagaya)
            .setColor(0xFF027F75.toInt())
            .setContentTitle("Unduhan Selesai")
            .setContentText(fileName)
            .setStyle(NotificationCompat.BigTextStyle().bigText("$fileName\nBerkas telah berhasil disimpan di lokasi yang Anda pilih."))
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()

        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.notify((System.currentTimeMillis() % 10000).toInt(), notification)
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

package com.penagaya.util

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import android.webkit.MimeTypeMap
import androidx.core.content.FileProvider
import java.io.File

/**
 * Menyalin dokumen (PDF, DOCX, dll.) yang dipilih untuk unggahan e-PA ke cache aplikasi.
 *
 * URI dari Google Drive / penyedia cloud (content://com.google.android.apps.docs.storage/...)
 * sering tidak bisa dibaca langsung oleh WebView: izin bacanya sementara, dan file belum
 * tentu sudah diunduh ke perangkat. Foto sudah aman karena EpaPhotoCompressor membuat
 * salinan lokal; kelas ini melakukan hal yang sama untuk dokumen, dengan tetap menjaga
 * nama berkas asli beserta ekstensinya agar validasi format di halaman e-PA lolos.
 */
object EpaDocumentCopier {
    private const val DIR_NAME = "epa_document_uploads"
    private const val MAX_AGE_MS = 24L * 60 * 60 * 1000

    fun copyToCache(context: Context, source: Uri): Uri? {
        return try {
            val resolver = context.contentResolver
            val mimeType = resolver.getType(source)
            val fileName = buildFileName(queryDisplayName(context, source), mimeType)

            val directory = File(context.cacheDir, DIR_NAME).apply { mkdirs() }
            cleanupOldFiles(directory)

            // Subfolder unik agar nama asli dapat dipertahankan tanpa bentrok
            val targetDir = File(directory, System.currentTimeMillis().toString()).apply { mkdirs() }
            val target = File(targetDir, fileName)

            val input = resolver.openInputStream(source) ?: return null
            input.use { stream ->
                target.outputStream().use { out -> stream.copyTo(out) }
            }
            if (target.length() <= 0L) {
                target.delete()
                return null
            }

            FileProvider.getUriForFile(context, "${context.packageName}.provider", target)
        } catch (e: Exception) {
            null
        }
    }

    private fun queryDisplayName(context: Context, uri: Uri): String? = try {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (index >= 0) cursor.getString(index) else null
                } else null
            }
    } catch (_: Exception) {
        null
    } ?: uri.lastPathSegment?.substringAfterLast('/')

    private fun buildFileName(displayName: String?, mimeType: String?): String {
        val safeName = displayName
            ?.replace(Regex("[\\\\/:*?\"<>|\\n\\r]"), "_")
            ?.trim()
            ?.takeIf { it.isNotEmpty() }
            ?: "dokumen_${System.currentTimeMillis()}"

        val extension = mimeType?.let { MimeTypeMap.getSingleton().getExtensionFromMimeType(it) }
            ?: if (mimeType == "application/pdf") "pdf" else null

        return if (extension != null && !safeName.endsWith(".$extension", ignoreCase = true)) {
            "$safeName.$extension"
        } else safeName
    }

    private fun cleanupOldFiles(directory: File) {
        val now = System.currentTimeMillis()
        directory.listFiles()?.forEach { child ->
            if (now - child.lastModified() > MAX_AGE_MS) child.deleteRecursively()
        }
    }
}

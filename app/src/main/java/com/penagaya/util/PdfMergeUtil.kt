package com.penagaya.util

import android.content.Context
import android.net.Uri
import android.util.Log
import com.itextpdf.kernel.pdf.PdfDocument
import com.itextpdf.kernel.pdf.PdfReader
import com.itextpdf.kernel.pdf.PdfWriter
import com.itextpdf.kernel.pdf.WriterProperties
import java.io.InputStream
import java.io.OutputStream
import java.io.IOException
import java.io.ByteArrayInputStream
import com.itextpdf.kernel.utils.DefaultSafeXmlParserFactory
import com.itextpdf.kernel.utils.XmlProcessorCreator
import javax.xml.parsers.DocumentBuilderFactory

object PdfMergeUtil {

    /**
     * Merge multiple PDF files into one PDF
     * @param pdfUris List of PDF file URIs to merge
     * @param outputStream Output stream to write merged PDF
     * @param compress If true, compress the merged PDF
     */
    /**
     * Merge multiple PDF files into one PDF
     * @param pdfUris List of PDF file URIs to merge
     * @param outputStream Output stream to write merged PDF
     * @param compress If true, compress the merged PDF
     * @return List of filenames that failed to merge (empty if all successful)
     */
    /**
     * Merge multiple PDF files into one PDF
     * @param pdfUris List of PDF file URIs to merge
     * @param outputStream Output stream to write merged PDF
     * @param compress If true, compress the merged PDF
     * @return List of filenames that failed to merge (empty if all successful)
     */
    fun mergePdfs(
        context: Context,
        pdfUris: List<Uri>,
        outputStream: OutputStream,
        compress: Boolean = false
    ): List<String> {
        // Configure safe XML parser factory via reflection to avoid UnsupportedOperationException
        // The setter might not be available in all versions, so we try to set the field directly
        try {
            val creatorClass = Class.forName("com.itextpdf.kernel.utils.XmlProcessorCreator")
            val customFactory = CustomSafeXmlParserFactory()
            
            val fields = creatorClass.declaredFields
            var found = false
            for (field in fields) {
                if (java.lang.reflect.Modifier.isStatic(field.modifiers)) {
                    // Check if the field type is compatible with our custom factory
                    // We look for a field that can hold our CustomSafeXmlParserFactory (which extends DefaultSafeXmlParserFactory)
                    if (field.type.isAssignableFrom(customFactory.javaClass)) {
                        field.isAccessible = true
                        field.set(null, customFactory)
                        Log.d("PdfMergeUtil", "Successfully injected custom SafeXmlParserFactory into field: ${field.name}")
                        found = true
                        break
                    }
                }
            }
            
            if (!found) {
                Log.w("PdfMergeUtil", "Could not find a suitable static field in XmlProcessorCreator to inject custom factory.")
                // Log available fields for debugging
                for (field in fields) {
                    Log.d("PdfMergeUtil", "Field: ${field.name} Type: ${field.type.name}")
                }
            }
        } catch (e: Exception) {
            Log.e("PdfMergeUtil", "Failed to set custom XML parser factory", e)
        }

        if (pdfUris.isEmpty()) {
            throw IOException("Tidak ada file PDF yang dipilih")
        }

        var writer: PdfWriter? = null
        var mergedPdf: PdfDocument? = null
        var merger: com.itextpdf.kernel.utils.PdfMerger? = null
        val failedFiles = mutableListOf<String>()
        val tempFiles = mutableListOf<java.io.File>()
        var tempMergedFile: java.io.File? = null

        try {
            Log.d("PdfMergeUtil", "Starting PDF merge with ${pdfUris.size} files, compress: $compress")

            // Create a temporary file for the initial merge
            tempMergedFile = java.io.File.createTempFile("merged_temp", ".pdf", context.cacheDir)
            tempFiles.add(tempMergedFile)

            // Create writer for the temp file
            val writerProperties = WriterProperties()
            // Use standard compression for the intermediate step
            writer = PdfWriter(tempMergedFile.absolutePath, writerProperties)
            
            mergedPdf = PdfDocument(writer)
            mergedPdf.initializeOutlines()
            
            // Remove metadata to save space
            mergedPdf.catalog.remove(com.itextpdf.kernel.pdf.PdfName.Metadata)
            
            merger = com.itextpdf.kernel.utils.PdfMerger(mergedPdf)
            merger.setCloseSourceDocuments(true)

            // Process each PDF file
            for ((index, uri) in pdfUris.withIndex()) {
                var sourcePdf: PdfDocument? = null
                var reader: PdfReader? = null
                val fileName = try {
                    var name = uri.lastPathSegment ?: "File ${index + 1}"
                    if (name.contains(":")) name = name.substringAfterLast(":")
                    name
                } catch (e: Exception) {
                    "File ${index + 1}"
                }
                
                try {
                    Log.d("PdfMergeUtil", "Processing PDF ${index + 1}/${pdfUris.size}: $fileName")
                    
                    val tempFile = java.io.File.createTempFile("merge_temp_${index}", ".pdf", context.cacheDir)
                    tempFiles.add(tempFile)
                    
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        java.io.FileOutputStream(tempFile).use { output ->
                            input.copyTo(output)
                        }
                    } ?: throw IOException("Tidak dapat membuka file PDF")
                    
                    if (tempFile.length() == 0L) throw IOException("File kosong")
                    
                    val readerProperties = com.itextpdf.kernel.pdf.ReaderProperties()
                    reader = PdfReader(tempFile.absolutePath, readerProperties)
                    reader.setUnethicalReading(true) 
                    
                    sourcePdf = PdfDocument(reader)
                    val pageCount = sourcePdf.numberOfPages
                    
                    Log.d("PdfMergeUtil", "PDF $fileName has $pageCount pages")
                    
                    merger.merge(sourcePdf, 1, pageCount)
                    
                    sourcePdf = null
                    Log.d("PdfMergeUtil", "Successfully merged $fileName")
                    
                } catch (e: Exception) {
                    Log.e("PdfMergeUtil", "Error processing PDF $fileName: ${e.message}", e)
                    failedFiles.add("$fileName (${e.message})")
                    try { sourcePdf?.close() } catch (_: Exception) {}
                }
            }

            // Close merged PDF to flush to temp file
            Log.d("PdfMergeUtil", "Closing intermediate merged PDF...")
            mergedPdf.close()
            mergedPdf = null
            writer = null // Writer is closed by mergedPdf.close()

            // Now, if compression is requested, optimize the temp file and write to outputStream
            // If not, just copy the temp file to outputStream
            if (compress) {
                Log.d("PdfMergeUtil", "Starting aggressive compression/optimization...")
                optimizePdf(tempMergedFile, outputStream)
            } else {
                Log.d("PdfMergeUtil", "No compression requested, copying temp file to output...")
                java.io.FileInputStream(tempMergedFile).use { input ->
                    input.copyTo(outputStream)
                }
            }
            
            outputStream.flush()
            Log.d("PdfMergeUtil", "PDF merge completed. Failed files: ${failedFiles.size}")
            return failedFiles
            
        } catch (e: Exception) {
            Log.e("PdfMergeUtil", "Error merging PDFs: ${e.message}", e)
            try { mergedPdf?.close() } catch (_: Exception) {}
            throw IOException("Gagal menggabungkan PDF: ${e.message}", e)
        } finally {
            // Delete all temporary files
            for (file in tempFiles) {
                try {
                    if (file.exists()) file.delete()
                } catch (e: Exception) {
                    Log.w("PdfMergeUtil", "Failed to delete temp file: ${file.absolutePath}")
                }
            }
        }
    }

    /**
     * Optimizes PDF by re-compressing images and using high compression settings.
     */
    private fun optimizePdf(sourceFile: java.io.File, outputStream: OutputStream) {
        var reader: PdfReader? = null
        var writer: PdfWriter? = null
        var pdfDoc: PdfDocument? = null
        
        try {
            val readerProperties = com.itextpdf.kernel.pdf.ReaderProperties()
            reader = PdfReader(sourceFile.absolutePath, readerProperties)
            reader.setUnethicalReading(true)
            
            val writerProperties = WriterProperties()
            writerProperties.setCompressionLevel(9)
            writerProperties.setFullCompressionMode(true)
            writerProperties.setPdfVersion(com.itextpdf.kernel.pdf.PdfVersion.PDF_1_7)
            
            writer = PdfWriter(outputStream, writerProperties)
            writer.setCloseStream(false) // Don't close the output stream provided by caller
            writer.setSmartMode(true)
            
            pdfDoc = PdfDocument(reader, writer)
            
            // Iterate through all objects to find images and compress them
            val numberOfObjects = pdfDoc.numberOfPdfObjects
            Log.d("PdfMergeUtil", "Optimizing $numberOfObjects objects...")
            
            for (i in 1..numberOfObjects) {
                val obj = pdfDoc.getPdfObject(i)
                if (obj != null && obj.isStream()) {
                    val stream = obj as com.itextpdf.kernel.pdf.PdfStream
                    // Check if it's an image
                    if (com.itextpdf.kernel.pdf.PdfName.Image == stream.getAsName(com.itextpdf.kernel.pdf.PdfName.Subtype)) {
                        try {
                            // Only compress if it's not a mask or simplified image
                            if (!stream.containsKey(com.itextpdf.kernel.pdf.PdfName.ImageMask)) {
                                compressImageStream(stream)
                            }
                        } catch (e: Exception) {
                            Log.w("PdfMergeUtil", "Failed to compress image object $i: ${e.message}")
                        }
                    }
                }
            }
            
            pdfDoc.close()
            Log.d("PdfMergeUtil", "Optimization completed")
            
        } catch (e: Exception) {
            Log.e("PdfMergeUtil", "Error optimizing PDF: ${e.message}", e)
            // If optimization fails, we should probably throw so the user knows, 
            // or we could fallback to copying the sourceFile to outputStream if nothing was written yet.
            // But since we might have written partial data, it's safer to throw.
            throw e
        }
    }

    /**
     * Compresses an image stream by downsampling and converting to JPEG.
     */
    /**
     * Compresses an image stream by downsampling and converting to JPEG.
     */
    private fun compressImageStream(stream: com.itextpdf.kernel.pdf.PdfStream) {
        try {
            val bytes = stream.bytes
            if (bytes == null || bytes.isEmpty()) return
            
            // Attempt to decode
            val options = android.graphics.BitmapFactory.Options()
            options.inJustDecodeBounds = true
            android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
            
            if (options.outWidth > 0 && options.outHeight > 0) {
                // Calculate scale factor to reduce resolution if too large
                // Target max dimension: 1000px (User Requested Tuning)
                val maxDimension = 1000
                var sampleSize = 1
                if (options.outWidth > maxDimension || options.outHeight > maxDimension) {
                    val halfHeight = options.outHeight / 2
                    val halfWidth = options.outWidth / 2
                    while ((halfHeight / sampleSize) >= maxDimension && (halfWidth / sampleSize) >= maxDimension) {
                        sampleSize *= 2
                    }
                }
                
                val decodeOptions = android.graphics.BitmapFactory.Options()
                decodeOptions.inSampleSize = sampleSize
                
                // Decode fully with downsampling
                var bitmap = android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size, decodeOptions)
                
                if (bitmap != null) {
                    // Further scale down if needed (exact resizing)
                    if (bitmap.width > maxDimension || bitmap.height > maxDimension) {
                        val ratio = kotlin.math.min(maxDimension.toFloat() / bitmap.width, maxDimension.toFloat() / bitmap.height)
                        val width = (bitmap.width * ratio).toInt()
                        val height = (bitmap.height * ratio).toInt()
                        val scaledBitmap = android.graphics.Bitmap.createScaledBitmap(bitmap, width, height, true)
                        if (scaledBitmap != bitmap) {
                            bitmap.recycle()
                            bitmap = scaledBitmap
                        }
                    }
                
                    val outputStream = java.io.ByteArrayOutputStream()
                    // Compress to JPEG with 20% quality (User Requested Tuning)
                    bitmap.compress(android.graphics.Bitmap.CompressFormat.JPEG, 20, outputStream)
                    val compressedBytes = outputStream.toByteArray()
                    
                    // If we saved space, replace the stream
                    if (compressedBytes.size < bytes.size) {
                        stream.setData(compressedBytes)
                        stream.put(com.itextpdf.kernel.pdf.PdfName.Filter, com.itextpdf.kernel.pdf.PdfName.DCTDecode)
                        stream.remove(com.itextpdf.kernel.pdf.PdfName.DecodeParms) // Remove previous decode params if any
                        stream.put(com.itextpdf.kernel.pdf.PdfName.BitsPerComponent, com.itextpdf.kernel.pdf.PdfNumber(8))
                        stream.put(com.itextpdf.kernel.pdf.PdfName.ColorSpace, com.itextpdf.kernel.pdf.PdfName.DeviceRGB)
                        stream.put(com.itextpdf.kernel.pdf.PdfName.Width, com.itextpdf.kernel.pdf.PdfNumber(bitmap.width))
                        stream.put(com.itextpdf.kernel.pdf.PdfName.Height, com.itextpdf.kernel.pdf.PdfNumber(bitmap.height))
                        Log.d("PdfMergeUtil", "Compressed image: ${bytes.size} -> ${compressedBytes.size} bytes (Quality 20%, Size ${bitmap.width}x${bitmap.height})")
                    }
                    bitmap.recycle()
                }
            }
        } catch (e: Exception) {
            // If we can't decode/compress, just leave it alone
            Log.d("PdfMergeUtil", "Skipping image compression: ${e.message}")
        }
    }

    /**
     * Compress a single PDF file
     * @param pdfUri URI of the PDF file to compress
     * @param outputStream Output stream to write compressed PDF
     */
    fun compressPdf(
        context: Context,
        pdfUri: Uri,
        outputStream: OutputStream
    ) {
        var writer: PdfWriter? = null
        var compressedPdf: PdfDocument? = null
        var reader: PdfReader? = null
        var sourcePdf: PdfDocument? = null
        var inputStream: InputStream? = null

        try {
            Log.d("PdfMergeUtil", "Starting PDF compression")

            inputStream = context.contentResolver.openInputStream(pdfUri)
                ?: throw IOException("Tidak dapat membuka file PDF")

            // Read the entire PDF into a byte array first
            // This is necessary because PdfReader requires random access
            val pdfBytes = inputStream.readBytes()
            val originalSize = pdfBytes.size
            inputStream.close()
            inputStream = null
            
            Log.d("PdfMergeUtil", "Original PDF size: ${originalSize / 1024} KB")
            
            if (pdfBytes.isEmpty()) {
                throw IOException("File PDF kosong atau tidak valid")
            }
            
            // Validate PDF header
            val header = String(pdfBytes, 0, minOf(8, pdfBytes.size))
            if (!header.startsWith("%PDF-")) {
                throw IOException("File bukan PDF yang valid (header tidak ditemukan)")
            }
            
            // Create PdfReader from byte array using ByteArrayInputStream
            val byteArrayInputStream = ByteArrayInputStream(pdfBytes)
            reader = PdfReader(byteArrayInputStream)
            sourcePdf = PdfDocument(reader)

            // Create writer with maximum compression
            val writerProperties = WriterProperties()
            writerProperties.setCompressionLevel(9)
            writerProperties.setFullCompressionMode(true)
            writerProperties.setPdfVersion(com.itextpdf.kernel.pdf.PdfVersion.PDF_1_7)
            writer = PdfWriter(outputStream, writerProperties)
            // CRITICAL: Don't let writer close the stream - we need to flush it ourselves
            writer.setCloseStream(false)
            
            // Enable smart mode for better compression - removes unused objects
            writer.setSmartMode(true)
            
            compressedPdf = PdfDocument(writer)
            
            Log.d("PdfMergeUtil", "Compressed PDF document created with compression settings")
            Log.d("PdfMergeUtil", "Writer closeStream set to false, smart mode enabled")

            val pageCount = sourcePdf.numberOfPages
            Log.d("PdfMergeUtil", "PDF has $pageCount pages")
            
            if (pageCount == 0) {
                throw IOException("PDF tidak memiliki halaman")
            }

            // Copy pages individually to ensure maximum compression
            // This forces recompression of all content including images
            for (pageNum in 1..pageCount) {
                try {
                    val page = sourcePdf.getPage(pageNum)
                    val copiedPage = page.copyTo(compressedPdf)
                    compressedPdf.addPage(copiedPage)
                    Log.d("PdfMergeUtil", "Copied page $pageNum/$pageCount")
                } catch (e: Exception) {
                    Log.e("PdfMergeUtil", "Error copying page $pageNum: ${e.message}", e)
                    throw IOException("Gagal menyalin halaman $pageNum: ${e.message}", e)
                }
            }
            
            Log.d("PdfMergeUtil", "All $pageCount pages copied successfully")

            // Close source PDF first (no longer needed)
            sourcePdf.close()
            sourcePdf = null
            
            Log.d("PdfMergeUtil", "Source PDF closed, preparing to close compressed PDF...")
            
            // Close compressed PDF - this will finalize the PDF structure and write all data
            // Note: PdfDocument.close() will automatically close the writer
            // But since setCloseStream(false), the outputStream remains open
            Log.d("PdfMergeUtil", "Closing compressed PDF document...")
            compressedPdf.close()
            compressedPdf = null
            
            // IMPORTANT: Don't set writer to null yet - we need to ensure it's closed
            // PdfDocument.close() should have closed it, but let's verify
            try {
                if (writer != null) {
                    // Writer should already be closed by PdfDocument.close()
                    // But we'll try to close it explicitly if needed
                    writer.close()
                }
            } catch (e: Exception) {
                Log.w("PdfMergeUtil", "Writer already closed or error closing: ${e.message}")
            }
            writer = null
            
            Log.d("PdfMergeUtil", "Compressed PDF closed, flushing output stream...")
            
            // CRITICAL: Flush output stream multiple times to ensure all data is written
            // Some streams may need multiple flushes to write all buffered data
            try {
                outputStream.flush()
                outputStream.flush() // Second flush to ensure all data is written
                Log.d("PdfMergeUtil", "Output stream flushed successfully")
            } catch (e: Exception) {
                Log.e("PdfMergeUtil", "Error flushing output stream: ${e.message}", e)
                throw IOException("Gagal menulis data ke file: ${e.message}", e)
            }
            
            Log.d("PdfMergeUtil", "PDF compression completed - Original: ${originalSize / 1024} KB")
            Log.d("PdfMergeUtil", "Compression applied with level 9, full compression mode, and smart mode")

        } catch (e: Exception) {
            Log.e("PdfMergeUtil", "Error compressing PDF: ${e.message}", e)
            Log.e("PdfMergeUtil", "Stack trace:", e)

            // Clean up resources
            try {
                compressedPdf?.close()
            } catch (cleanupException: Exception) {
                Log.e("PdfMergeUtil", "Error closing compressedPdf during cleanup: ${cleanupException.message}", cleanupException)
            }
            try {
                sourcePdf?.close()
            } catch (cleanupException: Exception) {
                Log.e("PdfMergeUtil", "Error closing sourcePdf during cleanup: ${cleanupException.message}", cleanupException)
            }
            try {
                reader?.close()
            } catch (cleanupException: Exception) {
                Log.e("PdfMergeUtil", "Error closing reader during cleanup: ${cleanupException.message}", cleanupException)
            }
            try {
                writer?.close()
            } catch (cleanupException: Exception) {
                Log.e("PdfMergeUtil", "Error closing writer during cleanup: ${cleanupException.message}", cleanupException)
            }

            throw IOException("Gagal mengompres PDF: ${e.message}", e)
        } finally {
            // Ensure all resources are closed
            // Note: Close in reverse order of creation
            // Don't close writer if PdfDocument is still open (it will close writer)
            try {
                if (compressedPdf != null) {
                    compressedPdf.close()
                }
            } catch (e: Exception) {
                Log.e("PdfMergeUtil", "Error closing compressedPdf in finally: ${e.message}", e)
            }
            try {
                sourcePdf?.close()
            } catch (e: Exception) {
                Log.e("PdfMergeUtil", "Error closing sourcePdf in finally: ${e.message}", e)
            }
            try {
                reader?.close()
            } catch (e: Exception) {
                Log.e("PdfMergeUtil", "Error closing reader in finally: ${e.message}", e)
            }
            try {
                // Only close writer if PdfDocument is already closed
                if (compressedPdf == null && writer != null) {
                    writer.close()
                }
            } catch (e: Exception) {
                Log.e("PdfMergeUtil", "Error closing writer in finally: ${e.message}", e)
            }
            try {
                inputStream?.close()
            } catch (e: Exception) {
                Log.e("PdfMergeUtil", "Error closing inputStream in finally: ${e.message}", e)
            }
        }
    }

    /**
     * Copy a file from URI to internal cache to ensure we have access to it
     * This is crucial for files from WhatsApp or other restricted content providers
     */
    fun copyToCache(context: Context, uri: Uri): Uri? {
        try {
            val contentResolver = context.contentResolver
            
            // Get filename
            var fileName = "document_${System.currentTimeMillis()}.pdf"
            try {
                contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val nameIndex = cursor.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                        if (nameIndex != -1) {
                            val originalName = cursor.getString(nameIndex)
                            // Sanitize filename to avoid issues with spaces or special characters
                            // Keep extension if present
                            val extension = if (originalName.contains(".")) originalName.substringAfterLast(".") else "pdf"
                            val nameWithoutExt = if (originalName.contains(".")) originalName.substringBeforeLast(".") else originalName
                            
                            // Replace non-alphanumeric characters with underscore, but keep common safe chars
                            // We want it to look as close to original as possible
                            val sanitizedName = nameWithoutExt.replace("[^a-zA-Z0-9\\-_ ]".toRegex(), "_")
                            fileName = "${sanitizedName}.${extension}"
                        }
                    }
                }
            } catch (e: Exception) {
                Log.w("PdfMergeUtil", "Failed to get filename from URI: ${e.message}")
            }
            
            // Create a dedicated subdirectory for merged files to avoid clutter and collisions
            val cacheDir = java.io.File(context.cacheDir, "pdf_merge_cache")
            if (!cacheDir.exists()) {
                cacheDir.mkdirs()
            }
            
            // Use original filename, but handle duplicates by appending counter if needed
            var cacheFile = java.io.File(cacheDir, fileName)
            var counter = 1
            while (cacheFile.exists()) {
                val nameWithoutExt = if (fileName.contains(".")) fileName.substringBeforeLast(".") else fileName
                val extension = if (fileName.contains(".")) fileName.substringAfterLast(".") else "pdf"
                cacheFile = java.io.File(cacheDir, "${nameWithoutExt}_${counter}.${extension}")
                counter++
            }
            
            // Copy content
            contentResolver.openInputStream(uri)?.use { input ->
                java.io.FileOutputStream(cacheFile).use { output ->
                    input.copyTo(output)
                }
            }
            
            return Uri.fromFile(cacheFile)
        } catch (e: Exception) {
            Log.e("PdfMergeUtil", "Error copying to cache: ${e.message}", e)
            return null
        }
    }
}

class CustomSafeXmlParserFactory : DefaultSafeXmlParserFactory() {
    override fun configureSafeDocumentBuilderFactory(factory: DocumentBuilderFactory) {
        try {
            super.configureSafeDocumentBuilderFactory(factory)
        } catch (e: Exception) {
            // Ignore UnsupportedOperationException for setXIncludeAware
            // This is a known issue on some Android devices/versions where the XML parser
            // does not support this feature, causing iText to crash.
            Log.w("PdfMergeUtil", "Ignored XML parser configuration error: ${e.message}")
        }
    }
}

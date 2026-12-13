package com.penagaya.util

import com.itextpdf.kernel.pdf.PdfDocument
import com.itextpdf.kernel.pdf.PdfWriter
import com.itextpdf.layout.Document
import com.itextpdf.layout.element.Paragraph
import com.itextpdf.layout.element.Table
import com.itextpdf.layout.element.Cell
import com.itextpdf.layout.element.Image
import com.itextpdf.layout.properties.UnitValue
import com.itextpdf.layout.properties.TextAlignment
import com.itextpdf.layout.properties.VerticalAlignment
import com.itextpdf.io.image.ImageDataFactory
import com.itextpdf.kernel.geom.PageSize
import java.io.OutputStream
import java.io.IOException
import com.itextpdf.io.font.constants.StandardFonts
import com.itextpdf.kernel.font.PdfFontFactory
import com.itextpdf.kernel.colors.DeviceGray
import android.util.Log
import android.net.Uri
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import java.io.ByteArrayOutputStream
import kotlin.math.min

object BuktiDukungExporter {

    /**
     * Compress image to ensure it's under 200KB
     * Uses iterative quality reduction if needed
     */
    private fun compressImage(imageBytes: ByteArray): ByteArray {
        try {
            // Decode original image
            val options = BitmapFactory.Options()
            options.inJustDecodeBounds = true
            BitmapFactory.decodeByteArray(imageBytes, 0, imageBytes.size, options)
            
            val originalWidth = options.outWidth
            val originalHeight = options.outHeight
            
            // Calculate target dimensions (max 750x750 for balanced quality/size)
            val maxDimension = 750f
            val scale = min(
                maxDimension / originalWidth,
                maxDimension / originalHeight
            )
            
            val targetWidth = (originalWidth * scale).toInt()
            val targetHeight = (originalHeight * scale).toInt()
            
            // Decode with downsampling
            val decodeOptions = BitmapFactory.Options()
            decodeOptions.inSampleSize = calculateInSampleSize(options, targetWidth, targetHeight)
            val bitmap = BitmapFactory.decodeByteArray(imageBytes, 0, imageBytes.size, decodeOptions)
                ?: return imageBytes
            
            // Scale to exact target dimensions
            val scaledBitmap = Bitmap.createScaledBitmap(bitmap, targetWidth, targetHeight, true)
            if (scaledBitmap != bitmap) {
                bitmap.recycle()
            }
            
            // Compress with iterative quality reduction to stay under 200KB
            val maxSizeBytes = 200 * 1024 // 200KB
            var quality = 90  // Start with higher quality
            var compressedBytes: ByteArray
            
            do {
                val outputStream = ByteArrayOutputStream()
                scaledBitmap.compress(Bitmap.CompressFormat.JPEG, quality, outputStream)
                compressedBytes = outputStream.toByteArray()
                outputStream.close()
                
                if (compressedBytes.size <= maxSizeBytes) {
                    break
                }
                
                quality -= 5  // Smaller quality reduction steps
            } while (quality > 30)  // Don't go below 30% quality
            
            scaledBitmap.recycle()
            
            Log.d("BuktiDukungExporter", "Image compressed from ${imageBytes.size / 1024}KB to ${compressedBytes.size / 1024}KB (quality: $quality)")
            
            return compressedBytes
            
        } catch (e: Exception) {
            Log.e("BuktiDukungExporter", "Error compressing image: ${e.message}", e)
            return imageBytes
        }
    }
    
    /**
     * Calculate sample size for efficient bitmap decoding
     */
    private fun calculateInSampleSize(
        options: BitmapFactory.Options,
        reqWidth: Int,
        reqHeight: Int
    ): Int {
        val height = options.outHeight
        val width = options.outWidth
        var inSampleSize = 1
        
        if (height > reqHeight || width > reqWidth) {
            val halfHeight = height / 2
            val halfWidth = width / 2
            
            while (halfHeight / inSampleSize >= reqHeight && halfWidth / inSampleSize >= reqWidth) {
                inSampleSize *= 2
            }
        }
        
        return inSampleSize
    }

    fun createBuktiDukungPdfToStream(
        context: Context,
        title: String,
        subtitle: String,
        nama: String,
        nip: String,
        jenjangJabatan: String,
        pangkatGolongan: String,
        kelompokBinaan: String,
        alamat: String,
        hariTanggal: String,
        waktu: String,
        materi: String,
        keterangan: String,
        kepalaKuaName: String,
        kepalaKuaNip: String,
        penyuluhName: String,
        penyuluhNip: String,
        lokasi: String,
        tanggal: String,
        imageUri: Uri?,
        atasanSignatureFile: java.io.File? = null,
        pegawaiSignatureFile: java.io.File? = null,
        outputStream: OutputStream
    ) {
        var writer: PdfWriter? = null
        var pdf: PdfDocument? = null
        var document: Document? = null
        
        try {
            Log.d("BuktiDukungExporter", "Starting Bukti Dukung PDF creation...")
            
            outputStream.flush()
            
            writer = PdfWriter(outputStream)
            writer.setCloseStream(false)
            writer.setCompressionLevel(9)
            
            pdf = PdfDocument(writer)
            document = Document(pdf, PageSize.A4)
            document.setMargins(30f, 30f, 30f, 30f)

            val boldFont = PdfFontFactory.createFont(StandardFonts.HELVETICA_BOLD)
            val normalFont = PdfFontFactory.createFont(StandardFonts.HELVETICA)
            
            // Header
            val headerTitle = Paragraph(title)
                .setFont(boldFont)
                .setFontSize(11f)
                .setTextAlignment(TextAlignment.CENTER)
            document.add(headerTitle)

            if (subtitle.isNotEmpty()) {
                val headerSubtitle = Paragraph(subtitle)
                    .setFont(normalFont) // or bold if preferred, usually subtitle is normal or bold
                    .setFont(boldFont)
                    .setFontSize(10f)
                    .setTextAlignment(TextAlignment.CENTER)
                document.add(headerSubtitle)
            }
            
            document.add(Paragraph("").setMarginBottom(8f)) // Spacer
            
            // Main content table: 2 columns (50% each)
            val mainTable = Table(UnitValue.createPercentArray(floatArrayOf(50f, 50f))).useAllAvailableWidth()
            mainTable.setMarginBottom(10f)
            
            // Left column: Form fields
            val leftCell = Cell()
                .setBorder(com.itextpdf.layout.borders.Border.NO_BORDER)
                .setPaddingRight(8f)
                .setVerticalAlignment(VerticalAlignment.TOP)
            
            val titleLeft = Paragraph("PELAKSANAAN KEGIATAN")
                .setFont(boldFont)
                .setFontSize(10f)
                .setMarginBottom(8f)
            leftCell.add(titleLeft)
            
            // Form fields table
            val formTable = Table(UnitValue.createPercentArray(floatArrayOf(35f, 65f))).useAllAvailableWidth()
            
            // Helper function to add form field
            fun addFormField(label: String, value: String) {
                val labelCell = Cell()
                    .add(Paragraph(label).setFont(boldFont).setFontSize(9f))
                    .setVerticalAlignment(VerticalAlignment.TOP)
                    .setPaddingBottom(4f)
                val valueCell = Cell()
                    .add(Paragraph("$value").setFont(normalFont).setFontSize(9f))
                    .setVerticalAlignment(VerticalAlignment.TOP)
                    .setPaddingBottom(4f)
                formTable.addCell(labelCell)
                formTable.addCell(valueCell)
            }
            
            addFormField("Nama", nama)
            addFormField("NIP", nip)
            addFormField("Jabatan", jenjangJabatan)
            addFormField("Pangkat/Golongan", pangkatGolongan)
            addFormField("Sasaran/Binaan", kelompokBinaan)
            addFormField("Alamat", alamat)
            addFormField("Hari/Tanggal", hariTanggal)
            addFormField("Waktu", waktu)
            addFormField("Materi/Tema", materi)
            addFormField("Keterangan", keterangan)
            
            leftCell.add(formTable)
            
            mainTable.addCell(leftCell)
            
            // Right column: Photo placeholder
            val rightCell = Cell()
                .setBorder(com.itextpdf.layout.borders.Border.NO_BORDER)
                .setPaddingLeft(8f)
                .setVerticalAlignment(VerticalAlignment.TOP)
            
            val photoTitle = Paragraph("DOKUMENTASI KEGIATAN")
                .setFont(boldFont)
                .setFontSize(10f)
                .setTextAlignment(TextAlignment.CENTER)
                .setMarginBottom(8f)
            rightCell.add(photoTitle)
            
            // Try to add image if provided
            if (imageUri != null) {
                try {
                    val inputStream = context.contentResolver.openInputStream(imageUri)
                    if (inputStream != null) {
                        try {
                            val imageBytes = inputStream.readBytes()
                            inputStream.close()
                            
                            if (imageBytes.isNotEmpty()) {
                                // Compress image to reduce PDF size
                                val compressedBytes = compressImage(imageBytes)
                                
                                val pdfImageData = ImageDataFactory.create(compressedBytes)
                                val pdfImage = Image(pdfImageData)
                                val maxWidth = PageSize.A4.width / 2 - 60f
                                val maxHeight = 280f // Kurangi max height agar foto memanjang tetap muat 1 halaman
                                pdfImage.scaleToFit(maxWidth, maxHeight)
                                pdfImage.setHorizontalAlignment(com.itextpdf.layout.properties.HorizontalAlignment.CENTER)
                                rightCell.add(pdfImage)
                            } else {
                                throw Exception("Image bytes empty")
                            }
                        } catch (e: Exception) {
                            inputStream.close()
                            throw e
                        }
                    } else {
                        throw Exception("Could not open input stream")
                    }
                } catch (e: Exception) {
                    Log.w("BuktiDukungExporter", "Failed to load image: ${e.message}", e)
                    // Placeholder box if image cannot be loaded
                    val placeholder = Paragraph("[Foto Kegiatan]")
                        .setFont(normalFont)
                        .setFontSize(9f)
                        .setTextAlignment(TextAlignment.CENTER)
                        .setPadding(60f)
                        .setBorder(com.itextpdf.layout.borders.SolidBorder(DeviceGray(0.5f), 1f))
                    rightCell.add(placeholder)
                }
            } else {
                // Placeholder box if no image
                val placeholder = Paragraph("[Foto Kegiatan]")
                    .setFont(normalFont)
                    .setFontSize(9f)
                    .setTextAlignment(TextAlignment.CENTER)
                    .setPadding(60f)
                    .setBorder(com.itextpdf.layout.borders.SolidBorder(DeviceGray(0.5f), 1f))
                rightCell.add(placeholder)
            }
            
            mainTable.addCell(rightCell)
            
            document.add(mainTable)
            
            // Add spacing before signature section
            document.add(Paragraph("").setMarginTop(20f))
            
            // Signature section - aligned horizontally in a 2-column table
            val signatureTable = Table(UnitValue.createPercentArray(floatArrayOf(50f, 50f))).useAllAvailableWidth()
            signatureTable.setBorder(com.itextpdf.layout.borders.Border.NO_BORDER)
            signatureTable.setKeepTogether(true)
            
            // Left signature cell (Kepala KUA)
            val leftSignatureCell = Cell()
                .setBorder(com.itextpdf.layout.borders.Border.NO_BORDER)
                .setPaddingRight(8f)
                .setVerticalAlignment(VerticalAlignment.TOP)
            
            val signatureLeft = Paragraph("Mengetahui Atasan Langsung,")
                .setFont(normalFont)
                .setFontSize(9f)
                .setTextAlignment(TextAlignment.CENTER)
            leftSignatureCell.add(signatureLeft)
            
            val kepalaKuaTitle = Paragraph("Kepala KUA Kec. ${lokasi}")
                .setFont(normalFont)
                .setFontSize(9f)
                .setTextAlignment(TextAlignment.CENTER)
            leftSignatureCell.add(kepalaKuaTitle)
            
            if (atasanSignatureFile != null && atasanSignatureFile.exists()) {
                try {
                    val bytes = atasanSignatureFile.readBytes()
                    val imageData = com.itextpdf.io.image.ImageDataFactory.create(bytes)
                    val img = com.itextpdf.layout.element.Image(imageData)
                    img.scaleToFit(160f, 120f)
                    img.setMarginTop(2f)
                    img.setMarginBottom(2f)
                    val imgPara = Paragraph().add(img).setTextAlignment(TextAlignment.CENTER)
                    leftSignatureCell.add(imgPara)
                } catch (e: Exception) {
                    val kepalaKuaSpace = Paragraph("").setMarginTop(50f)
                    leftSignatureCell.add(kepalaKuaSpace)
                }
            } else {
                val kepalaKuaSpace = Paragraph("").setMarginTop(50f)
                leftSignatureCell.add(kepalaKuaSpace)
            }
            
            val kepalaKuaNamePara = Paragraph(kepalaKuaName)
                .setFont(boldFont)
                .setFontSize(9f)
                .setTextAlignment(TextAlignment.CENTER)
            leftSignatureCell.add(kepalaKuaNamePara)
            
            val kepalaKuaNipPara = Paragraph("NIP. $kepalaKuaNip")
                .setFont(normalFont)
                .setFontSize(9f)
                .setTextAlignment(TextAlignment.CENTER)
            leftSignatureCell.add(kepalaKuaNipPara)
            
            // Right signature cell (Penyuluh)
            val rightSignatureCell = Cell()
                .setBorder(com.itextpdf.layout.borders.Border.NO_BORDER)
                .setPaddingLeft(8f)
                .setVerticalAlignment(VerticalAlignment.TOP)
            
            val penyuluhSignature = Paragraph("$lokasi, $tanggal")
                .setFont(normalFont)
                .setFontSize(9f)
                .setTextAlignment(TextAlignment.CENTER)
            rightSignatureCell.add(penyuluhSignature)
            
            val penyuluhTitle = Paragraph("Penyuluh Agama Islam")
                .setFont(normalFont)
                .setFontSize(9f)
                .setTextAlignment(TextAlignment.CENTER)
            rightSignatureCell.add(penyuluhTitle)
            
            if (pegawaiSignatureFile != null && pegawaiSignatureFile.exists()) {
                try {
                    val bytes = pegawaiSignatureFile.readBytes()
                    val imageData = com.itextpdf.io.image.ImageDataFactory.create(bytes)
                    val img = com.itextpdf.layout.element.Image(imageData)
                    img.scaleToFit(160f, 120f)
                    img.setMarginTop(2f)
                    img.setMarginBottom(2f)
                    val imgPara = Paragraph().add(img).setTextAlignment(TextAlignment.CENTER)
                    rightSignatureCell.add(imgPara)
                } catch (e: Exception) {
                    val penyuluhSpace = Paragraph("").setMarginTop(50f)
                    rightSignatureCell.add(penyuluhSpace)
                }
            } else {
                val penyuluhSpace = Paragraph("").setMarginTop(50f)
                rightSignatureCell.add(penyuluhSpace)
            }
            
            val penyuluhNamePara = Paragraph(penyuluhName)
                .setFont(boldFont)
                .setFontSize(9f)
                .setTextAlignment(TextAlignment.CENTER)
            rightSignatureCell.add(penyuluhNamePara)
            
            val penyuluhNipPara = Paragraph("NIP. $penyuluhNip")
                .setFont(normalFont)
                .setFontSize(9f)
                .setTextAlignment(TextAlignment.CENTER)
            rightSignatureCell.add(penyuluhNipPara)
            
            signatureTable.addCell(leftSignatureCell)
            signatureTable.addCell(rightSignatureCell)
            
            document.add(signatureTable)
            
            Log.d("BuktiDukungExporter", "Bukti Dukung PDF content added successfully")
            
            // Close document first - this finalizes the PDF structure
            // Document.close() automatically closes pdf, which closes writer
            document.close()
            
            // Ensure all data is written to stream
            outputStream.flush()
            
            Log.d("BuktiDukungExporter", "Bukti Dukung PDF export completed successfully")
            
        } catch (e: Exception) {
            Log.e("BuktiDukungExporter", "Error creating Bukti Dukung PDF: ${e.message}", e)
            e.printStackTrace()
            
            // Clean up resources in case of error
            try {
                document?.close()
            } catch (docCloseException: Exception) {
                Log.e("BuktiDukungExporter", "Error closing document: ${docCloseException.message}", docCloseException)
            }
            try {
                pdf?.close()
            } catch (pdfCloseException: Exception) {
                Log.e("BuktiDukungExporter", "Error closing PDF: ${pdfCloseException.message}", pdfCloseException)
            }
            try {
                writer?.close()
            } catch (writerCloseException: Exception) {
                Log.e("BuktiDukungExporter", "Error closing writer: ${writerCloseException.message}", writerCloseException)
            }
            
            throw IOException("Gagal ekspor Bukti Dukung PDF: ${e.message}", e)
        }
    }
}

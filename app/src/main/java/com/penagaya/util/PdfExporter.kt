package com.penagaya.util

import com.itextpdf.kernel.pdf.PdfDocument
import com.itextpdf.kernel.pdf.PdfWriter
import com.itextpdf.layout.Document
import com.itextpdf.layout.element.Paragraph
import com.itextpdf.layout.element.Table
import com.itextpdf.layout.element.Cell
import com.itextpdf.layout.properties.UnitValue
import com.itextpdf.layout.properties.TextAlignment
import com.itextpdf.layout.properties.VerticalAlignment
import com.penagaya.data.database.entity.Activity
import com.penagaya.data.database.entity.UserProfile
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.io.OutputStream
import com.itextpdf.io.font.constants.StandardFonts
import com.itextpdf.kernel.colors.DeviceGray
import com.itextpdf.kernel.font.PdfFontFactory
import android.util.Log

object PdfExporter {

    fun createPdfToStream(
        userProfile: UserProfile,
        activities: List<Activity>,
        printedOnText: String,
        pejabatKuaName: String,
        pejabatKuaNip: String,
        pejabatKuaJabatan: String,
        lokasi: String,
        tanggal: String,
        penyuluhName: String,
        penyuluhNip: String,
        jabatanPegawai: String,
        atasanSignatureFile: java.io.File? = null,
        pegawaiSignatureFile: java.io.File? = null,
        outputStream: OutputStream
    ) {
        var writer: PdfWriter? = null
        var pdf: PdfDocument? = null
        var document: Document? = null
        
        try {
            Log.d("PdfExporter", "Starting PDF creation...")
            
            // Ensure output stream is ready
            outputStream.flush()
            
            // Create PDF writer with proper error handling
            writer = PdfWriter(outputStream)
            writer.setCloseStream(false) // Don't close the stream automatically
            
            // Set compression for better compatibility
            writer.setCompressionLevel(9)
            
            // Create PDF document
            pdf = PdfDocument(writer)
            
            // Create document with A4 size
            document = Document(pdf, com.itextpdf.kernel.geom.PageSize.A4)
            document.setMargins(36f, 36f, 36f, 36f)

            Log.d("PdfExporter", "PDF document created successfully")

            // Add content to the PDF
            val boldFont = PdfFontFactory.createFont(StandardFonts.HELVETICA_BOLD)
            document.add(Paragraph("Laporan Kerja").setFont(boldFont).setFontSize(18f).setTextAlignment(TextAlignment.CENTER))
            document.add(Paragraph("\n"))
            
            val profileTable = Table(UnitValue.createPercentArray(floatArrayOf(30f, 70f))).useAllAvailableWidth()
            profileTable.addCell(Cell().add(Paragraph("Nama").setFont(boldFont)).setVerticalAlignment(VerticalAlignment.MIDDLE).setPaddingBottom(0f))
            profileTable.addCell(Cell().add(Paragraph(userProfile.name).setFont(boldFont)).setVerticalAlignment(VerticalAlignment.MIDDLE).setPaddingBottom(0f))
            profileTable.addCell(Cell().add(Paragraph("NIP").setFont(boldFont)).setVerticalAlignment(VerticalAlignment.MIDDLE).setPaddingBottom(0f))
            profileTable.addCell(Cell().add(Paragraph(userProfile.nip).setFont(boldFont)).setVerticalAlignment(VerticalAlignment.MIDDLE).setPaddingBottom(0f))
            profileTable.addCell(Cell().add(Paragraph("Jabatan").setFont(boldFont)).setVerticalAlignment(VerticalAlignment.MIDDLE).setPaddingBottom(0f))
            profileTable.addCell(Cell().add(Paragraph(userProfile.position).setFont(boldFont)).setVerticalAlignment(VerticalAlignment.MIDDLE).setPaddingBottom(0f))
            profileTable.addCell(Cell().add(Paragraph("Pangkat").setFont(boldFont)).setVerticalAlignment(VerticalAlignment.MIDDLE).setPaddingBottom(0f))
            profileTable.addCell(Cell().add(Paragraph(userProfile.rank).setFont(boldFont)).setVerticalAlignment(VerticalAlignment.MIDDLE).setPaddingBottom(0f))
            profileTable.addCell(Cell().add(Paragraph("Golongan/Ruang").setFont(boldFont)).setVerticalAlignment(VerticalAlignment.MIDDLE).setPaddingBottom(0f))
            profileTable.addCell(Cell().add(Paragraph(userProfile.group).setFont(boldFont)).setVerticalAlignment(VerticalAlignment.MIDDLE).setPaddingBottom(0f))
            document.add(profileTable)

            val printedOnParagraph = Paragraph(printedOnText)
                .setTextAlignment(TextAlignment.CENTER)
                .setMarginTop(10f)
                .setMarginBottom(10f)
            document.add(printedOnParagraph)

            val table = Table(UnitValue.createPercentArray(floatArrayOf(0.6f, 3.2f, 3.2f, 1.5f))).useAllAvailableWidth()

            val headerCellStyler: (String) -> Cell = { text ->
                Cell().add(Paragraph(text).setFont(boldFont)).setTextAlignment(TextAlignment.CENTER)
            }
            table.addHeaderCell(headerCellStyler("No."))
            table.addHeaderCell(headerCellStyler("Kegiatan"))
            table.addHeaderCell(headerCellStyler("Pekerjaan"))
            table.addHeaderCell(headerCellStyler("Tanggal"))

            activities.forEachIndexed { index, activity ->
                table.addCell(Cell().add(Paragraph((index + 1).toString()))
                    .setTextAlignment(TextAlignment.CENTER)
                    .setPaddingTop(4f)
                    .setPaddingBottom(4f))
                table.addCell(Cell().add(Paragraph(activity.activityName))
                    .setTextAlignment(TextAlignment.CENTER)
                    .setPaddingTop(4f)
                    .setPaddingBottom(4f))
                table.addCell(Cell().add(Paragraph(activity.workDescription))
                    .setTextAlignment(TextAlignment.CENTER)
                    .setPaddingTop(4f)
                    .setPaddingBottom(4f))
                table.addCell(Cell().add(Paragraph(SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date(activity.date))))
                    .setTextAlignment(TextAlignment.CENTER)
                    .setPaddingTop(4f)
                    .setPaddingBottom(4f))
            }
            document.add(table)

            for (i in 1..3) document.add(Paragraph(" "))

            val signatureTable = Table(UnitValue.createPercentArray(floatArrayOf(1f, 1f))).useAllAvailableWidth()
            signatureTable.setBorder(com.itextpdf.layout.borders.Border.NO_BORDER)

            val leftCell = Cell().setBorder(com.itextpdf.layout.borders.Border.NO_BORDER)
            leftCell.add(Paragraph("Mengetahui,").setTextAlignment(TextAlignment.CENTER))
            leftCell.add(Paragraph(pejabatKuaJabatan).setTextAlignment(TextAlignment.CENTER))
            // Insert Atasan signature if available
            if (atasanSignatureFile != null && atasanSignatureFile.exists()) {
                try {
                    val bytes = atasanSignatureFile.readBytes()
                    val imageData = com.itextpdf.io.image.ImageDataFactory.create(bytes)
                    val img = com.itextpdf.layout.element.Image(imageData)
                    img.scaleToFit(160f, 120f)
                    img.setMarginTop(2f)
                    img.setMarginBottom(2f)
                    val imgPara = Paragraph().add(img).setTextAlignment(TextAlignment.CENTER)
                    leftCell.add(imgPara)
                } catch (e: Exception) {
                    leftCell.add(Paragraph("").setMarginBottom(50f))
                }
            } else {
                leftCell.add(Paragraph("").setMarginBottom(50f))
            }

            leftCell.add(Paragraph(pejabatKuaName).setTextAlignment(TextAlignment.CENTER))
            leftCell.add(Paragraph("NIP. $pejabatKuaNip").setTextAlignment(TextAlignment.CENTER))

            val rightCell = Cell().setBorder(com.itextpdf.layout.borders.Border.NO_BORDER)
            rightCell.add(Paragraph("$lokasi, $tanggal").setTextAlignment(TextAlignment.CENTER))
            rightCell.add(Paragraph(jabatanPegawai).setTextAlignment(TextAlignment.CENTER))
            
            // Insert Pegawai signature if available
            if (pegawaiSignatureFile != null && pegawaiSignatureFile.exists()) {
                try {
                    val bytes = pegawaiSignatureFile.readBytes()
                    val imageData = com.itextpdf.io.image.ImageDataFactory.create(bytes)
                    val img = com.itextpdf.layout.element.Image(imageData)
                    img.scaleToFit(160f, 120f)
                    img.setMarginTop(2f)
                    img.setMarginBottom(2f)
                    val imgPara = Paragraph().add(img).setTextAlignment(TextAlignment.CENTER)
                    rightCell.add(imgPara)
                } catch (e: Exception) {
                    rightCell.add(Paragraph("").setMarginBottom(50f))
                }
            } else {
                rightCell.add(Paragraph("").setMarginBottom(50f))
            }
            
            rightCell.add(Paragraph(penyuluhName).setTextAlignment(TextAlignment.CENTER))
            rightCell.add(Paragraph("NIP. $penyuluhNip").setTextAlignment(TextAlignment.CENTER))

            signatureTable.addCell(leftCell)
            signatureTable.addCell(rightCell)
            document.add(signatureTable)

            // Add watermark with better error handling
            try {
                val font = PdfFontFactory.createFont(StandardFonts.HELVETICA)
                val watermarkText = "Format tabel ini diproduksi oleh aplikasi Penagaya"
                
                // Add watermark as a simple paragraph at the bottom
                val watermark = Paragraph(watermarkText)
                    .setFont(font)
                    .setFontSize(8f)
                    .setFontColor(DeviceGray(0.5f))
                    .setOpacity(0.5f)
                    .setTextAlignment(TextAlignment.CENTER)
                    .setMarginTop(20f)
                
                document.add(watermark)
                Log.d("PdfExporter", "Watermark added successfully")
            } catch (watermarkException: Exception) {
                Log.w("PdfExporter", "Failed to add watermark: ${watermarkException.message}", watermarkException)
                // Continue without watermark - don't fail the entire export
            }

            Log.d("PdfExporter", "PDF content added successfully, closing document...")
            
            // Close document properly
            document.close()
            
            // Ensure all data is written
            outputStream.flush()
            
            Log.d("PdfExporter", "PDF export completed successfully")
            
            // Return success - no exception thrown
            
        } catch (e: Exception) {
            Log.e("PdfExporter", "Error creating PDF: ${e.message}", e)
            
            // Clean up resources in case of error
            try {
                document?.close()
                pdf?.close()
                writer?.close()
            } catch (cleanupException: Exception) {
                Log.e("PdfExporter", "Error during cleanup: ${cleanupException.message}", cleanupException)
            }
            
            throw IOException("Gagal ekspor PDF: ${e.message}", e)
        } finally {
            // Ensure proper cleanup
            try {
                document?.close()
                pdf?.close()
                writer?.close()
            } catch (cleanupException: Exception) {
                Log.e("PdfExporter", "Error during final cleanup: ${cleanupException.message}", cleanupException)
            }
        }
    }
} 
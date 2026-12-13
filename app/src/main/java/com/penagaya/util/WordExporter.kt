package com.penagaya.util

import android.content.ContentValues
import android.content.Context
import android.os.Build
import android.provider.MediaStore
import com.penagaya.data.database.entity.Activity
import com.penagaya.data.database.entity.UserProfile
import org.apache.poi.xwpf.usermodel.XWPFDocument
import org.apache.poi.xwpf.usermodel.XWPFParagraph
import org.apache.poi.xwpf.usermodel.XWPFRun
import org.apache.poi.xwpf.usermodel.XWPFTable
import org.apache.poi.xwpf.usermodel.XWPFTableRow
import org.apache.poi.xwpf.usermodel.XWPFTableCell
import org.apache.poi.xwpf.usermodel.ParagraphAlignment
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.io.File
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTPageMar
import org.openxmlformats.schemas.wordprocessingml.x2006.main.STTblWidth
import java.math.BigInteger

object WordExporter {

    fun createWordDoc(
        context: Context,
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
        pegawaiSignatureFile: java.io.File? = null
    ) {
        val timeStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
        val fileName = "Laporan_Kerja_${userProfile.name}_$timeStamp.docx"

        val contentValues = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
            put(MediaStore.MediaColumns.MIME_TYPE, "application/vnd.openxmlformats-officedocument.wordprocessingml.document")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.MediaColumns.RELATIVE_PATH, "Documents/PenagayaReports")
            }
        }

        val resolver = context.contentResolver
        val uri = resolver.insert(MediaStore.Files.getContentUri("external"), contentValues)

        if (uri != null) {
            val outputStream = resolver.openOutputStream(uri)
            if (outputStream == null) {
                android.widget.Toast.makeText(context, "Gagal membuka file untuk ekspor. Coba lagi.", android.widget.Toast.LENGTH_LONG).show()
                resolver.delete(uri, null, null)
                return
            }
            try {
                val document = XWPFDocument()
                val sectPr = document.document.body.addNewSectPr()
                val pageSize = sectPr.addNewPgSz()
                pageSize.w = java.math.BigInteger.valueOf(11907) // Lebar A4 dalam twip
                pageSize.h = java.math.BigInteger.valueOf(16840) // Tinggi A4 dalam twip
                val pageMar = sectPr.addNewPgMar()
                pageMar.left = java.math.BigInteger.valueOf(1134) // 2 cm
                pageMar.right = java.math.BigInteger.valueOf(1134)
                pageMar.top = java.math.BigInteger.valueOf(1134)
                pageMar.bottom = java.math.BigInteger.valueOf(1134)

                // Add content to the Word document
                document.createParagraph().createRun().apply {
                    setText("Laporan Kerja")
                    isBold = true
                    fontSize = 18
                }

                document.createParagraph() // spacer

                // User Profile Table (5 baris x 2 kolom)
                val profileTable = document.createTable(5, 2)
                val profileTableWidth = 11907 - 1134*2
                profileTable.width = profileTableWidth
                // profileTable.removeBorders()
                val profileLabels = listOf("Nama", "NIP", "Jabatan", "Pangkat", "Golongan/Ruang")
                val profileData = listOf(userProfile.name, userProfile.nip, userProfile.position, userProfile.rank, userProfile.group)
                for (i in 0 until 5) {
                    val row = profileTable.getRow(i)
                    val labelCell = row.getCell(0)
                    val dataCell = row.getCell(1)
                    labelCell.text = ""
                    val labelPara = labelCell.paragraphs[0]
                    labelPara.alignment = ParagraphAlignment.LEFT
                    labelPara.spacingAfter = 0
                    val labelRun = labelPara.createRun()
                    labelRun.isBold = true
                    labelRun.setText(profileLabels[i])
                    labelCell.verticalAlignment = XWPFTableCell.XWPFVertAlign.CENTER
                    dataCell.text = ""
                    val dataPara = dataCell.paragraphs[0]
                    dataPara.alignment = ParagraphAlignment.LEFT
                    dataPara.spacingAfter = 0
                    val dataRun = dataPara.createRun()
                    dataRun.isBold = true
                    dataRun.setText(profileData[i])
                    dataCell.verticalAlignment = XWPFTableCell.XWPFVertAlign.CENTER
                    // Set lebar kolom: label 35%, data 65%
                    val labelTcPr = labelCell.ctTc.addNewTcPr()
                    val labelTblWidth = labelTcPr.addNewTcW()
                    labelTblWidth.w = BigInteger.valueOf((profileTableWidth * 0.35).toLong())
                    labelTblWidth.type = STTblWidth.DXA
                    val dataTcPr = dataCell.ctTc.addNewTcPr()
                    val dataTblWidth = dataTcPr.addNewTcW()
                    dataTblWidth.w = BigInteger.valueOf((profileTableWidth * 0.65).toLong())
                    dataTblWidth.type = STTblWidth.DXA
                }

                document.createParagraph() // spacer

                // Add "Printed on" date
                val printedOnParagraph = document.createParagraph()
                printedOnParagraph.alignment = ParagraphAlignment.CENTER
                val printedOnRun = printedOnParagraph.createRun()
                printedOnRun.setText(printedOnText)

                // Add a spacer paragraph for a bit of room before the table
                printedOnParagraph.spacingAfter = 200

                val table = document.createTable(activities.size + 1, 4)
                table.width = 0 // auto-fit to page width
                val tableWidthTwip = 11907 - 1134*2 // total lebar halaman dikurangi margin
                val colWidths = listOf(
                    (0.08 * tableWidthTwip).toInt(), // No.
                    (0.37 * tableWidthTwip).toInt(), // Kegiatan
                    (0.37 * tableWidthTwip).toInt(), // Pekerjaan
                    (0.18 * tableWidthTwip).toInt()  // Tanggal
                )
                table.getRow(0).tableCells.forEachIndexed { i, cell ->
                    val ctTcPr = cell.ctTc.addNewTcPr()
                    val ctTblWidth = ctTcPr.addNewTcW()
                    ctTblWidth.w = BigInteger.valueOf(colWidths[i].toLong())
                    ctTblWidth.type = STTblWidth.DXA
                }
                for (i in 1 until table.numberOfRows) {
                    val row = table.getRow(i)
                    row.tableCells.forEachIndexed { j, cell ->
                        val ctTcPr = cell.ctTc.addNewTcPr()
                        val ctTblWidth = ctTcPr.addNewTcW()
                        ctTblWidth.w = BigInteger.valueOf(colWidths[j].toLong())
                        ctTblWidth.type = STTblWidth.DXA
                    }
                }

                // Table Header
                val headerRow = table.getRow(0)
                val headerTexts = listOf("No.", "Kegiatan", "Pekerjaan", "Tanggal")
                headerTexts.forEachIndexed { index, text ->
                    val cell = headerRow.getCell(index)
                    val paragraph = cell.paragraphs[0]
                    paragraph.alignment = ParagraphAlignment.CENTER
                    val run = paragraph.createRun()
                    run.isBold = true
                    run.setText(text)
                }

                // Table Body
                activities.forEachIndexed { index, activity ->
                    val row = table.getRow(index + 1)

                    val cellNo = row.getCell(0)
                    cellNo.text = (index + 1).toString()
                    cellNo.paragraphs[0].alignment = ParagraphAlignment.CENTER
                    cellNo.verticalAlignment = XWPFTableCell.XWPFVertAlign.CENTER

                    val cellKegiatan = row.getCell(1)
                    cellKegiatan.text = ""
                    val paraKegiatan = cellKegiatan.paragraphs[0]
                    paraKegiatan.alignment = ParagraphAlignment.CENTER
                    paraKegiatan.spacingBefore = 0
                    paraKegiatan.spacingAfter = 0
                    val runKegiatan = paraKegiatan.createRun()
                    runKegiatan.setText(activity.activityName)
                    cellKegiatan.verticalAlignment = XWPFTableCell.XWPFVertAlign.CENTER

                    val cellPekerjaan = row.getCell(2)
                    cellPekerjaan.text = ""
                    val paraPekerjaan = cellPekerjaan.paragraphs[0]
                    paraPekerjaan.alignment = ParagraphAlignment.CENTER
                    paraPekerjaan.spacingBefore = 0
                    paraPekerjaan.spacingAfter = 0
                    val runPekerjaan = paraPekerjaan.createRun()
                    runPekerjaan.setText(activity.workDescription)
                    cellPekerjaan.verticalAlignment = XWPFTableCell.XWPFVertAlign.CENTER

                    val cellDate = row.getCell(3)
                    cellDate.text = java.text.SimpleDateFormat("dd/MM/yyyy", java.util.Locale.getDefault()).format(java.util.Date(activity.date))
                    cellDate.paragraphs[0].alignment = ParagraphAlignment.CENTER
                    cellDate.verticalAlignment = XWPFTableCell.XWPFVertAlign.CENTER
                }

                // Tambahkan spasi sebelum signature block
                repeat(1) { document.createParagraph() }
                // Signature Table: 5 baris x 2 kolom
                val sigTableWidth = 11907 - 1134*2 // lebar isi halaman
                val signatureTable = document.createTable(5, 2)
                signatureTable.width = sigTableWidth
                signatureTable.removeBorders()
                // Baris 1: Mengetahui, | Lokasi dan tanggal
                val row1 = signatureTable.getRow(0)
                val cell1Left = row1.getCell(0)
                val cell1Right = row1.getCell(1)
                cell1Left.removeParagraph(0)
                val para1Left = cell1Left.addParagraph()
                para1Left.alignment = ParagraphAlignment.LEFT
                para1Left.spacingAfter = 0
                para1Left.createRun().setText("Mengetahui,")
                cell1Right.removeParagraph(0)
                val para1Right = cell1Right.addParagraph()
                para1Right.alignment = ParagraphAlignment.RIGHT
                para1Right.spacingAfter = 0
                para1Right.createRun().setText("$lokasi, $tanggal")
                // Baris 2: Jabatan Atasan | Jabatan Pegawai
                val row2 = signatureTable.getRow(1)
                val cell2Left = row2.getCell(0)
                val cell2Right = row2.getCell(1)
                cell2Left.removeParagraph(0)
                val para2Left = cell2Left.addParagraph()
                para2Left.alignment = ParagraphAlignment.LEFT
                para2Left.spacingAfter = 0
                para2Left.createRun().setText(pejabatKuaJabatan)
                cell2Right.removeParagraph(0)
                val para2Right = cell2Right.addParagraph()
                para2Right.alignment = ParagraphAlignment.RIGHT
                para2Right.spacingAfter = 0
                para2Right.createRun().setText(jabatanPegawai)
                // Baris 3: Spasi tanda tangan
                val row3 = signatureTable.getRow(2)
                val cell3Left = row3.getCell(0)
                val cell3Right = row3.getCell(1)
                cell3Left.removeParagraph(0)
                val para3Left = cell3Left.addParagraph()
                para3Left.spacingAfter = 500
                cell3Right.removeParagraph(0)
                val para3Right = cell3Right.addParagraph()
                para3Right.spacingAfter = 500
                
                if (atasanSignatureFile != null && atasanSignatureFile.exists()) {
                    try {
                        val stream = java.io.FileInputStream(atasanSignatureFile)
                        val run = para3Left.createRun()
                        run.addPicture(stream, org.apache.poi.xwpf.usermodel.Document.PICTURE_TYPE_PNG, atasanSignatureFile.name, org.apache.poi.util.Units.toEMU(100.0), org.apache.poi.util.Units.toEMU(50.0))
                        stream.close()
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                }
                
                if (pegawaiSignatureFile != null && pegawaiSignatureFile.exists()) {
                    try {
                        val stream = java.io.FileInputStream(pegawaiSignatureFile)
                        val run = para3Right.createRun()
                        run.addPicture(stream, org.apache.poi.xwpf.usermodel.Document.PICTURE_TYPE_PNG, pegawaiSignatureFile.name, org.apache.poi.util.Units.toEMU(100.0), org.apache.poi.util.Units.toEMU(50.0))
                        stream.close()
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                }
                // Baris 4: Nama Atasan | Nama Pegawai
                val row4 = signatureTable.getRow(3)
                val cell4Left = row4.getCell(0)
                val cell4Right = row4.getCell(1)
                cell4Left.removeParagraph(0)
                val para4Left = cell4Left.addParagraph()
                para4Left.alignment = ParagraphAlignment.LEFT
                para4Left.spacingAfter = 0
                para4Left.createRun().setText(pejabatKuaName)
                cell4Right.removeParagraph(0)
                val para4Right = cell4Right.addParagraph()
                para4Right.alignment = ParagraphAlignment.RIGHT
                para4Right.spacingAfter = 0
                para4Right.createRun().setText(penyuluhName)
                // Baris 5: NIP Atasan | NIP Pegawai
                val row5 = signatureTable.getRow(4)
                val cell5Left = row5.getCell(0)
                val cell5Right = row5.getCell(1)
                cell5Left.removeParagraph(0)
                val para5Left = cell5Left.addParagraph()
                para5Left.alignment = ParagraphAlignment.LEFT
                para5Left.spacingAfter = 0
                para5Left.createRun().setText("NIP. $pejabatKuaNip")
                cell5Right.removeParagraph(0)
                val para5Right = cell5Right.addParagraph()
                para5Right.alignment = ParagraphAlignment.RIGHT
                para5Right.spacingAfter = 0
                para5Right.createRun().setText("NIP. $penyuluhNip")

                document.write(outputStream)
                outputStream.flush()
            } catch (e: Exception) {
                android.widget.Toast.makeText(context, "Gagal ekspor Word: ${e.message}", android.widget.Toast.LENGTH_LONG).show()
                e.printStackTrace()
                resolver.delete(uri, null, null)
            } finally {
                try { outputStream.flush() } catch (_: Exception) {}
                try { outputStream.close() } catch (_: Exception) {}
            }
        } else {
            android.widget.Toast.makeText(context, "Gagal membuat file ekspor. Coba lagi.", android.widget.Toast.LENGTH_LONG).show()
        }
    }

    fun createWordDocInternal(
        context: Context,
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
        pegawaiSignatureFile: java.io.File? = null
    ) {
        val dateStr = java.text.SimpleDateFormat("yyyyMMdd_HHmmss", java.util.Locale.getDefault()).format(java.util.Date())
        val safeName = userProfile.name.replace(Regex("[^a-zA-Z0-9_]"), "_")
        val fileName = "${safeName}_Laporan Kerja_${dateStr}.docx"
        val file = java.io.File(context.filesDir, fileName)
        try {
            val outputStream = file.outputStream()
            val document = org.apache.poi.xwpf.usermodel.XWPFDocument()
            val sectPr = document.document.body.addNewSectPr()
            val pageSize = sectPr.addNewPgSz()
            pageSize.w = java.math.BigInteger.valueOf(11907) // Lebar A4 dalam twip
            pageSize.h = java.math.BigInteger.valueOf(16840) // Tinggi A4 dalam twip
            val pageMar = sectPr.addNewPgMar()
            pageMar.left = java.math.BigInteger.valueOf(1134) // 2 cm
            pageMar.right = java.math.BigInteger.valueOf(1134)
            pageMar.top = java.math.BigInteger.valueOf(1134)
            pageMar.bottom = java.math.BigInteger.valueOf(1134)

            document.createParagraph().createRun().apply {
                setText("Laporan Kerja")
                isBold = true
                fontSize = 18
            }
            document.createParagraph() // spacer
            // User Profile Table (5 baris x 2 kolom)
            val profileTable = document.createTable(5, 2)
            val profileTableWidth = 11907 - 1134*2
            profileTable.width = profileTableWidth
            // profileTable.removeBorders()
            val profileLabels = listOf("Nama", "NIP", "Jabatan", "Pangkat", "Golongan/Ruang")
            val profileData = listOf(userProfile.name, userProfile.nip, userProfile.position, userProfile.rank, userProfile.group)
            for (i in 0 until 5) {
                val row = profileTable.getRow(i)
                val labelCell = row.getCell(0)
                val dataCell = row.getCell(1)
                labelCell.text = ""
                val labelPara = labelCell.paragraphs[0]
                labelPara.alignment = ParagraphAlignment.LEFT
                labelPara.spacingAfter = 0
                val labelRun = labelPara.createRun()
                labelRun.isBold = true
                labelRun.setText(profileLabels[i])
                labelCell.verticalAlignment = XWPFTableCell.XWPFVertAlign.CENTER
                dataCell.text = ""
                val dataPara = dataCell.paragraphs[0]
                dataPara.alignment = ParagraphAlignment.LEFT
                dataPara.spacingAfter = 0
                val dataRun = dataPara.createRun()
                dataRun.isBold = true
                dataRun.setText(profileData[i])
                dataCell.verticalAlignment = XWPFTableCell.XWPFVertAlign.CENTER
                // Set lebar kolom: label 35%, data 65%
                val labelTcPr = labelCell.ctTc.addNewTcPr()
                val labelTblWidth = labelTcPr.addNewTcW()
                labelTblWidth.w = BigInteger.valueOf((profileTableWidth * 0.35).toLong())
                labelTblWidth.type = STTblWidth.DXA
                val dataTcPr = dataCell.ctTc.addNewTcPr()
                val dataTblWidth = dataTcPr.addNewTcW()
                dataTblWidth.w = BigInteger.valueOf((profileTableWidth * 0.65).toLong())
                dataTblWidth.type = STTblWidth.DXA
            }
            document.createParagraph() // spacer
            val printedOnParagraph = document.createParagraph()
            printedOnParagraph.alignment = org.apache.poi.xwpf.usermodel.ParagraphAlignment.CENTER
            val printedOnRun = printedOnParagraph.createRun()
            printedOnRun.setText(printedOnText)
            printedOnParagraph.spacingAfter = 200
            val table = document.createTable(activities.size + 1, 4)
            table.width = 0 // auto-fit to page width
            val tableWidthTwip = 11907 - 1134*2 // total lebar halaman dikurangi margin
            val colWidths = listOf(
                (0.08 * tableWidthTwip).toInt(), // No.
                (0.37 * tableWidthTwip).toInt(), // Kegiatan
                (0.37 * tableWidthTwip).toInt(), // Pekerjaan
                (0.18 * tableWidthTwip).toInt()  // Tanggal
            )
            table.getRow(0).tableCells.forEachIndexed { i, cell ->
                val ctTcPr = cell.ctTc.addNewTcPr()
                val ctTblWidth = ctTcPr.addNewTcW()
                ctTblWidth.w = BigInteger.valueOf(colWidths[i].toLong())
                ctTblWidth.type = STTblWidth.DXA
            }
            for (i in 1 until table.numberOfRows) {
                val row = table.getRow(i)
                row.tableCells.forEachIndexed { j, cell ->
                    val ctTcPr = cell.ctTc.addNewTcPr()
                    val ctTblWidth = ctTcPr.addNewTcW()
                    ctTblWidth.w = BigInteger.valueOf(colWidths[j].toLong())
                    ctTblWidth.type = STTblWidth.DXA
                }
            }
            // Table Header
            val headerRow = table.getRow(0)
            val headerTexts = listOf("No.", "Kegiatan", "Pekerjaan", "Tanggal")
            headerTexts.forEachIndexed { index, text ->
                val cell = headerRow.getCell(index)
                val paragraph = cell.paragraphs[0]
                paragraph.alignment = org.apache.poi.xwpf.usermodel.ParagraphAlignment.CENTER
                val run = paragraph.createRun()
                run.isBold = true
                run.setText(text)
            }
            activities.forEachIndexed { index, activity ->
                val row = table.getRow(index + 1)
                val cellNo = row.getCell(0)
                cellNo.text = (index + 1).toString()
                cellNo.paragraphs[0].alignment = org.apache.poi.xwpf.usermodel.ParagraphAlignment.CENTER
                cellNo.verticalAlignment = org.apache.poi.xwpf.usermodel.XWPFTableCell.XWPFVertAlign.CENTER
                val cellKegiatan = row.getCell(1)
                cellKegiatan.text = ""
                val paraKegiatan = cellKegiatan.paragraphs[0]
                paraKegiatan.alignment = org.apache.poi.xwpf.usermodel.ParagraphAlignment.CENTER
                paraKegiatan.spacingBefore = 0
                paraKegiatan.spacingAfter = 0
                val runKegiatan = paraKegiatan.createRun()
                runKegiatan.setText(activity.activityName)
                cellKegiatan.verticalAlignment = org.apache.poi.xwpf.usermodel.XWPFTableCell.XWPFVertAlign.CENTER
                val cellPekerjaan = row.getCell(2)
                cellPekerjaan.text = ""
                val paraPekerjaan = cellPekerjaan.paragraphs[0]
                paraPekerjaan.alignment = org.apache.poi.xwpf.usermodel.ParagraphAlignment.CENTER
                paraPekerjaan.spacingBefore = 0
                paraPekerjaan.spacingAfter = 0
                val runPekerjaan = paraPekerjaan.createRun()
                runPekerjaan.setText(activity.workDescription)
                cellPekerjaan.verticalAlignment = org.apache.poi.xwpf.usermodel.XWPFTableCell.XWPFVertAlign.CENTER
                val cellDate = row.getCell(3)
                cellDate.text = java.text.SimpleDateFormat("dd/MM/yyyy", java.util.Locale.getDefault()).format(java.util.Date(activity.date))
                cellDate.paragraphs[0].alignment = org.apache.poi.xwpf.usermodel.ParagraphAlignment.CENTER
                cellDate.verticalAlignment = org.apache.poi.xwpf.usermodel.XWPFTableCell.XWPFVertAlign.CENTER
            }
            // Tambahkan spasi sebelum signature block
            repeat(1) { document.createParagraph() }
            // Signature Table: 5 baris x 2 kolom
            val sigTableWidth = 11907 - 1134*2 // lebar isi halaman
            val signatureTable = document.createTable(5, 2)
            signatureTable.width = sigTableWidth
            signatureTable.removeBorders()
            // Baris 1: Mengetahui, | Lokasi dan tanggal
            val row1 = signatureTable.getRow(0)
            val cell1Left = row1.getCell(0)
            val cell1Right = row1.getCell(1)
            cell1Left.removeParagraph(0)
            val para1Left = cell1Left.addParagraph()
            para1Left.alignment = ParagraphAlignment.LEFT
            para1Left.spacingAfter = 0
            para1Left.createRun().setText("Mengetahui,")
            cell1Right.removeParagraph(0)
            val para1Right = cell1Right.addParagraph()
            para1Right.alignment = ParagraphAlignment.RIGHT
            para1Right.spacingAfter = 0
            para1Right.createRun().setText("$lokasi, $tanggal")
            // Baris 2: Jabatan Atasan | Jabatan Pegawai
            val row2 = signatureTable.getRow(1)
            val cell2Left = row2.getCell(0)
            val cell2Right = row2.getCell(1)
            cell2Left.removeParagraph(0)
            val para2Left = cell2Left.addParagraph()
            para2Left.alignment = ParagraphAlignment.LEFT
            para2Left.spacingAfter = 0
            para2Left.createRun().setText(pejabatKuaJabatan)
            cell2Right.removeParagraph(0)
            val para2Right = cell2Right.addParagraph()
            para2Right.alignment = ParagraphAlignment.RIGHT
            para2Right.spacingAfter = 0
            para2Right.createRun().setText(jabatanPegawai)
            // Baris 3: Spasi tanda tangan
            val row3 = signatureTable.getRow(2)
            val cell3Left = row3.getCell(0)
            val cell3Right = row3.getCell(1)
            cell3Left.removeParagraph(0)
            val para3Left = cell3Left.addParagraph()
            para3Left.spacingAfter = 500
            cell3Right.removeParagraph(0)
            val para3Right = cell3Right.addParagraph()
            para3Right.spacingAfter = 500
            
            if (atasanSignatureFile != null && atasanSignatureFile.exists()) {
                try {
                    val stream = java.io.FileInputStream(atasanSignatureFile)
                    val run = para3Left.createRun()
                    run.addPicture(stream, org.apache.poi.xwpf.usermodel.Document.PICTURE_TYPE_PNG, atasanSignatureFile.name, org.apache.poi.util.Units.toEMU(100.0), org.apache.poi.util.Units.toEMU(50.0))
                    stream.close()
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
            
            if (pegawaiSignatureFile != null && pegawaiSignatureFile.exists()) {
                try {
                    val stream = java.io.FileInputStream(pegawaiSignatureFile)
                    val run = para3Right.createRun()
                    run.addPicture(stream, org.apache.poi.xwpf.usermodel.Document.PICTURE_TYPE_PNG, pegawaiSignatureFile.name, org.apache.poi.util.Units.toEMU(100.0), org.apache.poi.util.Units.toEMU(50.0))
                    stream.close()
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
            // Baris 4: Nama Atasan | Nama Pegawai
            val row4 = signatureTable.getRow(3)
            val cell4Left = row4.getCell(0)
            val cell4Right = row4.getCell(1)
            cell4Left.removeParagraph(0)
            val para4Left = cell4Left.addParagraph()
            para4Left.alignment = ParagraphAlignment.LEFT
            para4Left.spacingAfter = 0
            para4Left.createRun().setText(pejabatKuaName)
            cell4Right.removeParagraph(0)
            val para4Right = cell4Right.addParagraph()
            para4Right.alignment = ParagraphAlignment.RIGHT
            para4Right.spacingAfter = 0
            para4Right.createRun().setText(penyuluhName)
            // Baris 5: NIP Atasan | NIP Pegawai
            val row5 = signatureTable.getRow(4)
            val cell5Left = row5.getCell(0)
            val cell5Right = row5.getCell(1)
            cell5Left.removeParagraph(0)
            val para5Left = cell5Left.addParagraph()
            para5Left.alignment = ParagraphAlignment.LEFT
            para5Left.spacingAfter = 0
            para5Left.createRun().setText("NIP. $pejabatKuaNip")
            cell5Right.removeParagraph(0)
            val para5Right = cell5Right.addParagraph()
            para5Right.alignment = ParagraphAlignment.RIGHT
            para5Right.spacingAfter = 0
            para5Right.createRun().setText("NIP. $penyuluhNip")
            document.write(outputStream)
            outputStream.flush()
            outputStream.close()
            android.widget.Toast.makeText(context, "Word berhasil diekspor ke internal storage!", android.widget.Toast.LENGTH_LONG).show()
        } catch (e: Exception) {
            android.widget.Toast.makeText(context, "Gagal ekspor Word: ${e.message}", android.widget.Toast.LENGTH_LONG).show()
            e.printStackTrace()
        }
    }

    fun shareWord(context: Context, userProfile: UserProfile) {
        val dateStr = java.text.SimpleDateFormat("yyyyMMdd_HHmmss", java.util.Locale.getDefault()).format(java.util.Date())
        val safeName = userProfile.name.replace(Regex("[^a-zA-Z0-9_]"), "_")
        val fileName = "${safeName}_Laporan Kerja_${dateStr}.docx"
        val file = java.io.File(context.filesDir, fileName)
        val uri = androidx.core.content.FileProvider.getUriForFile(context, "${context.packageName}.provider", file)
        val intent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
            type = "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
            putExtra(android.content.Intent.EXTRA_STREAM, uri)
            addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(android.content.Intent.createChooser(intent, "Bagikan file Word"))
    }

    fun createWordDocToStream(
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
        outputStream: java.io.OutputStream
    ) {
        try {
            val document = org.apache.poi.xwpf.usermodel.XWPFDocument()
            val sectPr = document.document.body.addNewSectPr()
            val pageSize = sectPr.addNewPgSz()
            pageSize.w = java.math.BigInteger.valueOf(11907)
            pageSize.h = java.math.BigInteger.valueOf(16840)
            val pageMar = sectPr.addNewPgMar()
            pageMar.left = java.math.BigInteger.valueOf(1134)
            pageMar.right = java.math.BigInteger.valueOf(1134)
            pageMar.top = java.math.BigInteger.valueOf(1134)
            pageMar.bottom = java.math.BigInteger.valueOf(1134)

            // Add content to the Word document
            document.createParagraph().createRun().apply {
                setText("Laporan Kerja")
                isBold = true
                fontSize = 18
            }

            document.createParagraph() // spacer

            // User Profile Table (5 baris x 2 kolom)
            val profileTable = document.createTable(5, 2)
            val profileTableWidth = 11907 - 1134*2
            profileTable.width = profileTableWidth
            // profileTable.removeBorders()
            val profileLabels = listOf("Nama", "NIP", "Jabatan", "Pangkat", "Golongan/Ruang")
            val profileData = listOf(userProfile.name, userProfile.nip, userProfile.position, userProfile.rank, userProfile.group)
            for (i in 0 until 5) {
                val row = profileTable.getRow(i)
                val labelCell = row.getCell(0)
                val dataCell = row.getCell(1)
                labelCell.text = ""
                val labelPara = labelCell.paragraphs[0]
                labelPara.alignment = ParagraphAlignment.LEFT
                labelPara.spacingAfter = 0
                val labelRun = labelPara.createRun()
                labelRun.isBold = true
                labelRun.setText(profileLabels[i])
                labelCell.verticalAlignment = XWPFTableCell.XWPFVertAlign.CENTER
                dataCell.text = ""
                val dataPara = dataCell.paragraphs[0]
                dataPara.alignment = ParagraphAlignment.LEFT
                dataPara.spacingAfter = 0
                val dataRun = dataPara.createRun()
                dataRun.isBold = true
                dataRun.setText(profileData[i])
                dataCell.verticalAlignment = XWPFTableCell.XWPFVertAlign.CENTER
                // Set lebar kolom: label 35%, data 65%
                val labelTcPr = labelCell.ctTc.addNewTcPr()
                val labelTblWidth = labelTcPr.addNewTcW()
                labelTblWidth.w = BigInteger.valueOf((profileTableWidth * 0.35).toLong())
                labelTblWidth.type = STTblWidth.DXA
                val dataTcPr = dataCell.ctTc.addNewTcPr()
                val dataTblWidth = dataTcPr.addNewTcW()
                dataTblWidth.w = BigInteger.valueOf((profileTableWidth * 0.65).toLong())
                dataTblWidth.type = STTblWidth.DXA
            }

            document.createParagraph() // spacer

            // Add "Printed on" date
            val printedOnParagraph = document.createParagraph()
            printedOnParagraph.alignment = ParagraphAlignment.CENTER
            val printedOnRun = printedOnParagraph.createRun()
            printedOnRun.setText(printedOnText)

            // Add a spacer paragraph for a bit of room before the table
            printedOnParagraph.spacingAfter = 200

            val table = document.createTable(activities.size + 1, 4)
            table.width = 0 // auto-fit to page width
            val tableWidthTwip = 11907 - 1134*2 // total lebar halaman dikurangi margin
            val colWidths = listOf(
                (0.08 * tableWidthTwip).toInt(), // No.
                (0.37 * tableWidthTwip).toInt(), // Kegiatan
                (0.37 * tableWidthTwip).toInt(), // Pekerjaan
                (0.18 * tableWidthTwip).toInt()  // Tanggal
            )
            table.getRow(0).tableCells.forEachIndexed { i, cell ->
                val ctTcPr = cell.ctTc.addNewTcPr()
                val ctTblWidth = ctTcPr.addNewTcW()
                ctTblWidth.w = BigInteger.valueOf(colWidths[i].toLong())
                ctTblWidth.type = STTblWidth.DXA
            }
            for (i in 1 until table.numberOfRows) {
                val row = table.getRow(i)
                row.tableCells.forEachIndexed { j, cell ->
                    val ctTcPr = cell.ctTc.addNewTcPr()
                    val ctTblWidth = ctTcPr.addNewTcW()
                    ctTblWidth.w = BigInteger.valueOf(colWidths[j].toLong())
                    ctTblWidth.type = STTblWidth.DXA
                }
            }

            // Table Header
            val headerRow = table.getRow(0)
            val headerTexts = listOf("No.", "Kegiatan", "Pekerjaan", "Tanggal")
            headerTexts.forEachIndexed { index, text ->
                val cell = headerRow.getCell(index)
                val paragraph = cell.paragraphs[0]
                paragraph.alignment = ParagraphAlignment.CENTER
                val run = paragraph.createRun()
                run.isBold = true
                run.setText(text)
            }

            // Table Body
            activities.forEachIndexed { index, activity ->
                val row = table.getRow(index + 1)

                val cellNo = row.getCell(0)
                cellNo.text = (index + 1).toString()
                cellNo.paragraphs[0].alignment = ParagraphAlignment.CENTER
                cellNo.verticalAlignment = XWPFTableCell.XWPFVertAlign.CENTER

                val cellKegiatan = row.getCell(1)
                cellKegiatan.text = ""
                val paraKegiatan = cellKegiatan.paragraphs[0]
                paraKegiatan.alignment = ParagraphAlignment.CENTER
                paraKegiatan.spacingBefore = 0
                paraKegiatan.spacingAfter = 0
                val runKegiatan = paraKegiatan.createRun()
                runKegiatan.setText(activity.activityName)
                cellKegiatan.verticalAlignment = XWPFTableCell.XWPFVertAlign.CENTER

                val cellPekerjaan = row.getCell(2)
                cellPekerjaan.text = ""
                val paraPekerjaan = cellPekerjaan.paragraphs[0]
                paraPekerjaan.alignment = ParagraphAlignment.CENTER
                paraPekerjaan.spacingBefore = 0
                paraPekerjaan.spacingAfter = 0
                val runPekerjaan = paraPekerjaan.createRun()
                runPekerjaan.setText(activity.workDescription)
                cellPekerjaan.verticalAlignment = XWPFTableCell.XWPFVertAlign.CENTER

                val cellDate = row.getCell(3)
                cellDate.text = java.text.SimpleDateFormat("dd/MM/yyyy", java.util.Locale.getDefault()).format(java.util.Date(activity.date))
                cellDate.paragraphs[0].alignment = ParagraphAlignment.CENTER
                cellDate.verticalAlignment = XWPFTableCell.XWPFVertAlign.CENTER
            }

            // Tambahkan spasi sebelum signature block
            repeat(1) { document.createParagraph() }
            // Signature Table: 5 baris x 2 kolom
            val sigTableWidth = 11907 - 1134*2 // lebar isi halaman
            val signatureTable = document.createTable(5, 2)
            signatureTable.width = sigTableWidth
            signatureTable.removeBorders()
            // Baris 1: Mengetahui, | Lokasi dan tanggal
            val row1 = signatureTable.getRow(0)
            val cell1Left = row1.getCell(0)
            val cell1Right = row1.getCell(1)
            cell1Left.removeParagraph(0)
            val para1Left = cell1Left.addParagraph()
            para1Left.alignment = ParagraphAlignment.LEFT
            para1Left.spacingAfter = 0
            para1Left.createRun().setText("Mengetahui,")
            cell1Right.removeParagraph(0)
            val para1Right = cell1Right.addParagraph()
            para1Right.alignment = ParagraphAlignment.RIGHT
            para1Right.spacingAfter = 0
            para1Right.createRun().setText("$lokasi, $tanggal")
            // Baris 2: Jabatan Atasan | Jabatan Pegawai
            val row2 = signatureTable.getRow(1)
            val cell2Left = row2.getCell(0)
            val cell2Right = row2.getCell(1)
            cell2Left.removeParagraph(0)
            val para2Left = cell2Left.addParagraph()
            para2Left.alignment = ParagraphAlignment.LEFT
            para2Left.spacingAfter = 0
            para2Left.createRun().setText(pejabatKuaJabatan)
            cell2Right.removeParagraph(0)
            val para2Right = cell2Right.addParagraph()
            para2Right.alignment = ParagraphAlignment.RIGHT
            para2Right.spacingAfter = 0
            para2Right.createRun().setText(jabatanPegawai)
            // Baris 3: Spasi tanda tangan
            val row3 = signatureTable.getRow(2)
            val cell3Left = row3.getCell(0)
            val cell3Right = row3.getCell(1)
            cell3Left.removeParagraph(0)
            val para3Left = cell3Left.addParagraph()
            para3Left.spacingAfter = 500
            cell3Right.removeParagraph(0)
            val para3Right = cell3Right.addParagraph()
            para3Right.spacingAfter = 500
            
            if (atasanSignatureFile != null && atasanSignatureFile.exists()) {
                try {
                    val stream = java.io.FileInputStream(atasanSignatureFile)
                    val run = para3Left.createRun()
                    run.addPicture(stream, org.apache.poi.xwpf.usermodel.Document.PICTURE_TYPE_PNG, atasanSignatureFile.name, org.apache.poi.util.Units.toEMU(100.0), org.apache.poi.util.Units.toEMU(50.0))
                    stream.close()
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
            
            if (pegawaiSignatureFile != null && pegawaiSignatureFile.exists()) {
                try {
                    val stream = java.io.FileInputStream(pegawaiSignatureFile)
                    val run = para3Right.createRun()
                    run.addPicture(stream, org.apache.poi.xwpf.usermodel.Document.PICTURE_TYPE_PNG, pegawaiSignatureFile.name, org.apache.poi.util.Units.toEMU(100.0), org.apache.poi.util.Units.toEMU(50.0))
                    stream.close()
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
            // Baris 4: Nama Atasan | Nama Pegawai
            val row4 = signatureTable.getRow(3)
            val cell4Left = row4.getCell(0)
            val cell4Right = row4.getCell(1)
            cell4Left.removeParagraph(0)
            val para4Left = cell4Left.addParagraph()
            para4Left.alignment = ParagraphAlignment.LEFT
            para4Left.spacingAfter = 0
            para4Left.createRun().setText(pejabatKuaName)
            cell4Right.removeParagraph(0)
            val para4Right = cell4Right.addParagraph()
            para4Right.alignment = ParagraphAlignment.RIGHT
            para4Right.spacingAfter = 0
            para4Right.createRun().setText(penyuluhName)
            // Baris 5: NIP Atasan | NIP Pegawai
            val row5 = signatureTable.getRow(4)
            val cell5Left = row5.getCell(0)
            val cell5Right = row5.getCell(1)
            cell5Left.removeParagraph(0)
            val para5Left = cell5Left.addParagraph()
            para5Left.alignment = ParagraphAlignment.LEFT
            para5Left.spacingAfter = 0
            para5Left.createRun().setText("NIP. $pejabatKuaNip")
            cell5Right.removeParagraph(0)
            val para5Right = cell5Right.addParagraph()
            para5Right.alignment = ParagraphAlignment.RIGHT
            para5Right.spacingAfter = 0
            para5Right.createRun().setText("NIP. $penyuluhNip")

            document.write(outputStream)
            outputStream.flush()
        } catch (e: Exception) {
            throw java.io.IOException("Gagal ekspor Word: ${e.message}", e)
        }
    }
} 
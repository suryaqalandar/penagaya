package com.penagaya.util

import com.penagaya.data.database.entity.Activity
import com.penagaya.data.database.entity.UserProfile
import java.io.File
import java.io.OutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * Ekspor Laporan Kerja ke Word (.docx).
 *
 * Berkas .docx ditulis langsung (zip berisi XML WordprocessingML) tanpa pustaka Apache POI,
 * sehingga APK jauh lebih kecil. Isi dan tata letaknya sama dengan versi POI sebelumnya:
 * kertas A4, margin 2 cm, judul tebal 18 pt, tabel profil (35% | 65%), tanggal cetak,
 * tabel kegiatan (No. 8% | Kegiatan 37% | Pekerjaan 37% | Tanggal 18%) dan blok tanda tangan tanpa garis.
 */
object WordExporter {

    private const val PAGE_W = 11907 // A4 (twip)
    private const val PAGE_H = 16840
    private const val MARGIN = 1134 // 2 cm
    private const val CONTENT_W = PAGE_W - MARGIN * 2
    private const val EMU_PER_POINT = 12700L
    private const val SIG_W_EMU = 100 * EMU_PER_POINT // 100 pt
    private const val SIG_H_EMU = 50 * EMU_PER_POINT // 50 pt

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
        atasanSignatureFile: File? = null,
        pegawaiSignatureFile: File? = null,
        outputStream: OutputStream
    ) {
        try {
            val images = mutableListOf<ByteArray>()
            fun signature(file: File?): String {
                if (file == null || !file.exists()) return ""
                val bytes = runCatching { file.readBytes() }.getOrNull() ?: return ""
                images += bytes
                val n = images.size // 1, 2
                return drawing(rId = "rIdImg$n", id = n, name = file.name)
            }

            val body = StringBuilder()

            // Judul
            body.append(p(run("Laporan Kerja", bold = true, halfPoints = 36)))
            body.append(p())

            // Tabel profil (bergaris), label 35% | data 65%
            val profileLabels = listOf("Nama", "NIP", "Jabatan", "Pangkat", "Golongan/Ruang")
            val profileData = listOf(userProfile.name, userProfile.nip, userProfile.position, userProfile.rank, userProfile.group)
            val labelW = (CONTENT_W * 0.35).toLong().toInt()
            val dataW = (CONTENT_W * 0.65).toLong().toInt()
            body.append(tableStart(width = CONTENT_W, borders = true))
            for (i in profileLabels.indices) {
                body.append("<w:tr>")
                body.append(cell(labelW, vCenter = true, content = p(run(profileLabels[i], bold = true), jc = "left", after = 0)))
                body.append(cell(dataW, vCenter = true, content = p(run(profileData[i], bold = true), jc = "left", after = 0)))
                body.append("</w:tr>")
            }
            body.append("</w:tbl>")
            body.append(p())

            // Tanggal cetak
            body.append(p(run(printedOnText), jc = "center", after = 200))

            // Tabel kegiatan
            val colW = listOf(0.08, 0.37, 0.37, 0.18).map { (it * CONTENT_W).toInt() }
            body.append(tableStart(width = 0, borders = true))
            body.append("<w:tr>")
            listOf("No.", "Kegiatan", "Pekerjaan", "Tanggal").forEachIndexed { i, h ->
                body.append(cell(colW[i], vCenter = false, content = p(run(h, bold = true), jc = "center")))
            }
            body.append("</w:tr>")
            val dateFormat = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
            activities.forEachIndexed { index, activity ->
                body.append("<w:tr>")
                body.append(cell(colW[0], vCenter = true, content = p(run((index + 1).toString()), jc = "center")))
                body.append(cell(colW[1], vCenter = true, content = p(run(activity.activityName), jc = "center", before = 0, after = 0)))
                body.append(cell(colW[2], vCenter = true, content = p(run(activity.workDescription), jc = "center", before = 0, after = 0)))
                body.append(cell(colW[3], vCenter = true, content = p(run(dateFormat.format(Date(activity.date))), jc = "center")))
                body.append("</w:tr>")
            }
            body.append("</w:tbl>")
            body.append(p())

            // Blok tanda tangan (tanpa garis)
            body.append(tableStart(width = CONTENT_W, borders = false))
            fun sigRow(left: String, right: String) {
                body.append("<w:tr>")
                body.append(cell(null, false, p(run(left), jc = "left", after = 0)))
                body.append(cell(null, false, p(run(right), jc = "right", after = 0)))
                body.append("</w:tr>")
            }
            sigRow("Mengetahui,", "$lokasi, $tanggal")
            sigRow(pejabatKuaJabatan, jabatanPegawai)
            body.append("<w:tr>")
            body.append(cell(null, false, p(signature(atasanSignatureFile), after = 500)))
            body.append(cell(null, false, p(signature(pegawaiSignatureFile), after = 500)))
            body.append("</w:tr>")
            sigRow(pejabatKuaName, penyuluhName)
            sigRow("NIP. $pejabatKuaNip", "NIP. $penyuluhNip")
            body.append("</w:tbl>")

            body.append(
                "<w:sectPr><w:pgSz w:w=\"$PAGE_W\" w:h=\"$PAGE_H\"/>" +
                    "<w:pgMar w:top=\"$MARGIN\" w:right=\"$MARGIN\" w:bottom=\"$MARGIN\" w:left=\"$MARGIN\"/></w:sectPr>"
            )

            writePackage(outputStream, documentXml(body.toString()), images)
            outputStream.flush()
        } catch (e: Exception) {
            throw java.io.IOException("Gagal ekspor Word: ${e.message}", e)
        }
    }

    // ---------- Pembentuk XML ----------

    private fun documentXml(body: String) =
        XML_HEADER +
            "<w:document xmlns:w=\"http://schemas.openxmlformats.org/wordprocessingml/2006/main\" " +
            "xmlns:wp=\"http://schemas.openxmlformats.org/drawingml/2006/wordprocessingDrawing\" " +
            "xmlns:a=\"http://schemas.openxmlformats.org/drawingml/2006/main\" " +
            "xmlns:pic=\"http://schemas.openxmlformats.org/drawingml/2006/picture\" " +
            "xmlns:r=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships\">" +
            "<w:body>$body</w:body></w:document>"

    private fun p(content: String = "", jc: String? = null, before: Int? = null, after: Int? = null): String {
        if (content.isEmpty() && jc == null && before == null && after == null) return "<w:p/>"
        val ppr = StringBuilder()
        if (before != null || after != null) {
            ppr.append("<w:spacing")
            if (before != null) ppr.append(" w:before=\"$before\"")
            if (after != null) ppr.append(" w:after=\"$after\"")
            ppr.append("/>")
        }
        if (jc != null) ppr.append("<w:jc w:val=\"$jc\"/>")
        val pPr = if (ppr.isEmpty()) "" else "<w:pPr>$ppr</w:pPr>"
        return "<w:p>$pPr$content</w:p>"
    }

    private fun run(text: String, bold: Boolean = false, halfPoints: Int? = null): String {
        val rpr = StringBuilder()
        if (bold) rpr.append("<w:b/>")
        if (halfPoints != null) rpr.append("<w:sz w:val=\"$halfPoints\"/>")
        val rPr = if (rpr.isEmpty()) "" else "<w:rPr>$rpr</w:rPr>"
        return "<w:r>$rPr<w:t xml:space=\"preserve\">${escape(text)}</w:t></w:r>"
    }

    private fun tableStart(width: Int, borders: Boolean): String {
        val b = if (borders) {
            "<w:tblBorders>" + listOf("top", "left", "bottom", "right", "insideH", "insideV")
                .joinToString("") { "<w:$it w:val=\"single\"/>" } + "</w:tblBorders>"
        } else ""
        return "<w:tbl><w:tblPr><w:tblW w:w=\"$width\" w:type=\"dxa\"/>$b</w:tblPr>"
    }

    private fun cell(width: Int?, vCenter: Boolean, content: String): String {
        val pr = StringBuilder()
        if (width != null) pr.append("<w:tcW w:w=\"$width\" w:type=\"dxa\"/>")
        if (vCenter) pr.append("<w:vAlign w:val=\"center\"/>")
        val tcPr = if (pr.isEmpty()) "" else "<w:tcPr>$pr</w:tcPr>"
        return "<w:tc>$tcPr$content</w:tc>"
    }

    private fun drawing(rId: String, id: Int, name: String): String {
        val descr = escape(name)
        return "<w:r><w:drawing><wp:inline distT=\"0\" distB=\"0\" distL=\"0\" distR=\"0\">" +
            "<wp:extent cx=\"$SIG_W_EMU\" cy=\"$SIG_H_EMU\"/>" +
            "<wp:docPr id=\"$id\" name=\"Gambar $id\" descr=\"$descr\"/>" +
            "<wp:cNvGraphicFramePr><a:graphicFrameLocks noChangeAspect=\"1\"/></wp:cNvGraphicFramePr>" +
            "<a:graphic><a:graphicData uri=\"http://schemas.openxmlformats.org/drawingml/2006/picture\">" +
            "<pic:pic><pic:nvPicPr><pic:cNvPr id=\"$id\" name=\"Gambar $id\" descr=\"$descr\"/>" +
            "<pic:cNvPicPr><a:picLocks noChangeAspect=\"1\"/></pic:cNvPicPr></pic:nvPicPr>" +
            "<pic:blipFill><a:blip r:embed=\"$rId\"/><a:stretch><a:fillRect/></a:stretch></pic:blipFill>" +
            "<pic:spPr><a:xfrm><a:off x=\"0\" y=\"0\"/><a:ext cx=\"$SIG_W_EMU\" cy=\"$SIG_H_EMU\"/></a:xfrm>" +
            "<a:prstGeom prst=\"rect\"><a:avLst/></a:prstGeom></pic:spPr></pic:pic>" +
            "</a:graphicData></a:graphic></wp:inline></w:drawing></w:r>"
    }

    /** Escape XML dan buang karakter kendali yang tidak sah di XML 1.0 (agar berkas tidak rusak). */
    internal fun escape(text: String): String {
        val sb = StringBuilder(text.length + 16)
        for (ch in text) {
            when {
                ch == '&' -> sb.append("&amp;")
                ch == '<' -> sb.append("&lt;")
                ch == '>' -> sb.append("&gt;")
                ch == '"' -> sb.append("&quot;")
                ch == '\t' || ch == '\n' || ch == '\r' -> sb.append(ch)
                ch < ' ' || ch == '￾' || ch == '￿' -> Unit
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }

    // ---------- Paket .docx ----------

    private const val XML_HEADER = "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>"

    private fun writePackage(out: OutputStream, documentXml: String, images: List<ByteArray>) {
        val zip = ZipOutputStream(out)
        fun put(name: String, data: ByteArray) {
            zip.putNextEntry(ZipEntry(name))
            zip.write(data)
            zip.closeEntry()
        }
        fun put(name: String, text: String) = put(name, text.toByteArray(Charsets.UTF_8))

        put(
            "[Content_Types].xml",
            XML_HEADER + "<Types xmlns=\"http://schemas.openxmlformats.org/package/2006/content-types\">" +
                "<Default Extension=\"rels\" ContentType=\"application/vnd.openxmlformats-package.relationships+xml\"/>" +
                "<Default Extension=\"xml\" ContentType=\"application/xml\"/>" +
                "<Default Extension=\"png\" ContentType=\"image/png\"/>" +
                "<Override PartName=\"/word/document.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml\"/>" +
                "<Override PartName=\"/word/settings.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.wordprocessingml.settings+xml\"/>" +
                "<Override PartName=\"/docProps/core.xml\" ContentType=\"application/vnd.openxmlformats-package.core-properties+xml\"/>" +
                "<Override PartName=\"/docProps/app.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.extended-properties+xml\"/>" +
                "</Types>"
        )
        put(
            "_rels/.rels",
            XML_HEADER + "<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">" +
                "<Relationship Id=\"rId1\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument\" Target=\"word/document.xml\"/>" +
                "<Relationship Id=\"rId2\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/extended-properties\" Target=\"docProps/app.xml\"/>" +
                "<Relationship Id=\"rId3\" Type=\"http://schemas.openxmlformats.org/package/2006/relationships/metadata/core-properties\" Target=\"docProps/core.xml\"/>" +
                "</Relationships>"
        )
        val created = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US)
            .apply { timeZone = TimeZone.getTimeZone("UTC") }.format(Date())
        put(
            "docProps/core.xml",
            XML_HEADER + "<cp:coreProperties xmlns:cp=\"http://schemas.openxmlformats.org/package/2006/metadata/core-properties\" " +
                "xmlns:dc=\"http://purl.org/dc/elements/1.1/\" xmlns:dcterms=\"http://purl.org/dc/terms/\" " +
                "xmlns:xsi=\"http://www.w3.org/2001/XMLSchema-instance\">" +
                "<dc:title>Laporan Kerja</dc:title><dc:creator>Penagaya</dc:creator>" +
                "<dcterms:created xsi:type=\"dcterms:W3CDTF\">$created</dcterms:created></cp:coreProperties>"
        )
        put(
            "docProps/app.xml",
            XML_HEADER + "<Properties xmlns=\"http://schemas.openxmlformats.org/officeDocument/2006/extended-properties\">" +
                "<Application>Penagaya</Application></Properties>"
        )
        val rels = StringBuilder(
            XML_HEADER + "<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">" +
                "<Relationship Id=\"rIdSettings\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/settings\" Target=\"settings.xml\"/>"
        )
        images.forEachIndexed { i, _ ->
            rels.append("<Relationship Id=\"rIdImg${i + 1}\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/image\" Target=\"media/image${i + 1}.png\"/>")
        }
        rels.append("</Relationships>")
        put("word/_rels/document.xml.rels", rels.toString())
        put("word/settings.xml", XML_HEADER + "<w:settings xmlns:w=\"http://schemas.openxmlformats.org/wordprocessingml/2006/main\"/>")
        put("word/document.xml", documentXml)
        images.forEachIndexed { i, bytes -> put("word/media/image${i + 1}.png", bytes) }
        zip.finish()
    }
}

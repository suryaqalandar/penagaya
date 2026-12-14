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
 * tabel kegiatan (No. | Kegiatan | Pekerjaan | Tanggal) dan blok tanda tangan tanpa garis.
 */
object WordExporter {

    private const val PAGE_W = 11907 // A4 (twip)
    private const val PAGE_H = 16840
    private const val MARGIN = 1134 // 2 cm
    private const val CONTENT_W = PAGE_W - MARGIN * 2
    private const val EMU_PER_POINT = 12700L
    private const val SIG_MAX_W_EMU = 120 * EMU_PER_POINT // kotak tanda tangan maks. 120 × 60 pt,
    private const val SIG_MAX_H_EMU = 60 * EMU_PER_POINT  // perbandingan asli gambar dipertahankan
    private const val CELL_PAD_X = 100 // ±1,8 mm kiri-kanan isi sel
    private const val CELL_PAD_Y = 45  // ±0,8 mm atas-bawah isi sel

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
                val raw = runCatching { file.readBytes() }.getOrNull() ?: return ""
                // Buang ruang kosong di sekeliling coretan agar tanda tangan pas di atas nama
                val bytes = trimSignature(raw)
                images += bytes
                val n = images.size // 1, 2
                val (cx, cy) = fitSize(pngSize(bytes))
                return drawing(rId = "rIdImg$n", id = n, name = file.name, cx = cx, cy = cy)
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
            body.append(tableStart(listOf(labelW, dataW), borders = true))
            for (i in profileLabels.indices) {
                body.append(rowStart())
                body.append(cell(labelW, vCenter = true, content = p(run(profileLabels[i], bold = true), jc = "left", after = 0)))
                body.append(cell(dataW, vCenter = true, content = p(run(profileData[i], bold = true), jc = "left", after = 0)))
                body.append("</w:tr>")
            }
            body.append("</w:tbl>")
            body.append(p())

            // Tanggal cetak
            body.append(p(run(printedOnText), jc = "center", after = 200))

            // Tabel kegiatan
            // No. 6% | Kegiatan 30% | Pekerjaan 50% (uraian terpanjang) | Tanggal 14%
            val colW = listOf(0.06, 0.30, 0.50).map { (it * CONTENT_W).toInt() }.let { it + (CONTENT_W - it.sum()) }
            body.append(tableStart(colW, borders = true))
            body.append(rowStart(header = true)) // judul kolom diulang di tiap halaman
            listOf("No.", "Kegiatan", "Pekerjaan", "Tanggal").forEachIndexed { i, h ->
                body.append(cell(colW[i], vCenter = true, content = p(run(h, bold = true), jc = "center"), shade = true))
            }
            body.append("</w:tr>")
            val dateFormat = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
            activities.forEachIndexed { index, activity ->
                body.append(rowStart()) // baris tidak terpotong ke halaman berikutnya
                body.append(cell(colW[0], vCenter = true, content = p(run((index + 1).toString()), jc = "center")))
                body.append(cell(colW[1], vCenter = true, content = p(run(activity.activityName), jc = "left", before = 0, after = 0)))
                body.append(cell(colW[2], vCenter = true, content = p(run(activity.workDescription), jc = "left", before = 0, after = 0)))
                body.append(cell(colW[3], vCenter = true, content = p(run(dateFormat.format(Date(activity.date))), jc = "center")))
                body.append("</w:tr>")
            }
            body.append("</w:tbl>")
            body.append(p())

            // Blok tanda tangan (tanpa garis)
            val half = CONTENT_W / 2
            body.append(tableStart(listOf(half, CONTENT_W - half), borders = false, padded = false))
            fun sigRow(left: String, right: String) {
                body.append(rowStart())
                body.append(cell(half, false, p(run(left), jc = "left", after = 0)))
                body.append(cell(CONTENT_W - half, false, p(run(right), jc = "right", after = 0)))
                body.append("</w:tr>")
            }
            sigRow("Mengetahui,", "$lokasi, $tanggal")
            sigRow(pejabatKuaJabatan, jabatanPegawai)
            // Ruang tanda tangan setinggi tetap; gambar rata dengan nama di bawahnya (kiri | kanan)
            val sigRowH = (SIG_MAX_H_EMU / 635 + 200).toInt() // EMU → twip, ditambah sedikit jarak
            body.append("<w:tr><w:trPr><w:cantSplit/><w:trHeight w:val=\"$sigRowH\" w:hRule=\"exact\"/></w:trPr>")
            body.append(cell(half, true, p(signature(atasanSignatureFile), jc = "left", after = 0)))
            body.append(cell(CONTENT_W - half, true, p(signature(pegawaiSignatureFile), jc = "right", after = 0)))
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

    /** Tabel selebar isi halaman dengan lebar kolom tetap (tblGrid + layout fixed) agar rapi di semua aplikasi. */
    private fun tableStart(cols: List<Int>, borders: Boolean, padded: Boolean = true): String {
        val b = if (borders) {
            "<w:tblBorders>" + listOf("top", "left", "bottom", "right", "insideH", "insideV")
                .joinToString("") { "<w:$it w:val=\"single\" w:sz=\"4\" w:space=\"0\" w:color=\"000000\"/>" } + "</w:tblBorders>"
        } else "<w:tblBorders>" + listOf("top", "left", "bottom", "right", "insideH", "insideV")
            .joinToString("") { "<w:$it w:val=\"nil\"/>" } + "</w:tblBorders>"
        val padX = if (padded) CELL_PAD_X else 0
        val padY = if (padded) CELL_PAD_Y else 0
        val mar = "<w:tblCellMar><w:top w:w=\"$padY\" w:type=\"dxa\"/><w:left w:w=\"$padX\" w:type=\"dxa\"/>" +
            "<w:bottom w:w=\"$padY\" w:type=\"dxa\"/><w:right w:w=\"$padX\" w:type=\"dxa\"/></w:tblCellMar>"
        val grid = cols.joinToString("", "<w:tblGrid>", "</w:tblGrid>") { "<w:gridCol w:w=\"$it\"/>" }
        return "<w:tbl><w:tblPr><w:tblW w:w=\"${cols.sum()}\" w:type=\"dxa\"/>$b" +
            "<w:tblLayout w:type=\"fixed\"/>$mar</w:tblPr>$grid"
    }

    private fun rowStart(header: Boolean = false) =
        "<w:tr><w:trPr><w:cantSplit/>" + (if (header) "<w:tblHeader/>" else "") + "</w:trPr>"

    private fun cell(width: Int?, vCenter: Boolean, content: String, shade: Boolean = false): String {
        val pr = StringBuilder()
        if (width != null) pr.append("<w:tcW w:w=\"$width\" w:type=\"dxa\"/>")
        if (shade) pr.append("<w:shd w:val=\"clear\" w:color=\"auto\" w:fill=\"E7EEF7\"/>")
        if (vCenter) pr.append("<w:vAlign w:val=\"center\"/>")
        val tcPr = if (pr.isEmpty()) "" else "<w:tcPr>$pr</w:tcPr>"
        return "<w:tc>$tcPr$content</w:tc>"
    }

    /**
     * Pangkas area transparan/putih di sekitar coretan tanda tangan (gambar dari panel tanda tangan
     * berukuran selebar layar dengan coretan kecil di tengah). Bila gagal, gambar asli dipakai.
     */
    internal fun trimSignature(png: ByteArray): ByteArray = try {
        val src = android.graphics.BitmapFactory.decodeByteArray(png, 0, png.size)
        if (src == null) png else {
            val w = src.width; val h = src.height
            val px = IntArray(w * h).also { src.getPixels(it, 0, w, 0, 0, w, h) }
            var left = w; var top = h; var right = -1; var bottom = -1
            for (y in 0 until h) for (x in 0 until w) {
                val c = px[y * w + x]
                val a = c ushr 24
                val r = (c shr 16) and 0xFF; val g = (c shr 8) and 0xFF; val b = c and 0xFF
                if (a > 24 && !(r > 235 && g > 235 && b > 235)) {
                    if (x < left) left = x; if (x > right) right = x
                    if (y < top) top = y; if (y > bottom) bottom = y
                }
            }
            if (right < 0) png else {
                val pad = 6
                val l = (left - pad).coerceAtLeast(0); val t = (top - pad).coerceAtLeast(0)
                val r = (right + pad).coerceAtMost(w - 1); val b = (bottom + pad).coerceAtMost(h - 1)
                val cropped = android.graphics.Bitmap.createBitmap(src, l, t, r - l + 1, b - t + 1)
                java.io.ByteArrayOutputStream().use { out ->
                    cropped.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, out)
                    out.toByteArray()
                }
            }
        }
    } catch (_: Throwable) {
        png
    }

    /** Lebar × tinggi PNG (piksel) dari header IHDR; null bila bukan PNG. */
    internal fun pngSize(b: ByteArray): Pair<Int, Int>? {
        if (b.size < 24 || b[0] != 0x89.toByte() || b[1] != 'P'.code.toByte()) return null
        fun int(o: Int) = ((b[o].toInt() and 0xFF) shl 24) or ((b[o + 1].toInt() and 0xFF) shl 16) or
            ((b[o + 2].toInt() and 0xFF) shl 8) or (b[o + 3].toInt() and 0xFF)
        val w = int(16); val h = int(20)
        return if (w > 0 && h > 0) w to h else null
    }

    /** Ukuran gambar (EMU) yang muat di kotak tanda tangan tanpa mengubah perbandingan aslinya. */
    internal fun fitSize(px: Pair<Int, Int>?): Pair<Long, Long> {
        val (w, h) = px ?: return SIG_MAX_W_EMU to SIG_MAX_W_EMU / 2
        val scale = minOf(SIG_MAX_W_EMU.toDouble() / w, SIG_MAX_H_EMU.toDouble() / h)
        return (w * scale).toLong() to (h * scale).toLong()
    }

    private fun drawing(rId: String, id: Int, name: String, cx: Long, cy: Long): String {
        val descr = escape(name)
        return "<w:r><w:drawing><wp:inline distT=\"0\" distB=\"0\" distL=\"0\" distR=\"0\">" +
            "<wp:extent cx=\"$cx\" cy=\"$cy\"/>" +
            "<wp:docPr id=\"$id\" name=\"Gambar $id\" descr=\"$descr\"/>" +
            "<wp:cNvGraphicFramePr><a:graphicFrameLocks noChangeAspect=\"1\"/></wp:cNvGraphicFramePr>" +
            "<a:graphic><a:graphicData uri=\"http://schemas.openxmlformats.org/drawingml/2006/picture\">" +
            "<pic:pic><pic:nvPicPr><pic:cNvPr id=\"$id\" name=\"Gambar $id\" descr=\"$descr\"/>" +
            "<pic:cNvPicPr><a:picLocks noChangeAspect=\"1\"/></pic:cNvPicPr></pic:nvPicPr>" +
            "<pic:blipFill><a:blip r:embed=\"$rId\"/><a:stretch><a:fillRect/></a:stretch></pic:blipFill>" +
            "<pic:spPr><a:xfrm><a:off x=\"0\" y=\"0\"/><a:ext cx=\"$cx\" cy=\"$cy\"/></a:xfrm>" +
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
                "<Override PartName=\"/word/styles.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.wordprocessingml.styles+xml\"/>" +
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
                "<Relationship Id=\"rIdSettings\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/settings\" Target=\"settings.xml\"/>" +
                "<Relationship Id=\"rIdStyles\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles\" Target=\"styles.xml\"/>"
        )
        images.forEachIndexed { i, _ ->
            rels.append("<Relationship Id=\"rIdImg${i + 1}\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/image\" Target=\"media/image${i + 1}.png\"/>")
        }
        rels.append("</Relationships>")
        put("word/_rels/document.xml.rels", rels.toString())
        put("word/settings.xml", XML_HEADER + "<w:settings xmlns:w=\"http://schemas.openxmlformats.org/wordprocessingml/2006/main\"/>")
        // Huruf bawaan dokumen: Arial 10,5 pt, spasi tunggal (sama di Word, WPS, OfficeSuite, LibreOffice)
        put(
            "word/styles.xml",
            XML_HEADER + "<w:styles xmlns:w=\"http://schemas.openxmlformats.org/wordprocessingml/2006/main\">" +
                "<w:docDefaults><w:rPrDefault><w:rPr>" +
                "<w:rFonts w:ascii=\"Arial\" w:hAnsi=\"Arial\" w:cs=\"Arial\" w:eastAsia=\"Arial\"/>" +
                "<w:sz w:val=\"21\"/><w:szCs w:val=\"21\"/><w:lang w:val=\"id-ID\"/></w:rPr></w:rPrDefault>" +
                "<w:pPrDefault><w:pPr><w:spacing w:after=\"0\" w:line=\"240\" w:lineRule=\"auto\"/></w:pPr></w:pPrDefault>" +
                "</w:docDefaults>" +
                "<w:style w:type=\"paragraph\" w:default=\"1\" w:styleId=\"Normal\"><w:name w:val=\"Normal\"/></w:style>" +
                "<w:style w:type=\"table\" w:default=\"1\" w:styleId=\"TableNormal\"><w:name w:val=\"Normal Table\"/>" +
                "<w:tblPr><w:tblInd w:w=\"0\" w:type=\"dxa\"/></w:tblPr></w:style>" +
                "</w:styles>"
        )
        put("word/document.xml", documentXml)
        images.forEachIndexed { i, bytes -> put("word/media/image${i + 1}.png", bytes) }
        zip.finish()
    }
}

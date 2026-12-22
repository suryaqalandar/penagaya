package com.penagaya.util

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.StaticLayout
import android.text.TextDirectionHeuristics
import android.text.TextPaint
import android.text.style.StyleSpan
import android.util.Log
import com.penagaya.data.database.entity.Note
import com.penagaya.data.database.entity.UserProfile
import java.io.IOException
import java.io.OutputStream

object NoteExporter {

    // Standard A4 dimensions at 72 DPI (Points)
    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842

    // Professional balanced margins (approx 15.5mm / 0.6 inch)
    private const val MARGIN_LEFT = 44f
    private const val MARGIN_RIGHT = 44f
    private const val MARGIN_TOP = 44f
    private const val MARGIN_BOTTOM = 46f

    // Usable content area
    private const val CONTENT_WIDTH = PAGE_WIDTH - MARGIN_LEFT - MARGIN_RIGHT // 507f
    private const val MAX_CONTENT_Y = PAGE_HEIGHT - MARGIN_BOTTOM - 20f // 776f

    private sealed class ContentBlock {
        data class Paragraph(
            val content: String,
            val isList: Boolean = false,
            val bulletMarker: String = "",
            val indentLevel: Int = 0
        ) : ContentBlock()

        data class Heading(
            val content: String,
            val level: Int
        ) : ContentBlock()

        data class Blockquote(
            val content: String
        ) : ContentBlock()

        object Divider : ContentBlock()
        object BlankSpace : ContentBlock()
    }

    /**
     * Nama file ekspor = judul catatan apa adanya (tanpa awalan "Catatan_").
     * Karakter yang tidak boleh di nama file (/ \\ : * ? " < > |) dibuang, panjang dibatasi.
     */
    fun fileNameForTitle(title: String): String {
        val clean = title
            .replace(Regex("""[\\/:*?"<>|\u0000-\u001F]"""), " ")
            .replace(Regex("""\s+"""), " ")
            .trim().trim('.')
            .take(100).trim()
        return clean.ifBlank {
            "Catatan " + java.text.SimpleDateFormat("d MMM yyyy HH.mm", java.util.Locale("id", "ID")).format(java.util.Date())
        }
    }

    fun createNotePdfToStream(
        note: Note,
        userProfile: UserProfile?,
        outputStream: OutputStream
    ) {
        val pdfDocument = PdfDocument()
        var currentPage: PdfDocument.Page? = null
        var pageNumber = 1

        fun drawFooter(canvas: Canvas, pNumber: Int) {
            // Elegant thin footer divider
            val dividerPaint = Paint().apply {
                color = Color.parseColor("#E2E8F0")
                strokeWidth = 0.75f
                isAntiAlias = true
            }
            canvas.drawLine(MARGIN_LEFT, PAGE_HEIGHT - 32f, PAGE_WIDTH - MARGIN_RIGHT, PAGE_HEIGHT - 32f, dividerPaint)

            // App watermark on the left
            val leftPaint = TextPaint().apply {
                typeface = Typeface.DEFAULT
                textSize = 8f
                color = Color.parseColor("#94A3B8")
                isAntiAlias = true
                textAlign = Paint.Align.LEFT
            }
            canvas.drawText("Dibuat dengan aplikasi Penagaya", MARGIN_LEFT, PAGE_HEIGHT - 20f, leftPaint)

            // Page indicator on the right
            val rightPaint = TextPaint().apply {
                typeface = Typeface.DEFAULT
                textSize = 8f
                color = Color.parseColor("#94A3B8")
                isAntiAlias = true
                textAlign = Paint.Align.RIGHT
            }
            canvas.drawText("Halaman $pNumber", PAGE_WIDTH - MARGIN_RIGHT, PAGE_HEIGHT - 20f, rightPaint)
        }

        fun startNewPage(): Canvas {
            pageCanvasOverride?.let { return it(pageNumber++) }
            currentPage?.let { page ->
                drawFooter(page.canvas, pageNumber - 1)
                pdfDocument.finishPage(page)
            }
            val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber++).create()
            val newPage = pdfDocument.startPage(pageInfo)
            currentPage = newPage
            return newPage.canvas
        }

        try {
            Log.d("NoteExporter", "Starting Note PDF creation using native Android PdfDocument...")
            outputStream.flush()

            var canvas = startNewPage()
            var currentY = MARGIN_TOP

            // Determine accent color from note color
            val accentColor = try {
                if (note.color.isNotBlank() && note.color.startsWith("#") &&
                    note.color != "#3F3A3C" && note.color != "#E0E3EB"
                ) {
                    Color.parseColor(note.color)
                } else {
                    Color.parseColor("#0284C7") // Primary Penagaya Blue
                }
            } catch (e: Exception) {
                Color.parseColor("#0284C7")
            }

            // 1. User Profile Card (if available and contains non-empty info)
            if (userProfile != null) {
                val profileData = mutableListOf<Pair<String, String>>()
                if (userProfile.name.isNotBlank()) profileData.add("Nama" to userProfile.name)
                if (userProfile.nip.isNotBlank()) profileData.add("NIP" to userProfile.nip)
                if (userProfile.position.isNotBlank()) profileData.add("Jabatan" to userProfile.position)
                if (userProfile.rank.isNotBlank()) profileData.add("Pangkat" to userProfile.rank)
                if (userProfile.group.isNotBlank()) profileData.add("Golongan/Ruang" to userProfile.group)

                if (profileData.isNotEmpty()) {
                    val col1Width = CONTENT_WIDTH * 0.28f
                    val col2Width = CONTENT_WIDTH * 0.72f
                    val paddingH = 10f
                    val paddingV = 5.5f

                    val headerLabelPaint = TextPaint().apply {
                        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                        textSize = 9.5f
                        color = Color.parseColor("#475569") // Slate 600
                        isAntiAlias = true
                    }

                    val headerValuePaint = TextPaint().apply {
                        typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
                        textSize = 9.5f
                        color = Color.parseColor("#0F172A") // Slate 900
                        isAntiAlias = true
                    }

                    val borderPaint = Paint().apply {
                        color = Color.parseColor("#E2E8F0") // Slate 200
                        style = Paint.Style.STROKE
                        strokeWidth = 0.8f
                        isAntiAlias = true
                    }

                    val bgPaint = Paint().apply {
                        color = Color.parseColor("#F8FAFC") // Slate 50
                        style = Paint.Style.FILL
                        isAntiAlias = true
                    }

                    val dividerPaint = Paint().apply {
                        color = Color.parseColor("#EDF2F7")
                        style = Paint.Style.STROKE
                        strokeWidth = 0.5f
                        isAntiAlias = true
                    }

                    val rowLayouts = profileData.map { (label, value) ->
                        val labelLayout = StaticLayout.Builder.obtain(
                            label, 0, label.length, headerLabelPaint, (col1Width - 2 * paddingH).toInt().coerceAtLeast(10)
                        ).build()
                        val valText = value.ifBlank { "-" }
                        val valLayout = StaticLayout.Builder.obtain(
                            valText, 0, valText.length, headerValuePaint, (col2Width - 2 * paddingH).toInt().coerceAtLeast(10)
                        ).build()
                        val rowH = maxOf(labelLayout.height, valLayout.height) + 2 * paddingV
                        Triple(labelLayout, valLayout, rowH)
                    }

                    val totalTableHeight = rowLayouts.sumOf { it.third.toDouble() }.toFloat()

                    if (currentY + totalTableHeight > MAX_CONTENT_Y) {
                        canvas = startNewPage()
                        currentY = MARGIN_TOP
                    }

                    // Rounded card container
                    val tableRect = RectF(MARGIN_LEFT, currentY, MARGIN_LEFT + CONTENT_WIDTH, currentY + totalTableHeight)
                    canvas.drawRoundRect(tableRect, 6f, 6f, bgPaint)
                    canvas.drawRoundRect(tableRect, 6f, 6f, borderPaint)

                    var rowY = currentY
                    for ((index, row) in rowLayouts.withIndex()) {
                        val (labelLayout, valLayout, rowH) = row

                        // Vertical divider
                        canvas.drawLine(MARGIN_LEFT + col1Width, rowY, MARGIN_LEFT + col1Width, rowY + rowH, dividerPaint)

                        // Horizontal divider between rows
                        if (index > 0) {
                            canvas.drawLine(MARGIN_LEFT, rowY, MARGIN_LEFT + CONTENT_WIDTH, rowY, dividerPaint)
                        }

                        // Label text
                        canvas.save()
                        canvas.translate(MARGIN_LEFT + paddingH, rowY + paddingV)
                        labelLayout.draw(canvas)
                        canvas.restore()

                        // Value text
                        canvas.save()
                        canvas.translate(MARGIN_LEFT + col1Width + paddingH, rowY + paddingV)
                        valLayout.draw(canvas)
                        canvas.restore()

                        rowY += rowH
                    }

                    currentY += totalTableHeight + 18f
                }
            }

            // 2. Note Title (Clean without date or dividing line)
            if (note.title.isNotBlank()) {
                val titlePaint = TextPaint().apply {
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                    textSize = 17.5f
                    color = Color.parseColor("#0F172A") // Slate 900
                    isAntiAlias = true
                }

                val formattedTitle = MarkdownUtils.parseMarkdownToSpannable(note.title)
                val titleLayout = StaticLayout.Builder.obtain(
                    formattedTitle, 0, formattedTitle.length, titlePaint, CONTENT_WIDTH.toInt()
                )
                    .setAlignment(Layout.Alignment.ALIGN_CENTER)
                    .setTextDirection(TextDirectionHeuristics.FIRSTSTRONG_LTR)
                    .setLineSpacing(2f, 1.2f)
                    .build()

                if (currentY + titleLayout.height + 16f > MAX_CONTENT_Y) {
                    canvas = startNewPage()
                    currentY = MARGIN_TOP
                }

                canvas.save()
                canvas.translate(MARGIN_LEFT, currentY)
                titleLayout.draw(canvas)
                canvas.restore()

                currentY += titleLayout.height + 16f
            }

            // 3. Note Content Typography & Structure (Smart Organization + Mandatory Justification)
            val contentFontSize = if (note.textSize > 0f) {
                ((note.textSize - 12f) / 18f * 4f + 11f).coerceIn(10.5f, 15f)
            } else {
                11.5f
            }

            // Jarak mengikuti tampilan jawaban Pena AI: tinggi baris tetap (Latin 1,55×, paragraf
            // ber-huruf Arab 2,0× ukuran huruf), tanpa jarak tambahan antarbaris yang berurutan,
            // dan satu baris kosong = satu tinggi baris Latin.
            val bodyLineHeight = contentFontSize * BODY_LINE_EM
            val arabicLineHeight = contentFontSize * ARABIC_LINE_EM
            val paragraphSpacing = bodyLineHeight * 0.6f
            val emptyLineSpacing = bodyLineHeight
            val intraListSpacing = 4f
            val sameParagraphLineSpacing = 0f

            val bodyPaint = TextPaint().apply {
                typeface = Typeface.DEFAULT
                textSize = contentFontSize
                color = Color.parseColor("#1E293B") // Slate 800 - crisp, easy on the eyes
                isAntiAlias = true
                isSubpixelText = true
            }

            // Parse and tidy up messy content into structured, coherent blocks
            val blocks = parseContentIntoBlocks(note.content)

            for (blockIndex in blocks.indices) {
                val block = blocks[blockIndex]

                when (block) {
                    is ContentBlock.BlankSpace -> {
                        val prevBlock = blocks.getOrNull(blockIndex - 1)
                        val nextBlock = blocks.getOrNull(blockIndex + 1)
                        val isBetweenLists = prevBlock is ContentBlock.Paragraph && prevBlock.isList &&
                                             nextBlock is ContentBlock.Paragraph && nextBlock.isList
                        if (currentY > MARGIN_TOP) {
                            currentY += if (isBetweenLists) intraListSpacing else emptyLineSpacing
                        }
                        if (currentY > MAX_CONTENT_Y) {
                            canvas = startNewPage()
                            currentY = MARGIN_TOP
                        }
                    }

                    is ContentBlock.Divider -> {
                        currentY += 8f
                        if (currentY > MAX_CONTENT_Y) {
                            canvas = startNewPage()
                            currentY = MARGIN_TOP
                        }
                        val hrPaint = Paint().apply {
                            color = Color.parseColor("#CBD5E1")
                            strokeWidth = 0.8f
                            isAntiAlias = true
                        }
                        canvas.drawLine(MARGIN_LEFT, currentY, MARGIN_LEFT + CONTENT_WIDTH, currentY, hrPaint)
                        currentY += 10f
                    }

                    is ContentBlock.Heading -> {
                        val headingPaint = TextPaint(bodyPaint).apply {
                            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                            when (block.level) {
                                1 -> {
                                    textSize = contentFontSize * 1.35f
                                    color = Color.parseColor("#0F172A")
                                }
                                2 -> {
                                    textSize = contentFontSize * 1.20f
                                    color = Color.parseColor("#1E293B")
                                }
                                else -> {
                                    textSize = contentFontSize * 1.08f
                                    color = Color.parseColor("#334155")
                                }
                            }
                        }

                        val spaceAbove = when (block.level) {
                            1 -> if (currentY > MARGIN_TOP) 13f else 0f
                            2 -> if (currentY > MARGIN_TOP) 11f else 0f
                            else -> if (currentY > MARGIN_TOP) 9f else 0f
                        }
                        val spaceBelow = when (block.level) {
                            1 -> 6f
                            2 -> 5f
                            else -> 4f
                        }

                        currentY += spaceAbove
                        if (currentY + 45f > MAX_CONTENT_Y) {
                            canvas = startNewPage()
                            currentY = MARGIN_TOP
                        }

                        val formattedHeading = MarkdownUtils.parseMarkdownToSpannable(block.content)
                        val isArabic = containsArabic(formattedHeading)
                        val headingLayout = StaticLayout.Builder.obtain(
                            formattedHeading, 0, formattedHeading.length, headingPaint, CONTENT_WIDTH.toInt()
                        )
                            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                            .setTextDirection(if (isArabic) TextDirectionHeuristics.RTL else TextDirectionHeuristics.FIRSTSTRONG_LTR)
                            .setLineSpacing(2f, 1.2f)
                            .setIncludePad(true)
                            .setJustificationMode(Layout.JUSTIFICATION_MODE_INTER_WORD)
                            .build()

                        drawLayoutWithPagination(
                            layout = headingLayout,
                            drawLeft = MARGIN_LEFT,
                            drawWidth = CONTENT_WIDTH,
                            getCanvas = { canvas },
                            startNewPage = { canvas = startNewPage() },
                            getCurrentY = { currentY },
                            setCurrentY = { currentY = it }
                        )

                        currentY += spaceBelow
                    }

                    is ContentBlock.Blockquote -> {
                        val quotePaint = TextPaint(bodyPaint).apply {
                            typeface = Typeface.create(Typeface.DEFAULT, Typeface.ITALIC)
                            color = Color.parseColor("#334155")
                        }

                        val leftOffset = 16f
                        val layoutWidth = CONTENT_WIDTH - leftOffset
                        val formattedQuote = MarkdownUtils.parseMarkdownToSpannable(block.content)
                        val isArabic = containsArabic(formattedQuote)

                        val quoteLayout = StaticLayout.Builder.obtain(
                            formattedQuote, 0, formattedQuote.length, quotePaint, layoutWidth.toInt().coerceAtLeast(10)
                        )
                            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                            .setTextDirection(if (isArabic) TextDirectionHeuristics.RTL else TextDirectionHeuristics.FIRSTSTRONG_LTR)
                            .setLineSpacing(2.5f, 1.25f)
                            .setIncludePad(true)
                            .setJustificationMode(Layout.JUSTIFICATION_MODE_INTER_WORD)
                            .build()

                        drawLayoutWithPagination(
                            layout = quoteLayout,
                            drawLeft = MARGIN_LEFT + leftOffset,
                            drawWidth = layoutWidth,
                            getCanvas = { canvas },
                            startNewPage = { canvas = startNewPage() },
                            getCurrentY = { currentY },
                            setCurrentY = { currentY = it },
                            onDrawSlice = { activeSliceCanvas, sliceTop, sliceHeight ->
                                val quoteBarPaint = Paint().apply {
                                    color = accentColor
                                    strokeWidth = 2.5f
                                    style = Paint.Style.STROKE
                                    isAntiAlias = true
                                }
                                activeSliceCanvas.drawLine(MARGIN_LEFT + 4f, sliceTop, MARGIN_LEFT + 4f, sliceTop + sliceHeight, quoteBarPaint)
                            }
                        )

                        currentY += paragraphSpacing
                    }

                    is ContentBlock.Paragraph -> {
                        val formatted = MarkdownUtils.parseMarkdownToSpannable(block.content)
                        val isArabic = containsArabic(formatted)

                        var leftOffset = 0f
                        var hangingIndent = 0
                        var firstLineIndent = 0
                        val textToRender: CharSequence

                        if (block.isList) {
                            // Non-breaking space prevents justification stretch from expanding the gap between bullet and text
                            val bullet = "${block.bulletMarker}\u00A0"
                            val bulletSpannable = SpannableStringBuilder(bullet)
                            bulletSpannable.setSpan(StyleSpan(Typeface.BOLD), 0, block.bulletMarker.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                            textToRender = bulletSpannable.append(formatted)

                            firstLineIndent = (block.indentLevel * 14f).toInt()
                            val markerWidth = bodyPaint.measureText(bullet)
                            hangingIndent = (firstLineIndent + markerWidth).toInt()
                        } else {
                            textToRender = formatted
                        }

                        val layoutWidth = (CONTENT_WIDTH - leftOffset).toInt().coerceAtLeast(10)
                        // Keep every body paragraph, including list items, consistently justified.
                        val paragraphAlignment = Layout.Alignment.ALIGN_NORMAL

                        val lineHeightPx = if (ArabicText.containsArabicText(textToRender)) arabicLineHeight else bodyLineHeight
                        val sized = SpannableStringBuilder(textToRender).apply {
                            setSpan(ExactLineHeightSpan(lineHeightPx), 0, length, Spanned.SPAN_INCLUSIVE_EXCLUSIVE)
                        }
                        val layoutBuilder = StaticLayout.Builder.obtain(
                            sized, 0, sized.length, bodyPaint, layoutWidth
                        )
                            .setAlignment(paragraphAlignment)
                            .setTextDirection(if (isArabic) TextDirectionHeuristics.RTL else TextDirectionHeuristics.FIRSTSTRONG_LTR)
                            .setLineSpacing(0f, 1f)
                            .setIncludePad(false)

                        layoutBuilder.setJustificationMode(Layout.JUSTIFICATION_MODE_INTER_WORD)

                        if (block.isList && hangingIndent > 0) {
                            layoutBuilder.setIndents(intArrayOf(firstLineIndent, hangingIndent), null)
                        }

                        val layout = layoutBuilder.build()

                        drawLayoutWithPagination(
                            layout = layout,
                            drawLeft = MARGIN_LEFT + leftOffset,
                            drawWidth = layoutWidth.toFloat(),
                            getCanvas = { canvas },
                            startNewPage = { canvas = startNewPage() },
                            getCurrentY = { currentY },
                            setCurrentY = { currentY = it }
                        )

                        // Spacing below paragraph: compact between list items, ideal paragraph spacing otherwise
                        val nextBlock = blocks.getOrNull(blockIndex + 1)
                        val spaceBelow = if (block.isList && nextBlock is ContentBlock.Paragraph && nextBlock.isList) {
                            intraListSpacing
                        } else if (nextBlock is ContentBlock.BlankSpace || nextBlock == null) {
                            0f
                        } else if (!block.isList && nextBlock is ContentBlock.Paragraph && !nextBlock.isList) {
                            sameParagraphLineSpacing
                        } else {
                            paragraphSpacing
                        }
                        currentY += spaceBelow
                    }
                }
            }

            // Finish the last page
            currentPage?.let { page ->
                drawFooter(page.canvas, pageNumber - 1)
                pdfDocument.finishPage(page)
                currentPage = null
            }

            if (pageCanvasOverride != null) return // tes pratinjau: tidak ada halaman PDF
            pdfDocument.writeTo(outputStream)
            outputStream.flush()
            Log.d("NoteExporter", "Note PDF created successfully with clean layout & mandatory justification")

        } catch (e: Exception) {
            Log.e("NoteExporter", "Error creating Note PDF", e)
            throw IOException("Gagal ekspor Catatan ke PDF: ${e.message}", e)
        } finally {
            try {
                currentPage?.let {
                    pdfDocument.finishPage(it)
                }
            } catch (e: Exception) {
                // Ignore
            }
            try {
                pdfDocument.close()
            } catch (e: Exception) {
                // Ignore
            }
        }
    }

    private fun drawLayoutWithPagination(
        layout: StaticLayout,
        drawLeft: Float,
        drawWidth: Float,
        getCanvas: () -> Canvas,
        startNewPage: () -> Unit,
        getCurrentY: () -> Float,
        setCurrentY: (Float) -> Unit,
        onDrawSlice: ((canvas: Canvas, sliceTop: Float, sliceHeight: Float) -> Unit)? = null
    ) {
        var startLine = 0
        while (startLine < layout.lineCount) {
            var currentY = getCurrentY()
            val availableHeight = MAX_CONTENT_Y - currentY

            var endLine = startLine
            while (endLine < layout.lineCount) {
                val heightOfLines = layout.getLineBottom(endLine) - layout.getLineTop(startLine)
                if (heightOfLines <= availableHeight) {
                    endLine++
                } else {
                    break
                }
            }

            if (endLine == startLine) {
                if (currentY > MARGIN_TOP) {
                    startNewPage()
                    setCurrentY(MARGIN_TOP)
                    continue
                } else {
                    endLine = startLine + 1
                }
            }

            val sliceTop = layout.getLineTop(startLine)
            val sliceBottom = layout.getLineBottom(endLine - 1)
            val sliceHeight = (sliceBottom - sliceTop).toFloat()

            currentY = getCurrentY()
            val activeCanvas = getCanvas()
            onDrawSlice?.invoke(activeCanvas, currentY, sliceHeight)

            activeCanvas.save()
            // Sedikit kelonggaran di tepi atas/bawah layout agar harakat Arab tidak terpotong
            val padTop = if (startLine == 0) CLIP_PAD else 0f
            val padBottom = if (endLine == layout.lineCount) CLIP_PAD else 0f
            activeCanvas.clipRect(
                drawLeft - 2f,
                currentY - padTop,
                drawLeft + drawWidth + 2f,
                currentY + sliceHeight + padBottom
            )
            activeCanvas.translate(drawLeft, currentY - sliceTop)
            layout.draw(activeCanvas)
            activeCanvas.restore()

            setCurrentY(currentY + sliceHeight)
            startLine = endLine

            if (startLine < layout.lineCount) {
                startNewPage()
                setCurrentY(MARGIN_TOP)
            }
        }
    }

    private fun cleanAndNormalizeText(input: String): String {
        if (input.isBlank()) return ""

        // 1. Normalize line endings to \n
        var text = input.replace("\r\n", "\n").replace('\r', '\n')

        // 2. Collapse excessive blank lines (3 or more -> 2)
        text = text.replace(Regex("\n{3,}"), "\n\n")

        // 3. Normalize messy list bullets at line start (e.g. "-item" -> "- item", "*item" -> "* item", "1.item" -> "1. item")
        // Strictly avoid touching dividers (***, ---, ___) or bold/italic markers (**bold**, *bold*, etc.)
        text = text.replace(Regex("(?m)^(\\s*(?:[•●▪▫◦⁃‣]|(?<!\\*)\\*(?!\\*)|(?<!-)-(?!-)|(?<!\\+)\\+(?!\\+)))([a-zA-Z0-9\\p{L}])"), "$1 $2")
        text = text.replace(Regex("(?m)^(\\s*\\d+[.)])([a-zA-Z0-9\\p{L}])"), "$1 $2")

        return text
    }

    private fun parseContentIntoBlocks(rawText: String): List<ContentBlock> {
        val cleanedText = cleanAndNormalizeText(rawText)
        if (cleanedText.isBlank()) return emptyList()

        val rawLines = cleanedText.split('\n')
        val blocks = mutableListOf<ContentBlock>()

        for (rawLine in rawLines) {
            val trimmed = rawLine.trim()

            // 1. Blank line -> Paragraph separator
            if (trimmed.isEmpty()) {
                if (blocks.isNotEmpty() && blocks.last() !is ContentBlock.BlankSpace) {
                    blocks.add(ContentBlock.BlankSpace)
                }
                continue
            }

            // 2. Divider line (---, ***, ___, * * *, - - -, etc.)
            if (MarkdownUtils.isDividerLine(trimmed)) {
                blocks.add(ContentBlock.Divider)
                continue
            }

            // 3. Heading (#, ##, ###)
            if (trimmed.startsWith("# ") || trimmed.startsWith("## ") || trimmed.startsWith("### ")) {
                val level = when {
                    trimmed.startsWith("### ") -> 3
                    trimmed.startsWith("## ") -> 2
                    else -> 1
                }
                val headingText = trimmed.substring(level + 1).trim()
                blocks.add(ContentBlock.Heading(headingText, level))
                continue
            }

            // 4. Blockquote (> )
            if (trimmed.startsWith("> ")) {
                val quoteText = trimmed.substring(2).trim()
                blocks.add(ContentBlock.Blockquote(quoteText))
                continue
            }

            // 5. List item (•, -, *, +, ●, ▪, 1., a., i., [ ], [x], etc.)
            val listMatch = MarkdownUtils.listMarkerRegex.find(rawLine)
            if (listMatch != null) {
                val indentSpaces = listMatch.groupValues[1].replace("\t", "  ")
                val rawMarker = listMatch.groupValues[2].trim()
                val bulletMarker = when {
                    rawMarker in setOf("-", "*", "+", "•", "●", "▪", "▫", "◦", "⁃", "‣") -> "•"
                    rawMarker.contains("[x]", ignoreCase = true) -> "☑"
                    rawMarker.contains("[ ]") -> "☐"
                    else -> rawMarker
                }
                val itemText = listMatch.groupValues[3].trim()
                val indentLevel = (indentSpaces.length / 2).coerceAtMost(4)
                blocks.add(ContentBlock.Paragraph(itemText, isList = true, bulletMarker = bulletMarker, indentLevel = indentLevel))
                continue
            }

            // 6. Regular text line -> Each line is an independent ALINEA (paragraph)!
            val cleanLine = trimmed.replace(Regex(" {2,}"), " ")
            if (cleanLine.isNotEmpty()) {
                blocks.add(ContentBlock.Paragraph(cleanLine))
            }
        }

        return blocks
    }

    private fun containsArabic(text: CharSequence): Boolean {
        for (i in 0 until text.length) {
            val code = text[i].code
            if (code in 0x0600..0x06FF ||
                code in 0x0750..0x077F ||
                code in 0x08A0..0x08FF ||
                code in 0xFB50..0xFDFF ||
                code in 0xFE70..0xFEFF
            ) {
                return true
            }
        }
        return false
    }

    /** Hanya untuk tes: gambar halaman ke kanvas lain (mis. Bitmap) alih-alih PDF. */
    @androidx.annotation.VisibleForTesting
    internal var pageCanvasOverride: ((page: Int) -> Canvas)? = null

    private const val BODY_LINE_EM = 1.55f
    private const val ARABIC_LINE_EM = 2.0f
    private const val CLIP_PAD = 8f

    /** Tinggi baris tetap (seperti lineHeight di Compose); kelebihan/kekurangan dibagi rata atas-bawah. */
    private class ExactLineHeightSpan(private val heightPx: Float) : android.text.style.LineHeightSpan {
        override fun chooseHeight(
            text: CharSequence, start: Int, end: Int, spanstartv: Int, lineHeight: Int,
            fm: Paint.FontMetricsInt
        ) {
            val target = kotlin.math.round(heightPx).toInt()
            val current = fm.descent - fm.ascent
            if (current <= 0 || target <= 0) return
            val diff = target - current
            val up = diff / 2
            fm.ascent -= up
            fm.descent += diff - up
            fm.top = fm.ascent
            fm.bottom = fm.descent
        }
    }
}

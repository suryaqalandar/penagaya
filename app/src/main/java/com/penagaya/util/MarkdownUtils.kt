package com.penagaya.util

import android.graphics.Typeface
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.StrikethroughSpan
import android.text.style.StyleSpan
import android.text.style.UnderlineSpan
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration

import java.util.regex.Pattern

object MarkdownUtils {

    /**
     * Checks if a line is a horizontal divider/separator (e.g., ***, ---, ___, * * *, - - -, etc.)
     * according to Markdown/CommonMark standards.
     */
    fun isDividerLine(line: CharSequence): Boolean {
        val trimmed = line.trim()
        if (trimmed.length < 3) return false
        return Regex("^([*\\-_])(?:\\s*\\1){2,}$").matches(trimmed)
    }

    /**
     * Matches list bullet (*, -, +, •, ●, ▪, ▫, ◦, ⁃, ‣), checkboxes ([ ], [x]),
     * numbered lists (1., 1), (1), [1], 1.1), lettered lists (a., a), (a)), or Roman numerals (i., ii., I., II.).
     */
    val listMarkerRegex = Regex(
        "^(\\s*)([-*+]\\s*\\[[ xX]\\]|\\[[ xX]\\]|[•●▪▫◦⁃‣]|(?<!\\*)\\*(?!\\*)|(?<!-)-(?!-)|(?<!\\+)\\+(?!\\+)|\\(?\\d+(?:\\.\\d+)*[.)\\]]?|\\(?[a-zA-Z][.)\\]]|(?i:[ivxlcdm]+)[.)])(?:[\\s\\u00A0]+)(.*)$"
    )

    /**
     * Normalizes list markers into clean, uniform bullet points (•), checkboxes, or clean numbered markers.
     * Dividers (***, ---, ___) and bold markers (**...**) are strictly preserved and untouched.
     * Accurately preserves indentation for nested sub-bullets (e.g. from Gemini).
     */
    fun normalizeListFormatting(text: String): String = text
        .replace("\r\n", "\n")
        .replace('\r', '\n')
        .split('\n')
        .joinToString("\n") { line ->
            if (isDividerLine(line)) return@joinToString line

            // Normalize bolded numbered prefix like **1.**
            val cleanLine = Regex("^(\\s*)\\*\\*(\\d+[.)])\\*\\*(?:[\\s\\u00A0]+)?").replace(line, "$1$2 ")

            val match = listMarkerRegex.matchEntire(cleanLine) ?: return@joinToString line
            val indent = match.groupValues[1].replace("\t", "  ").take(8)
            val rawMarker = match.groupValues[2].trim()
            val marker = when {
                rawMarker in setOf("-", "*", "+", "•", "●", "▪", "▫", "◦", "⁃", "‣") -> "•"
                rawMarker.contains("[x]", ignoreCase = true) -> "☑"
                rawMarker.contains("[ ]") -> "☐"
                else -> rawMarker
            }
            val itemText = match.groupValues[3].trimStart()
            if (itemText.isEmpty()) "$indent$marker" else "$indent$marker $itemText"
        }

    enum class MarkdownStyle {
        BOLD, ITALIC, UNDERLINE, STRIKETHROUGH
    }

    data class StyleRange(val start: Int, val end: Int, val style: MarkdownStyle)
    private data class HiddenRange(val start: Int, val end: Int)

    data class FormattedMarkdown(
        val cleanText: String,
        val spans: List<StyleRange>
    )

    private val BOLD_ITALIC_PATTERNS = listOf(
        Pattern.compile("(?<!\\*)\\*\\*\\*(.*?)(?<!\\*)\\*\\*\\*(?!\\*)", Pattern.DOTALL),
        Pattern.compile("(?<!_)___(.*?)(?<!_)___(?!_)", Pattern.DOTALL)
    )

    private val BOLD_PATTERNS = listOf(
        Pattern.compile("(?<!\\*)\\*\\*(.*?)(?<!\\*)\\*\\*(?!\\*)", Pattern.DOTALL),
        Pattern.compile("(?<!_)__(.*?)(?<!_)__(?!_)", Pattern.DOTALL),
        Pattern.compile("<b(?:\\s+[^>]*)?>(.*?)<\\/b\\s*>", Pattern.CASE_INSENSITIVE or Pattern.DOTALL),
        Pattern.compile("<strong(?:\\s+[^>]*)?>(.*?)<\\/strong\\s*>", Pattern.CASE_INSENSITIVE or Pattern.DOTALL)
    )

    private val ITALIC_PATTERNS = listOf(
        Pattern.compile("(?<!_)_(?!_)(.*?)(?<!_)_(?!_)", Pattern.DOTALL),
        Pattern.compile("(?<!\\*)\\*(?!\\*)(.*?)(?<!\\*)\\*(?!\\*)", Pattern.DOTALL),
        Pattern.compile("<i(?:\\s+[^>]*)?>(.*?)<\\/i\\s*>", Pattern.CASE_INSENSITIVE or Pattern.DOTALL),
        Pattern.compile("<em(?:\\s+[^>]*)?>(.*?)<\\/em\\s*>", Pattern.CASE_INSENSITIVE or Pattern.DOTALL)
    )

    private val UNDERLINE_PATTERNS = listOf(
        Pattern.compile("<u(?:\\s+[^>]*)?>(.*?)<\\/u\\s*>", Pattern.CASE_INSENSITIVE or Pattern.DOTALL),
        Pattern.compile("<ins(?:\\s+[^>]*)?>(.*?)<\\/ins\\s*>", Pattern.CASE_INSENSITIVE or Pattern.DOTALL)
    )

    private val STRIKE_PATTERNS = listOf(
        Pattern.compile("~~(.*?)~~", Pattern.DOTALL),
        Pattern.compile("<s(?:\\s+[^>]*)?>(.*?)<\\/s\\s*>", Pattern.CASE_INSENSITIVE or Pattern.DOTALL),
        Pattern.compile("<del(?:\\s+[^>]*)?>(.*?)<\\/del\\s*>", Pattern.CASE_INSENSITIVE or Pattern.DOTALL),
        Pattern.compile("<strike(?:\\s+[^>]*)?>(.*?)<\\/strike\\s*>", Pattern.CASE_INSENSITIVE or Pattern.DOTALL)
    )

    /**
     * Parses markdown text and supported HTML tags into clean text and style ranges.
     * Supports arbitrary nesting, ordering, and combinations of:
     * - Bold: **...**, __...__, <b>, <strong>
     * - Italic: _..._, *...*, <i>, <em>
     * - Bold+Italic: ***...***, ___...___
     * - Underline: <u>, <ins>
     * - Strikethrough: ~~...~~, <s>, <del>, <strike>
     */
    fun parseMarkdownStructure(rawText: String): FormattedMarkdown {
        if (rawText.isEmpty()) return FormattedMarkdown("", emptyList())

        // Pasted rich text may store supported tags as escaped HTML entities.
        val decodedText = Regex(
            "&(?:lt|#0*60|#x0*3c);\\s*(/?)\\s*(u|ins|b|strong|i|em|s|del|strike)(?:\\s+[^&]*?)?\\s*&(?:gt|#0*62|#x0*3e);",
            RegexOption.IGNORE_CASE
        ).replace(rawText) { match -> "<${match.groupValues[1]}${match.groupValues[2]}>" }

        val hiddenRanges = ArrayList<HiddenRange>()
        val rawStyles = ArrayList<StyleRange>()

        fun addPatternMatches(pattern: Pattern, styles: List<MarkdownStyle>) {
            val matcher = pattern.matcher(decodedText)
            while (matcher.find()) {
                val start = matcher.start()
                val end = matcher.end()
                val contentStart = if (matcher.groupCount() >= 1) matcher.start(1) else start
                val contentEnd = if (matcher.groupCount() >= 1) matcher.end(1) else end

                if (contentStart > start) {
                    hiddenRanges.add(HiddenRange(start, contentStart))
                }
                if (end > contentEnd) {
                    hiddenRanges.add(HiddenRange(contentEnd, end))
                }
                if (contentEnd > contentStart) {
                    for (style in styles) {
                        rawStyles.add(StyleRange(contentStart, contentEnd, style))
                    }
                }
            }
        }

        BOLD_ITALIC_PATTERNS.forEach { addPatternMatches(it, listOf(MarkdownStyle.BOLD, MarkdownStyle.ITALIC)) }
        BOLD_PATTERNS.forEach { addPatternMatches(it, listOf(MarkdownStyle.BOLD)) }
        ITALIC_PATTERNS.forEach { addPatternMatches(it, listOf(MarkdownStyle.ITALIC)) }
        UNDERLINE_PATTERNS.forEach { addPatternMatches(it, listOf(MarkdownStyle.UNDERLINE)) }
        STRIKE_PATTERNS.forEach { addPatternMatches(it, listOf(MarkdownStyle.STRIKETHROUGH)) }

        // Sort and merge hidden ranges
        hiddenRanges.sortBy { it.start }
        val mergedHidden = ArrayList<HiddenRange>()
        if (hiddenRanges.isNotEmpty()) {
            var current = hiddenRanges[0]
            for (i in 1 until hiddenRanges.size) {
                val next = hiddenRanges[i]
                if (next.start <= current.end) {
                    current = HiddenRange(current.start, maxOf(current.end, next.end))
                } else {
                    mergedHidden.add(current)
                    current = next
                }
            }
            mergedHidden.add(current)
        }

        // Build transformed clean text and original-to-clean position mapping
        val cleanTextBuilder = StringBuilder()
        val originalToClean = IntArray(decodedText.length + 1)
        var currentOriginalIndex = 0
        var currentCleanIndex = 0
        var hiddenIndex = 0

        while (currentOriginalIndex < decodedText.length) {
            if (hiddenIndex < mergedHidden.size && currentOriginalIndex == mergedHidden[hiddenIndex].start) {
                val range = mergedHidden[hiddenIndex]
                for (i in range.start until range.end) {
                    if (i <= decodedText.length) originalToClean[i] = currentCleanIndex
                }
                currentOriginalIndex = range.end
                hiddenIndex++
            } else {
                cleanTextBuilder.append(decodedText[currentOriginalIndex])
                originalToClean[currentOriginalIndex] = currentCleanIndex
                currentOriginalIndex++
                currentCleanIndex++
            }
        }
        originalToClean[decodedText.length] = currentCleanIndex
        val cleanText = cleanTextBuilder.toString()

        // Map styles to clean text indices
        val mappedSpans = ArrayList<StyleRange>()
        for (span in rawStyles) {
            val cleanStart = originalToClean[minOf(span.start, originalToClean.lastIndex)]
            val cleanEnd = originalToClean[minOf(span.end, originalToClean.lastIndex)]
            if (cleanEnd > cleanStart) {
                mappedSpans.add(StyleRange(cleanStart, cleanEnd, span.style))
            }
        }

        return FormattedMarkdown(cleanText, mappedSpans)
    }

    /**
     * Parses markdown and HTML tags into Jetpack Compose AnnotatedString supporting
     * Bold, Italic, Underline, and Strikethrough in any combination or nesting.
     */
    fun parseMarkdown(text: String, baseColor: Color): AnnotatedString {
        val formatted = parseMarkdownStructure(text)
        return buildAnnotatedString {
            append(ArabicText.displayText(formatted.cleanText))
            if (length > 0) {
                addStyle(SpanStyle(color = baseColor), 0, length)
            }
            // Teks Arab: paragraf dari kanan & huruf sedikit lebih besar
            with(ArabicText) {
                applyArabicStyles(formatted.cleanText)
                applyTranslationItalic(formatted.cleanText)
            }
            for (span in formatted.spans) {
                val spanStyle = when (span.style) {
                    MarkdownStyle.BOLD -> SpanStyle(fontWeight = FontWeight.Bold)
                    MarkdownStyle.ITALIC -> SpanStyle(fontStyle = FontStyle.Italic)
                    MarkdownStyle.UNDERLINE -> SpanStyle(textDecoration = TextDecoration.Underline)
                    MarkdownStyle.STRIKETHROUGH -> SpanStyle(textDecoration = TextDecoration.LineThrough)
                }
                addStyle(spanStyle, span.start, span.end)
            }
        }
    }

    /**
     * Parses markdown and HTML tags into an Android CharSequence (SpannableStringBuilder)
     * supporting Bold, Italic, Underline, and Strikethrough in any combination or nesting.
     */
    fun parseMarkdownToSpannable(text: String): CharSequence {
        val formatted = parseMarkdownStructure(text)
        if (formatted.cleanText.isEmpty()) return ""

        val builder = SpannableStringBuilder(formatted.cleanText)

        val boldRanges = mutableListOf<Pair<Int, Int>>()
        val italicRanges = mutableListOf<Pair<Int, Int>>()

        for (span in formatted.spans) {
            when (span.style) {
                MarkdownStyle.BOLD -> boldRanges.add(span.start to span.end)
                MarkdownStyle.ITALIC -> italicRanges.add(span.start to span.end)
                MarkdownStyle.UNDERLINE -> {
                    builder.setSpan(UnderlineSpan(), span.start, span.end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                }
                MarkdownStyle.STRIKETHROUGH -> {
                    builder.setSpan(StrikethroughSpan(), span.start, span.end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                }
            }
        }

        for ((start, end) in boldRanges) {
            applyStyleSpan(builder, start, end, Typeface.BOLD)
        }
        for ((start, end) in italicRanges) {
            applyStyleSpan(builder, start, end, Typeface.ITALIC)
        }

        // Teks Arab: font Amiri & sedikit diperbesar (dipasang terakhir agar menimpa gaya lain)
        ArabicText.applyArabicSpans(builder)
        return builder
    }

    private fun applyStyleSpan(builder: SpannableStringBuilder, start: Int, end: Int, styleToAdd: Int) {
        if (end <= start) return

        data class ExistingStyle(val start: Int, val end: Int, val style: Int)

        val existingStyles = builder.getSpans(start, end, StyleSpan::class.java).map { span ->
            ExistingStyle(builder.getSpanStart(span), builder.getSpanEnd(span), span.style)
        }
        if (existingStyles.isEmpty()) {
            builder.setSpan(StyleSpan(styleToAdd), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            return
        }

        val boundaries = sortedSetOf(start, end)
        existingStyles.forEach { span ->
            boundaries.add(span.start)
            boundaries.add(span.end)
        }
        builder.getSpans(start, end, StyleSpan::class.java).forEach(builder::removeSpan)

        boundaries.zipWithNext().forEach { (segmentStart, segmentEnd) ->
            if (segmentStart >= segmentEnd) return@forEach
            var combinedStyle = if (segmentStart >= start && segmentEnd <= end) styleToAdd else 0
            existingStyles.forEach { span ->
                if (span.start <= segmentStart && span.end >= segmentEnd) {
                    combinedStyle = combinedStyle or span.style
                }
            }
            if (combinedStyle != 0) {
                builder.setSpan(
                    StyleSpan(combinedStyle),
                    segmentStart,
                    segmentEnd,
                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
                )
            }
        }
    }
}

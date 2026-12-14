package com.penagaya.util

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextDecoration
import java.util.regex.Pattern
import kotlin.math.min
import kotlin.math.max

class MarkdownVisualTransformation(private val color: Color) : VisualTransformation {

    companion object {
        private val BOLD_ITALIC_PATTERN = Pattern.compile("(?<!\\*)\\*\\*\\*(.*?)(?<!\\*)\\*\\*\\*(?!\\*)")
        private val BOLD_ITALIC_UNDER_PATTERN = Pattern.compile("(?<!_)___(.*?)(?<!_)___(?!_)")
        private val BOLD_PATTERN = Pattern.compile("(?<!\\*)\\*\\*(.*?)(?<!\\*)\\*\\*(?!\\*)")
        private val BOLD_UNDER_PATTERN = Pattern.compile("(?<!_)__(.*?)(?<!_)__(?!_)")
        private val BOLD_HTML_PATTERN = Pattern.compile("<b(?:\\s+[^>]*)?>(.*?)<\\/b\\s*>", Pattern.CASE_INSENSITIVE)
        private val STRONG_HTML_PATTERN = Pattern.compile("<strong(?:\\s+[^>]*)?>(.*?)<\\/strong\\s*>", Pattern.CASE_INSENSITIVE)
        private val ITALIC_PATTERN = Pattern.compile("(?<!_)_(?!_)(.*?)(?<!_)_(?!_)")
        private val ITALIC_STAR_PATTERN = Pattern.compile("(?<!\\*)\\*(?!\\*)(.*?)(?<!\\*)\\*(?!\\*)")
        private val ITALIC_HTML_PATTERN = Pattern.compile("<i(?:\\s+[^>]*)?>(.*?)<\\/i\\s*>", Pattern.CASE_INSENSITIVE)
        private val EM_HTML_PATTERN = Pattern.compile("<em(?:\\s+[^>]*)?>(.*?)<\\/em\\s*>", Pattern.CASE_INSENSITIVE)
        private val STRIKETHROUGH_PATTERN = Pattern.compile("~~(.*?)~~")
        private val STRIKE_HTML_PATTERN = Pattern.compile("<s(?:\\s+[^>]*)?>(.*?)<\\/s\\s*>", Pattern.CASE_INSENSITIVE)
        private val DEL_HTML_PATTERN = Pattern.compile("<del(?:\\s+[^>]*)?>(.*?)<\\/del\\s*>", Pattern.CASE_INSENSITIVE)
        private val UNDERLINE_PATTERN = Pattern.compile("<u(?:\\s+[^>]*)?>(.*?)<\\/u\\s*>", Pattern.CASE_INSENSITIVE)
        private val INS_HTML_PATTERN = Pattern.compile("<ins(?:\\s+[^>]*)?>(.*?)<\\/ins\\s*>", Pattern.CASE_INSENSITIVE)
    }

    private data class StyleSpan(val start: Int, val end: Int, val style: SpanStyle)
    private data class HiddenRange(val start: Int, val end: Int) // end is exclusive

    override fun filter(text: AnnotatedString): TransformedText {
        val rawText = text.text
        val hiddenRanges = ArrayList<HiddenRange>()
        val styleSpans = ArrayList<StyleSpan>()

        // Helper to add matches using capture group 1 as content
        fun addMatches(pattern: Pattern, style: SpanStyle) {
            val matcher = pattern.matcher(rawText)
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
                    styleSpans.add(StyleSpan(contentStart, contentEnd, style))
                }
            }
        }

        // Bold + Italic: ***text***, ___text___
        addMatches(BOLD_ITALIC_PATTERN, SpanStyle(fontWeight = FontWeight.Bold, fontStyle = FontStyle.Italic))
        addMatches(BOLD_ITALIC_UNDER_PATTERN, SpanStyle(fontWeight = FontWeight.Bold, fontStyle = FontStyle.Italic))

        // Bold: **text**, __text__, <b>text</b>, <strong>text</strong>
        addMatches(BOLD_PATTERN, SpanStyle(fontWeight = FontWeight.Bold))
        addMatches(BOLD_UNDER_PATTERN, SpanStyle(fontWeight = FontWeight.Bold))
        addMatches(BOLD_HTML_PATTERN, SpanStyle(fontWeight = FontWeight.Bold))
        addMatches(STRONG_HTML_PATTERN, SpanStyle(fontWeight = FontWeight.Bold))

        // Italic: _text_, *text*, <i>text</i>, <em>text</em>
        addMatches(ITALIC_PATTERN, SpanStyle(fontStyle = FontStyle.Italic))
        addMatches(ITALIC_STAR_PATTERN, SpanStyle(fontStyle = FontStyle.Italic))
        addMatches(ITALIC_HTML_PATTERN, SpanStyle(fontStyle = FontStyle.Italic))
        addMatches(EM_HTML_PATTERN, SpanStyle(fontStyle = FontStyle.Italic))

        // Strikethrough: ~~text~~, <s>text</s>, <del>text</del>
        addMatches(STRIKETHROUGH_PATTERN, SpanStyle(textDecoration = TextDecoration.LineThrough))
        addMatches(STRIKE_HTML_PATTERN, SpanStyle(textDecoration = TextDecoration.LineThrough))
        addMatches(DEL_HTML_PATTERN, SpanStyle(textDecoration = TextDecoration.LineThrough))

        // Underline: <u>text</u>, <ins>text</ins>
        addMatches(UNDERLINE_PATTERN, SpanStyle(textDecoration = TextDecoration.Underline))
        addMatches(INS_HTML_PATTERN, SpanStyle(textDecoration = TextDecoration.Underline))

        // Sort and merge hidden ranges
        hiddenRanges.sortBy { it.start }
        val mergedHidden = ArrayList<HiddenRange>()
        if (hiddenRanges.isNotEmpty()) {
            var current = hiddenRanges[0]
            for (i in 1 until hiddenRanges.size) {
                val next = hiddenRanges[i]
                if (next.start < current.end) {
                    // Overlap or adjacent, merge
                    current = HiddenRange(current.start, max(current.end, next.end))
                } else {
                    mergedHidden.add(current)
                    current = next
                }
            }
            mergedHidden.add(current)
        }

        // Build transformed text and mappings
        val transformedString = StringBuilder()
        val originalToTransformed = IntArray(rawText.length + 1)
        val transformedToOriginal = ArrayList<Int>()
        
        var currentOriginalIndex = 0
        var currentTransformedIndex = 0
        var hiddenIndex = 0

        while (currentOriginalIndex < rawText.length) {
            // Check if current index is start of a hidden range
            if (hiddenIndex < mergedHidden.size && currentOriginalIndex == mergedHidden[hiddenIndex].start) {
                val range = mergedHidden[hiddenIndex]
                // Skip this range
                // Map all indices in this range to the current transformed index
                for (i in range.start..range.end) {
                     if (i <= rawText.length) originalToTransformed[i] = currentTransformedIndex
                }
                currentOriginalIndex = range.end
                hiddenIndex++
            } else {
                // Not hidden, copy char
                transformedString.append(rawText[currentOriginalIndex])
                originalToTransformed[currentOriginalIndex] = currentTransformedIndex
                transformedToOriginal.add(currentOriginalIndex)
                currentOriginalIndex++
                currentTransformedIndex++
            }
        }
        originalToTransformed[rawText.length] = currentTransformedIndex
        transformedToOriginal.add(rawText.length)

        val annotatedString = buildAnnotatedString {
            append(ArabicText.displayText(transformedString.toString()))
            addStyle(SpanStyle(color = color), 0, length)
            
            // Teks Arab: paragraf dari kanan & huruf sedikit lebih besar
            with(ArabicText) {
                applyArabicStyles(transformedString.toString())
                applyTranslationItalic(transformedString.toString())
            }

            // Apply styles
            for (span in styleSpans) {
                // Map original start/end to transformed start/end
                val tStart = originalToTransformed[span.start]
                val tEnd = originalToTransformed[span.end]
                if (tEnd > tStart) {
                    addStyle(span.style, tStart, tEnd)
                }
            }
        }

        val offsetMapping = object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int {
                return originalToTransformed[min(offset, originalToTransformed.lastIndex)]
            }

            override fun transformedToOriginal(offset: Int): Int {
                return transformedToOriginal[min(offset, transformedToOriginal.lastIndex)]
            }
        }

        return TransformedText(annotatedString, offsetMapping)
    }
}

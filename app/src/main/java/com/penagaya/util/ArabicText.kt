package com.penagaya.util

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.ParagraphStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em

/**
 * Teks Arab di catatan:
 * - paragraf yang diawali huruf Arab ditulis dari KANAN (rata kanan, arah RTL);
 * - huruf Arab memakai font Amiri (naskh klasik, harakat jelas; lisensi SIL OFL, lihat docs/licenses),
 *   sedikit diperbesar dan diberi jarak baris lega agar harakat tidak bertumpuk;
 * - [separateArabicLines]: teks Arab yang menempel dengan terjemah Latin di satu baris dipisah.
 */
object ArabicText {
    /** Font Amiri untuk tampilan Compose (editor & daftar catatan). */
    val amiri = FontFamily(
        Font(com.penagaya.R.font.amiri_regular, FontWeight.Normal),
        Font(com.penagaya.R.font.amiri_bold, FontWeight.Bold)
    )

    /** Typeface Amiri untuk PDF (Canvas/StaticLayout); diisi di [init]. */
    @Volatile var amiriTypeface: android.graphics.Typeface? = null
        private set
    @Volatile var amiriBoldTypeface: android.graphics.Typeface? = null
        private set

    fun init(context: android.content.Context) {
        runCatching {
            amiriTypeface = androidx.core.content.res.ResourcesCompat.getFont(context, com.penagaya.R.font.amiri_regular)
            amiriBoldTypeface = androidx.core.content.res.ResourcesCompat.getFont(context, com.penagaya.R.font.amiri_bold)
        }
    }

    private const val AR = "\\u0600-\\u06FF\\u0750-\\u077F\\u08A0-\\u08FF\\uFB50-\\uFDFF\\uFE70-\\uFEFF"
    private val arabicRun = Regex("[$AR][$AR\\s]*[$AR]|[$AR]")
    // Rangkaian Arab panjang (≥ 12 karakter, termasuk spasi & harakat) yang menempel dengan teks Latin
    private val arabicThenLatin = Regex("([$AR][$AR\\s]{10,}[$AR])[ \\t]+(?=[A-Za-z(\"“'])")
    private val latinThenArabic = Regex("(?<=[A-Za-z0-9.,:;!?\"”')\\]])[ \\t]+(?=[$AR][$AR\\s]{10,}[$AR])")

    fun isArabic(c: Char): Boolean =
        c in '\u0600'..'\u06FF' || c in '\u0750'..'\u077F' || c in '\u08A0'..'\u08FF' ||
            c in '\uFB50'..'\uFDFF' || c in '\uFE70'..'\uFEFF'

    /** True bila huruf pertama (bukan angka/tanda baca) pada baris adalah huruf Arab. */
    fun startsWithArabic(line: String): Boolean {
        for (c in line) {
            if (isArabic(c) && Character.isLetter(c)) return true
            if (Character.isLetter(c)) return false
        }
        return false
    }

    /** Pisahkan teks Arab panjang dari teks Latin yang menempel di baris yang sama. */
    fun separateArabicLines(line: String): String =
        line.replace(arabicThenLatin, "$1\n").replace(latinThenArabic, "\n")

    /**
     * Tambahkan gaya Arab pada teks yang sudah final (tanpa penanda format):
     * paragraf Arab → rata kanan & RTL; huruf Arab → 1,3× lebih besar.
     */
    /** Ukuran huruf Arab relatif terhadap huruf catatan. */
    private const val ARABIC_SCALE = 1.1f

    /**
     * Jarak baris KHUSUS paragraf yang memuat teks Arab (kelipatan ukuran huruf catatan).
     * Tinggi alami baris Amiri ±1,76× ukuran hurufnya (ascent 1124 + descent 634 per 1000);
     * pada skala 1,1× itu = 1,93× → 2,0 agar harakat antarbaris tidak bertabrakan.
     * Paragraf Latin biasa tetap memakai jarak baris normal catatan.
     */
    private const val ARABIC_LINE_HEIGHT_EM = 2.0f

    private const val ZWSP = '\u200B'

    fun containsArabicText(text: CharSequence): Boolean {
        var n = 0
        for (c in text) if (isArabic(c) && Character.isLetter(c) && ++n >= 2) return true
        return false
    }

    /**
     * Teks tampilan: setiap '\n' (kecuali yang paling akhir) diganti spasi nol-lebar (U+200B).
     * Panjang teks tetap sama (posisi kursor editor tidak berubah); pergantian baris dibuat oleh
     * gaya paragraf di [applyArabicStyles]. Ini perlu karena Compose menambahkan baris kosong ekstra
     * bila sebuah paragraf bergaya berakhir dengan '\n'.
     */
    fun displayText(text: String): String {
        if (!containsArabicText(text)) return text
        val chars = text.toCharArray()
        for (i in 0 until chars.size - 1) if (chars[i] == '\n') chars[i] = ZWSP
        return String(chars)
    }

    /**
     * Gaya teks Arab. [text] = teks ASLI (dengan '\n'), sedangkan yang di-append ke builder adalah
     * [displayText] (panjang sama).
     * - Huruf Arab: font Amiri, 1,1×.
     * - Paragraf diawali huruf Arab: dari kanan, rata kanan, jarak baris 2,0.
     * - Paragraf Latin berisi kata Arab: jarak baris 2,0. Paragraf lain: gaya normal catatan.
     */
    fun AnnotatedString.Builder.applyArabicStyles(text: String) {
        if (!containsArabicText(text)) return
        var start = 0
        while (start < text.length) {
            val nl = text.indexOf('\n', start)
            // Rentang paragraf mencakup penanda barisnya (ZWSP); '\n' terakhir tetap '\n' asli
            val end = if (nl < 0) text.length else nl + 1
            val paragraph = text.substring(start, if (nl < 0) text.length else nl)
            val style = when {
                startsWithArabic(paragraph) -> ParagraphStyle(
                    textAlign = TextAlign.Right,
                    textDirection = TextDirection.Rtl,
                    lineHeight = ARABIC_LINE_HEIGHT_EM.em
                )
                containsArabicText(paragraph) -> ParagraphStyle(lineHeight = ARABIC_LINE_HEIGHT_EM.em)
                else -> ParagraphStyle()
            }
            addStyle(style, start, end)
            start = end
        }
        arabicRun.findAll(text).forEach { m ->
            if (m.value.count { isArabic(it) && Character.isLetter(it) } >= 2) {
                addStyle(SpanStyle(fontSize = ARABIC_SCALE.em, fontFamily = amiri), m.range.first, m.range.last + 1)
            }
        }
    }

    private val sourceOnly = Regex("""^\s*[(\[].*[)\]]\s*[.,;]?\s*$""")
    private val trailingSource = Regex("""\s*\((?:QS|Q\.S|HR|H\.R|HR\.|Muttafaq|Lihat|[A-Z][^()]{0,80}(?:juz|hlm|hal|no\.|halaman)[^()]*)[^()]*\)\s*[.,;]?\s*$""")

    /**
     * Rentang TERJEMAH yang dicetak miring: baris Latin tepat di bawah paragraf Arab (ayat, hadis,
     * ibarat kitab). Keterangan sumber di akhir baris, mis. "(QS. Al-Baqarah [2]: 153)" atau
     * "(HR. Muslim no. 2588)", tidak ikut dimiringkan.
     */
    fun translationRanges(text: String): List<IntRange> {
        val result = mutableListOf<IntRange>()
        var prevArabic = false
        var start = 0
        while (start <= text.length) {
            val nl = text.indexOf('\n', start).let { if (it < 0) text.length else it }
            val line = text.substring(start, nl)
            when {
                line.isBlank() -> prevArabic = false
                startsWithArabic(line) -> prevArabic = true
                else -> {
                    if (prevArabic && !sourceOnly.matches(line)) {
                        val src = trailingSource.find(line)
                        val endExclusive = start + (src?.range?.first ?: line.length)
                        val first = start + (line.length - line.trimStart().length)
                        val last = endExclusive - 1
                        if (last >= first) result.add(first..last)
                    }
                    prevArabic = false
                }
            }
            if (nl >= text.length) break
            start = nl + 1
        }
        return result
    }

    /** Miringkan terjemah (Compose). [text] = teks dengan posisi sama seperti yang di-append. */
    fun AnnotatedString.Builder.applyTranslationItalic(text: String) {
        translationRanges(text).forEach { r ->
            addStyle(SpanStyle(fontStyle = androidx.compose.ui.text.font.FontStyle.Italic), r.first, r.last + 1)
        }
    }

    /** Rangkaian huruf Arab (untuk PDF): pasang font Amiri & perbesar sedikit. */
    fun applyArabicSpans(builder: android.text.SpannableStringBuilder) {
        val text = builder.toString()
        // Terjemah di bawah teks Arab dicetak miring
        translationRanges(text).forEach { r ->
            builder.setSpan(
                android.text.style.StyleSpan(android.graphics.Typeface.ITALIC),
                r.first, r.last + 1, android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
            )
        }
        arabicRun.findAll(text).forEach { m ->
            if (m.value.count { isArabic(it) && Character.isLetter(it) } < 2) return@forEach
            val start = m.range.first
            val end = m.range.last + 1
            builder.setSpan(android.text.style.RelativeSizeSpan(1.1f), start, end, android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            amiriTypeface?.let { tf ->
                builder.setSpan(AmiriTypefaceSpan(tf, amiriBoldTypeface), start, end, android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            }
        }
    }

    /** Span typeface yang bekerja di semua versi Android (TypefaceSpan(Typeface) baru ada di API 28). */
    private class AmiriTypefaceSpan(
        private val regular: android.graphics.Typeface,
        private val bold: android.graphics.Typeface?
    ) : android.text.style.MetricAffectingSpan() {
        private fun apply(paint: android.text.TextPaint) {
            val wantBold = paint.typeface?.isBold == true || paint.isFakeBoldText
            paint.typeface = if (wantBold && bold != null) bold else regular
            paint.isFakeBoldText = false
        }
        override fun updateMeasureState(paint: android.text.TextPaint) = apply(paint)
        override fun updateDrawState(tp: android.text.TextPaint) = apply(tp)
    }
}

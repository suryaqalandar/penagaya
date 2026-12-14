package com.penagaya.util

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.ParagraphStyle
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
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
    private const val ARABIC_SCALE = 1.15f

    /**
     * Jarak baris paragraf Arab. Tinggi alami baris Amiri ±1,76× ukuran hurufnya (ascent 1124 +
     * descent 634 per 1000), jadi 2,3 em (≈ 2× ukuran huruf Arab) menyisakan ruang agar harakat
     * baris atas dan bawah tidak bertabrakan.
     */
    private const val ARABIC_LINE_HEIGHT_EM = 2.3f
    /** Paragraf Latin yang memuat kata/kalimat Arab: diberi jarak baris lebih lega juga. */
    private const val MIXED_LINE_HEIGHT_EM = 2.1f

    fun AnnotatedString.Builder.applyArabicStyles(text: String) {
        var start = 0
        while (start <= text.length) {
            val nl = text.indexOf('\n', start).let { if (it < 0) text.length else it }
            val paragraph = text.substring(start, nl)
            // Rentang gaya paragraf MENCAKUP '\n' penutupnya. Tanpa itu, '\n' tersisa menjadi
            // paragraf kosong tersendiri sehingga muncul baris kosong ekstra di bawah teks Arab.
            val paragraphEnd = if (nl < text.length) nl + 1 else nl
            if (paragraph.isNotBlank()) {
                val arabicLetters = paragraph.count { isArabic(it) && Character.isLetter(it) }
                if (startsWithArabic(paragraph)) {
                    addStyle(
                        ParagraphStyle(
                            textAlign = TextAlign.Right,
                            textDirection = TextDirection.Rtl,
                            lineHeight = ARABIC_LINE_HEIGHT_EM.em,
                            // Ruang ekstra di bawah baris terakhir dibuang agar terjemah di bawahnya
                            // tidak terlalu jauh; ruang antar-baris Arab tetap lega.
                            lineHeightStyle = LineHeightStyle(
                                alignment = LineHeightStyle.Alignment.Center,
                                trim = LineHeightStyle.Trim.LastLineBottom
                            )
                        ),
                        start, paragraphEnd
                    )
                } else if (arabicLetters >= 2) {
                    addStyle(ParagraphStyle(lineHeight = MIXED_LINE_HEIGHT_EM.em), start, paragraphEnd)
                }
            }
            if (nl >= text.length) break
            start = nl + 1
        }
        arabicRun.findAll(text).forEach { m ->
            if (m.value.count { isArabic(it) && Character.isLetter(it) } >= 2) {
                addStyle(SpanStyle(fontSize = ARABIC_SCALE.em, fontFamily = amiri), m.range.first, m.range.last + 1)
            }
        }
    }

    /** Rangkaian huruf Arab (untuk PDF): pasang font Amiri & perbesar sedikit. */
    fun applyArabicSpans(builder: android.text.SpannableStringBuilder) {
        val text = builder.toString()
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

package com.penagaya.ui

import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp

/** Batas pembesaran huruf aplikasi. Huruf tetap ikut membesar hingga 130%, lebih dari itu tata letak rusak. */
const val MAX_APP_FONT_SCALE = 1.3f

/**
 * Teks satu baris yang mengecil otomatis bila tidak muat (mis. tanggal, label tombol, chip).
 * Tidak pernah pecah ke baris kedua.
 */
@Composable
fun AutoSizeText(
    text: String,
    modifier: Modifier = Modifier,
    fontSize: TextUnit,
    color: Color = Color.Unspecified,
    fontWeight: FontWeight? = null,
    textAlign: TextAlign? = null,
    letterSpacing: TextUnit = TextUnit.Unspecified,
    style: TextStyle = LocalTextStyle.current,
    minScale: Float = 0.6f,
    /** Bila diisi, teks berwarna ini yang digambar (mis. "AI" merah pada "Pena AI"). */
    annotated: androidx.compose.ui.text.AnnotatedString? = null
) {
    var scale by remember(text, fontSize) { mutableStateOf(1f) }
    var ready by remember(text, fontSize) { mutableStateOf(false) }
    Text(
        text = annotated ?: androidx.compose.ui.text.AnnotatedString(text),
        modifier = modifier.drawWithContent { if (ready) drawContent() },
        fontSize = fontSize * scale,
        color = color,
        fontWeight = fontWeight,
        textAlign = textAlign,
        letterSpacing = letterSpacing,
        style = style,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Clip,
        onTextLayout = { result ->
            if (result.hasVisualOverflow && scale > minScale) {
                scale = (scale * 0.92f).coerceAtLeast(minScale)
            } else {
                ready = true
            }
        }
    )
}

/**
 * Ukuran sp yang hanya boleh membesar sampai [maxScale] mengikuti setelan huruf HP.
 * Untuk teks di ruang sempit berukuran tetap, seperti sel kalender.
 */
@Composable
fun cappedSp(value: Float, maxScale: Float = 1.1f): TextUnit {
    val fontScale = LocalDensity.current.fontScale
    return if (fontScale <= maxScale) value.sp else (value * maxScale / fontScale).sp
}

/** Lebar layar "efektif" dalam dp setelah memperhitungkan ukuran huruf (makin besar huruf, makin sempit). */
@Composable
fun effectiveWidthDp(): Float {
    val widthDp = LocalConfiguration.current.screenWidthDp.toFloat()
    return widthDp / LocalDensity.current.fontScale.coerceAtLeast(1f)
}

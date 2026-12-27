package com.penagaya.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.background
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.penagaya.ui.theme.AppFonts
import kotlin.math.ceil

/**
 * Latar utama Penagaya yang digambar kode (bukan gambar tetap): badan polos, bagian atas hijau bermotif mandala,
 * dibatasi kubah emas. Semua ukuran memakai dp, jadi kubah selalu utuh dan tajam di setiap rasio, resolusi,
 * kerapatan layar, bentang (lipat, tablet) dan tinggi layar, termasuk lanskap.
 */
object BatikLatar {
    val Teal = Color(0xFF38625F)
    val MandalaLine = Color(0xFF5A7D7A)
    val Gold = Color(0xFFE9B535)
    val BodyLight = Color(0xFFFFFEFB)
    val BodyDark = Color(0xFF1F2125)

    /** Lebar kubah paling besar dan bagian tinggi layar paling banyak yang boleh dipakai kubah. */
    const val MAX_ARCH_DP = 560f
    const val MAX_ARCH_HEIGHT_FRACTION = 0.24f
    const val STROKE_DP = 7f
    /** Jarak antarmandala, letak pusatnya dari tepi atas, dan tebal garisnya. */
    const val MANDALA_DP = 150f
    const val MANDALA_TOP_DP = 44f
    const val MANDALA_LINE_DP = 1.25f

    /** Titik kurva sisi kiri kubah pada kanvas acuan selebar 1080 (dicerminkan untuk sisi kanan). */
    private val LEFT = floatArrayOf(
        0f, 290f, 40f, 290f, 60f, 215f, 150f, 205f, 200f, 200f, 230f, 215f, 240f, 215f,
        250f, 160f, 300f, 100f, 420f, 70f, 490f, 50f, 525f, 40f, 540f, 8f
    )
    private const val BASE = 290f
    private const val REF = 1080f

    data class Arch(val width: Float, val left: Float, val baseY: Float, val peakY: Float)

    /** Ukuran kubah untuk layar w×h piksel dengan kerapatan density (piksel per dp). */
    fun arch(w: Float, h: Float, density: Float): Arch {
        val byHeight = h * MAX_ARCH_HEIGHT_FRACTION / (BASE / REF)
        val u = minOf(w, MAX_ARCH_DP * density, byHeight)
        val s = u / REF
        return Arch(width = u, left = (w - u) / 2f, baseY = BASE * s, peakY = 8f * s)
    }

    /** Garis kubah dari tepi kiri ke tepi kanan layar. */
    fun archPath(w: Float, a: Arch): Path {
        val s = a.width / REF
        fun x(v: Float) = a.left + v * s
        fun y(v: Float) = v * s
        val p = Path()
        p.moveTo(0f, y(LEFT[1])); p.lineTo(x(LEFT[0]), y(LEFT[1]))
        var i = 2
        while (i < LEFT.size) {
            p.cubicTo(x(LEFT[i]), y(LEFT[i + 1]), x(LEFT[i + 2]), y(LEFT[i + 3]), x(LEFT[i + 4]), y(LEFT[i + 5])); i += 6
        }
        // Sisi kanan: cermin sisi kiri, dijalani dari puncak ke tepi
        val n = LEFT.size / 2
        fun mx(k: Int) = a.left + (REF - LEFT[2 * k]) * s
        fun my(k: Int) = LEFT[2 * k + 1] * s
        var k = n - 1
        while (k >= 3) {
            p.cubicTo(mx(k - 1), my(k - 1), mx(k - 2), my(k - 2), mx(k - 3), my(k - 3)); k -= 3
        }
        p.lineTo(w, y(LEFT[1]))
        return p
    }

    /** Satu goresan motif: bentuk tertutup diisi warna dasar dulu supaya menutupi lapisan di belakangnya. */
    private enum class Ink { SHAPE, LINE, DOT }
    private class Goresan(val path: Path, val ink: Ink)

    /** Perangkai satu mandala berpusat di (0, 0). Kelopak digambar menghadap ke atas lalu diputar. */
    private class Motif {
        val strokes = mutableListOf<Goresan>()
        private var angle = 0f

        fun around(n: Int, offsetDeg: Float = 0f, part: Motif.() -> Unit) {
            repeat(n) { angle = 360f * it / n + offsetDeg; part() }
            angle = 0f
        }
        private fun add(ink: Ink, build: Path.() -> Unit) {
            val p = Path().apply(build)
            if (angle != 0f) p.transform(Matrix().apply { rotateZ(angle) })
            strokes += Goresan(p, ink)
        }
        fun ring(y: Float, r: Float) = add(Ink.SHAPE) { addOval(Rect(Offset(0f, -y), r)) }
        fun dot(y: Float, r: Float) = add(Ink.DOT) { addOval(Rect(Offset(0f, -y), r)) }
        fun stem(from: Float, to: Float) = add(Ink.LINE) { moveTo(0f, -from); lineTo(0f, -to) }

        /** Kelopak teratai berujung lancip dari jarak a sampai b. */
        fun lotus(a: Float, b: Float, w: Float) = add(Ink.SHAPE) {
            val m = b - a
            moveTo(0f, -a)
            cubicTo(w * .9f, -a - .12f * m, w * 1.15f, -a - .55f * m, w * .42f, -a - .78f * m)
            cubicTo(w * .2f, -a - .86f * m, w * .06f, -a - .93f * m, 0f, -b)
            cubicTo(-w * .06f, -a - .93f * m, -w * .2f, -a - .86f * m, -w * .42f, -a - .78f * m)
            cubicTo(-w * 1.15f, -a - .55f * m, -w * .9f, -a - .12f * m, 0f, -a); close()
        }
        /** Kelopak melati berujung bulat. */
        fun petal(a: Float, b: Float, w: Float) = add(Ink.SHAPE) {
            val m = b - a
            moveTo(0f, -a)
            cubicTo(w * .35f, -a - .35f * m, w, -a - .5f * m, w, -a - .72f * m)
            cubicTo(w, -b - .03f * m, -w, -b - .03f * m, -w, -a - .72f * m)
            cubicTo(-w, -a - .5f * m, -w * .35f, -a - .35f * m, 0f, -a); close()
        }
        fun leaves(a: Float, b: Float, w: Float) = listOf(1f, -1f).forEach { q ->
            add(Ink.SHAPE) {
                val m = b - a
                moveTo(0f, -a)
                cubicTo(q * w * 1.2f, -a - .05f * m, q * w * 1.5f, -a - .7f * m, q * w * .55f, -b)
                cubicTo(q * w * .75f, -a - .6f * m, q * w * .1f, -a - .5f * m, 0f, -a); close()
            }
        }
        fun tendrils(a: Float, b: Float, w: Float) = listOf(1f, -1f).forEach { q ->
            add(Ink.LINE) {
                val m = b - a
                moveTo(0f, -a)
                cubicTo(q * w * .2f, -a - .5f * m, q * w * 1.1f, -a - .45f * m, q * w, -a - .8f * m)
                cubicTo(q * w * .9f, -b - .08f * m, q * w * .3f, -b, q * w * .45f, -a - .72f * m)
            }
        }
    }

    /** Mandala utama: melati delapan kelopak, dua lapis teratai, cincin manik, dan tepi kelopak bulat. */
    private fun largeMandala(r: Float) = Motif().apply {
        around(16) { petal(.55f * r, r, .21f * r); petal(.62f * r, .93f * r, .13f * r); ring(.83f * r, .045f * r) }
        ring(0f, .74f * r)
        around(48) { dot(.695f * r, .013f * r) }
        ring(0f, .65f * r)
        around(8, 22.5f) { lotus(.2f * r, .645f * r, .19f * r); tendrils(.36f * r, .56f * r, .075f * r); ring(.44f * r, .02f * r) }
        around(8) { lotus(.16f * r, .6f * r, .125f * r); leaves(.27f * r, .42f * r, .045f * r); ring(.475f * r, .022f * r) }
        ring(0f, .27f * r)
        around(8) { petal(.09f * r, .25f * r, .055f * r) }
        ring(0f, .095f * r); ring(0f, .045f * r)
    }.strokes

    /** Mandala kecil pengisi sela di antara empat mandala utama. */
    private fun smallMandala(r: Float) = Motif().apply {
        around(8, 22.5f) { stem(.5f * r, r); ring(1.05f * r, .075f * r) }
        around(8) { lotus(.3f * r, 1.06f * r, .3f * r); leaves(.5f * r, .78f * r, .1f * r) }
        ring(0f, .42f * r)
        around(8) { petal(.14f * r, .39f * r, .095f * r) }
        ring(0f, .13f * r)
    }.strokes

    /** Mandala utama berpusat di sudut kiri atas, garisnya saja (putih di atas bening), untuk hiasan kepala halaman lain. */
    fun DrawScope.drawMandalaSudut(r: Float) {
        val stroke = Stroke(width = MANDALA_LINE_DP * density, cap = StrokeCap.Round, join = StrokeJoin.Round)
        largeMandala(r).forEach { s ->
            if (s.ink == Ink.SHAPE) drawPath(s.path, Color.Black, blendMode = androidx.compose.ui.graphics.BlendMode.Clear)
            if (s.ink == Ink.DOT) drawPath(s.path, Color.White) else drawPath(s.path, Color.White, style = stroke)
        }
    }

    /** Susunan mandala selebar layar, simetris terhadap puncak kubah; bunga utuh jatuh di kiri dan kanan kubah. */
    fun DrawScope.drawMandala() {
        val p = MANDALA_DP * density
        val top = MANDALA_TOP_DP * density
        val stroke = Stroke(width = MANDALA_LINE_DP * density, cap = StrokeCap.Round, join = StrokeJoin.Round)
        fun DrawScope.motif(strokes: List<Goresan>, x: Float, y: Float, reach: Float) {
            if (x + reach < 0f || x - reach > size.width || y + reach < 0f || y - reach > size.height) return
            translate(x, y) {
                strokes.forEach { s ->
                    if (s.ink == Ink.SHAPE) drawPath(s.path, Teal)
                    if (s.ink == Ink.DOT) drawPath(s.path, MandalaLine) else drawPath(s.path, MandalaLine, style = stroke)
                }
            }
        }
        drawRect(Teal)
        val small = smallMandala(p * .313f)
        val large = largeMandala(p / 2f)
        val cols = (size.width / p / 2f).toInt() + 2
        val rows = (size.height / p).toInt() + 1
        for (j in -1..rows) for (i in -cols..cols) motif(small, size.width / 2f + (i + .5f) * p, top + (j + .5f) * p, p * .37f)
        for (j in -1..rows) for (i in -cols..cols) motif(large, size.width / 2f + i * p, top + j * p, p * .52f)
    }
}

@Composable
fun BatikLatarDrawn(isDarkTheme: Boolean, modifier: Modifier = Modifier, showFooter: Boolean = true) {
    Box(modifier.fillMaxSize().background(if (isDarkTheme) BatikLatar.BodyDark else BatikLatar.BodyLight)) {
        Spacer(Modifier.fillMaxSize().clipToBounds().drawWithCache {
            val a = BatikLatar.arch(size.width, size.height, density)
            val arch = BatikLatar.archPath(size.width, a)
            val top = Path().apply {
                addPath(arch); lineTo(size.width, 0f); lineTo(0f, 0f); close()
            }
            val gold = Stroke(width = BatikLatar.STROKE_DP * density, cap = StrokeCap.Round, join = StrokeJoin.Round)
            // Motifnya ratusan goresan: digambar sekali seukuran piksel layar, lalu dipakai ulang di setiap bingkai
            val area = Size(ceil(size.width).coerceAtLeast(1f), ceil(a.baseY + BatikLatar.STROKE_DP * density).coerceAtLeast(1f))
            val pattern = ImageBitmap(area.width.toInt(), area.height.toInt())
            CanvasDrawScope().draw(this, layoutDirection, Canvas(pattern), area) { with(BatikLatar) { drawMandala() } }
            onDrawBehind {
                clipPath(top) { drawImage(pattern) }
                drawPath(arch, BatikLatar.Gold, style = gold)
            }
        })
        // Tulisan kecil di kaki layar tidak ikut membesar, supaya tidak menyentuh bar menu di atasnya
        val kaki = (15f / LocalDensity.current.fontScale.coerceAtLeast(1f)).sp
        if (showFooter) Row(
            Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("pena", color = Color(0xFF1AA592), fontFamily = AppFonts.ui, fontWeight = FontWeight.SemiBold, fontSize = kaki, lineHeight = kaki * 1.2f)
            Box(
                Modifier.padding(horizontal = 4.dp).size(5.dp)
                    .background(if (isDarkTheme) Color(0xFF4CAF7A) else Color(0xFF2F8055), GenericShape { s, _ ->
                        moveTo(s.width / 2, 0f); lineTo(s.width, s.height / 2); lineTo(s.width / 2, s.height); lineTo(0f, s.height / 2); close()
                    })
            )
            Text("gaya", color = if (isDarkTheme) Color(0xFF4CAF7A) else Color(0xFF2F8055), fontFamily = AppFonts.ui, fontWeight = FontWeight.SemiBold, fontSize = kaki, lineHeight = kaki * 1.2f)
        }
    }
}


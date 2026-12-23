package com.penagaya.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.penagaya.ui.theme.AppFonts
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * Latar utama Penagaya yang digambar kode (bukan gambar tetap): badan polos, bagian atas hijau bermotif kawung,
 * dibatasi kubah emas. Semua ukuran memakai dp, jadi kubah selalu utuh dan tajam di setiap rasio, resolusi,
 * kerapatan layar, bentang (lipat, tablet) dan tinggi layar, termasuk lanskap.
 */
object BatikLatar {
    val Teal = Color(0xFF38625F)
    val Gold = Color(0xFFE9B535)
    val BodyLight = Color(0xFFFFFEFB)
    val BodyDark = Color(0xFF1F2125)

    /** Lebar kubah paling besar dan bagian tinggi layar paling banyak yang boleh dipakai kubah. */
    const val MAX_ARCH_DP = 560f
    const val MAX_ARCH_HEIGHT_FRACTION = 0.24f
    const val STROKE_DP = 7f
    const val KAWUNG_DP = 40f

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

    /** Motif kawung: empat kelopak lonjong bersilang yang ujungnya bersentuhan dengan kawung sebelahnya. */
    fun kawung(w: Float, h: Float, density: Float): Pair<Path, Path> {
        val p = KAWUNG_DP * density
        val lines = Path(); val dots = Path()
        val petals = (0 until 4).map { k ->
            val ang = (Math.PI / 4 + Math.PI / 2 * k).toFloat()
            val outer = Path().apply { addOval(Rect(-0.334f * p, -0.17f * p, 0.334f * p, 0.17f * p)) }
            val inner = Path().apply { addOval(Rect(-0.12f * p + 0.05f * p, -0.055f * p, 0.12f * p + 0.05f * p, 0.055f * p)) }
            val m = Matrix().apply { rotateZ(Math.toDegrees(ang.toDouble()).toFloat()) }
            outer.transform(m); inner.transform(m)
            Triple(outer, inner, Offset(0.374f * p * cos(ang), 0.374f * p * sin(ang)))
        }
        val star = Path().apply {
            val s = 0.07f * p
            moveTo(0f, -s); lineTo(s * 0.3f, -s * 0.3f); lineTo(s, 0f); lineTo(s * 0.3f, s * 0.3f)
            lineTo(0f, s); lineTo(-s * 0.3f, s * 0.3f); lineTo(-s, 0f); lineTo(-s * 0.3f, -s * 0.3f); close()
        }
        val off = (w / 2f) % p
        var j = -1
        while (j * p < h + p) {
            var i = -1
            while (off + i * p < w + p) {
                val c = Offset(off + i * p, j * p)
                petals.forEach { (o, inn, d) -> lines.addPath(o, c + d); lines.addPath(inn, c + d) }
                dots.addPath(star, c)
                dots.addOval(Rect(center = c + Offset(p / 2, p / 2), radius = 0.035f * p))
                i++
            }
            j++
        }
        return lines to dots
    }
}

@Composable
fun BatikLatarDrawn(isDarkTheme: Boolean, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxSize().background(if (isDarkTheme) BatikLatar.BodyDark else BatikLatar.BodyLight)) {
        Canvas(Modifier.fillMaxSize().clipToBounds()) {
            val a = BatikLatar.arch(size.width, size.height, density)
            val arch = BatikLatar.archPath(size.width, a)
            val top = Path().apply {
                addPath(arch); lineTo(size.width, 0f); lineTo(0f, 0f); close()
            }
            clipPath(top) {
                drawRect(BatikLatar.Teal)
                val (lines, dots) = BatikLatar.kawung(size.width, a.baseY + 2 * BatikLatar.STROKE_DP * density, density)
                drawPath(lines, Color.White.copy(alpha = 0.11f), style = Stroke(width = 1.2f * density))
                drawPath(dots, Color.White.copy(alpha = 0.11f))
            }
            drawPath(arch, BatikLatar.Gold, style = Stroke(width = BatikLatar.STROKE_DP * density, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
        Row(
            Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("pena", color = Color(0xFF1AA592), fontFamily = AppFonts.ui, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
            Box(
                Modifier.padding(horizontal = 4.dp).size(5.dp)
                    .background(if (isDarkTheme) Color(0xFF4CAF7A) else Color(0xFF2F8055), GenericShape { s, _ ->
                        moveTo(s.width / 2, 0f); lineTo(s.width, s.height / 2); lineTo(s.width / 2, s.height); lineTo(0f, s.height / 2); close()
                    })
            )
            Text("gaya", color = if (isDarkTheme) Color(0xFF4CAF7A) else Color(0xFF2F8055), fontFamily = AppFonts.ui, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
        }
    }
}


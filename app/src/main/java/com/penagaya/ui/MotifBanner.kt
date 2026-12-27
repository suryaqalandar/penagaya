package com.penagaya.ui

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import java.util.Locale
import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin

/** Motif banner, satu untuk tiap layanan. Semuanya garis putih tipis yang digambar kode, tajam di setiap kerapatan layar. */
enum class MotifBanner { KAWUNG, BINTANG, PARANG, MEGA, ANYAMAN, FALAK }

/** Warna dan motif banner sebuah halaman. */
data class WarnaBanner(val motif: MotifBanner, val atas: Color, val bawah: Color, val atasGelap: Color, val bawahGelap: Color) {
    fun isi(gelap: Boolean) = Brush.verticalGradient(if (gelap) listOf(atasGelap, bawahGelap) else listOf(atas, bawah))
}

object Banner {
    val Asn = WarnaBanner(MotifBanner.KAWUNG, Color(0xFF3A2F9B), Color(0xFF4A3FB8), Color(0xFF1F1B55), Color(0xFF2B2670))
    val Sso = WarnaBanner(MotifBanner.BINTANG, Color(0xFF14532D), Color(0xFF1C6B3B), Color(0xFF0F3822), Color(0xFF164D2E))
    val Epa = WarnaBanner(MotifBanner.PARANG, Color(0xFF33438F), Color(0xFF4458B0), Color(0xFF1B2250), Color(0xFF262F66))
    val Pusaka = WarnaBanner(MotifBanner.MEGA, Color(0xFF0C4A6E), Color(0xFF12648F), Color(0xFF0A2E45), Color(0xFF0F4261))
    val Pi7 = WarnaBanner(MotifBanner.ANYAMAN, Color(0xFF8F3010), Color(0xFFB0441A), Color(0xFF4E1E0D), Color(0xFF692A13))
    /** Biru laut yang sama dengan kepala halaman SKP. */
    val Kalender = WarnaBanner(MotifBanner.FALAK, WarnaKepala.atas(false), WarnaKepala.bawah(false), WarnaKepala.atas(true), WarnaKepala.bawah(true))
}

/** Satu ubin motif dalam dp, diulang ke seluruh bidang sesudah diputar [putar] derajat. */
private class Ubin(val lebar: Float, val tinggi: Float, val putar: Float, d: String) { val jalur: Path = PathParser().parsePathString(d).toPath() }

private fun n(x: Double) = "%.2f".format(Locale.US, x)
private fun rad(d: Double) = d * PI / 180
private fun elips(cx: Double, cy: Double, rx: Double, ry: Double, putar: Double = 0.0): String {
    val x = rx * cos(rad(putar)); val y = rx * sin(rad(putar)); val r = "A${n(rx)} ${n(ry)} ${n(putar)} 1 0"
    return "M${n(cx - x)} ${n(cy - y)}$r ${n(cx + x)} ${n(cy + y)}$r ${n(cx - x)} ${n(cy - y)}Z"
}
private fun bintang(cx: Double, cy: Double, r: Double, ujung: Int, dalam: Double, putar: Double = 0.0) = (0 until ujung * 2).joinToString("L", "M", "Z") { i ->
    val j = if (i % 2 == 0) r else r * dalam; val a = rad(putar + i * 180.0 / ujung); "${n(cx + j * cos(a))} ${n(cy + j * sin(a))}"
}
private fun garis(cx: Double, cy: Double, a: Double, dari: Double, sampai: Double) = "M${n(cx + dari * cos(rad(a)))} ${n(cy + dari * sin(rad(a)))}L${n(cx + sampai * cos(rad(a)))} ${n(cy + sampai * sin(rad(a)))}"
private fun wajik(x: Double, y: Double, r: Double) = "M${n(x - r)} ${n(y)}L${n(x)} ${n(y - r)}L${n(x + r)} ${n(y)}L${n(x)} ${n(y + r)}Z"

/** Kawung: empat biji aren bertemu di tengah. */
private val KAWUNG by lazy {
    Ubin(46f, 46f, 0f, listOf(0.0 to 0.0, 23.0 to 23.0).joinToString("") { (x, y) ->
        listOf(45.0, 135.0, 225.0, 315.0).joinToString("") { a -> elips(x + 11.5 * cos(rad(a)), y + 11.5 * sin(rad(a)), 10.6, 6.4, a) + garis(x, y, a, 7.0, 15.0) } + elips(x, y, 1.6, 1.6)
    })
}
/** Bintang delapan yang saling terhubung. */
private val BINTANG by lazy {
    Ubin(56f, 56f, 0f, bintang(28.0, 28.0, 22.0, 8, .765) + bintang(28.0, 28.0, 13.0, 8, .765, 22.5) + elips(28.0, 28.0, 4.0, 4.0) +
        listOf(0.0, 90.0, 180.0, 270.0).joinToString("") { garis(28.0, 28.0, it, 22.0, 28.0) + garis(28.0, 28.0, it + 45, 22.0, 30.8) } + wajik(0.0, 0.0, 12.4) + wajik(0.0, 0.0, 6.0))
}
/** Parang: lengkung yang bersambung miring, disela wajik kecil. */
private val PARANG by lazy {
    fun s(d: Double) = "M${n(-15 + d)} 34C${n(-3 + d)} 34 ${n(2 + d)} 27 ${n(2 + d)} 20C${n(2 + d)} 13 ${n(7 + d)} 6 ${n(19 + d)} 6C${n(12 + d)} 10 ${n(10 + d)} 15 ${n(10 + d)} 20C${n(10 + d)} 27 ${n(5 + d)} 34 ${n(-15 + d)} 34Z"
    fun m(x: Double) = "M${n(x - 4)} 0L${n(x)} -3L${n(x + 4)} 0L${n(x)} 3Z"
    Ubin(30f, 40f, -45f, s(0.0) + s(15.0) + "M0 0H30" + m(7.5) + m(22.5))
}
/** Mega mendung: awan berlapis. */
private val MEGA by lazy {
    fun awan(cx: Double, cy: Double) = listOf(.8, .624, .456, .296).joinToString("") { z ->
        fun p(x: Double, y: Double) = "${n(cx + x * z)} ${n(cy + y * z)}"
        fun a(r: Double, x: Double, y: Double) = "A${n(r * z)} ${n(r * z)} 0 0 1 ${p(x, y)}"
        "M${p(-46.0, 10.0)}${a(11.0, -34.0, -6.0)}${a(14.0, -10.0, -18.0)}${a(15.0, 18.0, -14.0)}${a(13.0, 38.0, -2.0)}${a(9.0, 50.0, 10.0)}Q${p(24.0, 16.0)} ${p(2.0, 11.0)}Q${p(-20.0, 6.0)} ${p(-46.0, 10.0)}Z"
    }
    Ubin(132f, 74f, 0f, awan(34.0, 24.0) + awan(100.0, 61.0))
}
/** Anyaman bambu. */
private val ANYAMAN by lazy {
    Ubin(40f, 40f, 45f, listOf(Triple(0, 0, false), Triple(20, 0, true), Triple(0, 20, true), Triple(20, 20, false)).joinToString("") { (x, y, tegak) ->
        (0..3).joinToString("") { i -> val d = 3 + i * 4.7; if (tegak) "M${n(x + d)} ${y + 1.5}V${y + 18.5}" else "M${x + 1.5} ${n(y + d)}H${x + 18.5}" }
    })
}
/** Falak: lintasan bulan sabit dari tepi kanan dan bintang kecil. Satu gambar selebar bidangnya, bukan ubin. */
private fun falak(l: Double, t: Double): String {
    val cx = l + 2; val cy = t * .65
    val lintasan = listOf(34.0, 62.0, 92.0, 124.0, 158.0).joinToString("") { elips(cx, cy, it, it) }
    val bulan = listOf(92.0 to 112.0, 92.0 to 168.0, 124.0 to 138.0, 124.0 to 196.0, 158.0 to 158.0, 158.0 to 206.0, 62.0 to 125.0).joinToString("") { (r, a) ->
        val x = cx + r * cos(rad(a)); val y = cy - r * sin(rad(a)); "M${n(x - 2)} ${n(y - 6)}A6 6 0 1 0 ${n(x + 5)} ${n(y + 3.5)}A5 5 0 0 1 ${n(x - 2)} ${n(y - 6)}Z"
    }
    return lintasan + bulan + listOf(Triple(40, 22, 4.0), Triple(96, 70, 3.0), Triple(150, 30, 3.4), Triple(20, 96, 3.0), Triple(120, 112, 4.0)).joinToString("") { (x, y, r) -> bintang(x.toDouble(), y.toDouble(), r, 4, .35) }
}

private fun DrawScope.gambarMotif(m: MotifBanner) {
    val tebal = Stroke(1.1f, cap = StrokeCap.Round, join = StrokeJoin.Round); val l = size.width / density; val t = size.height / density
    scale(density, density, Offset.Zero) {
        val u = when (m) { MotifBanner.KAWUNG -> KAWUNG; MotifBanner.BINTANG -> BINTANG; MotifBanner.PARANG -> PARANG; MotifBanner.MEGA -> MEGA; MotifBanner.ANYAMAN -> ANYAMAN; MotifBanner.FALAK -> null }
        if (u == null) { drawPath(PathParser().parsePathString(falak(l.toDouble(), t.toDouble())).toPath(), Color.White, style = tebal); return@scale }
        // Sudut bidang dilihat dari ubin yang sudah diputar, supaya seluruh bidang tertutup
        val c = cos(rad(-u.putar.toDouble())).toFloat(); val s = sin(rad(-u.putar.toDouble())).toFloat()
        val sudut = listOf(0f to 0f, l to 0f, 0f to t, l to t).map { (x, y) -> (x * c - y * s) to (x * s + y * c) }
        rotate(u.putar, Offset.Zero) {
            for (i in floor(sudut.minOf { it.first } / u.lebar).toInt() - 1..ceil(sudut.maxOf { it.first } / u.lebar).toInt() + 1)
                for (j in floor(sudut.minOf { it.second } / u.tinggi).toInt() - 1..ceil(sudut.maxOf { it.second } / u.tinggi).toInt() + 1)
                    translate(i * u.lebar, j * u.tinggi) { drawPath(u.jalur, Color.White, style = tebal) }
        }
    }
    // Memudar ke kiri supaya judul tetap mudah dibaca
    drawRect(Brush.horizontalGradient(0f to Color.White.copy(alpha = 0.25f), 0.6f to Color.White.copy(alpha = 0.6f), 1f to Color.White), blendMode = BlendMode.DstIn)
}

/** Latar banner: warna layanan dan motifnya, sampai ke balik bilah status. [lengkung]: sudut bawah yang membulat. */
fun Modifier.banner(b: WarnaBanner, gelap: Boolean, lengkung: Dp = 0.dp): Modifier =
    clip(androidx.compose.foundation.shape.RoundedCornerShape(bottomStart = lengkung, bottomEnd = lengkung)).drawWithCache {
        // Goresannya banyak: digambar sekali seukuran bidangnya, lalu dipakai ulang di setiap bingkai
        val ukuran = Size(ceil(size.width).coerceAtLeast(1f), ceil(size.height).coerceAtLeast(1f)); val gambar = ImageBitmap(ukuran.width.toInt(), ukuran.height.toInt())
        CanvasDrawScope().draw(this, layoutDirection, Canvas(gambar), ukuran) { gambarMotif(b.motif) }
        val isi = b.isi(gelap)
        onDrawBehind { drawRect(isi); drawImage(gambar, alpha = 0.17f) }
    }

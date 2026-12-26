package com.penagaya.util

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.SweepGradient
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.ceil
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * Isi foto (atau pratinjau kamera) yang sudah dikecilkan dan diburamkan, bahan panel kaca Minimal Glass.
 * Ukurannya tetap (sisi pendek [WatermarkGlass.SCENE] piksel) apa pun resolusi asalnya, sehingga kaca di pratinjau
 * dan di foto sama.
 */
class GlassScene internal constructor(internal val width: Int, internal val height: Int, internal val pixels: IntArray) {
    // Panel terakhir disimpan: gambar ulang tanpa perubahan latar tidak menghitung lagi
    internal var panelKey: String? = null
    internal var panel: Bitmap? = null
}

/** Panel kaca gelap: latar foto diburamkan, dibiaskan di tepi, digelapkan agar teks putih terbaca, dan diberi kilau tepi. */
object WatermarkGlass {
    internal const val SCENE = 180
    private const val BLUR = 2

    /** Lengkung sudut panel dan peta mini (satuan u = lebar/485). */
    const val RADIUS = 24f
    const val MAP_RADIUS = 14f

    private const val STEP = 1.5f // satu piksel panel = 1,5 u; isinya buram, jadi tidak perlu lebih rapat
    private const val LENS = 19f
    private const val SATURATION = 1.5f
    private const val TINT = 0.60f

    /** Siapkan latar kaca dari foto/pratinjau yang menutupi seluruh bingkai. Aman dipanggil di luar thread utama. */
    fun scene(source: Bitmap): GlassScene {
        val k = SCENE.toFloat() / min(source.width, source.height)
        val w = max(1, (source.width * k).roundToInt())
        val h = max(1, (source.height * k).roundToInt())
        // Dikecilkan separuh demi separuh supaya butiran halus foto tidak menjadi bintik
        var cur = source
        while (cur.width >= w * 2 && cur.height >= h * 2) {
            val next = Bitmap.createScaledBitmap(cur, max(w, cur.width / 2), max(h, cur.height / 2), true)
            if (cur !== source && cur !== next) cur.recycle()
            cur = next
        }
        val small = if (cur.width == w && cur.height == h) cur else Bitmap.createScaledBitmap(cur, w, h, true)
        val px = IntArray(w * h)
        small.getPixels(px, 0, w, 0, 0, w, h)
        if (small !== source) small.recycle()
        if (cur !== source && cur !== small) cur.recycle()
        val tmp = IntArray(w * h)
        repeat(3) { boxBlur(px, tmp, w, h); boxBlur(tmp, px, h, w) }
        return GlassScene(w, h, px)
    }

    /** Rata-rata mendatar [2 × BLUR + 1] piksel; hasilnya ditukar baris-kolom, jadi dua kali panggil = dua arah. */
    private fun boxBlur(src: IntArray, dst: IntArray, w: Int, h: Int) {
        val n = BLUR * 2 + 1
        for (y in 0 until h) {
            val row = y * w
            var r = 0; var g = 0; var b = 0
            for (i in -BLUR..BLUR) { val c = src[row + i.coerceIn(0, w - 1)]; r += c shr 16 and 255; g += c shr 8 and 255; b += c and 255 }
            for (x in 0 until w) {
                dst[x * h + y] = (255 shl 24) or ((r + n / 2) / n shl 16) or ((g + n / 2) / n shl 8) or ((b + n / 2) / n)
                val out = src[row + (x - BLUR).coerceAtLeast(0)]; val inn = src[row + (x + BLUR + 1).coerceAtMost(w - 1)]
                r += (inn shr 16 and 255) - (out shr 16 and 255); g += (inn shr 8 and 255) - (out shr 8 and 255); b += (inn and 255) - (out and 255)
            }
        }
    }

    /** Gambar panel. Tanpa [scene] (kamera baru menyala) panelnya abu gelap polos, tetap terbaca. */
    internal fun draw(canvas: Canvas, bounds: RectF, frameWidth: Int, frameHeight: Int, u: Float, scene: GlassScene?) {
        val r = RADIUS * u
        val path = Path().apply { addRoundRect(bounds, r, r, Path.Direction.CW) }
        // Bayangan lembut di luar panel saja
        canvas.save()
        canvas.clipOutPath(path)
        canvas.drawRoundRect(bounds, r, r, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            setShadowLayer(12f * u, 0f, 4f * u, Color.argb(72, 0, 0, 0))
        })
        canvas.restore()

        val fill = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        if (scene == null) {
            fill.color = Color.argb(200, 26, 28, 34)
        } else {
            val bmp = panel(scene, bounds, frameWidth, frameHeight, u)
            fill.shader = android.graphics.BitmapShader(bmp, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP).apply {
                setLocalMatrix(android.graphics.Matrix().apply {
                    setScale(bounds.width() / bmp.width, bounds.height() / bmp.height); postTranslate(bounds.left, bounds.top)
                })
            }
        }
        canvas.drawRoundRect(bounds, r, r, fill)

        // Kilau tepi: paling terang di sudut kiri atas dan kanan bawah, redup di dua sudut lainnya
        val a = (atan2(bounds.height(), bounds.width()) / (2 * PI)).toFloat()
        fun white(f: Float) = Color.argb((255 * f).roundToInt(), 255, 255, 255)
        val side = white(0.56f); val bright = white(0.92f); val dim = white(0.24f)
        val stroke = 1.1f * u
        val half = stroke / 2f
        canvas.drawRoundRect(
            RectF(bounds.left + half, bounds.top + half, bounds.right - half, bounds.bottom - half), r - half, r - half,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = stroke
                shader = SweepGradient(
                    bounds.centerX(), bounds.centerY(),
                    intArrayOf(side, bright, side, dim, side, bright, side, dim, side),
                    floatArrayOf(0f, a, 0.25f, 0.5f - a, 0.5f, 0.5f + a, 0.75f, 1f - a, 1f)
                )
            }
        )
    }

    private fun panel(scene: GlassScene, bounds: RectF, frameWidth: Int, frameHeight: Int, u: Float): Bitmap {
        // Kunci dalam satuan u, tidak tergantung resolusi
        val left = bounds.left / u; val top = bounds.top / u
        val pw = bounds.width() / u; val ph = bounds.height() / u
        val key = "$left,$top,$pw,$ph"
        scene.panel?.let { if (scene.panelKey == key) return it }
        val w = ceil(pw / STEP).toInt(); val h = ceil(ph / STEP).toInt()
        val sx = pw / w; val sy = ph / h
        val kx = scene.width * u / frameWidth; val ky = scene.height * u / frameHeight
        val out = IntArray(w * h)
        val cx = pw / 2f; val cy = ph / 2f
        val rgb = FloatArray(3)
        for (j in 0 until h) for (i in 0 until w) {
            val x = (i + 0.5f) * sx; val y = (j + 0.5f) * sy
            // Jarak ke tepi panel (negatif di dalam) dan arah ke luar
            val qx = abs(x - cx) - (cx - RADIUS); val qy = abs(y - cy) - (cy - RADIUS)
            val ox = max(qx, 0f); val oy = max(qy, 0f)
            val len = hypot(ox, oy)
            val dist = len + min(max(qx, qy), 0f) - RADIUS
            var nx: Float; var ny: Float
            if (len > 0f) { nx = ox / len; ny = oy / len } else if (qx > qy) { nx = 1f; ny = 0f } else { nx = 0f; ny = 1f }
            if (x < cx) nx = -nx
            if (y < cy) ny = -ny
            // Pembiasan: dekat tepi, isi foto terlihat melengkung ke dalam seperti lewat lensa
            val t = (1f + dist / LENS).coerceIn(0f, 1f)
            val off = if (t > 0f) t.pow(2.4f) * LENS else 0f
            sample(scene, (left + x - nx * off) * kx - 0.5f, (top + y - ny * off) * ky - 0.5f, rgb)
            val gray = (rgb[0] + rgb[1] + rgb[2]) / 3f
            val edge = (1f + dist / 8f).coerceIn(0f, 1f)
            val light = abs((nx + ny) * 0.7071f)
            val glow = edge * edge * (light - 0.1f).coerceIn(0f, 1f) * 0.30f
            val sheen = (1f - y / 62f).coerceIn(0f, 1f) * 0.07f
            val shine = glow + sheen
            fun channel(v: Float, tint: Float): Int {
                val vivid = (gray + (v - gray) * SATURATION).coerceIn(0f, 255f)
                val dark = vivid * (1f - TINT) + tint * TINT
                return (dark + (255f - dark) * shine + 0.5f).toInt().coerceIn(0, 255)
            }
            out[j * w + i] = (255 shl 24) or (channel(rgb[0], 14f) shl 16) or (channel(rgb[1], 16f) shl 8) or channel(rgb[2], 22f)
        }
        return Bitmap.createBitmap(out, w, h, Bitmap.Config.ARGB_8888).also { scene.panel = it; scene.panelKey = key }
    }

    private fun sample(s: GlassScene, x: Float, y: Float, rgb: FloatArray) {
        val fx = x.coerceIn(0f, s.width - 1f); val fy = y.coerceIn(0f, s.height - 1f)
        val x0 = fx.toInt(); val y0 = fy.toInt()
        val x1 = min(x0 + 1, s.width - 1); val y1 = min(y0 + 1, s.height - 1)
        val ax = fx - x0; val ay = fy - y0
        val a = s.pixels[y0 * s.width + x0]; val b = s.pixels[y0 * s.width + x1]
        val c = s.pixels[y1 * s.width + x0]; val d = s.pixels[y1 * s.width + x1]
        for (k in 0..2) {
            val sh = 16 - 8 * k
            val p = (a shr sh and 255) * (1 - ax) + (b shr sh and 255) * ax
            val q = (c shr sh and 255) * (1 - ax) + (d shr sh and 255) * ax
            rgb[k] = p * (1 - ay) + q * ay
        }
    }

    /** Latar contoh untuk kartu pilihan gaya: gelap dengan beberapa bidang warna agar efek kacanya terlihat. */
    fun sample(width: Int = 360): Bitmap {
        val h = width * 4 / 3
        val bmp = Bitmap.createBitmap(width, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val w = width.toFloat()
        c.drawRect(0f, 0f, w, h.toFloat(), Paint().apply {
            shader = LinearGradient(0f, h * 0.6f, w, h.toFloat(), intArrayOf(Color.rgb(47, 72, 88), Color.rgb(58, 52, 74), Color.rgb(84, 52, 44)), null, Shader.TileMode.CLAMP)
        })
        fun disc(x: Float, y: Float, r: Float, color: Int) = c.drawCircle(w * x, h * y, w * r, Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color })
        disc(0.16f, 0.70f, 0.17f, Color.rgb(46, 120, 128)); disc(0.92f, 0.96f, 0.22f, Color.rgb(170, 92, 52)); disc(0.52f, 1.0f, 0.13f, Color.rgb(92, 74, 142))
        return bmp
    }
}

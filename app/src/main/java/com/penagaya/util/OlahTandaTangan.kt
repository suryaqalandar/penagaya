package com.penagaya.util

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt

/**
 * Memisahkan coretan tanda tangan dari latarnya: kertas berwarna, bayangan, meja di sekeliling kertas,
 * garis buku tulis, maupun tinta terang di atas latar gelap.
 *
 * Murni hitungan atas larik piksel (tanpa kelas Android) supaya mudah diuji. Alurnya dua tahap:
 * [deteksi] mencari letak coretan pada gambar kecil, lalu [tinta] membuat hasil akhir dari potongan
 * beresolusi baik di sekitar coretan itu. Warna latar dihitung setempat, bukan ambang terang tetap.
 */
object OlahTandaTangan {

    /** Gambar ARGB; piksel disusun baris demi baris. */
    class Gambar(val px: IntArray, val w: Int, val h: Int)

    /** Kotak dalam piksel gambar tahap deteksi; [r] dan [b] tidak termasuk. */
    data class Kotak(val l: Int, val t: Int, val r: Int, val b: Int) {
        val lebar get() = r - l
        val tinggi get() = b - t
    }

    /** Hasil deteksi. Latar disimpan sebagai kisi warna agar bisa dihitung ulang pada resolusi lain. */
    class Temuan internal constructor(
        val kotak: Kotak,
        internal val w: Int, internal val h: Int,
        internal val sel: Int, internal val kolom: Int, internal val baris: Int, internal val latar: FloatArray,
        internal val gelap: Boolean, internal val rendah: Float, internal val tinggi: Float,
        internal val izin: BooleanArray, internal val alfa: Boolean,
        /** 0..1: seberapa mirip tanda tangan (kontras, keutuhan, bentuk goresan). */
        val nilai: Float
    )

    private const val BATAS_KONTRAS = 20f
    private const val NILAI_MIN = 0.10f

    /** Gambar berlatar transparan: alfanya sendiri sudah berupa coretan. Selain itu ditaruh di atas putih. */
    private fun ratakan(g: Gambar, alfa: Boolean): IntArray = IntArray(g.px.size) { i ->
        val c = g.px[i]; val a = c ushr 24
        if (alfa) { val v = 255 - a; (v shl 16) or (v shl 8) or v }
        else if (a == 255) c and 0xFFFFFF
        else {
            fun k(s: Int) = (((c shr s) and 0xFF) * a + 255 * (255 - a)) / 255
            (k(16) shl 16) or (k(8) shl 8) or k(0)
        }
    }

    private fun alfaSaja(g: Gambar): Boolean {
        var bening = 0; var pekat = 0
        for (c in g.px) { val a = c ushr 24; if (a < 20) bening++ else if (a > 128) pekat++ }
        return bening > g.px.size * 0.03 && pekat < g.px.size * 0.45
    }

    private fun luma(r: Float, g: Float, b: Float) = 0.299f * r + 0.587f * g + 0.114f * b

    /** Beda warna terhadap latar; bernilai 0 bila arahnya (lebih gelap/terang) bukan arah tinta. */
    private fun beda(c: Int, lr: Float, lg: Float, lb: Float, gelap: Boolean): Float {
        val dr = lr - ((c shr 16) and 0xFF); val dg = lg - ((c shr 8) and 0xFF); val db = lb - (c and 0xFF)
        val l = luma(dr, dg, db)
        if ((if (gelap) l else -l) < -6f) return 0f
        return max(abs(l), sqrt(0.34f * dr * dr + 0.40f * dg * dg + 0.26f * db * db))
    }

    /** Mencari coretan. Null bila gambar kosong atau tidak ada yang menyerupai tanda tangan. */
    fun deteksi(g: Gambar): Temuan? {
        val w = g.w; val h = g.h
        if (w < 8 || h < 8) return null
        val alfa = alfaSaja(g)
        val px = ratakan(g, alfa)
        val sel = max(6, max(w, h) / 44)
        val kol = (w + sel - 1) / sel; val bar = (h + sel - 1) / sel

        // 1. Warna tengah (median) tiap sel
        val med = FloatArray(kol * bar * 3)
        val hist = IntArray(256)
        for (cy in 0 until bar) for (cx in 0 until kol) for (k in 0..2) {
            hist.fill(0); var n = 0; val s = 16 - 8 * k
            for (y in cy * sel until min(h, (cy + 1) * sel)) for (x in cx * sel until min(w, (cx + 1) * sel)) { hist[(px[y * w + x] shr s) and 0xFF]++; n++ }
            var a = 0; var v = 0
            while (v < 255) { a += hist[v]; if (a * 2 >= n) break; v++ }
            med[(cy * kol + cx) * 3 + k] = v.toFloat()
        }

        // 2. Kertas = kumpulan sel sewarna yang bersambung. Tiap calon lembar dicoba, lalu dipilih yang
        //    isinya paling menyerupai tanda tangan; serat meja dan benda di luar kertas kalah nilainya
        var terbaik: Temuan? = null; var nilai = 0f
        for (c in calonLembar(med, kol, bar)) {
            var (t, terpotong) = cari(g, px, alfa, med, sel, kol, bar, c.kertas) ?: continue
            if (terpotong && c.diperluas != null) {
                // Coretan terpotong di batas wilayah: mungkin batasnya hanya bayangan di kertas yang sama
                val b = cari(g, px, alfa, med, sel, kol, bar, c.diperluas)?.first
                if (b != null) {
                    var lama = 0; var sama = 0; var baru = 0
                    for (i in t.izin.indices) { if (t.izin[i]) { lama++; if (b.izin[i]) sama++ }; if (b.izin[i]) baru++ }
                    if (sama > lama * 0.8 && baru > lama * 1.1 && baru < lama * 6 && b.nilai > t.nilai) t = b
                }
            }
            val n = t.nilai * c.bobot
            if (n > nilai) { nilai = n; terbaik = t }
        }
        return terbaik?.takeIf { it.nilai >= NILAI_MIN }
    }

    /** Mencari coretan di dalam [kertas]; nilai kedua true bila ada coretan yang terpotong batas kertas. */
    private fun cari(g: Gambar, px: IntArray, alfa: Boolean, med: FloatArray, sel: Int, kol: Int, bar: Int, lembar: Lembar): Pair<Temuan, Boolean>? {
        val w = g.w; val h = g.h; val kertas = lembar.isi
        val penuh = kertas.all { it }

        // 3. Latar setempat dari sel kertas yang polos saja: sel yang tertutup coretan tebal tidak ikut
        val latar = saring(med, kol, bar, lembar.polos ?: kertas, 2)
        val dalam = BooleanArray(w * h)
        for (y in 0 until h) for (x in 0 until w) {
            val cx = x / sel; val cy = y / sel
            dalam[y * w + x] = penuh || run {
                // Sel paling pinggir kertas dilewati: di situ ada tepi kertas dan bayangannya
                var semua = true
                for (dy in -1..1) for (dx in -1..1) {
                    val nx = cx + dx; val ny = cy + dy
                    if (nx in 0 until kol && ny in 0 until bar && !kertas[ny * kol + nx]) semua = false
                }
                semua
            }
        }

        // 4. Arah tinta: lebih gelap atau lebih terang daripada latar
        val bg = FloatArray(3)
        var jGelap = 0.0; var jTerang = 0.0
        for (y in 0 until h step 2) for (x in 0 until w step 2) if (dalam[y * w + x]) {
            latarDi(latar, kol, bar, sel, x + 0.5f, y + 0.5f, bg)
            val c = px[y * w + x]
            val l = luma(bg[0] - ((c shr 16) and 0xFF), bg[1] - ((c shr 8) and 0xFF), bg[2] - (c and 0xFF))
            if (l > 30) jGelap += l.toDouble() else if (l < -30) jTerang -= l.toDouble()
        }
        val gelap = jGelap >= jTerang * 0.6

        // 5. Kekuatan coretan dan derau kertas
        val d = FloatArray(w * h); val hd = IntArray(256); var n = 0
        for (y in 0 until h) for (x in 0 until w) { val i = y * w + x; if (dalam[i]) {
            latarDi(latar, kol, bar, sel, x + 0.5f, y + 0.5f, bg)
            d[i] = beda(px[i], bg[0], bg[1], bg[2], gelap); hd[d[i].toInt().coerceIn(0, 255)]++; n++
        } }
        if (n < 64) return null
        val derau = persentil(hd, 0, n, 0.5f)
        val lantai = max(14, (derau * 4f).roundToInt()).coerceAtMost(200)
        var di = 0; for (v in lantai..255) di += hd[v]
        if (di < 12) return null
        val acuan = persentil(hd, lantai, di, 0.90f)
        if (acuan < max(BATAS_KONTRAS, derau * 5f)) return null
        val tinggi = max(acuan * 0.45f, derau * 4.5f); val rendah = max(acuan * 0.27f, derau * 3.5f).coerceAtMost(tinggi * 0.8f)

        // 6. Bagian pekat jadi inti; bagian tipis ikut hanya bila menempel pada inti
        val inti = BooleanArray(w * h) { d[it] >= tinggi }
        var tepi = IntArray(w * h).let { a -> var m = 0; for (i in inti.indices) if (inti[i]) a[m++] = i; a.copyOf(m) }
        repeat(4) {
            val baru = IntArray(tepi.size * 8); var m = 0
            for (i in tepi) { val x = i % w; val y = i / w
                for (dy in -1..1) for (dx in -1..1) { val nx = x + dx; val ny = y + dy
                    if (nx in 0 until w && ny in 0 until h) { val j = ny * w + nx; if (!inti[j] && d[j] >= rendah) { inti[j] = true; baru[m++] = j } } } }
            tepi = baru.copyOf(m)
        }

        // 7. Buang bintik, tepi kertas, dan tulisan cetak; sisakan tanda tangannya
        val pinggir = BooleanArray(kol * bar)
        if (!penuh) for (i in pinggir.indices) for (dy in -2..2) for (dx in -2..2) {
            val nx = i % kol + dx; val ny = i / kol + dy
            if (nx in 0 until kol && ny in 0 until bar && !kertas[ny * kol + nx]) pinggir[i] = true
        }
        val pilih = pilihCoretan(inti, d, acuan, dalam, w, h) { x, y -> pinggir[(y / sel) * kol + x / sel] } ?: return null
        val simpan = pilih.sisa
        var l = w; var t = h; var r = 0; var b = 0
        for (y in 0 until h) for (x in 0 until w) if (simpan[y * w + x]) { l = min(l, x); r = max(r, x + 1); t = min(t, y); b = max(b, y + 1) }
        if (max(r - l, b - t) < max(10, max(w, h) / 90)) return null
        return Temuan(Kotak(l, t, r, b), w, h, sel, kol, bar, latar, gelap, rendah, tinggi, lebarkan(simpan, w, h, 2), alfa,
            pilih.nilai * min(1f, acuan / (derau * 9f + 12f))) to pilih.terpotong
    }

    /**
     * Membuat gambar tinta hitam berlatar transparan dari [potongan], yaitu isi [bagian] (koordinat gambar
     * deteksi) pada resolusi berapa pun.
     */
    fun tinta(potongan: Gambar, bagian: Kotak, t: Temuan): Gambar {
        val w = potongan.w; val h = potongan.h
        val sx = bagian.lebar.toFloat() / w; val sy = bagian.tinggi.toFloat() / h
        var px = ratakan(potongan, t.alfa)
        // Gambar kecil yang diperbesar dihaluskan supaya tepinya tidak bergerigi
        val jari = if (sx < 0.75f) (0.45f / sx).roundToInt().coerceIn(1, 5) else 0
        if (jari > 0) repeat(2) { px = haluskan(px, w, h, jari) }
        val bg = FloatArray(3); val out = IntArray(w * h)
        val a0 = t.rendah; val a1 = max(t.tinggi * 1.25f, a0 + 8f)
        for (y in 0 until h) for (x in 0 until w) {
            val gx = bagian.l + (x + 0.5f) * sx; val gy = bagian.t + (y + 0.5f) * sy
            val ix = gx.toInt(); val iy = gy.toInt()
            if (ix !in 0 until t.w || iy !in 0 until t.h || !t.izin[iy * t.w + ix]) continue
            latarDi(t.latar, t.kolom, t.baris, t.sel, gx, gy, bg)
            val k = ((beda(px[y * w + x], bg[0], bg[1], bg[2], t.gelap) - a0) / (a1 - a0)).coerceIn(0f, 1f)
            out[y * w + x] = (k * k * (3 - 2 * k) * 255).roundToInt() shl 24
        }
        return Gambar(out, w, h)
    }

    // ---------- Alat bantu ----------

    private fun persentil(h: IntArray, dari: Int, jumlah: Int, p: Float): Float {
        var a = 0; for (v in dari..255) { a += h[v]; if (a >= jumlah * p) return v.toFloat() }
        return 255f
    }

    /** Median per kanal pada tetangga selebar [r] sel, hanya dari sel yang diizinkan [boleh]. */
    private fun saring(m: FloatArray, kol: Int, bar: Int, boleh: BooleanArray?, r: Int): FloatArray {
        val out = m.copyOf(); val v = FloatArray((2 * kol + 1) * (2 * bar + 1).coerceAtMost(4096))
        for (cy in 0 until bar) for (cx in 0 until kol) for (k in 0..2) {
            var n = 0; var q = r
            while (n == 0 && q <= max(kol, bar)) {
                for (y in max(0, cy - q)..min(bar - 1, cy + q)) for (x in max(0, cx - q)..min(kol - 1, cx + q))
                    if ((boleh == null || boleh[y * kol + x]) && n < v.size) v[n++] = m[(y * kol + x) * 3 + k]
                q++
            }
            if (n > 0) { v.sort(0, n); out[(cy * kol + cx) * 3 + k] = v[n / 2] }
        }
        return out
    }

    /** Warna latar di satu titik, diperhalus antar-sel. */
    private fun latarDi(l: FloatArray, kol: Int, bar: Int, sel: Int, x: Float, y: Float, out: FloatArray) {
        val fx = (x / sel - 0.5f).coerceIn(0f, (kol - 1).toFloat()); val fy = (y / sel - 0.5f).coerceIn(0f, (bar - 1).toFloat())
        val x0 = fx.toInt(); val y0 = fy.toInt(); val x1 = min(x0 + 1, kol - 1); val y1 = min(y0 + 1, bar - 1)
        val u = fx - x0; val v = fy - y0
        for (k in 0..2) {
            val a = l[(y0 * kol + x0) * 3 + k] * (1 - u) + l[(y0 * kol + x1) * 3 + k] * u
            val b = l[(y1 * kol + x0) * 3 + k] * (1 - u) + l[(y1 * kol + x1) * 3 + k] * u
            out[k] = a * (1 - v) + b * v
        }
    }

    private class Wilayah(val no: Int, val sel: BooleanArray, val luas: Int, val r: Float, val g: Float, val b: Float) {
        val terang get() = luma(r, g, b)
    }
    /** [isi] seluruh lembar; [polos] sel yang benar-benar sewarna kertas (null: semuanya). */
    private class Lembar(val isi: BooleanArray, val polos: BooleanArray?)
    private class Calon(val kertas: Lembar, val diperluas: Lembar?, val bobot: Float)

    private fun calonLembar(m: FloatArray, kol: Int, bar: Int): List<Calon> {
        val n = kol * bar; val id = IntArray(n) { -1 }; val antre = IntArray(n); val semua = ArrayList<Wilayah>()
        val tebing = BooleanArray(n) { i -> val x = i % kol; val y = i / kol
            fun beda(p: Int, q: Int): Float { var s = 0f; for (k in 0..2) { val e = m[p * 3 + k] - m[q * 3 + k]; s += e * e }; return s }
            max(beda(y * kol + max(0, x - 1), y * kol + min(kol - 1, x + 1)), beda(max(0, y - 1) * kol + x, min(bar - 1, y + 1) * kol + x)) > 900f }
        val ax = intArrayOf(1, -1, 0, 0); val ay = intArrayOf(0, 0, 1, -1)
        for (awal in 0 until n) if (id[awal] < 0) {
            val no = semua.size; var a = 0; var z = 0; antre[z++] = awal; id[awal] = no
            while (a < z) { val i = antre[a++]; val x = i % kol; val y = i / kol
                for (q in 0..3) { val nx = x + ax[q]; val ny = y + ay[q]
                    if (nx !in 0 until kol || ny !in 0 until bar) continue
                    val j = ny * kol + nx; if (id[j] >= 0) continue
                    var s = 0f; for (k in 0..2) { val e = m[i * 3 + k] - m[j * 3 + k]; s += e * e }
                    // Bayangan berubah pelan; loncatan warna berarti tepi kertas
                    if (s < 400f && !tebing[j]) { id[j] = no; antre[z++] = j } } }
            var r = 0f; var g = 0f; var b = 0f
            for (q in 0 until z) { val i = antre[q]; r += m[i * 3]; g += m[i * 3 + 1]; b += m[i * 3 + 2] }
            semua += Wilayah(no, BooleanArray(n) { id[it] == no }, z, r / z, g / z, b / z)
        }
        fun buat(p: Wilayah): Calon {
            fun gabung(cocok: (Wilayah) -> Boolean): Lembar {
                val a = p.sel.copyOf()
                for (q in semua) if (q !== p && cocok(q)) for (i in 0 until n) if (q.sel[i]) a[i] = true
                return Lembar(isiLubang(rapatkan(a, kol, bar), kol, bar), a)
            }
            // Potongan kertas yang sama tetapi terpisah oleh coretan tebal
            val sewarna = { q: Wilayah -> max(abs(q.r - p.r), max(abs(q.g - p.g), abs(q.b - p.b))) < 26f }
            // Bagian yang serona tetapi lebih gelap atau terang bisa jadi hanya bayangan
            val serona = { q: Wilayah ->
                val a = max(1f, q.r + q.g + q.b); val b = max(1f, p.r + p.g + p.b)
                q.luas >= n * 0.01 && a / b in 0.35f..2.9f && abs(q.r / a - p.r / b) < 0.03f && abs(q.b / a - p.b / b) < 0.03f
            }
            val kertas = gabung(sewarna); val luas = gabung { sewarna(it) || serona(it) }
            val besar = sqrt(p.luas.toFloat() / n)
            return Calon(kertas, luas.takeIf { !it.isi.contentEquals(kertas.isi) }, (0.4f + 0.6f * besar) * (0.6f + 0.4f * p.terang / 255f))
        }
        return semua.filter { it.luas >= n * 0.04 }.sortedByDescending { it.luas }.take(5).map(::buat)
            .ifEmpty { listOf(Calon(Lembar(BooleanArray(n) { true }, null), null, 1f)) }
    }

    /** Menutup celah selebar satu-dua sel di antara potongan wilayah. */
    private fun rapatkan(a: BooleanArray, kol: Int, bar: Int): BooleanArray {
        // Diberi bingkai 2 sel supaya lembar di dekat pinggir foto tidak melebar sampai ke pinggirnya
        val k = kol + 4; val b = bar + 4
        fun geser(s: BooleanArray, isi: Boolean) = BooleanArray(s.size) { i ->
            val x = i % k; val y = i / k; var ada = false
            for (dy in -1..1) for (dx in -1..1) { val nx = x + dx; val ny = y + dy
                if ((if (nx in 0 until k && ny in 0 until b) s[ny * k + nx] else false) == isi) ada = true }
            if (ada) isi else !isi
        }
        val s = BooleanArray(k * b); for (y in 0 until bar) for (x in 0 until kol) s[(y + 2) * k + x + 2] = a[y * kol + x]
        val u = geser(geser(geser(geser(s, true), true), false), false)
        return BooleanArray(a.size) { a[it] || u[(it / kol + 2) * k + it % kol + 2] }
    }

    private fun sq(v: Float) = (v * v).toDouble()

    /** Sel yang terkurung wilayah (mis. tertutup coretan tebal) ikut dihitung sebagai wilayah. */
    private fun isiLubang(a: BooleanArray, kol: Int, bar: Int): BooleanArray {
        val luar = BooleanArray(a.size); val antre = IntArray(a.size); var z = 0; var i = 0
        fun coba(x: Int, y: Int) { if (x in 0 until kol && y in 0 until bar) { val j = y * kol + x; if (!a[j] && !luar[j]) { luar[j] = true; antre[z++] = j } } }
        for (x in 0 until kol) { coba(x, 0); coba(x, bar - 1) }
        for (y in 0 until bar) { coba(0, y); coba(kol - 1, y) }
        while (i < z) { val j = antre[i++]; val x = j % kol; val y = j / kol; coba(x + 1, y); coba(x - 1, y); coba(x, y + 1); coba(x, y - 1) }
        return BooleanArray(a.size) { !luar[it] }
    }

    private class Bagian(val no: Int) {
        var luas = 0; var l = Int.MAX_VALUE; var t = Int.MAX_VALUE; var r = 0; var b = 0; var tepi = false; var diPinggir = 0; var keliling = 0; var puncak = 0f
        val tebal get() = 2f * luas / max(1, keliling)
        val lebar get() = r - l
        val tinggi get() = b - t
        val diagonal get() = sqrt((lebar * lebar + tinggi * tinggi).toFloat())
    }

    /** Bagian piksel pada garis lurus terbaik (atau dua garis [sejajar]), dan pada yang tegak lurus terhadapnya. */
    private fun kelurusan(id: IntArray, p: Bagian, w: Int, sejajar: Boolean = false, longgar: Float = 1f): Pair<Float, Float> {
        val langkah = max(1, p.luas / 1200); val xs = IntArray(p.luas / langkah + 1); val ys = IntArray(xs.size); var n = 0; var ke = 0
        for (y in p.t until p.b) for (x in p.l until p.r) if (id[y * w + x] == p.no) { if (ke++ % langkah == 0 && n < xs.size) { xs[n] = x - p.l; ys[n] = y - p.t; n++ } }
        val lebarGaris = longgar * max(p.tebal + 2f, 0.008f * p.diagonal) / 2
        val kotak = IntArray((2 * p.diagonal / lebarGaris).toInt() + 4)
        val puncak = FloatArray(90) { s ->
            val c = kotlin.math.cos(s * Math.PI / 90).toFloat(); val q = kotlin.math.sin(s * Math.PI / 90).toFloat()
            kotak.fill(0); for (i in 0 until n) kotak[((xs[i] * c + ys[i] * q + p.diagonal) / lebarGaris).toInt()]++
            var m = 0; var di = 0; for (i in 1 until kotak.size) if (kotak[i] + kotak[i - 1] > m) { m = kotak[i] + kotak[i - 1]; di = i }
            var m2 = 0; for (i in 1 until kotak.size) if (abs(i - di) > 3) m2 = max(m2, kotak[i] + kotak[i - 1])
            (m + (if (sejajar && m2 > m * 0.25f) m2 else 0)).toFloat() / n
        }
        val a = puncak.indices.maxByOrNull { puncak[it] }!!
        val b = (-8..8).maxOf { puncak[(a + 45 + it + 90) % 90] }
        return puncak[a] to b
    }

    private class Pilih(val sisa: BooleanArray, val terpotong: Boolean, val nilai: Float)

    private fun pilihCoretan(m: BooleanArray, d: FloatArray, acuan: Float, dalam: BooleanArray, w: Int, h: Int, pinggir: (Int, Int) -> Boolean): Pilih? {
        val id = IntArray(m.size) { -1 }; val antre = IntArray(m.size); val semua = ArrayList<Bagian>()
        for (awal in m.indices) if (m[awal] && id[awal] < 0) {
            val p = Bagian(semua.size); var a = 0; var z = 0; antre[z++] = awal; id[awal] = p.no
            while (a < z) { val i = antre[a++]; val x = i % w; val y = i / w
                p.luas++; if (pinggir(x, y)) p.diPinggir++; p.puncak = max(p.puncak, d[i])
                if (x == 0 || y == 0 || x == w - 1 || y == h - 1 || !m[i - 1] || !m[i + 1] || !m[i - w] || !m[i + w]) p.keliling++
                p.l = min(p.l, x); p.r = max(p.r, x + 1); p.t = min(p.t, y); p.b = max(p.b, y + 1)
                for (dy in -1..1) for (dx in -1..1) { val nx = x + dx; val ny = y + dy
                    if (nx !in 0 until w || ny !in 0 until h) { p.tepi = true; continue }
                    val j = ny * w + nx
                    if (!dalam[j]) p.tepi = true
                    if (m[j] && id[j] < 0) { id[j] = p.no; antre[z++] = j } } }
            semua += p
        }
        if (semua.isEmpty()) return null
        // Yang menyentuh tepi (bingkai, tepi meja, jari) dibuang bila ada coretan utuh di tengah
        val total = semua.sumOf { it.luas }; val utuh = semua.filter { !it.tepi && it.diPinggir < it.luas * 0.7f }
        var calon: List<Bagian> = if (utuh.sumOf { it.luas } >= total * 0.2 && utuh.isNotEmpty()) utuh else semua
        // Tepi kertas dan garis kotak formulir: bentuknya siku lurus, atau satu garis yang jauh lebih panjang
        val batasPanjang = 0.12f * sqrt((w * w + h * h).toFloat())
        val lurus = calon.filter { it.diagonal > batasPanjang }.associateWith { kelurusan(id, it, w) }
        val siku = lurus.keys.filter { p ->
            val (a, b) = kelurusan(id, p, w, sejajar = true)
            if (a >= 0.2f && b >= 0.12f && a + b >= 0.85f) return@filter true
            // Tepi kertas yang kabur: siku longgar yang melingkupi coretan lain yang terpisah
            val (c, d) = kelurusan(id, p, w, sejajar = true, longgar = 2.2f); val s = p.diagonal * 0.1f
            c >= 0.3f && d >= 0.12f && c + d >= 0.7f && calon.any { q -> q !== p && q.luas > p.luas * 0.06f && q.diagonal > p.diagonal * 0.2f &&
                (lurus[q]?.first ?: 0f) < 0.6f && q.l > p.l - s && q.r < p.r + s && q.t > p.t - s && q.b < p.b + s }
        }.toSet()
        val tanpaSiku = calon.filter { it !in siku }
        val panjangLain = tanpaSiku.filter { (lurus[it]?.first ?: 0f) < 0.9f }.maxOfOrNull { it.diagonal } ?: 0f
        val bersih = tanpaSiku.filter { (lurus[it]?.first ?: 0f) < 0.9f || it.diagonal <= panjangLain * 1.5f }
        if (panjangLain > 0f && bersih.sumOf { it.luas } >= max(12.0, total * 0.03)) calon = bersih
        val terluas = calon.maxOf { it.luas }
        val utama = calon.filter { it.luas >= terluas * 0.2 }.maxByOrNull { it.diagonal * sqrt(it.luas.toFloat()) }!!
        val sisa = calon.filter { it !== utama && it.luas >= max(4f, utama.luas * 0.0025f) &&
            // Sisa tepi bayangan lebih pudar dan jauh lebih tebal daripada goresan pena yang sama
            it.puncak >= acuan * 0.62f && it.tebal <= utama.tebal * 2.2f + 2f }.toMutableList()

        // Tulisan cetak (nama, NIP): deretan huruf kecil sejajar di luar badan tanda tangan
        val huruf = sisa.filter { it.tinggi < utama.tinggi * 0.34f && it.lebar < utama.lebar * 0.34f &&
            ((it.t + it.b) / 2 > utama.b - utama.tinggi * 0.05f || (it.t + it.b) / 2 < utama.t + utama.tinggi * 0.05f) }
        for (p in huruf) {
            val sebaris = huruf.filter { abs((it.t + it.b) - (p.t + p.b)) < max(it.tinggi, p.tinggi) * 1.1f && it.tinggi < p.tinggi * 2.6f && p.tinggi < it.tinggi * 2.6f }
            if (sebaris.size >= 6) sisa -= p
        }

        // Bagian lain (titik, garis bawah) ikut bila cukup dekat dengan badan tanda tangan
        val ikut = BooleanArray(semua.size); ikut[utama.no] = true
        var l = utama.l; var t = utama.t; var r = utama.r; var b = utama.b
        do {
            val batas = 0.30f * sqrt(((r - l) * (r - l) + (b - t) * (b - t)).toFloat())
            val dekat = sisa.filter { p ->
                val gx = max(0, max(p.l - r, l - p.r)); val gy = max(0, max(p.t - b, t - p.b))
                val g = sqrt((gx * gx + gy * gy).toFloat())
                g <= batas * (if (p.luas < utama.luas * 0.02f) 0.35f else 1f)
            }
            for (p in dekat) { ikut[p.no] = true; l = min(l, p.l); t = min(t, p.t); r = max(r, p.r); b = max(b, p.b) }
            sisa -= dekat.toSet()
        } while (dekat.isNotEmpty())
        val potong = semua.any { it.tepi && it.luas > utama.luas * 0.05f && it.r > l - 8 && it.l < r + 8 && it.b > t - 8 && it.t < b + 8 }
        // Tanda tangan: sebagian besar goresan tersambung, melengkung, dan tidak memadati kotaknya
        val dipakai = semua.filter { ikut[it.no] }; val luas = dipakai.sumOf { it.luas }.toFloat()
        val padat = luas / max(1, (r - l) * (b - t))
        val lurusUtama = kelurusan(id, utama, w).first
        val nilai = (utama.luas / luas) * sqrt(luas / total) *
            (if (lurusUtama > 0.85f) 0.25f else 1f) * (if (padat > 0.5f || utama.tebal > utama.diagonal * 0.08f) 0.05f else 1f) *
            (if (dipakai.any { it.tepi && it.luas > utama.luas * 0.05f }) 0.5f else 1f)
        return Pilih(BooleanArray(m.size) { id[it] >= 0 && ikut[id[it]] }, potong, nilai)
    }

    private fun lebarkan(m: BooleanArray, w: Int, h: Int, r: Int): BooleanArray {
        val out = BooleanArray(m.size)
        for (y in 0 until h) for (x in 0 until w) if (m[y * w + x])
            for (ny in max(0, y - r)..min(h - 1, y + r)) for (nx in max(0, x - r)..min(w - 1, x + r)) out[ny * w + nx] = true
        return out
    }

    /** Perata kotak dua arah. */
    private fun haluskan(px: IntArray, w: Int, h: Int, r: Int): IntArray {
        fun jalan(src: IntArray, n: Int, m: Int, langkah: Int, baris: Int): IntArray {
            val out = IntArray(src.size); val q = 2 * r + 1
            for (o in 0 until m) { var a = 0; var b = 0; var c = 0; val dasar = o * baris
                fun p(i: Int) = src[dasar + i.coerceIn(0, n - 1) * langkah]
                for (i in -r..r) { val v = p(i); a += (v shr 16) and 0xFF; b += (v shr 8) and 0xFF; c += v and 0xFF }
                for (i in 0 until n) {
                    out[dasar + i * langkah] = ((a / q) shl 16) or ((b / q) shl 8) or (c / q)
                    val k = p(i - r); val u = p(i + r + 1)
                    a += ((u shr 16) and 0xFF) - ((k shr 16) and 0xFF); b += ((u shr 8) and 0xFF) - ((k shr 8) and 0xFF); c += (u and 0xFF) - (k and 0xFF)
                } }
            return out
        }
        return jalan(jalan(px, w, h, 1, w), h, w, w, 1)
    }
}

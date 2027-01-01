package com.penagaya.util

import android.util.Xml
import org.xmlpull.v1.XmlPullParser
import java.io.InputStream
import java.util.zip.ZipInputStream

/** Satu lembar Excel atau tabel Word. Baris dan kolom yang disembunyikan sudah dibuang, dan sel gabungan sudah diisi. [tulisan]: paragraf di luar tabel. */
class TabelBerkas(val nama: String, val baris: List<List<String>>, val tulisan: Boolean = false)

/**
 * Pembaca .xlsx dan .docx tanpa pustaka tambahan. Berkasnya hanya dibaca: tidak disalin, tidak disimpan, dan tidak dikirim ke mana pun.
 * Keduanya berupa ZIP berisi XML; yang diambil hanya tulisannya.
 */
object BerkasTabel {
    class Ditolak(pesan: String) : Exception(pesan)

    private const val BERKAS = 25 * 1024 * 1024; private const val BAGIAN = 40 * 1024 * 1024
    private const val BARIS = 5000; private const val KOLOM = 200

    fun baca(masuk: InputStream): List<TabelBerkas> {
        val isi = masuk.batas(BERKAS) ?: throw Ditolak("Berkasnya terlalu besar. Paling besar 25 MB.")
        // .xls dan .doc lama, juga berkas berkata sandi, memakai wadah yang berbeda
        if (isi.size > 8 && isi[0] == 0xD0.toByte() && isi[1] == 0xCF.toByte()) throw Ditolak("Berkas ini format lama atau memakai kata sandi. Simpan ulang sebagai .xlsx atau .docx tanpa kata sandi.")
        if (isi.size < 4 || isi[0] != 'P'.code.toByte() || isi[1] != 'K'.code.toByte()) throw Ditolak("Yang bisa dibaca hanya Excel (.xlsx) dan Word (.docx).")
        val b = HashMap<String, ByteArray>(); var jumlah = 0L
        try {
            ZipInputStream(isi.inputStream()).use { z ->
                while (true) {
                    val e = z.nextEntry ?: break; val n = e.name.trimStart('/')
                    if (e.isDirectory || !(n == "xl/workbook.xml" || n == "xl/_rels/workbook.xml.rels" || n == "xl/sharedStrings.xml" || n.startsWith("xl/worksheets/") && n.endsWith(".xml") || n == "word/document.xml")) continue
                    val x = z.batas(BAGIAN) ?: throw Ditolak("Isi berkasnya terlalu besar untuk dibaca di HP.")
                    jumlah += x.size; if (jumlah > 2L * BAGIAN) throw Ditolak("Isi berkasnya terlalu besar untuk dibaca di HP.")
                    b[n] = x
                }
            }
            return when {
                "word/document.xml" in b -> word(b.getValue("word/document.xml"))
                "xl/workbook.xml" in b -> excel(b)
                else -> throw Ditolak("Yang bisa dibaca hanya Excel (.xlsx) dan Word (.docx).")
            }
        } catch (e: Ditolak) { throw e } catch (e: Exception) { throw Ditolak("Berkasnya tidak bisa dibaca. Coba buka dan simpan ulang, lalu pilih lagi.") }
    }

    private fun InputStream.batas(maks: Int): ByteArray? {
        val o = java.io.ByteArrayOutputStream(); val p = ByteArray(16_384)
        while (true) { val n = read(p); if (n < 0) return o.toByteArray(); if (o.size() + n > maks) return null; o.write(p, 0, n) }
    }
    private fun urai(x: ByteArray, tiap: (XmlPullParser) -> Unit) {
        val p = Xml.newPullParser(); p.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, true); p.setInput(x.inputStream(), null)
        while (p.eventType != XmlPullParser.END_DOCUMENT) { tiap(p); p.next() }
    }
    private fun XmlPullParser.atr(n: String): String? { for (i in 0 until attributeCount) if (getAttributeName(i) == n) return getAttributeValue(i); return null }
    private fun ya(s: String?) = s == "1" || s == "true"

    // ---------- Excel ----------

    private fun excel(b: Map<String, ByteArray>): List<TabelBerkas> {
        val kata = mutableListOf<String>()
        b["xl/sharedStrings.xml"]?.let { x ->
            var s: StringBuilder? = null; var t = false; var lafal = false
            urai(x) { p -> when (p.eventType) {
                XmlPullParser.START_TAG -> when (p.name) { "si" -> s = StringBuilder(); "t" -> t = true; "rPh" -> lafal = true }
                XmlPullParser.TEXT -> if (t && !lafal) s?.append(p.text)
                XmlPullParser.END_TAG -> when (p.name) { "si" -> { kata += s.toString(); s = null }; "t" -> t = false; "rPh" -> lafal = false }
            } }
        }
        val tujuan = HashMap<String, String>()
        b["xl/_rels/workbook.xml.rels"]?.let { x -> urai(x) { p -> if (p.eventType == XmlPullParser.START_TAG && p.name == "Relationship") tujuan[p.atr("Id").orEmpty()] = p.atr("Target").orEmpty().let { if (it.startsWith("/")) it.drop(1) else "xl/$it" } } }
        val lembar = mutableListOf<Pair<String, String>>()
        urai(b.getValue("xl/workbook.xml")) { p ->
            if (p.eventType == XmlPullParser.START_TAG && p.name == "sheet" && p.atr("state").let { it == null || it == "visible" }) {
                val id = (0 until p.attributeCount).firstOrNull { p.getAttributeName(it) == "id" && p.getAttributeNamespace(it).orEmpty().contains("relationships") }?.let { p.getAttributeValue(it) }
                tujuan[id]?.let { lembar += p.atr("name").orEmpty() to it }
            }
        }
        return lembar.mapNotNull { (nama, jalan) -> b[jalan]?.let { TabelBerkas(nama.trim(), lembar(it, kata)) } }.filter { t -> t.baris.any { r -> r.any { it.isNotBlank() } } }
    }

    private fun alamat(s: String): Pair<Int, Int>? {
        val h = s.takeWhile { it in 'A'..'Z' }; val n = s.drop(h.length).toIntOrNull() ?: return null
        return if (h.isEmpty() || h.length > 3) null else n - 1 to h.fold(0) { a, c -> a * 26 + (c - 'A' + 1) } - 1
    }

    private fun lembar(x: ByteArray, kata: List<String>): List<List<String>> {
        val sel = HashMap<Pair<Int, Int>, String>(); val kolomHilang = HashSet<Int>(); val barisHilang = HashSet<Int>(); val gabung = mutableListOf<String>()
        var r = -1; var c = -1; var jenis = ""; var v = false; var isi = StringBuilder(); var maksR = -1; var maksC = -1
        urai(x) { p -> when (p.eventType) {
            XmlPullParser.START_TAG -> when (p.name) {
                "col" -> if (ya(p.atr("hidden"))) { val a = (p.atr("min")?.toIntOrNull() ?: 1) - 1; for (i in a until minOf(KOLOM, p.atr("max")?.toIntOrNull() ?: (a + 1))) kolomHilang += i }
                "row" -> { r = p.atr("r")?.toIntOrNull()?.minus(1) ?: (r + 1); c = -1; if (ya(p.atr("hidden"))) barisHilang += r }
                "c" -> { val a = p.atr("r")?.let(::alamat); c = a?.second ?: (c + 1); jenis = p.atr("t").orEmpty(); isi = StringBuilder() }
                "v", "t" -> v = true
                "mergeCell" -> p.atr("ref")?.let { gabung += it }
            }
            XmlPullParser.TEXT -> if (v) isi.append(p.text)
            XmlPullParser.END_TAG -> when (p.name) {
                "v", "t" -> v = false
                "c" -> if (r in 0 until BARIS && c in 0 until KOLOM) {
                    val s = when (jenis) { "s" -> isi.toString().trim().toIntOrNull()?.let { kata.getOrNull(it) }.orEmpty(); "e" -> ""; "b" -> if (isi.toString() == "1") "Ya" else "Tidak"; "str", "inlineStr" -> isi.toString(); else -> angka(isi.toString()) }
                    if (s.isNotBlank()) { sel[r to c] = s; maksR = maxOf(maksR, r); maksC = maxOf(maksC, c) }
                }
            }
        } }
        for (g in gabung) {
            val (a, z) = g.split(':').mapNotNull(::alamat).takeIf { it.size == 2 } ?: continue; val s = sel[a] ?: continue
            for (i in a.first..minOf(z.first, BARIS - 1)) for (j in a.second..minOf(z.second, KOLOM - 1)) { if (i > maksR + 50) break; sel[i to j] = s; maksC = maxOf(maksC, j); maksR = maxOf(maksR, i) }
        }
        val kolom = (0..maksC).filter { it !in kolomHilang }
        return (0..maksR).filter { it !in barisHilang }.map { i -> kolom.map { j -> sel[i to j].orEmpty() } }
    }
    /** 135.0 ditulis 135; sisa pembulatan seperti 0.30000000000000004 dirapikan. */
    private fun angka(s: String): String = s.trim().toBigDecimalOrNull()?.let { it.round(java.math.MathContext(12)).stripTrailingZeros().toPlainString() } ?: s.trim()

    // ---------- Word ----------

    private fun word(x: ByteArray): List<TabelBerkas> {
        class Sel(val teks: StringBuilder = StringBuilder(), var lebar: Int = 1, var lanjut: Boolean = false)
        val out = mutableListOf<List<List<String>>>(); val luar = mutableListOf<String>()
        var dalam = 0; var baris = mutableListOf<List<Sel>>(); var kini = mutableListOf<Sel>(); var sel: Sel? = null; var t = false; val p0 = StringBuilder()
        urai(x) { p -> when (p.eventType) {
            XmlPullParser.START_TAG -> when (p.name) {
                "tbl" -> { dalam++; if (dalam == 1) baris = mutableListOf() }
                "tr" -> if (dalam == 1) kini = mutableListOf()
                "tc" -> if (dalam == 1) sel = Sel()
                "gridSpan" -> if (dalam == 1) sel?.lebar = (p.atr("val")?.toIntOrNull() ?: 1).coerceIn(1, KOLOM)
                "vMerge" -> if (dalam == 1) sel?.lanjut = p.atr("val") != "restart"
                "t" -> t = true
                "tab" -> if (dalam == 0) p0.append('\t')
                "br" -> (if (dalam == 0) p0 else sel?.teks)?.append(' ')
            }
            XmlPullParser.TEXT -> if (t) (if (dalam == 0) p0 else sel?.teks)?.append(p.text)
            XmlPullParser.END_TAG -> when (p.name) {
                "t" -> t = false
                "p" -> if (dalam == 0) { luar += p0.toString(); p0.setLength(0) } else sel?.teks?.append(' ')
                "tc" -> if (dalam == 1) { sel?.let { kini += it }; sel = null }
                "tr" -> if (dalam == 1 && baris.size < BARIS) baris += kini
                "tbl" -> { if (dalam == 1) {
                    val hasil = mutableListOf<List<String>>()
                    baris.forEach { b -> val r = mutableListOf<String>(); b.forEach { s -> val isi = if (s.lanjut) hasil.lastOrNull()?.getOrNull(r.size).orEmpty() else s.teks.toString().trim(); repeat(s.lebar) { if (r.size < KOLOM) r += isi } }; hasil += r }
                    val n = hasil.maxOfOrNull { it.size } ?: 0; out += hasil.map { r -> r + List(n - r.size) { "" } }
                }; dalam-- }
            }
        } }
        val tulisan = luar.filter { it.isNotBlank() }
        return out.filter { it.size > 1 }.mapIndexed { i, b -> TabelBerkas("Tabel ${i + 1}", b) } + if (tulisan.size >= 2) listOf(TabelBerkas("Tulisan di Luar Tabel", tulisan.map { listOf(it.trim()) }, tulisan = true)) else emptyList()
    }
}

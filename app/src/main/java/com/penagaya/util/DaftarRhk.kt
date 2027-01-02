package com.penagaya.util

import org.json.JSONArray
import org.json.JSONObject

/** Satu RHK di daftar dari kantor. [no]: nomornya di daftar itu. [target]: angka atau tulisan target apa adanya. [potongan]: baris yang digabung. */
data class RhkDaftar(val no: String, val rhk: String, val indikator: Map<String, String> = emptyMap(), val capaian: Map<String, String> = emptyMap(), val satuan: List<String> = emptyList(), val potongan: List<String> = emptyList()) {
    val kunci get() = DaftarRhk.kunci(rhk)
}

/**
 * Mengenali daftar RHK di tabel atau tulisan. Bentuk edaran berbeda-beda, jadi kolomnya dikenali dari judulnya, bukan dari letaknya;
 * yang tidak dikenali ditanyakan ke pengguna. Tidak ada bunyi RHK, jenjang, atau jabatan yang ditulis tetap di sini.
 */
object DaftarRhk {
    /** Nomor kolom tiap isian; null bila tidak ada. [tebakan]: kolom angka tanpa judul, dipakai sebagai target hanya bila pengguna mengiyakan. */
    data class Kolom(val kepala: Int, val rhk: Int, val no: Int? = null, val jenjang: Int? = null, val kuantitas: Int? = null, val kualitas: Int? = null, val waktu: Int? = null, val satuan: Int? = null, val target: Int? = null, val aspek: Int? = null, val indikator: Int? = null, val tebakan: Int? = null)

    fun rapi(s: String) = s.replace(Regex("""[\s\u00A0]+"""), " ").trim()
    fun kunci(s: String) = s.lowercase().replace(Regex("""[^\p{L}\p{N}]+"""), " ").trim()
    private fun huruf(s: String) = s.count(Char::isLetter)

    // ---------- Tabel ----------

    private fun nilaiJudul(s: String): Int = kunci(s).let { j -> when {
        j.length > 60 -> 0
        Regex("""\b(atasan|pimpinan|intervensi|diintervensi)\b""").containsMatchIn(j) -> 0
        j == "rencana hasil kerja" || j == "rhk" -> 10
        j.startsWith("rencana hasil kerja") || j.startsWith("rhk ") || j.endsWith(" rhk") -> 8
        j == "hasil kerja" || j == "uraian rhk" -> 5
        else -> 0
    } }

    /** Kolom-kolomnya, atau null bila tidak ada kolom yang jelas berisi RHK. */
    fun kenali(t: TabelBerkas): Kolom? {
        var terbaik: Triple<Int, Int, Int>? = null
        t.baris.take(60).forEachIndexed { i, r -> if (r.count { it.isNotBlank() } >= 2) r.forEachIndexed { j, s -> nilaiJudul(s).let { n -> if (n > (terbaik?.first ?: 0)) terbaik = Triple(n, i, j) } } }
        return terbaik?.let { (_, i, j) -> kolom(t, i, j) }
    }

    /** Dipakai juga saat pengguna menunjuk sendiri kolom RHK-nya; [kepala] -1 berarti tabelnya tanpa baris judul. */
    fun kolom(t: TabelBerkas, kepala: Int, rhk: Int): Kolom {
        if (kepala < 0) return Kolom(-1, rhk)
        // Judul dua baris: sel judul yang digabung ke bawah masih berbunyi sama
        var akhir = kepala; while (akhir + 1 < t.baris.size && akhir - kepala < 3 && t.baris[akhir + 1].getOrNull(rhk).orEmpty().let { it.isNotBlank() && it == t.baris[kepala][rhk] }) akhir++
        val n = t.baris[kepala].size
        val judul = (0 until n).map { j -> (kepala..akhir).map { kunci(t.baris[it].getOrElse(j) { "" }) }.filter { it.isNotEmpty() }.distinct().joinToString(" ") }
        /** Yang paling dekat dengan kolom RHK; kanannya didahulukan, karena edaran sering mengulang kolom yang sama di kiri. */
        fun cari(cocok: (String) -> Boolean) = (rhk + 1 until n).firstOrNull { cocok(judul[it]) } ?: (rhk - 1 downTo 0).firstOrNull { cocok(judul[it]) }
        fun aspek(a: String) = cari { a in it && "target" !in it && "realisasi" !in it && it.length <= 60 }
        val no = (rhk - 1 downTo 0).firstOrNull { judul[it] in setOf("no", "nomor", "no urut", "nomor urut", "no rhk") }
        val kAspek = cari { it == "aspek" || it == "aspek indikator" }
        val target = cari { it == "target" || it.startsWith("target ") && "waktu" !in it && "kualitas" !in it }
        val k = Kolom(akhir, rhk, no, cari { "jenjang" in it || "pelaksana" in it || it == "jabatan" || it.startsWith("jabatan fungsional") }, aspek("kuantitas"), aspek("kualitas"), aspek("waktu"),
            cari { it.startsWith("satuan") || it == "output" || it.endsWith(" output") }, target, kAspek, if (kAspek == null) null else cari { it.startsWith("indikator") })
        if (target != null) return k
        val g = kelompok(t, k)
        return k.copy(tebakan = (0 until n).filter { judul[it].isEmpty() && it != no }.sortedBy { kotlin.math.abs(it - rhk) * 2 + if (it < rhk) 1 else 0 }.firstOrNull { j ->
            val isi = g.map { (_, r) -> r.firstNotNullOfOrNull { b -> b.getOrNull(j)?.trim()?.takeIf { it.isNotEmpty() } } }
            // Angka yang hanya naik satu-satu adalah nomor baris, bukan target
            val angka = isi.mapNotNull { it?.toIntOrNull() }
            isi.count { it != null && it.any(Char::isDigit) && it.length <= 40 } * 2 > g.size && g.size >= 3 && angka.size * 2 > g.size && angka.zipWithNext().any { (a, b) -> b <= a }
        })
    }

    /** Baris-baris tiap RHK. RHK yang selnya kosong di baris lanjutan ikut RHK di atasnya. */
    private fun kelompok(t: TabelBerkas, k: Kolom): List<Pair<String, List<List<String>>>> {
        val out = LinkedHashMap<String, Pair<String, MutableList<List<String>>>>(); var kini: String? = null
        t.baris.drop(k.kepala + 1).forEach { r ->
            val s = rapi(r.getOrElse(k.rhk) { "" })
            if (s.isNotEmpty() && huruf(s) >= 8) { kini = kunci(s); out.getOrPut(kunci(s)) { s to mutableListOf() }.second += r }
            else if (s.isEmpty() && r.any { it.isNotBlank() }) kini?.let { out.getValue(it).second += r }
        }
        return out.values.map { it.first to it.second }
    }

    private fun bagian(s: String): List<String> = rapi(s).split(Regex("""\s*(?:/|,|;|\bdan\b)\s*""")).filter { it.isNotBlank() }.let { l ->
        // "Ahli Pertama/Muda/Madya": kata depannya hanya ditulis sekali
        val depan = l.firstOrNull()?.substringBeforeLast(' ', "").orEmpty()
        l.map { if (depan.isNotEmpty() && ' ' !in it) "$depan $it" else it }
    }
    private fun semua(s: String) = Regex("""\bsemua\b|\bseluruh\b""").containsMatchIn(s.lowercase())

    /** Jenjang yang ada di tabel dan jumlah RHK-nya masing-masing, urut kemunculannya. Kosong bila tabelnya tidak membedakan jenjang. */
    fun jenjang(t: TabelBerkas, k: Kolom): List<Pair<String, Int>> {
        val j = k.jenjang ?: return emptyList(); val nama = LinkedHashMap<String, String>()
        kelompok(t, k).forEach { (_, r) -> r.forEach { b -> b.getOrElse(j) { "" }.takeIf { it.isNotBlank() && !semua(it) }?.let(::bagian)?.forEach { nama.getOrPut(kunci(it)) { it } } } }
        return if (nama.size !in 2..20) emptyList() else nama.values.map { n -> n to susun(t, k, n).size }
    }
    private fun milik(sel: String, jenjang: String) = sel.isBlank() || semua(sel) || bagian(sel).any { kunci(it) == kunci(jenjang) }

    /** RHK untuk [jenjang] itu; null berarti tanpa penyaringan. */
    fun susun(t: TabelBerkas, k: Kolom, jenjang: String?, tebakan: Boolean = false): List<RhkDaftar> {
        val kTarget = k.target ?: k.tebakan.takeIf { tebakan }
        val l = kelompok(t, k).mapNotNull { (rhk, semuaBaris) ->
            val r = if (jenjang == null || k.jenjang == null) semuaBaris else semuaBaris.filter { milik(it.getOrElse(k.jenjang) { "" }, jenjang) }.ifEmpty { return@mapNotNull null }
            fun isi(c: Int?) = if (c == null) "" else (r + semuaBaris).firstNotNullOfOrNull { b -> rapi(b.getOrElse(c) { "" }).takeIf { it.isNotEmpty() } }.orEmpty()
            val indikator = LinkedHashMap<String, String>(); val capaian = LinkedHashMap<String, String>()
            if (k.aspek != null) r.forEach { b ->
                val a = SkpSusun.ASPEK.firstOrNull { it.lowercase() in b.getOrElse(k.aspek) { "" }.lowercase() } ?: return@forEach
                k.indikator?.let { c -> rapi(b.getOrElse(c) { "" }).takeIf { it.isNotEmpty() }?.let { indikator.putIfAbsent(a, it) } }; kTarget?.let { c -> rapi(b.getOrElse(c) { "" }).takeIf { it.isNotEmpty() }?.let { capaian.putIfAbsent(a, it) } }
            } else {
                listOf("Kuantitas" to k.kuantitas, "Kualitas" to k.kualitas, "Waktu" to k.waktu).forEach { (a, c) -> isi(c).takeIf { huruf(it) >= 8 }?.let { indikator[a] = it } }
                isi(kTarget).takeIf { it.isNotEmpty() }?.let { capaian["Kuantitas"] = it }
            }
            RhkDaftar(isi(k.no), rhk, indikator.mapValues { it.value.take(300) }, capaian, k.satuan?.let { c -> r.map { rapi(it.getOrElse(c) { "" }) }.filter { it.isNotEmpty() }.distinctBy(::kunci) }.orEmpty())
        }
        return nomori(l)
    }
    /** Nomor dari berkas hanya dipakai bila tiap RHK punya nomor sendiri; selain itu menurut urutannya. */
    private fun nomori(l: List<RhkDaftar>): List<RhkDaftar> {
        val n = l.map { it.no.trim().trimEnd('.', ')') }
        return if (n.all { it.isNotEmpty() && it.length <= 12 && ' ' !in it } && n.toSet().size == n.size) l.mapIndexed { i, x -> x.copy(no = n[i]) } else l.mapIndexed { i, x -> x.copy(no = "${i + 1}") }
    }

    /** Untuk bertanya kolom mana yang berisi RHK: nomor kolom, judulnya, dan contoh isinya. Hanya kolom yang isinya berupa kalimat. */
    fun pilihanKolom(t: TabelBerkas): List<Triple<Int, String, String>> = (0 until (t.baris.maxOfOrNull { it.size } ?: 0)).mapNotNull { j ->
        val isi = t.baris.map { rapi(it.getOrElse(j) { "" }) }.filter { it.isNotEmpty() }.distinct(); val kalimat = isi.filter { huruf(it) >= 15 && ' ' in it }
        if (kalimat.size < 2) null else Triple(j, isi.first().take(60), kalimat.first { it != isi.first() }.take(120))
    }.distinctBy { it.second to it.third }
    /** Baris judul untuk kolom yang ditunjuk pengguna: isi pertama di kolom itu bila pendek dan bukan kalimat RHK. */
    fun tunjuk(t: TabelBerkas, j: Int): Kolom {
        val i = t.baris.indexOfFirst { it.getOrElse(j) { "" }.isNotBlank() }; val s = rapi(t.baris.getOrNull(i)?.getOrNull(j).orEmpty())
        return kolom(t, if (s.length <= 40 && !Regex("""(?i)^(?:ter|pe|me)\p{L}+(?:nya|an|kan|i)?\s\p{L}+\s\p{L}+""").containsMatchIn(s)) i else -1, j)
    }

    // ---------- Tulisan ----------

    /** Tulisan yang disalin dari Excel tetap berkolom (dipisah tab), jadi dibaca sebagai tabel. */
    fun tabelDariTeks(s: String): TabelBerkas? {
        val b = s.lines().filter { it.isNotBlank() }.map { it.split('\t') }
        return if (b.size >= 2 && b.count { it.size >= 2 } * 2 > b.size) b.maxOf { it.size }.let { n -> TabelBerkas("Tempelan", b.map { r -> r.map { it.trim().removeSurrounding("\"") } + List(n - r.size) { "" } }) } else null
    }

    private val NOMOR = Regex("""^\s*(\d{1,3}(?:\.\d{1,3}){1,3}|\d{1,3}(?=\s*[.)\]]))\s*[.)\]]?\s*(?=\D)(.*)$""")
    private val POLOS = Regex("""^\s*(\d{1,3})\s+(\p{L}.*)$""")
    private val BUTIR = Regex("""^\s*[-–•●▪*✓]\s*(.+)$""")

    fun dariTeks(s: String): List<RhkDaftar> {
        class X(val no: String, val p: MutableList<String>)
        val l = mutableListOf<X>(); var harap = 1; var putus = true; var bernomor = false
        s.lines().forEach { b0 ->
            val b = b0.replace(Regex("""[*_~](?=\S)|(?<=\S)[*_~](?=\s|$)"""), "") // tebal dan miring di WA
            if (b.isBlank()) { putus = true; return@forEach }
            val m = NOMOR.find(b) ?: POLOS.find(b)?.takeIf { it.groupValues[1].toInt() == harap }
            val g = if (m == null) BUTIR.find(b) else null
            when {
                m != null -> { l += X(m.groupValues[1], mutableListOf(rapi(m.groupValues[2]))); harap = (m.groupValues[1].substringBefore('.').toIntOrNull() ?: 0) + 1; bernomor = true }
                g != null -> l += X("", mutableListOf(rapi(g.groupValues[1])))
                // Baris lanjutan: RHK yang terpotong karena lebar kolom atau disalin dari PDF
                l.isNotEmpty() && !putus && (bernomor || rapi(b).first().isLowerCase()) -> l.last().p += rapi(b)
                !bernomor -> l += X("", mutableListOf(rapi(b)))
            }
            putus = false
        }
        // Judul di atas daftar bernomor bukan RHK
        val isi = if (bernomor) l.dropWhile { it.no.isEmpty() } else l
        return nomori(isi.map { x -> RhkDaftar(x.no, x.p.filter { it.isNotEmpty() }.joinToString(" "), potongan = x.p.filter { it.isNotEmpty() }.takeIf { it.size > 1 }.orEmpty()) }.filter { huruf(it.rhk) >= 8 }.distinctBy { it.kunci })
    }
    /** Gabungannya keliru: tiap baris menjadi RHK sendiri, bernomor 4, 4b, 4c. */
    fun pisahkan(l: List<RhkDaftar>, no: String): List<RhkDaftar> = l.flatMap { x -> if (x.no != no || x.potongan.size < 2) listOf(x) else x.potongan.mapIndexed { i, p -> RhkDaftar(if (i == 0) x.no else x.no + ('a' + i), p) } }

    // ---------- Memilih lewat nomor ----------

    /** "1, 4, 7-10" atau "1.1-1.6, 2.3". Rentang mengikuti urutan di daftar. Hasil: nomor yang ada, lalu yang tidak ada. */
    fun nomor(s: String, l: List<RhkDaftar>): Pair<Set<String>, List<String>> {
        val urut = l.map { it.no.lowercase() }; val ada = LinkedHashSet<String>(); val tidak = mutableListOf<String>()
        s.lowercase().replace(Regex("""\s*(?:-|–|—|\bs\.?d\.?(?=\s)|\bsampai\b|\bhingga\b)\s*"""), "-").split(Regex("""[,;\s]+|\bdan\b""")).map { it.trim('.', ')', '(') }.filter { it.isNotEmpty() && it != "-" }.forEach { x ->
            val (a, z) = x.split('-').filter { it.isNotEmpty() }.let { (it.firstOrNull() ?: return@forEach) to it.last() }
            val i = urut.indexOf(a); val j = urut.indexOf(z)
            if (i < 0) tidak += a; if (j < 0 && z != a) tidak += z
            if (i >= 0 && j >= 0) (minOf(i, j)..maxOf(i, j)).forEach { ada += l[it].no }
        }
        return ada to tidak.distinct()
    }
    /** Kebalikannya: tiga nomor berurutan atau lebih ditulis sebagai rentang. */
    fun ringkas(dipilih: Set<String>, l: List<RhkDaftar>): String {
        val out = mutableListOf<String>(); var i = 0
        while (i < l.size) { if (l[i].no !in dipilih) { i++; continue }; var j = i; while (j + 1 < l.size && l[j + 1].no in dipilih) j++; if (j - i >= 2) out += "${l[i].no}-${l[j].no}" else (i..j).forEach { out += l[it].no }; i = j + 1 }
        return out.joinToString(", ")
    }

    // ---------- Menjadi RHK di Susun RHK ----------

    /** Target yang jelas: angka saja, atau satu angka diikuti satuannya. "RKT 1 RKO 28" dan "1 atau kondisional" diserahkan ke pengguna. */
    private fun target(a: String, s: String, satuan: List<String>): String? = when {
        s.isEmpty() -> null
        a == "Kualitas" -> s.replace(',', '.').toDoubleOrNull()?.let { n -> if (n in 0.0..1.0) "${Skp.rapi(n * 100)}%" else if (n <= 100) "${Skp.rapi(n)}%" else null } ?: s.takeIf { it.length <= 60 && Regex("""^\d+([.,]\d+)?\s*%.*""").matches(it) }
        Regex("""\d{1,5}""").matches(s) -> if (a == "Waktu") "$s bulan" else {
            val kata = satuan.map { it.split(' ') }; var n = 0; while (kata.isNotEmpty() && kata.all { it.size > n && kunci(it[n]) == kunci(kata[0][n]) }) n++
            var t = s; kata.firstOrNull()?.take(n)?.forEach { if (t.length + it.length < 60) t += " $it" }; t
        }
        Regex("""^\d{1,5}\s+\p{L}[^\d]*$""").matches(s) && s.length <= 60 && !Regex("""(?i)\b(atau|jika|bila|kondisional|sesuai|minimal|maksimal)\b""").containsMatchIn(s) -> s
        else -> null
    }

    fun rencana(x: RhkDaftar): SkpRencana {
        val r = SkpSusun.gantiRhk(SkpSusun.baru(), x.rhk.take(500))
        val ragu = x.capaian.filter { (a, s) -> target(a, s, x.satuan) == null }.map { (a, s) -> if (a == "Kuantitas") s else "$a $s" }
        val catatan = listOfNotNull(ragu.takeIf { it.isNotEmpty() }?.joinToString(", "), x.satuan.takeIf { it.isNotEmpty() && target("Kuantitas", x.capaian["Kuantitas"].orEmpty(), x.satuan) == null }?.joinToString(", ", "satuan ")).joinToString(", ")
        return r.copy(asal = x.no, catatan = catatan.take(400), indikator = SkpSusun.ASPEK.associateWith { a -> r.aspek(a).let { i -> SkpIndikator(x.indikator[a] ?: i.indikator, target(a, x.capaian[a].orEmpty(), x.satuan).orEmpty()) } })
    }

    // ---------- Simpanan ----------

    /** Daftar terakhir per tahun, supaya sisanya bisa diambil belakangan. Hanya tulisannya; berkasnya tidak ikut disimpan. */
    data class Simpanan(val sumber: String, val butir: List<RhkDaftar>)
    private fun peta(m: Map<String, String>) = JSONObject().also { o -> m.forEach { (k, v) -> o.put(k, v) } }
    private fun JSONObject?.peta(): Map<String, String> = this?.let { o -> o.keys().asSequence().associateWith { o.getString(it) } }.orEmpty()
    private fun JSONArray?.teks(): List<String> = this?.let { a -> List(a.length()) { a.getString(it) } }.orEmpty()
    fun keJson(x: Map<Int, Simpanan>): String = JSONObject().also { o -> x.forEach { (y, s) -> o.put("$y", JSONObject().put("sumber", s.sumber).put("butir", JSONArray(s.butir.map { b ->
        JSONObject().put("no", b.no).put("rhk", b.rhk).put("indikator", peta(b.indikator)).put("capaian", peta(b.capaian)).put("satuan", JSONArray(b.satuan)).put("potongan", JSONArray(b.potongan)) }))) } }.toString()
    fun dariJson(s: String?): Map<Int, Simpanan> = try { JSONObject(s ?: "{}").let { o -> o.keys().asSequence().associate { y -> y.toInt() to o.getJSONObject(y).let { x -> Simpanan(x.optString("sumber"), x.getJSONArray("butir").let { a -> List(a.length()) { i -> a.getJSONObject(i).let { b ->
        RhkDaftar(b.getString("no"), b.getString("rhk"), b.optJSONObject("indikator").peta(), b.optJSONObject("capaian").peta(), b.optJSONArray("satuan").teks(), b.optJSONArray("potongan").teks()) } } }) } } } } catch (_: Exception) { emptyMap() }
}

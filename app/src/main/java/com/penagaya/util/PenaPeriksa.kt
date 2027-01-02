package com.penagaya.util

import android.content.Context
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import org.json.JSONArray
import org.json.JSONObject

/**
 * Periksa Naskah: menunjukkan kesalahan di naskah apa pun tanpa mengubahnya. Yang bisa dipastikan (ayat, penulis al-Jalalain,
 * harakat bolong, ragam Jawa yang sudah dikenal) diperiksa aplikasi; arti kata, terjemah, dan susunannya dinilai AI.
 * Perubahan baru dipasang sesudah pengguna mengetuk Betulkan.
 */
internal object PenaPeriksa {
    enum class Jenis(val label: String, val penting: Boolean) {
        AYAT("Ayat", true), HARAKAT("Harakat", true), ARTI("Arti kata", true), TERJEMAH("Terjemah", true), TOKOH("Nama ulama", true),
        SUSUNAN("Susunan", false), BAHASA("Ragam bahasa", false), EJAAN("Ejaan", false), KOREKSI("Koreksi Anda", false)
    }

    /** [letak]: nomor baris di naskah. [baru] kosong berarti saran yang harus dikerjakan pengguna sendiri. [bawaan]: kata yang sudah dikenal aplikasi. */
    data class Temuan(val letak: List<Int>, val jenis: Jenis, val lama: String, val baru: String, val alasan: String = "", val tampilLama: String = lama, val tampilBaru: String = baru, val bawaan: Boolean = false) {
        val bisa get() = baru.isNotEmpty()
        val arab get() = tampilLama.any { it in '\u0621'..'\u064A' }
    }
    class Hasil(val temuan: List<Temuan>, val ayatCocok: Int = 0, val ayatTidakTerbaca: Boolean = false, val aiGagal: Boolean = false) {
        val penting get() = temuan.count { it.jenis.penting }
        fun ringkasan(): String = listOfNotNull(
            if (temuan.isEmpty()) null else listOfNotNull(penting.takeIf { it > 0 }?.let { "$it penting" }, (temuan.size - penting).takeIf { it > 0 }?.let { "$it lainnya" }).joinToString(", ") + ".",
            if (ayatTidakTerbaca) "Ayat belum sempat dicocokkan ke mushaf." else if (ayatCocok > 0) "$ayatCocok ayat cocok dengan mushaf." else null,
            if (aiGagal) "Arti kata dan bahasanya belum sempat diperiksa." else null
        ).joinToString(" ")
    }

    // ---------- Ayat ----------

    private val QS = Regex("""(?i)Q\.?S\.?\s*(\p{L}[^\[\]():\d\n]{1,28}?)?\s*(?:[\[(]?(\d{1,3})[\])]?)?\s*[:/]\s*(\d{1,3})(?:\s*[-–]\s*(\d{1,3}))?""")
    private fun nama(s: String) = s.lowercase().replace(Regex("""^\s*(?:al|an|ar|as|asy|at|ath|az|ad|adz|adh|ash)[- ]"""), "").replace(Regex("""[^a-z]"""), "").replace("sh", "s").replace("dh", "d").replace("th", "t").replace("oo", "u").replace(Regex("""(.)\1"""), "$1").trimEnd('h')
    internal fun rujukanAyat(s: String): PenaAiSources.Ref? = QS.find(s)?.let { m ->
        val (n, no, a, b) = m.destructured
        val surah = no.toIntOrNull() ?: nama(n).takeIf { it.length >= 2 }?.let { k -> PenaAiSources.SURAH.indexOfFirst { nama(it) == k } + 1 } ?: 0
        if (surah !in 1..114) null else PenaAiSources.parseRef("$surah:$a" + if (b.isEmpty()) "" else "-$b")
    }
    private fun arab(t: String) = t.count { it in '\u0621'..'\u064A' }.let { a -> a > 0 && a * 2 > t.count(Char::isLetter) }

    /** Baris ayat beserta rujukannya: rujukan di baris itu sendiri, atau di baris berisi tepat sesudah atau sebelumnya. */
    internal fun barisAyat(teks: String): List<Pair<Int, PenaAiSources.Ref>> {
        val l = teks.lines(); val isi = l.indices.filter { l[it].isNotBlank() }
        return isi.mapIndexedNotNull { k, i ->
            if (!arab(l[i]) || PenaAiSources.verseKey(l[i]).split(' ').size < 2) return@mapIndexedNotNull null
            val sesudah = isi.getOrNull(k + 1)?.let { l[it].trim() }?.takeIf { !arab(it) && it.length <= 60 }
            val sebelum = isi.getOrNull(k - 1)?.let { l[it].trim() }?.takeIf { !arab(it) && it.endsWith(":") }
            (rujukanAyat(l[i]) ?: sesudah?.let(::rujukanAyat) ?: sebelum?.let(::rujukanAyat))?.let { i to it }
        }
    }

    internal fun nilaiAyat(letak: Int, baris: String, ref: PenaAiSources.Ref, mushaf: String): Temuan? {
        val t = baris.replace(Regex("""\(?\s*QS\..*$"""), "").trim()
        val a = PenaAiSources.verseKey(t); val m = PenaAiSources.verseKey(mushaf)
        val penuh = mushaf.replace(Regex("[۞۩]"), "").trim()
        if (" $a " in " $m ") {
            if (t.split(Regex("""\s+""")).count(PenaNaskah::bolong) < 2 || a != m) return null
            return Temuan(listOf(letak), Jenis.HARAKAT, t, penuh, "Harakat ${ref.label} belum lengkap. Gantinya dari mushaf.", ringkas(t), ringkas(penuh))
        }
        // Satu dua kata yang berbeda ditunjuk langsung; selebihnya ayatnya dipasang utuh
        val x = a.split(' ').toSet(); val beda = t.split(Regex("""\s+""")).filter { w -> PenaAiSources.verseKey(w).let { it.isNotEmpty() && it !in m.split(' ') } }
        val mirip = x.count { it in m.split(' ') } * 2 >= x.size
        return if (!mirip) Temuan(listOf(letak), Jenis.AYAT, t, "", "Teks Arab ini bukan ${ref.label}. Periksa surah dan nomor ayatnya.", ringkas(t))
        else Temuan(listOf(letak), Jenis.AYAT, t, penuh, "Tidak sama dengan ${ref.label} di mushaf.", beda.take(4).joinToString(" ").ifEmpty { ringkas(t) }, ringkas(penuh))
    }
    private fun ringkas(t: String) = t.split(Regex("""\s+""")).let { if (it.size <= 7) t else it.take(7).joinToString(" ") + " …" }

    // ---------- Yang dipastikan aplikasi ----------

    internal fun pasti(teks: String): List<Temuan> {
        val l = teks.lines(); val out = mutableListOf<Temuan>()
        val jalalain = PenaTafsir.betulkanJalalain(teks).lines()
        if (jalalain.size == l.size) l.indices.filter { l[it] != jalalain[it] }.forEach { i ->
            val (a, b) = beda(l[i], jalalain[i])
            out += Temuan(listOf(i), Jenis.TOKOH, l[i], jalalain[i], "Di Tafsir Al-Jalalain, al-Baqarah sampai al-Isra' ditulis as-Suyuthi, selebihnya al-Mahalli.", a, b)
        }
        val jawa = PenaKoreksi.jawa(teks)
        PenaKoreksi.daftar.filter { it.jawa == jawa && it.selalu }.forEach { k -> cari(teks, k.lama).takeIf { it.isNotEmpty() }?.let { out += Temuan(it, Jenis.KOREKSI, k.lama, k.baru, "Kata ini pernah Anda koreksi.") } }
        if (jawa && PenaNaskah.berkrama(teks)) PenaNaskah.temuanKrama(teks).groupBy { it.second.lowercase() to it.third }.forEach { (k, v) ->
            if (out.none { it.jenis == Jenis.KOREKSI && it.lama.equals(k.first, true) }) out += Temuan(v.map { it.first }.distinct(), Jenis.BAHASA, v.first().second.lowercase(), k.second, bawaan = true)
        }
        return out
    }
    private fun cari(teks: String, kata: String) = PenaNaskah.barisProsa(teks).filter { (_, t) -> utuh(kata, true).containsMatchIn(t) }.map { it.first }
    private fun utuh(s: String, abaikanHuruf: Boolean) = Regex((if (abaikanHuruf) "(?i)" else "") + (if (s.first().isLetter()) "(?<![\\p{L}\\p{M}’'-])" else "") + Regex.escape(s) + (if (s.last().isLetter()) "(?![\\p{L}\\p{M}’'-])" else ""))

    /** Bagian yang berbeda saja, supaya pengguna langsung melihat kata yang berubah. */
    internal fun beda(a: String, b: String): Pair<String, String> {
        val x = a.trim().split(Regex("""\s+""")); val y = b.trim().split(Regex("""\s+"""))
        var depan = x.zip(y).takeWhile { it.first == it.second }.size
        var belakang = x.drop(depan).asReversed().zip(y.drop(depan).asReversed()).takeWhile { it.first == it.second }.size
        // Kata yang hanya dibuang atau ditambah: satu kata di sebelahnya ikut ditampilkan, supaya gantinya tidak kosong
        if (depan + belakang >= minOf(x.size, y.size)) { if (belakang > 0) belakang-- else if (depan > 0) depan-- }
        return x.subList(depan, x.size - belakang).joinToString(" ") to y.subList(depan, y.size - belakang).joinToString(" ")
    }

    // ---------- Yang dinilai AI ----------

    private val DALIL = Regex("""(?i)\bQ\.?S\.?\b|\bHR\.|\bjuz\s+\d|\bhlm\.|https?://""")
    internal fun temuanAi(raw: String, baris: List<PenaRevisi.Baris>): List<Temuan> {
        val a = JSONObject(raw.substring(raw.indexOf('{'), raw.lastIndexOf('}') + 1)).optJSONArray("temuan") ?: return emptyList()
        val perNo = baris.associateBy { it.no }
        return (0 until a.length()).mapNotNull { a.optJSONObject(it) }.mapNotNull { o ->
            val b = perNo[o.optInt("no")] ?: return@mapNotNull null
            val jenis = when (o.optString("jenis").lowercase()) { "arti" -> Jenis.ARTI; "terjemah" -> Jenis.TERJEMAH; "tokoh" -> Jenis.TOKOH; "susunan" -> Jenis.SUSUNAN; "bahasa" -> Jenis.BAHASA; "ejaan" -> Jenis.EJAAN; else -> return@mapNotNull null }
            val salah = o.optString("salah").trim(); val betul = o.optString("betul").trim(); val alasan = o.optString("alasan").trim().take(260)
            if (PenaAiPiss.bannedLatin("$betul $alasan")) return@mapNotNull null
            // Teks Arab dan saran susunan tidak pernah diganti dari penilaian AI; cukup ditunjukkan
            if (jenis == Jenis.SUSUNAN || b.terkunci || betul.isEmpty()) return@mapNotNull if (alasan.length < 12) null else Temuan(listOf(b.letak), jenis, salah.takeIf { it.isNotEmpty() && it in b.teks } ?: ringkas(b.teks), "", alasan)
            if (salah.isEmpty() || salah == betul || !utuh(salah, false).containsMatchIn(b.teks) || '\n' in betul || "{{" in betul || betul.length > salah.length * 3 + 160) return@mapNotNull null
            if (DALIL.findAll(betul).any { it.value.lowercase() !in b.teks.lowercase() } || betul.any { it in '\u0621'..'\u064A' } && !salah.any { it in '\u0621'..'\u064A' }) return@mapNotNull null
            Temuan(listOf(b.letak), jenis, salah, betul, alasan)
        }
    }

    private suspend fun nilai(context: Context, keys: PenaAi.Keys, judul: String, bagian: List<PenaRevisi.Baris>, jawa: Boolean): List<Temuan> {
        val isi = JSONArray(bagian.map { JSONObject().put("no", it.no).put("teks", if (it.jenis == PenaRevisi.Jenis.ARAB) it.teks.take(700) else it.teks) })
        val prompt = buildString {
            append("Kamu korektor naskah keagamaan (khutbah, kultum, materi) yang teliti dan jujur. Baca naskah di bawah baris demi baris, lalu tunjukkan HANYA kesalahan yang kamu yakini. Jangan menulis ulang naskah dan jangan mengusulkan perubahan selera.\n")
            append("Jenis temuan:\n- arti: kata yang maknanya keliru di kalimat itu.\n- terjemah: terjemah yang tidak sesuai teks Arab di atasnya, atau ada bagian teks Arab yang tidak diterjemahkan.\n- tokoh: ucapan, kitab, atau gelar yang dinisbatkan kepada orang yang salah, atau khatib terdengar seolah mendengar sendiri dari ulama terdahulu.\n- susunan: penjelasan ayat yang terpisah jauh dari ayatnya, ayat yang temanya tidak cocok, pengulangan, atau judul yang tidak selaras dengan isinya.\n")
            append(if (jawa) "- bahasa: ngoko di kalimat krama, krama di terjemah ayat (yang seharusnya ngoko luhur memakai \"sira\"), unggah-ungguh yang keliru, kata yang tidak dikenal jamaah.\n" else "- bahasa: kalimat rancu atau tidak baku yang mengganggu pemahaman.\n")
            append("- ejaan: salah ketik.\n")
            append("\"salah\" disalin PERSIS dari barisnya, sependek mungkin (satu kata atau frasa). \"betul\" adalah gantinya, langsung bisa dipasang di tempat yang sama. Untuk susunan, \"betul\" dikosongkan dan \"alasan\" berisi saran yang jelas. \"alasan\" satu kalimat bahasa Indonesia sederhana. Jangan menambah ayat, hadis, atau rujukan baru. Harakat dan kecocokan ayat sudah diperiksa terpisah, jangan ditunjuk.\n")
            if (jawa) append("\nPEDOMAN BAHASA JAWA:\n").append(PenaNaskah.JAWA_GAMPANG).append("\n").append(PenaNaskah.PELAJARAN_JAWA).append("\n")
            PenaKoreksi.pertimbangan(jawa).takeIf { it.isNotEmpty() }?.let { append("\n").append(it).append("\n") }
            append("\nBalas HANYA JSON {\"temuan\": [{\"no\": 3, \"jenis\": \"arti\", \"salah\": \"…\", \"betul\": \"…\", \"alasan\": \"…\"}]}; kosong bila tidak ada kesalahan.\n\n")
            append(JSONObject().put("judul", judul).put("naskah", isi))
        }
        return temuanAi(PenaAi.generate(context, keys, prompt, json = true, task = PenaAi.Task.ANSWER), bagian)
    }

    /** Memeriksa seluruh naskah. Langkah yang gagal tidak membatalkan temuan lainnya; kegagalannya disebut di ringkasan. */
    suspend fun periksa(context: Context, keys: PenaAi.Keys, teks: String): Hasil = coroutineScope {
        val semua = PenaRevisi.baris(teks); val jawa = PenaKoreksi.jawa(teks); val lines = teks.lines()
        val ayat = async {
            var gagal = false; var cocok = 0
            val t = barisAyat(teks).mapNotNull { (i, ref) ->
                val v = try { kotlinx.coroutines.withTimeoutOrNull(20_000) { PenaAiSources.verse(context, ref) } } catch (e: CancellationException) { throw e } catch (_: Exception) { null }
                if (v == null || v.simple.isBlank()) { gagal = true; null } else nilaiAyat(i, lines[i], ref, v.imla.replace(Regex("""\s*﴿[٠-٩]+﴾"""), "")).also { if (it == null || it.jenis == Jenis.HARAKAT) cocok++ }
            }
            Triple(t, cocok, gagal)
        }
        val harakat = async {
            val barisnya = barisAyat(teks).map { it.first }.toSet()
            PenaNaskah.harakat(context, keys, teks).mapNotNull { (a, b) ->
                val i = lines.indexOfFirst { it.trim('\u2060', '\u2063', ' ') == a }; if (i < 0 || i in barisnya) return@mapNotNull null
                val kata = a.split(Regex("""\s+""")).zip(b.split(Regex("""\s+"""))).filter { it.first != it.second }
                Temuan(listOf(i), Jenis.HARAKAT, a, b, "Harakatnya belum lengkap. Gantinya diusulkan AI, periksa kembali sebelum dibacakan.", kata.take(4).joinToString(" ") { it.first }, kata.take(4).joinToString(" ") { it.second })
            }
        }
        val bagian = mutableListOf(mutableListOf<PenaRevisi.Baris>()); var n = 0
        for (b in semua) { if (n > 5000 && !b.terkunci) { bagian += mutableListOf<PenaRevisi.Baris>(); n = 0 }; bagian.last() += b; n += b.teks.length.coerceAtMost(700) }
        var galat = 0; var terakhir: Exception? = null
        val ai = bagian.filter { it.isNotEmpty() }.map { g -> async { try { nilai(context, keys, semua.first().teks, g, jawa) } catch (e: CancellationException) { throw e } catch (e: Exception) { galat++; terakhir = e; emptyList() } } }.awaitAll().flatten()
        val (tAyat, cocok, gagalAyat) = ayat.await()
        val hasil = gabung(tAyat + harakat.await() + pasti(teks), ai)
        if (galat > 0 && hasil.isEmpty()) terakhir?.let { throw it }
        Hasil(hasil, cocok, gagalAyat, galat > 0)
    }

    /** Temuan AI yang menyentuh kata yang sama dengan temuan aplikasi tidak diulang. Yang penting didahulukan, lalu menurut urutan baris. */
    internal fun gabung(pasti: List<Temuan>, ai: List<Temuan>): List<Temuan> {
        val out = pasti.toMutableList()
        ai.forEach { t -> if (out.none { p -> p.letak.any { it in t.letak } && (p.lama.contains(t.lama, true) && p.jenis != Jenis.SUSUNAN || t.lama.contains(p.lama, true) && t.bisa && p.bisa) }) out += t }
        return out.sortedWith(compareBy({ !it.jenis.penting }, { it.letak.first() }))
    }

    /** Kalimat di sekitar kata yang ditunjuk: (sebelum, katanya, sesudah). Null bila katanya Arab atau seluruh barisnya yang ditunjuk. */
    fun konteks(teks: String, t: Temuan): Triple<String, String, String>? {
        val baris = teks.lines().getOrNull(t.letak.first())?.trim() ?: return null
        if (t.arab || t.tampilLama.length * 10 >= baris.length * 8) return null
        val m = utuh(t.tampilLama, true).find(baris) ?: return null
        val a = baris.substring(0, m.range.first).let { s -> s.substring(Regex("""[.!?]\s+""").findAll(s).lastOrNull()?.range?.last?.plus(1) ?: 0) }
        val z = baris.substring(m.range.last + 1).let { s -> Regex("""[.!?](?=\s|$)""").find(s)?.let { s.substring(0, it.range.last + 1) } ?: s }
        val depan = if (a.length <= 80) a else "…" + a.takeLast(60).substringAfter(' ')
        val belakang = if (z.length <= 80) z else z.take(60).substringBeforeLast(' ') + "…"
        return Triple(depan, m.value, belakang)
    }

    /**
     * Perbaikan yang layak ditawarkan untuk diingat: hanya ragam bahasa dan ejaan. Arti, terjemah, ayat, harakat, nama ulama, dan
     * susunan bergantung sepenuhnya pada naskahnya. Kata bawaan aplikasi dan yang sudah diingat tidak ditawarkan lagi.
     */
    fun layakDiingat(teks: String, temuan: List<Temuan>): List<PenaKoreksi.Butir> {
        val latin = PenaNaskah.latin(teks); val jawa = PenaUji.inLanguage(latin, PenaBahasa.JAWA)
        if (!jawa && !PenaUji.inLanguage(latin, PenaBahasa.ID)) return emptyList()
        return temuan.filter { (it.jenis == Jenis.BAHASA || it.jenis == Jenis.EJAAN) && it.bisa && !it.bawaan }.mapNotNull { t ->
            val contoh = konteks(teks, t)?.let { (a, k, z) -> a + (if (k.first().isUpperCase()) t.baru.replaceFirstChar(Char::uppercase) else t.baru) + z } ?: ""
            PenaKoreksi.Butir(t.lama, t.baru, jawa, selalu = false, contoh = contoh).takeIf { b -> PenaKoreksi.sah(b) && PenaKoreksi.daftar.none { it.jawa == jawa && it.lama.equals(b.lama, true) } }
        }.distinctBy { it.lama.lowercase() }
    }

    /** Memasang satu temuan; baris lain tidak tersentuh. Naskahnya kembali apa adanya bila katanya sudah tidak ada. */
    fun pasang(teks: String, t: Temuan): String {
        if (!t.bisa) return teks
        val longgar = t.jenis == Jenis.BAHASA || t.jenis == Jenis.KOREKSI
        return teks.lines().mapIndexed { i, l ->
            if (i !in t.letak) l else if (t.lama == l.trim()) l.replace(t.lama, t.baru)
            else utuh(t.lama, longgar).replace(l) { m -> if (longgar && m.value.first().isUpperCase()) t.baru.replaceFirstChar(Char::uppercase) else t.baru }
        }.joinToString("\n")
    }
}

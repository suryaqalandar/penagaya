package com.penagaya.util

import android.content.Context
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import org.json.JSONArray
import org.json.JSONObject

/**
 * Penyelesaian naskah lisan (khutbah, kultum), menurut suntingan pemilik atas khutbah bahasa Jawa:
 * nukilan kitab diberi harakat, bait syair ditulis per larik, ayat memakai ejaan imla'i, dan krama Jawa dibaca ulang.
 */
object PenaNaskah {
    private const val HARAKAT = "\u064B-\u0652"
    private val TANDA = Regex("[\u0610-\u061A\u064B-\u065F\u0670\u0640\u06D6-\u06ED]")
    private fun huruf(s: String) = TANDA.replace(s, "").filter { it in '\u0621'..'\u064A' || it == '\u0671' }
    private fun arab(t: String) = t.count { it in '\u0621'..'\u064A' }.let { a -> a > 0 && a * 2 > t.count(Char::isLetter) }
    private fun rujukan(t: String) = t.startsWith("(") && t.endsWith(")") && t.length > 12

    // ---------- Harakat ----------

    /** Baris Arab yang masih gundul atau berharakat sebagian; teks baku khutbah dan ayat tidak termasuk (keduanya dipasang aplikasi). */
    internal fun gundul(text: String): List<String> = PenaAi.withoutSources(text).lines().map { it.trim('\u2060', '\u2063', ' ') }
        .filter { arab(it) && !rujukan(it) && "{{" !in it && it.length in 8..1500 }
        .filter { b -> b.count { it in '\u064B'..'\u0652' } * 100 < b.count { it in '\u0621'..'\u064A' } * 60 || kataBolong(b).let { (n, semua) -> n >= 2 && n * 100 >= semua * 8 } }.distinct().take(12)

    /** Jumlah kata yang harakatnya kurang, dan jumlah semua kata. */
    private fun kataBolong(baris: String): Pair<Int, Int> = baris.split(Regex("\\s+")).filter { huruf(it).length > 1 }.let { k -> k.count(::bolong) to k.size }

    /** Ada huruf yang seharusnya berharakat tetapi kosong. Alif, huruf mad, dan lam syamsiyah memang tidak berharakat. */
    internal fun bolong(kata: String): Boolean {
        class H(val c: Char, val tanda: String)
        val h = mutableListOf<H>()
        for (c in kata) if (c in '\u0621'..'\u063A' || c in '\u0641'..'\u064A' || c == '\u0671') h += H(c, "") else if (h.isNotEmpty() && (c in '\u064B'..'\u0652' || c == '\u0670')) h[h.lastIndex] = H(h.last().c, h.last().tanda + c)
        return h.indices.any { i ->
            val c = h[i].c; val lalu = h.getOrNull(i - 1); val nanti = h.getOrNull(i + 1)
            // Tasydid tanpa fathah, kasrah, atau dhammah juga belum lengkap
            h[i].tanda == "\u0651" || h[i].tanda.isEmpty() && when (c) {
                'ا', 'ى', 'آ', 'ٱ', 'إ' -> false
                'و', 'ي' -> lalu == null || lalu.tanda.isEmpty() && lalu.c !in "اآ"
                'ل' -> !((lalu?.c == 'ا' || lalu?.c == 'ٱ' || lalu?.c == 'ل') && nanti != null && '\u0651' in nanti.tanda)
                else -> true
            }
        }
    }

    /** "جَحَدْتُمْ النِّعْمَةَ" → "جَحَدْتُمُ النِّعْمَةَ": mim dhamir bertemu alif lam. */
    private fun wasl(baris: String) = Regex("(?<=[هكت]\u064Fم)\u0652(?=\\s+[اٱ]ل)").replace(baris, "\u064F")

    /** Harakat dari AI dipasang kata demi kata, hanya bila hurufnya sama persis; kata yang hurufnya berubah tetap seperti di kitab. */
    internal fun pasangHarakat(asli: String, usulan: String): String {
        val a = asli.trim().split(Regex("\\s+")); val b = usulan.trim().split(Regex("\\s+"))
        if (a.size != b.size) return asli
        return a.zip(b).joinToString(" ") { (x, y) ->
            // Kata yang di kitab sudah lengkap harakatnya tidak diganti
            val sah = bolong(x) && huruf(x) == huruf(y) && huruf(x).isNotEmpty() && !Regex("[$HARAKAT]{3,}|[\u064E-\u0650]{2,}").containsMatchIn(y)
            if (!sah) x else {
                // Tanda baca mengikuti kitab; dari usulan hanya diambil huruf dan harakatnya
                val depan = x.takeWhile { it !in '\u0621'..'\u064A' && it != '\u0671' }; val belakang = x.takeLastWhile { it !in '\u0621'..'\u0652' && it != '\u0671' }
                depan + y.trim { it !in '\u0621'..'\u0652' && it != '\u0671' && it != '\u0670' } + belakang
            }
        }
    }

    /** Pasangan (baris asli, baris berharakat) untuk nukilan yang masih gundul. */
    internal suspend fun harakat(context: Context, keys: PenaAi.Keys, text: String): List<Pair<String, String>> {
        val baris = gundul(text); if (baris.isEmpty()) return emptyList()
        return try {
            val raw = PenaAi.generate(context, keys, "Beri harakat lengkap pada setiap teks Arab di bawah menurut nahwu dan sharaf yang benar, agar khatib tidak salah baca. " +
                "Jangan mengubah, menambah, atau mengurangi satu huruf pun, tanda baca, maupun jumlah katanya. Kata yang i'rabnya tidak kamu yakini dibiarkan tanpa harakat akhir. " +
                "Balas HANYA JSON {\"baris\": [\"…\"]} dengan jumlah dan urutan yang sama.\n" + JSONObject().put("baris", JSONArray(baris)), json = true)
            val hasil = JSONObject(raw.substring(raw.indexOf('{'), raw.lastIndexOf('}') + 1)).getJSONArray("baris")
            if (hasil.length() != baris.size) emptyList()
            else baris.indices.map { baris[it] to wasl(pasangHarakat(baris[it], hasil.optString(it))) }.filter { it.first != it.second }
        } catch (e: CancellationException) { throw e } catch (_: Exception) { emptyList() }
    }

    // ---------- Bentuk naskah ----------

    /** Bait syair "sadr ... ajuz" dipecah menjadi dua larik supaya jedanya terbaca. */
    internal fun larik(text: String): String = text.lines().joinToString("\n") { l ->
        val m = Regex("""^(.*?\S)\s*(?:\.{3}|…)\s*(\S.*)$""").find(l)
        if (m == null || !arab(l) || rujukan(l.trim())) return@joinToString l
        val (a, b) = m.destructured; val x = a.split(' ').size; val y = b.split(' ').size
        if (x in 2..9 && y in 2..9 && x <= y * 2 && y <= x * 2) "$a ...\n$b" else l
    }

    /** Rujukan kitab tidak dibacakan khatib: nama kitab sudah disebut di kalimatnya, jilid dan halamannya tetap ada di daftar sumber. */
    internal fun tanpaRujukanKitab(text: String, diSumber: List<String>): String {
        fun kunci(s: String) = s.filter(Char::isLetterOrDigit)
        val ada = diSumber.map(::kunci).filter { it.isNotEmpty() }
        val out = mutableListOf<String>()
        for (l in text.lines()) {
            val t = l.trim('\u2060', '\u2063', ' ')
            if (rujukan(t) && kunci(t) in ada) continue
            out += l
        }
        return out.joinToString("\n").replace(Regex("\n{3,}"), "\n\n")
    }

    /** Rantai "سمعت فلانا يقول" di awal nukilan membuat khatib seolah mendengar sendiri; diganti pengantar yang menyebut pemilik ucapannya. */
    internal fun tanpaSanad(text: String): String {
        val lines = text.lines(); val out = mutableListOf<String>(); var i = 0
        while (i < lines.size) {
            val a = SANAD.find(lines[i].trim()); val n = (i + 1 until lines.size).firstOrNull { lines[it].isNotBlank() }
            val t = if (a == null || n == null) null else SANAD_ARTI.find(lines[n].trim())
            if (t == null) { out += lines[i++]; continue }
            val (label, nama, kata, isi) = t.destructured
            out += "$nama $kata:"; out += ""
            out += a!!.groupValues[1].trim().trim('«', '»', '"', '“', '”').trim(); out += ""
            out += "$label ${isi.trim().trim('"', '“', '”', '«', '»').replaceFirstChar(Char::uppercase)}"
            i = n!! + 1
        }
        return out.joinToString("\n")
    }
    private val SANAD = Regex("^س[\u064B-\u0652]*م[\u064B-\u0652]*ع[\u064B-\u0652]*ت[\u064B-\u0652]*\\s.{3,160}?ي[\u064B-\u0652]*ق[\u064B-\u0652]*و[\u064B-\u0652]*ل[\u064B-\u0652]*\\s*[:：،]\\s*(.+)$")
    private val SANAD_ARTI = Regex("""^(\p{L}+:)\s*(?:Aku|Saya|Kula|Ingsun)\s+(?:telah\s+)?(?:mendengar|mireng|midhanget|krungu)\s+(.{3,90}?),?\s+(ngendika|dhawuh|matur|berkata|mengatakan)(?:\s+(?:bilih|bahwa))?\s*[:,]?\s*(.+)$""")

    private fun kunciSumber(s: String) = s.filter(Char::isLetterOrDigit)
    internal fun samaSumber(a: String, b: String) = kunciSumber(a).let { x -> val y = kunciSumber(b); x.isNotEmpty() && y.isNotEmpty() && (x in y || y in x) }

    /** Sumber yang teks Arabnya dinukil di naskah, atau yang kitab tafsirnya disebut namanya. */
    internal fun sumberDinukil(naskah: String, sumber: Collection<PenaAiSources.Labeled>): List<String> {
        val nukilan = naskah.lines().map { it.trim() }.filter { arab(it) && !rujukan(it) && it.length >= 20 }
        return sumber.filter { s ->
            val sebutan = Regex("""^\(?Tafsir (?:Al|Ath|At|An|Ar|Ibnu|Adh|Asy)[- ](\p{L}{4,})""").find(s.citation)?.groupValues?.get(1)
            nukilan.any { PenaAiSources.locate(s.text, it) != null } || sebutan != null && Regex("""(?i)\b""" + Regex.escape(sebutan) + """\b""").containsMatchIn(naskah)
        }.map { it.citation }.distinct()
    }

    /** Pelajaran dari khutbah tahun baru 2027 yang dikoreksi pemilik; berlaku untuk khutbah dan kultum semua bahasa. */
    val ATURAN_LISAN = """
        SUSUNAN DALIL DI NASKAH LISAN:
        - Satu gagasan utama. Setiap ayat, hadis, dan nukilan harus langsung mendukung gagasan itu; pilih yang paling tepat, jangan menambah ayat bertema lain lalu dihubung-hubungkan. Contoh: untuk muhasabah pakai QS. Al-Hasyr: 18, bukan ayat persatuan.
        - Penjelasan ulama tentang satu ayat ditulis tepat sesudah ayat itu dan terjemahnya, tidak dipisah oleh ayat lain, dan tidak diulang di tempat lain.
        - Sebelum teks Arab, sebutkan siapa yang berkata dan nama kitabnya. Jangan memulai nukilan dengan rantai periwayat ("سمعت فلانا يقول"), karena khatib akan terdengar seolah mendengar sendiri; mulai dari isi ucapannya.
        - Terjemah mencakup seluruh ayat atau nukilan dari kata pertama sampai terakhir. Jangan melewatkan bagian awalnya, misalnya "وَإِذْ تَأَذَّنَ رَبُّكُمْ".
        - Tafsir Al-Jalalain: Al-Baqarah sampai Al-Isra' adalah tulisan Imam as-Suyuthi; Al-Fatihah serta Al-Kahfi sampai An-Nas tulisan Imam al-Mahalli. Sebut hanya penulis bagian itu.
        - Nama ulama ditulis dengan ejaan biasa yang mudah dibaca dan seragam (Imam al-Mahalli, Syaikh Abu Ali ad-Daqqaq), bukan ejaan ilmiah bergaris atas.
        - Judul dan isi harus menunjuk waktu dan pokok yang sama: bila isinya "sudah masuk tahun baru", judulnya jangan "menuju tahun baru".
        - Tutup dengan dua atau tiga amalan nyata yang bisa dikerjakan jamaah pekan itu.
    """.trimIndent()

    // ---------- Krama Jawa ----------

    /** Patokan utama bahasa Jawa: mudah dimengerti sekali dengar, bukan indah tetapi asing. */
    val JAWA_GAMPANG = """
        PATOKAN UTAMA: krama yang langsung dimengerti orang Jawa zaman sekarang, termasuk yang muda, dalam sekali dengar.
        - Pakai hanya kata krama yang lazim diucapkan sehari-hari di pengajian dan hajatan. Jangan memakai kata Kawi, kata pewayangan, kata sastra, atau kata kuna.
        - Bila ada dua pilihan, ambil yang paling dikenal: nindakaken (bukan nggilut), nglatih (bukan nggegulang), penting (bukan wigati/wigatos), lan (bukan tuwin), supados (bukan murih/mrih), kanthi (bukan linambaran), jelas (bukan cetha wela-wela), manfaat (bukan paedah/piguna), kesimpulan (bukan dudutan), penjelasan (bukan andharan), sedaya (bukan saindenging), tameng (bukan tamer/tamper).
        - Istilah agama yang sudah biasa didengar dipakai apa adanya: ibadah, taubat, takwa, sabar, ikhlas, syukur, istiqamah, amal, dosa, ganjaran, maksiat, nikmat, rezeki, sedekah.
        - Kata serapan yang sudah lazim lebih baik daripada padanan Jawa yang asing.
        - Kalimat pendek, paling banyak sekitar 18 kata, satu gagasan satu kalimat. Hindari kiasan bertumpuk; satu perumpamaan sederhana dari kehidupan desa sudah cukup.
        - Bila ragu sebuah kata dikenal atau tidak, ganti dengan kata yang pasti dikenal. Jangan mengarang kata.
    """.trimIndent()

    /** Pelajaran dari suntingan pemilik (31 Desember 2026): kiri yang ditulis AI, kanan yang benar. */
    val PELAJARAN_JAWA = """
        - Judul langsung menyebut pokok bahasannya, tanpa kata pembuka yang tidak bermakna (keliru: "Nyuwun Ngaso Nyiapaken Mental …"; benar: "Nyiapaken Mental lan Amal Sae Wiwit Sasi Rajab Kagem Nyambut Ramadhan").
        - Kata yang sering keliru → yang dipakai: saiki → sakniki; biyen → rumiyin; besuk → benjing; kanggo/kangge → kagem; menawa → menawi; bakal → badhe; wis → sampun; ora → boten; bisa → saged; maneh → malih; dadi → dados; sing → ingkang; bali → wangsul; ngarep-arep → ngajeng-ajeng; bekal → sangu; kemuliaan → kamulyan (imbuhan Jawa ka-an, bukan ke-an); bertaubat → taubat; ngrontokaken noda → ngresikaken kotoran.
        - Untuk jamaah pakai "kersa", bukan "purun". "Dawuhipun" (sabda), bukan "dawahipun" (jatuhnya). "Nggayuh kauripan akhirat", bukan "mimpangaken". "Tameng rohani", bukan "tamer". "Nindakaken ibadah kanthi tekun", bukan "nggilut ngibadah".
        - Terjemah AYAT yang berisi firman Allah kepada hamba-Nya memakai ngoko luhur: "sira" untuk manusia dan "-Ku" untuk Allah, bukan "panjenengan". Contoh: "Satuhune menawa sira padha syukur, temen Gusti Allah bakal nambahi nikmat marang sira, ananging menawa sira mbantah nikmat-Ku, temen siksa-Ku iku abot banget."
        - Seluruh terjemah AYAT memakai satu ragam itu dari awal sampai akhir, termasuk ayat yang bercerita: "saka, marang, iku, kang, mangkono uga, ayat-ayate", jangan tercampur "saking, dhumateng, menika, ingkang, mekaten ugi, ayat-ayatipun".
        - Penerjemahan yang pernah keliru → yang benar: تَأَذَّنَ = "paring pawarta" (bukan "mamerangi", itu berarti berperang); ضِيَاء = "sumunar/padhang" (bukan "aji"); kufur nikmat = "ngingkari/ngufuri" (bukan "mbesel"); لسان = "lisan" (bukan "lesan"); petungan wekdal (bukan "petangan wedal"); niti priksa dhiri (bukan "ngintun koreksi", itu berarti mengirim).
        - "Ngendika" hanya untuk Allah, Nabi, dan ulama; untuk lisan kita sendiri "ngucapaken".
        - Untuk diri sendiri jangan memakai krama inggil (ngendika, kersa, dhahar, ngaturi dhiri); pakai krama biasa atau krama andhap (kula, matur, nyuwun, sowan, ngajak dhiri pribadi). Untuk jamaah pakai krama inggil yang lazim, dan sapaannya selalu "panjenengan", tidak dicampur "sliramu" atau "sampeyan".
        - Terjemah HADIS memakai krama seperti qaul ulama, kecuali hadis qudsi: firman Allah di dalamnya memakai "sira" dan "-Ku". Begitu juga tafsir yang menguraikan firman Allah kepada hamba-Nya.
        - Tulis "Pangeran" dan "Pangeranira" (bukan "Pengeran"). "Amargi" untuk "karena", tetapi "krana Allah" tetap.
        - Imbuhan disambung tanpa tanda hubung: hidayahipun, perintahipun, laranganipun, ridhanipun.
        - Terjemah qaul ulama dan syair memakai krama, sama dengan kalimat di sekitarnya, jangan tiba-tiba ngoko.
        - Pujian ditulis utuh: "Allah Subhanahu wa Ta'ala", "Allah Ta'ala". Huruf besar hanya untuk nama dan awal kalimat.
        - Setiap kata harus bermakna di kalimatnya. Dilarang kata yang terulang tanpa arti ("selawe selawe"; maksudnya "winates") dan ungkapan karangan.
        Contoh rasa bahasa yang dikehendaki: "Awit saking takwa menika dados tameng rohani saha sangu ingkang paling utami nalika sowan dhumateng ngarsa dalem Allah Subhanahu wa Ta'ala." "Wekdal gesang ing dunya menika winates, mila saben dinten enggal tansah nggawa paseksi." "Sasi Rajab menika wekdal ingkang paling sae kagem taubat dhumateng Allah, ngresikaken kotoran maksiat, saha nyiapaken raga saha jiwa supados resik nalika mlebet ing sasi Ramadhan."
    """.trimIndent()

    private val KRAMA = listOf(
        "ngintun koreksi" to "niti priksa", "dudu namung" to "boten namung", "aja ngantos" to "sampun ngantos", "ingkang berbahagia" to "ingkang dipun rahmati Allah", "petangan wedal" to "petungan wekdal",
        "mau" to "wau", "dudu" to "sanes", "aja" to "sampun", "yaiku" to "inggih menika", "iku" to "menika", "saka" to "saking", "marang" to "dhumateng", "banjur" to "lajeng", "sejatine" to "saestunipun",
        "ngedohi" to "nebihi", "wedi" to "ajrih", "pangarep-arep" to "pangajeng-ajeng", "ngelmu" to "ilmu", "pokoking" to "pokokipun", "kito" to "kita", "bejo" to "begja", "lesaning" to "lisanipun", "mbesel" to "ngingkari",
        "saiki" to "sakniki", "biyen" to "rumiyin", "besuk" to "benjing", "kanggo" to "kagem", "kangge" to "kagem", "menawa" to "menawi", "bakal" to "badhe", "wis" to "sampun",
        "ora" to "boten", "bisa" to "saged", "maneh" to "malih", "dadi" to "dados", "sing" to "ingkang", "ngarep-arep" to "ngajeng-ajeng", "kemuliaan" to "kamulyan", "bertaubat" to "taubat",
        "dawahipun" to "dawuhipun",
        // Kata yang jarang dikenal → kata sehari-hari
        "nggilut" to "nindakaken", "nggegulang" to "nglatih", "wigati" to "penting", "wigatos" to "penting", "tuwin" to "lan", "murih" to "supados", "mrih" to "supados", "linambaran" to "kanthi",
        "sinartan" to "sarta", "hanggayuh" to "nggayuh", "tamer" to "tameng", "tamper" to "tameng", "dudutan" to "kesimpulan", "andharan" to "penjelasan",
        // Usulan yang disetujui pemilik (1 Januari 2027). "Krana Allah" (lillah) tetap.
        "k(?:a)?rana(?! (?:Allah|Gusti|Pangeran))" to "amargi", "sliramu" to "panjenengan", "anyar" to "enggal", "disusul" to "dipun susul", "mupangate" to "manfaatipun", "mupangatipun" to "manfaatipun", "mupangat" to "manfaat",
        "dipun utamaake" to "dipun utamakaken", "wasis" to "pinter", "nembe purun" to "nembe kersa", "ngaturi dhiri" to "ngajak dhiri", "podho" to "sami"
    ).map { (a, b) -> Regex("""(?i)(?<![\p{L}-])$a(?![\p{L}-])""") to b } +
        // Hanya yang berhuruf kecil: Dina, Bali, dan Kang bisa berarti nama
        listOf("dina" to "dinten", "bali" to "wangsul", "kang" to "ingkang").map { (a, b) -> Regex("""(?<![\p{L}-])$a(?![\p{L}-])""") to b }
    private val PUJIAN = listOf(Regex("""\bSubhanahuma\b""") to "Subhanahu", Regex("""(?<=\bAllah )Taala\b|(?<=\bwa )Taala\b""") to "Ta’ala", Regex("""(?i)(?<=\bjamaah )jumah\b""") to "Jumat",
        // Ejaannya Pangeran walaupun diucapkan "Pengeran"; berlaku juga di terjemah ayat
        Regex("""\bPengeran(?=\b|ira\b|ipun\b|mu\b|e\b|ku\b)""") to "Pangeran")
    private val IMBUHAN = Regex("""(\p{L}{2,})-n?ipun\b""")
    private val FIRMAN = Regex("""(?<=\p{L})-Ku\b|(?i:\bsira\b|\bIngsun\b)""")
    private val PETIK = Regex("""[“"][^”"\n]*[”"]""")
    private val LABEL = Regex("""^(?:Artinya|Tegesipun|Tegese):""")

    internal fun ngoko(permintaan: String) = Regex("""(?i)\bngoko\b""").containsMatchIn(permintaan)

    /** Kata ngoko atau Indonesia yang masih tertinggal di kalimat krama; petikan langsung dan terjemah ayat (ngoko luhur) tidak disentuh. */
    internal fun rapikanJawa(text: String): String {
        val lines = text.lines(); var sebelum = ""
        return lines.joinToString("\n") { l ->
            val t = l.trim()
            val ayat = LABEL.containsMatchIn(t) && ("{{" in sebelum && "AYAT" in sebelum || sebelum.startsWith("(QS"))
            if (t.isNotEmpty()) sebelum = t
            if (t.isEmpty() || arab(t) || "{{" in t || rujukan(t)) return@joinToString l
            val rapi = PUJIAN.fold(l) { s, (a, b) -> a.replace(s, b) }.let { s ->
                IMBUHAN.replace(s) { m -> m.groupValues[1] + (if (m.groupValues[1].last().lowercaseChar() in "aiueoé") "nipun" else "ipun") }
            }
            // Terjemah ayat, dan nukilan tafsir yang memuat firman Allah (-Ku, sira), memakai ngoko luhur
            if (ayat || FIRMAN.containsMatchIn(rapi)) return@joinToString rapi
            val petik = PETIK.findAll(rapi).map { it.range }.toList()
            KRAMA.fold(rapi to petik) { (s, _), (a, b) ->
                val r = PETIK.findAll(s).map { it.range }.toList()
                a.replace(s) { m -> if (r.any { m.range.first in it }) m.value else if (m.value[0].isUpperCase()) b.replaceFirstChar(Char::uppercase) else b } to r
            }.first
        }
    }

    /** Baris kalimat (nomor baris, isi) di luar teks Arab, penanda, rujukan, dan daftar sumber. Terjemah ayat hanya ikut bila [denganAyat]. */
    internal fun barisProsa(text: String, denganAyat: Boolean = false): List<Pair<Int, String>> {
        var sebelum = ""; val batas = PenaAi.withoutSources(text).trimEnd().lines().size
        return text.lines().take(batas).mapIndexedNotNull { i, l ->
            val t = l.trim(); val lalu = sebelum; if (t.isNotEmpty()) sebelum = t
            if (t.isEmpty() || arab(t) || "{{" in t || rujukan(t) || t.startsWith("(QS")) return@mapIndexedNotNull null
            val ayat = LABEL.containsMatchIn(t) && ("{{" in lalu && "AYAT" in lalu || lalu.startsWith("(QS"))
            if (ayat && !denganAyat) null else i to l
        }
    }
    internal fun latin(text: String) = barisProsa(text, denganAyat = true).joinToString("\n") { it.second }

    /** Ganti kata di kalimat biasa; petikan langsung tidak disentuh dan huruf besar di awal kata dipertahankan. */
    internal fun gantiProsa(text: String, aturan: List<Pair<Regex, String>>): String {
        val boleh = barisProsa(text).map { it.first }.toSet()
        return text.lines().mapIndexed { i, l ->
            if (i !in boleh) l else aturan.fold(l) { s, (r, b) ->
                val petik = PETIK.findAll(s).map { it.range }.toList()
                r.replace(s) { m -> if (petik.any { m.range.first in it }) m.value else if (m.value[0].isUpperCase()) b.replaceFirstChar(Char::uppercase) else b }
            }
        }.joinToString("\n")
    }

    /** Naskahnya memang krama, bukan sengaja ngoko. */
    internal fun berkrama(text: String): Boolean = latin(text).lowercase().let { t ->
        fun n(p: String) = Regex("""\b(?:$p)\b""").findAll(t).count()
        n("ingkang|dhumateng|menika|punika|saged|sampun|boten|panjenengan|nindakaken") > n("sing|kang|marang|iku|iki|bisa|wis|ora|kowe")
    }

    /** Kata ngoko atau asing yang dikenali aplikasi: (nomor baris, kata di naskah, gantinya). */
    internal fun temuanKrama(text: String): List<Triple<Int, String, String>> = barisProsa(text).flatMap { (i, l) ->
        if (FIRMAN.containsMatchIn(l)) return@flatMap emptyList()
        val terpakai = PETIK.findAll(l).map { it.range }.toMutableList()
        KRAMA.flatMap { (r, b) -> r.findAll(l).filter { m -> terpakai.none { m.range.first in it || m.range.last in it } }.toList().map { m -> terpakai += m.range; Triple(i, m.value, b) } }
    }

    internal class Butir(val teks: String, val jenis: String)

    /** Kalimat berhuruf Latin yang dibaca ulang: judul, isi, serta terjemah ayat dan nukilan. */
    internal fun butirJawa(text: String): List<Butir> {
        val out = mutableListOf<Butir>(); var sebelum = ""
        for (raw in PenaAi.withoutSources(text).lines()) {
            val t = raw.trim(); if (t.isEmpty()) continue
            val lalu = sebelum; sebelum = t
            if (arab(t) || "{{" in t || rujukan(t) || Regex("""(?i)^KHUTBAH (PERTAMA|KEDUA)\W*$""").matches(t) || t.length < 12) continue
            out += Butir(t, if (LABEL.containsMatchIn(t)) if ("AYAT" in lalu || lalu.startsWith("(QS")) "terjemah ayat" else "terjemah nukilan" else if (out.isEmpty() && t.length <= 140 && t.last() !in ".!?") "judul" else "isi")
        }
        return out
    }

    /** Hasil baca ulang satu butir diterima hanya bila isinya masih sama: panjang, nama berejaan ilmiah, dan angkanya. */
    internal fun terimaJawa(lama: String, baru: String): Boolean {
        val b = baru.trim()
        if (b.isEmpty() || '\n' in b || b == lama || b.length * 100 !in lama.length * 60..lama.length * 150) return false
        if (b.any { it in '\u0621'..'\u064A' } != lama.any { it in '\u0621'..'\u064A' } || PenaBahasa.looksIndonesian(b)) return false
        if (LABEL.find(lama)?.value != LABEL.find(b)?.value) return false
        val tetap = Regex("""[\p{L}’'ʿʾ-]*[āīūḥṣḍṭẓĀĪŪḤṢḌṬẒʿʾ][\p{L}’'ʿʾ-]*|\d+""").findAll(lama).map { it.value }.toSet()
        return tetap.all { it in b }
    }

    /** Baca ulang naskah Jawa oleh AI dengan pelajaran di atas; kembali pasangan (lama, baru) yang lolos pemeriksaan. */
    internal suspend fun bacaUlangJawa(context: Context, keys: PenaAi.Keys, text: String): List<Pair<String, String>> {
        val semua = butirJawa(text); if (semua.isEmpty()) return emptyList()
        val bagian = mutableListOf<MutableList<Butir>>(mutableListOf()); var n = 0
        for (b in semua) { if (n > 5000) { bagian += mutableListOf<Butir>(); n = 0 }; bagian.last() += b; n += b.teks.length }
        return kotlinx.coroutines.coroutineScope {
            bagian.map { daftar ->
                async {
                    try {
                        val isi = JSONArray(daftar.map { JSONObject().put("jenis", it.jenis).put("teks", it.teks) })
                        val raw = PenaAi.generate(context, keys, "Kamu penyunting naskah bahasa Jawa krama untuk jamaah umum. Baca ulang setiap butir di bawah: betulkan kata yang salah, tidak bermakna, atau rancu; " +
                            "ngoko dan Indonesia yang tercampur; unggah-ungguh; serta ejaan. Kata yang asing bagi jamaah biasa diganti dengan kata sehari-hari, dan kalimat yang panjang atau berbelit dibuat lebih sederhana. Maknanya tetap, jangan menambah atau membuang gagasan, dan butir yang sudah benar disalin apa adanya. " +
                            "Awalan \"Artinya:\", nama orang, dan nama kitab jangan diubah.\nPEDOMAN:\n$JAWA_GAMPANG\n$PELAJARAN_JAWA\n\n" +
                            "Balas HANYA JSON {\"baris\": [\"…\"]} dengan jumlah dan urutan yang sama.\n" + JSONObject().put("butir", isi), json = true)
                        val hasil = JSONObject(raw.substring(raw.indexOf('{'), raw.lastIndexOf('}') + 1)).getJSONArray("baris")
                        if (hasil.length() != daftar.size) emptyList() else daftar.indices.map { daftar[it].teks to hasil.optString(it).trim() }.filter { terimaJawa(it.first, it.second) }
                    } catch (e: CancellationException) { throw e } catch (_: Exception) { emptyList() }
                }
            }.awaitAll().flatten()
        }
    }

    private val KATA = Regex("""[\p{L}’'-]+""")
    private val NAMA_ILMIAH = Regex("""[āīūḥṣḍṭẓʿʾ]""", RegexOption.IGNORE_CASE)

    /** Kalimat yang diperiksa kata sulitnya: terjemah ayat (ngoko luhur) dan petikan tidak ikut. */
    private fun barisJawa(text: String) = butirJawa(text).filter { it.jenis != "terjemah ayat" }.map { it.teks }

    /** Pasangan (kata sulit, ganti) yang aman: satu kata biasa di naskah, bukan nama, diganti paling banyak tiga kata yang bukan bahasa Arab. */
    internal fun saringSulit(text: String, usulan: List<Pair<String, String>>): List<Pair<String, String>> {
        val baris = barisJawa(text); val kata = baris.flatMap { b -> KATA.findAll(PETIK.replace(b, "")).map { it.value } }.toSet()
        return usulan.map { it.first.trim() to it.second.trim() }.filter { (a, b) ->
            a.length >= 4 && b.isNotEmpty() && !a.equals(b, true) && b.split(' ').size <= 3 && KATA.matches(a) && !NAMA_ILMIAH.containsMatchIn(a) && b.none { it in '\u0621'..'\u064A' || it.isDigit() } &&
                // Kata yang di naskah selalu berhuruf besar adalah nama orang, kitab, atau bulan
                a.lowercase() in kata
        }.distinctBy { it.first.lowercase() }.take(40)
    }

    /** Ganti kata sulit di kalimat Jawa saja; judul, ayat, nama, dan petikan langsung aman. */
    internal fun gantiSulit(text: String, ganti: List<Pair<String, String>>): String {
        if (ganti.isEmpty()) return text
        val sasaran = barisJawa(text).toSet()
        val aturan = ganti.map { (a, b) -> Regex("(?i)(?<![\\p{L}’'-])" + Regex.escape(a) + "(?![\\p{L}’'-])") to b }
        return text.lines().joinToString("\n") { l ->
            if (l.trim() !in sasaran) l else aturan.fold(l) { s, (r, b) ->
                val petik = PETIK.findAll(s).map { it.range }.toList()
                r.replace(s) { m ->
                    val besar = m.value[0].isUpperCase(); val awal = s.substring(0, m.range.first).trimEnd().let { it.isEmpty() || it.last() in ".!?:" }
                    // Huruf besar di tengah kalimat menandakan nama
                    if (petik.any { m.range.first in it } || besar && !awal) m.value else if (besar) b.replaceFirstChar(Char::uppercase) else b
                }
            }
        }
    }

    /** Pembaca kedua: AI diminta membaca sebagai jamaah biasa dan menunjuk kata yang tidak ia kenal beserta gantinya. */
    internal suspend fun kataSulit(context: Context, keys: PenaAi.Keys, text: String): List<Pair<String, String>> {
        val baris = barisJawa(text); if (baris.isEmpty()) return emptyList()
        return try {
            val raw = PenaAi.generate(context, keys, "Kamu jamaah masjid desa di Jawa Timur, umur 30 tahun. Sehari-hari kamu berbahasa Jawa dan Indonesia, tetapi tidak membaca sastra Jawa. " +
                "Baca naskah di bawah. Tunjuk SETIAP kata yang tidak kamu kenal, jarang kamu dengar, terasa kuna, atau tidak pas maknanya di kalimat itu, lalu beri ganti berupa kata krama sehari-hari yang maknanya sama dan pas di kalimat itu. " +
                "Bentuk dan imbuhannya disesuaikan supaya bisa langsung menggantikan. Kata krama yang umum (ingkang, dhumateng, saged, sampun, badhe, panjenengan, nindakaken), istilah agama, dan nama jangan ditunjuk. " +
                "Balas HANYA JSON {\"kata\": [{\"sulit\": \"…\", \"ganti\": \"…\"}]}; kosong bila semuanya mudah.\n\n" + baris.joinToString("\n").take(9000), json = true)
            val a = JSONObject(raw.substring(raw.indexOf('{'), raw.lastIndexOf('}') + 1)).getJSONArray("kata")
            saringSulit(text, List(a.length()) { i -> a.getJSONObject(i).let { it.optString("sulit") to it.optString("ganti") } })
        } catch (e: CancellationException) { throw e } catch (_: Exception) { emptyList() }
    }

    /** Pasang pengganti baris utuh; baris lain tidak tersentuh. */
    internal fun pasang(text: String, ganti: List<Pair<String, String>>): String {
        if (ganti.isEmpty()) return text
        val peta = ganti.toMap()
        return text.lines().joinToString("\n") { l -> val t = l.trim('\u2060', '\u2063', ' '); peta[t]?.let { l.replace(t, it) } ?: l }
    }
}

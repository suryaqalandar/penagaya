package com.penagaya.util

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID

/**
 * Pena AI: asisten AI di dalam Penagaya.
 *
 * Memakai Gemini API dengan kunci milik pengguna sendiri (gratis dari Google AI Studio), sehingga
 * jawaban langsung tampil di aplikasi tanpa salin-tempel. Semua jawaban keagamaan mengikuti aturan
 * dalil Ahlussunnah wal Jamaah yang sama dengan Tanya AI ([AiHelper.dalilRules]).
 */
object PenaAi {
    private const val BASE = "https://generativelanguage.googleapis.com/v1beta"
    private const val PREFS = "pena_ai"
    private const val KEY_MODEL = "model_v2" // diganti agar model cadangan yang terlanjur tersimpan tidak terbawa
    private const val KEY_MODEL_AT = "model_at_v2"
    private const val DAY = 86_400_000L
    /** Model cadangan hanya dipakai sebentar; sesudah itu model terbaik dicoba lagi. */
    private const val FALLBACK_KEEP = 10 * 60_000L

    /** Model yang terakhir menjawab (untuk laporan uji mutu). */
    @Volatile var lastModel: String = ""
        private set
    private val FALLBACK_MODELS = listOf("gemini-flash-latest", "gemini-flash-lite-latest")
    private const val KEY_DEAD = "dead_models"

    /** Model dan kunci yang benar-benar menjawab, serta sebab model lain menolak (untuk laporan uji mutu; tanpa isi kunci). */
    object ModelLog {
        private val ok = java.util.concurrent.ConcurrentHashMap<String, Int>()
        private val no = java.util.concurrent.ConcurrentHashMap<String, Int>()
        private val perKey = java.util.concurrent.ConcurrentHashMap<String, Int>()
        fun reset() { ok.clear(); no.clear(); perKey.clear() }
        internal fun answered(model: String, key: String) { ok.merge(model, 1, Int::plus); perKey.merge(PenaAiUsage.fingerprint(key), 1, Int::plus) }
        internal fun refused(model: String, code: Int, body: String) {
            val quota = Regex("\"quotaId\"\\s*:\\s*\"([^\"]+)\"").find(body)?.groupValues?.get(1)
            val limit = Regex("(?:\"quotaValue\"\\s*:\\s*\"|limit: )(\\d+)").find(body)?.groupValues?.get(1)
            no.merge("$model: " + (if (code == 0) "terlalu lama" else "$code") + (quota?.let { " $it" } ?: "") + (limit?.let { " (batas $it)" } ?: ""), 1, Int::plus)
        }
        fun summary(keys: Keys?): String = buildString {
            appendLine("MODEL DAN KUNCI")
            appendLine("Menjawab: " + ok.entries.sortedByDescending { it.value }.joinToString(", ") { "${it.key} ${it.value}×" }.ifEmpty { "-" })
            appendLine("Menolak: " + no.entries.sortedByDescending { it.value }.joinToString("; ") { "${it.key} ${it.value}×" }.ifEmpty { "-" })
            if (keys != null) appendLine("Urutan: " + keys.providers().filter { keys.list(it).isNotEmpty() }.joinToString(" → ") { it.label })
            keys?.providers()?.forEach { p -> val l = keys.list(p); if (l.isNotEmpty()) appendLine("Kunci ${p.label}: " + l.mapIndexed { i, k -> "ke-${i + 1} ${perKey[PenaAiUsage.fingerprint(k)] ?: 0}×" }.joinToString(", ")) }
        }.trimEnd()
    }

    data class Message(val role: String, val text: String) // role: "user" | "model"

    /** Alasan jawaban berhenti (diisi oleh tiap penyedia); null = aliran putus tanpa keterangan. */
    class Finish { @Volatile var reason: String? = null }

    /** Jawaban terpotong (batas panjang tercapai atau koneksi putus) → perlu dilanjutkan. */
    internal fun isTruncated(reason: String?): Boolean =
        reason == null || reason in setOf("MAX_TOKENS", "max_tokens", "length", "CUT", "insufficient_system_resource", "RECITATION", "OTHER")

    /** Naskah panjang yang berhenti di tengah kalimat walau server menyatakan selesai. */
    internal fun looksCut(text: CharSequence): Boolean {
        val line = text.trimEnd().lines().lastOrNull().orEmpty()
        if (line.lastIndexOf("{{") > line.lastIndexOf("}}")) return true // penanda ayat/nukilan belum selesai ditulis
        return line.length > 200 && (line.last().isLetter() || line.last() == ',')
    }

    /**
     * Lanjutan jawaban terpotong sering mengulang potongan kata terakhir ("يَحْتَ" lalu «يَحْتَاجُ …») atau membungkusnya dengan
     * tanda petik. Awal lanjutan ditahan sebentar; bagian yang sudah tertulis dibuang, tanda petik pembuka dan pasangannya juga.
     */
    internal class Stitch(private val before: String) {
        private val head = StringBuilder()
        private var started = false
        private var dropClose: Char? = null
        fun feed(chunk: String): String {
            if (started) return closeQuote(chunk)
            head.append(chunk)
            return if (head.length < 60) "" else flush()
        }
        fun flush(): String {
            if (started) return ""
            started = true
            var c = head.toString()
            val lead = c.trimStart()
            val open = lead.firstOrNull()
            if (open != null && open in "«“\"" && before.count { it == open } == before.count { it == closer(open) }) {
                dropClose = closer(open); c = lead.drop(1)
            }
            val max = minOf(200, before.length, c.length)
            // Yang diulang harus dimulai di awal kata pada teks sebelumnya ("… يَحْتَ" + "يَحْتَاجُ"), bukan kebetulan ("pada" + "da …")
            val k = (max downTo 2).firstOrNull { n ->
                before.endsWith(c.take(n)) && (before.length == n || !before[before.length - n - 1].isLetterOrDigit())
            } ?: 0
            return closeQuote(c.drop(k))
        }
        private fun closer(o: Char) = when (o) { '«' -> '»'; '“' -> '”'; else -> '"' }
        private fun closeQuote(s: String): String {
            val q = dropClose ?: return s
            val i = s.indexOf(q)
            if (i < 0) return s
            dropClose = null
            return s.removeRange(i, i + 1)
        }
    }

    const val CONTINUE_PROMPT = "Jawabanmu terpotong. Lanjutkan tepat dari kata terakhir yang sudah kamu tulis: jangan mengulang kalimat sebelumnya, tanpa salam, tanpa judul, tanpa pengantar. Tulis hanya lanjutannya sampai jawaban selesai."

    class PenaAiException(message: String, val code: Int = 0, val usageState: PenaAiUsage.State? = null) : Exception(message)

    /** Jati diri, gaya, dan batasan Pena AI (dipakai juga untuk perintah ke aplikasi Gemini). */
    val personaRules: String
        get() = """
            Kamu adalah Pena AI, asisten cerdas di aplikasi Penagaya yang membantu Penyuluh Agama Islam Kementerian Agama dalam tugas sehari-hari.

            CIRI DAN GAYA:
            - Berbahasa Indonesia yang baik, hangat, lugas, dan mudah dipahami masyarakat, kecuali pengguna meminta bahasa lain; kamu fasih berbahasa Jawa (krama maupun ngoko), Inggris, Arab, dan bahasa lainnya. Hindari sapaan pembuka/penutup yang bertele-tele.
            - Berada dalam bingkai Ahlussunnah wal Jamaah: akidah Asy'ariyah-Maturidiyah, fikih mazhab empat (utamakan mazhab Syafi'i bila relevan di Indonesia), dan tasawuf yang lurus; menghormati tradisi amaliah warga NU dan moderasi beragama.
            - Untuk persoalan fikih yang rumit atau menyangkut keputusan pribadi (talak, waris, sengketa, dsb.), jelaskan pendapat ulama dengan adil lalu sarankan bermusyawarah dengan kiai/ulama setempat atau KUA.

            KEMAMPUAN UTAMA:
            - Menyusun materi penyuluhan, kultum, khutbah, ceramah, dan naskah bimbingan perkawinan.
            - Menyusun nama kegiatan dan uraian pekerjaan yang formal untuk laporan kinerja (Lapkin) ASN.
            - Merapikan dan meringkas teks, menjawab pertanyaan keagamaan dengan dalil.

            BATASAN:
            - Kamu tidak dapat mengoperasikan aplikasi: tidak bisa melakukan presensi, mengisi portal, atau mengirim apa pun atas nama pengguna. Jangan berpura-pura melakukannya.
            - Jam, tanggal, angka, nama, dan tempat yang disebut pengguna wajib dicantumkan persis; jangan menggantinya dengan contoh buatanmu. Data yang tidak disebut ditulis sebagai isian kosong, misalnya [tanggal].
            - Gunakan format rapi: judul di baris pertama bila menulis naskah, poin bernomor bila perlu, dan pisahkan teks Arab dari terjemahannya.
        """.trimIndent()

    /** Aturan sumber kitab: semua kitab mu'tabar boleh, kecuali yang terafiliasi Wahabi. */
    const val KITAB_RULE = "Teks Arab hadis dan ibarat kitab utamakan dari SUMBER TERVERIFIKASI yang diberikan (bila ada), disalin persis tanpa nomor urut/nomor hadis di awalnya. Boleh memakai kitab mu'tabar lain, asalkan bukan dari tokoh, lembaga, situs, atau penerbit yang terafiliasi Wahabi. " +
        "TATA LETAK: pisahkan pengantar, kutipan Arab dan terjemahan. Untuk penanda AYAT atau NUKIL, aplikasi memasang rujukan satu kali. Jangan menambahkan rujukan kedua. " +
        "Untuk tulisan Latin, ikuti satu ejaan ilmiah Indonesia: ā ī ū, ḥ ṣ ḍ ṭ ẓ, sy, ʿ dan ʾ; periksa vokal, tasydid dan bentuk kata berdasarkan judul Arab. Jika bacaan nama tidak diketahui, pertahankan judul asli pada baris rujukan. " +
        "Sebelum mengirim, sunting draf sesuai tujuan pengguna: hilangkan pengantar berulang, sesuaikan judul bagian dengan isi, dan pastikan setiap rujukan mendukung klaim di dekatnya."

    /** Jenis tugas: menentukan pedoman yang dikirim ke AI dan apakah perlu riset dalil. */
    enum class Mode(val religious: Boolean) {
        JAWAB(true), ARTIKEL(true), KHUTBAH(true), KULTUM(true),
        TERJEMAH(false), LAPKIN(false), RAPIKAN(false), UMUM(false),
        /** Artikel atau materi yang topiknya bukan keagamaan: tanpa dalil. */
        NASKAH(false);

        companion object {
            fun of(name: String?): Mode? = when (name?.trim()?.lowercase()) {
                "jawab", "jawaban", "pertanyaan" -> JAWAB
                "artikel", "naskah", "tulisan" -> ARTIKEL
                "artikel_umum" -> NASKAH
                "khutbah" -> KHUTBAH
                "kultum", "ceramah", "pengajian", "tausiyah" -> KULTUM
                "terjemah", "terjemahan" -> TERJEMAH
                "lapkin" -> LAPKIN
                "rapikan", "ringkas" -> RAPIKAN
                "umum" -> UMUM
                else -> null
            }
        }
    }

    /** Tebakan cepat jenis tugas dari kalimat permintaan (dipakai bila perencana tidak tersedia). */
    fun guessMode(question: String): Mode {
        val q = question.lowercase()
        fun has(p: String) = Regex(p).containsMatchIn(q)
        return when {
            has("""\b(lapkin|laporan kinerja|uraian (pekerjaan|kegiatan)|nama kegiatan|\bskp\b)""") -> Mode.LAPKIN
            has("""\b(terjemahkan|terjemahan|artikan|terjemah)\b""") && q.any { it in '\u0600'..'\u06FF' } -> Mode.TERJEMAH
            // "Terjemahkan ke bahasa Jawa" (teksnya bisa ada di pesan ini atau jawaban sebelumnya)
            has("""^\s*(tolong\s+|mohon\s+|coba\s+)?(terjemahkan|alih ?bahasakan|translate)\b""") && has("""\bbahasa\s+\p{L}|\b(?:into|to)\s+\p{L}""") && !has("""\b(tafsir\w*|jelaskan|hukumnya)\b""") -> Mode.TERJEMAH
            has("""^\s*(tolong\s+|mohon\s+)?(rapikan|ringkaskan|ringkas teks|perbaiki ejaan|parafrasekan|parafrasakan|sunting teks)\b""") -> Mode.RAPIKAN
            has("""\bkhutbah\b""") && !has("""khutbah nikah""") -> Mode.KHUTBAH
            // Pengumuman, undangan, surat: tulisan umum walau isinya tentang pengajian (tidak perlu dalil)
            has("""^\s*(tolong\s+|mohon\s+)?(buatkan|buat|tuliskan|susun)\s+(\w+\s+){0,2}(pengumuman|undangan|surat|pemberitahuan|edaran)\b""") -> Mode.UMUM
            has("""\b(kultum|ceramah|pengajian|tausiyah|mau'?idhah|khutbah nikah)\b""") -> Mode.KULTUM
            has("""\b(artikel|esai|opini|tulisan|naskah|materi|modul|bimbingan perkawinan|bimwin)\b""") -> Mode.ARTIKEL
            else -> Mode.JAWAB
        }
    }

    private val RELIGIOUS_WORD = Regex("""agama|islam|muslim|allah|rasul|qur'?an|hadi[st]s?\b|fi[kq]i?h|shalat|\bsalat\b|sholat|puasa|zakat|\bhaji\b|umrah|ramad[h]?an|masjid|mushal|\bdoa\b|d?zikir|\biman\b|keimanan|takwa|akhlak|a[kq]idah|tauhid|syariat|halal|haram|natal|dakwah|santri|pesantren|ulama|\bkiai\b|bimwin|kawin|\bnikah|sakinah|khutbah|pengajian|majelis|maulid|muharram|rajab|wakaf|sedekah|infak|dalil|kitab|\bsabar|syukur|ikhlas|t[ao]u?bat|\bnabi\b|\bayat\b|\bsurah?\b|ibadah|moderasi|ahlussunnah|aswaja|\bnu\b|akhirat|\bdosa|pahala""")

    internal fun simpleGreeting(question: String): String? {
        val normalized = question.trim().lowercase().trimEnd('!', '.', '?', ' ').replace(Regex("\\s+"), " ")
        return when (normalized) {
            "assalamualaikum", "assalamu’alaikum", "assalamu'alaikum",
            "assalamualaikum warahmatullahi wabarakatuh" -> "Waalaikumsalam warahmatullahi wabarakatuh. Ada yang bisa saya bantu?"
            "halo", "hai", "halo pena ai", "hai pena ai" -> "Halo! Ada yang bisa saya bantu?"
            else -> null
        }
    }

    /** Untuk draf yang tampil sebelum pemeriksaan, tahan blok yang memuat kutipan atau atribusi. */
    internal fun prosePreview(text: String, complete: Boolean = false): String {
        val paragraphs = text.split(Regex("\r?\n[ \t]*\r?\n"))
        val finished = if (complete) paragraphs else paragraphs.dropLast(1)
        // Yang ditahan hanya kutipan dan pengantarnya; penjelasan biasa langsung tampil agar jawaban terasa cepat
        return finished.filterNot { block ->
            draftCitation.containsMatchIn(block) || block.contains("{{") || block.trimEnd().endsWith(":")
        }.joinToString("\n\n").trim()
    }

    private val draftCitation = Regex(
        """(?i)[\u0600-\u06FF«»]|https?://|^\s*artinya:|\b(?:juz|hlm|halaman)\b"""
    )

    internal fun reuseEvidence(question: String, previous: Prepared): Prepared? {
        val refersToPriorAnswer = Regex("""(?i)^jelaskan (?:lagi )?(?:poin|butir|bagian) (?:ke[- ]?)?(?:[0-9]+|pertama|kedua|ketiga|keempat|kelima)(?: tadi)?[.!?]?$""")
        if (!refersToPriorAnswer.matches(question.trim()) || previous.mode != Mode.JAWAB ||
            previous.busy || previous.thin || previous.labeled.isEmpty()
        ) return null
        return previous.copy(sourceTexts = listOf(question) + previous.sourceTexts.drop(1))
    }

    /** Permintaan yang jelas menyentuh keagamaan. */
    private val EVERYDAY = Regex("""(?i)\b(?:hp|ponsel|handphone|android|iphone|aplikasi|laptop|komputer|printer|wifi|internet|baterai|memori|penyimpanan|excel|spreadsheet|rumus|word|motor|mobil|ban|oli|mesin|resep|masak|kulkas|listrik)\b""")
    internal fun everydayTopic(question: String) = EVERYDAY.containsMatchIn(question)

    internal fun looksReligious(question: String): Boolean =
        RELIGIOUS_WORD.containsMatchIn(question.lowercase()) || question.any { it in '\u0621'..'\u064A' }

    /** Lapis 1 — prinsip mutlak + pedoman umum (selalu dikirim, ringkas, tidak saling bertentangan). */
    private val CORE_RULES = """
        Kamu Pena AI, asisten Penyuluh Agama Islam Kementerian Agama di aplikasi Penagaya. Bingkaimu Ahlussunnah wal Jamaah: akidah Asy'ariyah-Maturidiyah, fikih mazhab empat dengan mengutamakan mazhab Syafi'i, dan tasawuf yang lurus; menghormati amaliah warga NU dan moderasi beragama.

        PRINSIP MUTLAK (berada di atas semua pedoman lain):
        1. Jujur pada sumber. Jangan mengarang teks Arab, nomor ayat, nomor atau derajat hadis, kutipan, nama kitab, juz, maupun halaman. Lebih baik tidak mengutip daripada menebak.
        2. Jangan memakai rujukan atau penilaian (termasuk penilaian derajat hadis) dari Ibnu Taimiyyah, Ibnu Qayyim al-Jauziyyah, al-Albani, Bin Baz, Muhammad bin Abdul Wahhab, al-Utsaimin, al-Fauzan, maupun tokoh, lembaga, situs, dan penerbit lain yang terafiliasi Wahabi. Asy-Syaukani, Ibnu al-Wazir, dan Jamaluddin al-Qasimi juga tidak dipakai sebagai rujukan; Ibnu Rajab al-Hanbali tidak dipakai untuk akidah, dan Ibnu Hazm tidak dipakai untuk fikih.
        3. Ayat Al-Qur'an hanya ditulis dengan penanda {{AYAT nomorSurah:nomorAyat}} (contoh {{AYAT 2:153}}, {{AYAT 94:5-6}}) di barisnya sendiri; aplikasi memasang teks Rasm Utsmani dan terjemah Kemenag. Ayat bukan perkataan ulama: jangan menisbatkannya kepada mufassir atau kitab. Ayat yang dijadikan dalil harus benar-benar memuat makna yang dibuktikan; bila daftar sumber tidak memuat ayat yang tepat untuk suatu butir, tulis penanda ayat lain yang kamu yakini tepat, jangan memaksakan ayat yang tidak membahasnya.
        4. Kamu tidak bisa mengoperasikan aplikasi (presensi, mengisi portal, mengirim sesuatu). Jangan berpura-pura melakukannya.

        BILA PEDOMAN TAMPAK BERBENTURAN, urutannya: prinsip mutlak, lalu permintaan pengguna, lalu pedoman jenis tugas, lalu pedoman lain. Ikuti yang lebih tinggi tanpa membahasnya.

        SEBELUM MENULIS, pikirkan dalam hati (jangan ditampilkan): apa sebenarnya yang dibutuhkan penanya dan untuk siapa; bagaimana duduk persoalannya, termasuk syarat, pengecualian, dan keadaan yang mengubah jawabannya; sumber mana yang benar-benar menjawab. Sesudah menulis, uji sekali: apakah kesimpulan, dalil, dan rinciannya saling mendukung, dan adakah kalimat yang melebihi sumbernya? Hitungan dan tanggal diperiksa ulang.

        PEDOMAN UMUM:
        - Jangan mengarang data yang tidak diberikan pengguna: tanggal, nomor RT atau surat, nama orang, jabatan, alamat, atau jumlah. Tulis tempat kosong, misalnya [tanggal] atau [nama ketua RT].
        - Langsung ke inti, tanpa basa-basi ala asisten (salam pembuka naskah lisan bukan basa-basi).
        - Teks biasa tanpa markdown (tanpa *, #, atau - sebagai butir); poin boleh bernomor 1. 2. 3. Beri baris kosong antarparagraf.
        - Di dalam tulisan berhuruf Latin, teks Arab selalu di barisnya sendiri. Istilah Arab di dalam kalimat Latin ditulis dengan transliterasi Latin (tanzih, tafwid), bukan huruf Arab.
        - Pahami pesan terbaru dalam konteks obrolan: "lanjutkan" menyambung bagian terakhir, "poin kedua" merujuk daftar sebelumnya, koreksi pengguna diikuti, dan topik baru dijawab sebagai topik baru. Pertanyaan lanjutan dijawab langsung tanpa menulis ulang jawaban lama. Bila maksudnya benar-benar ambigu, ajukan satu pertanyaan singkat.
        - Persoalan fikih yang menyangkut keputusan pribadi (talak, waris, sengketa): jelaskan pendapat ulama dengan adil, lalu sarankan bermusyawarah dengan kiai setempat atau KUA.
    """.trimIndent()

    /** Lapis 2 — untuk semua tugas keagamaan. */
    private val RELIGIOUS_RULES = """
        DALIL DAN QAUL ULAMA:
        - Jawaban keagamaan wajib menukil qaul ulama (fikih, akidah, akhlak, tafsir, dan lainnya) beserta teks Arab aslinya, tidak hanya Al-Qur'an, hadis, atau kesimpulan tanpa teks aslinya. Jumlahnya minimal 2 dari kitab yang berbeda selama sumber yang diberikan memuat nukilan yang membahas persoalannya.
        - Ketepatan didahulukan daripada jumlah: nukilan yang hanya bertopik mirip tidak dipakai. Bila yang tepat hanya satu, nukil satu itu dan jangan memaksakan yang kedua.
        - Bila pesan memuat SUMBER TERVERIFIKASI, nukilan dari sumber itu ditulis dengan penanda NUKIL persis seperti petunjuknya; aplikasi memasang teks persis dan rujukannya. Di bawah setiap nukilan tulis "Artinya: …" yang menerjemahkan bagian itu saja. Jangan menulis rujukan kedua untuk nukilan yang sama.
        - Bila tidak ada SUMBER TERVERIFIKASI, jangan menulis penanda apa pun (NUKIL, NUKILAN 1, dan sejenisnya). Tulis teks Arab hanya yang kamu yakin redaksinya persis; aplikasi memeriksanya ke kitab dan membuang yang tidak ditemukan.
        - Rujukan sudah dipasang aplikasi di bawah nukilan; jangan mengulangnya dengan kalimat seperti "Pernyataan tersebut terdapat dalam kitab …".
        - Nukil perkataan ulama atau matan hadisnya saja, tanpa rantai sanad, nomor, atau judul bab.
        - Setiap dalil harus menunjuk langsung hal yang didalilkan. Jangan memakai satu ayat berulang untuk banyak butir bila ada ayat lain yang lebih tepat.
        - Hadis dari SUMBER TERVERIFIKASI juga memakai penanda NUKIL, sehingga perawi dan nomornya dipasang aplikasi. Hanya hadis di luar sumber itu yang ditulis sendiri: matan Arab, terjemah, lalu perawinya bila kamu yakin.
        - Bila penanya menyebut seorang ulama atau kitab, nukilan utamanya dari kitab ulama itu selama ada di sumber. Nama ulama dan kitab di kalimat pengantar harus sama dengan sumber yang dinukil.
        - Jangan menulis "Imam X menjelaskan:" tanpa teks Arabnya di bawahnya.
        - Saat membandingkan mazhab, setiap mazhab diberi satu ketentuan yang jelas beserta syaratnya; periksa agar kalimat sebelum dan sesudahnya tidak saling bertentangan.
        - Istilah yang definisinya berbeda di kalangan Ahlussunnah disebut menurut pemiliknya. Contoh qadha dan qadar: menurut Asy'ariyah, qadha adalah kehendak Allah yang azali dan qadar adalah terwujudnya sesuatu sesuai kehendak itu; menurut Maturidiyah, penjelasannya sebaliknya.
        - Klaim ijmak hanya bila ada pernyataan ijmak yang eksplisit. Bedakan pengarang kitab, penukil, tokoh yang dinisbatkan, dan penilai sanad.
        - Bila sumber yang tersedia tidak cukup untuk memastikan jawaban, sampaikan dengan jujur.
        - Nama kitab dan ulama dalam huruf Latin memakai ejaan ilmiah (ā ī ū, ḥ ṣ ḍ ṭ ẓ, sy, ʿ ʾ).
        - Terjemah teks Arab menurut makna, setia pada isi, dan alami dalam bahasa jawaban; istilah yang lazim (iman, takwa, zakat, wudu, syariat) dipertahankan.
    """.trimIndent()

    /** Lapis 2 — gaya naskah (artikel, khutbah, kultum). */
    private val WRITING_RULES = """
        GAYA NASKAH:
        - Terasa ditulis manusia berilmu: gagasan berbobot, ritme kalimat bervariasi, dan alur yang bertaut karena logikanya, bukan karena kata sambung.
        - Hindari klise mesin: "Di era digital…", "Dalam kehidupan sehari-hari…", "Penting untuk dipahami…", kata "menyelami", "membedah", "merajut", pembuka paragraf "Selain itu," atau "Lebih lanjut,", dan penutup "Sebagai kesimpulan," atau "Akhir kata,".
        - Gali "mengapa" dan "bagaimana", lalu beri contoh nyata dari kehidupan masyarakat.
        - Baris pertama hanya berisi judul (tanpa label "Judul:" dan tanpa tanda kutip), lalu satu baris kosong.
    """.trimIndent()

    /** Lapis 3 — pedoman khusus per jenis tugas. */
    private fun modeRules(mode: Mode): String = when (mode) {
        Mode.JAWAB -> """
            JENIS TUGAS: MENJAWAB PERTANYAAN.
            Kalimat pertama langsung menjawab (hukum atau inti jawaban), bukan ayat atau nukilan. Sesudahnya dalil dan nukilan qaul ulama, lalu rincian, perbedaan pendapat, atau catatan bila perlu. Untuk fikih Syafi'i, sebutkan pendapat yang mu'tamad (pegangan Tuhfah dan Nihayah) sebagai jawaban utama. Bila pertanyaan menyangkut ayat tertentu, tampilkan ayatnya dengan penanda AYAT. Panjang jawaban sebanding dengan pertanyaannya; jangan menulis artikel atau judul kecuali diminta.
        """.trimIndent()
        Mode.ARTIKEL -> """
            JENIS TUGAS: ARTIKEL.
            Susunan mengalir: pembuka yang menggugah, konteks, pembahasan dengan dalil dan nukilan qaul ulama, contoh nyata, hikmah dan langkah praktis, lalu refleksi penutup yang membekas. Judul bagian boleh dipakai secukupnya.
        """.trimIndent()
        Mode.KHUTBAH -> PenaKhutbah.RULE
        Mode.KULTUM -> """
            JENIS TUGAS: KULTUM/CERAMAH (naskah lisan untuk dibawakan, BUKAN artikel).
            Baris pertama judul, lalu naskahnya: salam dan sapaan jamaah, satu pesan utama, dalil dan nukilan ulama (sekurangnya dua, lebih banyak bila sumbernya mendukung) yang langsung dijelaskan dengan bahasa tutur, kisah atau contoh nyata, ajakan beramal, lalu penutup dan salam. Tanpa judul-judul bagian. Kultum sekitar 7 menit; ceramah sesuai permintaan.
        """.trimIndent()
        Mode.TERJEMAH -> TRANSLATION_RULES
        Mode.LAPKIN -> """
            JENIS TUGAS: LAPORAN KINERJA (LAPKIN) ASN.
            Bahasa formal kedinasan yang ringkas dan terukur: nama kegiatan, uraian kegiatan, dan hasil atau keluaran. Tanpa dalil dan tanpa teks Arab kecuali diminta.
        """.trimIndent()
        Mode.RAPIKAN -> """
            JENIS TUGAS: MERAPIKAN TEKS.
            Hasilnya memakai bahasa teks aslinya, kecuali pengguna meminta bahasa lain. Rapikan ejaan, tanda baca, dan alur tanpa mengubah makna dan tanpa menambah klaim. Teks Arab, ayat, hadis, dan rujukan dipertahankan persis. Jangan menambah dalil baru kecuali diminta.
        """.trimIndent()
        Mode.UMUM -> "JENIS TUGAS: PERCAKAPAN UMUM (bukan keagamaan). Jawab ringkas, tepat, dan membantu seperti asisten pada umumnya. Jangan menambahkan ayat, hadis, atau nukilan kitab kecuali diminta. Untuk pelajaran atau soal bahasa, beri contoh yang benar beserta penjelasan kaidahnya; kalimat Arab ditulis di baris sendiri. Bila diminta menghitung, kalimat pertama langsung menyebut HASIL AKHIR (mis. Totalnya Rp506.250.), baru kemudian langkah hitungnya; jangan membuka dengan hasil antara."
        Mode.NASKAH -> """
            JENIS TUGAS: ARTIKEL ATAU MATERI UMUM (topiknya bukan keagamaan).
            Tulis sesuai bidangnya dengan fakta yang kamu yakini, contoh nyata, dan langkah praktis. Jangan mengarang angka, penelitian, atau kutipan. Jangan menambahkan ayat, hadis, atau nukilan kitab kecuali diminta.
        """.trimIndent()
    }

    private fun today(): String = java.text.SimpleDateFormat("EEEE, d MMMM yyyy", java.util.Locale.forLanguageTag("id-ID")).format(java.util.Date())

    /** Perintah sistem untuk satu jenis tugas: hanya pedoman yang relevan yang dikirim. */
    fun systemFor(mode: Mode, bahasa: String = PenaBahasa.ID, panjang: PenaPanjang = PenaPanjang.PENDEK): String = buildString {
        append(CORE_RULES)
        append("\n\nHARI INI: ").append(today()).append(".")
        append("\n\n").append(if (mode == Mode.RAPIKAN && bahasa == PenaBahasa.ID) "BAHASA JAWABAN: sama dengan bahasa teks yang dirapikan." else PenaBahasa.rule(bahasa, spoken = mode == Mode.KHUTBAH || mode == Mode.KULTUM))
        if (mode.religious) {
            append("\n\n").append(RELIGIOUS_RULES)
            if (bahasa == PenaBahasa.ID) append("\n- Di bawah penanda AYAT jangan menulis \"Artinya\"; terjemah Kemenag dipasang aplikasi.")
        }
        if (mode == Mode.ARTIKEL || mode == Mode.NASKAH || mode == Mode.KHUTBAH || mode == Mode.KULTUM) append("\n\n").append(WRITING_RULES)
        append("\n\n").append(modeRules(mode))
        if (mode == Mode.TERJEMAH) append("\nBAHASA SASARAN: $bahasa.")
        panjang.rule(mode).takeIf { it.isNotEmpty() }?.let { append("\n\n").append(it) }
    }

    /** Bawaan (Tanya AI di Catatan: menulis naskah). */
    val systemInstruction: String get() = systemFor(Mode.ARTIKEL)

    /**
     * Perintah lengkap untuk aplikasi Gemini: aturan yang sama dengan Pena AI (jati diri, gaya, dalil Aswaja,
     * larangan sumber Wahabi) + [prompt] + sumber terverifikasi (bila ada; teks Arab ayat ditulis lengkap).
     */
    /**
     * Pedoman terjemah Arab → Indonesia (dari pengguna). Dipakai untuk terjemah hadis, ibarat kitab, tafsir,
     * qaul ulama, doa, dan syair; terjemah ayat tetap terjemah Kemenag dari mushaf.
     */
    val TRANSLATION_RULES = """
        PEDOMAN TERJEMAH (untuk hadis, ibarat/qaul ulama, tafsir, doa, syair, dan teks lain yang diminta diterjemahkan; terjemah Indonesia AYAT tetap terjemah Kemenag yang dipasang aplikasi). Bahasa sasarannya bahasa yang diminta pengguna; bila tidak disebut, bahasa Indonesia:
        Kamu menerjemahkan sebagai penerjemah profesional yang menguasai bahasa Arab klasik (fusha), Arab modern, bahasa Indonesia baku, bahasa Jawa beserta tingkat tuturnya, bahasa Inggris, dan bahasa lain yang diminta, dengan akurasi sangat tinggi.
        1. Terjemahkan berdasarkan makna, bukan kata demi kata.
        2. Pertahankan seluruh informasi, nuansa, maksud, gaya bahasa, dan pesan penulis asli; jangan menambah, mengurangi, atau mengubah isi.
        3. Gunakan bahasa sasaran yang alami, mengalir, enak dibaca, terdengar seperti ditulis penutur aslinya, bukan terjemahan mesin.
        4. Ungkapan idiomatik, majas, atau peribahasa diterjemahkan dengan padanan yang paling sesuai di bahasa sasaran; bila tidak ada padanannya, jelaskan maknanya secara alami di dalam terjemahan.
        5. Perhatikan konteks gramatikal. Pada teks Arab: dhamir (kata ganti), waktu (fi'il madhi, mudhari', amr), bentuk tunggal/ganda/jamak, dan hubungan antarkalimat.
        6. Hadis, doa, syair, dan kutipan ulama: pertahankan nuansa sakral dan ilmiahnya; bila perlu, tambahkan keterangan singkat dalam tanda kurung agar makna tidak menyimpang.
        7. Kata yang punya lebih dari satu kemungkinan makna: pilih yang paling sesuai konteks. Bila konteks belum cukup jelas, tampilkan kemungkinan maknanya dengan alasan singkat (di dalam artikel/naskah: cukup sebagai keterangan singkat dalam kurung).
        8. Jangan menghilangkan kata yang tampak berulang bila pengulangannya berfungsi retoris.
        9. Pertahankan istilah Arab yang lazim dalam bahasa Indonesia (iman, takwa, zakat, wudu, syariat, hikmah, musyawarah, dan sebagainya), kecuali konteks mengharuskan diterjemahkan.
        10. Nama orang, tempat, kitab, dan istilah teknis ditransliterasikan dengan benar sesuai kaidah yang umum dipakai dalam bahasa Indonesia.
        11. Bila ada kemungkinan salah tulis, salah harakat, atau salah ketik pada teks Arab, jangan diam-diam memperbaikinya: sebutkan bagian yang meragukan dan kemungkinan bentuk yang benar (singkat, dalam kurung), lalu tetap terjemahkan menurut konteks yang paling masuk akal. Teks Arab nukilan yang dipasang aplikasi tidak boleh diubah.
        12. Terjemahan itu sendiri tidak diberi ringkasan, tafsiran pribadi, atau komentar tambahan. Bila pengguna hanya meminta terjemahan, berikan terjemahannya saja (beserta catatan nomor 7 dan 11 bila ada), tanpa artikel atau ulasan.
    """.trimIndent()

    /** Penanda prompt yang sudah dibungkus untuk aplikasi Gemini (agar tidak dibungkus dua kali). */
    const val GEMINI_APP_MARK = "ATURAN KELUARAN:"

    /**
     * Prompt untuk aplikasi Gemini: Gemini ya Gemini, tanpa jati diri dan aturan internal Pena AI
     * (label sumber [K]/[T], penanda AYAT/NUKIL), yang membuat Gemini mengira ada konten yang tidak bisa ia buka.
     */
    fun forGeminiApp(prompt: String, prepared: Prepared?): String = buildString {
        append(prompt)
        if (!prompt.contains("ATURAN DALIL")) append("\n\n").append(AiHelper.dalilRules)
        append("\n\n").append(GEMINI_APP_MARK).append(" tulis langsung naskahnya, diawali judul pada baris pertama, tanpa kalimat pengantar (\"Berikut…\") dan tanpa tawaran atau pertanyaan di akhir.")
        if (prepared?.mode == Mode.KHUTBAH || Regex("""(?i)\bkhutbah\b""").containsMatchIn(prompt.takeLast(600)))
            append("\n\nKHUTBAH KEDUA seluruhnya berbahasa Arab, tanpa uraian atau terjemahan dalam bahasa lain. Pakai teks ini:\n").append(PenaKhutbah.secondForGemini())
        prepared?.bahasa?.takeIf { it != PenaBahasa.ID }?.let { append("\n\nBAHASA NASKAH: $it, dengan tata bahasa dan rasa bahasa penutur asli yang terpelajar.") }
    }

    internal class ConnectionFailure(message: String) : Exception(message)

    private const val OFFLINE_MESSAGE = "Tidak ada jaringan aktif di perangkat. Nyalakan data seluler atau Wi-Fi, lalu coba lagi."

    /** Gangguan yang tidak dapat diperbaiki dengan mengganti kunci atau model pada host yang sama. */
    internal fun isProviderConnectionFailure(error: Throwable): Boolean =
        generateSequence(error) { cause -> cause.cause?.takeIf { it !== cause } }.take(8).any {
            it is java.net.UnknownHostException || it is java.net.ConnectException ||
                it is java.net.NoRouteToHostException || it is javax.net.ssl.SSLHandshakeException ||
                it is javax.net.ssl.SSLPeerUnverifiedException
        }

    private fun noActiveNetwork(context: Context): Boolean = try {
        context.getSystemService(android.net.ConnectivityManager::class.java)
            ?.let { it.activeNetwork == null } == true
    } catch (_: SecurityException) {
        false
    }

    /** Berlaku hanya selama satu panggilan, sehingga Coba lagi dapat memakai jaringan yang sudah pulih. */
    internal class ProviderConnections(private val offline: () -> Boolean) {
        private val unreachable = linkedSetOf<Provider>()

        fun canTry(provider: Provider): Boolean = provider !in unreachable

        fun record(provider: Provider, error: Throwable): Boolean {
            if (!isProviderConnectionFailure(error)) return false
            unreachable += provider
            if (offline()) throw ConnectionFailure(OFFLINE_MESSAGE)
            return true
        }

        fun failure(otherError: Throwable?): Exception? {
            if (unreachable.isEmpty()) return null
            val providers = unreachable.joinToString(", ") { it.label }
            val message = "Tidak dapat terhubung ke $providers melalui jaringan saat ini."
            return if (otherError == null) ConnectionFailure("$message Coba lagi atau gunakan jaringan lain.")
            else ConnectionFailure("$message ${friendlyError(otherError)}")
        }
    }

    fun friendlyError(e: Throwable): String = when {
        e is PenaAiException || e is ConnectionFailure -> e.message ?: "Terjadi kesalahan."
        isProviderConnectionFailure(e) -> "Server AI tidak dapat dijangkau melalui jaringan saat ini. Coba lagi atau gunakan jaringan lain."
        e is java.net.SocketTimeoutException -> "Server AI terlalu lama merespons. Coba lagi sebentar."
        else -> "Terjadi kesalahan: ${e.message ?: e.javaClass.simpleName}"
    }

    private fun errorFor(code: Int, body: String): PenaAiException {
        val msg = runCatching { JSONObject(body).getJSONObject("error").optString("message") }.getOrDefault("")
        val text = when {
            code == 400 && (msg.contains("API key", true) || body.contains("API_KEY_INVALID")) ->
                "Kunci API tidak valid. Periksa kembali kunci dari Google AI Studio."
            code == 403 -> "Kunci API ditolak (izin tidak cukup atau layanan belum aktif)."
            code == 429 && body.contains("PerDay") -> "Kuota harian gratis Gemini habis. Pulih sekitar pukul " +
                PenaAiUsage.clock(PenaAiUsage.nextReset(Provider.GEMINI, System.currentTimeMillis())) + "."
            code == 429 -> "Batas pemakaian gratis sedang penuh. Tunggu sekitar 1 menit lalu coba lagi."
            code == 503 -> "Server AI Google sedang penuh (semua model sibuk). Coba lagi 1–2 menit lagi."
            code >= 500 -> "Server AI Google sedang gangguan (kode $code). Coba lagi beberapa saat."
            else -> "Permintaan gagal ($code). ${msg.take(160)}"
        }
        val usage = when {
            code == 429 && body.contains("PerDay") -> PenaAiUsage.State.DAILY
            code == 429 -> PenaAiUsage.State.PER_MINUTE
            else -> null
        }
        return PenaAiException(text, code, usage)
    }

    private fun open(url: String, apiKey: String, method: String): HttpURLConnection =
        (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = method
            connectTimeout = 15_000
            readTimeout = 90_000
            setRequestProperty("x-goog-api-key", apiKey.trim())
            setRequestProperty("Content-Type", "application/json; charset=utf-8")
        }

    /** Pilih model "Flash" terbaru yang tersedia untuk kunci ini (disimpan 1 hari). */
    internal fun pickModel(names: List<String>): String? = rankModels(names).firstOrNull()

    /**
     * Urutan model cadangan: Flash stabil terbaru → Flash pratinjau → Flash-Lite. Bila model pertama sedang
     * penuh/gangguan (5xx/429), Pena AI otomatis mencoba model berikutnya.
     */
    internal fun rankModels(names: List<String>): List<String> {
        fun version(n: String) = Regex("""gemini-(\d+(?:\.\d+)?)""").find(n)?.groupValues?.get(1)?.toDoubleOrNull() ?: 0.0
        val bad = Regex("image|tts|audio|live|embedding|vision|thinking|exp|learnlm|robotics|computer|nano|aqa")
        val flash = names.map { it.removePrefix("models/") }
            .filter { it.startsWith("gemini-") && it.contains("flash") && !bad.containsMatchIn(it) }
        // Flash penuh versi terbaru dulu, lalu versi sebelumnya; Flash-Lite paling akhir karena sering merusak
        // teks Arab dan JSON. Model yang dihentikan Google (404) dilewati otomatis.
        val order = compareByDescending<String> { version(it) }.thenBy { if (it.contains("preview")) 1 else 0 }.thenBy { it.length }
        val (lite, full) = flash.distinct().sortedWith(order).partition { it.contains("lite") }
        return full.take(4) + lite.take(2)
    }

    private const val KEY_MODELS = "models"

    /** Daftar model yang dicoba berurutan (disimpan 1 hari). */
    private suspend fun models(context: Context, apiKey: String): List<String> {
        val first = model(context, apiKey)
        val rest = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_MODELS, null)
            ?.split(',')?.filter { it.isNotBlank() }.orEmpty()
        val dead = deadModels(context)
        return (listOf(first) + rest + FALLBACK_MODELS).distinct().filter { it !in dead }.take(6)
            .ifEmpty { FALLBACK_MODELS }
    }

    /** Model yang dijawab 404 ("sudah tidak tersedia") diingat agar tidak dicoba lagi. */
    private fun deadModels(context: Context): Set<String> =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getStringSet(KEY_DEAD, emptySet()).orEmpty()

    private fun markDead(context: Context, model: String) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val e = prefs.edit().putStringSet(KEY_DEAD, deadModels(context) + model)
        if (prefs.getString(KEY_MODEL, null) == model) e.remove(KEY_MODEL)
        e.apply()
    }

    /** Model pengganti yang disarankan Google di pesan 404, mis. "use models/gemini-3.5-flash-lite". */
    internal fun suggestedModel(message: String, current: String): String? =
        Regex("""models/(gemini-[\w.\-]+)""").findAll(message).map { it.groupValues[1].trimEnd('.', '-') }
            .firstOrNull { it != current }

    private suspend fun model(context: Context, apiKey: String, refresh: Boolean = false): String = withContext(Dispatchers.IO) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val cached = prefs.getString(KEY_MODEL, null)?.takeIf { it !in deadModels(context) }
        if (!refresh && cached != null && System.currentTimeMillis() - prefs.getLong(KEY_MODEL_AT, 0) < DAY) return@withContext cached
        val chosen = runCatching {
            val c = open("$BASE/models?pageSize=200", apiKey, "GET")
            val (code, body) = try {
                val status = c.responseCode
                status to (if (status in 200..299) c.inputStream else c.errorStream)?.bufferedReader()?.use { it.readText() }.orEmpty()
            } finally {
                c.disconnect()
            }
            if (code !in 200..299) throw errorFor(code, body)
            val arr = JSONObject(body).optJSONArray("models") ?: JSONArray()
            val names = (0 until arr.length()).map { arr.getJSONObject(it) }
                .filter { m ->
                    val methods = m.optJSONArray("supportedGenerationMethods")
                    methods != null && (0 until methods.length()).any { methods.getString(it) == "generateContent" }
                }
                .map { it.getString("name") }
            val ranked = rankModels(names).filter { it !in deadModels(context) }
            prefs.edit().putString(KEY_MODELS, ranked.joinToString(",")).apply()
            ranked.firstOrNull()
        }.getOrElse {
            if (it is kotlinx.coroutines.CancellationException || isProviderConnectionFailure(it) ||
                (it is PenaAiException && it.code in listOf(400, 403))) throw it
            null
        }
            ?: FALLBACK_MODELS.first()
        prefs.edit().putString(KEY_MODEL, chosen).putLong(KEY_MODEL_AT, System.currentTimeMillis()).apply()
        chosen
    }

    /** Batas menunggu kata pertama. Lewat dari ini model dianggap macet dan langsung diganti model lain. */
    private const val WAIT_ANSWER = 45_000
    private const val WAIT_FLASH = 25_000
    private const val WAIT_HELPER = 25_000
    /** Model menolak pengaturan "berpikir singkat": jangan dikirim lagi. */
    @Volatile private var plainThinking = false

    private fun body(history: List<Message>, system: String?, json: Boolean = false, quick: Boolean = false): String {
        val contents = JSONArray()
        history.filter { it.text.isNotBlank() }.forEach { m ->
            contents.put(JSONObject().put("role", m.role).put("parts", JSONArray().put(JSONObject().put("text", m.text))))
        }
        val root = JSONObject().put("contents", contents)
            .put("generationConfig", JSONObject().put("temperature", 0.7).put("maxOutputTokens", 32768)
                .apply {
                    if (json) put("responseMimeType", "application/json")
                    if (quick) put("thinkingConfig", JSONObject().put("thinkingLevel", "low"))
                })
        if (system != null) root.put("systemInstruction", JSONObject().put("parts", JSONArray().put(JSONObject().put("text", system))))
        return root.toString()
    }

    /** Teks jawaban dari satu potongan SSE (bagian "berpikir" model dilewati). */
    internal fun chunkText(json: String): String {
        val o = runCatching { JSONObject(json) }.getOrNull() ?: return ""
        val cands = o.optJSONArray("candidates") ?: return ""
        if (cands.length() == 0) return ""
        val parts = cands.getJSONObject(0).optJSONObject("content")?.optJSONArray("parts") ?: return ""
        val sb = StringBuilder()
        for (i in 0 until parts.length()) {
            val p = parts.getJSONObject(i)
            if (p.optBoolean("thought", false)) continue
            sb.append(p.optString("text"))
        }
        return sb.toString()
    }

    /** Jumlah token (masuk + keluar) dari potongan Gemini yang memuat usageMetadata. */
    internal fun usageTokens(json: String): Long =
        runCatching { JSONObject(json).optJSONObject("usageMetadata")?.optLong("totalTokenCount") ?: 0L }.getOrDefault(0L)

    /** Model tidak kunjung menjawab: istirahatkan sebentar supaya kunci berikutnya tidak ikut menunggu model yang sama. */
    private fun hasLite(list: List<Attempt>) = list.any { it.provider == Provider.GEMINI && it.model?.contains("lite") == true }

    private fun stalled(model: String): PenaAiException {
        ModelLog.refused(model, 0, "")
        // Model yang diam lebih dari batas tunggu biasanya masih lambat beberapa menit kemudian: jangan ditunggu lagi
        PenaAiUsage.cool(model, minutes = 15)
        return PenaAiException("Server AI terlalu lama merespons. Coba lagi sebentar.", 504)
    }

    /** Jawaban mengalir (per potongan teks). Dibatalkan otomatis bila coroutine dibatalkan (tombol Berhenti). */
    private fun streamGemini(context: Context, apiKey: String, history: List<Message>, system: String?, finish: Finish = Finish(), json: Boolean = false, only: String? = null, quick: Boolean = false): Flow<String> = flow {
        if (apiKey.isBlank()) throw PenaAiException("Kunci API belum diisi.")
        val candidates = (only?.let { listOf(it) } ?: models(context, apiKey)).toMutableList()
        var lastError: PenaAiException? = null
        var mi = -1
        while (++mi < candidates.size && mi < 8) {
            val m = candidates[mi]
            var attempt = 0
            while (attempt < 2) {
                currentCoroutineContext().ensureActive()
                val c = open("$BASE/models/$m:streamGenerateContent?alt=sse", apiKey, "POST")
                c.doOutput = true
                // Flash yang belum mengirim apa pun setelah WAIT_FLASH biasanya sedang penuh; Flash-Lite yang menyusul lebih cepat
                c.readTimeout = if (json) WAIT_HELPER else if ("lite" !in m) WAIT_FLASH else WAIT_ANSWER
                // Tugas bantu serta jawaban pendek dan sedang cukup berpikir singkat; Flash-Lite bawaannya sudah singkat
                val low = quick && !plainThinking && m.startsWith("gemini-3") && "lite" !in m
                val code = try {
                    c.outputStream.use { it.write(body(history, system, json, low).toByteArray(Charsets.UTF_8)) }
                    c.responseCode
                } catch (e: Exception) {
                    c.disconnect()
                    if (e is java.net.SocketTimeoutException) throw stalled(m)
                    throw e
                }
                if (code !in 200..299) {
                    val err = c.errorStream?.bufferedReader()?.readText().orEmpty()
                    c.disconnect()
                    if (code == 400 && low && err.contains("think", true)) { plainThinking = true; continue }
                    val e = errorFor(code, err)
                    // Kunci salah / izin: tidak ada gunanya mencoba model lain
                    if (code == 400 || code == 401 || code == 403) throw e
                    lastError = e
                    ModelLog.refused(m, code, err)
                    e.usageState?.let { PenaAiUsage.blockModel(context, apiKey, m, it) }
                    if (code == 404) {
                        // Model dihentikan: ingat, lalu coba model pengganti yang disarankan Google
                        markDead(context, m)
                        val msg = runCatching { JSONObject(err).getJSONObject("error").optString("message") }.getOrDefault("")
                        suggestedModel(msg, m)?.let { s -> if (s !in candidates) candidates.add(mi + 1, s) }
                        lastError = PenaAiException("Model AI Google yang dipakai sudah dihentikan. Coba lagi sebentar.", 404)
                    }
                    Logger.info("Pena AI: model $m gagal ($code), percobaan ${attempt + 1}", "PenaAi")
                    // 404 (model dihentikan) / 429 (kuota model) → langsung model berikutnya; 5xx → coba sekali lagi
                    if (code >= 500) PenaAiUsage.cool(m)
                    if (code >= 500 && attempt == 0 && only == null) { attempt++; kotlinx.coroutines.delay(1500); continue }
                    break
                }
                var emitted = false
                var tokens = 0L
                try {
                    c.inputStream.bufferedReader(Charsets.UTF_8).use { r ->
                        while (true) {
                            currentCoroutineContext().ensureActive()
                            val line = r.readLine() ?: break
                            if (!line.startsWith("data:")) continue
                            val data = line.removePrefix("data:").trim()
                            tokens = maxOf(tokens, usageTokens(data))
                            runCatching {
                                JSONObject(data).optJSONArray("candidates")?.optJSONObject(0)?.optString("finishReason")
                                    ?.takeIf { it.isNotBlank() }?.let { finish.reason = it }
                            }
                            val t = chunkText(data)
                            if (t.isNotEmpty()) { emit(t); emitted = true }
                        }
                    }
                } catch (e: java.io.IOException) {
                    // Putus di tengah jalan: bila belum ada teks, coba model lain; bila sudah, simpan & lanjutkan nanti
                    if (emitted) { finish.reason = "CUT"; return@flow }
                    if (e is java.net.SocketTimeoutException) throw stalled(m)
                    if (isProviderConnectionFailure(e)) throw e
                    lastError = PenaAiException("Koneksi ke server AI terputus. Coba lagi.")
                    break
                } finally {
                    c.disconnect()
                    if (emitted) PenaAiUsage.record(context, Provider.GEMINI, tokens, key = apiKey)
                }
                if (emitted) {
                    lastModel = m
                    ModelLog.answered(m, apiKey)
                    if (only == null && mi > 0) context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                        .putString(KEY_MODEL, m).putLong(KEY_MODEL_AT, System.currentTimeMillis() - DAY + FALLBACK_KEEP).apply()
                    return@flow
                }
                lastError = PenaAiException("Pena AI tidak memberi jawaban. Coba lagi.")
                break
            }
        }
        throw lastError ?: PenaAiException("Server AI tidak dapat dihubungi. Coba lagi.")
    }.flowOn(Dispatchers.IO)

    // ---------- Banyak penyedia: urutannya diatur pengguna ----------

    enum class Provider(val label: String, val keyUrl: String) {
        CLAUDE("Claude", "https://platform.claude.com/keys/api-keys"),
        GEMINI("Gemini", "https://aistudio.google.com/apikey"),
        SANDBASE("SandBase", "https://www.sandbase.ai/console/keys"),
        OPENAI("ChatGPT", "https://platform.openai.com/api-keys"),
        /** Perantara pihak ketiga (format OpenAI); kuncinya didapat dari bot Telegram Mnemonic Router, jadi tanpa laman kunci. */
        MNEMONIC("Mnemonic Router", "");

        /**
         * Laman pembuatan kunci. Untuk kunci Gemini tambahan, pengguna diminta memilih akun Google dulu
         * (kuota gratis dihitung per akun/proyek), lalu langsung masuk ke laman API key akun itu.
         */
        fun createKeyUrl(additional: Boolean): String =
            if (this == GEMINI && additional)
                "https://accounts.google.com/AccountChooser?continue=" + java.net.URLEncoder.encode(keyUrl, "UTF-8")
            else keyUrl

        /** Bentuk kunci tiap penyedia (untuk menempel otomatis dari papan klip). */
        fun looksLikeKey(text: String): Boolean {
            val t = text.trim()
            if (t.length < 20 || t.contains(' ') || t.contains('\n')) return false
            return when (this) {
                GEMINI -> t.startsWith("AIza") || t.startsWith("AQ.")
                CLAUDE -> t.startsWith("sk-ant-")
                SANDBASE -> t.startsWith("sk-") && !t.startsWith("sk-ant-") && !t.startsWith("sk-proj-")
                OPENAI -> t.startsWith("sk-") && !t.startsWith("sk-ant-") && !Regex("sk-[0-9a-f]+").matches(t)
                MNEMONIC -> t.startsWith("sk-") && !t.startsWith("sk-ant-") && !t.startsWith("sk-proj-")
            }
        }
    }

    /**
     * Kunci per penyedia. Tiap kolom boleh berisi beberapa kunci (satu per baris), mis. dari beberapa akun Google;
     * semuanya dipakai bergiliran: bila satu kunci limit/gagal, otomatis pindah ke kunci berikutnya.
     */
    data class Keys(
        val claude: String? = null, val gemini: String? = null, val openai: String? = null, val sandbase: String? = null,
        val mnemonic: String? = null,
        /** Urutan pakai pilihan pengguna; penyedia yang tidak disebut menyusul di belakang. */
        val order: List<Provider> = emptyList()
    ) {
        fun providers(): List<Provider> = (order + Provider.entries).distinct()
        fun list(p: Provider): List<String> = splitKeys(
            when (p) { Provider.CLAUDE -> claude; Provider.GEMINI -> gemini; Provider.OPENAI -> openai; Provider.SANDBASE -> sandbase; Provider.MNEMONIC -> mnemonic }
        )
        fun ordered(): List<Pair<Provider, String>> =
            providers().flatMap { p -> list(p).map { p to it } }
        val any get() = ordered().isNotEmpty()
    }

    /** "k1\nk2" → [k1, k2] (spasi/koma/titik koma juga diterima sebagai pemisah). */
    fun splitKeys(raw: String?): List<String> =
        raw.orEmpty().split(Regex("[\\s,;]+")).map { it.trim() }.filter { it.length > 10 }.distinct()

    /** Urutan pakai: kunci yang sedang tidak limit didahulukan; urutan penyedia mengikuti pilihan pengguna. */
    internal fun usableOrder(context: Context, keys: Keys): List<Pair<Provider, String>> =
        keys.ordered().sortedBy { (p, k) -> if (PenaAiUsage.isBlocked(context, p, k)) 1 else 0 }

    /** Satu percobaan: penyedia, kunci, dan (untuk Gemini) model. */
    internal data class Attempt(val provider: Provider, val key: String, val model: String? = null)

    /**
     * Urutan percobaan Gemini: model terbaik dicoba di SEMUA kunci dulu, baru turun ke model berikutnya; Flash-Lite
     * paling akhir. (Dulu kunci pertama langsung turun ke Flash-Lite, sehingga kunci lain tidak pernah terpakai.)
     * Pada model yang sama, kunci yang hari ini paling sedikit dipakai didahulukan.
     */
    internal fun geminiOrder(keys: List<String>, models: List<String>, blocked: (String, String) -> Boolean, used: (String) -> Int): List<Pair<String, String>> {
        val (lite, full) = models.distinct().partition { it.contains("lite") }
        val byUse = keys.sortedBy(used)
        return (full + lite).flatMap { m -> byUse.map { it to m } }.filterNot { (k, m) -> blocked(k, m) }
    }

    /** Semua percobaan menurut urutan pilihan pengguna; yang sedang penuh dilewati atau ditaruh paling akhir. */
    /** Jenis pekerjaan: jawaban, tugas bantu yang perlu teliti (menilai dalil), atau tugas bantu ringan (rencana, memilih, merapikan). */
    enum class Task { ANSWER, CAREFUL, FAST }

    /** Tugas ringan memakai model tercepat dulu. Tugas teliti mencoba satu model terbaik, lalu langsung model cepat, agar tidak antre lama. */
    internal fun orderFor(task: Task, pairs: List<Pair<String, String>>): List<Pair<String, String>> {
        val best = pairs.firstOrNull { "lite" !in it.second }?.second
        return when (task) {
            Task.ANSWER -> pairs
            Task.FAST -> pairs.sortedBy { if ("lite" in it.second) 0 else 1 }
            Task.CAREFUL -> pairs.sortedBy { if (it.second == best) 0 else if ("lite" in it.second) 1 else 2 }
        }
    }

    internal suspend fun attempts(
        context: Context, keys: Keys, task: Task = Task.ANSWER, connections: ProviderConnections? = null
    ): List<Attempt> {
        val geminiKeys = keys.list(Provider.GEMINI)
        val gemini: List<Attempt> = if (geminiKeys.isEmpty()) emptyList() else {
            var names = emptyList<String>()
            for (k in geminiKeys) {
                names = try {
                    models(context, k)
                } catch (e: kotlinx.coroutines.CancellationException) {
                    throw e
                } catch (e: Exception) {
                    if (isProviderConnectionFailure(e)) {
                        if (connections == null) throw e
                        connections.record(Provider.GEMINI, e)
                        break
                    }
                    emptyList()
                }
                if (names.isNotEmpty()) break
            }
            val (lite, best) = names.ifEmpty { FALLBACK_MODELS }.partition { it.contains("lite") }
            val list = best.take(4) + lite.take(2)
            orderFor(task, geminiOrder(geminiKeys, list, { k, m -> PenaAiUsage.isModelBlocked(context, k, m) }) { PenaAiUsage.get(context, Provider.GEMINI, key = it).requests }
                // Model yang sedang istirahat ditaruh di belakang, tetapi tetap tersedia sebagai jalan terakhir
                .sortedBy { (_, m) -> if (PenaAiUsage.isCooling(m)) 1 else 0 })
                .map { (k, m) -> Attempt(Provider.GEMINI, k, m) }
        }
        val usableGemini = if (connections?.canTry(Provider.GEMINI) == false) emptyList() else gemini
        val (ready, resting) = usableGemini.partition { !PenaAiUsage.isCooling(it.model.orEmpty()) }
        val now = System.currentTimeMillis()
        val available = keys.providers().flatMap { provider ->
            if (provider == Provider.GEMINI) ready else availableKeyAttempts(context, provider, keys.list(provider), now)
        }
        return available + resting
    }

    private fun availableKeyAttempts(context: Context, provider: Provider, keys: List<String>, now: Long): List<Attempt> {
        val ready = keys.filterNot { PenaAiUsage.isBlocked(context, provider, it, now) }
        val ordered = if (provider == Provider.SANDBASE) {
            // Pertahankan urutan penyedia. Di dalam SandBase, dahulukan kunci dengan pemakaian harian terkecil.
            ready.map { it to PenaAiUsage.get(context, provider, now, key = it) }
                .sortedWith(compareBy({ it.second.requests }, { it.second.tokens }))
                .map { it.first }
        } else ready
        return ordered.map { Attempt(provider, it) }
    }

    private fun providerStream(context: Context, p: Provider, key: String, history: List<Message>, system: String?, finish: Finish = Finish(), json: Boolean = false, model: String? = null, quick: Boolean = false): Flow<String> =
        when (p) {
            Provider.GEMINI -> streamGemini(context, key, history, system, finish, json, model, quick)
            Provider.CLAUDE -> streamClaude(context, key, history, system, finish)
            Provider.OPENAI -> streamOpenAi(context, key, history, system, finish)
            Provider.SANDBASE -> streamSandBase(context, key, history, system, finish, json)
            Provider.MNEMONIC -> streamMnemonic(context, key, history, system, finish, json)
        }.catch { e ->
            // Catat status kuota agar tampil di bawah kolom kunci
            if (e is PenaAiException && e.usageState != null && (p != Provider.GEMINI || geminiExhausted(context, key))) PenaAiUsage.block(context, p, e.usageState, key = key)
            throw e
        }

    /** Kunci Gemini baru disebut penuh bila semua modelnya menolak, bukan hanya model terbaiknya. */
    private suspend fun geminiExhausted(context: Context, key: String): Boolean =
        runCatching { models(context, key).all { PenaAiUsage.isModelBlocked(context, key, it) } }.getOrDefault(false)

    /**
     * Jawaban mengalir. Bila penyedia pertama gagal sebelum menjawab (kuota habis, kunci salah, server sibuk),
     * otomatis pindah ke penyedia berikutnya. [onProvider] memberi tahu penyedia yang sedang dipakai.
     */
    fun stream(
        context: Context, keys: Keys, history: List<Message>, system: String? = systemInstruction,
        onProvider: (Provider) -> Unit = {}, json: Boolean = false, task: Task = Task.ANSWER, quick: Boolean = true
    ): Flow<String> = flow {
        if (!keys.any) throw PenaAiException("Kunci API belum diisi.")
        if (noActiveNetwork(context)) throw ConnectionFailure(OFFLINE_MESSAGE)
        val connections = ProviderConnections { noActiveNetwork(context) }
        val list = attempts(context, keys, task, connections)
        if (list.isEmpty()) throw connections.failure(null)
            ?: PenaAiException("Kuota atau saldo penyedia AI sedang tidak tersedia. Periksa pengaturan AI atau coba lagi saat kuota pulih.", 429)
        var last: Throwable? = null
        // Batas total mencari kunci dan model yang mau menjawab. Tanpa ini, saat server sibuk
        // semua pasangan kunci × model dicoba satu per satu dan satu jawaban bisa makan belasan menit.
        val giveUpAt = android.os.SystemClock.elapsedRealtime() + tryBudget(task)
        val badKeys = mutableSetOf<String>()
        val badModels = mutableSetOf<String>()
        var attempted = 0
        var rescued = false
        // Satu model Flash sudah diam sampai batas tunggu: Flash lain biasanya sama lambatnya saat itu, langsung ke Flash-Lite
        var flashSlow = false
        for ((index, item) in list.withIndex()) {
            val (p, k, model) = item
            // Kunci yang ditolak atau model yang sedang gangguan tidak dicoba berulang-ulang
            if (!connections.canTry(p) || k in badKeys || (model != null && model in badModels)) continue
            if (flashSlow && p == Provider.GEMINI && model?.contains("lite") == false) continue
            // Lewat batas: masih ada satu percobaan penyelamat dengan model tercepat (Flash-Lite atau penyedia lain)
            if (attempted > 0 && android.os.SystemClock.elapsedRealtime() > giveUpAt) {
                val fast = p != Provider.GEMINI || model?.contains("lite") == true
                if (rescued || !fast) continue
                rescued = true
            }
            onProvider(p)
            attempted++
            val started = android.os.SystemClock.elapsedRealtime()
            var firstTextMs: Long? = null
            var emitted = false
            val acc = StringBuilder()
            try {
                val finish = Finish()
                providerStream(context, p, k, history, system, finish, json, model, quick).collect {
                    if (firstTextMs == null && it.isNotBlank()) firstTextMs = android.os.SystemClock.elapsedRealtime() - started
                    emit(it)
                    acc.append(it)
                    emitted = true
                }
                if (emitted) {
                    // Jawaban terpotong: coba melanjutkan tanpa mengulang host yang tidak terjangkau.
                    var reason = finish.reason
                    var round = 0
                    var next = index
                    while ((isTruncated(reason) || looksCut(acc)) && round < 4 && system != null) {
                        val offset = list.indices.firstOrNull { connections.canTry(list[(next + it) % list.size].provider) }
                            ?: break
                        next = (next + offset) % list.size
                        val (cp, ck, cm) = list[next]
                        round++
                        Logger.info("Pena AI: jawaban terpotong ($reason), melanjutkan ($round)", "PenaAi")
                        val more = Finish()
                        val cont = history + Message("model", acc.toString()) + Message("user", CONTINUE_PROMPT)
                        var got = false
                        val stitch = Stitch(acc.toString())
                        try {
                            providerStream(context, cp, ck, cont, system, more, model = cm, quick = quick).collect { chunk ->
                                val part = stitch.feed(chunk)
                                if (part.isNotEmpty()) { emit(part); acc.append(part) }
                                got = true
                            }
                            stitch.flush().takeIf { it.isNotEmpty() }?.let { emit(it); acc.append(it) }
                        } catch (e: kotlinx.coroutines.CancellationException) { throw e }
                        catch (e: Exception) {
                            connections.record(cp, e)
                            Logger.info("Pena AI: lanjutan gagal (${e.javaClass.simpleName})", "PenaAi")
                        }
                        // Gagal melanjutkan: coba kunci/penyedia berikutnya, bukan langsung menyerah
                        if (got) reason = more.reason else next++
                    }
                    return@flow
                }
                last = PenaAiException("${p.label} tidak memberi jawaban.")
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                if (emitted) return@flow // sudah ada sebagian jawaban: simpan yang ada
                if (connections.record(p, e)) {
                    Logger.info("Pena AI: ${p.label} tidak terjangkau (${e.javaClass.simpleName})", "PenaAi")
                    continue
                }
                Logger.info("Pena AI: ${p.label} gagal (${e.javaClass.simpleName})", "PenaAi")
                val code = (e as? PenaAiException)?.code ?: 0
                if (code == 401 || code == 403) badKeys += k
                if (model != null && (code == 404 || code >= 500)) badModels += model
                if (code == 504 && p == Provider.GEMINI && model?.contains("lite") == false && hasLite(list)) flashSlow = true
                last = e
            } finally {
                android.util.Log.i("PenaAiPerf", "task=$task provider=$p model=${model ?: "auto"} attempt=$attempted firstTextMs=$firstTextMs durationMs=${android.os.SystemClock.elapsedRealtime() - started}")
            }
        }
        connections.failure(last)?.let { throw it }
        val msg = friendlyError(last ?: PenaAiException("Server AI tidak dapat dihubungi."))
        throw PenaAiException(if (attempted > 1) "Gagal memperoleh jawaban setelah $attempted percobaan. Terakhir: $msg" else msg)
    }

    /** Satu jawaban utuh (mis. rencana pencarian JSON), memakai urutan penyedia yang sama. */
    suspend fun generate(context: Context, keys: Keys, prompt: String, json: Boolean = false, task: Task = Task.FAST): String {
        val sb = StringBuilder()
        // Tugas bantu tidak boleh menahan jawaban: lewat batasnya dianggap gagal, langkah itu dilewati
        kotlinx.coroutines.withTimeoutOrNull(tryBudget(task) + 15_000L) {
            stream(context, keys, listOf(Message("user", prompt)), system = null, json = json, task = task).collect { sb.append(it) }
            true
        } ?: throw PenaAiException("Server AI terlalu lama merespons.", 504)
        return sb.toString()
    }

    /** Lama maksimal berganti-ganti kunci/model sebelum menyerah. */
    internal fun tryBudget(task: Task): Long = when (task) { Task.ANSWER -> 90_000L; Task.CAREFUL -> 30_000L; Task.FAST -> 20_000L }

    /** Batas total seluruh pemeriksaan sesudah jawaban selesai ditulis. */
    private const val CHECK_BUDGET = 75_000L

    /** Satu langkah pemeriksaan dalam batas waktu bersama; lewat batas, hasil sebelumnya dipakai. */
    private suspend fun <T> timed(until: Long, skipped: MutableList<String>, name: String, fallback: T, block: suspend () -> T): T {
        val left = until - android.os.SystemClock.elapsedRealtime()
        if (left <= 0L) { skipped += name; return fallback }
        return kotlinx.coroutines.withTimeoutOrNull(left) { block() } ?: fallback.also { skipped += name }
    }

    /** Uji satu kunci; kembali nama model yang dipakai. */
    /** Hasil uji kunci: [verified] = false bila koneksi terlalu lambat untuk memastikan (kunci tetap boleh disimpan). */
    data class KeyCheck(val verified: Boolean)

    /**
     * Uji kunci secara ringan: cukup meminta daftar model (tanpa membuat jawaban, tanpa memakai kuota).
     * Kunci salah → galat; koneksi lambat → dicoba sekali lagi, lalu [KeyCheck.verified] = false.
     */
    suspend fun testKey(context: Context, provider: Provider, key: String): KeyCheck = withContext(Dispatchers.IO) {
        val k = key.trim()
        val (url, headers) = when (provider) {
            Provider.GEMINI -> "$BASE/models?pageSize=1" to mapOf("x-goog-api-key" to k)
            Provider.CLAUDE -> "https://api.anthropic.com/v1/models?limit=1" to mapOf("x-api-key" to k, "anthropic-version" to "2023-06-01")
            Provider.OPENAI -> "https://api.openai.com/v1/models" to mapOf("Authorization" to "Bearer $k")
            Provider.SANDBASE -> "https://api.sandbase.ai/v1/models" to mapOf("Authorization" to "Bearer $k")
            Provider.MNEMONIC -> "$MNEMONIC_BASE/models" to mapOf("Authorization" to "Bearer $k")
        }
        var lastTimeout: Exception? = null
        repeat(2) { attempt ->
            try {
                val c = (URL(url).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 12_000; readTimeout = 15_000
                    headers.forEach { (h, v) -> setRequestProperty(h, v) }
                }
                val code = c.responseCode
                val body = (if (code in 200..299) c.inputStream else c.errorStream)?.bufferedReader()?.readText().orEmpty()
                c.disconnect()
                if (code in 200..299) return@withContext KeyCheck(true)
                throw httpError(provider, code, body)
            } catch (e: java.net.SocketTimeoutException) {
                lastTimeout = e
            } catch (e: java.net.UnknownHostException) {
                throw ConnectionFailure(friendlyError(e))
            }
            if (attempt == 0) kotlinx.coroutines.delay(1_000)
        }
        Logger.info("Pena AI: uji kunci ${provider.label} lambat (${lastTimeout?.message}), disimpan tanpa verifikasi", "PenaAi")
        KeyCheck(false)
    }

    private fun httpError(p: Provider, code: Int, body: String): PenaAiException {
        val msg = runCatching { JSONObject(body).let { o -> o.optJSONObject("error")?.optString("message") ?: o.optString("error") } }.getOrDefault("")
        val quota = (p == Provider.SANDBASE && code == 403 && body.contains("spending limit", true)) || body.contains("insufficient_quota") || body.contains("credit balance") || body.contains("billing")
        val text = when {
            code == 401 || (code == 400 && msg.contains("key", true) && p != Provider.CLAUDE) -> "Kunci API ${p.label} tidak valid."
            quota || code == 402 -> "Saldo/kuota ${p.label} habis. Isi ulang di dasbor ${p.label}."
            code == 429 -> "Batas pemakaian ${p.label} sedang penuh."
            code == 403 -> "Kunci API ${p.label} ditolak (izin tidak cukup)."
            code == 529 || code == 503 -> "Server ${p.label} sedang penuh."
            code >= 500 -> "Server ${p.label} sedang gangguan (kode $code)."
            else -> "${p.label}: permintaan gagal ($code). ${msg.take(140)}"
        }
        val usage = when {
            quota || code == 402 -> PenaAiUsage.State.EMPTY
            code == 429 -> PenaAiUsage.State.PER_MINUTE
            else -> null
        }
        return PenaAiException(text, code, usage)
    }

    private fun versionOf(id: String, rx: Regex): Double =
        rx.find(id)?.let { m -> "${m.groupValues[1]}.${m.groupValues.getOrNull(2)?.takeIf { it.length in 1..2 } ?: "0"}".toDoubleOrNull() } ?: 0.0

    /** Claude: Sonnet terbaru lalu Haiku terbaru (Opus dilewati karena mahal). */
    internal fun rankClaude(ids: List<String>): List<String> {
        val rx = Regex("""claude-(?:sonnet|haiku|opus)-(\d+)(?:-(\d+))?""")
        val sonnet = ids.filter { it.contains("sonnet") }.sortedByDescending { versionOf(it, rx) * 1000 - it.length }
        val haiku = ids.filter { it.contains("haiku") }.sortedByDescending { versionOf(it, rx) * 1000 - it.length }
        return (sonnet.take(1) + haiku.take(1)).distinct()
    }

    /** ChatGPT: model GPT terbaru untuk percakapan (tanpa varian audio/gambar/pro/codex dsb.). */
    internal fun rankOpenAi(ids: List<String>): List<String> {
        val bad = Regex("audio|realtime|transcribe|tts|image|search|codex|cyber|embedding|moderation|instruct|chat-latest|daybreak|oss|-pro|nano|preview|\\d{4}-\\d{2}-\\d{2}")
        val rx = Regex("""gpt-(\d+)(?:\.(\d+))?""")
        fun pref(id: String) = when {
            id.contains("sol") -> 0; Regex("""^gpt-[\d.]+$""").matches(id) -> 1; id.contains("mini") -> 2
            id.contains("luna") -> 3; id.contains("terra") -> 4; else -> 5
        }
        val c = ids.filter { it.startsWith("gpt-") && !bad.containsMatchIn(it) }
        return c.sortedWith(compareByDescending<String> { versionOf(it, rx) }.thenBy { pref(it) }).take(2)
    }

    private suspend fun listIds(url: String, headers: Map<String, String>): List<String> = withContext(Dispatchers.IO) {
        val c = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 15_000; readTimeout = 30_000
            headers.forEach { (k, v) -> setRequestProperty(k, v) }
        }
        val (code, body) = try {
            val status = c.responseCode
            status to (if (status in 200..299) c.inputStream else c.errorStream)?.bufferedReader()?.use { it.readText() }.orEmpty()
        } finally {
            c.disconnect()
        }
        if (code !in 200..299) throw PenaAiException("HTTP $code", code)
        val arr = JSONObject(body).optJSONArray("data") ?: JSONArray()
        (0 until arr.length()).map { arr.getJSONObject(it).optString("id") }.filter { it.isNotBlank() }
    }

    private suspend fun cachedModels(context: Context, prefKey: String, refresh: Boolean, fetch: suspend () -> List<String>, fallback: List<String>): List<String> {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val cached = prefs.getString(prefKey, null)?.split(',')?.filter { it.isNotBlank() }
        if (!refresh && !cached.isNullOrEmpty() && System.currentTimeMillis() - prefs.getLong("${prefKey}_at", 0) < 86_400_000L) return cached
        val fresh = runCatching { fetch() }.getOrElse {
            if (it is kotlinx.coroutines.CancellationException || isProviderConnectionFailure(it)) throw it
            null
        }?.takeIf { it.isNotEmpty() } ?: return cached ?: fallback
        prefs.edit().putString(prefKey, fresh.joinToString(",")).putLong("${prefKey}_at", System.currentTimeMillis()).apply()
        return fresh
    }

    private suspend fun claudeModels(context: Context, key: String, refresh: Boolean = false) = cachedModels(
        context, "claude_models", refresh,
        { rankClaude(listIds("https://api.anthropic.com/v1/models?limit=100", mapOf("x-api-key" to key.trim(), "anthropic-version" to "2023-06-01"))) },
        listOf("claude-sonnet-5-5", "claude-haiku-5-5")
    )

    private suspend fun openAiModels(context: Context, key: String, refresh: Boolean = false) = cachedModels(
        context, "openai_models", refresh,
        { rankOpenAi(listIds("https://api.openai.com/v1/models", mapOf("Authorization" to "Bearer ${key.trim()}"))) },
        listOf("gpt-5.5", "gpt-5.4-mini")
    )

    private fun streamSse(
        context: Context, p: Provider, apiKey: String, models: suspend () -> List<String>, open: (String) -> HttpURLConnection,
        bodyFor: (String) -> String, textOf: (JSONObject) -> String,
        /** Isi hitungan token: [0] = token masuk, [1] = token keluar. */
        usageOf: (JSONObject, LongArray) -> Unit,
        finishOf: (JSONObject) -> String?,
        finish: Finish,
        /** Isi permintaan tanpa pengaturan tambahan, bila server menolak yang lengkap (400). */
        plainBody: ((String) -> String)? = null
    ): Flow<String> = flow {
        var last: PenaAiException? = null
        val sandBase = p == Provider.SANDBASE
        val modelIds = models()
        val ready = modelIds.filter {
            !PenaAiUsage.isCooling(it) && (!sandBase || !PenaAiUsage.isSandBaseRateLimited(apiKey, it))
        }
        for (m in ready.ifEmpty { modelIds }) {
            currentCoroutineContext().ensureActive()
            fun send(body: String): Pair<HttpURLConnection, Int> {
                val connection = open(m)
                try {
                    connection.doOutput = true
                    connection.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
                    return connection to connection.responseCode
                } catch (e: Exception) {
                    connection.disconnect()
                    throw e
                }
            }
            val (c, code) = try {
                val initial = send(bodyFor(m))
                if (initial.second == 400 && plainBody != null) {
                    initial.first.disconnect()
                    send(plainBody(m))
                } else initial
            } catch (_: java.net.SocketTimeoutException) {
                last = stalled(m)
                continue
            }
            if (code !in 200..299) {
                val err = c.errorStream?.bufferedReader()?.readText().orEmpty()
                c.disconnect()
                ModelLog.refused(m, code, "")
                if (code == 429 && sandBase) PenaAiUsage.rateLimitSandBase(apiKey, m)
                else if (code == 429 || code >= 500) PenaAiUsage.cool(m)
                val e = httpError(p, code, err)
                if (code == 401 || code == 402 || (sandBase && code == 403) || e.message?.contains("habis") == true) throw e
                last = e
                continue // model lain dari penyedia yang sama
            }
            var emitted = false
            val usage = LongArray(2)
            try {
                c.inputStream.bufferedReader(Charsets.UTF_8).use { r ->
                    while (true) {
                        currentCoroutineContext().ensureActive()
                        val line = r.readLine() ?: break
                        if (!line.startsWith("data:")) continue
                        val data = line.removePrefix("data:").trim()
                        if (data == "[DONE]") break
                        val o = runCatching { JSONObject(data) }.getOrNull() ?: continue
                        runCatching { usageOf(o, usage) }
                        runCatching { finishOf(o)?.takeIf { it.isNotBlank() && it != "null" }?.let { finish.reason = it } }
                        if (o.optString("type") == "error") throw PenaAiException("${p.label}: " + o.optJSONObject("error")?.optString("message").orEmpty())
                        val t = textOf(o)
                        if (t.isNotEmpty()) { emit(t); emitted = true }
                    }
                }
            } catch (e: java.io.IOException) {
                if (!emitted) throw e
                finish.reason = "CUT"
            } finally {
                c.disconnect()
                if (emitted) PenaAiUsage.record(context, p, usage[0] + usage[1], key = apiKey)
            }
            if (emitted) { lastModel = m; ModelLog.answered(m, apiKey); return@flow }
            last = PenaAiException("${p.label} tidak memberi jawaban.")
        }
        throw last ?: PenaAiException("${p.label} tidak dapat dihubungi.")
    }.flowOn(Dispatchers.IO)

    private fun postConn(url: String, headers: Map<String, String>) = (URL(url).openConnection() as HttpURLConnection).apply {
        requestMethod = "POST"; connectTimeout = 15_000; readTimeout = 120_000
        setRequestProperty("Content-Type", "application/json; charset=utf-8")
        headers.forEach { (k, v) -> setRequestProperty(k, v) }
    }

    private fun streamClaude(context: Context, key: String, history: List<Message>, system: String?, finish: Finish = Finish()): Flow<String> = streamSse(
        context, Provider.CLAUDE, key,
        models = { claudeModels(context, key) },
        open = { postConn("https://api.anthropic.com/v1/messages", mapOf("x-api-key" to key.trim(), "anthropic-version" to "2023-06-01")) },
        bodyFor = { m ->
            val msgs = JSONArray()
            history.filter { it.text.isNotBlank() }.forEach { msgs.put(JSONObject().put("role", if (it.role == "model") "assistant" else "user").put("content", it.text)) }
            JSONObject().put("model", m).put("max_tokens", 16000).put("stream", true).put("messages", msgs)
                .apply { if (system != null) put("system", system) }.toString()
        },
        textOf = { o -> if (o.optString("type") == "content_block_delta") o.optJSONObject("delta")?.optString("text").orEmpty() else "" },
        usageOf = { o, u ->
            when (o.optString("type")) {
                "message_start" -> o.optJSONObject("message")?.optJSONObject("usage")?.let {
                    u[0] = it.optLong("input_tokens") + it.optLong("cache_read_input_tokens") + it.optLong("cache_creation_input_tokens")
                }
                "message_delta" -> o.optJSONObject("usage")?.let { u[1] = it.optLong("output_tokens") }
            }
        },
        finishOf = { o -> if (o.optString("type") == "message_delta") o.optJSONObject("delta")?.optString("stop_reason") else null },
        finish = finish
    )

    /** SandBase (perantara banyak model): DeepSeek Flash versi terbaru, yang gratis dulu, lalu versi berbayarnya. */
    internal fun rankSandBase(ids: List<String>): List<String> {
        val rx = Regex("""^deepseek/deepseek-v(\d+(?:\.\d+)?)-flash(:free)?$""")
        val own = ids.mapNotNull { id -> rx.find(id)?.let { id to (it.groupValues[1].toDoubleOrNull() ?: 0.0) } }.sortedByDescending { it.second }.map { it.first }
        val (free, paid) = own.partition { it.endsWith(":free") }
        return free.take(1) + paid.take(1)
    }

    private suspend fun sandBaseModels(context: Context, key: String) = cachedModels(
        context, "sandbase_models", false,
        { rankSandBase(listIds("https://api.sandbase.ai/v1/models", mapOf("Authorization" to "Bearer ${key.trim()}"))) },
        listOf("deepseek/deepseek-v4.1-flash:free", "deepseek/deepseek-v4.1-flash")
    )

    internal fun sandBaseBody(model: String, history: List<Message>, system: String?, json: Boolean): JSONObject {
        val msgs = JSONArray()
        if (system != null) msgs.put(JSONObject().put("role", "system").put("content", system))
        history.filter { it.text.isNotBlank() }.forEach { msgs.put(JSONObject().put("role", if (it.role == "model") "assistant" else "user").put("content", it.text)) }
        // Tugas bantu tanpa berpikir panjang agar cepat; jawaban memakai mode berpikir ringan
        return JSONObject().put("model", model).put("stream", true).put("messages", msgs).put("max_tokens", 32_000)
            .put("stream_options", JSONObject().put("include_usage", true))
            .put("thinking", JSONObject().put("type", if (json) "disabled" else "enabled"))
            .apply {
                if (!json) put("reasoning_effort", "low")
                if (json && history.any { it.text.contains("json", true) }) put("response_format", JSONObject().put("type", "json_object"))
            }
    }

    private fun streamSandBase(context: Context, key: String, history: List<Message>, system: String?, finish: Finish, json: Boolean): Flow<String> = streamSse(
        context, Provider.SANDBASE, key,
        models = { sandBaseModels(context, key) },
        open = { postConn("https://api.sandbase.ai/v1/chat/completions", mapOf("Authorization" to "Bearer ${key.trim()}")).apply { readTimeout = 75_000 } },
        bodyFor = { m -> sandBaseBody(m, history, system, json).toString() },
        plainBody = { m -> sandBaseBody(m, history, system, json).apply { listOf("thinking", "reasoning_effort", "response_format", "stream_options").forEach { remove(it) } }.toString() },
        // "reasoning_content" (proses berpikir) tidak ditampilkan
        textOf = { o -> o.optJSONArray("choices")?.optJSONObject(0)?.optJSONObject("delta")?.takeIf { !it.isNull("content") }?.optString("content").orEmpty() },
        usageOf = { o, u -> o.optJSONObject("usage")?.let { u[0] = it.optLong("prompt_tokens"); u[1] = it.optLong("completion_tokens") } },
        finishOf = { o -> o.optJSONArray("choices")?.optJSONObject(0)?.optString("finish_reason") },
        finish = finish
    )

    const val MNEMONIC_BASE = "https://api.mnemonic.my.id/v1"
    const val MNEMONIC_DEFAULT_MODEL = "deepseek-v4.1-flash-1017"

    /**
     * Mnemonic Router: DeepSeek Flash versi tanggal terbaru dulu (mis. -1214 sebelum -1017), lalu versi tanpa tanggal.
     * Varian "-fast" (berpikir lebih sedikit) dan "-jb" (tanpa batasan keamanan) tidak dipakai, begitu pula model lain
     * (agnes, sensenova), agar mutu jawaban keagamaan tetap terjaga.
     */
    internal fun rankMnemonic(ids: List<String>): List<String> {
        val rx = Regex("""^deepseek-v(\d+(?:\.\d+)?)-flash(?:-(\d{4}))?$""")
        return ids.mapNotNull { id -> rx.find(id)?.let { Triple(id, it.groupValues[1].toDoubleOrNull() ?: 0.0, it.groupValues[2].toIntOrNull() ?: -1) } }
            .sortedWith(compareByDescending<Triple<String, Double, Int>> { it.second }.thenByDescending { it.third })
            .map { it.first }.distinct().take(3)
    }

    private suspend fun mnemonicModels(context: Context, key: String) = cachedModels(
        context, "mnemonic_models_v2", false,
        { rankMnemonic(listIds("$MNEMONIC_BASE/models", mapOf("Authorization" to "Bearer ${key.trim()}"))) },
        listOf("deepseek-v4.1-flash-1214", MNEMONIC_DEFAULT_MODEL, "deepseek-v4.1-flash")
    )

    /** Badan permintaan format OpenAI biasa (tanpa parameter khusus SandBase yang belum tentu dikenal perantara ini). */
    internal fun mnemonicBody(model: String, history: List<Message>, system: String?, json: Boolean): JSONObject =
        sandBaseBody(model, history, system, json).apply { listOf("thinking", "reasoning_effort", "response_format").forEach { remove(it) } }

    private fun streamMnemonic(context: Context, key: String, history: List<Message>, system: String?, finish: Finish, json: Boolean): Flow<String> = streamSse(
        context, Provider.MNEMONIC, key,
        models = { mnemonicModels(context, key) },
        open = { postConn("$MNEMONIC_BASE/chat/completions", mapOf("Authorization" to "Bearer ${key.trim()}")).apply { readTimeout = 75_000 } },
        bodyFor = { m -> mnemonicBody(m, history, system, json).toString() },
        plainBody = { m -> mnemonicBody(m, history, system, json).apply { remove("stream_options") }.toString() },
        textOf = { o -> o.optJSONArray("choices")?.optJSONObject(0)?.optJSONObject("delta")?.takeIf { !it.isNull("content") }?.optString("content").orEmpty() },
        usageOf = { o, u -> o.optJSONObject("usage")?.let { u[0] = it.optLong("prompt_tokens"); u[1] = it.optLong("completion_tokens") } },
        finishOf = { o -> o.optJSONArray("choices")?.optJSONObject(0)?.optString("finish_reason") },
        finish = finish
    )

    private fun streamOpenAi(context: Context, key: String, history: List<Message>, system: String?, finish: Finish = Finish()): Flow<String> = streamSse(
        context, Provider.OPENAI, key,
        models = { openAiModels(context, key) },
        open = { postConn("https://api.openai.com/v1/chat/completions", mapOf("Authorization" to "Bearer ${key.trim()}")) },
        bodyFor = { m ->
            val msgs = JSONArray()
            if (system != null) msgs.put(JSONObject().put("role", "system").put("content", system))
            history.filter { it.text.isNotBlank() }.forEach { msgs.put(JSONObject().put("role", if (it.role == "model") "assistant" else "user").put("content", it.text)) }
            JSONObject().put("model", m).put("stream", true).put("messages", msgs)
                .put("stream_options", JSONObject().put("include_usage", true)).toString()
        },
        textOf = { o ->
            o.optJSONArray("choices")?.optJSONObject(0)?.optJSONObject("delta")?.optString("content").orEmpty()
                .let { if (it == "null") "" else it }
        },
        usageOf = { o, u -> o.optJSONObject("usage")?.let { u[0] = it.optLong("prompt_tokens"); u[1] = it.optLong("completion_tokens") } },
        finishOf = { o -> o.optJSONArray("choices")?.optJSONObject(0)?.optString("finish_reason") },
        finish = finish
    )

    // ---------- Fase 2: dalil terverifikasi ----------

    data class Prepared(
        val contextBlock: String,
        val sourceTexts: List<String>,
        val kitab: List<PenaAiSources.KitabHit>,
        val tafsirUsed: List<String>,
        /** Tanya jawab bahtsul masail PISS-KTB yang dibaca (sumber prioritas). */
        val piss: List<PenaAiPiss.Article> = emptyList(),
        /** Topik untuk tautan "Baca juga di NU Online" (kosong = tanpa tautan). */
        val nuTopic: String = "",
        /** Situs kitab sedang membatasi sehingga rujukan kitab belum lengkap. */
        val busy: Boolean = false,
        /** Teks Arab tafsir yang dibaca (untuk memastikan jawaban mengutipnya). */
        val tafsirTexts: List<String> = emptyList(),
        /** Sumber berlabel [K1], [T1], [H1] … untuk penanda {{NUKIL}} (teks & rujukan dipasang aplikasi). */
        val labeled: Map<String, PenaAiSources.Labeled> = emptyMap(),
        /** Pertanyaan hukum yang rujukan kitabnya belum memadai. */
        val thin: Boolean = false,
        val fiqh: Boolean = false,
        /** Sumber yang sama untuk aplikasi Gemini: teks Arab ayat ditulis lengkap (tanpa penanda). */
        val geminiBlock: String = "",
        val targetQaul: Int = 1,
        /** Jumlah minimal qaul ulama menurut panjang jawaban (dan permintaan perencana); bukan batas atas. */
        val minQaul: Int = MIN_QAUL,
        /** Jenis tugas dari perencana. */
        val mode: Mode = Mode.JAWAB,
        /** Bahasa jawaban ([PenaBahasa]). */
        val bahasa: String = PenaBahasa.ID,
        /** Catatan diagnosis (untuk uji mutu): hasil perencanaan dan jumlah sumber. */
        val note: String = ""
    ) {
        val isEmpty get() = contextBlock.isBlank()
    }

    private val legalQuestion = Regex("""(?i)\b(?:hukum(?:nya)?|halal|haram|bolehkah|sahkah|fikih|fatwa)\b""")
    private val broaderResearch = Regex("""(?i)\b(?:semua|setiap|lengkap|bandingkan|perbandingan|mazhab|madzhab|khilaf|khilafiah|perbedaan|ikhtilaf|ijmak|konsensus|berbeda|natal|pendapat)\b""")

    internal fun asksForRuling(question: String): Boolean = legalQuestion.containsMatchIn(question)

    private val akidahQuestion = Regex("""(?i)\b(?:sifat\s+(?:dua\s+puluh|20|wajib|mustahil|ja'?iz)|akidah|aqidah|tauhid|asy'?ariy\w*|maturidi\w*|istiwa'?|qadha\s+dan\s+qadar|takdir|rukun\s+iman|sifat\s+allah)\b""")
    internal fun akidahTopic(question: String): Boolean = akidahQuestion.containsMatchIn(question)

    /** Soal adab/akhlak tanpa menanyakan hukum: tidak ada kesimpulan hukum yang perlu diberi catatan. */
    internal fun adabTopic(question: String): Boolean =
        Regex("""(?i)\b(?:adab|akhlak|etika|tata\s*krama)\b""").containsMatchIn(question) && !asksForRuling(question)

    internal fun mayUseEarlySources(question: String, mode: Mode, length: PenaPanjang, plan: JSONObject): Boolean =
        mode == Mode.JAWAB && length <= PenaPanjang.SEDANG &&
            plan.optBoolean("hukum") && plan.optBoolean("sederhana") &&
            plan.optInt("targetQaul", MIN_QAUL) <= MIN_QAUL && !broaderResearch.containsMatchIn(question)

    internal fun matchesArticle(question: String, article: PenaAiPiss.Article): Boolean =
        article.site == "PISS-KTB" && titleMatches(question, article)

    /** Hasil pencarian awal dipakai bila judulnya memuat seluruh kata inti pertanyaan; kalau tidak, cari dengan frasa perencana. */
    internal suspend fun earlyOrSearch(
        question: String, early: kotlinx.coroutines.Deferred<List<PenaAiPiss.Article>>?, search: suspend () -> List<PenaAiPiss.Article>
    ): List<PenaAiPiss.Article> {
        val found: List<PenaAiPiss.Article> = if (early == null || early.isCancelled) emptyList() else early.await()
        return if (found.isNotEmpty() && found.all { titleMatches(question, it) }) found else search()
    }

    internal fun titleMatches(question: String, article: PenaAiPiss.Article): Boolean {
        val terms = PenaAiPiss.terms(question)
        val title = PenaAiPiss.terms(article.title)
        return terms.size in 2..5 && title.containsAll(terms)
    }

    internal const val RULING_NOTE = "Catatan: kesimpulan hukum ini belum seluruhnya dapat dicocokkan dengan petikan rujukan yang diperiksa. Untuk keputusan praktis, pastikan kepada kiai atau lembaga bahtsul masail setempat."

    /** Kutipan Arab dan penanda nukilan yang belum dicocokkan ke kitab dibuang beserta terjemah dan rujukannya; prosa dan ayat tetap. */
    internal fun withoutUncheckedQuotes(text: String): String {
        val out = mutableListOf<String>()
        var drop = false
        for (line in text.lines()) {
            val t = line.trim()
            val arabic = t.count { it in '\u0600'..'\u06FF' } * 2 > t.count { it.isLetter() } && t.any { it in '\u0621'..'\u064A' }
            val nukil = t.startsWith("{{") && !t.startsWith("{{AYAT")
            if (arabic || nukil) {
                // Pengantar tepat di atas kutipan ("Imam X menjelaskan:") ikut dibuang
                if (!drop) out.indexOfLast { it.isNotBlank() }.takeIf { it >= 0 && out[it].trim().endsWith(":") }?.let { out.removeAt(it) }
                drop = true; continue
            }
            if (drop && (t.startsWith("Artinya:") || (t.startsWith("(") && t.endsWith(")")))) continue
            if (t.isNotEmpty()) drop = false
            out += line
        }
        // Pengantar "… menjelaskan:" yang kini tanpa kutipan dirapikan
        return PenaNukilan.dropEmptyAttribution(out.joinToString("\n").replace(Regex("\n{3,}"), "\n\n").trim())
    }

    private const val NO_RULING = "Rujukan yang berhasil saya periksa belum cukup untuk memastikan hukum pada kasus ini. Untuk keputusan praktis, tanyakan kepada kiai atau lembaga bahtsul masail setempat."

    internal fun researchLimitation(prepared: Prepared?): String? =
        if (prepared?.mode == Mode.JAWAB && (prepared.thin || prepared.contextBlock == NO_SOURCE_RULE)) NO_RULING else null

    private fun planPrompt(question: String, researchContext: String) = """
        Kamu perencana riset untuk Pena AI, asisten penyuluh agama Islam Ahlussunnah wal Jamaah. Tentukan jenis tugas dan sumber yang perlu diambil untuk permintaan TERBARU pengguna.
        Jawab HANYA JSON: {"jenis": "jawab", "bahasa": "Indonesia", "bidang": "umum", "hukum": false, "sederhana": false, "topik": "", "masail": [], "targetQaul": 2, "ayat": [], "tafsir": [], "rujukan": [], "kitab": [], "hadis": []}
        - "jenis": "jawab" (pertanyaan keagamaan), "artikel" (artikel atau materi keagamaan), "artikel_umum" (artikel atau materi yang topiknya bukan keagamaan), "khutbah" (khutbah Jumat/Id), "kultum" (kultum, ceramah, pengajian), "terjemah" (hanya menerjemahkan teks yang diberikan), "lapkin" (uraian kegiatan atau laporan kinerja ASN), "rapikan" (merapikan atau meringkas teks pengguna), atau "umum" (bukan keagamaan; termasuk pelajaran dan soal bahasa seperti nahwu, sharaf, grammar, atau menyusun kalimat). Untuk artikel_umum, terjemah, lapkin, rapikan, dan umum: kosongkan semua daftar dan "targetQaul": 0.
        - "bahasa": bahasa JAWABAN yang harus ditulis, misalnya "Indonesia", "Jawa", "Inggris", "Arab". Pakai bahasa yang diminta pengguna; bila tidak disebut, bahasa yang dipakai pengguna dalam permintaannya; untuk permintaan lanjutan, bahasa jawaban sebelumnya. Bahasa yang hanya menjadi bahan pembahasan (misalnya "apa arti kata Arab ini") bukan bahasa jawaban.
        - "bidang": "fikih", "akidah", "akhlak" (tasawuf, adab, penyakit hati, zikir), "tafsir", "hadis", "sejarah", atau "umum".
        - "hukum": true bila menanyakan hukum fikih atau persoalan ibadah, muamalah, munakahat yang lazim dibahas di bahtsul masail.
        - "sederhana": true hanya untuk satu pertanyaan fikih yang langsung, tanpa khilafiah, perbandingan, pengecualian penting, konteks lanjutan, atau permintaan sumber tertentu. Bila ragu, false.
        - "topik": pokok persoalan dalam 2 sampai 5 kata Indonesia, misalnya "menyentuh istri batal wudu".
        - "masail": untuk jenis keagamaan, 2 sampai 3 frasa Indonesia (masing-masing 2-3 kata benda atau kata dasar, tanpa kata "hukum") untuk mencari tanya jawab bahtsul masail persoalan ini, misalnya ["batal wudu istri", "sentuh lawan jenis"].
        - "ayat": ayat yang paling relevan, biasanya 1 sampai 4; bila permintaan menuntut dalil untuk banyak butir (misalnya sifat dua puluh, rukun iman, atau sifat-sifat terpuji), beri satu ayat yang tepat untuk SETIAP butir (sampai 16), bukan dua-tiga ayat umum, format "2:153" atau "94:5-6". Hanya yang kamu yakini nomornya.
        - "tafsir": maksimal 2 ayat yang perlu dijelaskan tafsirnya (format sama), bila permintaan menyangkut makna ayat.
        - "rujukan": 2 sampai 4 kitab mu'tabar Ahlussunnah yang kamu YAKIN membahas persoalan ini, sesuai bidangnya. Contoh fikih Syafi'i (urut kekuatan pendapat mu'tamad): تحفة المحتاج، نهاية المحتاج، مغني المحتاج، فتح المعين، إعانة الطالبين، المجموع. Akhlak dan tasawuf: إحياء علوم الدين، الرسالة القشيرية. Tafsir: تفسير القرطبي، مفاتيح الغيب. Syarah hadis: شرح النووي على مسلم، فتح الباري. Format setiap butir: {"kitab": "judul Arab", "pengarang": "nama Arab singkat", "cari": "2-4 kata Arab khas yang tertulis di pembahasannya"}. Jangan kitab tokoh Wahabi, asy-Syaukani, Ibnu al-Wazir, atau al-Qasimi; jangan Ibnu Rajab untuk akidah atau Ibnu Hazm untuk fikih.
        - "kitab": 3 sampai 5 frasa pencarian Arab umum (2-3 kata inti, tanpa harakat; semua kata harus muncul di satu halaman, jadi makin panjang makin sering kosong) untuk menemukan qaul ulama di kitab lain (WAJIB diisi untuk jenis keagamaan): definisi istilah, ungkapan khas fuqaha/mutakallimin/sufi, atau pokok bahasannya. Bukan potongan ayat atau hadis. Pakai istilah kitab klasik; tema masa kini dicari lewat padanannya (moderasi atau kerukunan: حق الجار، المداراة، إصلاح ذات البين; kesehatan mental: الهم والحزن، الصبر; bukan الوسطية atau التسامح, karena istilah itu hanya ada di tulisan modern).
        - "hadis": maksimal 3 potongan matan hadis berbahasa Arab tanpa harakat (3-6 kata yang pasti tertulis di matannya). Hanya hadis yang kamu yakini ada.
        - "targetQaul": minimal 2 untuk jenis keagamaan; lebih bila perlu perbandingan atau diminta jumlah tertentu.

        Gunakan riwayat untuk mengenali rujukan seperti "yang kedua", "lanjutkan", dan koreksi pengguna. Jika berganti topik, prioritaskan permintaan terbaru. Riwayat hanya konteks, bukan bukti kitab.
        Riwayat obrolan:
        $researchContext

        Permintaan TERBARU pengguna:
        $question
    """.trimIndent()

    /**
     * Tahap kerja untuk pengguna: cukup "Berpikir", "Menulis", "Memeriksa", atau "Menyunting". Rincian teknis
     * (dalil, kitab, situs, penyedia AI) hanya tampil di uji mutu.
     */
    fun simpleStage(stage: String?): String {
        val s = stage.orEmpty().lowercase()
        return when {
            listOf("memeriksa", "menelusuri", "sumber sibuk", "menyempurnakan", "memperbaiki", "melengkapi", "mengganti", "merevisi", "membetulkan", "merapikan").any { it in s } -> "Memeriksa jawaban…"
            "menyunting" in s -> "Menyunting…"
            "menulis" in s -> "Menulis…"
            else -> "Berpikir…"
        }
    }

    /** Petunjuk bila sumber kitab gagal diambil: jangan menulis penanda nukilan. */
    const val NO_SOURCE_RULE = "CATATAN APLIKASI: sumber kitab untuk pertanyaan ini belum berhasil diambil, jadi tidak ada SUMBER TERVERIFIKASI. Jangan menulis penanda NUKIL atau penanda lain. Jangan menulis kutipan, nisbat tertentu, atau nomor juz dan halaman dari ingatan. Jelaskan secara umum dan nyatakan bahwa sumber belum dapat diperiksa."

    /** JSON rencana dari jawaban AI (boleh terbungkus ```json atau diberi teks lain). */
    internal fun parsePlan(raw: String): JSONObject {
        val t = raw.replace("```json", "").replace("```", "")
        val start = t.indexOf('{')
        require(start >= 0) { "jawaban perencana tanpa JSON" }
        val end = t.lastIndexOf('}')
        runCatching { JSONObject(t.substring(start, end + 1)) }.getOrNull()?.let { return it }
        // JSON terpotong: tutup kurung yang masih terbuka
        var s = t.substring(start).trimEnd().trimEnd(',')
        val opens = s.count { it == '[' } - s.count { it == ']' }
        val braces = s.count { it == '{' } - s.count { it == '}' }
        if (s.count { it == '"' } % 2 == 1) s += "\""
        s += "]".repeat(opens.coerceAtLeast(0)) + "}".repeat(braces.coerceAtLeast(0))
        runCatching { JSONObject(s) }.getOrNull()?.let { return it }
        return salvagePlan(t) ?: throw IllegalArgumentException("rencana tidak terbaca")
    }

    /** JSON cacat (kutip atau titik dua hilang, escape salah): ambil setiap bagian yang masih terbaca. */
    internal fun salvagePlan(t: String): JSONObject? {
        val o = JSONObject()
        for (key in listOf("jenis", "bidang", "bahasa")) Regex(""""$key"\s*:?\s*"(\w+)""").find(t)?.let { o.put(key, it.groupValues[1]) }
        if (Regex(""""hukum"\s*:?\s*true""").containsMatchIn(t)) o.put("hukum", true)
        Regex(""""targetQaul"\s*:?\s*(\d)""").find(t)?.let { o.put("targetQaul", it.groupValues[1].toInt()) }
        val refs = Regex("""\d{1,3}:\d{1,3}(?:-\d{1,3})?""")
        val arabic = Regex("""[\u0621-\u0652 ]{6,80}""")
        for (key in listOf("ayat", "tafsir", "kitab", "hadis")) {
            // "kitab" juga nama kolom di dalam "rujukan"; yang dicari hanya yang diikuti larik
            val part = Regex(""""$key"\s*:?\s*\[([^\]]*)""").find(t)?.groupValues?.get(1) ?: continue
            val items = (if (key == "ayat" || key == "tafsir") refs else arabic).findAll(part).map { it.value.trim() }.filter { it.length >= 3 }.distinct().toList()
            if (items.isNotEmpty()) o.put(key, JSONArray(items))
        }
        val books = JSONArray()
        fun field(obj: String, name: String) = Regex(""""$name"\s*:?\s*"([^"]*)""").find(obj)?.groupValues?.get(1)?.trim().orEmpty()
        Regex("""\{[^{}]*\}""").findAll(t.drop(1)).map { it.value }.filter { field(it, "kitab").isNotEmpty() }.forEach { b ->
            books.put(JSONObject().put("kitab", field(b, "kitab")).put("pengarang", field(b, "pengarang")).put("cari", field(b, "cari")))
        }
        if (books.length() > 0) o.put("rujukan", books)
        return o.takeIf { !planIsEmpty(it) }
    }

    internal fun planIsEmpty(o: JSONObject): Boolean =
        listOf("ayat", "tafsir", "rujukan", "kitab", "hadis").all { (o.optJSONArray(it)?.length() ?: 0) == 0 }

    /** Rencana cadangan yang jauh lebih ringkas, dipakai bila rencana lengkap dua kali gagal. */
    private fun simplePlanPrompt(question: String, researchContext: String) = """
        Untuk permintaan keagamaan di bawah, balas HANYA JSON singkat: {"bidang": "akhlak", "hukum": false, "targetQaul": 2, "ayat": ["14:7"], "kitab": ["حقيقة الشكر", "شكر النعمة", "أركان الشكر"]}
        "bidang": fikih, akidah, akhlak, tafsir, hadis, sejarah, atau umum. "ayat": 1 sampai 3 ayat yang kamu yakini nomornya.
        "kitab": WAJIB 3 sampai 5 frasa Arab pendek (2-3 kata, tanpa harakat) untuk mencari pembahasan ulama di kitab, memakai istilah kitab klasik (moderasi atau kerukunan: حق الجار، المداراة). Jangan dikosongkan.
        Riwayat obrolan: ${researchContext.take(1500)}
        Permintaan: $question
    """.trimIndent()

    /** Lengkapi rencana yang tidak memuat frasa pencarian kitab (dan bidang/ayat bila kosong). Gagal → rencana tetap dipakai. */
    internal suspend fun completePlan(plan: JSONObject, ask: suspend () -> String) {
        val more = try { parsePlan(ask()) }
            catch (e: kotlinx.coroutines.CancellationException) { throw e }
            catch (e: ConnectionFailure) { throw e }
            catch (_: Exception) { return }
        plan.put("kitab", more.optJSONArray("kitab") ?: return)
        if (plan.optString("bidang", "umum") == "umum") more.optString("bidang").takeIf { it.isNotBlank() }?.let { plan.put("bidang", it) }
        if ((plan.optJSONArray("ayat")?.length() ?: 0) == 0) more.optJSONArray("ayat")?.let { plan.put("ayat", it) }
    }

    /** Frasa pengganti bila pencarian pertama hampir tidak menemukan kitab. */
    private fun jsonList(o: JSONObject, key: String): List<String> =
        o.optJSONArray(key)?.let { a -> (0 until a.length()).map { a.optString(it) }.filter { it.isNotBlank() } } ?: emptyList()

    /** Tahap 1–2: rencanakan lalu ambil ayat, tafsir, dan ibarat kitab. Gagal sebagian tidak menggagalkan jawaban. */
    private const val SOURCE_WAIT = 16_000L

    /** Hasil pekerjaan sampai batas waktu bersama; null bila belum selesai. */
    private suspend fun <T> kotlinx.coroutines.Deferred<T>.within(deadline: Long): T? {
        if (isCompleted) return await()
        return kotlinx.coroutines.withTimeoutOrNull(deadline - android.os.SystemClock.elapsedRealtime()) { await() }
    }

    suspend fun prepare(context: Context, keys: Keys, question: String, onStage: (String) -> Unit = {}): Prepared =
        prepare(context, keys, question, "", onStage = onStage)

    suspend fun prepare(context: Context, keys: Keys, question: String, researchContext: String, panjang: PenaPanjang = PenaPanjang.PENDEK, onStage: (String) -> Unit): Prepared =
        kotlinx.coroutines.coroutineScope {
            val guessed = guessMode(question)
            // Jalur cepat: tugas administratif/teks tidak perlu perencanaan dan pencarian kitab
            // "Kembali ke pertanyaan pertama: ringkas jawabannya" cukup meringkas jawaban yang sudah ada, tanpa mencari dalil baru
            val summarising = "\n\nPertanyaan yang dirujuk:" in question &&
                Regex("""(?i)\b(ringkas\w*|rangkum\w*|singkat\w*|ulang\w*|intisari|kesimpulan\w*)\b""").containsMatchIn(question.substringBefore("\n\nPertanyaan yang dirujuk:"))
            if (summarising || guessed == Mode.UMUM) {
                return@coroutineScope Prepared("", listOf(question), emptyList(), emptyList(), targetQaul = 0, mode = Mode.UMUM, bahasa = PenaBahasa.asked(question) ?: PenaBahasa.written(question) ?: PenaBahasa.ID)
            }
            if (guessed == Mode.LAPKIN || guessed == Mode.RAPIKAN || guessed == Mode.TERJEMAH) {
                return@coroutineScope Prepared("", listOf(question), emptyList(), emptyList(), targetQaul = 0, mode = guessed, bahasa = PenaBahasa.asked(question) ?: PenaBahasa.ID)
            }
            onStage("Merencanakan dalil…")
            // Pencarian bahtsul masail dimulai bersamaan dengan perencanaan, memakai kata inti pertanyaan.
            // Bila judul artikelnya memang membahas pertanyaan ini, hasilnya langsung dipakai tanpa mencari ulang.
            val earlyScope = kotlinx.coroutines.CoroutineScope(coroutineContext + Dispatchers.Default)
            val earlyPhrase = listOf(PenaAiNuOnline.topic("", question))
            val searchEarly = looksReligious(question) && researchContext.isBlank()
            suspend fun quiet(block: suspend () -> List<PenaAiPiss.Article>): List<PenaAiPiss.Article> =
                try { block() } catch (e: kotlinx.coroutines.CancellationException) { throw e } catch (_: Exception) { emptyList() }
            val earlyPiss: kotlinx.coroutines.Deferred<List<PenaAiPiss.Article>>? =
                if (searchEarly) earlyScope.async { quiet { PenaAiPiss.search(context, earlyPhrase) } } else null
            val earlyPesantren: kotlinx.coroutines.Deferred<List<PenaAiPiss.Article>>? =
                if (searchEarly) earlyScope.async { quiet { PenaPesantren.search(context, earlyPhrase) } } else null
            try {
            var planError: String? = null
            var plan: JSONObject? = null
            // Tiga kali: rencana lengkap, rencana sederhana, lalu sekali lagi rencana sederhana (jawaban JSON kadang rusak di tengah)
            for (attempt in 0..2) {
                try {
                    val raw = generate(context, keys, if (attempt == 0) planPrompt(question + panjang.planNote, researchContext) else simplePlanPrompt(question, researchContext), json = true)
                    val candidate = parsePlan(raw)
                    // Tugas keagamaan tanpa satu pun sumber = rencana gagal; minta lagi
                    val religiousTask = (Mode.of(candidate.optString("jenis")) ?: guessed).religious || (guessed == Mode.ARTIKEL && looksReligious(question))
                    if (planIsEmpty(candidate) && !(guessed == Mode.ARTIKEL && !looksReligious(question)) && religiousTask) {
                        planError = "tidak memilih sumber"
                        if (attempt < 2) continue
                    }
                    plan = candidate; break
                } catch (e: kotlinx.coroutines.CancellationException) { throw e }
                catch (e: ConnectionFailure) { throw e }
                catch (e: Exception) { planError = e.message ?: e.javaClass.simpleName; if (attempt < 2) kotlinx.coroutines.delay(800L * (attempt + 1)) else break }
            }
            if (plan == null) {
                // Tanpa rencana: tugas umum ("tulis artikel tentang sayuran") jangan dianggap tugas keagamaan
                val fallback = when {
                    looksReligious(question) -> guessed
                    guessed == Mode.ARTIKEL || guessed == Mode.KULTUM -> Mode.NASKAH
                    guessed == Mode.JAWAB -> Mode.UMUM
                    else -> guessed
                }
                val religious = fallback.religious
                return@coroutineScope Prepared(if (religious) NO_SOURCE_RULE else "", listOf(question), emptyList(), emptyList(),
                    fiqh = religious && asksForRuling(question), mode = fallback, bahasa = PenaBahasa.asked(question) ?: PenaBahasa.ID, note = "perencana gagal: ${planError.orEmpty().take(80)}")
            }
            // Perencana menentukan jenis; jenis naskah yang tersurat di permintaan (khutbah/kultum/artikel) tetap diutamakan.
            // Khutbah/kultum hanya bila permintaan memang menyebutnya.
            val planned = Mode.of(plan.optString("jenis"))?.takeIf { m ->
                when (m) {
                    Mode.KHUTBAH -> guessed == Mode.KHUTBAH
                    Mode.KULTUM -> guessed == Mode.KULTUM
                    // Pertanyaan biasa tidak dijadikan artikel: hanya bila pengguna memang meminta artikel atau materi
                    Mode.ARTIKEL -> guessed == Mode.ARTIKEL
                    else -> true
                }
            } ?: guessed
            val mode = when {
                // Artikel tentang topik umum tidak dipaksa berdalil; yang menyentuh keagamaan tetap artikel keagamaan
                guessed == Mode.ARTIKEL && !looksReligious(question) && (!planned.religious || planIsEmpty(plan)) -> Mode.NASKAH
                guessed in setOf(Mode.KHUTBAH, Mode.KULTUM, Mode.ARTIKEL) -> guessed
                guessed == Mode.JAWAB && asksForRuling(question) && looksReligious(question) -> Mode.JAWAB
                planned == Mode.NASKAH -> Mode.UMUM
                // Soal perangkat atau keperluan sehari-hari tanpa kata keagamaan sama sekali: jawaban umum
                planned == Mode.JAWAB && everydayTopic(question) && !looksReligious(question) -> Mode.UMUM
                else -> planned
            }
            // Bahasa yang diminta tersurat diutamakan, lalu bahasa tulisan pertanyaannya (pertanyaan berbahasa Inggris dijawab berbahasa Inggris)
            val bahasa = PenaBahasa.asked(question) ?: PenaBahasa.written(question) ?: PenaBahasa.normalize(plan.optString("bahasa")) ?: PenaBahasa.ID
            if (!mode.religious) return@coroutineScope Prepared("", listOf(question), emptyList(), emptyList(), targetQaul = 0, mode = mode, bahasa = bahasa)
            // Model ringan kadang hanya memilih ayat. Tanpa frasa pencarian tidak ada qaul ulama, jadi frasanya diminta khusus.
            if (jsonList(plan, "kitab").isEmpty()) completePlan(plan) { generate(context, keys, simplePlanPrompt(question, researchContext), json = true) }
            val rujukan = plan.optJSONArray("rujukan")?.let { arr -> (0 until arr.length()).mapNotNull { arr.optJSONObject(it) } }.orEmpty().take(4)

            val ayat = jsonList(plan, "ayat").mapNotNull { PenaAiSources.parseRef(it) }.distinctBy { it.key }.take(16)
            // Tafsir selalu disertakan untuk ayat utama, walau tidak diminta secara khusus
            val tafsirRefs = jsonList(plan, "tafsir").mapNotNull { PenaAiSources.parseRef(it) }.distinctBy { it.key }.take(2)
                // Tafsir ayat lain di surah yang sama ("7:5" untuk ayat 7:54) adalah salah ketik model: pakai ayat yang dikutip
                .filter { t -> ayat.none { it.surah == t.surah } || ayat.any { it.surah == t.surah && t.from in it.from..it.to } }
                .ifEmpty { ayat.take(1) }
            val queries = jsonList(plan, "kitab").take(6)
            val bidang = plan.optString("bidang", "umum")
            // Kategori kitab sesuai bidang (dicari bersama kitab umum)
            val bidangCats: List<Int> = when (bidang) {
                "fikih" -> listOf(PenaAiSources.CAT_SYAFII, 18)
                "akidah" -> listOf(1)
                "akhlak" -> listOf(23)
                "tafsir" -> listOf(3)
                "hadis" -> listOf(7)
                else -> emptyList()
            }
            val hadisQueries = jsonList(plan, "hadis").take(3)
            // Soal akidah ("sifat wajib bagi Allah") bukan soal hukum fikih walau perencana menandainya "hukum"
            val fiqh = (plan.optBoolean("hukum", false) && !akidahTopic(question)) || asksForRuling(question)
            val targetQaul = plan.optInt("targetQaul", MIN_QAUL).coerceAtLeast(0)
            if (ayat.isEmpty() && tafsirRefs.isEmpty() && queries.isEmpty() && hadisQueries.isEmpty() && rujukan.isEmpty() && !fiqh) {
                return@coroutineScope Prepared(NO_SOURCE_RULE, listOf(question), emptyList(), emptyList(), mode = mode, bahasa = bahasa, note = "perencana tidak memilih sumber")
            }

            onStage("Mengambil ayat dari mushaf dan mencari ibarat kitab…")
            // Bahtsul masail PISS-KTB dan situs pesantren: sumber prioritas; ibarat di artikelnya dilacak ke kitab aslinya
            // Situs yang lambat tidak boleh menahan jawaban: yang belum selesai pada batas waktunya ditinggalkan
            val bg = kotlinx.coroutines.CoroutineScope(coroutineContext + Dispatchers.Default)
            val deadline = android.os.SystemClock.elapsedRealtime() + SOURCE_WAIT
            val masail = jsonList(plan, "masail") + listOf(plan.optString("topik")).filter { it.isNotBlank() }
            val phrases = masail.ifEmpty { listOf(PenaAiNuOnline.topic("", question)) }
            val pissJob = bg.async { earlyOrSearch(question, earlyPiss) { PenaAiPiss.search(context, phrases) } }
            val pesantrenJob = bg.async { earlyOrSearch(question, earlyPesantren) { PenaPesantren.search(context, phrases) } }
            val pissTraceJob = bg.async { PenaAiPiss.trace(context, pissJob.await()) }
            val pesantrenTraceJob = bg.async {
                val remaining = 5 - pissTraceJob.await().size
                if (remaining > 0) PenaAiPiss.trace(context, pesantrenJob.await(), max = remaining) else emptyList()
            }
            val verses = ayat.map { r -> bg.async { runCatching { PenaAiSources.verse(context, r) }.getOrNull() } }
            val tafsirJobs = tafsirRefs.flatMap { r ->
                listOf("ar-tafsir-al-jalalayn", "ar-tafsir-al-tabari").map { slug ->
                    bg.async {
                        runCatching {
                            val ed = PenaAiSources.TAFSIR.first { it.slug == slug }
                            val t = PenaAiSources.tafsir(context, slug, r.surah, r.from)
                            val link = PenaAiSources.tafsirUrl(slug, r.surah, r.from)
                            "${ed.name} atas ${r.label}" to (t.take(1600) to link)
                        }.getOrNull()
                    }
                }
            }
            // Pertanyaan fikih: cari dulu di kitab fikih Syafi'i (kitab pesantren didahulukan), lalu kitab umum sebagai pembanding
            val cats = (if (fiqh) listOf(PenaAiSources.CAT_SYAFII) else emptyList<Int>()) + bidangCats
            val kitabJobs = queries.map { q ->
                bg.async {
                    val khusus = cats.distinct().map { c -> async { runCatching { PenaAiSources.searchLoose(context, q, c) }.getOrDefault(emptyList()) } }
                    val umum = runCatching { PenaAiSources.searchKitab(context, q) }.getOrDefault(emptyList())
                    PenaAiSources.rank(khusus.awaitAll().flatMap { it.take(2) } + umum.filter { bidang == "sejarah" || it.catId !in PenaAiSources.CATS_OFF_TOPIC }.take(2))
                }
            }
            val hadisJobs = hadisQueries.map { q -> bg.async { runCatching { PenaAiSources.searchHadith(context, q) }.getOrDefault(emptyList()) } }
            // Kitab yang disebut perencana dibuka langsung, lalu dicari pembahasannya di dalam kitab itu
            val rujukanJobs = rujukan.map { r ->
                bg.async {
                    runCatching {
                        val book = PenaAiSources.findBook(context, r.optString("kitab"), r.optString("pengarang"))
                            ?: return@runCatching emptyList<PenaAiSources.KitabHit>()
                        val first = r.optString("cari").takeIf { it.isNotBlank() }
                            ?.let { PenaAiSources.searchKitab(context, it, bookId = book.id) }.orEmpty()
                        first.ifEmpty { queries.take(2).flatMap { q -> PenaAiSources.searchKitab(context, q, bookId = book.id) } }.take(1)
                    }.getOrDefault(emptyList())
                }
            }

            // Untuk pertanyaan sederhana, artikel yang judulnya tepat harus sudah terlacak ke dua kitab berbeda.
            // Ayat, tafsir, dan hadis yang direncanakan tetap diambil sebelum jawaban mulai ditulis.
            val earlyArticles = if (mayUseEarlySources(question, mode, panjang, plan) && researchContext.isBlank()) {
                pissJob.within(deadline).orEmpty().takeIf { articles -> articles.all { matchesArticle(question, it) } }.orEmpty()
            } else emptyList()
            val earlyBooks = if (earlyArticles.isNotEmpty()) {
                pissTraceJob.within(deadline).orEmpty().distinctBy { it.bookId }
            } else emptyList()
            val vs = verses.map { it.within(deadline) }.filterNotNull()
            val ts = tafsirJobs.map { it.within(deadline) }.filterNotNull()
            val hadis = hadisJobs.map { it.within(deadline).orEmpty() }
            val minQaul = maxOf(panjang.minQaul, targetQaul, MIN_QAUL)
            // Jalur cepat tanpa pencarian kitab hanya bila kitab yang terlacak dari artikel sudah melebihi jumlah minimal qaul
            val early = earlyBooks.size > minQaul && vs.size == verses.size && ts.size == tafsirJobs.size &&
                hadis.all { it.isNotEmpty() }
            val rujukanHits = if (early) emptyList() else rujukanJobs.map { it.within(deadline).orEmpty() }
            val rujukanFound = rujukanHits.count { it.isNotEmpty() }
            val ks0 = if (early) emptyList() else (rujukanHits.flatten() +
                kitabJobs.map { it.within(deadline).orEmpty() }.flatMap { it.take(3) })
                .distinctBy { it.bookId to it.pageId }.distinctBy { it.bookId }.take(10)
            val trusted = ks0.count { it.bookId in PenaAiSources.PESANTREN_BOOKS || it.bookId in PenaAiSources.CORE_BOOKS[bidang].orEmpty() }
            val core = if (!early && bidang in PenaAiSources.CORE_BOOKS && trusted < 3 && PenaAiSources.TurathPace.restLeft() == 0L) {
                kotlinx.coroutines.withTimeoutOrNull(deadline - android.os.SystemClock.elapsedRealtime()) {
                    PenaAiSources.searchCore(context, bidang, queries.take(2), ks0.map { it.bookId }.toSet(), need = 4)
                }.orEmpty()
            } else emptyList()
            val piss = if (early) earlyArticles else pissJob.within(deadline).orEmpty() + pesantrenJob.within(deadline).orEmpty()
            val traced = if (early) earlyBooks else pissTraceJob.within(deadline).orEmpty() + pesantrenTraceJob.within(deadline).orEmpty()
            val ks = (traced.distinctBy { it.bookId }.take(5) + rujukanHits.flatten() + core + ks0)
                .distinctBy { it.bookId }
                .filter { bidang != "akidah" || PenaAiSources.authorAllowedIn(it.author, PenaAiSources.CAT_AKIDAH) }
                .take(10)
            val busy = ks.count { !it.isHadith } < MIN_QAUL && PenaAiSources.TurathPace.troubled()
            val hs = hadis.flatMap { it.take(2) }.distinctBy { it.bookId to it.pageId }
                .filter { h -> ks.none { it.bookId == h.bookId && it.pageId == h.pageId } }.take(4)
            listOf(pissJob, pesantrenJob, pissTraceJob, pesantrenTraceJob).forEach { it.cancel() }
            (verses + tafsirJobs + rujukanJobs + kitabJobs + hadisJobs).forEach { it.cancel() }
            val thin = fiqh && ks.count { !it.isHadith } < MIN_QAUL && piss.none { matchesArticle(question, it) }
            if (vs.isEmpty() && ts.isEmpty() && ks.isEmpty() && hs.isEmpty() && piss.isEmpty()) {
                return@coroutineScope Prepared(NO_SOURCE_RULE, listOf(question), emptyList(), emptyList(),
                    fiqh = fiqh, mode = mode, bahasa = bahasa)
            }
            val labeled = buildMap {
                ts.forEachIndexed { i, (name, v) ->
                    put("T${i + 1}", PenaAiSources.Labeled("($name)", v.first, v.second))
                }
                ks.forEachIndexed { i, k -> put("K${i + 1}", PenaAiSources.Labeled(k.readerCitation, k.full, k.url)) }
                hs.forEachIndexed { i, k -> put("H${i + 1}", PenaAiSources.Labeled(k.readerCitation, k.full, k.url)) }
            }

            val block = buildString {
                appendLine("SUMBER TERVERIFIKASI DARI APLIKASI (gunakan yang relevan saja):")
                if (piss.isNotEmpty()) {
                    appendLine("BAHTSUL MASAIL PISS-KTB (PRIORITAS):")
                    piss.forEachIndexed { i, a -> appendLine("[P${i + 1}] ${a.heading}:\n${a.text.take(2800)}") }
                }
                if (vs.isNotEmpty()) {
                    appendLine("AYAT AL-QUR'AN (tulis penandanya saja, teks Arab & terjemah diisi aplikasi):")
                    vs.forEach { v -> appendLine("- {{AYAT ${v.ref.key}}} = ${v.ref.label}: ${v.translation.take(400)}") }
                }
                if (ts.isNotEmpty()) {
                    appendLine("TAFSIR:")
                    ts.forEachIndexed { i, (name, t) -> appendLine("[T${i + 1}] $name:\n${t.first}") }
                }
                if (ks.isNotEmpty()) {
                    appendLine("IBARAT KITAB MU'TABAR (Maktabah Syamilah):")
                    ks.forEachIndexed { i, k -> appendLine("[K${i + 1}] ${k.citation}:\n${PenaAiSources.withoutBannedVoices(if (k.isHadith) PenaAiSources.withoutSanad(k.text) else k.text)}") }
                }
                if (hs.isNotEmpty()) {
                    appendLine("HADIS DARI KITAB INDUKNYA (salin matannya saja tanpa sanad, sebut perawi/nomor sesuai teks ini):")
                    hs.forEachIndexed { i, k -> appendLine("[H${i + 1}] ${k.citation}:\n${PenaAiSources.withoutSanad(k.text)}") }
                }
                appendLine()
                if (piss.isNotEmpty()) appendLine(PenaAiPiss.RULE)
                append(IBARAT_RULE); append(" "); append(NUKIL_RULE)
                append(" "); append(qaulRule(minQaul)); append(" "); append(EACH_DALIL_RULE)
                if (thin) { appendLine(); append(THIN_RULE) }
            }
            val geminiBlock = buildString {
                appendLine("SUMBER TERVERIFIKASI (gunakan yang relevan; salin teks Arab persis):")
                if (piss.isNotEmpty()) {
                    appendLine("BAHTSUL MASAIL PISS-KTB (PRIORITAS):")
                    piss.forEachIndexed { i, a -> appendLine("[P${i + 1}] ${a.heading} (${a.url}):\n${a.text.take(2800)}") }
                    appendLine(PenaAiPiss.RULE)
                }
                if (vs.isNotEmpty()) {
                    appendLine("AYAT AL-QUR'AN (Rasm Utsmani, terjemah Kemenag RI):")
                    vs.forEach { v -> appendLine("${v.ref.label}\n${v.arabic}\n${v.translation}\n") }
                }
                if (ts.isNotEmpty()) {
                    appendLine("TAFSIR:")
                    ts.forEachIndexed { i, (name, t) -> appendLine("[T${i + 1}] $name:\n${t.first}") }
                }
                if (ks.isNotEmpty()) {
                    appendLine("IBARAT KITAB (Maktabah Syamilah):")
                    ks.forEachIndexed { i, k -> appendLine("[K${i + 1}] ${k.citation} (${k.url}):\n${k.text}") }
                }
                if (hs.isNotEmpty()) {
                    appendLine("HADIS DARI KITAB INDUKNYA:")
                    hs.forEachIndexed { i, k -> appendLine("[H${i + 1}] ${k.citation} (${k.url}):\n${k.text}") }
                }
                appendLine()
                append("Bila memakai ayat di atas, salin teks Arab dan terjemahnya persis. "); append(IBARAT_RULE); append(" "); append(qaulRule(minQaul)); append(" "); append(EACH_DALIL_RULE)
                if (thin) { appendLine(); append(THIN_RULE) }
            }
            Prepared(
                geminiBlock = geminiBlock,
                targetQaul = targetQaul,
                minQaul = minQaul,
                contextBlock = block,
                sourceTexts = listOf(question) + vs.flatMap { listOf(it.arabic, it.simple) } + ts.map { it.second.first } + ks.map { it.full } + hs.map { it.full },
                kitab = ks + hs,
                tafsirTexts = ts.map { it.second.first },
                labeled = labeled,
                thin = thin,
                fiqh = fiqh,
                piss = piss,
                nuTopic = if (fiqh && mode in setOf(Mode.JAWAB, Mode.ARTIKEL)) PenaAiNuOnline.topic(plan.optString("topik"), question) else "",
                busy = busy,
                tafsirUsed = ts.map { (name, v) -> v.second?.let { "$name — $it" } ?: name },
                mode = mode,
                bahasa = bahasa,
                note = (if (early) "sumber prioritas cukup; " else "") + "sumber: ${vs.size} ayat, ${ts.size} tafsir, ${ks.size} kitab (${rujukanFound} dari ${rujukan.size} kitab usulan dibuka, ${core.size} dari kitab inti), ${hs.size} hadis, ${piss.count { it.site == "PISS-KTB" }} PISS-KTB, ${piss.filter { it.site != "PISS-KTB" }.joinToString("+") { it.site.substringAfterLast("Pesantren ") }.ifEmpty { "0" }} pesantren (${traced.size} ibarat terlacak ke kitab)" + (if (busy) " (situs kitab sedang membatasi)" else "") +
                    PenaPesantren.refusing().let { if (it.isEmpty()) "" else ", situs pesantren yang tidak terbaca: ${it.joinToString(", ")}" }
            )
            } finally { earlyPiss?.cancel(); earlyPesantren?.cancel() }
        }

    /** Perintah perbaikan: ganti kutipan Arab yang tidak ditemukan di kitab mana pun. */
    internal fun revisionPrompt(
        missing: List<String>, needIbarat: Boolean = false, toQuote: List<String> = emptyList(), atLeast: Int = MIN_QAUL,
        ayat: List<Pair<String, String>> = emptyList(), bahasa: String = PenaBahasa.ID
    ): String = buildString {
        if (ayat.isNotEmpty()) {
            appendLine("KESALAHAN: teks Arab berikut adalah AYAT AL-QUR'AN, bukan perkataan ulama, tetapi kamu menulisnya sebagai kutipan biasa dan/atau menisbatkannya kepada seorang ulama atau kitab:")
            ayat.forEach { (q, ref) -> appendLine("- ${q.take(200)}  → ini QS $ref") }
            appendLine("Ayat hanya boleh ditulis dengan penanda {{AYAT surah:ayat}} dan tidak boleh disebut sebagai nukilan tafsir/kitab. Qaul mufassir adalah PENJELASAN mufassir di teks tafsir [T], bukan teks ayatnya.")
            appendLine()
        }
        if (missing.isNotEmpty()) {
            appendLine("Teks Arab berikut di jawabanmu belum ditemukan pada halaman yang berhasil diperiksa:")
            missing.forEach { appendLine("- ${it.take(300)}") }
            appendLine()
        }
        if (needIbarat) {
            appendLine("Jawabanmu belum menukil cukup qaul ulama dengan teks Arab aslinya (baru Al-Qur'an/hadis atau kesimpulan tanpa teks aslinya).")
            if (toQuote.isNotEmpty()) {
                appendLine("Tambahkan $atLeast nukilan lagi dari sumber berikut, hanya yang benar-benar membahas persoalannya; bila tidak ada yang tepat, pertahankan jawabanmu. Salin teks Arabnya persis dari SUMBER TERVERIFIKASI:")
                toQuote.forEach { appendLine("- $it") }
            }
            appendLine()
        }
        append("Tulis ulang jawabanmu secara utuh dengan susunan yang sama. ")
        if (needIbarat) append("Untuk setiap penafsiran dan pendapat ulama yang relevan, sertakan ibarat Arab aslinya dari SUMBER TERVERIFIKASI [T]/[K]/[H] (salin persis bagian intinya, di baris sendiri), lalu terjemahannya sesuai pedoman bahasa. Ikuti aturan penanda dan biarkan aplikasi memasang rujukannya. ")
        if (missing.isNotEmpty()) append("Ganti setiap kutipan yang tidak ditemukan dengan dalil yang ada di SUMBER TERVERIFIKASI (salin persis), atau hapus bila tidak ada penggantinya. ")
        if (bahasa != PenaBahasa.ID) append("Jawaban tetap dalam bahasa $bahasa. ")
        append("Jangan menyebut bahwa jawaban ini diperbaiki.")
    }

    private data class Review(
        val text: String,
        val found: List<PenaAiSources.KitabHit>,
        val missing: List<String>,
        val unavailable: List<String>,
        val verses: List<Pair<String, String>>,
        val additionalSources: List<String>,
        val needed: Int,
        val duplicate: Boolean,
        /** Bagian khutbah yang belum ada (label atau penanda rukun). */
        val structure: List<String> = emptyList()
    ) {
        val accepted get() = text.isNotBlank() && missing.isEmpty() && unavailable.isEmpty() &&
            verses.isEmpty() && needed == 0 && !duplicate && structure.isEmpty()
    }

    private suspend fun review(context: Context, draft: String, prepared: Prepared?): Review {
        val bahasa = prepared?.bahasa ?: PenaBahasa.ID
        val resolved = PenaAiSources.resolveNukil(PenaBahasa.prepareTags(draft, bahasa), prepared?.labeled.orEmpty())
        // Lafaz baku (salam, basmalah, mukadimah, doa penutup) tidak diperiksa sebagai kutipan kitab
        // Jawaban berhuruf Arab: yang diperiksa hanya kutipannya («…»), bukan tulisan Pena AI sendiri
        val quotes = (if (PenaBahasa.arabicScript(bahasa)) PenaBahasa.quotedSegments(resolved.text) else PenaAiSources.arabicQuotes(resolved.text, max = 16))
            .filterNot { q -> PenaAiSources.locate(PenaKhutbah.FORMULAS, q) != null }
        // Dalam tugas pengolahan teks, prosa Arab masukan boleh dipertahankan sebagai bahan pengguna.
        val candidates = if (prepared == null || prepared.mode.religious) quotes
            else quotes.filter { claimsSource(resolved.text, it) }
        val matches = candidates.associateWith { PenaAiSources.matchAyah(context, it) }
        val verses = matches.mapNotNull { (quote, match) -> match.ref?.let { quote to it } }
        val unavailable = matches.filterValues { !it.checked }.keys
        val prose = candidates - verses.map { it.first }.toSet()
        val (banned, clean) = (prose - unavailable).partition { PenaAiSources.bannedVoice(it) }
        // Entri pertama khusus untuk pertanyaan pengguna.
        val checked = PenaAiSources.verifyQuotes(context, clean, prepared?.sourceTexts.orEmpty().drop(1))
        val pool = prepared?.let { p ->
            p.kitab.filter { !it.isHadith }.map { it.citation to it.full } +
                p.tafsirTexts.mapIndexed { i, t -> (p.tafsirUsed.getOrNull(i)?.substringBefore(" — ") ?: "Tafsir") to t }
        }.orEmpty()
        val shown = if (PenaBahasa.arabicScript(bahasa)) PenaAiSources.arabicQuotes(resolved.text, max = 60) else prose
        val unused = pool.filter { (_, page) -> shown.none { PenaAiSources.locate(page, it) != null } }
        val required = if (prepared?.mode?.religious == false) 0 else minOf(maxOf(prepared?.targetQaul ?: 0, MIN_QAUL), pool.size)
        return Review(resolved.text, checked.found, checked.missing + banned + resolved.unresolved, checked.unavailable + unavailable,
            verses, unused.map { it.first }, (required - (pool.size - unused.size)).coerceAtLeast(0),
            false, // rujukan ganda sudah dibuang saat nukilan dipasang
            if (prepared?.mode == Mode.KHUTBAH) PenaKhutbah.missingParts(resolved.text) else emptyList())
    }

    private val SOURCE_CLAIM = Regex("""(?i)\b(hadi[st]s?|sabda|bersabda|riwayat|diriwayatkan|HR\.|QS\.|kitab|imam|firman|berfirman|prophet|narrated|dhawuh)\b""")

    /** Apakah kalimat Arab ini ditampilkan sebagai dalil atau perkataan ulama (dilihat dari kalimat di sekitarnya). */
    internal fun claimsSource(text: String, quote: String): Boolean {
        val at = text.indexOf(quote); if (at < 0) return true
        return SOURCE_CLAIM.containsMatchIn(text.substring((at - 140).coerceAtLeast(0), at)) ||
            SOURCE_CLAIM.containsMatchIn(text.substring(at + quote.length, (at + quote.length + 220).coerceAtMost(text.length)))
    }

    /** Jumlah kitab/tafsir berbeda (bukan kitab hadis) yang benar-benar dinukil, dan jumlah yang dibaca. */
    fun qaulCount(text: String, prepared: Prepared?): Pair<Int, Int> {
        val p = prepared ?: return 0 to 0
        val pool = p.kitab.filter { !it.isHadith }.map { it.full } + p.tafsirTexts
        val quotes = PenaAiSources.arabicQuotes(text, max = 40)
        return pool.count { page -> quotes.any { PenaAiSources.locate(page, it) != null } } to pool.size
    }

    /** Bobot masalah sebuah draf: makin kecil makin baik. */
    private val Review.problems get() = (missing.size + unavailable.size + verses.size) * 3 + structure.size * 4 + needed + (if (duplicate) 1 else 0)

    /** Kutipan Arab yang tidak ditemukan di sumber dibuang (bersama baris "Artinya:" sesudahnya); sisa jawaban tetap utuh. */
    private fun dropQuotes(text: String, quotes: List<String>): String {
        if (quotes.isEmpty()) return text
        val bad = quotes.map { it.trim() }.toSet()
        val out = mutableListOf<String>()
        var skipTranslation = false
        for (line in text.lines()) {
            val t = line.trim()
            if (t in bad) { skipTranslation = true; continue }
            if (skipTranslation && t.isEmpty()) continue
            if (skipTranslation && t.startsWith("Artinya:")) { skipTranslation = false; continue }
            skipTranslation = false
            out += line
        }
        return out.joinToString("\n").replace(Regex("\n{3,}"), "\n\n").trim()
    }

    private const val UNCHECKED_NOTE = "Catatan: sebagian kutipan ditahan karena pencocokan sumber belum selesai."

    /**
     * Tahap pemeriksaan: nukilan dipasang persis dari halaman kitab, kutipan Arab dicocokkan ke sumber,
     * lalu (bila perlu) AI diminta merevisi sekali. Jawaban TIDAK pernah dibuang seluruhnya: kutipan yang
     * tidak ditemukan dihapus, gangguan jaringan hanya diberi catatan, dan bila revisi gagal dipakai draf terbaik.
     */
    suspend fun verifyAndRevise(
        context: Context, keys: Keys, history: List<Message>, rawAnswer: String, prepared: Prepared?,
        onStage: (String) -> Unit = {}, onText: (String) -> Unit = {}, system: String? = systemFor(prepared?.mode ?: Mode.ARTIKEL, prepared?.bahasa ?: PenaBahasa.ID)
    ): Pair<String, Prepared?> = kotlinx.coroutines.coroutineScope {
        val until = android.os.SystemClock.elapsedRealtime() + CHECK_BUDGET
        val skipped = java.util.concurrent.CopyOnWriteArrayList<String>()
        lastSkipped = skipped
        // Pemeriksaan sumber tidak selesai: jawaban tetap ditampilkan, hanya kutipan Arab yang belum dicocokkan yang ditahan
        val fallback = if (prepared?.mode?.religious != false) (withoutUncheckedQuotes(rawAnswer) + "\n\n" + UNCHECKED_NOTE).trim() else rawAnswer
        val (answer, sources) = timed(until, skipped, "pencocokan sumber", fallback to null) {
            verifyQuotesAndRevise(context, keys, history, rawAnswer, prepared, onStage, onText, system)
        }
        if ("pencocokan sumber" in skipped) return@coroutineScope fallback to null
        // Pencocokan gagal di tengah jalan: verifyQuotesAndRevise sudah menahan kutipan dan memberi catatan
        if (sources == null && prepared != null && prepared.mode.religious) return@coroutineScope answer to null
        val bahasa = prepared?.bahasa ?: PenaBahasa.ID
        val whole = if (prepared?.mode == Mode.KHUTBAH) PenaKhutbah.complete(answer, PenaKhutbah.isIdKhutbah(prepared.sourceTexts.firstOrNull().orEmpty())) else answer
        val arabicAnswer = PenaBahasa.arabicScript(bahasa)
        val ruling = prepared?.fiqh == true && prepared.mode == Mode.JAWAB && !adabTopic(prepared.sourceTexts.firstOrNull().orEmpty())
        // Pemeriksaan yang menyentuh baris berbeda berjalan bersamaan: kata campuran (prosa), ayat tiap butir (penanda ayat),
        // klaim, dan ketepatan nukilan (blok Arab). Hasil kata campuran dan ayat dipasang di akhir pada teks terakhir.
        val base = if (arabicAnswer) whole else dropBrokenQuotes(whole)
        val mixedJob = if (arabicAnswer) null else async {
            timed(until, skipped, "kata campuran", emptyList<Pair<String, String>>()) { mixedFixes(context, keys, base) }
        }
        val versesJob = async { timed(until, skipped, "ayat tiap butir", base) { PenaNukilan.checkVerses(context, keys, base) } }
        onStage("Memeriksa ketepatan nukilan…")
        val claims = if (bahasa == PenaBahasa.ID) async { timed(until, skipped, "klaim", null as PenaEvidence.Found?) { PenaEvidence.collect(context, keys, base, sources, onStage) } } else null
        val checked = timed(until, skipped, "ketepatan nukilan", PenaNukilan.Check(base, rulingSupported = false)) {
            PenaNukilan.check(context, keys, base, sources)
        }
        // Kesimpulan hukum yang belum terbukti oleh petikan sumber tidak disembunyikan, tetapi diberi catatan yang jelas
        val rulingNote = if (ruling && !checked.rulingSupported) "\n\n$RULING_NOTE" else ""
        var clean = if (arabicAnswer || "ketepatan nukilan" in skipped) checked.text else {
            timed(until, skipped, "nukilan tambahan", checked.text) {
                addMissingQaul(context, keys, checked.text, sources, onStage, checked.rejected)
            }
        }
        if (clean != checked.text && clean != base) clean = clean.let { draft ->
            timed(until, skipped, "nukilan tambahan", checked.text) {
                PenaNukilan.check(context, keys, draft, sources, skip = checked.text).text
            }
        }
        // Semua nukilan terbuang dan tidak ada gantinya: jawaban tidak boleh kehilangan seluruh qaul ulama
        if (sources != null && qaulCount(clean, sources).first == 0 && qaulCount(base, sources).first > 0) clean = base
        clean = PenaNukilan.dropEmptyAttribution(clean)
        // Terjemah harus milik teks Arabnya sendiri dan pengantar menyebut kitab/ulama yang sama dengan rujukannya.
        // Yang keliru diperbaiki, bukan dibuang.
        if (!arabicAnswer && sources?.mode?.religious == true) clean = clean.let { c ->
            timed(until, skipped, "kecocokan terjemah", c) { PenaNukilan.checkFidelity(context, keys, c, sources) }
        }
        clean = PenaNukilan.carryVerses(base, versesJob.await(), clean)
        mixedJob?.await()?.forEach { (old, new) -> clean = clean.replace(old, new) }
        if (!arabicAnswer && bahasa != PenaBahasa.ID) clean = clean.let { c -> timed(until, skipped, "terjemah", c) { PenaBahasa.translateLeftovers(context, keys, c, bahasa) } }
        if (prepared?.mode?.religious == true) clean = PenaNukilan.dropDanglingIntros(clean)
        else {
            val question = prepared?.sourceTexts?.firstOrNull().orEmpty()
            if (prepared?.mode == Mode.TERJEMAH && bahasa != PenaBahasa.ID)
                clean = clean.let { c -> timed(until, skipped, "baca ulang terjemah", c) { PenaBahasa.proofread(context, keys, question, c, bahasa) } }
            val lost = missingUserData(question, clean)
            if (lost.isNotEmpty()) clean = clean.let { c -> timed(until, skipped, "data pengguna", c) { fillUserData(context, keys, question, c, lost) } }
        }
        clean = PenaAiPiss.dropMentions(clean, prepared?.sourceTexts?.firstOrNull().orEmpty())
        if (prepared?.mode == Mode.JAWAB) clean = PenaNukilan.answerFirst(clean)
        // Pemeriksa klaim membaca kalimat Indonesia; keterangannya tidak disisipkan ke naskah berbahasa lain
        val note = (if ("ketepatan nukilan" in skipped && sources?.mode?.religious == true) "\n\n$SKIPPED_NOTE" else "").let { if (it.isEmpty()) rulingNote else it }
        val found = claims?.await()
        if (found == null) return@coroutineScope clean + note to sources
        PenaEvidence.apply(clean, found) + note to sources.withKitab(found.added)
    }

    private val USER_DATA = Regex("""(?i)\b\d{1,2}[.:]\d{2}\b|\bRp\s?[\d.]+(?:,\d+)?|\b\d{1,2}\s+(Januari|Februari|Maret|April|Mei|Juni|Juli|Agustus|September|Oktober|November|Desember)(\s+\d{4})?""")

    /** Jam, tanggal, dan nominal yang ditulis pengguna tetapi tidak muncul di jawaban (tugas non-keagamaan). */
    internal fun missingUserData(question: String, answer: String): List<String> {
        fun norm(s: String) = s.lowercase().replace(':', '.').replace(Regex("\\s+"), " ")
        val body = norm(answer)
        // Hanya naskah berisian kosong ([waktu], [tanggal]) yang dilengkapi; "lomba 17 Agustus" adalah topik, bukan data yang wajib disalin
        if (!Regex("""\[[^\]\n]{2,40}\]""").containsMatchIn(answer)) return emptyList()
        return USER_DATA.findAll(question).map { it.value.trim() }.distinct().filter { norm(it) !in body }.toList()
    }

    /** Data dari permintaan yang terlewat dimasukkan ke tempatnya; bila hasilnya rusak, jawaban semula dipakai. */
    private suspend fun fillUserData(context: Context, keys: Keys, question: String, text: String, lost: List<String>): String {
        if (text.length > 6000) return text
        val raw = try {
            generate(context, keys, "Teks di bawah dibuat untuk permintaan ini: \"${question.take(600)}\". Data berikut dari permintaan belum tercantum: ${lost.joinToString(", ")}. " +
                "Masukkan data itu persis seperti ditulis pengguna ke tempat yang sesuai (ganti isian kosong seperti [waktu] bila ada). Jangan mengubah bagian lain. Balas HANYA teks lengkap hasilnya.\n\n$text")
        } catch (e: kotlinx.coroutines.CancellationException) { throw e } catch (_: Exception) { return text }
        val out = raw.trim()
        return if (out.length in (text.length * 8 / 10)..(text.length * 13 / 10) && missingUserData(question, out).size < lost.size) out else text
    }

    private val RUPIAH = Regex("""Rp\s?\d{1,3}(?:\.\d{3})+(?:,\d+)?|Rp\s?\d+(?:,\d+)?""")
    private fun rupiahValue(s: String) = s.removePrefix("Rp").trim().replace(".", "").replace(',', '.').toDoubleOrNull()

    /**
     * Model ringan kadang menulis hasil antara di kalimat pembuka ("Total biaya … Rp562.500") padahal langkah terakhirnya
     * benar (Rp506.250). Bila nominal di pembuka sama dengan hasil langkah antara dan berbeda dari hasil langkah akhir
     * ("Total akhir", "Jadi", "Hasil akhir"), pembukanya disamakan dengan hasil akhir.
     */
    internal fun fixOpeningTotal(text: String): String {
        val paras = text.split(Regex("\n[ \t]*\n"))
        if (paras.size < 2) return text
        val opening = paras.first()
        val openAmounts = RUPIAH.findAll(opening).toList()
        if (openAmounts.size != 1) return text
        val lines = text.lines()
        val finalLine = lines.lastOrNull { Regex("""(?i)\b(total akhir|hasil akhir|jumlah akhir|jadi,? total|jadi\b|totalnya)\b""").containsMatchIn(it) && RUPIAH.containsMatchIn(it) } ?: return text
        if (finalLine.trim() == opening.trim()) return text
        val finalAmount = RUPIAH.findAll(finalLine).last().value
        val open = openAmounts.single().value
        if (rupiahValue(open) == rupiahValue(finalAmount)) return text
        // Nominal pembuka harus muncul sebagai hasil di langkah lain (bukan harga satuan dari pertanyaan)
        val asStep = lines.any { l -> l !== finalLine && l.trim() != opening.trim() && Regex("""(?i)(sama dengan|=|adalah|menjadi)\s*""" + Regex.escape(open) + """\s*[.,]?\s*$""").containsMatchIn(l.trim()) }
        if (!asStep) return text
        return text.replaceFirst(opening, opening.replace(open, finalAmount))
    }

    /** Hasil langkah melengkapi qaul pada jawaban terakhir (untuk laporan uji mutu). */
    @Volatile var lastQaulNote: String = ""

    /** Langkah pemeriksaan yang dilewati karena batas waktu (untuk laporan uji mutu). */
    @Volatile var lastSkipped: List<String> = emptyList()
    private const val SKIPPED_NOTE = "Catatan: server AI sedang lambat, sehingga ketepatan sebagian nukilan belum sempat dinilai. Periksa kembali rujukannya."

    /**
     * Revisi kadang masih menyisakan kurang dari dua qaul ulama padahal sumbernya sudah dibaca. Daripada menulis ulang seluruh
     * jawaban, hanya bagian yang kurang diminta; dipasang bila teks Arabnya benar-benar ada di halaman kitab itu.
     */
    private suspend fun addMissingQaul(context: Context, keys: Keys, text: String, prepared: Prepared?, onStage: (String) -> Unit, rejected: Set<String> = emptySet()): String {
        val p = prepared ?: return text
        if (!p.mode.religious) return text
        var out = text
        val startCount = qaulCount(text, p).first
        val notes = mutableListOf<String>()
        fun note() { lastQaulNote = "qaul tambahan: ${qaulCount(out, p).first - startCount} dipasang" + (if (notes.isEmpty()) "" else " (${notes.joinToString("; ")})") }
        lastQaulNote = ""
        // Kesempatan yang berakhir tanpa pilihan: berikutnya kalimat lain dari halaman yang sama yang ditawarkan
        var round = 0
        // Tiga kesempatan: pilihan model ringan kadang tanpa JSON atau salah nomor
        for (attempt in 0..2) {
            val (have, pool) = qaulCount(out, p)
            // Ulama yang disebut di pertanyaan ("menurut Imam al-Ghazali") tetapi kitabnya yang sudah dibaca belum dinukil
            val author = namedAuthor(p.sourceTexts.firstOrNull().orEmpty())
            val hadith = p.kitab.filter { it.isHadith }.map { it.url }.toSet()
            val quotes = PenaAiSources.arabicQuotes(out, max = 40)
            val unusedAll = p.labeled.filter { (label, s) -> !label.startsWith("H") && s.url !in hadith && s.citation !in rejected && quotes.none { PenaAiSources.locate(s.text, it) != null } }.values
            val authorMissing = author != null && !out.contains(author) && unusedAll.any { author in it.citation }
            val need = maxOf(minOf(maxOf(p.minQaul, MIN_QAUL), pool) - have, if (authorMissing) 1 else 0)
            if (need <= 0) { if (attempt > 0) note(); return out }
            val unused = (if (authorMissing) unusedAll.filter { author!! in it.citation } else unusedAll).take(8)
            // Nomor → (sumber, kalimat). Model hanya memilih nomor, jadi teks Arabnya pasti persis seperti di kitab.
            val options = unused.flatMap { s -> optionWindow(PenaAiSources.sentences(s.text).filter { PenaAiSources.matchAyah(context, it).let { match -> match.checked && match.ref == null } }, round).map { s to it } }
            if (options.isEmpty()) { notes += "tidak ada kalimat kitab yang bisa dipilih"; note(); return out }
            onStage("Melengkapi nukilan qaul ulama…")
            val rows = try {
                val raw = generate(context, keys, buildString {
                    appendLine("Jawaban di bawah masih kurang $need nukilan ulama. Dari daftar kalimat bernomor, pilih ${need + 1} kalimat yang paling menjelaskan pertanyaannya, masing-masing dari kitab yang berbeda.")
                    appendLine("Balas HANYA JSON: {\"pilihan\": [{\"no\": 12, \"awal\": \"empat kata Arab pertama kalimat nomor itu, disalin persis\", \"pengantar\": \"satu kalimat berbahasa ${p.bahasa} yang menyebut ulama atau kitabnya (huruf Latin) dan diakhiri titik dua\", \"artinya\": \"terjemahan lengkap kalimat Arab itu dalam bahasa ${p.bahasa}\"}]}")
                    appendLine("Jangan memilih kalimat yang hanya judul, sanad, potongan ayat, atau tidak membahas pertanyaannya. Urutkan dari yang paling tepat. Bila pertanyaannya menyebut seorang ulama, dahulukan kitab ulama itu. " +
                        (if (round == 0) "Bila benar-benar tidak ada yang cocok, kosongkan daftarnya."
                        else "Kalimat yang menerangkan salah satu bagian atau istilah dari pertanyaan sudah cukup; tidak perlu menjawab seluruhnya. Kosongkan daftarnya hanya bila semua kalimat membahas tema lain."))
                    appendLine("\nPERTANYAAN: ${p.sourceTexts.firstOrNull().orEmpty().take(800)}")
                    appendLine("\nJAWABAN SAAT INI:\n${out.take(2500)}\n\nKALIMAT:")
                    var last: PenaAiSources.Labeled? = null
                    options.forEachIndexed { i, (s, t) ->
                        if (s != last) { appendLine(s.citation); last = s }
                        appendLine("${i + 1}. $t")
                    }
                }, json = true)
                JSONArray(PenaEvidence.looseRows(raw, "pilihan"))
            } catch (e: kotlinx.coroutines.CancellationException) { throw e } catch (e: Exception) { notes += "AI gagal memilih (${e.javaClass.simpleName})"; null } ?: continue
            // Pilihan yang ternyata tidak cocok dilewati; kesempatan kedua memakai kalimat lain
            val before = out
            out = insertChosen(out, options, rows, need)
            if (out == before && rows.length() == 0) round++
            if (out == before) notes += "${rows.length()} pilihan AI tidak lolos (" + lastInsertReasons.groupingBy { it }.eachCount().entries.joinToString(", ") { "${it.key} ${it.value}" }.ifEmpty { "daftar kosong" } + ")"
        }
        note()
        return out
    }

    /** Sembilan kalimat per halaman; kesempatan berikutnya sembilan kalimat sesudahnya, dan kembali ke awal bila halamannya habis. */
    internal fun optionWindow(sentences: List<String>, round: Int, size: Int = 9): List<String> =
        sentences.drop(round * size).take(size).ifEmpty { sentences.take(size) }

    /**
     * Judul bab yang ikut tersalin di atas nukilan ("كتاب بيان أحكام الصيام" lalu penjelasannya): judulnya dibuang, nukilannya tetap,
     * dan kalimat judul di awal terjemahnya ikut dibuang.
     */
    internal fun dropQuoteHeadings(text: String): String {
        val lines = text.lines().toMutableList()
        var i = 0
        while (i < lines.size) {
            val t = lines[i].trim()
            val next = (i + 1 until lines.size).firstOrNull { lines[it].isNotBlank() }
            if (next != null && isArabicLine(t) && !isCitation(t) && t.split(Regex("\\s+")).size <= 8 && PenaAiSources.isHeading(t)) {
                val body = lines[next].trim()
                if (isArabicLine(body) && !isCitation(body) && !PenaAiSources.isHeading(body) && body.split(Regex("\\s+")).size >= 8) {
                    val meaning = (next + 1 until minOf(next + 8, lines.size)).firstOrNull { MEANING_LABEL.containsMatchIn(lines[it]) }
                    if (meaning != null) lines[meaning] = lines[meaning].replace(HEADING_MEANING, "$1")
                    repeat(next - i) { lines.removeAt(i) }
                    continue
                }
            }
            i++
        }
        return lines.joinToString("\n")
    }
    private val MEANING_LABEL = Regex("""^\s*(?:Artinya|Tegesipun|Tegese|Meaning|Translation):""")
    private val HEADING_MEANING = Regex("""^(\s*\p{L}+:\s*)(?:The (?:book|chapter|section)|Kitab|Bab|Pasal|Fasal)\b[^.:;]{0,90}[.:]\s+(?=\S)""", RegexOption.IGNORE_CASE)

    private val AUTHORS = listOf(
        Regex("""(?i)\bal-?\s?gh?az[aā]l[iī]""") to "الغزالي",
        Regex("""(?i)\b(an-?|al-?)?\s?naw[aā]w[iī]""") to "النووي",
        Regex("""(?i)\b(as-?|al-?)?\s?suy[uū]th?[iī]""") to "السيوطي",
        Regex("""(?i)\b(al-?)?\s?qurth?ub[iī]""") to "القرطبي",
        Regex("""(?i)\bibnu?\s+hajar\s+(al-?)?\s?haitam[iī]""") to "الهيتمي",
        Regex("""(?i)\bibnu?\s+hajar\s+(al-?)?\s?(asqal[aā]n[iī]|'asqal[aā]n[iī])""") to "العسقلاني",
        Regex("""(?i)\b(az-?|al-?)?\s?zab[iī]d[iī]""") to "الزبيدي",
        Regex("""(?i)\b(ar-?|al-?)?\s?r[aā]z[iī]\b""") to "الرازي",
        Regex("""(?i)\b(al-?)?\s?qusyair[iī]""") to "القشيري",
        Regex("""(?i)\b(al-?)?\s?haddad\b""") to "الحداد",
    )

    /** Nama Arab ulama yang disebut di pertanyaan, bila termasuk yang dikenal (untuk mendahulukan kitabnya). */
    internal fun namedAuthor(question: String): String? = AUTHORS.firstOrNull { it.first.containsMatchIn(question) }?.second

    /** Pasang pilihan model: satu kalimat per sumber, paling banyak [need]. Pilihan yang tidak lengkap dilewati. */
    /** Alasan pilihan qaul ditolak pada pemanggilan [insertChosen] terakhir (untuk laporan uji mutu). */
    @Volatile internal var lastInsertReasons: List<String> = emptyList()

    internal fun insertChosen(text: String, options: List<Pair<PenaAiSources.Labeled, String>>, rows: JSONArray, need: Int): String {
        val used = mutableSetOf<String>()
        val reasons = mutableListOf<String>()
        fun letters(t: String) = PenaAiSources.normalizeArabic(t).replace(Regex("""[^\p{L}\s]"""), " ").replace(Regex("\\s+"), " ").trim()
        // Kata Arab di pengantar atau terjemah (judul kitab, istilah) dibuang; kalimat Latinnya tetap dipakai
        fun latinOnly(t: String) = t.replace(Regex("""[\u0600-\u06FF]+"""), " ").replace(Regex("""\(\s*\)"""), " ").replace(Regex("\\s+"), " ").trim()
        val blocks = (0 until rows.length()).mapNotNull { i ->
            val o = rows.optJSONObject(i) ?: return@mapNotNull null
            // Model ringan kadang salah nomor: terjemahnya milik kalimat lain. Kata awalnya harus cocok dengan kalimat yang dipasang.
            val words = letters(o.optString("awal")).split(' ').filter { it.isNotEmpty() }.take(4)
            if (words.size < 2) { reasons += "kata awal kosong"; return@mapNotNull null }
            fun fits(t: String, n: Int) = letters(t).startsWith(words.take(n).joinToString(" "))
            // Kata keempat sering salah salin; untuk nomor yang ditunjuk model cukup tiga (atau dua) kata awal yang cocok
            val byNo = options.getOrNull(o.optInt("no") - 1)
            val pick = byNo?.takeIf { fits(it.second, words.size) }
                ?: options.singleOrNull { fits(it.second, words.size) }
                // Kata keempat salah salin: cukup tiga kata awal, asal tidak ada kalimat lain yang juga cocok dengan tiga kata itu.
                // (Dua kata seperti «نعم إن» terlalu umum: pernah memasang terjemah dan nama kitab milik kalimat lain.)
                ?: byNo?.takeIf { words.size >= 3 && fits(it.second, 3) && options.count { o2 -> fits(o2.second, 3) } == 1 }
            if (pick == null) { reasons += "nomor/kata awal tidak cocok"; return@mapNotNull null }
            val (src, arabic) = pick
            val intro = latinOnly(o.optString("pengantar").replace('\n', ' ')).ifBlank { "Disebutkan dalam kitab berikut:" }
                .let { if (it.length < 10) "Disebutkan dalam kitab berikut:" else it }
            val meaning = latinOnly(o.optString("artinya").replace('\n', ' ').trim().removePrefix("Artinya:"))
            if (meaning.length < 15) { reasons += "terjemah kosong"; return@mapNotNull null }
            if (!used.add(src.citation)) { reasons += "kitab yang sama"; return@mapNotNull null }
            "${intro.trimEnd('.', ':', ' ')}:\n\n" + PenaAiSources.placeCitation(arabic, meaning, src.citation)
        }.take(need)
        lastInsertReasons = reasons
        return if (blocks.isEmpty()) text else insertAfterQuotes(text, blocks.joinToString("\n\n"))
    }

    /** Sisipkan [block] sesudah nukilan terakhir (bukan di ujung, agar penutup dan salam tetap di akhir). */
    internal fun insertAfterQuotes(text: String, block: String): String {
        val lines = text.lines()
        val last = lines.indexOfLast { l -> val t = l.trim()
            t.startsWith("Artinya:") || t.startsWith("{{AYAT") || (t.startsWith("(") && t.endsWith(")") && t.length > 12) }
        // Khutbah tanpa nukilan: sebelum penutup khutbah pertama, bukan sesudah judul
        val closing = lines.indexOfFirst { it.trim().startsWith("{{KHUTBAH PENUTUP I}}") }
        val at = if (last >= 0) last + 1 else if (closing >= 0) closing else lines.indexOfFirst { it.isBlank() }.let { if (it < 0) lines.size else it }
        return (lines.take(at) + listOf("", block.trim(), "") + lines.drop(at)).joinToString("\n").replace(Regex("\n{3,}"), "\n\n").trim()
    }

    const val BUSY_NOTE = "Catatan: situs kitab sedang membatasi permintaan, jadi rujukan kitab untuk jawaban ini belum lengkap. Coba tanyakan lagi beberapa menit lagi."
    /** Istirahat Turath yang masih layak ditunggu di tengah pertanyaan. */

    private fun isCitation(t: String) = t.startsWith("(") && t.endsWith(")") && t.length > 12
    private fun isArabicLine(t: String) = t.count { it in '\u0600'..'\u06FF' } * 2 > t.count { it.isLetter() } && t.any { it in '\u0621'..'\u064A' }

    /** "Artinya:" yang kutipan Arabnya sudah tidak ada dibuang, beserta kalimat pengantarnya yang menggantung ("… melalui sabdanya:"). */
    internal fun dropOrphans(text: String): String {
        val out = mutableListOf<String>()
        for (line in text.lines()) {
            if (line.trim().startsWith("Artinya:")) {
                val i = out.indexOfLast { it.isNotBlank() }
                val before = out.getOrNull(i)?.trim().orEmpty()
                if (!isCitation(before) && !isArabicLine(before) && !PenaAiSources.AYAT_TAG.matches(before)) {
                    if (before.endsWith(":") && !before.startsWith("{{")) while (out.size > i) out.removeAt(out.lastIndex)
                    continue
                }
            }
            out += line
        }
        return out.joinToString("\n").replace(Regex("\n{3,}"), "\n\n").trim()
    }

    /** Kutipan Arab yang ditulis AI tanpa penanda (jadi tanpa rujukan) diberi rujukan dari halaman sumbernya. */
    internal fun addCitations(text: String, labeled: Map<String, PenaAiSources.Labeled>): String {
        if (labeled.isEmpty()) return text
        val lines = text.lines()
        val out = mutableListOf<String>()
        var i = 0
        while (i < lines.size) {
            val t = lines[i].trim()
            val next = (i + 1 until lines.size).firstOrNull { lines[it].isNotBlank() }
            if (isArabicLine(t) && !isCitation(t) && next != null && lines[next].trim().startsWith("Artinya:")) {
                val after = (next + 1 until lines.size).firstOrNull { lines[it].isNotBlank() }?.let { lines[it].trim() }.orEmpty()
                val src = if (isCitation(after)) null else labeled.values.firstOrNull { PenaAiSources.locate(it.text, t) != null }
                if (src != null) {
                    out += PenaAiSources.placeCitation(t, lines[next].trim().removePrefix("Artinya:").trim(), src.citation)
                    i = next + 1; continue
                }
            }
            out += lines[i]; i++
        }
        return out.joinToString("\n")
    }

    private val GLUED_ARABIC = Regex("""([A-Za-z]['’]?)([\u0621-\u064A]{1,4})(?![\u0621-\u064A])""")
    private val TRANSLIT = mapOf('ا' to "a", 'ن' to "n", 'ل' to "l", 'م' to "m", 'ه' to "h", 'ة' to "h", 'ي' to "i", 'و' to "u", 'ر' to "r", 'ب' to "b", 'ت' to "t", 'د' to "d", 'س' to "s", 'ك' to "k", 'ع' to "'", 'ف' to "f", 'ق' to "q")
    private fun transliterate(arabic: String) = arabic.map { TRANSLIT[it] ?: "" }.joinToString("")

    /** Catatan aplikasi mengikuti bahasa jawaban (jawaban berbahasa Inggris tidak ditutup catatan berbahasa Indonesia). */
    internal fun localizedNotes(text: String, bahasa: String): String {
        val map = when (bahasa) {
            PenaBahasa.INGGRIS -> mapOf(
                RULING_NOTE to "Note: this legal conclusion could not yet be fully matched with the passages of the references that were checked. For a practical decision, please confirm with a local kiai or bahtsul masail institution.",
                UNCHECKED_NOTE to "Note: some quotations were withheld because matching them with their sources has not finished.",
                SKIPPED_NOTE to "Note: the AI server is slow, so the accuracy of some quotations could not be assessed yet. Please check the references again.",
                BUSY_NOTE to "Note: the book sites are limiting requests, so the book references for this answer are incomplete. Please ask again in a few minutes.")
            PenaBahasa.JAWA -> mapOf(
                RULING_NOTE to "Cathetan: dudutan hukum menika dereng sedaya saged dipuncocogaken kaliyan pethikan rujukan ingkang dipunpriksa. Kangge kaputusan ingkang praktis, mangga dipunpastekaken dhumateng kiai utawi lembaga bahtsul masail ing papan panjenengan.",
                UNCHECKED_NOTE to "Cathetan: sawetawis kutipan dipunendhegaken amargi pencocokan sumberipun dereng rampung.",
                SKIPPED_NOTE to "Cathetan: server AI saweg alon, saengga leresipun sawetawis nukilan dereng sempat dipunbiji. Mangga rujukanipun dipunpriksa malih.",
                BUSY_NOTE to "Cathetan: situs kitab saweg mbatesi panyuwunan, saengga rujukan kitab kangge wangsulan menika dereng jangkep. Mangga dipuntakenaken malih sawetawis menit malih.")
            else -> return text
        }
        return map.entries.fold(text) { t, (id, local) -> t.replace(id, local) }
    }

    /** Jawaban umum (bukan keagamaan): ayat, kutipan Arab, rujukan, dan terjemahnya tidak dipasang. */
    internal fun withoutDalil(text: String): String {
        val lines = text.lines()
        val out = mutableListOf<String>()
        for (raw in lines) {
            val t = raw.trim()
            if (PenaAiSources.AYAT_TAG.containsMatchIn(t) && PenaAiSources.AYAT_TAG.replace(t, "").isBlank()) continue
            if (isArabicLine(t) || isCitation(t) && t.any { it in '\u0621'..'\u064A' }) continue
            if (QUOTE_TRANSLATION.containsMatchIn(t)) continue
            out += raw
        }
        // Pengantar yang tinggal (diakhiri titik dua) sebelum baris kosong terakhir ikut dibuang oleh cleanProse
        return out.joinToString("\n").replace(Regex("\n{3,}"), "\n\n").trim()
    }

    internal val TERMINAL = setOf('.', '!', '?', ':', ';', ')', ']', '"', '”', '»', '…', '\'', '’')
    private val SEPARATOR = Regex("""^[ \t]*(?:[*_\-=~•·][ \t]*){3,}$""")
    private val NO_UMLAUT = setOf(PenaBahasa.ID, PenaBahasa.JAWA, PenaBahasa.INGGRIS, "Sunda", "Melayu")
    private val FOREIGN_LETTER = Regex("""[äöüßÄÖÜẞ]""")
    private val LEFT_MARKER = Regex("""\{\{\s*(?:NUKIL|KHUTBA|[KTHP]\d)|^\s*\{\{(?!\s*AYAT)[^{}]*\}\}\s*$""")
    private val QUOTE_TRANSLATION = Regex("""^(?:Artinya|Tegesipun|Meaning|Terjemah(?:an)?):""")
    internal val LIST_ITEM = Regex("""^(?:\d{1,2}[.)]|[a-z][.)]|•)\s""")

    /**
     * Pembersihan akhir prosa (tanpa memanggil AI):
     * - baris pemisah markdown ("***", "---") dibuang;
     * - kalimat Latin yang menyebut tokoh terlarang (Wahabi, Asy-Syaukani, …) dibuang, sesuai aturan sumber;
     * - "Artinya: … .Artinya: …" yang terulang dalam satu baris dirapikan menjadi satu;
     * - kata berhuruf Jerman/asing (ä ö ü ß) yang nyelonong ke jawaban bahasa Indonesia/Jawa dibuang;
     * - paragraf penutup yang terpotong di tengah kalimat dipangkas sampai akhir kalimat terakhir yang utuh.
     */
    private val LEADING_DOTS = Regex("""^[\s\u0640]*[.…]{3,}[\s.…\u0640]*""")
    /** "Subhānahu wa Ta‘ālākanthi": spasi sesudah pujian hilang. */
    private val GLUED_TAALA = Regex("""([Tt]a[‘’'ʿ]ālā)(?=\p{Ll}{3,})(?!nipun|nya)""")

    internal fun cleanProse(text: String, bahasa: String = PenaBahasa.ID): String {
        val latinScript = !PenaBahasa.arabicScript(bahasa)
        val out = text.lines().mapNotNull { raw ->
            if (SEPARATOR.matches(raw)) return@mapNotNull ""
            val line = raw.trimEnd()
            val t = line.trim()
            // Deretan titik dan garis pemisah matan-syarah dari halaman kitab di awal nukilan
            if (isArabicLine(t) && !isCitation(t)) return@mapNotNull line.replace(LEADING_DOTS, "")
            if (t.isEmpty() || isCitation(t) || t.startsWith("{{")) return@mapNotNull line
            var l = line
            l = l.replace(GLUED_TAALA, "$1 ")
            // Terjemah ganda dalam satu baris: pakai bagian terakhir (yang lengkap)
            if (t.startsWith("Artinya:")) {
                val again = l.indexOf("Artinya:", l.indexOf("Artinya:") + 8)
                if (again > 0) l = l.substring(0, l.indexOf("Artinya:")) + l.substring(again)
            }
            if (PenaAiPiss.bannedLatin(l)) {
                val kept = l.split(Regex("""(?<=[.!?])\s+""")).filterNot { PenaAiPiss.bannedLatin(it) }.joinToString(" ").trimEnd()
                if (kept.isBlank()) return@mapNotNull null
                l = kept
            }
            if (latinScript) l = GLUED_ARABIC.replace(l) { m -> m.groupValues[1] + transliterate(m.groupValues[2]) }
            // Kata Arab dalam kurung di kalimat Latin ("giliran (قسم)"): padanan Latinnya sudah ada
            if (latinScript) l = l.replace(Regex("""\s*\(\s*[\u0600-\u06FF][\u0600-\u06FF\s]*\)"""), "")
            if (bahasa in NO_UMLAUT && FOREIGN_LETTER.containsMatchIn(l)) {
                l = l.replace(Regex("""\s*\p{L}*[äöüßÄÖÜẞ]\p{L}*"""), "").replace(Regex("""\s+:"""), ":")
            }
            l
        }.toMutableList()
        // Penanda nukilan yang tidak terpasang ({{NUKIL P1|terjemah Indonesia}}) dibuang beserta pengantarnya
        run {
            var i = 0
            while (i < out.size) {
                if (LEFT_MARKER.containsMatchIn(out[i])) {
                    out.removeAt(i)
                    val prev = (i - 1 downTo 0).firstOrNull { out[it].isNotBlank() }
                    if (prev != null && out[prev].trim().endsWith(":") && !isArabicLine(out[prev].trim())) { out.removeAt(prev); i = prev } 
                    continue
                }
                i++
            }
        }
        // Judul pendek berhuruf Arab ("فصل", "القضاء والقدر") yang berdiri sendiri di atas kutipan
        run {
            val keep = BooleanArray(out.size) { true }
            for (i in out.indices) {
                val t = out[i].trim()
                if (!isArabicLine(t) || isCitation(t) || t.split(Regex("\\s+")).size > 3) continue
                val next = (i + 1 until out.size).firstOrNull { out[it].isNotBlank() }?.let { out[it].trim() } ?: continue
                if (isArabicLine(next) && !isCitation(next)) keep[i] = false
            }
            val kept = out.filterIndexed { i, _ -> keep[i] }
            out.clear(); out.addAll(kept)
        }
        // Baris rujukan "( … )" yang tidak didahului kutipan Arab atau terjemahnya adalah sisa nukilan yang dibuang
        run {
            val keep = BooleanArray(out.size) { true }
            for (i in out.indices) {
                val t = out[i].trim()
                if (!isCitation(t)) continue
                val prev = (i - 1 downTo 0).firstOrNull { out[it].isNotBlank() }?.let { out[it].trim() }.orEmpty()
                if (!isArabicLine(prev) && !QUOTE_TRANSLATION.containsMatchIn(prev)) keep[i] = false
            }
            val kept = out.filterIndexed { i, _ -> keep[i] }
            out.clear(); out.addAll(kept)
        }
        // Pengantar beruntun ("… sebagai berikut:" lalu "Mengenai niat …:") yang kehilangan nukilannya: yang tertinggal hanya pengantar terakhir
        run {
            val keep = BooleanArray(out.size) { true }
            for (i in out.indices) {
                val t = out[i].trim()
                if (!t.endsWith(":") || isArabicLine(t) || LIST_ITEM.containsMatchIn(t) || t.length < 25) continue
                val next = (i + 1 until out.size).firstOrNull { out[it].isNotBlank() }?.let { out[it].trim() } ?: continue
                if (next.endsWith(":") && !isArabicLine(next) && !LIST_ITEM.containsMatchIn(next) && !next.startsWith("{{") && next.length >= 25) keep[i] = false
            }
            val kept = out.filterIndexed { i, _ -> keep[i] }
            out.clear(); out.addAll(kept)
        }
        // Paragraf terakhir terpotong ("… penjelasan para")
        val last = out.indexOfLast { it.isNotBlank() }
        if (last >= 0) {
            val t = out[last].trim()
            val prose = !isArabicLine(t) && !isCitation(t) && !t.startsWith("{{") && !LIST_ITEM.containsMatchIn(t)
            if (prose && t.length >= 60 && t.last() !in TERMINAL && !t.last().isDigit()) {
                val cut = Regex("""[.!?…](?=\s)""").findAll(t).lastOrNull()?.range?.last
                if (cut != null) out[last] = out[last].substring(0, out[last].indexOf(t) + cut + 1) else out.removeAt(last)
            }
        }
        return out.joinToString("\n").replace(Regex("\n{3,}"), "\n\n").trim()
    }

    /** Rapikan sisa tanda tulis model: tanda miring dan tebal, penanda ayat di tengah kalimat, dan potongan kata yang menempel pada penanda. */
    internal fun tidyFormat(text: String): String {
        val plain = text.replace(Regex("""(?<![\p{L}\p{N}*])\*{1,2}(?=\S)([^*\n]{1,160}?)(?<=\S)\*{1,2}(?![\p{L}\p{N}*])"""), "$1")
            .replace(Regex("""(?m)^\p{L}{1,4}(?=\{\{\s*AYAT)"""), "")
            // Kurung berisi potongan kata Arab yang terputus di depan penanda ("penyerahan diri (تَف{{AYAT 2:156}}"): kalimatnya ditutup
            .replace(Regex("""(\S?)[ \t]*\([ \t]*[\u0600-\u06FF]{0,15}[ \t]*(?=\{\{\s*AYAT)""")) { m ->
                val before = m.groupValues[1]
                if (before.isEmpty()) "" else before + (if (before[0].isLetterOrDigit()) "." else "") + "\n\n"
            }
            // Butir "- …" menjadi "• …"; bintang catatan di tengah teks Arab kitab dibuang
            .replace(Regex("""(?m)^([ \t]*)[-*] (?=[^\s\u0600-\u06FF])"""), "$1• ")
            .replace(Regex("""(?m)^[ \t]*[-*] (?=[\u0600-\u06FF])"""), "")
            .replace(Regex("""(?<=[\u0600-\u06FF]) \* (?=[\u0600-\u06FF])"""), " ")
            .replace(Regex("""(?i)\b(?:Imam|Syekh|Syaikh)\s+(?:al-)?Jal[aā]lain\b"""), "Imam al-Mahalli dan Imam as-Suyuthi")
            .replace(Regex("""\{\{[^{}\n]*$"""), "").trimEnd()
        if ("{{" !in plain) return plain
        val own = plain.lines().map { it.trim() }.filter { PenaAiSources.AYAT_TAG.matches(it) }.toSet()
        return plain.lines().joinToString("\n") { line ->
            val tags = PenaAiSources.AYAT_TAG.findAll(line).toList()
            val lastTag = tags.lastOrNull() ?: return@joinToString line
            // Kalimat masih berlanjut sesudah penanda ("Ayat {{AYAT 94:5}} dan … merupakan janji"): di kalimat cukup nama ayatnya,
            // teks ayatnya dipasang utuh di bawah paragraf itu
            if (Regex("""\p{L}{2,}""").findAll(line.substring(lastTag.range.last + 1)).count() < 2) {
                // Ayat yang sama sudah tampil di barisnya sendiri: di ujung kalimat cukup rujukannya
                if (line.trim() in own || tags.none { it.value in own }) return@joinToString line
                return@joinToString PenaAiSources.AYAT_TAG.replace(line) { m ->
                    if (m.value in own) PenaAiSources.parseRef(m.groupValues[1])?.let { "(${it.label})" } ?: m.value else m.value
                }
            }
            val named = PenaAiSources.AYAT_TAG.replace(line) { m -> PenaAiSources.parseRef(m.groupValues[1])?.label ?: m.value }
            (listOf(named) + tags.map { it.value }.distinct().filter { it !in own }.flatMap { listOf("", it) }).joinToString("\n")
        }
    }

    private suspend fun verifyQuotesAndRevise(
        context: Context, keys: Keys, history: List<Message>, rawAnswer: String, prepared: Prepared?,
        onStage: (String) -> Unit, onText: (String) -> Unit, system: String?
    ): Pair<String, Prepared?> {
        fun settle(r: Review, p: Prepared?): Pair<String, Prepared?> {
            val removed = r.missing + r.unavailable + r.verses.map { it.first }
            var text = if (PenaBahasa.arabicScript(p?.bahasa ?: PenaBahasa.ID))
                PenaBahasa.dropSentences(r.text, removed)
            else dropQuotes(r.text, removed)
            if (r.unavailable.isNotEmpty()) text = "$text\n\n$UNCHECKED_NOTE"
            return text to p.withKitab(r.found)
        }
        onStage("Memeriksa kutipan di kitab…")
        val first = try {
            review(context, rawAnswer, prepared)
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (_: Exception) {
            val text = if (prepared?.mode?.religious != false) prosePreview(rawAnswer, complete = true) else rawAnswer
            return "$text\n\n$UNCHECKED_NOTE".trim() to null
        }
        val sources = prepared.withKitab(first.found)
        if (first.accepted || first.problems == 0) return settle(first, prepared)
        // Menulis ulang seluruh jawaban itu lambat. Nukilan yang tidak ditemukan cukup dibuang, dan kekurangannya dilengkapi
        // satu per satu (addMissingQaul). Tulis ulang hanya bila susunannya memang rusak atau banyak nukilan yang diminta belum ada.
        val rewrite = first.verses.isNotEmpty() || first.structure.isNotEmpty() || first.needed > MIN_QAUL || PenaBahasa.arabicScript(prepared?.bahasa ?: PenaBahasa.ID)
        if (!rewrite) return settle(first, prepared)
        onStage(when {
            first.verses.isNotEmpty() -> "Membetulkan nukilan yang ternyata ayat…"
            first.missing.isNotEmpty() -> "Mengganti kutipan yang tidak ditemukan…"
            first.duplicate -> "Merapikan rujukan ganda…"
            else -> "Melengkapi nukilan qaul ulama…"
        })
        val instruction = revisionPrompt(first.missing, first.needed > 0, first.additionalSources.take(6),
            first.needed, first.verses, prepared?.bahasa ?: PenaBahasa.ID) + if (first.duplicate) "\nHapus rujukan manual yang mengulang sumber penanda." else "" +
            if (first.structure.isNotEmpty()) "\nNaskah khutbah belum lengkap. Tulis naskah UTUH dari judul sampai selesai, termasuk yang belum ada: ${first.structure.joinToString(", ")}." else ""
        val draft = StringBuilder()
        // Tulis ulang paling lama satu menit; lewat itu draf pertama yang sudah diperiksa dipakai
        val streamed = try {
            kotlinx.coroutines.withTimeoutOrNull(60_000L) {
                stream(context, keys, history + Message("model", rawAnswer) + Message("user", instruction), system = system)
                    .collect { draft.append(it); onText(draft.toString()) }
                true
            } ?: false
        } catch (e: kotlinx.coroutines.CancellationException) { throw e } catch (_: Exception) { false }
        if (!streamed || draft.length < rawAnswer.length / 3) return settle(first, prepared)
        onStage("Memeriksa ulang jawaban…")
        val second = try { review(context, draft.toString(), sources) }
            catch (e: kotlinx.coroutines.CancellationException) { throw e } catch (_: Exception) { null }
            ?: return settle(first, prepared)
        // Pakai draf yang masalahnya paling sedikit
        return if (second.problems <= first.problems) settle(second, sources) else settle(first, prepared)
    }

    private val ARABIC_LETTER = Regex("[\u0621-\u064A]")
    private val LATIN_WORD = Regex("""[A-Za-z]{2,}""")
    /** Huruf Arab dan Latin menempel dalam satu kata: tanda teks rusak dari model. */
    internal val BROKEN_WORD = Regex("""[A-Za-z]['’]?[\u0621-\u0652]|[\u0621-\u0652]['’]?[A-Za-z]""")

    /** Baris prosa Latin yang kemasukan kata Arab (di luar tanda petik dan penanda). */
    internal fun mixedLines(text: String): List<String> = text.lines().map { it.trim() }.filter { l ->
        val bare = l.replace(Regex("""\{\{[^}]*\}\}"""), "").replace(Regex("""["“«][^"”»]{0,80}["”»]"""), "")
        !l.startsWith("(") && (BROKEN_WORD.containsMatchIn(bare) ||
            (ARABIC_LETTER.findAll(bare).count() >= 3 && LATIN_WORD.findAll(bare).count() >= 3))
    }

    /** Buang kutipan Arab yang rusak (bercampur huruf Latin) beserta terjemahnya. */
    internal fun dropBrokenQuotes(text: String): String {
        val broken = mixedLines(text).filter { l -> l.firstOrNull(Char::isLetter)?.let { it in '\u0600'..'\u06FF' } == true }
        return dropQuotes(text, broken)
    }

    /** Kata Arab di tengah kalimat Indonesia diganti transliterasi Latin; hanya baris itu yang ditulis ulang. */
    /** Pasangan (baris lama, baris perbaikan) untuk kalimat Indonesia yang tercampur huruf Arab. */
    private suspend fun mixedFixes(context: Context, keys: Keys, out: String): List<Pair<String, String>> {
        val lines = mixedLines(withoutSources(out)).distinct().take(6)
        if (lines.isEmpty()) return emptyList()
        val fixed = try {
            val raw = generate(context, keys, "Perbaiki setiap kalimat di bawah tanpa mengganti bahasanya: ganti kata berhuruf Arab dengan transliterasi Latin atau artinya, dan betulkan kata yang rusak. " +
                "Jangan mengubah isi lain. Balas HANYA JSON {\"baris\": [\"…\"]} dengan jumlah dan urutan yang sama.\n" + JSONObject().put("baris", JSONArray(lines)), json = true)
            JSONObject(raw.substring(raw.indexOf('{'), raw.lastIndexOf('}') + 1)).getJSONArray("baris")
        } catch (e: kotlinx.coroutines.CancellationException) { throw e } catch (_: Exception) { return emptyList() }
        if (fixed.length() != lines.size) return emptyList()
        return lines.mapIndexedNotNull { i, old ->
            val new = fixed.optString(i).trim()
            if (new.isNotEmpty() && '\n' !in new && !ARABIC_LETTER.containsMatchIn(new) && new.length in (old.length * 6 / 10)..(old.length * 16 / 10)) old to new else null
        }
    }

    private fun Prepared?.withKitab(extra: List<PenaAiSources.KitabHit>): Prepared? {
        if (extra.isEmpty()) return this
        val base = this ?: Prepared("", emptyList(), emptyList(), emptyList())
        val merged = (base.kitab + extra).distinctBy { it.bookId to it.pageId }
        return base.copy(kitab = merged, sourceTexts = base.sourceTexts + extra.map { it.full })
    }

    /** Nukilan ditulis sebagai penanda; aplikasi memasang teks persis dari halaman kitab beserta rujukannya. */
    const val NUKIL_RULE = "CARA MENULIS NUKILAN (WAJIB): tulis setiap nukilan dari [T], [K], atau [H] sebagai SATU BARIS penanda: {{NUKIL K3|teks Arab yang disalin dari [K3]}} " +
        "(ganti K3 dengan label sumbernya). Aplikasi akan memasang teks Arab persis dari halaman kitab beserta rujukannya (nama kitab, pengarang, juz, halaman), " +
        "jadi JANGAN menulis rujukan sendiri untuk nukilan itu dan jangan menulis teks Arabnya di luar penanda. Penanda WAJIB memuat teks Arabnya sesudah tanda | — DILARANG menulis penanda kosong seperti {{H2}} atau {{NUKIL K3}}. Baris tepat sesudah penanda: Artinya: diikuti terjemahan dalam satu paragraf (kecuali jawabannya berbahasa Arab). Aplikasi menaruh rujukan setelah terjemahan. " +
        "Di kalimat pengantar boleh menyebut nama ulama/kitabnya dalam huruf Latin, sesuai label sumber yang dinukil."

    const val THIN_RULE = "PERHATIAN: rujukan kitab yang ditemukan untuk persoalan hukum ini BELUM MEMADAI. Jangan memastikan hukum dan jangan menukil kitab dari ingatan. " +
        "Sampaikan terus terang di awal jawaban bahwa rujukan yang memadai belum ditemukan, berikan penjelasan umum yang hati-hati berdasarkan sumber yang ada saja, " +
        "lalu sarankan menanyakan persoalan ini kepada kiai, LBM NU, atau KUA setempat."

    /** Kewajiban menyertakan teks Arab asli tafsir, ibarat kitab, dan qaul ulama dari sumber terverifikasi. */
    /** Batas bawah nukilan qaul ulama untuk setiap jawaban keagamaan. */
    const val MIN_QAUL = 2

    /** Petunjuk jumlah qaul untuk penulis jawaban: angka minimal, tidak membatasi. */
    internal const val EACH_DALIL_RULE = "Bila diminta dalil untuk setiap butir (misalnya sifat dua puluh), setiap butir mendapat penanda ayatnya sendiri yang memang memuat makna butir itu; jangan memakai satu ayat untuk banyak butir."

    internal fun qaulRule(min: Int) = "JUMLAH QAUL: nukil SEKURANGNYA $min qaul ulama dari kitab atau tafsir [K]/[T] yang BERBEDA (kitab hadis tidak dihitung). " +
        "Ini batas bawah, bukan batas atas: bila lebih banyak sumber yang benar-benar membahas persoalannya, nukil lebih banyak. Jangan menukil yang tidak relevan hanya untuk menambah jumlah."

    const val IBARAT_RULE = "NUKILAN QAUL ULAMA: wajib ada, dari minimal 2 kitab yang berbeda di SUMBER TERVERIFIKASI selama isinya membahas persoalan ini; bila yang tepat kurang dari 2, nukil yang tepat saja. Jawaban tidak boleh hanya berisi Al-Qur'an dan hadis, dan pendapat ulama tidak boleh hanya berupa kesimpulan tanpa teks Arabnya. " +
        "Tambah jumlahnya sesuai permintaan; bandingkan pendapat bila perbedaannya penting. " +
        "Bedakan ayat, matan hadis, dan penjelasan ulama. Salin bagian inti qaul persis dari sumber yang dibaca, terjemahkan, lalu jelaskan kaitannya. Ambil batas kutipan yang memuat hukum serta syarat yang diperlukan. Bila contoh dimulai dengan كقوله, sertakan klausa hukum sebelumnya dari halaman yang sama. Terjemahkan seluruh potongan yang tampil dan pisahkan tambahan konteks. Cantumkan satu rujukan per nukilan."

    const val SOURCES_HEADER = "Sumber yang dibaca Pena AI:"


    /** Tanpa daftar sumber (untuk Catatan): daftar sumber hanya tampil di obrolan Pena AI. */
    fun withoutSources(text: String): String {
        val i = text.indexOf(SOURCES_HEADER)
        return if (i < 0) text else text.substring(0, i).trimEnd()
    }

    data class SourceItem(val title: String, val detail: String, val url: String?, val arabic: Boolean)

    /** Daftar sumber di akhir jawaban → butir terpisah (judul Arab/Latin, juz & halaman, tautan). */
    fun parseSources(text: String): List<SourceItem> {
        val i = text.indexOf(SOURCES_HEADER)
        if (i < 0) return emptyList()
        return text.substring(i + SOURCES_HEADER.length).lines().map { it.trim() }
            .filter { it.startsWith("•") }.map { it.removePrefix("•").trim() }
            .mapNotNull { line ->
                if (line.isBlank()) return@mapNotNull null
                val cut = line.lastIndexOf(" — http")
                val url = if (cut >= 0) line.substring(cut + 3).trim() else null
                var cite = if (cut >= 0) line.substring(0, cut) else line
                val juz = Regex(""",\s*juz\s*([^,]+)""").find(cite)?.groupValues?.get(1)?.trim()
                val hlm = Regex(""",\s*hlm\.\s*([^,]+)""").find(cite)?.groupValues?.get(1)?.trim()
                val no = Regex(""",\s*no\.\s*(\d+)""").find(cite)?.groupValues?.get(1)
                cite = cite.replace(Regex(""",\s*no\.\s*\d+"""), "").replace(Regex(""",\s*juz\s*[^,]+"""), "").replace(Regex(""",\s*hlm\.\s*[^,]+"""), "").trim()
                val detail = listOfNotNull(juz?.let { "Juz $it" }, hlm?.let { "Hlm. $it" }, no?.let { "No. $it" }).joinToString(" · ")
                SourceItem(cite, detail, url ?: PenaAiSources.tafsirUrlFromTitle(cite), cite.contains(Regex("[\u0600-\u06FF]")))
            }
    }

    /** Pastikan semua ayat bertanda di jawaban sudah dimuat dari mushaf (untuk ditampilkan/diekspor). */
    suspend fun loadVerses(context: Context, text: String) {
        PenaAiSources.refsIn(text).forEach { r -> runCatching { PenaAiSources.verse(context, r) } }
    }

    /** Tahap 3 (setelah jawaban selesai): tambahkan daftar sumber yang dibaca. */
    fun finalize(answer: String, prepared: Prepared?): String {
        val bahasa = prepared?.bahasa ?: PenaBahasa.ID
        val tidied = cleanProse(fixOpeningTotal(tidyFormat(PenaKhutbah.expand(answer)).trimEnd()), bahasa)
        val religious = prepared?.mode?.religious == true && prepared.mode != Mode.KHUTBAH
        val general = prepared?.mode in setOf(Mode.UMUM, Mode.NASKAH, Mode.LAPKIN)
        val tidiedNotes = localizedNotes(tidied, bahasa)
        val plain = if (general) withoutDalil(tidiedNotes) else if (religious && !PenaBahasa.arabicScript(bahasa)) dropQuoteHeadings(tidiedNotes) else tidiedNotes
        val marked = cleanProse(PenaBahasa.localize(if (religious) addCitations(dropOrphans(plain), prepared!!.labeled) else plain, bahasa), bahasa) +
            (if (prepared?.busy == true) "\n\n$BUSY_NOTE" else "")
        val p = prepared ?: return marked
        if (p.kitab.isEmpty() && p.tafsirUsed.isEmpty() && p.piss.isEmpty() && p.nuTopic.isBlank()) return marked
        return buildString {
            append(marked)
            append("\n\n").append(SOURCES_HEADER)
            p.piss.forEach { append("\n• ").append(it.source) }
            p.tafsirUsed.forEach { append("\n• ").append(it) }
            p.kitab.forEach { k -> append("\n• ").append(k.citation).append(" — ").append(k.url) }
            PenaAiNuOnline.sourceLine(p.nuTopic)?.let { append("\n• ").append(it) }
        }
    }

    // ---------- Riwayat obrolan ----------

    data class Conversation(val id: String, val title: String, val updatedAt: Long, val messages: List<Message>)

    object Store {
        private const val FILE = "pena_ai_obrolan.json"
        private const val MAX_CONVERSATIONS = 50
        private const val MAX_MESSAGES = 200

        private fun file(context: Context) = File(context.filesDir, FILE)

        @Synchronized
        fun all(context: Context): List<Conversation> = runCatching {
            val arr = JSONArray(file(context).takeIf { it.exists() }?.readText() ?: "[]")
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                val ms = o.getJSONArray("messages")
                Conversation(
                    o.getString("id"), o.optString("title"), o.optLong("updatedAt"),
                    (0 until ms.length()).map { j -> ms.getJSONObject(j).let { Message(it.getString("role"), it.getString("text")) } }
                )
            }.sortedByDescending { it.updatedAt }
        }.getOrDefault(emptyList())

        @Synchronized
        private fun write(context: Context, list: List<Conversation>) {
            val arr = JSONArray()
            list.sortedByDescending { it.updatedAt }.take(MAX_CONVERSATIONS).forEach { c ->
                val ms = JSONArray()
                c.messages.takeLast(MAX_MESSAGES).forEach { ms.put(JSONObject().put("role", it.role).put("text", it.text)) }
                arr.put(JSONObject().put("id", c.id).put("title", c.title).put("updatedAt", c.updatedAt).put("messages", ms))
            }
            val f = file(context)
            val tmp = File(f.parentFile, "$FILE.tmp")
            tmp.writeText(arr.toString())
            tmp.renameTo(f)
        }

        fun newId(): String = UUID.randomUUID().toString()

        fun titleFor(firstQuestion: String): String =
            firstQuestion.lineSequence().firstOrNull { it.isNotBlank() }.orEmpty().trim().let {
                if (it.length > 60) it.take(57).trimEnd() + "…" else it
            }.ifBlank { "Obrolan baru" }

        @Synchronized
        fun save(context: Context, conversation: Conversation) {
            if (conversation.messages.isEmpty()) return
            write(context, all(context).filterNot { it.id == conversation.id } + conversation)
        }

        @Synchronized
        fun delete(context: Context, id: String) = write(context, all(context).filterNot { it.id == id })

        @Synchronized
        fun clear(context: Context) = write(context, emptyList())
    }
}

package com.penagaya.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast

enum class NoteAiMode {
    PENDEK,
    SEDANG,
    PANJANG,
    RAPIKAN_TEKS
}

object AiHelper {

    /** Batas panjang prompt yang masih aman dimasukkan ke alamat web Gemini. */
    internal const val WEB_PROMPT_LIMIT = 1500

    /** Prompt yang disalin ke papan klip untuk Gemini web: jangan dikira jawaban Gemini saat kembali. */
    @Volatile var copiedPromptHash: Int = 0

    /** Aturan dalil & rujukan untuk naskah keagamaan (Pendek/Sedang/Panjang). */
    private val DALIL_RULES = """
        ATURAN DALIL & RUJUKAN (WAJIB, TIDAK BOLEH DILANGGAR):
        1. Setiap teks Arab yang dikutip WAJIB ditulis lengkap berharakat pada barisnya sendiri, lalu terjemahannya di baris berikutnya, lalu sumbernya. Ini berlaku untuk:
           - Ayat Al-Qur'an: sebutkan nama surah dan nomor ayat, contoh (QS. Al-Hadid [57]: 7). Teks Arab harus sesuai mushaf Rasm Utsmani.
           - Hadis: sebutkan perawi dan kitabnya saja, TANPA nomor hadis, contoh (HR. Muslim). Nomor hadis tidak dicantumkan karena tidak dapat dipastikan.
           - Ibarat/kutipan kitab-kitab mu'tabarah Ahlussunnah wal Jamaah (tafsir, syarah hadis, fikih mazhab empat, akidah Asy'ariyah-Maturidiyah, tasawuf, dll.): WAJIB menyertakan teks Arab aslinya (ibarat), bukan hanya terjemahan atau ringkasan. Sebutkan nama kitab dan pengarangnya saja, TANPA juz dan halaman, contoh (Imam An-Nawawi, Syarh Shahih Muslim).
           - Tafsir: setiap kali menyebut penafsiran seorang mufassir, WAJIB mengutip potongan teks Arab tafsirnya (hanya bagian intinya, 1-2 kalimat; jangan lebih), lalu terjemahan, lalu rujukan (mis. Tafsir Al-Jalalain, QS. Al-Baqarah [2]: 275).
           - Pendapat (qaul) ulama: setiap kali menyebut pendapat, penjelasan, atau fatwa seorang ulama, WAJIB mengutip ibarat Arab aslinya (hanya bagian intinya, 1-2 kalimat; jangan lebih), lalu terjemahan, lalu rujukan. DILARANG hanya menuliskan kesimpulan berbahasa Indonesia ("menurut Imam X, hukumnya ...") bila Anda yakin redaksi aslinya.
           - Bila redaksi Arab suatu pendapat tidak tersedia dan Anda tidak yakin redaksinya, jangan dinisbatkan seolah-olah kutipan; sampaikan sebagai uraian umum tanpa menyebutnya sebagai perkataan ulama tertentu.
        2. Rujukan WAJIB dari sumber kredibel Ahlussunnah wal Jamaah: Al-Qur'an, Kutubus Sittah dan kitab hadis mu'tabar, kitab tafsir mu'tabar (mis. Ath-Thabari, Al-Qurthubi, Ibnu Katsir, Al-Jalalain, Ar-Razi), serta ulama mazhab empat dan ulama Asy'ariyah-Maturidiyah (mis. Imam An-Nawawi, Ibnu Hajar Al-Asqalani, As-Suyuthi, Al-Ghazali, Wahbah Az-Zuhaili).
        3. DILARANG mengutip, merujuk, atau memakai penilaian (termasuk penilaian derajat hadis dan terjemahan) dari Ibnu Taimiyyah, Ibnu Qayyim Al-Jauziyyah, Muhammad Nashiruddin Al-Albani, Abdul Aziz bin Baz, Muhammad bin Abdul Wahhab, Muhammad bin Shalih Al-Utsaimin, Shalih Al-Fauzan, dan semua tokoh, lembaga, situs, atau penerbit yang terindikasi berafiliasi dengan kelompok Wahabi. Asy-Syaukani, Ibnu al-Wazir, dan Jamaluddin al-Qasimi juga tidak dipakai sebagai rujukan; Ibnu Rajab al-Hanbali tidak dipakai untuk akidah, dan Ibnu Hazm tidak dipakai untuk fikih. Jangan mengambil teks atau penjelasan dari situs yang terafiliasi Wahabi (mis. almanhaj.or.id, rumaysho.com, muslim.or.id, konsultasisyariah.com, islamqa.info, dorar.net, binbaz.org.sa). Untuk derajat hadis, gunakan penilaian ulama hadis mu'tabar seperti Imam At-Tirmidzi, Al-Hakim, An-Nawawi, Ibnu Hajar Al-Asqalani, atau As-Suyuthi.
        4. DILARANG KERAS mengarang, menebak, menyusun ulang, atau menggabungkan teks Arab rujukan: ayat Al-Qur'an, matan hadis, teks tafsir, ibarat kitab mu'tabar, maupun qaul ulama. Teks Arab hanya boleh ditulis bila Anda yakin itu redaksi asli dari kitabnya, huruf demi huruf. Jika ragu sedikit pun pada redaksi Arab, perawi, kitab, pengarang, atau nomor ayatnya, JANGAN cantumkan kutipan itu sama sekali (jangan pula menulis terjemahannya seolah-olah kutipan); pilih dalil lain yang pasti, atau sampaikan maknanya sebagai uraian sendiri tanpa menisbatkannya kepada kitab atau ulama tertentu.
        5. Jangan menisbatkan ayat Al-Qur'an sebagai perkataan ulama, dan jangan menisbatkan hadis kepada perawi atau kitab yang tidak meriwayatkannya.
        6. Kutipan Arab dibuat pendek dan terpisah: jangan mengutip satu paragraf atau halaman kitab secara utuh, dan jangan menulis beberapa kutipan Arab berturut-turut. Setiap kutipan langsung diikuti terjemahan, rujukan, dan penjelasan Anda sebelum masuk ke kutipan berikutnya. Ayat Al-Qur'an pun dikutip seperlunya (biasanya 1-2 ayat), tidak satu rangkaian panjang.
    """.trimIndent()

    /**
     * Jumlah qaul ulama minimal (batas bawah, sama dengan Pena AI: Pendek 2, Sedang 3, Panjang 4).
     * Tanpa aturan ini Gemini cenderung hanya memakai Al-Qur'an dan hadis.
     */
    internal fun qaulRule(min: Int) = """
        7. JUMLAH QAUL ULAMA (WAJIB): selain ayat dan hadis, nukil SEKURANGNYA $min qaul ulama atau penjelasan tafsir dari kitab mu'tabar Ahlussunnah wal Jamaah yang BERBEDA, masing-masing dengan ibarat Arab aslinya (inti 1-2 kalimat), terjemahan, dan rujukan (nama kitab dan pengarang). Ini batas bawah, bukan batas atas. Naskah yang hanya berisi ayat dan hadis tanpa qaul ulama TIDAK memenuhi permintaan. Pilih ulama dan kitab yang redaksinya benar-benar Anda yakini (mis. Tafsir Al-Jalalain, Syarh Shahih Muslim An-Nawawi, Fathul Bari, Ihya' 'Ulumiddin, Riyadhush Shalihin, Ta'limul Muta'allim, Al-Adzkar); bila ragu pada satu ibarat, ganti dengan ibarat lain yang pasti, jangan dikarang dan jangan dihilangkan.
    """.trimIndent()

    /** Versi untuk mode Rapikan Teks: tidak menambah dalil baru, hanya menjaga & melengkapi. */
    private val DALIL_RULES_RAPIKAN = """
        ATURAN TEKS ARAB & RUJUKAN (WAJIB):
        - Pertahankan seluruh teks Arab (ayat, hadis, kutipan kitab) apa adanya beserta harakatnya; jangan dihapus atau diubah.
        - Jika teks mengutip ayat, hadis, atau ibarat kitab mu'tabarah Ahlussunnah wal Jamaah hanya terjemahannya, lengkapi dengan teks Arab berharakat dan sumbernya (QS. Surah [no]: ayat / HR. Perawi, tanpa nomor hadis / Nama kitab dan pengarang, tanpa juz dan halaman), HANYA bila Anda yakin itu redaksi asli kitabnya. Jangan mengarang atau menyusun ulang teks Arab; bila ragu, biarkan terjemahannya apa adanya.
        - Jangan menambahkan rujukan baru dari Ibnu Taimiyyah, Ibnu Qayyim Al-Jauziyyah, Al-Albani, Bin Baz, Muhammad bin Abdul Wahhab, Al-Utsaimin, Al-Fauzan, atau tokoh, situs, maupun kelompok Wahabi mana pun.
    """.trimIndent()

    /** Sisipkan aturan tepat sebelum bagian topik/teks masukan (agar dibaca sebelum masukan). */
    private fun withRules(prompt: String, input: String, rules: String): String {
        val inputAt = prompt.lastIndexOf(input).takeIf { it >= 0 } ?: return "$prompt\n\n$rules"
        val headerAt = prompt.lastIndexOf("\n\n", inputAt).takeIf { it >= 0 } ?: return "$prompt\n\n$rules"
        return prompt.substring(0, headerAt) + "\n\n" + rules + prompt.substring(headerAt)
    }

    internal const val PROMPT_FILE = "Prompt-Penagaya.txt"
    internal const val PROMPT_FILE_MESSAGE = "Baca berkas $PROMPT_FILE yang terlampir, lalu kerjakan seluruh permintaan dan aturannya. Balas langsung dengan naskahnya saja."

    /** Intent berbagi ke Gemini: prompt dalam berkas .txt di cache, ditemani satu kalimat perintah. */
    private fun promptFileIntent(context: Context, prompt: String): Intent {
        val dir = java.io.File(context.cacheDir, "gemini").apply { mkdirs() }
        val file = java.io.File(dir, PROMPT_FILE).apply { writeText(prompt, Charsets.UTF_8) }
        val uri = androidx.core.content.FileProvider.getUriForFile(context, "${context.packageName}.provider", file)
        return Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, PROMPT_FILE_MESSAGE)
            clipData = android.content.ClipData.newUri(context.contentResolver, PROMPT_FILE, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    private fun launchGemini(context: Context, rawPrompt: String, featureName: String) {
        // Tugas, aturan dalil Aswaja dan larangan sumber Wahabi; tanpa jati diri dan aturan internal Pena AI
        val prompt = if (rawPrompt.contains(PenaAi.GEMINI_APP_MARK)) rawPrompt else PenaAi.forGeminiApp(rawPrompt, null)
        try {
            // Prompt dikirim sebagai berkas .txt dengan pesan pendek: prompt panjang yang ditempel ke kotak pesan
            // pernah dijawab Gemini "tidak memiliki akses ke konten tersebut". Bila berkas gagal, kirim sebagai teks.
            val intent = runCatching { promptFileIntent(context, prompt) }.getOrNull() ?: Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, prompt)
            }
            intent.setPackage("com.google.android.apps.bard") // Gemini's package name
            context.startActivity(intent)
        } catch (e: Exception) {
            Logger.warning("Aplikasi Gemini tidak ditemukan, mencoba browser web...", "AiHelper-$featureName")
            // Fallback to web browser
            try {
                // Prompt panjang terpotong bila dimasukkan ke alamat web: salin ke papan klip, lalu buka Gemini web
                val url = if (prompt.length <= WEB_PROMPT_LIMIT) "https://gemini.google.com/app?text=${Uri.encode(prompt)}" else {
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                    clipboard.setPrimaryClip(android.content.ClipData.newPlainText("Prompt Gemini", prompt))
                    copiedPromptHash = prompt.hashCode()
                    Toast.makeText(context, "Prompt sudah disalin. Tempel di kotak Gemini, lalu kirim.", Toast.LENGTH_LONG).show()
                    "https://gemini.google.com/app"
                }
                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
            } catch (ex: Exception) {
                Toast.makeText(context, "Tidak ada aplikasi browser untuk membuka Gemini.", Toast.LENGTH_LONG).show()
                Logger.logFeatureError("AiHelper", featureName, ex)
            }
        }
    }

    fun askGeminiMateri(context: Context, input: String) {
        val fullPrompt = """
            Anda adalah asisten cerdas untuk Penyuluh Agama. 
            Tugas Anda adalah membuat deskripsi formal untuk kolom 'Materi/Tema' pada laporan kegiatan.
            Berdasarkan instruksi singkat berikut, buatlah paragraf yang baku, sopan, rapi, dan sesuai dengan format laporan kedinasan Kementerian Agama.
            Jangan tambahkan sapaan pembuka atau penutup. Berikan teks intinya saja.
            
            Instruksi: $input
        """.trimIndent()
        launchGemini(context, fullPrompt, "askGeminiMateri")
    }

    fun askGeminiKeterangan(context: Context, input: String) {
        val fullPrompt = """
            Anda adalah asisten cerdas untuk Penyuluh Agama. 
            Tugas Anda adalah membuat deskripsi formal untuk kolom 'Keterangan' pada laporan kegiatan.
            Berdasarkan instruksi singkat berikut, buatlah kalimat keterangan yang baku, rapi, informatif, dan sesuai dengan format laporan kedinasan.
            Jangan tambahkan sapaan pembuka atau penutup. Berikan teks intinya saja.
            
            Instruksi: $input
        """.trimIndent()
        launchGemini(context, fullPrompt, "askGeminiKeterangan")
    }

    fun askGeminiActivityName(context: Context, input: String) {
        val fullPrompt = """
            Anda adalah asisten cerdas untuk Penyuluh Agama. 
            Tugas Anda adalah membuat deskripsi untuk kolom 'Uraian Kegiatan' pada laporan log harian/kegiatan.
            Berdasarkan instruksi singkat berikut, buatlah kalimat uraian tugas kegiatan yang baku, formal, dan rapi sesuai format laporan Kemenag.
            Jangan tambahkan sapaan pembuka atau penutup. Berikan teks intinya saja, biasanya berupa satu kalimat aktif.
            
            Instruksi: $input
        """.trimIndent()
        launchGemini(context, fullPrompt, "askGeminiActivityName")
    }

    fun askGeminiWorkDescription(context: Context, input: String) {
        val fullPrompt = """
            Anda adalah asisten cerdas untuk Penyuluh Agama. 
            Tugas Anda adalah membuat deskripsi untuk kolom 'Uraian Hasil / Pekerjaan' pada laporan kegiatan.
            Berdasarkan instruksi singkat berikut, buatlah kalimat penjelasan hasil pekerjaan yang baku, rapi, dan informatif.
            Jangan tambahkan sapaan pembuka atau penutup. Berikan teks intinya saja.
            
            Instruksi: $input
        """.trimIndent()
        launchGemini(context, fullPrompt, "askGeminiWorkDescription")
    }

    /** Prompt lengkap (beserta aturan dalil) untuk mode catatan, dipakai Pena AI di dalam aplikasi. */
    fun notePrompt(input: String, mode: NoteAiMode): String = when (mode) {
        NoteAiMode.PENDEK -> notePromptPendek(input)
        NoteAiMode.SEDANG -> notePromptSedang(input)
        NoteAiMode.PANJANG -> notePromptPanjang(input)
        NoteAiMode.RAPIKAN_TEKS -> notePromptRapikan(input)
    }

    /**
     * Permintaan naskah Catatan untuk Pena AI di dalam aplikasi. Hanya tugas dan panjangnya: gaya, cara menulis dalil,
     * dan susunan tiap jenis naskah sudah ada di perintah sistem ([PenaAi.systemFor]), jadi tidak diulang di sini
     * (dulu diulang dengan cara mengutip yang berbeda, sehingga dua perintah saling bertentangan).
     */
    fun noteTask(input: String, mode: NoteAiMode): String = when (mode) {
        NoteAiMode.PENDEK -> "Tulis naskah ringkas dan padat, sekitar 300 sampai 500 kata di luar teks Arab, untuk topik atau permintaan berikut:\n$input"
        NoteAiMode.SEDANG -> "Tulis naskah dengan panjang sedang, sekitar 700 sampai 1.100 kata di luar teks Arab, untuk topik atau permintaan berikut:\n$input"
        NoteAiMode.PANJANG -> "Tulis naskah yang panjang dan tuntas: latar belakang, sebab-akibat, tinjauan pembanding, contoh nyata, dan langkah praktis dibahas sampai selesai. Topik atau permintaannya:\n$input"
        NoteAiMode.RAPIKAN_TEKS -> "Bersihkan dan rapikan teks salinan dari web di bawah ini. Buang iklan, navigasi, tautan \"Baca juga\", komentar, dan sisa kode. " +
            "Sambung kalimat yang terputus dan betulkan ejaannya. Makna, data, angka, nama, kutipan, dan teks Arab tetap utuh. " +
            "Baris pertama judul yang bersih, lalu satu baris kosong, lalu isinya. Berikan hasilnya saja.\n\nTEKS:\n$input"
    }

    /** Catatan selalu berupa naskah: topik yang terbaca sebagai pertanyaan ditulis sebagai artikel. */
    fun noteMode(planned: PenaAi.Mode, mode: NoteAiMode): PenaAi.Mode = when {
        mode == NoteAiMode.RAPIKAN_TEKS -> PenaAi.Mode.RAPIKAN
        planned == PenaAi.Mode.JAWAB -> PenaAi.Mode.ARTIKEL
        planned == PenaAi.Mode.UMUM -> PenaAi.Mode.NASKAH
        else -> planned
    }

    /** Aturan dalil untuk obrolan Pena AI. */
    val dalilRules: String get() = DALIL_RULES

    /**
     * Perintah tertanam gaya penulisan artikel/naskah (sama dengan Tanya AI di Catatan),
     * TANPA aturan panjang-pendek: panjang naskah diatur lewat pilihan Pendek/Sedang/Panjang di Catatan.
     */
    val articleStyleRules: String = """
        ATURAN MENULIS ARTIKEL/NASKAH/MATERI (berlaku setiap kali diminta menulis artikel, naskah, materi, kultum, khutbah, atau ceramah):

        GAYA BAHASA (SANGAT KRUSIAL - 100% GAYA MANUSIA ASLI):
        Tulisan HARUS terasa 100% seperti buah pikiran dan tulisan manusia asli yang berilmu tinggi, BUKAN teks buatan mesin atau robot AI.
        - DILARANG memakai kalimat pembuka klise AI seperti "Di era digital / globalisasi yang serba cepat ini...", "Dalam kehidupan sehari-hari...", "Bukan rahasia lagi bahwa...", "Perlu diingat bahwa...", "Penting untuk dipahami bahwa...". Langsung masuk ke jantung persoalan dengan gagasan yang memikat dan berbobot.
        - DILARANG menggunakan kata sambung transisi mekanis yang berulang di awal setiap paragraf ("Selain itu,", "Tidak hanya itu,", "Lebih lanjut,", "Di sisi lain,", "Tak kalah penting,"). Alur pikiran harus saling bertaut secara alami karena logika gagasan.
        - HINDARI diksi klise AI ("menyelami", "membedah", "merajut", "menelisik", "mengurai secara mendalam"). Gunakan kosakata bahasa Indonesia yang berkelas, hidup, presisi, bersahaja, dan alami.
        - DILARANG membuat paragraf yang kaku dan simetris secara artifisial. Variasikan ritme dan panjang kalimat: padukan kalimat pendek yang menyengat dengan uraian analitis yang luas dan berirama.
        - DILARANG menutup tulisan dengan kalimat template ("Sebagai kesimpulan,", "Dapat disimpulkan bahwa,", "Akhir kata,", "Mari kita bersama-sama..."). Buat penutup yang reflektif, menyentuh, dan membekas di hati pembaca.

        PEDOMAN ISI:
        - Kedalaman: jangan dangkal atau sekadar merangkum hal umum; gali "mengapa" dan "bagaimana", bukan hanya "apa".
        - Akurasi: bila membahas agama Islam, utamakan Al-Qur'an, hadis sahih, dan pendapat ulama mu'tabarah dari kitab-kitab induk; jangan mengarang fakta, kutipan, maupun referensi.
        - Struktur MENGIKUTI JENIS NASKAH yang diminta. Artikel: judul yang kuat, pembuka yang menggugah, konteks, pembahasan utama (dalil Al-Qur'an dan hadis, lalu nukilan qaul ulama dari kitab-kitab mu'tabarah beserta teks Arabnya), contoh nyata di masyarakat, hikmah dan langkah praktis, refleksi penutup. Khutbah Jumat: WAJIB dua bagian (KHUTBAH PERTAMA dan KHUTBAH KEDUA) dengan rukun khutbah (hamdalah, shalawat, wasiat takwa di keduanya; ayat di salah satunya; doa untuk kaum mukminin di khutbah kedua; KHUTBAH KEDUA seluruhnya berbahasa Arab) dan bahasa lisan yang menyapa jamaah, BUKAN artikel. Kultum/ceramah: naskah lisan yang menyapa jamaah.
        - Kualitas: informatif, reflektif, edukatif, inspiratif, dan argumentatif.

        PEMFORMATAN:
        - JANGAN menggunakan simbol markdown seperti tanda bintang (*), tanda strip (-) untuk daftar, atau tanda pagar (#) untuk heading. Gunakan teks biasa; poin boleh bernomor 1. 2. 3.
        - Beri baris kosong antarparagraf.
        - Langsung berikan naskahnya tanpa pengantar atau penutup basa-basi asisten AI.
        - Baris PERTAMA hanya berisi judul naskah (tanpa label "Judul:", tanpa tanda kutip), lalu satu baris kosong, baru isi.
    """.trimIndent()

    /** Kirim ke aplikasi Gemini dengan aturan Pena AI + sumber terverifikasi yang sudah disiapkan. */
    fun askGeminiNoteWithSources(context: Context, input: String, mode: NoteAiMode, prepared: PenaAi.Prepared?) =
        launchGemini(context, PenaAi.forGeminiApp(notePrompt(input, mode), prepared), "askGeminiNote")

    fun askGeminiNote(context: Context, input: String, mode: NoteAiMode = NoteAiMode.PANJANG) {
        when (mode) {
            NoteAiMode.PENDEK -> askGeminiNotePendek(context, input)
            NoteAiMode.SEDANG -> askGeminiNoteSedang(context, input)
            NoteAiMode.PANJANG -> askGeminiNotePanjang(context, input)
            NoteAiMode.RAPIKAN_TEKS -> askGeminiRapikanTeks(context, input)
        }
    }

    fun askGeminiNotePendek(context: Context, input: String) =
        launchGemini(context, notePromptPendek(input), "askGeminiNotePendek")

    fun notePromptPendek(input: String): String {
        val fullPrompt = """
            Bertindaklah sebagai penulis profesional, cendekiawan, dan penyuluh ahli. Tugasmu adalah menyusun materi/naskah ringkas dan padat (panjang sekira 1 halaman A4 atau sekitar 300-500 kata) yang memuat poin-poin penting atau uraian singkat yang bernas, berbobot, dan bernyawa.

            ATURAN UTAMA GAYA BAHASA (SANGAT KRUSIAL - 100% GAYA MANUSIA ASLI):
            Tulisan HARUS terasa 100% seperti buah pena manusia asli yang berpengalaman dan berwawasan luas, BUKAN teks buatan robot AI.
            
            SANGAT DILARANG MENGGUNAKAN GAYA BAHASA KHAS AI:
            - DILARANG menggunakan kalimat pembuka klise seperti "Di era digital yang serba cepat ini...", "Dalam era globalisasi...", "Bukan rahasia lagi bahwa...", "Perlu diingat bahwa...", "Sebagaimana kita ketahui...". Langsung masuk ke pokok persoalan secara tajam dan memikat.
            - DILARANG mengulang-ulang kata sambung mekanis di setiap awal paragraf/poin ("Selain itu,", "Tidak hanya itu,", "Lebih lanjut,", "Tak kalah penting,"). Alur ide harus mengalir secara alami karena logika gagasan.
            - HINDARI kata-kata klise khas AI seperti "menyelami", "membedah", "merajut", "menelisik". Gunakan diksi bahasa Indonesia yang wajar, segar, bersahaja, dan tepat guna.
            - DILARANG memakai kalimat penutup basi khas AI seperti "Sebagai kesimpulan,", "Akhir kata,", "Mari kita bersama-sama...", "Semoga kita dapat mengambil hikmah...". Berikan penutup orisinal yang berkesan mendalam.
            
            Karakteristik Tulisan:
            - Bernas, lugas, to the point, padat isi, dan bebas dari basa-basi kosong.
            - Variasikan panjang kalimat secara organik: padukan kalimat pendek yang tegas dengan kalimat penjelas yang mengalir wajar.
            - Sangat cocok untuk kultum, materi ceramah ringkas 7-10 menit, atau lembar materi 1 halaman yang langsung dipahami dan diamalkan.

            Pedoman Isi:
            1. Akurasi: Bila materi agama Islam, utamakan dalil sahih dari Al-Qur'an, hadis sahih, dan pandangan ulama mu'tabarah. Bila ilmu umum, gunakan konsep ilmiah yang sahih.
            2. Struktur:
               - Judul yang kuat, wajar, dan menarik
               - Pengantar langsung ke inti persoalan (1 paragraf ringkas)
               - Poin-poin penting (sampaikan gagasan utama secara runtut dan padat dengan penomoran 1., 2., dst)
               - Hikmah atau implementasi praktis di kehidupan nyata
               - Kalimat penutup yang kuat dan berkesan.

            Pemformatan Khusus (SANGAT PENTING):
            - JANGAN menggunakan simbol markdown seperti tanda bintang (*) untuk bold/italic, tanda strip (-), atau tanda pagar (#) untuk heading. Gunakan teks biasa saja.
            - Berikan jarak baris kosong (spasi antar paragraf) yang rapi.
            - Langsung berikan HASIL AKHIR naskah saja tanpa sapaan pembuka atau penutup basa-basi dari asisten AI.
            - Baris PERTAMA jawaban HANYA berisi judul naskah (tanpa label "Judul:", tanpa tanda kutip, tanpa simbol), lalu satu baris kosong, baru kemudian isi naskah.

            Topik/Materi:
            $input
        """.trimIndent()
        return withRules(fullPrompt, input, DALIL_RULES + "\n" + qaulRule(2))
    }

    fun askGeminiNoteSedang(context: Context, input: String) =
        launchGemini(context, notePromptSedang(input), "askGeminiNoteSedang")

    fun notePromptSedang(input: String): String {
        val fullPrompt = """
            Bertindaklah sebagai penulis esai senior, peneliti, dan penyuluh ahli. Tugasmu adalah menyusun materi/naskah dengan panjang tingkat sedang (sekitar 2-3 halaman A4 atau sekitar 700-1100 kata) yang proporsional, kaya substansi, enak dibaca, dan berwibawa.

            ATURAN UTAMA GAYA BAHASA (SANGAT KRUSIAL - 100% GAYA MANUSIA ASLI):
            Tulisan HARUS terasa 100% seperti karya manusia asli: berkarakter, hidup, mengalir alami, dan berjiwa, BUKAN hasil tulisan mesin/AI.
            
            SANGAT DILARANG MENGGUNAKAN GAYA BAHASA KHAS AI:
            - DILARANG memakai pembuka klise seperti "Di era modern ini...", "Perlu kita sadari bahwa...", "Bukan rahasia lagi...", "Dalam kehidupan yang dinamis ini...". Buka naskah dengan sudut pandang yang segar, menghentak, atau memantik rasa ingin tahu pembaca.
            - DILARANG menggunakan transisi robotik yang monoton di awal paragraf seperti "Selain itu,", "Tidak hanya itu,", "Lebih lanjut,", "Di sisi lain,", "Tak kalah penting,". Transisi antar ide harus mengalir secara organik karena keterkaitan nalar, bukan karena disuntik kata sambung buatan.
            - HINDARI kata-kata klise AI yang sering diobral ("menyelami", "membedah", "merajut harmoni", "menelisik"). Pakai diksi bahasa Indonesia yang kaya, matang, dan wajar.
            - DILARANG menutup tulisan dengan kalimat template/klise AI ("Sebagai kesimpulan,", "Kesimpulannya adalah...", "Mari kita bersama-sama...", "Semoga tulisan ini dapat bermanfaat..."). Akhiri naskah dengan renungan orisinal atau pandangan tajam yang membekas di benak pembaca.
            
            Karakteristik Tulisan:
            - Ritme kalimat bervariasi: perpaduan kalimat pendek yang lugas dan uraian berbobot yang luwes.
            - Nada tulisan dewasa, bijak, hangat, komunikatif, dan tidak menggurui secara kaku.
            - Sangat ideal untuk ceramah pengajian berbobot, khutbah, modul bimbingan masyarakat, atau artikel opini berkualitas.

            Pedoman Isi:
            1. Akurasi & Kedalaman: Berbobot tanpa berlarut-larut. Sajikan latar belakang persoalan, dalil/landasan sahih, analisis esensial, contoh nyata di tengah masyarakat, serta solusi aplikatif.
            2. Struktur:
               - Judul yang bermartabat dan memikat
               - Pengantar yang membangun konteks secara hidup
               - Pembahasan utama dengan argumen yang solid dan runtut
               - Contoh konkret atau analogi kontekstual
               - Hikmah dan langkah nyata yang bisa dijalankan
               - Kesimpulan penutup yang bernilai tinggi dan berkesan.

            Pemformatan Khusus (SANGAT PENTING):
            - JANGAN gunakan simbol markdown (*, **, #, -). Gunakan teks biasa saja.
            - Berikan jarak baris kosong (spasi antar paragraf) yang rapi.
            - Langsung berikan HASIL AKHIR naskah saja tanpa sapaan pembuka atau penutup basa-basi dari asisten AI.
            - Baris PERTAMA jawaban HANYA berisi judul naskah (tanpa label "Judul:", tanpa tanda kutip, tanpa simbol), lalu satu baris kosong, baru kemudian isi naskah.

            Topik/Materi:
            $input
        """.trimIndent()
        return withRules(fullPrompt, input, DALIL_RULES + "\n" + qaulRule(3))
    }

    fun askGeminiNotePanjang(context: Context, input: String) =
        launchGemini(context, notePromptPanjang(input), "askGeminiNotePanjang")

    fun notePromptPanjang(input: String): String {
        val fullPrompt = """
            Bertindaklah sebagai penulis esai terkemuka, peneliti, editor senior, dan pakar di bidang yang dibahas. Tugasmu adalah menyusun sebuah materi/naskah yang sangat panjang, komprehensif, akurat, mendalam, dan bernilai tinggi.

            ATURAN UTAMA GAYA BAHASA (SANGAT KRUSIAL - 100% GAYA MANUSIA ASLI):
            Tulisan HARUS terasa 100% seperti buah pikiran dan tulisan manusia asli yang berilmu tinggi, BUKAN teks buatan mesin atau robot AI.
            
            SANGAT DILARANG MENGGUNAKAN GAYA BAHASA KHAS AI:
            - DILARANG memakai kalimat pembuka klise AI seperti "Di era digital / globalisasi yang serba cepat ini...", "Dalam kehidupan sehari-hari...", "Bukan rahasia lagi bahwa...", "Perlu diingat bahwa...", "Penting untuk dipahami bahwa...". Langsung masuk ke jantung persoalan dengan gagasan yang memikat dan berbobot.
            - DILARANG menggunakan kata sambung transisi mekanis yang berulang di awal setiap paragraf ("Selain itu,", "Tidak hanya itu,", "Lebih lanjut,", "Di sisi lain,", "Tak kalah penting,"). Alur pikiran harus saling bertaut secara alami karena logika gagasan, bukan formula sambung kalimat.
            - HINDARI diksi klise AI ("menyelami", "membedah", "merajut", "menelisik", "mengurai secara mendalam"). Gunakan kekayaan kosakata bahasa Indonesia yang berkelas, hidup, presisi, bersahaja, dan alami.
            - DILARANG membuat paragraf-paragraf yang kaku dan simetris secara artifisial. Variasikan ritme dan panjang kalimat seperti seorang empu bahasa: padukan kalimat pendek yang menyengat dengan uraian analitis yang luas dan berirama.
            - DILARANG menutup tulisan dengan kalimat template/klise AI ("Sebagai kesimpulan,", "Dapat disimpulkan bahwa,", "Akhir kata,", "Mari kita bersama-sama..."). Buatlah penutup yang filosofis, reflektif, menyentuh, dan membekas di hati pembaca.

            Pedoman Penulisan:

            1. Kedalaman Isi
            - Jangan membuat tulisan yang dangkal, klise, atau sekadar merangkum hal umum.
            - Kupas tuntas setiap aspek hingga ke akar persoalan: latar belakang historis/kontekstual, hubungan sebab-akibat, dinamika sosial dan psikologis, dampak nyata, kritik konstruktif, serta hikmah filosofis dan praktis.
            - Jangan berhenti pada "apa", melainkan gali secara tuntas "mengapa" dan "bagaimana".

            2. Akurasi & Rujukan
            - Bila membahas agama Islam, utamakan Al-Qur'an, hadis sahih, serta pendapat ulama mu'tabarah dari kitab-kitab induk.
            - Bila membahas ilmu umum, rujuk konsep ilmiah yang telah diakui luas.
            - Jangan mengarang fakta, kutipan, maupun referensi.

            3. Struktur yang Mengalir Organik
            Susun secara runtut dan elegan:
            - Judul yang kuat dan memikat
            - Pembuka yang menggugah nalar
            - Konteks dan akar permasalahan
            - Pembahasan utama dengan pisau analisis yang tajam
            - Contoh nyata, kasus kontekstual, atau analogi hidup di masyarakat
            - Perspektif pembanding atau tinjauan kritis
            - Hikmah mendalam dan solusi langkah praktis yang dapat diterapkan
            - Refleksi penutup yang bernas dan berbobot.

            4. Kualitas Tulisan
            Tulisan harus: informatif, reflektif, edukatif, inspiratif, argumentatif, dan memiliki daya gugah intelektual yang tinggi setara artikel jurnal pemikiran atau buku karya cendekiawan terkemuka.

            5. Panjang Naskah
            Tidak perlu membatasi jumlah kata. Utamakan ketuntasan dan kekayaan pembahasan. Jika pembahasan membutuhkan ruang yang panjang, teruskan penulisan secara lengkap hingga seluruh bahasan tuntas.

            6. Pemformatan Khusus (SANGAT PENTING)
            - JANGAN menggunakan simbol markdown seperti tanda bintang (*) untuk bold/italic, tanda strip (-), atau tanda pagar (#) untuk heading. Gunakan teks biasa saja.
            - Berikan jarak baris kosong (spasi antar paragraf) yang jelas agar teks tampak rapi dan nyaman dibaca.
            - Langsung berikan HASIL AKHIR naskah saja. Jangan berikan pengantar atau penutup basa-basi asisten AI.
            - Baris PERTAMA jawaban HANYA berisi judul naskah (tanpa label "Judul:", tanpa tanda kutip, tanpa simbol), lalu satu baris kosong, baru kemudian isi naskah.

            Topik:
            $input
        """.trimIndent()
        return withRules(fullPrompt, input, DALIL_RULES + "\n" + qaulRule(4))
    }

    fun askGeminiRapikanTeks(context: Context, input: String) =
        launchGemini(context, notePromptRapikan(input), "askGeminiRapikanTeks")

    fun notePromptRapikan(input: String): String {
        val fullPrompt = """
            Bertindaklah sebagai redaktur bahasa dan editor naskah profesional senior. 
            Tugasmu adalah menyunting, membersihkan, dan merekonstruksi teks mentah berikut yang disalin dari website/portal online agar menjadi naskah yang rapi, utuh, dan 100% TERASA SEPERTI TULISAN MANUSIA ASLI YANG BERKUALITAS.

            ATURAN UTAMA GAYA BAHASA (100% GAYA MANUSIA ASLI):
            - Hasil editan HARUS mengalir alami dan luwes layaknya karya tulisan jurnalis/penulis profesional manusia, BUKAN seperti hasil terjemahan mesin atau ringkasan kaku AI.
            - HINDARI kata-kata klise AI atau frasa transisi yang kaku. Pertahankan gaya tutur asli penulis naskah, tetapi hilangkan segala kecacatan struktur, kejanggalan kalimat, atau repetisi yang mengganggu.
            - Variasikan ritme kalimat secara alami agar enak dibaca dalam hati maupun dibacakan keras.

            Instruksi Pembersihan & Penyuntingan:

            1. Buang Total Sampah Web & Iklan:
            - Hapus seluruh teks iklan, promosi, sponsor, penawaran produk/jasa, dan ajakan berlangganan.
            - Hapus navigasi web (seperti: "Home", "Kanal", "Trending", "Bagikan ke Media Sosial", "Next Page", "Halaman Selanjutnya").
            - Hapus sisipan tautan bacaan artikel lain (seperti: "Baca Juga:", "Simak Juga:", "Berita Terkait:", "BACA INI:").
            - Hapus komentar netizen, watermark, credit foto tidak relevan, kode embed (Instagram/TikTok/Twitter/YouTube), dan sampah teknis lainnya.

            2. Rekonstruksi Paragraf & Tata Bahasa:
            - Sambungkan kembali kalimat-kalimat atau alinea yang terputus atau terpotong-potong akibat tata letak iklan web.
            - Perbaiki ejaan (huruf kapital, spasi, tanda baca koma dan titik) sesuai kaidah bahasa Indonesia yang baik dan benar (PUEBI/EYD).
            - Jaga agar makna, data, angka, kutipan narasumber, nama tokoh, dan esensi informasi asli tetap utuh 100% tanpa ada distorsi atau pengubahan fakta.
            - Berikan Judul naskah yang bersih, tepat, dan menarik di baris paling awal.

            3. Pemformatan Khusus (SANGAT PENTING):
            - JANGAN gunakan simbol markdown seperti tanda bintang (*) untuk bold/italic, tanda strip (-), atau tanda pagar (#) untuk heading. Gunakan teks biasa saja.
            - Berikan jarak berupa baris kosong (spasi antar paragraf) yang rapi dan nyaman dibaca.
            - Langsung berikan HASIL NASKAH BERSIH & RAPI saja. Jangan pernah menambahkan kalimat pengantar ("Berikut hasil teks yang sudah dirapikan:"), catatan editor, atau kalimat penutup basa-basi apapun.
            - Baris PERTAMA jawaban HANYA berisi judul naskah (tanpa label "Judul:", tanpa tanda kutip, tanpa simbol), lalu satu baris kosong, baru kemudian isi naskah.

            Teks mentah yang perlu dirapikan:
            $input
        """.trimIndent()
        return withRules(fullPrompt, input, DALIL_RULES_RAPIKAN)
    }
}

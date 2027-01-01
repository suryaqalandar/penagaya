# Aturan proyek Penagaya (untuk semua agen AI: Codex, Claude, dan lainnya)

Baca berkas ini sebelum mengubah kode. Bila ragu, tanyakan kepada pemilik proyek.

## Repositori dan cabang
- Cabang kerja Pena AI: `feat/pena-ai`. Push langsung ke `main` diblokir; pemilik menggabungkan PR sendiri.
- Ambil versi terbaru (`git pull`) sebelum mulai, karena lebih dari satu agen bekerja di proyek ini.
- APK uji: `gh workflow run android-build.yml --ref <cabang> -f build_type=release-uji`.
  JANGAN menjalankan `build_type=release` atau `both` dari cabang (merusak rilis).
- Rilis versi baru hanya setelah pemilik setuju.

## Situs (GitHub Pages)
- `docs/index.html`, `docs/privasi.html`, dan `docs/ketentuan.html` adalah beranda, kebijakan privasi, dan ketentuan layanan yang didaftarkan di Google Cloud. Alamat dan nama berkasnya jangan diubah.
- `docs/unduh.html` adalah tujuan barcode unduh yang dicetak (`suryaqalandar.github.io/penagaya/unduh`): berkas universal terbaru langsung terunduh di Android. Jangan mengganti namanya, menghapusnya, atau mengubah pola nama APK di rilis tanpa menyesuaikannya. Situsnya terbit dari cabang `feat/pena-ai`; bila cabang itu akan dihapus sesudah digabung, pindahkan dulu sumber GitHub Pages ke `main`.
- Isinya harus sesuai dengan yang dilakukan kode. Bila ada data baru yang disimpan, dikirim, atau layanan baru yang dihubungi, perbarui `privasi.html` beserta tanggalnya; teksnya disetujui pemilik dulu.

## Larangan tetap
- Jangan membuat kode presensi otomatis dalam bentuk apa pun. Pena AI tidak boleh mengaku bisa presensi.
- Pengingat presensi (`util/PresensiReminder.kt`): jenisnya (datang atau pulang) dihitung dari jam saat notifikasi tampil (`dueSlot`), jangan dititipkan di extra PendingIntent. Titipan itu tertimpa jadwal berikutnya bila aplikasi hidup bersamaan dengan bunyinya alarm, dan pukul 16.00 pernah tampil "presensi datang".
- Jangan pernah meminta atau menyimpan kata sandi pengguna.

## Aturan isi keagamaan Pena AI
- Wajib menyertakan teks Arab dalil dari sumber kredibel dan menukil qaul ulama (fikih, akidah, akhlak, tafsir), bukan hanya Al-Qur'an dan hadis.
- Ayat tidak boleh dinisbatkan sebagai perkataan ulama.
- Dilarang memakai Ibnu Taimiyyah, Ibnu Qayyim, al-Albani, Bin Baz, dan semua yang terafiliasi Wahabi (termasuk untuk derajat hadis).
- Jangan pakai tanda ⚠️.

## Prinsip alur jawaban (jangan dilanggar saat mengoptimalkan)
- Jawaban TIDAK BOLEH diganti seluruhnya dengan penolakan hanya karena pemeriksaan gagal, lambat, atau tidak yakin.
  Tampilkan jawabannya dan beri catatan yang jujur (lihat `RULING_NOTE`, `UNCHECKED_NOTE`, `SKIPPED_NOTE`).
- Kutipan Arab yang tidak ditemukan di sumber dibuang. Kutipan yang BELUM SEMPAT dinilai dibiarkan; jangan dibuang.
- Prosa penjelasan jangan disembunyikan; yang boleh ditahan hanya kutipan Arab, penanda nukilan, dan pengantarnya.
- Setiap langkah pemeriksaan wajib punya batas waktu; jangan ada penantian tanpa batas (pernah membuat jawaban 15 menit).
- Pengecualian di `PenaEvidence`: hadis dari Shahih al-Bukhari/Muslim dan klaim ijmak yang dinukil teks Arabnya tidak diberi keterangan "belum dapat dipastikan".
- Uji mutu (Pena AI → Uji mutu) adalah ukuran utama. Perubahan yang menurunkan nilainya harus dibatalkan.
- Jawaban Pendek dan Sedang memakai "berpikir singkat" (`quick`). Jangan dikembalikan ke berpikir penuh: Gemini tidak mengirim apa pun selama berpikir, sehingga jawaban dianggap macet dan gagal ("Server AI terlalu lama merespons").
- Jawaban keagamaan, termasuk fikih, wajib memuat qaul ulama berteks Arab. Langkah `addMissingQaul` jangan dilewati untuk fikih, dan bila semua nukilan terbuang saat pemeriksaan, pakai versi sebelum pemeriksaan.
- Teks prompt Pena AI ada di `PenaPrompt.kt`, disalin persis dari pemilik (`src/test/resources/prompt/PenaAi1.txt` dan `PenaAi2.txt`); `PenaPromptTest` menjaganya. Ubah hanya bila pemilik memberi teks baru.
- Penilai nukilan (prompt pemilik) memilih "belum_pasti" bila ragu pada soal hukum. Nukilan "belum_pasti" TETAP DITAMPILKAN; yang dibuang hanya "melenceng" (dan contoh كقوله yang konteksnya tidak bisa dilengkapi). Jangan ubah kode sehingga "belum_pasti" ikut terbuang.

## Kecepatan tanpa mengurangi pemeriksaan
- Sesudah jawaban ditulis, pemeriksaan kata campuran, ayat tiap butir, klaim, dan ketepatan nukilan berjalan bersamaan pada teks yang sama; hasil ayat dipasang lewat `PenaNukilan.carryVerses`, kata campuran lewat pasangan baris. Jangan kembalikan menjadi antrean satu per satu.
- Pencarian PISS-KTB dan situs pesantren dimulai bersamaan dengan perencanaan (`earlyOrSearch`); hasilnya dipakai hanya bila judulnya memuat seluruh kata inti pertanyaan.
- Soal X1 (uji mutu, kategori Campuran) memilih empat tema acak dalam satu obrolan lalu kembali ke tema pertama; tiap giliran dinilai sendiri.
- Jumlah qaul ulama adalah batas BAWAH, tidak pernah batas atas: Pendek 2, Sedang 3, Panjang 4, Detail 5 (`PenaPanjang.minQaul`, `PenaPrompt.nukilan`). Jangan menambah aturan yang membatasi jumlah nukilan atau mengurangi sumber demi kecepatan.
- Awalan terjemah ("Meaning:", "Tegesipun:", …) diseragamkan menjadi "Artinya:" selama pemeriksaan (`PenaBahasa.unifyLabels`) dan dikembalikan oleh `localize` di akhir; pemeriksa cukup mengenali "Artinya:".
- Qaul tambahan yang ditahan pemeriksa dicarikan gantinya sekali lagi. Pencocokan `insertChosen` jangan dilonggarkan lagi: pernah memasang terjemah milik kalimat lain.
- Tanda "Flash lambat" hanya berlaku dalam satu panggilan; jangan dibuat lintas panggilan (semua jawaban akan turun ke Flash-Lite).
- Jangan memasang rem jumlah permintaan ke situs kitab untuk pemakaian biasa (mengurangi sumber). Jeda hanya di uji mutu (`PenaUji.JEDA_SOAL`).

## Kembali
- Kalender, SKP, Daftar Aktivitas, Tambah Aktivitas, daftar Catatan, dan Bukti Dukung tidak memakai panah kembali (diminta pemilik); kembali lewat tombol bawaan perangkat, jadi `BackHandler` atau `onDismissRequest`-nya wajib ada dan melakukan hal yang sama seperti panahnya dulu. Judul halamannya sejajar dengan tepi isinya. Portal, penyunting Catatan, dan Pena AI tetap memakai panah atau menunya.

## Catatan
- Judul catatan memakai warna pilihan pengguna, tetapi selalu lewat `WarnaCatatan.judul` supaya terbaca di atas kartu dan di penyunting (kontras minimal 4,5). Warna yang tersimpan tidak diubah.

## Gaya tombol
- Tombol memakai `ui/TombolKaca.kt`, tiga tingkat: `tombolTimbul` (biru laut) hanya untuk tombol utama dan pilihan aktif (pembagiannya di SKP ada di bagian SKP) (`TombolPutih` di atas kepala biru SKP), `tombolDatar` untuk tombol pendukung, dan ikon kecil di daftar tetap polos. Hapus massal/konfirmasi hapus memakai `hapus = true`. Jangan menulis gradasi tombol baru di layar.
- Dipakai di Aktivitas, Catatan (daftar dan bilah atas editor), Info, Profil, Kalender, Bukti Dukung, dan dialognya. Beranda, menu, portal, Pena AI, dan Kamera GPS tidak memakai gaya ini.

## Kamera GPS
- Tiga gaya bingkai (`GpsWatermarkStyle`): Minimal Glass (bawaan), Editorial Clean, Compact Pro. Pilihan pengguna disimpan di preferensi `kamera_gps` / `gaya_bingkai`.
- Panel Minimal Glass adalah kaca gelap (`WatermarkGlass`): isi foto diburamkan di balik panel. Pratinjau mengambil latarnya dari pratinjau kamera (`PreviewGrabber`), foto dari fotonya sendiri; keduanya lewat `WatermarkGlass.scene`.
- Pratinjau dan hasil jepretan WAJIB digambar oleh `WatermarkUtils.drawTimemark` dengan isi dan gaya yang sama. Ukuran memakai satuan lebar/485 dari desain acuan; jangan pakai ukuran piksel tetap.
- `CameraWatermarkMatchTest` membandingkan pratinjau dengan foto untuk ketiga gaya; perubahan yang membuatnya gagal harus diperbaiki, bukan dilonggarkan.

## Tanda tangan

- Foto diolah `util/OlahTandaTangan.kt` (hitungan murni, tanpa kelas Android) lewat `util/ImporTandaTangan.kt`. Latar dihitung setempat; jangan kembali ke satu ambang terang tetap.
- Hasil selalu tinta hitam transparan, dipangkas pas, sisi terpanjang 1000 piksel. Di tema gelap hanya tampilannya yang diterangkan, berkasnya tetap hitam untuk PDF dan Word.
- Perbandingan sisi tidak boleh diubah; ukuran di PDF memakai `MAKS_LEBAR_PT` dan `MAKS_TINGGI_PT`.
- Foto kosong harus ditolak dengan pesan, dan tanda tangan lama tidak boleh ikut hilang.

## Banner bermotif
- Halaman jendela utama yang memakai `imePadding()` wajib memanggil `PapanKetikTanpaGeser()` (`ui/PapanKetik.kt`), supaya Android tidak ikut menggeser layar dan jaraknya tidak dobel. Dialog dan lembar bawah tidak perlu, karena jendelanya sendiri.
- Header lima portal dan kalender memakai `Modifier.banner` (`ui/MotifBanner.kt`): warna layanannya dan motif garis tipis yang berbeda (ASN Digital kawung, SSO bintang delapan, e-PA parang, Pusaka mega mendung, Pi7 anyaman, kalender falak). SKP memakai mandala beranda.
- Tanpa garis emas; emas hanya di kubah beranda. Tinggi header portal tidak boleh bertambah, supaya halaman webnya tidak menyempit.
- Pena AI, Catatan, Bukti Dukung, Kamera GPS, Aktivitas, dan Profil sengaja tetap polos atas keputusan pemilik: motif untuk halaman yang perlu dikenali sekilas, bukan tempat membaca atau mengisi.

## Kalender

- Kisi dan daftar libur ada di `ui/KalenderIsi.kt`, bannernya di `ui/KalenderKepala.kt`. Bentuknya berkotak seperti kalender dinding (pilihan pemilik): tanggal di kiri atas, Hijriah di kanan atas, pasaran di bawahnya, titik di kiri bawah; Ahad dan libur berlatar merah muda, cuti bersama jingga muda. Hari ini kotak biru senada banner; tanggal yang baru diketuk berlatar biru muda. Di HP hurufnya tidak ikut membesar, karena tanggal dan angka Hijriah sebaris.
- Tanggal Hijriah di kisi cukup angkanya; nama bulannya hanya di banner (keputusan pemilik). Titik hijau aktivitas, titik jingga pengingat, tanpa bayangan, dan selalu ada keterangannya di bawah kisi.
- Kartu "Hari Libur Bulan Ini (SKB 3 Menteri)" satu baris per tanggal, tidak digabung (keputusan pemilik); jingga cuti bersama, merah libur nasional dan Ahad.
- Motif falak: bulan sabit dan bintang tidak boleh berada di balik tombol atau tulisan.

## Tampilan desktop di portal

- e-PA dibuka lewat `SesiPortal.bukaSegar`: cache dan data skrip dibersihkan sebelum halaman dimuat (jangan sesudahnya), tanpa menyentuh cookie, supaya pengguna tidak perlu Hapus Cache sendiri. Saat ditutup, hanya cookie e-PA yang dihapus; jangan memakai `removeAllCookies`, karena sesi Pusaka, SSO, dan ASN Digital ikut hilang.
- PDF dari e-PA dinamai tanggal kegiatannya, mis. "01 Januari 2026" (`util/NamaPdfEpa.kt`); tidak boleh memakai tanggal cetak, karena menjadi bukti dukung kegiatan. Halaman daftar memakai rentang tanggalnya; bila tanggalnya tidak ditemukan, berkasnya tidak diberi tanggal dan pengguna diberi tahu.
- ASN Digital, SSO, dan e-PA memakai `util/WebTampilanLebar.kt`. Skala dihitung dari lebar layar; jangan kembali ke `initial-scale` tetap, karena halaman jadi hanya separuh layar saat HP diputar.
- "Tabel penuh" (ASN Digital) melebarkan halaman sampai tabel yang terpotong tampil utuh.
- Saat HP mendatar, ASN Digital, SSO, dan e-PA memakai tombol mengambang (`ui/PortalMengambang.kt`) sebagai pengganti header. Pusaka dan Pi7 tetap berheader; jangan pasang di Pusaka karena bisa menutupi halaman presensi.

## Kode OTP ASN Digital

- Di halaman kode OTP, `util/KodeMasuk.kt` membuka Google Authenticator (diminta pemilik; bisa dimatikan di menu portal). Pengguna sendiri yang mengetuk kodenya; Penagaya memasang kode enam angka yang disalin sesudah halaman itu muncul, saat pengguna kembali.
- Jangan membaca layar Authenticator (layanan aksesibilitas, tangkapan layar), menyimpan kunci rahasianya, membuat kodenya sendiri, menekan tombol masuk, atau menulis kodenya ke log.
- Hanya di https bkn.go.id. Halaman mendaftarkan Authenticator, kode lewat email, dan reset kata sandi tidak membukanya. Dibuka otomatis sekali tiap kali masuk, supaya pesan kode salah sempat terbaca.

## SKP e-Kinerja

- Bagiannya: `assets/skp/skp.js` (pembaca dan pengisi halaman), `util/SkpMesin.kt` (penuntun, hitungan murni), `util/SkpData.kt` (penilai kelengkapan), `ui/SkpPanel.kt` (penggerak dan penanda di header portal), `ui/SkpScreen.kt` (halaman SKP).
- Tombol OK/Simpan ditekan pengguna sendiri, kecuali ia menyalakan sakelar OK Otomatis (bawaannya mati, diminta pemilik). Satu-satunya jalan adalah `tekanOk` di skp.js: isi formulir harus persis yang disiapkan, tombol OK-nya tidak meragukan, sekali per formulir, hanya saat aplikasi tampil, dan tidak untuk membuat SKP atau periode. Kalau ragu, serahkan ke pengguna. Jangan menambah tombol ke `IZIN` di skp.js selain untuk membuka halaman atau formulir; Hapus, Ajukan SKP, Kirim ke SIASN, Ajukan Keberatan, dan Hapus Periode Duplikat tidak boleh pernah ditekan. `SkpTest.skripTidakMenyimpanSendiri` menjaganya.
- Angka Kuantitas tidak boleh diisi sendiri dari periode lain atau dari target; hanya diusulkan, pengguna yang mengetuknya.
- Halaman dikenali dari tulisannya, bukan alamat atau kelas CSS. Jam pemeliharaan dan tanggal batas dibaca dari halaman, jangan ditulis tetap di kode.
- Realisasi terdiri dari dua kolom (Realisasi dan Sumber Data); kata "berdasarkan" ditambahkan e-Kinerja sendiri.
- Formulir berikutnya boleh terbuka sendiri, tetapi hanya sesudah OK ditekan dan isian sebelumnya terbukti tersimpan. Bila satu isian gagal atau formulir ditutup, pengisian harus berhenti (`jeda`).
- Bila sel di e-Kinerja tidak punya tombol Tambah/Edit, langkah itu dicari ulang beberapa detik lalu dilewati dan dilaporkan (`SkpMesin.tanpaTombol`), bukan menghentikan semua isian. Tiga RHK berturut-turut tanpa tombol berarti periodenya belum bisa diisi: berhenti. RHK itu tidak diikutkan lagi sampai pengguna mengetuk Coba Lagi atau SKP dibaca ulang (`SkpKendali.tanpaTombol`). Ketiadaan tombol juga dibaca saat SKP dibaca (`SkpAspek.tombol`).
- Selama Penagaya bekerja sendiri (`SkpTampilan.bekerja`), layar dijaga tetap menyala; saat menunggu pengguna, tidak. Tombol yang disembunyikan halaman tidak boleh ditekan.
- Sesi e-Kinerja bisa habis tanpa pemberitahuan. Portal mengenalinya dari halaman yang dilempar bolak-balik (`JejakHalaman`), mesin SKP dari tujuan yang terus dibuka tanpa kemajuan (`SkpMesin.sesiHabis`). Penagaya hanya menawarkan masuk ulang (`SesiPortal.hapus`, khusus bkn.go.id); jangan menghapus cookie portal lain, menekan tombol keluar, atau mengisi OTP selain kode yang disalin pengguna sendiri (lihat Kode OTP ASN Digital).
- Di portal, keadaan SKP hanya tampil sebagai penanda kecil di header (`SkpPenanda`); keterangannya muncul saat diketuk, dan terbuka sendiri hanya bila ada yang gagal. Jangan kembalikan bilah besar di atas halaman, karena menutupi tombol e-Kinerja.
- Keterangan penanda: nomor, warna, dan nama RHK di atas, lalu aspek dan jenis formulirnya; keadaannya ("Sudah terisi, tekan OK") di bawah garis kemajuan. Kegagalan atau formulir yang diserahkan ke pengguna ditulis utuh.
- Sesudah pengisian selesai atau dihentikan, hasilnya ditampilkan sekali di halaman SKP (`SkpLaporan`, `LembarLaporan`): yang tersimpan, RHK yang terlewat beserta alasannya, dan Lanjutkan bila berhenti di tengah. Tidak ditampilkan bila belum ada yang tersimpan.
- Folder Drive dipilih lewat `PilihDrive`: Drive dibuka di tab peramban dengan bilah "Pakai Folder Ini", dan peramban mengirim alamat halamannya. Cadangannya tautan yang disalin pengguna sesudah tombolnya diketuk. Cara ini tidak memakai akun Google di Penagaya; jangan membuka Drive di WebView. Bila alamatnya masih folder pembuka, jangan dipasang.
- Isi Folder Utama dibaca `IsiDrive` tanpa akun dan tanpa kuki, hanya bila foldernya dibagikan lewat link; halamannya bukan jalur resmi, jadi kegagalannya tidak boleh menghalangi cara lain. Alamat folder pengguna tidak dicatat di log dan tidak ditulis di kode atau uji.
- `CocokFolder` hanya mengusulkan pasangan RHK dan folder: lewat kata-katanya, lalu lewat nomornya bila nomor folder pengguna terbukti mengikuti nomor RHK. Bila pengguna harus memilih, bunyi RHK-nya ditampilkan utuh, bukan hanya sebutan pendeknya. Yang meragukan tidak dipilihkan, semuanya baru terpasang sesudah tombol Pasang, dan tautan yang sudah ada tidak ditimpa. Nama folder yang harus dipilih ditulis utuh, tidak dipotong.
- Folder lama tidak dipasang sendiri bila dua periode terakhir RHK itu memakai folder berbeda (`Skp.folderBerganti`), kecuali pengguna memilih Tetap Sama (`SkpKendali.folderTegas`). Mengganti kebiasaan folder tidak boleh menghilangkan jumlah yang sudah disiapkan (`aturFolder`).
- Susunan SKP mengikuti ruang (`ruang()`: lebar layar dibagi ukuran huruf), bukan ukuran huruf saja. `SkpTest.ukuran*` memeriksa sepuluh ukuran layar dan huruf: tidak boleh ada teks terpotong, kata terpenggal, atau tombol keluar layar.
- Teks SKP: kalimat penjelasan diakhiri titik; judul, keterangan di baris, dan butir tidak.
- Menu kotak empat: yang dibaca, lalu yang diatur, lalu Hapus; keadaannya ditulis di ujung baris. Catatan Atasan bisa diketuk menuju RHK-nya.
- SKP yang belum pernah dibaca memakai susunan halaman utama juga: kepala biru dengan tombol Mulai dan urutan periode berlingkaran kosong (`PenandaKosong`), tanpa bilah judul dan panah kembali (kembalinya lewat tombol bawaan perangkat), tanpa kartu langkah bernomor dan tanpa tombol lain (diminta pemilik).
- Halaman utama SKP: kepala biru (`SkpKepala`, mandala beranda, tanpa garis emas) berisi satu tugas, ruas kemajuan, dan satu tombol putih (`TombolPutih`); di bawahnya urutan periode (`UrutanSetahun`), satu baris Rincian RHK, lalu waktu dibaca. Target setahun dan catatan atasan ada di halaman Rincian RHK; jangan dikembalikan ke halaman utama. "Sudah" dan "Sisa" di sana dihitung dari realisasi (`Skp.capaian`). Pilihan yang jarang dipakai ditaruh di menu kotak empat.
- Ringkasan hanya di perangkat (`noBackupFilesDir/skp.json`); nama dan NIP (pegawai maupun atasan) tidak dibaca, hanya catatan di kolom Feedback. Portal tetap hidup di balik halaman SKP supaya tidak perlu OTP lagi.
- Pencocokan aktivitas ke RHK dihapus atas permintaan pemilik; jangan ditambahkan lagi tanpa diminta. Jangan mengirim teks SKP ke penyedia AI tanpa persetujuan pemilik.
- Pengingat (`util/SkpPengingat.kt`) memakai ringkasan terakhir di perangkat, bisa dimatikan di menu kotak empat, dan tidak membuka e-Kinerja sendiri.
- Urutan setahun: empat triwulan, lalu periode tahunan (final). Yang tahunan baru ditagih sesudah semua triwulan ada; realisasinya diusulkan dari jumlah triwulan dan rencana aksinya tidak diwajibkan.
- Membuat periode memakai satu mesin yang sama (`isiLangkah`): Penagaya membuka formulir dan memilihkan periodenya, pengguna menekan OK. Periode dan rencana aksi yang sudah ada dilewati supaya tidak dobel. Target usulan adalah sisa target setahun, bukan salinan triwulan lalu.
- RHK disebut dengan kata kuncinya (`Skp.sebutan`, mis. "RHK RKT/RKO"), bukan nomor; bunyi lengkapnya tetap ditampilkan di kartunya. Angka selisih selalu diberi kata "Kurang" atau "Lebih".
- Periode yang dibuat pengguna sendiri di e-Kinerja dikenali saat daftar periodenya terbuka di portal (`SkpKendali.amati`): hanya membaca, tidak menyentuh halaman, dan tidak memindahkan pengguna.
- Penulisan: judul, tombol, menu, dan istilah SKP memakai huruf besar di awal kata (Rencana Hasil Kerja, Rencana Aksi, Bukti Dukung, Tahunan (Final)); kalimat penjelasan ditulis seperti kalimat biasa.
- Daftar RHK di halaman SKP (rincian, isi triwulan, buat periode) memakai `KartuDaftar` + `BarisRhk`: judul kolom sekali di atas, satu RHK satu baris, keterangan hanya bila ada yang perlu diperhatikan, rincian muncul saat namanya diketuk. Jangan kembalikan kartu besar per RHK atau tulisan yang berulang di tiap baris.
- Tata letak halaman SKP: tepi kartu, tombol utama, dan sakelar 16dp dari layar; isi kartu 14dp; kendali di kanan baris selebar `lebarKanan()` untuk semua baris; judul kolom di atas kartu. `SkpTest.tepinyaLurus` menjaga kesejajarannya. Kolom Realisasi melebar atau turun bersama, tidak pernah satu kolom saja (`SkpTest.kolomTetapSejajar`); isian sebaris yang kepanjangan diakhiri titik-titik. Uji tampilan dengan satuan yang panjang juga (dokumentasi, laporan), bukan hanya "berkas".
- Tombol kecil di SKP (Ubah Nama, Lewati, Jeda) memakai `TeksKetuk`/`TombolPil` yang berwadah; jangan menulis tombol berupa tulisan polos. Tulisan di dalam wadah ditengahkan dengan `Modifier.hurufTengah`, yang menengahkan tinggi huruf besarnya.
- Tombol di SKP dipilah menurut perannya, satu tindakan satu rupa. Biru timbul (`tombolTimbul`): langkah yang diharapkan dari pengguna di halaman atau lembar itu (Isi, Buat, Pasang, Perbarui, Cocokkan, Nyalakan, Selesai sesudah menyunting). Putih (`tombolDatar`): pasangannya dan pilihan sampingan (Tutup, Batal, Lewati, Tetap Sama, Ubah Nama, Arti Istilah). Biru muda (`tombolLembut`): tombol yang berulang di tiap baris RHK (Pakai, Lengkapi, Pilih Folder), supaya daftarnya tidak berat. Perbarui selalu `TombolPerbarui`. Tinggi: utama 50dp, selebar halaman 46dp, lain 44dp, di baris 40dp, kecil 36dp.
- Pesan singkat (`PortalSnack`) di halaman SKP muncul di atas bilah bawah. Keterangan di bawah tombol utama yang isinya berganti memakai `KetBawah(tetap = true)` supaya tombolnya tidak naik turun.
- Bukti Dukung menampilkan nama folder dan asalnya, bukan alamatnya; alamatnya terlihat bila nama itu diketuk. Nama yang belum dikenal dibaca dari halaman folder yang dibagikan (`SkpKendali.kenaliNama`).
- RHK tiap pegawai berbeda, jadi sebutannya tidak boleh ditulis tetap untuk satu jabatan. RHK tidak memakai ikon: di depannya nomor persis seperti di SKP (boleh tidak berurutan) di atas warna pastel yang berbeda tiap RHK (`NomorRhk` di `ui/SkpIkon.kt`, `Skp.warna`). Kotaknya sendiri putih bergaris tipis (`KotakRhk`); jangan dikembalikan berwarna seluruhnya, karena hijau dan jingga di SKP berarti lengkap dan kurang. Warna nomornya sama di semua periode dan tidak membawa arti. Nama RHK bisa diganti pengguna di halaman RHK; tersimpan di `SkpSemua.khas`, tidak dikirim ke e-Kinerja.
- Singkatan lazim penyuluh di sebutan RHK: Bimluh (Bimbingan/Penyuluhan) dan Monev (Monitoring/Evaluasi).
- Kuantitas periode tahunan selalu jumlah realisasi triwulannya, tidak pernah diusulkan dari target setahun. Bila di bawah target, kekurangannya ditulis ("Kurang 27 dari 135"), tetapi tetap boleh diisi.
- Angka di penghitung bisa diketuk lalu diketik; tombol kurang dan tambah tetap ada. Dikosongkan berarti angka semula.
- RHK yang siap diisikan ditandai centang kecil di sudut nomornya, di luar angkanya; yang menunggu disebut namanya di bawah tombol (`Skp.kalimatMenunggu`).
- Di halaman RHK, target yang ditulis adalah milik periodenya; "RHK Berikutnya" hanya menuju RHK yang belum lengkap dan bisa diisi.
- Saat formulir sudah terisi, penanda di header berbunyi "OK 12/70" (urutan formulirnya) dengan warna yang sama seperti bingkai tombol OK di halaman.
- Tiap triwulan boleh mengambil sebagian RHK saja, asal setahun semua RHK di SKP terpenuhi (aturan dari pemilik). e-Kinerja hanya menampilkan RHK yang diambil di periode itu dan menomorinya ulang, jadi nomornya bisa berbeda dari Detil SKP; RHK selalu dicocokkan lewat bunyinya. RHK yang tidak ada di satu triwulan dihitung nol di situ, bukan "belum diketahui".
- Semua RHK di SKP selalu ditawarkan saat membuat triwulan, dan pengguna memilih berapa yang diambil (diminta pemilik): Lewati Semua atau Ambil Semua sekali ketuk, lalu satu-satu. Daftarnya dari Detil SKP (`SkpTahun.susunan`), dibaca paling akhir sesudah semua periode tersimpan; kegagalannya tidak boleh menggagalkan bacaan. Triwulan yang belum dinilai bisa ditambah lewat "Ambil RHK Lain". RHK yang tidak pernah diambil diingatkan sebelum Tahunan (Final) (`Skp.terlewat`). Nomor yang ditampilkan adalah nomor Detil SKP (`SkpKendali.nomor`), sama dengan nomor folder; `SkpRhk.no` milik periodenya jangan diganti, karena mesin memakainya untuk mencari baris di halaman.
- Jumlah dan bunyi RHK berbeda di tiap pengguna: jangan pernah menanam jumlah, tulisan, atau nomor RHK di kode. RHK dikenali dari `SkpRhk.kunci`; dua RHK berbunyi sama dibedakan dengan `ulang` (`Skp.luruskanUlang`). Jenis RHK (Individu, Tim Kerja, Bersama) hanya dibuang bila ditulis di elemennya sendiri, karena kalimat RHK bisa berakhir dengan kata yang sama.
- RHK yang target setahunnya sudah tercapai di periode lain tidak ditagih dan tidak ditawarkan lagi (`Skp.cukup`), termasuk di pengingat. Yang sudah mulai diisi di periode itu tetap harus dilengkapi, dan periode tahunan tetap diisi. Pengguna selalu bisa mengikutkannya sendiri.
- SKP tahun baru (`SkpTugas.BuatSkp`): Penagaya membuka "Tambah Periode SKP" dan mengisi tanggal serta Pendekatan, pengguna menekan OK. Rentang yang sudah ada di Daftar SKP, walau hanya sebagian, tidak dibuat lagi. Pendekatan hanya ditandai bila diketahui dari SKP sebelumnya; bila tidak, pengguna yang memilih.
- Tahun berjalan yang belum punya SKP tampil sebagai halamannya sendiri dan diingatkan di bulan Januari; pekerjaan tahun lalu tetap ada di bawahnya. SKP tahun depan tidak ditawarkan sebelum tahunnya dimulai, karena e-Kinerja belum membukanya (`Skp.bisaBuat`).
- SKP yang masih Draf atau Pengajuan (`SkpInduk`) menampilkan langkah penyiapannya, bukan tagihan triwulan. Ajukan SKP selalu ditekan pengguna di e-Kinerja.
- Realisasi Waktu adalah lama pengerjaan di periodenya, jadi usulan Penagaya tidak boleh melebihi panjang periodenya (`Skp.waktuWajar`): 3 bulan untuk triwulan. Periode tahunan menjumlahkan triwulan yang terisi, sehingga kegiatan rutin menjadi 12 bulan dan pekerjaan sekali jadi tetap sependek pengerjaannya. Isian yang sudah ada di e-Kinerja tidak diubah.
- Pilihan Susun RHK di menu hanya tampil saat diperlukan (`SkpSusun.tampil`): SKP tahun berjalan belum ada atau masih Draf, atau mulai Oktober untuk tahun depan.
- Susun RHK (`util/SkpSusun.kt`, `ui/SkpSusun.kt`) dimulai dari kosong; RHK tahun lalu tidak dibawa dan tidak ditawarkan (diminta pemilik). Isiannya sama dengan formulir Tambah RHK dan Tambah Indikator: Rencana Hasil Kerja, Jenis (Utama atau Tambahan), lalu Indikator dan Target untuk Kuantitas, Kualitas, dan Waktu. Indikator tersusun sendiri dari bunyi RHK dan ikut berubah selama RHK-nya diketik (`SkpSusun.indikator`, diminta pemilik): "Tersusunnya laporan" menjadi "Jumlah laporan yang disusun", "Persentase laporan yang sesuai ketentuan", "Jangka waktu penyelesaian laporan". Tanpa AI; bunyi yang polanya tidak dikenali memakai kalimat umum (`SkpSusun.UMUM`), dan yang sudah diubah pengguna tidak ditimpa. Kualitas harus mengukur mutu ("sesuai ketentuan"), bukan jumlah. Targetnya tetap diisi sendiri, dengan pilihan sekali ketuk untuk Kualitas dan Waktu (`SkpSusun.TARGET`); Kuantitas tidak diberi pilihan. Urutannya diubah di mode Ubah Urutan, dan nomornya mengikuti tempatnya. Susunannya ikut Backup & Restore (`SkpSusun.cadangkan`); ringkasan SKP dari e-Kinerja tetap tidak ikut. Tersimpan di perangkat sambil diketik, tidak ikut terhapus oleh Hapus Ringkasan. RHK atasan dipilih belakangan, sesudah ada di e-Kinerja; satu RHK atasan boleh dipakai banyak RHK.
- Ambil RHK dari Berkas (`util/BerkasTabel.kt`, `util/DaftarRhk.kt`, `ui/SkpAmbil.kt`): hanya .xlsx dan .docx, ditambah tempel tulisan (dipilih pemilik; PDF tidak dibuat). Berkasnya dibaca sekali, tidak disalin dan tidak dikirim; yang tersimpan hanya daftar RHK-nya. Kolom dikenali dari judulnya, tidak dari letaknya, dan tidak ada RHK, jenjang, atau jabatan yang ditulis tetap di kode. Baris dan kolom tersembunyi dibuang karena di edaran isinya sering keliru; sel gabungan diisi; RHK yang selnya kosong ikut di atasnya. Bila tabelnya berjenjang, pengguna memilih jenjangnya dulu. Nomor di daftar (mis. 1.1) hanya untuk memilih dan ditulis "No. 1.1 di daftar"; nomor RHK-nya tetap menurut urutan. Target yang tidak jelas ("RKT 1 RKO 28", "1 atau kondisional") tidak ditebak: dikosongkan dan tulisannya ditunjukkan. Kolom angka tanpa judul baru dipakai sebagai target sesudah pengguna mengiyakan. Berkas edaran pemilik tidak boleh masuk repo; uji memakai `BerkasContoh`.
- Di Susun RHK, Kuantitas, Kualitas, dan Waktu wajib terisi ketiganya, dan Lampiran wajib ada (diminta pemilik); jangan ditambah pilihan untuk melewatinya. Lampiran (`SkpSusun.LAMPIRAN`: Dukungan Sumber Daya, Skema Pertanggungjawaban, Konsekuensi) sekali untuk satu SKP, dimulai dari kosong dengan tombol Pakai Template (hanya mengisi bagian yang kosong; kalimatnya umum, tanpa menyebut jabatan atau kantor tertentu), letaknya sesudah semua RHK, dan dicadangkan dengan kunci sendiri (`skpLampiran`). Target di e-Kinerja satu kolom, mis. "61 Dokumen RKT dan RKO", jadi angka dan satuannya jangan dipisah. Pilihan RHK atasan di sana tampil per indikator.
- Membuat folder di Drive (`util/FolderDrive.kt`, `ui/SkpFolder.kt`): satu Folder Utama dan satu folder tiap RHK, bernama nomor dan bunyi RHK di e-Kinerja. Izinnya hanya `drive.file`, diminta saat tombolnya diketuk; jangan memperluas izinnya, menyimpan kunci masuknya, atau mencatat nama dan alamat folder di log. Urutannya selalu RHK dulu, baru folder: ditawarkan di halaman utama (`KartuFolder`) dan di triwulannya, sesudah RHK terbaca dan belum satu pun punya folder. Hanya untuk RHK yang belum punya folder; tidak ada folder yang dihapus atau ditimpa. Tiap folder ditandai tahun SKP dan sidik RHK-nya di `appProperties`, dan sebelum membuat, folder yang sudah ada dicari dulu (`FolderDrive.cari`) supaya tidak dobel walau prosesnya terputus, ringkasannya dihapus, atau HP-nya berganti; jangan hapus langkah ini. Yang sudah jadi langsung dicatat (`pasangBuatan`) walau belum semuanya. Folder Utama yang sudah tidak ada dibuat lagi, bukan ditolak. Folder Utama dan pasangan foldernya terpisah tiap tahun (`folderUtama(t)`). Berbagi lewat link selalu langkah tersendiri yang diketuk pengguna.
- Aplikasinya sudah In production di Google Cloud (proyek `penagaya`) tanpa verifikasi nama dan logo, jadi fitur ini ikut di rilis (`FolderDrive.TERBIT`). Jangan mengunggah logo, menambah lingkup izin, atau mengembalikannya ke Testing tanpa persetujuan pemilik. Bagian "Khusus APK Uji" sudah ditutup atas permintaan pemilik: APK uji sama persis dengan rilis, jangan ditambahkan lagi. `SkpKendali.bukaUji` hanya dipakai uji otomatis.
- Kepala halaman utama SKP selalu berisi satu langkah berikutnya, dan langkah itu tidak boleh muncul dua kali di halaman yang sama (diminta pemilik: jangan membingungkan pengguna baru). Urutannya: RHK, folder, lalu bukti dukung. Selama folder belum ada, kepalanya "Buat Folder Dulu", bukan "Lengkapi".
- Halaman e-Kinerja tampil apa adanya di semua layar. Tampilan ringkas (kartu) pernah dicoba dan dihapus atas permintaan pemilik karena membingungkan; jangan ditambahkan lagi.
- Sesi e-Kinerja: portal tetap hidup selama halaman SKP terbuka, juga sesudah tombol kembali (`SkpDanPortal`). Pembersihannya harus tuntas untuk bkn.go.id lewat `SesiPortal.bersihkan` (cookie, cache, dan localStorage; `deleteOrigin` tidak menyentuh localStorage), saat portal dibuka dalam mode privat, saat Masuk Ulang, dan saat ditutup. Halaman "login melalui ASN Digital" (`KELUAR`) berarti e-Kinerja menolak sesinya; tawarkan Masuk Ulang sekali, jangan dibiarkan berputar. Mesin tidak berpindah halaman selama data halaman itu masih dimuat (`memuat` di skp.js, dengan hitungan dari `pantau.js` yang dipasang `PantauHalaman` sebelum halamannya jalan; hanya menghitung, tidak membaca isinya).
- Pendekatan kualitatif tidak punya Kuantitas: target dan realisasinya uraian, kolomnya boleh lebih dari satu baris, dan isinya tidak dikarang.

## Backup dan Menu lainnya

- Keadaan backup (`util/StatusBackup.kt`, `ui/BackupLembar.kt`): Belum, Nyala, atau Terhenti; tampil sebagai lencana di ikon Backup, dan sebagai baris jingga di menu hanya saat terhenti. Kegagalan tidak pernah menghapus `backup_uri`; backup dicoba lagi di perubahan berikutnya. Statusnya di berkas prefs sendiri supaya tidak ikut ke berkas backup.
- Berkas lama yang isinya lebih banyak daripada data di HP tidak boleh langsung dipakai (akan tertimpa); pulihkan dulu. Selama `MainViewModel.memulihkan`, backup otomatis menunggu.
- Susunan menu (pilihan pemilik): Bukti Dukung, Catatan, Kamera GPS, Pena AI; ASN Digital, SSO Kemenag, e-PA, Pusaka; Pi7 Image, Backup, Restore, Info. Semua labelnya satu ukuran.
- Dialog harus utuh di HP mendatar: isinya bergulir, tombolnya tetap di bawah (`layarPendek()`). Hari dimulai Ahad; yang merah hanya Ahad dan libur nasional, Sabtu tidak.

## Font Arab, Mode Mimbar, dan pembaruan aplikasi

- `amiri_regular.ttf` dan `amiri_bold.ttf` bukan Amiri 1.000 apa adanya; dibuat dengan `python3 tools/perbaiki_amiri.py asli.ttf hasil.ttf` (dibantu `tools/jarak_harakat.py`): tanda waqaf dan madd, huruf berharakat tidak ditumpuk, lam-alif (لا) selalu menyilang, jarak antarharakat, dan koma Arab biasa di HP berbahasa Indonesia (aslinya memakai koma Melayu yang mirip mim). Kalau font diganti, jalankan lagi dan lihat `amiri-ayat.png`.
- Mode Mimbar (`ui/PenaMimbar.kt`) dipakai Pena AI dan Catatan. Layar wajib tetap menyala selama terbuka dan kembali normal sesudah ditutup.
- Pembaruan diunduh di dalam aplikasi (`util/UnduhPembaruan.kt`, `ui/UpdateDialog.kt`), bukan lewat peramban. Berkasnya diperiksa (ukuran, SHA-256, paket, tanda tangan) sebelum dibuka ke pemasang Android. Di APK uji, Cek Pembaruan selalu menawarkan rilis resmi supaya alurnya bisa dicoba.
- Pemberitahuan pembaruan (`PemberitahuanPembaruan`) tampil di tengah layar dengan dua pilihan saja, Perbarui Sekarang dan Nanti; tidak ada "Lewati Versi Ini" (diminta pemilik). Nanti berarti muncul lagi 6 jam kemudian (`UpdateChecker.JEDA_NANTI_MS`). Hanya muncul di beranda: halaman baru yang menutupi beranda wajib ditambahkan ke `diBeranda` di akhir `MainScreen`. Menutupnya saat mengunduh tidak menghentikan unduhan.
- Naskah lisan (`util/PenaNaskah.kt`): nukilan gundul diberi harakat hanya bila hurufnya sama persis, ayat memakai ejaan imla'i, bait per larik, rujukan kitab pindah ke daftar sumber. `PELAJARAN_JAWA` berasal dari suntingan pemilik atas khutbah Jawa; tambah di sana bila ada koreksi baru. Terjemah firman Allah memakai ngoko luhur (sira, -Ku).
- Bahasa Jawa Pena AI: patokan utamanya mudah dimengerti (`JAWA_GAMPANG`), bukan indah. Setiap jawaban Jawa dibaca ulang, lalu kata yang asing diganti (`kataSulit`). Kata sulit yang dilaporkan pemilik ditambahkan ke daftar `KRAMA`.
- Pelajaran dari khutbah tahun baru 2027 (`PenaNaskah.ATURAN_LISAN`, `util/PenaTafsir.kt`, dijaga `PenaKhutbahTahunBaruTest`): penulis Tafsir Al-Jalalain ditentukan dari surahnya (al-Baqarah sampai al-Isra' as-Suyuthi, selebihnya al-Mahalli), jangan menulis keduanya sekaligus; nukilan tafsir dipasang tepat di bawah ayatnya; rantai "سمعت فلانا يقول" tidak dibacakan; harakat dilengkapi per kata yang bolong, dan kata yang sudah lengkap tidak diganti; di khutbah dan kultum daftar sumber hanya memuat yang benar-benar dinukil (jumlah sumber yang dicari tidak dikurangi).
- Usulan bahasa Jawa dari AI lain yang sudah disaring (1 Januari 2027, disetujui pemilik): dipasang krana → amargi (kecuali "krana Allah"), sliramu → panjenengan, dina/kang/bali hanya di narasi dan berhuruf kecil. Sengaja TIDAK dipasang: ejaan "Pengeran", "boten kiyat" → "apes", larangan semua krama untuk diri sendiri (krama andhap tetap dipakai), templat tema khutbah, dan pilihan gaya bahasa.
- Permintaan membetulkan di obrolan yang sama (`util/PenaRevisi.kt`) menyunting naskah yang ada baris demi baris; teks Arab, ayat, dan rujukan terkunci, tanpa pencarian sumber. Jangan pernah menulis naskah baru untuk permintaan seperti ini.
- Periksa Naskah (`util/PenaPeriksa.kt`, `ui/PenaPeriksaUi.kt`) hanya menunjukkan kesalahan; naskah baru berubah sesudah pengguna mengetuk Betulkan. Ayat dicocokkan ke mushaf oleh aplikasi. Teks Arab selain harakat dan saran susunan dari AI tidak pernah dipasang, cukup ditunjukkan. Jangan menyatakan nukilan kitab sudah cocok dengan kitabnya.
- Koreksi Saya (`util/PenaKoreksi.kt`): permintaan "kata A ganti B" dikerjakan aplikasi tanpa AI, lalu ditawarkan untuk diingat. Yang diingat berlaku per bahasa naskah, disebut di perintah AI, dipastikan lagi sesudah naskah jadi, dan ikut Backup (`penaKoreksi`). Ayat, teks Arab, dan rujukan tidak disentuh.
- Tombol halaman Pena AI memakai `PenaTombol` (hijau, putih bergaris, hijau muda) dan `DuaTombol` yang menumpuk di huruf besar.
- Jadikan Bentuk Lain (`util/PenaJadikan.kt`): kultum, poin ceramah, dan uraian aktivitas dibuat dari naskah yang ada tanpa pencarian sumber. AI hanya menaruh penanda `{{BLOK n}}`; pengantar, teks Arab, rujukan, dan terjemah disalin aplikasi. Kalimat yang menyebut ayat atau tokoh di luar naskah dibuang. Uraian mengisi formulir Aktivitas, pengguna yang menyimpan.
- Sudah Disampaikan (`util/PenaSampai.kt`): hanya diisi pengguna, ikut Backup (`penaSampai`). Peringatan muncul bila permintaan menyebut tempat yang tercatat dengan tema yang sama; jangan muncul di luar itu.
- Saran Tema (`util/PenaSaranTema.kt`): paling banyak dua, hanya dalam 10 hari menjelang hari besar Islam. Di hari biasa halaman awal tetap bersih.
- Tombol di bawah jawaban Pena AI: tiga yang utama terlihat, sisanya di titik tiga (Lainnya). Jangan menambah tombol yang tersembunyi di luar tepi layar.
- Halaman baru Pena AI memakai `PenaPage(sempit = true)`, tombol utama di `BilahBawah`, dan `PitaUrungkan` sesudah menghapus dari daftar. Pilihan (bukan aksi) bertanda centang, tidak hijau penuh.
- Ingatan dari Periksa Naskah (`PenaPeriksa.layakDiingat`, pilihan pemilik): hanya ragam bahasa dan ejaan, tidak ada yang tercentang lebih dulu, dan disimpan sebagai pertimbangan (`Butir.selalu = false` beserta contoh kalimat). Aplikasi tidak pernah mengganti kata jenis ini sendiri. Jangan memperluasnya ke arti, terjemah, ayat, harakat, nama ulama, atau susunan.

<div align="center">

<img src="docs/icon.png" alt="Logo Penagaya" width="110" />

# Penagaya

**Asisten kerja harian di HP untuk Penyuluh Agama dan ASN.**<br/>
Catat aktivitas, susun laporan & bukti dukung, lengkapi SKP e-Kinerja, ambil foto bertanda GPS, dan buka portal dinas dari satu aplikasi.

<a href="https://github.com/suryaqalandar/penagaya/releases/latest"><img src="docs/unduh.webp" alt="Unduh Penagaya, gratis untuk Android 8.0 ke atas" width="520" /></a>

[![Rilis terbaru](https://img.shields.io/github/v/release/suryaqalandar/penagaya?label=Rilis&color=0f9d76)](https://github.com/suryaqalandar/penagaya/releases/latest)
[![Build APK](https://github.com/suryaqalandar/penagaya/actions/workflows/android-build.yml/badge.svg)](https://github.com/suryaqalandar/penagaya/actions/workflows/android-build.yml)
[![Jumlah unduhan](https://img.shields.io/github/downloads/suryaqalandar/penagaya/total?label=Unduhan&color=0f6b52)](https://github.com/suryaqalandar/penagaya/releases)
![Android 8.0+](https://img.shields.io/badge/Android-8.0%2B-3ddc84?logo=android&logoColor=white)
![Kotlin](https://img.shields.io/badge/Kotlin-Jetpack%20Compose-7f52ff?logo=kotlin&logoColor=white)

</div>

---

## Tangkapan Layar

<div align="center">

| Beranda (Terang) | Beranda (Gelap) | Menu & Layanan |
| :---: | :---: | :---: |
| <img src="docs/screenshots/beranda_terang.webp" alt="Beranda mode terang" width="200" /> | <img src="docs/screenshots/beranda_gelap.webp" alt="Beranda mode gelap" width="200" /> | <img src="docs/screenshots/menu_utama.webp" alt="Menu dan layanan" width="200" /> |
| **Aktivitas** | **SKP e-Kinerja** | **Pengisian SKP** |
| <img src="docs/screenshots/aktivitas.webp" alt="Daftar aktivitas" width="200" /> | <img src="docs/screenshots/skp.webp" alt="Halaman utama SKP setahun" width="200" /> | <img src="docs/screenshots/skp_isi.webp" alt="Menyiapkan isian SKP triwulan" width="200" /> |
| **Pilih RHK** | **Susun RHK** | **Kalender 3-in-1** |
| <img src="docs/screenshots/skp_rhk.webp" alt="Memilih RHK yang diambil di satu triwulan" width="200" /> | <img src="docs/screenshots/skp_susun.webp" alt="Menyusun RHK dan Lampiran SKP tahun baru" width="200" /> | <img src="docs/screenshots/kalender.webp" alt="Kalender Masehi, Hijriah, dan pasaran Jawa" width="200" /> |
| **Bukti Dukung** | **Kamera GPS** | **Pena AI** |
| <img src="docs/screenshots/bukti_dukung.webp" alt="Formulir Bukti Dukung" width="200" /> | <img src="docs/screenshots/kamera_gps.webp" alt="Tiga gaya bingkai Kamera GPS" width="200" /> | <img src="docs/screenshots/pena_ai.webp" alt="Pena AI" width="200" /> |

<sub>Nama, angka, dan lokasi di gambar adalah data contoh. Tampilan SKP dan Kalender di gambar mengikuti <a href="#segera-di-versi-berikutnya">versi berikutnya</a>.</sub>

</div>

---

## Fitur Utama

| | Fitur | Yang bisa dilakukan |
| :---: | --- | --- |
| 📝 | **Aktivitas & Laporan** | Catat, cari, dan saring aktivitas per bulan; pakai template uraian kerja; ekspor laporan ke **PDF** (dengan pratinjau) dan **Word** dengan tanda tangan Pegawai & Atasan (digambar di layar atau diambil dari foto). |
| 📎 | **Bukti Dukung & PDF** | Buat bukti dukung yang otomatis terisi dari profil (Nama, NIP, Jabatan, Golongan), dengan template kegiatan yang bisa disimpan, foto dokumentasi, dan pratinjau PDF. |
| ✅ | **SKP e-Kinerja** | Baca semua periode SKP, lihat RHK yang belum lengkap atau kurang dari target, lalu isi Bukti Dukung dan Realisasi beberapa RHK sekaligus dari HP. Juga membantu membuat periode triwulan, tahunan (final), dan SKP tahun baru, memilih folder Google Drive, serta mengingatkan sebelum batas waktu. Lihat [cara kerjanya](#cara-kerja-skp-e-kinerja). |
| 📷 | **Kamera GPS** | Tiga gaya bingkai foto: **Minimal Glass** (bawaan), **Editorial Clean**, dan **Compact Pro**, berisi jam, tanggal dan hari, alamat lengkap, koordinat, catatan, dan mini-map. Gaya terakhir yang dipilih diingat. Panel GPS menampilkan sinyal, akurasi, arah kompas, ketinggian, tanggal Hijriah, dan koordinat DD/DMS. |
| 📅 | **Kalender 3-in-1** | Masehi, Hijriah, dan Pasaran Jawa dalam satu tampilan, lengkap dengan hari libur nasional & cuti bersama (SKB), penanda aktivitas, dan pengingat kegiatan. |
| 🗒️ | **Catatan** | Tulis catatan dengan kartu berwarna, favorit, dan ekspor PDF. Naskah bisa dibuat dengan Pena AI atau aplikasi AI pilihan Anda, seperti Gemini, ChatGPT, dan Claude. |
| ✒️ | **Pena AI** *(tahap uji & pengembangan)* | Untuk saat ini dibuka terbatas bagi pengguna yang diizinkan Pengembang. Asisten keagamaan yang membuka kitab sebelum menjawab: ayat dengan terjemah Kemenag, tafsir, qaul ulama dari kitab mu'tabar beserta teks Arabnya, bahtsul masail, dan artikel. Bisa menyusun khutbah (Indonesia/Jawa), kultum, artikel, terjemah, dan uraian Lapkin. Panjang jawaban bisa dipilih (Pendek–Detail), ada Mode Mimbar dan tombol lapor jawaban keliru. Memakai kunci API milik pengguna (Gemini gratis dengan akun Google, atau SandBase, Mnemonic Router, Claude, OpenAI). |
| 🌐 | **Portal Layanan** | Buka **e-PA (Simpenais)**, **Pusaka**, **SSO Kemenag**, **ASN Digital (BKN)**, dan **Pi7** tanpa keluar aplikasi; unggah foto (dikompres otomatis ≤ 100 KB) dan PDF dari Google Drive. Ada tampilan desktop yang memenuhi layar dan tombol mengambang saat HP mendatar. |
| ⏰ | **Pengingat** | Pengingat kegiatan dari kalender, batas waktu SKP, dan jam presensi Pusaka (hanya mengingatkan; presensi tetap dilakukan sendiri). |
| 💾 | **Backup & Restore** | Cadangkan dan pulihkan aktivitas, catatan, dan profil dalam format JSON. |
| 🌗 | **Ringan & Responsif** | Tema terang/gelap; rapi di HP dan tablet, tegak maupun mendatar, serta di semua ukuran huruf; hemat memori. |

> **Pena AI masih dalam tahap uji dan pengembangan.** Jawabannya diperiksa otomatis terhadap kitab, tetapi tetap perlu ditelaah sebelum dipakai, terutama untuk keputusan hukum. Untuk persoalan praktis, pastikan kepada kiai atau lembaga bahtsul masail setempat.

---

## Segera di Versi Berikutnya

Sudah selesai dibuat dan sedang diuji, belum ada di APK yang bisa diunduh sekarang.

| | Fitur | Yang baru |
| :---: | --- | --- |
| ✅ | **Halaman SKP** | Menunjukkan satu langkah berikutnya yang perlu dikerjakan, dengan urutan triwulan sampai Tahunan (Final) di bawahnya. |
| 🔢 | **Pilih RHK** | Semua RHK di SKP ditawarkan saat membuat triwulan, dan Anda bebas mengambil atau melewatinya. RHK yang belum pernah diambil akan diingatkan. |
| 📁 | **Folder RHK** | Folder di Google Drive dibuatkan sesuai nomor dan nama RHK. Folder yang sudah ada bisa dicocokkan sekaligus. |
| 📝 | **Susun RHK** | Siapkan RHK, Indikator, Target, dan Lampiran untuk SKP tahun baru. Susunannya ikut Backup & Restore. |
| 📅 | **Kalender** | Tampilan berkotak seperti kalender dinding: tanggal Masehi, Hijriah, dan pasaran di setiap kotak. |
| 🔧 | **Perbaikan** | Pengingat presensi datang dan pulang tidak tertukar lagi, ASN Digital dan e-PA lebih lancar dibuka, dan PDF dari e-PA dinamai sesuai tanggal kegiatannya. |

---

## Cara Kerja SKP e-Kinerja

1. Buka **Menu lainnya → SKP e-Kinerja**, lalu masuk ke ASN Digital dengan akun Anda sendiri, termasuk kode OTP.
2. Penagaya membaca semua periode dan menunjukkan RHK yang belum lengkap.
3. Tentukan jumlah berkas dan folder Google Drive-nya.
4. Penagaya membuka formulir e-Kinerja dan mengisinya; Anda memeriksa lalu menekan **OK**. Bila sakelar **OK Otomatis** dinyalakan, OK untuk isian yang sudah disiapkan ditekan oleh Penagaya.

Yang tetap Anda lakukan sendiri: mengunggah berkas ke Google Drive, menekan OK saat membuat SKP atau periode baru, dan mengajukan SKP ke atasan. Ringkasan SKP hanya disimpan di perangkat dan tidak ikut di berkas backup.

> Fitur ini masih baru. Periksa kembali isian Anda di e-Kinerja sesudah pengisian selesai.

---

## Cara Memasang di HP

1. Ketuk tombol **Unduh Penagaya** di atas, atau buka halaman **[Rilis Terbaru](https://github.com/suryaqalandar/penagaya/releases/latest)**.
2. Di bagian **Assets**, unduh salah satu APK:
   - `Penagaya-vX.X-universal.apk`: **disarankan**, cocok untuk semua HP.
   - `Penagaya-vX.X-arm64-v8a.apk`: lebih kecil, untuk HP 64-bit (hampir semua HP sekarang).
   - `Penagaya-vX.X-armeabi-v7a.apk`: untuk HP 32-bit lama.
3. Buka file APK lalu izinkan **Instal dari sumber tidak dikenal** jika diminta.
4. Untuk memperbarui, cukup pasang APK versi baru: aplikasi lama tertimpa dan **data tetap aman**.

> Aplikasi ini belum tersedia di Google Play Store.

---

## Untuk Pengembang

<details>
<summary><b>Teknologi yang digunakan</b></summary>

| Komponen | Teknologi |
| --- | --- |
| Bahasa | Kotlin 2.2 |
| UI | Jetpack Compose + Material 3 |
| Arsitektur | MVVM (ViewModel, StateFlow) |
| Database | Room + KSP |
| Preferensi | Jetpack DataStore |
| Kamera & Lokasi | CameraX, ExifInterface, Play Services Location |
| Ekspor Dokumen | iText PDF, Apache POI |
| Jaringan | OkHttp |
| Web | WebView (portal), Custom Tabs (memilih folder Google Drive) |
| AI | Gemini, SandBase, Mnemonic Router, Claude, OpenAI (kunci API pengguna) |
| Huruf | Inter (antarmuka), Source Serif 4 (bacaan), Amiri (Arab) |
| Peta | Leaflet (lokal) |
| Serialisasi | Gson |

</details>

<details>
<summary><b>Build sendiri</b></summary>

Prasyarat: Android Studio terbaru, JDK 17, perangkat Android 8.0 (API 26) ke atas.

```bash
git clone https://github.com/suryaqalandar/penagaya.git
cd penagaya
./gradlew assembleDebug        # Windows: gradlew.bat assembleDebug
```

**Build otomatis:** setiap push ke `main` membuat APK rilis bertanda tangan lewat GitHub Actions dan mengunggahnya ke [Releases](https://github.com/suryaqalandar/penagaya/releases). APK uji dari cabang lain bisa dibuat manual dari tab [Actions](https://github.com/suryaqalandar/penagaya/actions/workflows/android-build.yml) → *Run workflow* → `release-uji` (tanpa membuat rilis). Tes unit dan tangkapan layar otomatis berjalan di setiap cabang `fix/**` dan `feat/**`.

</details>

<details>
<summary><b>Struktur proyek</b></summary>

```text
app/src/main/
├── java/com/penagaya/
│   ├── data/        # Room (entity, DAO), repository, DataStore
│   ├── ui/          # Layar Compose, dialog, tema, WebView portal
│   ├── util/        # Pena AI, SKP, ekspor PDF/Word, kamera GPS, kalender, notifikasi
│   └── viewmodel/   # MainViewModel
├── assets/          # Font Arab, Leaflet, data kalender & libur, skrip pembaca halaman SKP
└── res/             # Ikon, huruf, string (EN/ID), tema
docs/                # Ikon, tangkapan layar, data kalender NU & libur SKB, lisensi huruf
```

</details>

<details>
<summary><b>Dokumentasi lain</b></summary>

- [Kebijakan Privasi](https://suryaqalandar.github.io/penagaya/privasi.html) · [Ketentuan Layanan](https://suryaqalandar.github.io/penagaya/ketentuan.html)
- [Changelog](CHANGELOG.md): riwayat perubahan
- [Logging Guide](docs/dev/LOGGING_GUIDE.md): pencatatan log internal
- [Responsiveness Guide](docs/dev/RESPONSIVENESS_GUIDE.md): panduan tata letak responsif
- [Catatan perbaikan responsif](docs/dev/RESPONSIVE_FIXES.md) · [Catatan perbaikan kompilasi](docs/dev/COMPILATION_FIXES.md)

</details>

---

## Catatan

Penagaya adalah aplikasi independen dan **bukan aplikasi resmi** Kementerian Agama, BKN, atau instansi lain. Logo dan nama layanan dipakai hanya sebagai penanda tautan ke portal masing-masing; seluruh hak atas merek tersebut milik pemiliknya.

<div align="center">

Dibuat oleh **[Surya Qalandar](https://github.com/suryaqalandar)**

</div>

<div align="center">

<img src="docs/icon.png" alt="Logo Penagaya" width="110" />

# Penagaya

**Asisten kerja harian di HP untuk Penyuluh Agama dan ASN.**<br/>
Catat aktivitas, susun laporan & bukti dukung, ambil foto bertanda GPS, tanya Pena AI, dan buka portal dinas dari satu aplikasi.

[![Rilis terbaru](https://img.shields.io/github/v/release/suryaqalandar/penagaya?label=Rilis&color=0f9d76)](https://github.com/suryaqalandar/penagaya/releases/latest)
[![Build APK](https://github.com/suryaqalandar/penagaya/actions/workflows/android-build.yml/badge.svg)](https://github.com/suryaqalandar/penagaya/actions/workflows/android-build.yml)
[![Jumlah unduhan](https://img.shields.io/github/downloads/suryaqalandar/penagaya/total?label=Unduhan&color=0f6b52)](https://github.com/suryaqalandar/penagaya/releases)
![Android 8.0+](https://img.shields.io/badge/Android-8.0%2B-3ddc84?logo=android&logoColor=white)
![Kotlin](https://img.shields.io/badge/Kotlin-Jetpack%20Compose-7f52ff?logo=kotlin&logoColor=white)

<a href="https://github.com/suryaqalandar/penagaya/releases/latest">
  <img src="https://img.shields.io/badge/Unduh%20APK-Rilis%20Terbaru-0f9d76?style=for-the-badge&logo=android&logoColor=white" alt="Unduh APK" height="44" />
</a>

</div>

---

## Tangkapan Layar

<div align="center">

| Beranda (Terang) | Beranda (Gelap) | Menu & Layanan | Kalender 3-in-1 | Pena AI |
| :---: | :---: | :---: | :---: | :---: |
| <img src="docs/screenshots/beranda_terang.webp" alt="Beranda mode terang" width="160" /> | <img src="docs/screenshots/beranda_gelap.webp" alt="Beranda mode gelap" width="160" /> | <img src="docs/screenshots/menu_utama.webp" alt="Menu dan layanan" width="160" /> | <img src="docs/screenshots/kalender.webp" alt="Kalender 3-in-1" width="160" /> | <img src="docs/screenshots/pena_ai.webp" alt="Pena AI" width="160" /> |

</div>

---

## Fitur Utama

| | Fitur | Yang bisa dilakukan |
| :---: | --- | --- |
| 📝 | **Aktivitas & Laporan** | Catat, cari, dan saring aktivitas per bulan; pakai template uraian kerja; ekspor laporan ke **PDF** (dengan pratinjau) dan **Word** dengan tanda tangan Pegawai & Atasan. |
| 📎 | **Bukti Dukung & PDF** | Buat bukti dukung yang otomatis terisi dari profil (Nama, NIP, Jabatan, Golongan), pratinjau PDF, dan gabungkan beberapa PDF jadi satu. |
| 📷 | **Kamera GPS** | Satu gaya bingkai foto, **Timemark Penagaya**: jam besar, tanggal dan hari, alamat lengkap, koordinat, catatan, dan mini-map. Jam & tanggal, lokasi & peta, serta catatan bisa dimatikan satu per satu. Panel GPS menampilkan sinyal, akurasi, arah kompas, ketinggian, tanggal Hijriah, dan koordinat DD/DMS. |
| 📅 | **Kalender 3-in-1** | Masehi, Hijriah (mengikuti kalender LF PBNU), dan Pasaran Jawa dalam satu tampilan, lengkap dengan hari libur nasional & cuti bersama (SKB), penanda aktivitas, dan pengingat kegiatan. |
| 🗒️ | **Catatan** | Editor layar penuh dengan Markdown, kartu berwarna, favorit, ekspor catatan, dan **Tanya AI** untuk menulis naskah: langsung oleh Pena AI, atau lewat aplikasi Gemini lalu ditempel kembali (kutipan Arabnya dicocokkan dengan kitab). |
| ✒️ | **Pena AI** *(tahap uji & pengembangan)* | Asisten keagamaan yang membuka kitab sebelum menjawab: ayat dengan terjemah Kemenag, tafsir, qaul ulama dari kitab mu'tabar beserta teks Arabnya, bahtsul masail PISS-KTB, dan artikel pesantren. Bisa menyusun khutbah (Indonesia/Jawa), kultum, artikel, terjemah, dan uraian Lapkin. Panjang jawaban bisa dipilih (Pendek–Detail), ada Mode Mimbar dan tombol lapor jawaban keliru. Memakai kunci API milik pengguna (Gemini gratis dengan akun Google, atau SandBase, Claude, OpenAI). |
| 🌐 | **Portal Layanan** | Buka **e-PA (Simpenais)**, **Pusaka**, **SSO Kemenag**, **ASN Digital (BKN)**, dan **Pi7** tanpa keluar aplikasi; unggah foto (dikompres otomatis ≤ 100 KB) dan PDF dari Google Drive; iklan diblokir di situs rujukan. |
| ⏰ | **Pengingat** | Pengingat kegiatan dari kalender dan pengingat jam presensi Pusaka (hanya mengingatkan; presensi tetap dilakukan sendiri). |
| 💾 | **Backup & Restore** | Cadangkan dan pulihkan aktivitas, catatan, dan profil dalam format JSON. |
| 🌗 | **Ringan & Responsif** | Tema terang/gelap, tata letak menyesuaikan layar dan ukuran huruf, hemat RAM untuk HP 4 GB. |

> **Pena AI masih dalam tahap uji dan pengembangan.** Jawabannya diperiksa otomatis terhadap kitab, tetapi tetap perlu ditelaah sebelum dipakai, terutama untuk keputusan hukum. Untuk persoalan praktis, pastikan kepada kiai atau lembaga bahtsul masail setempat.

---

## Cara Memasang di HP

1. Buka halaman **[Rilis Terbaru](https://github.com/suryaqalandar/penagaya/releases/latest)**.
2. Unduh salah satu APK:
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
| AI | Gemini, SandBase, Claude, OpenAI (kunci API pengguna) |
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
│   ├── util/        # Pena AI, ekspor PDF/Word, kamera GPS, kalender, notifikasi
│   └── viewmodel/   # MainViewModel
├── assets/          # Font Arab, Leaflet, data kalender & libur
└── res/             # Ikon, huruf, string (EN/ID), tema
docs/                # Ikon, tangkapan layar, data kalender NU & libur SKB, lisensi huruf
```

</details>

<details>
<summary><b>Dokumentasi lain</b></summary>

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

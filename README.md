# Penagaya

**Penagaya** adalah aplikasi Android berbasis Kotlin & Jetpack Compose yang dirancang untuk membantu pencatatan aktivitas harian, penyusunan laporan dan bukti dukung, dokumentasi foto ber-watermark, manajemen catatan, serta akses cepat ke berbagai layanan portal kedinasan secara praktis dalam satu aplikasi.

---

## Tangkapan Layar

| Beranda (Mode Terang) | Beranda (Mode Gelap) | Menu & Layanan | Kalender 3-in-1 |
| :---: | :---: | :---: | :---: |
| <img src="docs/screenshots/beranda_terang.png" alt="Beranda Mode Terang" width="220" /> | <img src="docs/screenshots/beranda_gelap.png" alt="Beranda Mode Gelap" width="220" /> | <img src="docs/screenshots/menu_utama.png" alt="Menu dan Layanan" width="220" /> | <img src="docs/screenshots/kalender.png" alt="Kalender 3-in-1" width="220" /> |

---

## Fitur Utama

### Manajemen Aktivitas & Laporan
- Pencatatan, pencarian, penyuntingan, dan pengelolaan aktivitas harian dengan filter per bulan dan tahun.
- Dukungan template uraian pekerjaan dan seleksi massal (*batch selection*).
- Ekspor laporan kegiatan ke format **PDF** dan **Word (`.docx`)** secara otomatis dalam format tabel resmi.
- Penyematan **tanda tangan digital** (Pegawai & Atasan Langsung) langsung pada dokumen laporan.

### Bukti Dukung & Utilitas PDF
- Formulir pembuatan **Bukti Dukung** yang terhubung otomatis dengan data profil pengguna (Nama, NIP, Jabatan, Pangkat/Golongan) dan riwayat isian.
- Pratinjau dokumen PDF langsung di dalam aplikasi sebelum disimpan atau dibagikan.
- Fitur **Gabungkan PDF** (*PDF Merge*) untuk menyatukan beberapa dokumen PDF menjadi satu berkas.

### Kamera GPS & Watermark Otomatis
- Modul kamera internal berbasis **CameraX** dengan kontrol fokus sentuh, zoom, flash, dan perpindahan kamera.
- Penyematan watermark otomatis berisi koordinat GPS, alamat lokasi, mini-map, serta penanggalan Masehi, Hijriah, dan Pasaran Jawa.
- Pilihan beberapa gaya template watermark yang dapat disimpan sebagai favorit.

### Kalender 3-in-1 & Pengingat
- Tampilan kalender terpadu **Masehi**, **Hijriah** (dilengkapi pengaturan koreksi offset hari), dan **Pasaran Jawa (Weton)**.
- Penandaan tanggal yang memiliki aktivitas, catatan tanggal, serta fitur pengingat (*reminder*) dengan notifikasi.

### Catatan & Markdown
- Editor catatan layar penuh dengan dukungan rendering **Markdown** dan tampilan grid kartu berwarna.
- Pengelolaan catatan favorit, pencarian cepat, dan ekspor catatan.

### Integrasi Portal Layanan
- Akses terintegrasi ke layanan portal kedinasan seperti **e-PA (Simpenais)**, **Pusaka Kemenag**, **SSO Kemenag**, dan **ASN Digital (BKN)**.
- Integrasi utilitas gambar **Pi7** untuk kompresi dan penyesuaian ukuran foto sebelum diunggah.

### Backup & Restore
- Pencadangan (*backup*) dan pemulihan (*restore*) data aktivitas, catatan, dan profil pengguna dalam format JSON.

### Antarmuka Modern & Responsif
- Dibangun dengan **Jetpack Compose** dan **Material 3**.
- Mendukung tema terang (*Light Mode*) dan gelap (*Dark Mode*) serta tata letak responsif untuk berbagai ukuran layar.

---

## Teknologi yang Digunakan

| Komponen | Teknologi |
| --- | --- |
| Bahasa | Kotlin (`2.2.10`) |
| UI Framework | Jetpack Compose + Material 3 |
| Arsitektur | MVVM (`ViewModel`, StateFlow / LiveData) |
| Database Lokal | Room (`2.7.2`) + KSP |
| Penyimpanan Preferensi | Jetpack DataStore Preferences |
| Kamera & Lokasi | CameraX (`1.4.1`), ExifInterface, Play Services Location |
| Ekspor Dokumen | iText PDF (`9.2.0`), Apache POI (`5.2.5`) |
| Serialisasi | Gson (`2.13.1`) |

---

## Spesifikasi & Cara Menjalankan

### Prasyarat
- **Android Studio** terbaru yang mendukung Android Gradle Plugin `9.5.3`
- **JDK 17**
- Perangkat Android atau Emulator dengan **Android 8.0 (API 26)** atau lebih tinggi (`compileSdk = 36`, `targetSdk = 36`)

### Langkah Build
1. Clone repository ini:
   ```bash
   git clone https://github.com/suryaqalandar/penagaya.git
   cd penagaya
   ```
2. Buka folder proyek di **Android Studio** dan tunggu proses sinkronisasi Gradle selesai.
3. Jalankan aplikasi langsung ke perangkat/emulator, atau build melalui terminal:
   ```bash
   # Windows
   gradlew.bat assembleDebug

   # macOS / Linux
   ./gradlew assembleDebug
   ```

---

## Struktur Proyek

```text
├── app/
│   ├── src/main/
│   │   ├── java/com/penagaya/
│   │   │   ├── data/          # Room database, DAO, entity, repository, DataStore preferences
│   │   │   ├── ui/            # Layar Compose, dialog, tema, dan komponen antarmuka
│   │   │   ├── util/          # Ekspor PDF/Word, kalender, kamera watermark, notifikasi, utilitas
│   │   │   └── viewmodel/     # State management (MainViewModel)
│   │   ├── assets/            # Font & aset pendukung
│   │   └── res/               # Resource UI, ikon, warna, dan lokalisasi (EN / ID)
│   └── build.gradle.kts
├── gradle/
│   └── libs.versions.toml     # Version catalog dependensi
├── CHANGELOG.md               # Riwayat perubahan aplikasi
└── settings.gradle.kts
```

---

## Dokumentasi Lainnya

- [Changelog](CHANGELOG.md) — Riwayat pembaruan dan fitur aplikasi
- [Logging Guide](LOGGING_GUIDE.md) — Panduan pencatatan log internal aplikasi
- [Responsiveness Guide](RESPONSIVENESS_GUIDE.md) — Panduan desain antarmuka responsif

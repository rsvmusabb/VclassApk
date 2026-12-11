# 🎓 V-Class Mobile (Gunadarma)

<p align="center">
  <img src="https://img.shields.io/badge/Kotlin-2.0-7F52FF" alt="Kotlin 2.0">
  <img src="https://img.shields.io/github/v/release/rsvmusabb/VclassApk" alt="Release">
  <img src="https://img.shields.io/badge/PRs-welcome-brightgreen" alt="PRs welcome">
  <img src="https://img.shields.io/github/last-commit/rsvmusabb/VclassApk" alt="Last commit">
  <img src="https://img.shields.io/github/repo-size/rsvmusabb/VclassApk" alt="Repo size">
</p>

<p align="center"><i>Login native · Multi akun · Dashboard tugas dan kuis · Forum diskusi · Pembaruan OTA</i></p>

<p align="center"><img src="https://skillicons.dev/icons?i=kotlin,androidstudio,gradle,github,md" alt="Tech"></p>

> Klien mobile modern, cepat, dan responsif untuk Virtual Class (V-Class) dan Studentsite Universitas Gunadarma berbasis Android Native.

Aplikasi ini dibuat buat mahasiswa Gunadarma yang mau buka VClass dan Studentsite langsung dari HP, tanpa harus buka browser yang berat. Semua yang penting buat kuliah, tugas, kuis, sampai forum, ada di satu tempat.

## 📱 Fitur Utama

- ⚡ **Akses Cepat dan Ringan**: Login terintegrasi dengan Moodle dan Studentsite Universitas Gunadarma tanpa loading web yang berat.
- 👥 **Multi Akun dan Ganti Sesi**: Simpan beberapa akun sekaligus dan beralih antar akun secara instan dari halaman Profil.
- 📊 **Dashboard Kuliah Terpusat**: Lihat ringkasan tugas aktif, daftar mata kuliah (per pertemuan/section), dan pengumuman kelas.
- 📝 **Informasi dan Review Quiz**: Cek aturan pengerjaan quiz, batas waktu, review pembahasan soal, dan nilai akhir secara transparan.
- 💬 **Forum Diskusi Terstruktur**: Baca materi diskusi per mata kuliah dengan deteksi otomatis status forum (*open* / hanya baca).
- 🔄 **Pembaruan OTA di Dalam Aplikasi**: Pengecekan pembaruan otomatis langsung dari aplikasi dengan rincian *changelog* terkini.

---

## 📥 Download dan Instalasi

Kamu bisa langsung mengunduh file APK versi terbaru di:

👉 **[Download APK Terbaru (v1.0.1)](https://raw.githubusercontent.com/rsvmusabb/VclassApk/main/releases/app-debug.apk)**

### Cara Pasang di HP:
1. Unduh file `app-debug.apk` melalui link di atas.
2. Buka file hasil unduhan di HP Android kamu.
3. Jika diminta izin keamanan, aktifkan opsi **"Izinkan instalasi dari sumber ini"**.
4. Selesaikan instalasi dan buka aplikasi.

---

## 🛠️ Tech Stack dan Arsitektur

- **Bahasa**: Kotlin 2.0.21
- **User Interface**: Jetpack Compose dengan Material Design 3
- **Arsitektur**: MVVM (Model-View-ViewModel) + Clean Architecture
- **Networking**: Retrofit 2, OkHttp 4, Gson
- **Scraper dan Parser**: Jsoup dan JSON parser
- **Lokal Storage**: Room Database dan Encrypted SharedPreferences
- **Background Worker**: WorkManager untuk sinkronisasi deadline berkala
- **Sistem Update**: Metadata OTA dari GitHub Raw, selalu diambil versi terbarunya

**Versi saat ini**: v1.0.1 (versionCode 2), minSdk 24, targetSdk 35.

---

## 💻 Panduan Build Lokal

Pastikan komputer kamu sudah terpasang:
- **Android Studio** (Ladybug / Jellyfish atau lebih baru)
- **JDK 17** (disarankan Temurin / JetBrains Runtime)
- **Android SDK** (API 24 sampai 35)

### Langkah Build:
```bash
# 1. Clone repository
git clone https://github.com/rsvmusabb/VclassApk.git

# 2. Masuk ke direktori
cd VclassApk

# 3. Build APK Debug
./gradlew :app:assembleDebug
```

File APK hasil kompilasi akan berada di folder:
`app/build/outputs/apk/debug/app-debug.apk`

---

## 🔄 Pembaruan dan Remote Config

Aplikasi ini membaca metadata rilis secara mandiri dari folder `releases/`:
- `releases/update.json`: Menyimpan nomor versi aktif (`versionCode`), nama versi, link unduhan, dan daftar perubahan (*changelog*).
- `releases/remote_config.json`: Konfigurasi dinamis untuk aturan parsing quiz dan forum tanpa memerlukan rilis APK baru.

---

## 👥 Tim Pengembang

Proyek ini dikembangkan secara bersama oleh:
- **rsvmusabb** ([@rsvmusabb](https://github.com/rsvmusabb))
- **Gopyr / Gopan** ([@Gopyr](https://github.com/Gopyr)) - Naufal Brilyant Santoso

*Mahasiswa Universitas Gunadarma*

---

<p align="center">
  <i>Dibuat untuk mempermudah kegiatan perkuliahan mahasiswa Universitas Gunadarma.</i>
</p>

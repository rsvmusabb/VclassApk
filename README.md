# 🎓 V-Class Mobile (Gunadarma)

> Klien mobile modern, cepat, dan responsif untuk Virtual Class (V-Class) & Studentsite Universitas Gunadarma berbasis Android Native.

[![Platform](https://img.shields.io/badge/Platform-Android-3DDC84?logo=android&logoColor=white)](https://android.com)
[![Kotlin](https://img.shields.io/badge/Language-Kotlin%202.0-7F52FF?logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![Jetpack Compose](https://img.shields.io/badge/UI-Jetpack%20Compose-4285F4?logo=jetpackcompose&logoColor=white)](https://developer.android.com/jetpack/compose)
[![Material 3](https://img.shields.io/badge/Design-Material%203-7B1FA2)](https://m3.material.io)
[![Latest Version](https://img.shields.io/badge/Release-v1.0.1-brightgreen)](releases/update.json)

---

## 📱 Fitur Utama

- ⚡ **Akses Cepat & Ringan**: Login terintegrasi dengan Moodle & Studentsite Universitas Gunadarma tanpa loading web yang berat.
- 👥 **Multi-Account & Session Switch**: Simpan beberapa akun sekaligus dan beralih antar akun secara instan dari halaman Profil.
- 📊 **Dashboard Kuliah Terpusat**: Lihat ringkasan tugas aktif, daftar mata kuliah (per pertemuan/section), dan pengumuman kelas.
- 📝 **Informasi & Review Quiz**: Cek aturan pengerjaan quiz, batas waktu, review pembahasan soal, dan nilai akhir secara transparan.
- 💬 **Forum Diskusi Terstruktur**: Baca materi diskusi per mata kuliah dengan deteksi otomatis status forum (*open* / *read-only*).
- 🔄 **OTA (Over-The-Air) In-App Update**: Pengecekan pembaruan otomatis langsung dari aplikasi dengan rincian *changelog* terkini.

---

## 📥 Download & Instalasi

Kamu bisa langsung mengunduh file APK versi terbaru di:

👉 **[Download APK Terbaru (v1.0.1)](https://raw.githubusercontent.com/rsvmusabb/VclassApk/main/releases/app-debug.apk)**

### Cara Pasang di HP:
1. Unduh file `app-debug.apk` melalui link di atas.
2. Buka file hasil unduhan di HP Android kamu.
3. Jika diminta izin keamanan, aktifkan opsi **"Izinkan instalasi dari sumber ini"**.
4. Selesaikan instalasi dan buka aplikasi.

---

## 🛠️ Tech Stack & Arsitektur

- **Bahasa**: Kotlin 2.0.20
- **User Interface**: Jetpack Compose dengan Material Design 3
- **Arsitektur**: MVVM (Model-View-ViewModel) + Clean Architecture
- **Networking**: Retrofit 2, OkHttp 4, Gson
- **Scraper & Parser**: Jsoup & JSON parser
- **Lokal Storage**: Room Database & Encrypted SharedPreferences
- **Background Worker**: WorkManager untuk sinkronisasi deadline berkala
- **Sistem Update**: GitHub Raw OTA Metadata dengan *cache-busting*

---

## 💻 Panduan Build Lokal

Pastikan komputer kamu sudah terpasang:
- **Android Studio** (Ladybug / Jellyfish atau lebih baru)
- **JDK 17** (disarankan Temurin / JetBrains Runtime)
- **Android SDK** (API 24 - 35)

### Langkah-langkah:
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

## 🔄 Pembaruan & Remote Config

Aplikasi ini membaca metadata rilis secara mandiri dari folder `releases/`:
- `releases/update.json`: Menyimpan nomor versi aktif (`versionCode`), nama versi, link unduhan, dan daftar perubahan (*changelog*).
- `releases/remote_config.json`: Konfigurasi dinamis untuk aturan parsing quiz & forum tanpa memerlukan rilis APK baru.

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

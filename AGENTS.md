# 🛡️ AI Agent Development Rules - V-Class Project Ecosystem

> **PENTING UNTUK SEMUA AI AGENT (Antigravity, Claude, Codex, Hermes, dll):**
> Dokumen ini adalah panduan dan aturan baku yang **WAJIB DIPATUHI** dalam mengelola, mengembangkan, dan memodifikasi codebase project **V-Class (Android App & Backend Tools)**.
> Aplikasi ini digunakan aktif oleh mahasiswa (rekan kelas user). **KESTABILAN DAN KEAMANAN ADALAH PRIORITAS UTAMA.**

---

## 👤 Identitas & Kepemilikan Proyek
- **Lead Developer**: `rsvmusabb` (GitHub: [@rsvmusabb](https://github.com/rsvmusabb))
- **Co-Developer**: `Gopan / Gopyr` (Naufal Brilyant Santoso)
- **Official Repository**: `https://github.com/rsvmusabb/VclassApk`
- **Target Pengguna**: Mahasiswa Universitas Gunadarma

---

## 🚫 ATURAN BAKU PENGEMBANGAN (STRICT WORKFLOW)

### 1. Dilarang Mengubah Kode Secara Sepihak (No Blind Edits)
- **Sebelum menyentuh atau mengedit kode**, AI **WAJIB** memberikan ringkasan rencana perubahan:
  1. File mana saja yang akan diubah.
  2. Logika/fungsi spesifik apa yang akan dimodifikasi.
  3. Potensi dampak ke fitur lain (apakah mempengaruhi autentikasi, scraping, database lokal).
- Tunggu konfirmasi/persetujuan dari user sebelum menjalankan perubahan besar.

### 2. Prinsip "Minimal Invasive Changes" (Sentuh Seperlunya Saja)
- **Dilarang keras me-refactor secara liar** (menulis ulang satu file penuh, mengganti arsitektur, atau merombak nama-nama fungsi yang sudah stabil).
- Perbaikan bug harus berupa perubahan bedah mikro (*surgical edits*): cukup perbaiki baris/fungsi yang bermasalah tanpa mengganggu kode sekitar.
- Jangan pernah menghapus komentar atau dokumentasi yang sudah ada.

### 3. Jaga Integritas Fitur Kunci
Fitur-fitur berikut sudah stabil dan **TIDAK BOLEH RUSAK**:
- 🔑 **Autentikasi & Session**: `VClassSessionManager.kt`, `VClassScraper.kt`, dan `AuthViewModel.kt`.
- 💾 **Penyimpanan Akun Lokal**: Multi-account switching di `RoomDatabase.kt` & SharedPreferences.
- 🔄 **Sistem OTA Update**:
  - `UPDATE_JSON_URL` **WAJIB** selalu mengarah ke repo:  
    `https://raw.githubusercontent.com/rsvmusabb/VclassApk/main/releases/update.json`
  - `REMOTE_CONFIG_URL` **WAJIB** selalu mengarah ke repo:  
    `https://raw.githubusercontent.com/rsvmusabb/VclassApk/main/releases/remote_config.json`

### 4. Gunakan Git Branching untuk Fitur/Eksperimen Baru
- Untuk penambahan fitur baru atau perbaikan bug yang berisiko, buat branch baru terlebih dahulu:
  ```bash
  git checkout -b fix/<nama-masalah>
  # atau
  git checkout -b feat/<nama-fitur>
  ```
- Branch `main` harus selalu dijaga dalam kondisi stabil dan siap pakai untuk rilis pengguna.

### 5. Wajib Lolos Verifikasi Kompilasi (Build Verification)
- Setiap selesai melakukan perubahan kode:
  1. Jalankan build lokal terlebih dahulu:
     ```bash
     $env:JAVA_HOME="C:\Users\trime\.jdks\jbr-17.0.14"
     ./gradlew.bat :app:assembleDebug
     ```
  2. Pastikan menghasilkan output: **`BUILD SUCCESSFUL`** tanpa error kompilasi.
  3. Jika ada HP yang terhubung via ADB (USB Debugging), deploy dan jalankan di perangkat untuk validasi:
     ```bash
     adb install -r "app/build/outputs/apk/debug/app-debug.apk"
     adb shell am start -n com.vclass.app/.MainActivity
     ```

### 6. Aturan Rilis & Update Global (OTA Updates)
- Jangan menaikkan `versionCode` atau `versionName` di `app/build.gradle.kts` kecuali user menginstruksikan untuk **rilis update baru**.
- Setiap rilis baru:
  1. Pastikan file `releases/app-debug.apk` di-copy dari `app/build/outputs/apk/debug/app-debug.apk`.
  2. Perbarui catatan *changelog* dan nomor versi di `releases/update.json`.
  3. Konfirmasi kepada user sebelum melakukan `git push origin main`.
- Jangan pernah meng-upload file temporary/benchmark internal (seperti `BUG-*.md`, `FIX-*.md`, `detect-bugs.*`) ke GitHub publik.

---

## 🔒 Privasi & Keamanan Data
- **Dilarang keras menyimpan, menampilkan, atau me-log password / kredensial user** ke file teks, terminal, ataupun git repository.
- Seluruh token dan session Moodle harus disimpan dengan aman dan terenkripsi di sisi klien.

---
*Dengan mengikuti aturan ini, integritas aplikasi tetap terjaga, bebas crash bagi teman-teman kampus, dan alur pengembangan berjalan rapi.*

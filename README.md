# KRL Kita — Jadwal Commuter Line Jabodetabek & Home Screen Widget (Android)

Aplikasi & Home Screen Widget Android ringan (**Kotlin Native, 100% offline, tanpa izin lokasi / 0% GPS**) untuk memantau jadwal **KRL Commuter Line Jabodetabek** berbasis jadwal resmi **GAPEKA 2026 (Update 7 Desember 2026)** dengan tampilan **Liquid Glass** (Light & Dark Mode).

---

## Fitur Utama (v1.8.0)

### 1. Jadwal Lengkap GAPEKA 2026 (Offline & Instan 0ms)
- Mencakup **1.173 perjalanan kereta** di **84 stasiun** seluruh 5 lintas Jabodetabek:
  - **Bogor Line** (termasuk cabang Nambo)
  - **Cikarang Loop Line** (via Manggarai & via Pasar Senen–Rajawali)
  - **Rangkasbitung Line**
  - **Tangerang Line**
  - **Tanjung Priok Line**
- Otomatis memfilter kereta yang batal pada akhir pekan (`Sabtu/Minggu/Libur Nasional Batal`) sesuai kalender WIB.
- Estimasi peron, durasi tempuh (`jam berangkat → jam tiba`), kepadatan (`Lancar` / `Sedang` / `Padat`), tarif, indikator **KA Terakhir**, serta peringatan urgensi (**Mepet!** ≤ 3 menit, **Siap-siap** 4–10 menit).

### 2. 3 Ukuran Home Screen Widget (Liquid Glass)
- **Widget Kecil (2×2) • Auto Pergi / Pulang sesuai Jam WIB:**
  - **Pagi – 12:59 WIB (`PERGI`):** Otomatis menampilkan rute berangkat (default `Metland Telagamurni → Tanah Abang`).
  - **≥ 13:00 WIB (`PULANG`):** Otomatis berganti ke rute pulang (default `Tanah Abang → Cikarang`). Ketuk nama stasiun pulang (`⇄`) untuk langsung ganti cepat stasiun pulang (`THB → SUD → KLDB → MRI`) tanpa buka aplikasi.
  - Dilengkapi baris **Next** (2 kereta cadangan berikutnya) dan badge mode `PERGI` / `PULANG`.
- **Widget Sedang (4×2) • 2 Rute Favorit Teratas:**
  - Menampilkan 2 rute teratas dari daftar Favorit Anda secara berdampingan, lengkap dengan nomor KA, peron, countdown, dan jam berangkat.
- **Widget Besar (4×4) • Daftar Lengkap & Kepadatan:**
  - Menampilkan hingga 4 tujuan terdekat dari stasiun favorit lengkap dengan accent bar warna koridor, peron, status kepadatan, dan jeda kereta berikutnya.

### 3. Smart Transit Otomatis (1× Transit)
- Jika mencari rute lintas koridor tanpa kereta langsung (misalnya `Rawa Buntu → Cikarang` atau `Bogor → Sudirman`), aplikasi otomatis menghitung pasangan kereta terbaik melalui hub transit utama (`MRI`, `THB`, `DU`, `JAKK`, `JNG`, `KPB`, `CTA`) lengkap dengan waktu tunggu transit & total durasi perjalanan.

### 4. Live Train Position Tracker ("Sedang di Kereta") + Notifikasi Lock Screen
- Ketuk **"Saya Naik Kereta Ini"** di Detail Perjalanan dan pilih stasiun turun.
- Menampilkan progress perjalanan real-time antar stasiun di dalam aplikasi maupun sebagai **notifikasi berjalan (ongoing) di Lock Screen** lengkap dengan tombol **Selesai**.
- Otomatis memasang **alarm notifikasi 1 stasiun sebelum stasiun turun** agar tidak terlewat jika ketiduran.

### 5. Interactive Zoomable Metro Map + Panduan Peron Hub & Ketuk Kereta Live
- Peta skematis Jabodetabek dengan dukungan **pinch-to-zoom, drag pan, double-tap zoom**, highlight jalur rel aktif stasiun demi stasiun, dan filter koridor.
- Menampilkan **titik kereta yang bergerak live** di atas jalur sesuai jam WIB saat ini — **ketuk titik kereta mana saja** untuk melihat info posisi & langsung melacak kereta tersebut.
- Ketuk stasiun hub (`Manggarai`, `Tanah Abang`, `Sudirman`, `Duri`, `Jakarta Kota`, `Jatinegara`, dll.) untuk melihat **panduan peron & lantai transit**, **integrasi antarmoda** (`MRT`, `LRT`, `KA Bandara`, `TransJakarta`), serta **3 keberangkatan terdekat**.

### 6. Manajemen Favorit, Jadwal Lengkap & Cek Update di Dalam Aplikasi
- **Tab Jadwal:** Filter jam cepat (`04:00` – `20:00` / pilih jam manual) dengan toggle tampilan **Kartu** atau **Ringkas** (gaya papan keberangkatan stasiun).
- **Tab Favorit:** Atur urutan favorit (`↑` / `↓`) untuk menentukan 2 rute teratas di Widget 4×2, kustomisasi rute Pergi & Pulang Widget 2×2, serta tombol **Cek Update** yang langsung mengecek rilis APK terbaru di GitHub Releases.

---

## Tech Stack
- **Language:** Kotlin (Android Native, `minSdk 26` / `targetSdk 35`)
- **UI:** Custom Canvas Metro Map, Liquid Glass Theme (Day/Night Parity), Material 3 Bottom Sheet, Edge-to-Edge WindowInsets
- **Widgets:** Android `AppWidgetProvider` (`RemoteViews` 2×2, 4×2, 4×4) + `AlarmManager.RTC` (hemat baterai, tidak membangunkan HP saat layar mati)
- **Data:** Bundled `gapeka_2026.json` (diekstrak dari jadwal resmi GAPEKA 2026 Update 7 Desember 2026)
- **CI/CD:** GitHub Actions otomatis build Signed Release APK

---

## Cara Install `.apk`

### Opsi 1: Download Langsung dari GitHub Releases (Tanpa Login GitHub)
1. Buka halaman **[Releases](https://github.com/andoritonga/krl-widget/releases/latest)** di repository ini.
2. Unduh file **`krl-kita-v*.apk`** terbaru.
3. Install di HP Android Anda (aktifkan *Install unknown apps* jika diminta). Untuk update berikutnya, cukup tekan tombol **Cek Update** di tab **Favorit** dalam aplikasi.

### Opsi 2: Build Lokal via Android Studio
1. Clone repository ini lalu buka di Android Studio.
2. Tunggu Gradle sync selesai, kemudian klik **Build → Build Bundle(s) / APK(s) → Build APK(s)** atau jalankan langsung ke perangkat via USB Debugging.

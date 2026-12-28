# KRL Kita: Jadwal Commuter Line Jabodetabek & Home Screen Widget (Android)

Aplikasi & Home Screen Widget Android ringan (**Kotlin Native, 100% offline, tanpa izin lokasi / 0% GPS**) untuk memantau jadwal **KRL Commuter Line Jabodetabek** berbasis jadwal resmi **GAPEKA 2026 (Update 7 Desember 2026)** dengan palet **Suica Moss & Warm Paper** (**Light & Dark Mode**), sentuhan **Liquid Glass** terukur, transisi halaman halus, serta dukungan **Dwibahasa (Indonesia / English)**.

---

## Fitur Utama (v1.10.1)

### 1. Commuter Dashboard & Liquid Glass UI (Suica Moss Palette)
- **Palet Suica Moss & Warm Paper (Light & Dark Mode):** Kanvas hangat alabaster-sage dengan aksen **Pine Emerald** di mode terang, dan hijau-arang organik dengan aksen **Mint Jade** di mode gelap (selaras hingga ke seluruh Home Screen Widget).
- **Hero Liquid Glass Card ("Kereta Berikutnya"):** Langsung menampilkan 1 kereta terdekat secara otomatis sesuai jam WIB (Pagi: rute Pergi, Siang/Sore: rute Pulang) lengkap dengan badge KA, peron, tingkat kepadatan, dan countdown. Ketuk kartu untuk membuka detail kereta.
- **Menu Cepat 2×2 & Favorit Cepat:** Akses satu ketukan ke **Cari Rute**, **Jadwal Stasiun**, **Peta Live**, dan **Rute Favorit**, ditambah pratinjau 2 rute favorit teratas langsung di Beranda.
- **Halaman Cari Rute Terpisah & Animasi Transisi Kontekstual:** Form pencarian rute berdiri sendiri dengan transisi *directional slide* (Beranda <-> Cari Rute), *fade-through* antar tab pada **Floating Liquid Glass Bottom Bar**, dan umpan balik sentuh halus (*tactile press-scale*) pada kartu kaca.

### 2. Jadwal Lengkap GAPEKA 2026 (Offline & Instan 0ms)
- Mencakup **1.173 perjalanan kereta** di **84 stasiun** seluruh 5 lintas Jabodetabek:
  - **Bogor Line** (termasuk cabang Nambo)
  - **Cikarang Loop Line** (via Manggarai & via Pasar Senen - Rajawali)
  - **Rangkasbitung Line**
  - **Tangerang Line**
  - **Tanjung Priok Line**
- Otomatis memfilter kereta yang batal pada akhir pekan (`Sabtu/Minggu/Libur Nasional Batal`) sesuai kalender WIB.
- Kartu keberangkatan ringkas 2 baris (badge KA, tujuan, countdown, jam berangkat, peron, jam tiba / indikator **KA Terakhir**). Ketuk kartu untuk membuka Detail Bottom Sheet lengkap (kepadatan, tarif, relasi, timeline perhentian live, dan pengingat 5/10/15 menit).

### 3. 3 Ukuran Home Screen Widget (Liquid Glass)
- **Widget Kecil (2×2) • Auto Pergi / Pulang sesuai Jam WIB:**
  - **Pagi - 12:59 WIB (`PERGI`):** Otomatis menampilkan rute berangkat (default `Metland Telagamurni → Tanah Abang`).
  - **≥ 13:00 WIB (`PULANG`):** Otomatis berganti ke rute pulang (default `Tanah Abang → Cikarang`). Ketuk nama stasiun pulang (`⇄`) untuk ganti cepat stasiun pulang (`THB → SUD → KLDB → MRI`) tanpa membuka aplikasi.
  - Dilengkapi baris **Next** (2 kereta cadangan berikutnya) dan badge mode `PERGI` / `PULANG`.
- **Widget Sedang (4×2) • 2 Rute Favorit Teratas:**
  - Menampilkan 2 rute teratas dari daftar Favorit Anda secara berdampingan, lengkap dengan nomor KA, peron, countdown, dan jam berangkat.
- **Widget Besar (4×4) • Daftar Lengkap & Kepadatan:**
  - Menampilkan hingga 4 tujuan terdekat dari stasiun pilihan lengkap dengan accent bar warna koridor, peron, status kepadatan, dan jeda kereta berikutnya.

### 4. Smart Transit Otomatis (1× Transit)
- Jika mencari rute lintas koridor tanpa kereta langsung (misalnya `Rawa Buntu → Cikarang` atau `Bogor → Sudirman`), aplikasi otomatis menghitung pasangan kereta terbaik melalui hub transit utama (`MRI`, `THB`, `DU`, `JAKK`, `JNG`, `KPB`, `CTA`) lengkap dengan waktu tunggu transit & total durasi perjalanan.

### 5. Live Train Position Tracker ("Sedang di Kereta") + Notifikasi Lock Screen
- Ketuk **"Saya Naik Kereta Ini"** di Detail Perjalanan dan pilih stasiun turun.
- Menampilkan progress perjalanan real-time antar stasiun di dalam aplikasi maupun sebagai **notifikasi berjalan (ongoing) di Lock Screen** lengkap dengan tombol **Selesai**.
- Otomatis memasang **alarm notifikasi 1 stasiun sebelum stasiun turun** agar tidak terlewat jika ketiduran.

### 6. Interactive Zoomable Metro Map + Panduan Peron Hub & Ketuk Kereta Live
- Peta skematis Jabodetabek dengan dukungan **pinch-to-zoom, drag pan, double-tap zoom**, highlight jalur rel aktif stasiun demi stasiun, dan filter koridor.
- Menampilkan **titik kereta yang bergerak live** di atas jalur sesuai jam WIB saat ini. Ketuk titik kereta mana saja untuk melihat info posisi & langsung melacak kereta tersebut.
- Ketuk stasiun hub (`Manggarai`, `Tanah Abang`, `Sudirman`, `Duri`, `Jakarta Kota`, `Jatinegara`, dll.) untuk melihat **panduan peron & lantai transit**, **integrasi antarmoda** (`MRT`, `LRT`, `KA Bandara`, `TransJakarta`), serta **3 keberangkatan terdekat**.

### 7. Tab Jadwal Independen, Favorit & Menu Pengaturan Terpadu
- **Tab Jadwal:** Pemilih stasiun independen, filter jam cepat (`04:00` - `20:00` / pilih jam manual), dan toggle tampilan **Kartu** atau **Ringkas** (gaya papan keberangkatan stasiun).
- **Tab Favorit:** Daftar rute favorit tersimpan dengan tombol atur urutan (`↑` / `↓`) untuk menentukan 2 rute teratas di Widget 4×2 dan Beranda.
- **Menu Pengaturan (`⚙` Bottom Sheet):** Toggle **Bahasa (Indonesia / English)**, **Tema (Terang / Gelap)**, seluruh konfigurasi **Home Screen Widget**, dan tombol **Cek Update** langsung ke GitHub Releases.

---

## Tech Stack
- **Language:** Kotlin (Android Native, `minSdk 26` / `targetSdk 35`)
- **UI:** Suica Moss & Warm Paper Palette (Light & Dark Parity), Measured Liquid Glass Surfaces, GPU-Composited Contextual Transitions, Custom Canvas Metro Map, Material 3 Bottom Sheet, Edge-to-Edge WindowInsets
- **Widgets:** Android `AppWidgetProvider` (`RemoteViews` 2×2, 4×2, 4×4) + `AlarmManager.RTC` (hemat baterai, tidak membangunkan HP saat layar mati)
- **Data:** Bundled `gapeka_2026.json` (diekstrak dari jadwal resmi GAPEKA 2026 Update 7 Desember 2026)
- **CI/CD:** GitHub Actions otomatis build Signed Release APK & publish GitHub Releases

---

## Cara Install `.apk`

### Opsi 1: Download Langsung dari GitHub Releases (Tanpa Login GitHub)
1. Buka halaman **[Releases](https://github.com/andoritonga/krl-widget/releases/latest)** di repository ini.
2. Unduh file **`krl-kita-v*.apk`** terbaru.
3. Install di HP Android Anda (aktifkan *Install unknown apps* jika diminta). Untuk update berikutnya, cukup buka menu **Pengaturan (`⚙`) → Cek Update** di dalam aplikasi (dapat langsung ditimpa tanpa uninstall).

### Opsi 2: Build Lokal via Android Studio
1. Clone repository ini lalu buka di Android Studio.
2. Tunggu Gradle sync selesai, kemudian klik **Build → Build Bundle(s) / APK(s) → Build APK(s)** atau jalankan langsung ke perangkat via USB Debugging.

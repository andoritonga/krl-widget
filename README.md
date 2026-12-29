# KRL Kita: Jadwal Commuter Line Jabodetabek & Home Screen Widget (Android)

Aplikasi & Home Screen Widget Android ringan (**Kotlin Native, 100% offline-first, tanpa pelacakan GPS di latar belakang**) untuk memantau jadwal **KRL Commuter Line Jabodetabek** berbasis jadwal resmi **GAPEKA 2026 (Update 7 Desember 2026)** dengan **Theme Picker 4 Palet Warna** (**Light & Dark Mode**), sentuhan **Liquid Glass** terukur, transisi halaman kontekstual, **Adaptive Icon baru**, serta dukungan **Dwibahasa (Indonesia / English)**.

---

## Fitur Utama (v1.11.4)

### 1. Commuter Dashboard, Liquid Glass UI & 4 Palet Warna
- **Welcome Splash Screen (~650ms):** Pembuka singkat dengan Logo KRL Kita dan sapaan jam WIB yang otomatis mengikuti palet & mode Light/Dark aktif.
- **Header Editorial Clock + Mini Rel & Kereta Berjalan (*Track Scrubber*):** Jam real-time besar (`HH:mm:ss` + tanggal WIB) dengan garis pemisah berbentuk rel kereta mini; siluet kecil KRL melaju mulus dari kiri ke kanan menuju ikon **Peron** seiring hitung mundur keberangkatan berikutnya.
- **5-Tab Floating Liquid Glass Bottom Bar:** Tombol **Setelan** berada di Floating Bottom Bar kanan agar *Settings Bottom Sheet* langsung naik dari posisi jari, dilengkapi *micro-haptic feedback* halus.
- **Theme Picker 4 Palet Warna Menyeluruh (Semua Halaman, Sheet & Widget):** Ganti suasana warna kapan saja antara **Moss** (Hijau Pine Emerald), **Crimson** (Merah Commuter), **Plum** (Ungu Editorial), dan **Mono** (Monokrom Minimalis dengan **Pure AMOLED Black `#000000`** di Dark Mode) yang langsung menyelaraskan seluruh halaman, tombol, sheet, dan semua Home Screen Widget.
- **Hero Liquid Glass Card ("Kereta Berikutnya"):** Otomatis menampilkan 1 kereta terdekat sesuai jam WIB (Pagi: rute Pergi, Siang/Sore: rute Pulang) lengkap dengan tombol **Quick-Flip (`⇄ Balik`)**, indikator **Jam Sibuk (*Rush Hour*) & jeda kereta (*headway*)**, badge KA, peron, kepadatan, dan countdown.
- **Menu Cepat 2×2 & Favorit Cepat:** Akses satu ketukan ke **Cari Rute**, **Jadwal Stasiun**, **Peta Live**, dan **Rute Favorit**, ditambah pratinjau 2 rute favorit teratas di Beranda.
- **Halaman Cari Rute Terpisah & Transisi Kontekstual:** *Directional slide* saat masuk/kembali dari Cari Rute, *fade-through* antar tab pada **Floating Liquid Glass Bottom Bar**, dan *tactile press-scale* pada kartu kaca.
- **Adaptive Icon KRL Kita:** Ikon vektor geometris (siluet depan kereta + monogram "K" metro *concentric ring*) dengan dukungan **Material You Monochrome** (Android 13+).

### 2. 4 Ukuran Home Screen Widget (Liquid Glass)
- **Widget Ringkas (4×1) • Slim Pill Bar:** Widget 1 baris minimalis yang menampilkan kereta terdekat (auto Pergi/Pulang) atau progress live saat sedang di kereta.
- **Widget Kecil (2×2) • Auto Pergi / Pulang sesuai Jam WIB:**
  - **Pagi - 12:59 WIB (`PERGI`):** Otomatis menampilkan rute berangkat (default `Metland Telagamurni → Tanah Abang`).
  - **≥ 13:00 WIB (`PULANG`):** Otomatis berganti ke rute pulang (default `Tanah Abang → Cikarang`). Ketuk nama stasiun pulang (`⇄`) untuk ganti cepat stasiun pulang (`THB → SUD → KLDB → MRI`) tanpa buka aplikasi.
- **Widget Sedang (4×2) • 2 Rute Favorit Teratas:** Menampilkan 2 rute teratas dari daftar Favorit Anda secara berdampingan.
- **Widget Besar (4×4) • Daftar Lengkap & Kepadatan:** Menampilkan hingga 4 tujuan terdekat dari stasiun pilihan lengkap dengan accent bar koridor, peron, status kepadatan, dan jeda kereta berikutnya.

### 3. Jadwal Lengkap GAPEKA 2026 & Tombol Opsional "Stasiun Terdekat"
- Mencakup **1.173 perjalanan kereta** di **84 stasiun** seluruh 5 lintas Jabodetabek (Bogor/Nambo, Cikarang Loop, Rangkasbitung, Tangerang, Tanjung Priok) lengkap dengan filter kereta batal akhir pekan.
- **Cari Stasiun Terdekat (On-Demand):** Tombol opsional di pemilih stasiun yang selalu meminta konfirmasi izin sekali pakai setiap kali ditekan untuk menemukan 3 stasiun KRL terdekat beserta jaraknya (tanpa tracking lokasi di latar belakang).
- **Smart Transit (1× Transit):** Otomatis mencari pasangan kereta lintas koridor terbaik melalui hub transit utama (`MRI`, `THB`, `DU`, `JAKK`, `JNG`, `KPB`, `CTA`).

### 4. Notifikasi Cerdas & Live Train Position Tracker
- **Tombol "KA Berikutnya" di Notifikasi Pengingat:** Jika ketinggalan kereta saat alarm 5/10/15 menit berbunyi, ketuk **"KA Berikutnya"** langsung dari notifikasi untuk otomatis memindahkan pengingat ke kereta selanjutnya.
- **Notifikasi Update Otomatis Mingguan:** Cek versi baru GitHub Releases secara berkala via `WorkManager` (hemat baterai, hanya saat terhubung internet).
- **Live Train Position Tracker ("Sedang di Kereta"):** Progress perjalanan real-time antar stasiun di Beranda, **notifikasi berjalan di Lock Screen**, dan **alarm otomatis 1 stasiun sebelum stasiun turun**.

### 5. Interactive Zoomable Metro Map, Tab Jadwal Independen & Pengaturan Terpadu
- **Peta Rute Interaktif:** *Pinch-to-zoom*, *pan*, warna koridor resmi terjaga (Cikarang biru, Bogor merah, Rangkas hijau, Tangerang cokelat, Priok pink), titik kereta bergerak live lengkap dengan **preview sisa stasiun & jam tiba** saat kereta diketuk, serta panduan peron hub & integrasi antarmoda (`MRT`, `LRT`, `KA Bandara`, `TransJakarta`).
- **Tab Jadwal Independen:** Pemilih stasiun terpisah, filter jam cepat, dan toggle tampilan **Kartu** atau **Ringkas**.
- **Menu Pengaturan (`⚙` Bottom Sheet):** Toggle **Bahasa (ID/EN)**, **Tema (Terang/Gelap)**, **Palet Warna (4 tema)**, seluruh konfigurasi **Home Screen Widget**, dan tombol **Cek Update**.

---

## Tech Stack
- **Language:** Kotlin (Android Native, `minSdk 26` / `targetSdk 35`)
- **UI:** 4-Palette Theme Engine (Moss / Crimson / Plum / Mono AMOLED Black), Measured Liquid Glass Surfaces, GPU-Composited Contextual Transitions, Custom Canvas Metro Map, Material 3 Bottom Sheet, Edge-to-Edge WindowInsets
- **Widgets & Background:** Android `AppWidgetProvider` (`RemoteViews` 4×1, 2×2, 4×2, 4×4), `AlarmManager`, `WorkManager`
- **Data:** Bundled `gapeka_2026.json` (GAPEKA 2026 Update 7 Desember 2026)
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

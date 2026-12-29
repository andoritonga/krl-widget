# KRL Kita: Jadwal Commuter Line Jabodetabek & Home Screen Widget (Android)

Aplikasi & Home Screen Widget Android ringan (**Kotlin Native, 100% offline-first, tanpa pelacakan GPS di latar belakang**) untuk memantau jadwal **KRL Commuter Line Jabodetabek** berbasis jadwal resmi **GAPEKA 2026 (Update 7 Desember 2026)**. Dirancang khusus untuk komuter harian dengan **4 tema warna menyeluruh (Light & Dark Mode + Pure AMOLED Black)**, sentuhan **Liquid Glass**, **4 ukuran Home Screen Widget**, **Peta Rute Interaktif dengan kereta live**, serta dukungan **Dwibahasa (Indonesia / English)**.

---

## Ringkasan Fitur Utama (v1.11.4)

### 1. Tampilan, Animasi & 4 Tema Warna Menyeluruh
- **Welcome Splash Screen (~650ms):** Logo pembuka KRL Kita (Adaptive Vector Icon) beserta sapaan sesuai waktu WIB (*Selamat Pagi / Siang / Sore / Malam*) yang otomatis mengikuti palet warna dan mode Light/Dark aktif.
- **Header Editorial Clock + Mini Rel & Kereta Berjalan (*Track Scrubber*):**
  - Menampilkan jam real-time besar (`HH:mm:ss` monospace dengan titik live berkedip 1Hz + hari & tanggal WIB).
  - Garis pemisah header berupa **rel kereta mini** dengan siluet kecil KRL yang bergerak mulus dari kiri ke kanan menuju ikon **Peron** di ujung kanan.
  - Sumber jadwal mengikuti **Hero Card Beranda** (rute Auto Pergi 01:00-12:59 WIB / Pulang ≥ 13:00 WIB, atau rute hasil tombol `⇄ Balik`): panjang rel merepresentasikan **jendela 20 menit menuju keberangkatan** (≥ 20 mnt di ujung kiri, 10 mnt di tengah, dan tiba tepat di ikon Peron saat 0 mnt). Jika jadwal hari ini sudah habis (tengah malam), kereta bergerak halus mengikuti detik jam (`00-59`).
- **Theme Picker 4 Palet Warna (Android Native Themes, 100% Menyeluruh):**
  - **Moss:** Hijau Pine Emerald dengan kanvas kertas krem hangat (Light) dan hijau-arang gelap (Dark).
  - **Crimson:** Merah ruby elegan terinspirasi identitas komuter dengan kanvas rose-stone (Light) dan burgundy-charcoal (Dark).
  - **Plum:** Ungu plum editorial hangat dengan kanvas alabaster-lilac (Light) dan obsidian-plum (Dark).
  - **Mono:** Monokrom hitam-putih minimalis dengan **Pure AMOLED Black (`#000000`)** di Dark Mode untuk hemat baterai dan kontras maksimal di layar AMOLED.
  - Mengubah tema langsung menyelaraskan **100% seluruh halaman** (*Beranda, Cari Rute, Jadwal, Peta Rute, Favorit*), seluruh kartu, input, border, divider, pill filter, Bottom Sheet, Mini Rail, hingga **keempat Home Screen Widget**.
- **Liquid Glass Terukur & Transisi Kontekstual:**
  - Permukaan kaca semi-transparan dengan *specular top sheen* pada Hero Card, Grid Menu Cepat 2×2, dan **5-Tab Floating Bottom Navigation Bar** (*Beranda, Jadwal, Peta, Favorit, Setelan*).
  - Transisi *directional slide* saat masuk/kembali dari halaman Cari Rute, *fade-through* antar tab Bottom Bar, efek *press-scale* pada kartu kaca, serta *micro-haptic feedback* halus di interaksi utama.
- **Adaptive Vector Icon + Material You Monochrome:** Ikon vektor geometris (siluet depan kereta modern + monogram "K" metro *concentric ring* di kaca depan) dengan dukungan ikon monokrom bertema di Android 13+.

---

### 2. Beranda Commuter Dashboard & Halaman Cari Rute Terpisah
- **Hero Liquid Glass Card ("Kereta Berikutnya"):**
  - Otomatis menampilkan 1 kereta terdekat sesuai jam WIB (Pagi: rute Pergi, Siang/Sore: rute Pulang) lengkap dengan badge KA, peron, tingkat kepadatan, jam berangkat, dan countdown besar.
  - **Quick-Flip (`⇄ Balik`):** Balik arah Pergi ↔ Pulang secara instan langsung dari Hero Card tanpa mengubah konfigurasi permanen.
  - **Indikator *Rush Hour* & Jeda Kereta (*Headway*):** Menampilkan status *Jam Sibuk* (`06:00-09:00` & `16:30-19:30` hari kerja) vs *Lancar* beserta estimasi jeda antar kereta berikutnya (misal `Kereta tiap ~7 mnt`).
  - Ketuk Hero Card untuk langsung membuka **Detail Perjalanan**.
- **Grid Menu Cepat 2×2 & Favorit Cepat:** Akses satu ketukan ke **Cari Rute**, **Jadwal Stasiun**, **Peta Live**, dan **Rute Favorit**, ditambah pratinjau 2 rute favorit teratas langsung di Beranda.
- **Halaman Cari Rute Terpisah:**
  - Pemilih Stasiun Asal & Tujuan, tombol tukar stasiun (`⇄`) dengan animasi rotasi, pintasan stasiun populer, tombol simpan ke Favorit, dan filter 5 koridor.
  - **Smart Transit Otomatis (1× Transit):** Jika rute lintas koridor tidak memiliki kereta langsung (misalnya `Rawa Buntu → Cikarang` atau `Bogor → Sudirman`), aplikasi otomatis menghitung pasangan kereta terbaik melalui hub transit utama (`MRI`, `THB`, `DU`, `JAKK`, `JNG`, `KPB`, `CTA`) lengkap dengan waktu tunggu transit & total durasi perjalanan.

---

### 3. Jadwal Lengkap GAPEKA 2026 & Deteksi Stasiun Terdekat (On-Demand)
- **Dataset Resmi Offline (0ms):** Mencakup **1.173 perjalanan kereta** di **84 stasiun** seluruh 5 lintas Jabodetabek:
  - **Bogor Line** (merah, termasuk cabang Nambo)
  - **Cikarang Loop Line** (biru, via Manggarai & via Pasar Senen - Rajawali)
  - **Rangkasbitung Line** (hijau)
  - **Tangerang Line** (cokelat)
  - **Tanjung Priok Line** (pink)
- **Filter Akhir Pekan Otomatis:** Secara otomatis menyembunyikan kereta yang bertanda `Sabtu/Minggu/Libur Nasional Batal` pada hari Sabtu & Minggu sesuai kalender WIB.
- **Tab Jadwal Independen:** Memiliki pemilih stasiun terpisah dari Beranda, filter loncat jam cepat (`04:00` - `20:00` atau pilih jam manual via *Time Picker*), serta toggle tampilan **Kartu** atau **Ringkas** (gaya papan keberangkatan stasiun).
- **Detail Perjalanan (Bottom Sheet):** Ketuk jadwal mana saja untuk melihat nomor KA, relasi, peron, estimasi kepadatan, tarif, tombol **"Saya Naik Kereta Ini"**, tombol pengingat **5 / 10 / 15 menit**, serta daftar lengkap stasiun perhentian beserta jam tiba WIB yang dapat di-scroll bebas.
- **Tombol Opsional "Cari Stasiun Terdekat" (Privasi Terjaga):**
  - Tersedia di dialog pemilih stasiun.
  - **Selalu menampilkan dialog konfirmasi izin sekali pakai setiap kali tombol ditekan** sebelum membaca lokasi, lalu menampilkan 3 stasiun KRL terdekat beserta jaraknya (km). Tidak ada pelacakan lokasi di latar belakang.

---

### 4. 4 Ukuran Home Screen Widget (Liquid Glass & Selaras Tema)
Semua widget mendukung **Light & Dark Mode** serta otomatis mengikuti **4 palet warna** (*Moss, Crimson, Plum, Mono AMOLED*) dan dapat dipasang langsung dari **Setelan -> Pasang Widget ke Home Screen**:
1. **Widget Ringkas (4×1) • Slim Pill Bar:** Widget 1 baris minimalis yang menampilkan progress *Sedang di Kereta* saat aktif, atau kereta terdekat rute Auto Pergi/Pulang beserta countdown.
2. **Widget Kecil (2×2) • Auto Pergi / Pulang sesuai Jam WIB:**
   - **01:00 - 12:59 WIB (`PERGI`):** Menampilkan rute berangkat (default `Metland Telagamurni → Tanah Abang`).
   - **≥ 13:00 WIB (`PULANG`):** Otomatis berganti ke rute pulang (default `Tanah Abang → Cikarang`). Ketuk nama stasiun pulang (`⇄`) untuk ganti cepat stasiun pulang (`THB → SUD → KLDB → MRI`) langsung dari Home Screen.
   - Dilengkapi baris **Next** (2 jadwal kereta cadangan) dan indikator **KA Terakhir**.
3. **Widget Sedang (4×2) • 2 Rute Favorit Teratas:** Menampilkan 2 rute teratas dari daftar Favorit secara berdampingan lengkap dengan nomor KA, peron, countdown, dan jam berangkat.
4. **Widget Besar (4×4) • Daftar Lengkap & Kepadatan:** Menampilkan hingga 4 tujuan terdekat dari stasiun pilihan lengkap dengan accent bar koridor, peron, kepadatan, dan jeda kereta berikutnya.

---

### 5. Interactive Zoomable Metro Map & Kereta Live
- **Peta Skematis Jabodetabek Interaktif:** Mendukung **pinch-to-zoom, drag pan, double-tap zoom**, tombol Reset, filter per koridor, serta warna resmi 5 koridor yang selalu terjaga (Cikarang biru, Bogor merah, Rangkas hijau, Tangerang cokelat, Priok pink).
- **Titik Kereta Bergerak Live:** Menampilkan posisi seluruh kereta yang sedang beroperasi secara real-time berdasarkan interpolasi jadwal GAPEKA 2026 terhadap jam WIB saat ini.
- **Preview Sisa Stasiun saat Ketuk Kereta Live:** Mengetuk titik kereta di peta langsung menampilkan posisi melintas saat ini, **daftar sisa stasiun perhentian beserta jam tiba WIB**, dan tombol untuk langsung membuka detail & melacak kereta tersebut.
- **Panduan Peron Hub & Integrasi Antarmoda:** Mengetuk stasiun hub (`Manggarai`, `Tanah Abang`, `Sudirman`, `Duri`, `Jakarta Kota`, `Jatinegara`, `Kampung Bandan`, dll.) menampilkan panduan nomor peron/lantai transit, koneksi antarmoda (`MRT`, `LRT`, `KA Bandara`, `TransJakarta`), dan 3 keberangkatan terdekat.

---

### 6. Live Train Position Tracker & Notifikasi Cerdas
- **Mode "Sedang di Kereta" + Lock Screen Ongoing Notification:** Ketuk *"Saya Naik Kereta Ini"* di Detail Perjalanan lalu pilih stasiun turun untuk memantau progress perjalanan secara live di Beranda, Widget 4×1, maupun sebagai notifikasi berjalan di Lock Screen (lengkap dengan tombol **Selesai**).
- **Alarm Bangun 1 Stasiun Sebelum Turun:** Otomatis memasang pengingat saat kereta melintasi 1 stasiun sebelum stasiun tujuan agar tidak terlewat.
- **Pengingat Keberangkatan + Tombol Aksi "KA Berikutnya":** Pasang pengingat 5, 10, atau 15 menit sebelum berangkat. Jika ketinggalan kereta saat notifikasi berbunyi, ketuk tombol **"KA Berikutnya"** langsung di notifikasi untuk otomatis memindahkan pengingat ke kereta selanjutnya tanpa perlu membuka aplikasi.
- **Notifikasi Cek Update Otomatis Mingguan:** `WorkManager` mengecek rilis baru di GitHub Releases sekali seminggu (hanya saat ada internet) dan memberi notifikasi jika versi baru tersedia.

---

### 7. Tab Favorit & Menu Setelan Terpadu
- **Tab Favorit:** Simpan rute pilihan dan atur prioritas urutan (`↑` / `↓`) untuk menentukan 2 rute teratas yang tampil di Beranda dan Widget 4×2.
- **Menu Setelan (Bottom Sheet di Tab Kanan Bawah):**
  - Toggle **Bahasa (Indonesia / English)** instan tanpa restart.
  - Toggle **Mode Tampilan (Terang / Gelap)**.
  - **Theme Picker 4 Palet Warna (Moss / Crimson / Plum / Mono AMOLED)**.
  - Konfigurasi lengkap **Home Screen Widget** (Pasang Widget, Stasiun Widget 4×4, Rute Pagi & Rute Pulang Widget 2×2).
  - Informasi versi aplikasi & tombol **Cek Update** langsung ke GitHub Releases.

---

## Tech Stack
- **Language:** Kotlin (Android Native, `minSdk 26` / `targetSdk 35`)
- **UI & Theming:** Android Native Theme Attributes (`attrs.xml` + 4 Light/Dark Themes termasuk Mono AMOLED Black), Measured Liquid Glass Surfaces, Custom Canvas Views (`KrlRouteMapView`, `MiniRailClockView`), Material 3 Bottom Sheet, Edge-to-Edge WindowInsets, GPU-Composited Contextual Transitions, Micro-Haptics
- **Widgets & Background:** `AppWidgetProvider` (`RemoteViews` 4×1, 2×2, 4×2, 4×4), `AlarmManager` (hemat baterai), `WorkManager` (`ScheduleSyncWorker`, `UpdateCheckWorker`)
- **Location:** On-demand single-shot `LocationManager` + Haversine distance (tanpa Google Play Services, tanpa background GPS)
- **Data:** Bundled `gapeka_2026.json` (diekstrak dari jadwal resmi GAPEKA 2026 Update 7 Desember 2026)
- **CI/CD:** GitHub Actions otomatis build Signed Release APK (persistent release keystore, dapat langsung di-update tanpa uninstall) & publish ke GitHub Releases

---

## Cara Install & Update `.apk`

### Opsi 1: Download Langsung dari GitHub Releases (Tanpa Login GitHub)
1. Buka halaman **[Releases](https://github.com/andoritonga/krl-widget/releases/latest)** di repository ini.
2. Unduh file **`krl-kita-v*.apk`** terbaru.
3. Install di HP Android Anda (aktifkan *Install unknown apps* jika diminta).
4. Untuk pembaruan versi berikutnya, cukup buka tab **Setelan → Cek Update** di dalam aplikasi (APK baru dapat langsung ditimpa tanpa perlu uninstall versi sebelumnya).

### Opsi 2: Build Lokal via Android Studio
1. Clone repository ini lalu buka di Android Studio.
2. Tunggu Gradle sync selesai, kemudian klik **Build → Build Bundle(s) / APK(s) → Build APK(s)** atau jalankan langsung ke perangkat via USB Debugging.

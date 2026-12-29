# KRL Kita: Jadwal Commuter Line Jabodetabek & Home Screen Widget (Android)

Aplikasi & Home Screen Widget Android ringan (**Kotlin Native, 100% offline-first, tanpa pelacakan GPS di latar belakang**) untuk memantau jadwal **KRL Commuter Line Jabodetabek** berbasis jadwal resmi **GAPEKA 2026 (Update 7 Desember 2026)**. Dirancang khusus untuk komuter harian dengan **4 tema warna menyeluruh (Light & Dark Mode + Pure AMOLED Black)**, sentuhan **Liquid Glass**, **4 ukuran Home Screen Widget**, **Peta Rute Interaktif dengan kereta live**, serta dukungan **Dwibahasa (Indonesia / English)**.

---

## Ringkasan Fitur Utama (v1.11.10)

### 1. Tampilan, Animasi & 4 Tema Warna Menyeluruh
- **Welcome Splash Screen (~650ms):** Logo pembuka KRL Kita (otomatis mengikuti warna ikon tema aktif) beserta sapaan sesuai waktu WIB (*Selamat Pagi / Siang / Sore / Malam*) dan mode Light/Dark aktif.
- **Header Editorial Clock + Mini Rel & Kereta Berjalan Interaktif (*Track Scrubber*):**
  - Menampilkan jam real-time besar (`HH:mm:ss` monospace dengan titik live berkedip 1Hz + hari & tanggal WIB).
  - Garis pemisah header berupa **rel kereta mini interaktif** dengan siluet kecil KRL yang bergerak mulus dari kiri ke kanan menuju ikon **Peron** di ujung kanan. Ketuk relnya untuk langsung membuka detail kereta terkait.
  - Saat mode **Sedang di Kereta** aktif, rel mini di header otomatis menampilkan **progress perjalananmu sendiri** menuju stasiun turun di semua tab. Saat tidak sedang di kereta, rel mengikuti **Hero Card Beranda** (jendela 20 menit menuju keberangkatan, atau detik jam `00-59` jika jadwal hari ini sudah habis).
- **Dynamic App Icon + 4 Tema Warna Menyeluruh (Android Native Themes):**
  - **Moss** (Hijau Pine Emerald), **Crimson** (Merah Commuter), **Plum** (Ungu Editorial), dan **Mono** (Monokrom Minimalis dengan **Pure AMOLED Black `#000000`** di Dark Mode).
  - Mengubah tema dilengkapi dialog konfirmasi pilihan **"Tema + Logo"** (ikut mengganti warna ikon aplikasi di launcher Android dengan muat ulang singkat) atau **"Warna Saja"** (ganti warna seluruh halaman & widget secara instan tanpa restart).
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
- **Tab Jadwal Independen & Desk Departure Board (Fullscreen):** Memiliki pemilih stasiun terpisah dari Beranda, filter loncat jam cepat (`04:00` - `20:00` atau pilih jam manual via *Time Picker*), toggle tampilan **Kartu** atau **Ringkas**, serta tombol **Board** untuk membuka **Papan Keberangkatan Stasiun Layar Penuh** (layar tetap menyala, jam besar `HH:mm:ss`, auto-refresh tiap detik, cocok ditaruh di meja kerja).
- **Detail Perjalanan (Bottom Sheet):** Ketuk jadwal mana saja untuk melihat nomor KA, relasi, peron, estimasi kepadatan, tarif, tombol **"Saya Naik Kereta Ini"**, tombol pengingat **5 / 10 / 15 menit**, serta daftar lengkap stasiun perhentian beserta jam tiba WIB yang dapat di-scroll bebas.
- **Tombol Opsional "Cari Stasiun Terdekat" (Privasi Terjaga):**
  - Tersedia di dialog pemilih stasiun.
  - **Selalu menampilkan dialog konfirmasi izin sekali pakai setiap kali tombol ditekan** sebelum membaca lokasi, lalu menampilkan 3 stasiun KRL terdekat beserta jaraknya (km). Tidak ada pelacakan lokasi di latar belakang.

---

### 4. 4 Ukuran Home Screen Widget (Liquid Glass, Selaras Tema & Visual Mini-Preview)
Semua widget mendukung **Light & Dark Mode**, otomatis mengikuti **4 palet warna** (*Moss, Crimson, Plum, Mono AMOLED*), dan dilengkapi **Visual Mini-Preview** di **Setelan -> Pasang Widget ke Home Screen** agar bentuk setiap ukuran terlihat sebelum dipasang:
1. **Widget Ringkas (4×1) • Slim Pill Bar & Mini PIDS Live:** Saat mode *Sedang di Kereta* aktif, widget 4×1 otomatis menampilkan **strip Mini PIDS KRL** lengkap dengan siluet kereta bergerak menuju stasiun berikutnya dan penanda stasiun turun; saat normal tampil 1 baris elegan rute Auto Pergi/Pulang.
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
- **Mode "Sedang di Kereta" bergaya PIDS KRL Modern (CRRC CLI-125) + Lock Screen Ongoing Notification:** Ketuk *"Saya Naik Kereta Ini"* di Detail Perjalanan lalu pilih stasiun turun. Kartu aktif di Beranda menampilkan **animasi PIDS horizontal** lengkap dengan siluet KRL berjalan mulus menuju stasiun berikutnya, chevron arah bergerak, indikator berkedip di stasiun berikutnya, penanda **TURUN**, sekaligus sinkron ke Mini Rel header, Widget 4×1, dan notifikasi berjalan di Lock Screen.
- **Alarm Bangun 1 Stasiun Sebelum Turun (Channel Khusus + Popup Izin Notifikasi):** Saat mengaktifkan *"Saya Naik Kereta Ini"* di Android 13+ tanpa izin notifikasi, aplikasi menampilkan popup konfirmasi modern untuk mengaktifkan notifikasi, lalu otomatis memasang **Alarm Bangun** (`IMPORTANCE_HIGH` + pola getar kuat berulang) 1 stasiun sebelum tujuan (atau 2 menit sebelum tiba untuk perjalanan 1 stasiun).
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

# Jadwal KRL Widget (Android / Samsung)

Aplikasi & Home Screen Widget Android ringan (Kotlin Native, tanpa izin lokasi) untuk memantau jadwal KRL Commuter Line secara otomatis sesuai jam berangkat dan pulang.

## Fitur Utama

- **Otomatis Ganti Jadwal Berdasarkan Jam (WIB):**
  - **Jam Berangkat (`01:00 – 11:59` WIB):** Metland Telagamurni (`TLM`) → **Angke / Kampung Bandan via Manggarai**.
  - **Jam Pulang (`12:00 – 00:59` WIB):** Pilih instan langsung dari 3 tab chip di widget:
    - **Klender Baru (`KLDB`)** → Cikarang
    - **Tn. Abang (`THB`)** → Cikarang
    - **Rawa Buntu (`RU`)** → Tanah Abang
- **Instan & Hemat Baterai (0% GPS):**
  - Tanpa izin lokasi.
  - Ganti tab stasiun pulang langsung membaca dari cache lokal (0ms).
  - Auto-refresh widget memakai `AlarmManager.RTC` (tidak membangunkan HP saat layar mati).
- **Online API + Cache Offline:**
  - Sinkronisasi jadwal dari **Comuline Public API** (`https://api.comuline.com/v1/schedule/{CODE}`) otomatis setiap 12 jam via `WorkManager` atau manual lewat tombol `↻` / **Sync API**.
  - Sudah termasuk **fallback jadwal offline** (`app/src/main/assets/schedules_fallback.json`) sehingga langsung jalan saat baru di-install atau tanpa sinyal.
- **Dukungan Samsung One UI:**
  - Adaptive Light & Dark Mode.
  - Tombol **Pasang Widget** 1-tap langsung dari aplikasi.

## Cara Build `.apk`

### Opsi 1: Otomatis via GitHub Actions (Tanpa Android Studio)
1. Push repository ini ke GitHub.
2. Buka tab **Actions** → pilih workflow **Build Android APK**.
3. Setelah selesai, download artifact **`krl-widget-apk`** (ambil `app-release.apk`).
4. Transfer ke HP Samsung dan install (aktifkan *Install unknown apps* jika diminta).

### Opsi 2: Lokal via Android Studio
1. Buka folder `krl-widget` di Android Studio.
2. Tunggu Gradle sync selesai, lalu klik **Build → Build Bundle(s) / APK(s) → Build APK(s)** atau langsung **Run** ke HP Samsung via USB debugging.

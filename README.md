# SWIVLY — Peer Learning Progress Network

**SWIVLY** adalah platform pembelajaran kolaboratif yang mengubah perkembangan belajar menjadi sesuatu yang dapat dibagikan, didokumentasikan, dan didukung oleh teman.

- *Learn together.*
- *Grow consistently.*
- *Progress is worth sharing.*

---

## Struktur Proyek

```
├── app/                     # Aplikasi Android (Kotlin, Jetpack Compose, Material 3)
├── gradle/                  # Gradle Version Catalog & Wrapper
├── build.gradle.kts         # Root Gradle config
├── settings.gradle.kts      # Project settings (SWIVLY)
└── server/                  # Backend REST API (PHP Native + SQLite3 PDO)
```

---

## Aplikasi Android

- **Package / Application ID**: `com.silokusuma.swivly`
- **Minimum SDK**: Android 8.0 (API 26)
- **Target SDK**: 36
- **Arsitektur**: MVVM + Repository Pattern + Kotlin Coroutines & Flow
- **Networking**: Retrofit + OkHttp + Moshi (`https://swivly.silocihuy.web.id/api/v1/`)
- **Session & Preferensi**: Jetpack DataStore Preferences
- **Image Loading**: Coil Compose + Android Photo Picker (tanpa izin penyimpanan luas)
- **Desain**: Tema White & Purple (`#7653E8`), Liquid Glass panels, dan **Floating Jelly Bottom Navigation** berbasis animasi spring kontinu

### Cara Membuka & Menjalankan di Android Studio

1. Buka folder root proyek ini di **Android Studio** (Ladybug atau lebih baru).
2. Pastikan JDK 17/21 terkonfigurasi untuk Gradle.
3. Tunggu proses Gradle Sync selesai.
4. Pastikan backend `/server` sudah terpasang di `https://swivly.silocihuy.web.id/api/v1/` (lihat `/server/README.md`).
5. Jalankan aplikasi pada perangkat fisik atau emulator Android 8.0+.

### Menjalankan Unit Test Android

```bash
./gradlew :app:testDebugUnitTest
```

---

## Catatan Lingkungan Build

- Pada container build Android ini, binary `php` tidak tersedia secara bawaan sehingga runtime PHP diuji secara struktural dan skema SQLite3 (`/server/database/swivly.sqlite` + `/server/database/migrations/001_initial_schema.sql`) diverifikasi langsung menggunakan `sqlite3` CLI (`server/tests/schema_test.sql`).
- Untuk deployment API produksi, unggah folder `/server` ke hosting PHP 8.1+ sesuai panduan di `/server/README.md`.

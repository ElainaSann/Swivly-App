# SWIVLY REST API Backend (PHP Native + SQLite3)

Backend REST API berbasis JSON untuk aplikasi Android **SWIVLY** (*Peer Learning Progress Network*). Dirancang ringan tanpa framework berat agar dapat langsung berjalan di shared hosting Apache/Nginx dengan PHP 8.1+ dan SQLite3.

---

## 1. Persyaratan Server

- **PHP**: 8.1 atau lebih baru (direkomendasikan PHP 8.2 / 8.3)
- **Ekstensi PHP Wajib**:
  - `pdo_sqlite`
  - `sqlite3`
  - `json`
  - `mbstring`
  - `fileinfo` (untuk validasi MIME type upload)
  - `openssl`
- **Web Server**: Apache dengan `mod_rewrite` aktif (atau Nginx dengan konfigurasi `try_files`)
- **HTTPS**: Wajib SSL aktif pada domain `https://swivly.silocihuy.web.id`

---

## 2. Cara Upload Folder `/server`

1. Kompres seluruh isi folder `/server` atau unggah langsung melalui SFTP/cPanel File Manager ke root domain `swivly.silocihuy.web.id` (misalnya `public_html/`).
2. Pastikan struktur file yang diunggah di document root domain adalah:
   ```
   swivly.silocihuy.web.id/
   ├── .htaccess
   ├── api/
   │   ├── .htaccess
   │   └── index.php
   ├── config/
   ├── core/
   ├── controllers/
   ├── models/
   ├── middleware/
   ├── routes/
   ├── update/
   │   ├── version.txt
   │   ├── manifest.json
   │   └── packages/
   │       └── patch-1.0.1.json
   ├── database/
   │   ├── .htaccess
   │   ├── swivly.sqlite
   │   └── migrations/
   │       └── 001_initial_schema.sql
   └── storage/
       ├── .htaccess
       ├── uploads/
       └── logs/
   ```
3. Pastikan file `.htaccess` ikut terunggah (aktifkan *Show Hidden Files* di File Manager).

---

## 3. Cara Membuat & Inisialisasi Database SQLite3

File database disimpan di:
`/server/database/swivly.sqlite`

Ada dua cara inisialisasi:

1. **Otomatis (Direkomendasikan)**:
   Ketika request pertama masuk ke `/v1/health` atau endpoint apa pun, `Swivly\Core\Database` akan otomatis membuat `database/swivly.sqlite` (jika belum ada), mengaktifkan `PRAGMA foreign_keys = ON` dan `WAL` mode, serta mengeksekusi seluruh file `.sql` di `database/migrations/`.
2. **Manual via CLI**:
   ```bash
   sqlite3 database/swivly.sqlite < database/migrations/001_initial_schema.sql
   sqlite3 database/swivly.sqlite "INSERT OR IGNORE INTO schema_migrations (version) VALUES ('001_initial_schema.sql');"
   ```

---

## 4. Konfigurasi Domain & URL Rewriting

1. Arahkan domain `swivly.silocihuy.web.id` ke folder root `/server`.
2. Aktifkan SSL/TLS (Let's Encrypt / AutoSSL) agar seluruh endpoint dapat diakses melalui `https://swivly.silocihuy.web.id/api/v1/`.
3. **Apache URL Rewriting**:
   File `/server/.htaccess` sudah mengarahkan seluruh request `/api/v1/*` (dan `/v1/*`) ke `/server/api/index.php` serta meneruskan header `Authorization` (`RewriteRule .* - [E=HTTP_AUTHORIZATION:%{HTTP:Authorization}]`) yang sering terhapus di konfigurasi CGI/FastCGI.
   Pastikan `AllowOverride All` aktif pada VirtualHost Apache.
4. **Nginx (jika tidak memakai Apache)**:
   ```nginx
   location /api/v1/ {
       rewrite ^/api(/v1/.*)$ /api/index.php?route=$1 last;
   }
   location ~ ^/(config|core|controllers|models|middleware|routes|database|tests)/ {
       deny all;
       return 403;
   }
   ```

---

## 5. Mengatur Permission Storage & Database

Folder berikut harus dapat ditulis oleh user web server (`www-data` atau user cPanel):
```bash
chmod 755 database storage storage/uploads storage/logs
chmod 664 database/swivly.sqlite
```
Jangan memberi permission `777`. File `database/.htaccess` dan `storage/.htaccess` sudah memblokir akses HTTP langsung ke file `.sqlite`, `.sql`, `.log`, serta mencegah eksekusi PHP di folder `uploads/`.

---

## 6. Cara Menguji API

Seluruh endpoint di bawah `/api/v1/` (dan `/v1/`) mewajibkan header serial aplikasi:
`-H "X-Swivly-Serial: SWVY-04"`. Permintaan tanpa header serial yang cocok akan ditolak dengan HTTP `403`.

### Health Check
```bash
curl -s -H "X-Swivly-Serial: SWVY-04" https://swivly.silocihuy.web.id/api/v1/health
```

### Cek Lightweight Update Package
```bash
curl -s -H "X-Swivly-Serial: SWVY-04" https://swivly.silocihuy.web.id/api/v1/update/version.txt
curl -s -H "X-Swivly-Serial: SWVY-04" https://swivly.silocihuy.web.id/api/v1/update/
```

### Register User
```bash
curl -s -X POST https://swivly.silocihuy.web.id/api/v1/auth/register \
  -H "X-Swivly-Serial: SWVY-04" \
  -H "Content-Type: application/json" \
  -d '{
    "name": "Rina Putri",
    "username": "rinaputri",
    "email": "rina@example.com",
    "password": "Password123!"
  }'
```

### Login
```bash
curl -s -X POST https://swivly.silocihuy.web.id/api/v1/auth/login \
  -H "X-Swivly-Serial: SWVY-04" \
  -H "Content-Type: application/json" \
  -d '{
    "identifier": "rina@example.com",
    "password": "Password123!"
  }'
```

### Buat Goal (dengan Bearer Token)
```bash
curl -s -X POST https://swivly.silocihuy.web.id/api/v1/goals \
  -H "X-Swivly-Serial: SWVY-04" \
  -H "Authorization: Bearer <TOKEN_ANDA>" \
  -H "Content-Type: application/json" \
  -d '{
    "title": "Belajar Python selama 30 hari",
    "description": "Latihan dasar hingga OOP dan FastAPI",
    "category": "Programming",
    "priority": "high",
    "target_progress": 30,
    "unit": "hari",
    "visibility": "public"
  }'
```

---

## 7. Daftar Endpoint Lengkap (`/v1/`)

### Format Response Standar
Sukses:
```json
{
  "success": true,
  "message": "Goal berhasil dibuat.",
  "data": { ... }
}
```
Error:
```json
{
  "success": false,
  "message": "Validasi gagal.",
  "errors": {
    "title": "Judul target wajib diisi."
  }
}
```

### Authentication
| Method | Endpoint | Auth | Keterangan |
|---|---|---|---|
| POST | `/v1/auth/register` | Publik | Registrasi pengguna baru + terbitkan bearer token |
| POST | `/v1/auth/login` | Publik | Login via email/username + password |
| POST | `/v1/auth/logout` | Bearer | Revoke token aktif |
| POST | `/v1/auth/forgot-password` | Publik | Buat token reset password |
| POST | `/v1/auth/reset-password` | Publik | Reset password dengan token |
| GET | `/v1/auth/me` | Bearer | Ambil profil & statistik user aktif |

### Users & Media
| Method | Endpoint | Auth | Keterangan |
|---|---|---|---|
| POST | `/v1/uploads` | Bearer | Upload foto/dokumen (JPG, PNG, WEBP, PDF maks 5 MB) |
| GET | `/v1/users/{id}` | Bearer | Detail profil user, stats, goals publik, journals publik |
| PUT | `/v1/users/me` | Bearer | Perbarui nama, username, bio, avatar, privasi |
| GET | `/v1/users/search?q=` | Bearer | Cari pengguna |
| POST | `/v1/users/{id}/follow` | Bearer | Follow pengguna |
| DELETE | `/v1/users/{id}/follow` | Bearer | Unfollow pengguna |

### Learning Goals
| Method | Endpoint | Auth | Keterangan |
|---|---|---|---|
| GET | `/v1/goals` | Bearer | Daftar goal (`status`, `category`, `user_id`, `page`) |
| POST | `/v1/goals` | Bearer | Buat target belajar baru |
| GET | `/v1/goals/{id}` | Bearer | Detail goal, riwayat progres, journal terkait |
| PUT | `/v1/goals/{id}` | Bearer | Edit goal milik sendiri |
| DELETE | `/v1/goals/{id}` | Bearer | Hapus goal milik sendiri |
| PATCH | `/v1/goals/{id}/progress` | Bearer | Update progres manual + catat `goal_progress` |
| PATCH | `/v1/goals/{id}/status` | Bearer | Ubah status (`active`, `paused`, `completed`) |

### Progress Journals
| Method | Endpoint | Auth | Keterangan |
|---|---|---|---|
| GET | `/v1/journals` | Bearer | Daftar journal (`goal_id`, `user_id`, `bookmarked=1`, `page`) |
| POST | `/v1/journals` | Bearer | Buat journal belajar (+ opsional increment progres goal) |
| GET | `/v1/journals/{id}` | Bearer | Detail journal |
| PUT | `/v1/journals/{id}` | Bearer | Edit journal milik sendiri |
| DELETE | `/v1/journals/{id}` | Bearer | Hapus journal milik sendiri |
| POST | `/v1/journals/{id}/like` | Bearer | Like journal |
| DELETE | `/v1/journals/{id}/like` | Bearer | Unlike journal |
| POST | `/v1/journals/{id}/bookmark` | Bearer | Simpan bookmark |
| DELETE | `/v1/journals/{id}/bookmark` | Bearer | Hapus bookmark |
| GET | `/v1/journals/{id}/comments` | Bearer | Ambil komentar journal |
| POST | `/v1/journals/{id}/comments` | Bearer | Tambah komentar journal |

### Study Groups
| Method | Endpoint | Auth | Keterangan |
|---|---|---|---|
| GET | `/v1/groups` | Bearer | Daftar kelompok (`filter=all\|joined\|discover`, `q`, `category`) |
| POST | `/v1/groups` | Bearer | Buat kelompok belajar + auto invite code |
| POST | `/v1/groups/join-by-code` | Bearer | Gabung kelompok via `invite_code` |
| GET | `/v1/groups/{id}` | Bearer | Detail kelompok, target, dan tantangan |
| PUT | `/v1/groups/{id}` | Bearer | Edit kelompok (khusus owner/admin) |
| DELETE | `/v1/groups/{id}` | Bearer | Hapus kelompok (khusus owner) |
| POST | `/v1/groups/{id}/join` | Bearer | Gabung kelompok |
| POST | `/v1/groups/{id}/invite` | Bearer | Undang user berdasarkan `username` (owner/admin) |
| POST | `/v1/groups/{id}/leave` | Bearer | Keluar dari kelompok |
| GET | `/v1/groups/{id}/members` | Bearer | Daftar anggota + metrik progres belajar |

### Group Challenges
| Method | Endpoint | Auth | Keterangan |
|---|---|---|---|
| GET | `/v1/challenges` | Bearer | Daftar tantangan (`group_id`, `status`) |
| POST | `/v1/challenges` | Bearer | Buat tantangan (owner/admin kelompok) |
| GET | `/v1/challenges/{id}` | Bearer | Detail tantangan & update terbaru |
| POST | `/v1/challenges/{id}/join` | Bearer | Ikuti tantangan |
| POST | `/v1/challenges/{id}/progress` | Bearer | Kirim update progres tervalidasi server |
| GET | `/v1/challenges/{id}/leaderboard` | Bearer | Leaderboard terverifikasi berdasarkan log `challenge_progress` |

### Notifications, Feed, Explore
| Method | Endpoint | Auth | Keterangan |
|---|---|---|---|
| GET | `/v1/notifications` | Bearer | Daftar notifikasi + `unread_count` |
| PATCH | `/v1/notifications/{id}/read` | Bearer | Tandai satu notifikasi dibaca |
| PATCH | `/v1/notifications/read-all` | Bearer | Tandai semua notifikasi dibaca |
| GET | `/v1/feed` | Bearer | Dashboard summary + feed aktivitas belajar |
| GET | `/v1/explore` | Bearer | Pencarian & filter `users`, `groups`, `challenges`, `goals`, `journals` |

### Lightweight OTA Update Package (`/v1/update/`)
| Method | Endpoint | Auth | Keterangan |
|---|---|---|---|
| GET | `/v1/update/` | Publik | Manifest update package kecil (`latest_version`, `package_url`, `ui_patch`) |
| GET | `/v1/update/version.txt` | Publik | Versi patch terbaru dalam plain text (contoh: `1.0.1`) |
| GET | `/v1/update/packages/{file}` | Publik | Unduh file konfigurasi/UI patch JSON berukuran kecil |

---

## 8. Troubleshooting

1. **Error 401 padahal header `Authorization` sudah dikirim**:
   Pada shared hosting Apache dengan PHP-FPM/CGI, header `Authorization` terkadang tidak diteruskan ke `$_SERVER`. Pastikan `.htaccess` di `/server/` aktif dan `mod_rewrite` berjalan.
2. **`SQLSTATE[HY000]: attempt to write a readonly database`**:
   Pastikan folder `/server/database/` dan file `swivly.sqlite` dimiliki user web server dan dapat ditulisi (`chmod 755 database && chmod 664 database/swivly.sqlite`). SQLite WAL mode juga membuat file `-wal` dan `-shm` di folder `database/`, sehingga folder induk wajib writable.
3. **Upload foto gagal (HTTP 413 / 500)**:
   Periksa `upload_max_filesize` dan `post_max_size` di `php.ini` (minimal `8M`), serta pastikan `storage/uploads/` writable.
4. **Email forgot-password tidak terkirim**:
   Aktifkan environment variable `SWIVLY_MAIL_ENABLED=1` dan pastikan fungsi `mail()` / sendmail tersedia pada hosting Anda.

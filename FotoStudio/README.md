# FotoStudio (Java Swing Desktop Application)

Aplikasi desktop pemesanan jasa fotografi studio berbasis **Java Swing**, **JDBC**, dan **MySQL** untuk **Apache NetBeans IDE 31** (kompatibel dengan **JDK 25**).

## Status Saat Ini
Tahap yang selesai pada iterasi ini:
- **Tahap 1 — Fondasi Project**: Struktur package mengikuti referensi `SNAPSTUDIO`, `Main.java`, `PasswordUtil.java`, folder `uploads/` & `backups/`.
- **Tahap 2 — Database & Koneksi**: `database/fotostudio_db.sql` (13 tabel + FK + `UNIQUE` anti double-booking + seed data), `config.properties.example`, `Koneksi.java`, dan 13 kelas `Entity`.

> **Catatan Kejujuran Teknis**:
> 1. Lingkungan pembuatan project ini tidak memiliki `javac`/JDK, MySQL server, maupun Apache NetBeans. Karena itu file `.java` di tahap ini **belum dikompilasi/diuji terhadap MySQL hidup** di sini dan perlu Anda compile/jalankan di NetBeans 31 + XAMPP lokal.
> 2. Saya **tidak membuat file `.form` palsu** karena metadata XML `.form` NetBeans GUI Builder dihasilkan dan dikelola langsung oleh Matisse/NetBeans Form Editor agar tidak rusak saat dibuka di tab **Design**. Untuk setiap form pada Tahap 4–5, buat form kosong melalui NetBeans GUI Builder (`New -> JFrame Form / JPanel Form`), lalu letakkan logika event dan helper di method terpisah.

## Struktur Folder
```text
FotoStudio/
├── src/
│   ├── Entity/                # 13 POJO Entity + Enum status (sesuai tabel MySQL)
│   ├── Interface/             # Kontrak operasi layanan/DAO (Tahap 3+)
│   ├── Imple/                 # Implementasi JDBC & transaksi (Tahap 3+)
│   ├── Koneksi/               # Koneksi.java (JDBC + config.properties)
│   └── fotostudio/
│       ├── Main.java          # Entry point Swing + uji koneksi awal
│       ├── PasswordUtil.java  # PBKDF2WithHmacSHA256 hash & verify
│       ├── halaman/           # Form GUI pelanggan & admin (Tahap 4–5)
│       └── komponen/          # Komponen Swing reusable (Tahap 3)
├── database/
│   └── fotostudio_db.sql      # Schema lengkap + data demonstrasi
├── uploads/
│   ├── galeri/
│   ├── pembayaran/
│   └── konsep/
├── backups/
├── config.properties.example
└── README.md
```

## Panduan Instalasi & Menjalankan di NetBeans IDE 31

### 1. Siapkan Database MySQL (XAMPP & phpMyAdmin)
1. Buka **XAMPP Control Panel** lalu klik **Start** pada **Apache** dan **MySQL**.
2. Buka `http://localhost/phpmyadmin`.
3. Pilih tab **Import**, pilih file `FotoStudio/database/fotostudio_db.sql`, lalu klik **Go / Import**.
4. Pastikan database `fotostudio_db` muncul dengan 13 tabel.

### 2. Siapkan Konfigurasi Koneksi
1. Salin `FotoStudio/config.properties.example` menjadi `FotoStudio/config.properties`.
2. Sesuaikan `db.host`, `db.port`, `db.user`, `db.password`, serta opsi opsional `db.useSSL` (`false` untuk localhost XAMPP, `true` untuk server dengan TLS) dan `db.allowPublicKeyRetrieval` dengan MySQL/MariaDB Anda.
3. File `config.properties`, isi folder `uploads/` (selain `.gitkeep`), dan `backups/` sudah diabaikan oleh `.gitignore` agar kredensial dan data lokal tidak ikut ter-push ke GitHub.
4. Anda juga dapat menimpa konfigurasi menggunakan environment variable: `FOTOSTUDIO_DB_HOST`, `FOTOSTUDIO_DB_PORT`, `FOTOSTUDIO_DB_NAME`, `FOTOSTUDIO_DB_USER`, `FOTOSTUDIO_DB_PASSWORD`, `FOTOSTUDIO_DB_USE_SSL`, `FOTOSTUDIO_DB_ALLOW_PUBLIC_KEY`.

### 3. Gambar Placeholder Data Demonstrasi
12 file gambar placeholder yang cocok dengan path di `database/fotostudio_db.sql` telah dibuat di `uploads/galeri/`, `uploads/konsep/`, dan `uploads/pembayaran/`. Karena isi `uploads/` masuk daftar `.gitignore`, gambar lokal tersebut tidak ikut ter-push ke GitHub—Anda dapat menggantinya dengan foto studio asli kapan saja.

### 4. Buka Project di Apache NetBeans IDE 31
1. Buka NetBeans 31 → **File → New Project → Java with Ant → Java Application** (atau *Java Project with Existing Sources*).
2. Beri nama project `FotoStudio`, arahkan lokasi ke folder `FotoStudio/`, dan pastikan **Source Package Folders** menunjuk ke `FotoStudio/src`.
3. Pilih JDK **25** pada *Project Properties → Libraries → Java Platform*.
4. Tambahkan dependency **MySQL Connector/J** (`mysql-connector-j-9.x.x.jar`) melalui klik kanan **Libraries → Add JAR/Folder**.
5. Pastikan **Main Class** di *Project Properties → Run* adalah `fotostudio.Main`.
6. Klik **Run Project (F6)** untuk memverifikasi koneksi database berhasil.

## Kredensial Admin Demonstrasi
- **Username**: `admin`
- **Password**: `AdminFoto2027!`

> Password disimpan di tabel `admin` dalam format hash `PBKDF2WithHmacSHA256` (bukan plaintext). **Segera ganti password** melalui menu Pengaturan atau buat hash baru dengan menjalankan:
> ```bash
> java -cp build/classes fotostudio.PasswordUtil "PasswordBaruAnda"
> ```

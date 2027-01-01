# FotoStudio (Java Swing Desktop Application)

Aplikasi desktop pemesanan jasa fotografi studio berbasis **Java Swing**, **JDBC**, dan **MySQL** untuk **Apache NetBeans IDE 31** (kompatibel dengan **JDK 21** dan di atasnya).

## Status Saat Ini
Tahap yang selesai:
- **Tahap 1 — Fondasi Project & Database**: Struktur package `SNAPSTUDIO`, `Main.java`, `PasswordUtil.java`, `Koneksi.java`, 13 `Entity`, `database/fotostudio_db.sql`, `config.properties.example`, `.gitignore`, dan 12 gambar placeholder demo di `assets/demo/`.
- **Tahap 2 — DAO (`Interface` + `Imple`)**: `PaketFoto`, `KonsepFoto`, `Pelanggan`, dan `Jadwal` (dengan `PreparedStatement`, `try-with-resources`, transaksi JDBC, pengecekan overlap, dan `FOR UPDATE`).

> **Catatan Kejujuran Teknis**:
> 1. Lingkungan pembuatan project ini tidak memiliki `javac`/JDK, MySQL server, maupun Apache NetBeans. Karena itu seluruh file `.java` **belum dikompilasi/diuji terhadap MySQL hidup** di sini dan perlu Anda compile/jalankan di NetBeans 31 + XAMPP lokal.
> 2. Saya **tidak membuat file `.form` palsu** karena metadata XML `.form` NetBeans GUI Builder dihasilkan dan dikelola langsung oleh Matisse/NetBeans Form Editor agar tidak rusak saat dibuka di tab **Design**.

## Struktur Folder
```text
FotoStudio/
├── assets/
│   └── demo/                  # 12 gambar placeholder data demonstrasi (ikut GitHub)
├── src/
│   ├── Entity/                # 13 POJO Entity + Enum status (sesuai tabel MySQL)
│   ├── Interface/             # Kontrak DAO (PaketFoto, KonsepFoto, Pelanggan, Jadwal)
│   ├── Imple/                 # Implementasi JDBC & transaksi
│   ├── Koneksi/               # Koneksi.java (JDBC + config.properties)
│   └── fotostudio/
│       ├── Main.java          # Entry point Swing + cek koneksi awal
│       ├── PasswordUtil.java  # PBKDF2WithHmacSHA256 hash & verify
│       ├── halaman/           # Form GUI pelanggan & admin (tahap berikutnya)
│       └── komponen/          # Komponen Swing reusable
├── database/
│   └── fotostudio_db.sql      # Schema lengkap + data demonstrasi
├── uploads/                   # File upload runtime pengguna (diabaikan .gitignore)
│   ├── galeri/
│   ├── pembayaran/
│   └── konsep/
├── backups/                   # File backup SQL runtime (diabaikan .gitignore)
├── config.properties.example
├── .gitignore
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
12 file gambar placeholder yang cocok dengan path di `database/fotostudio_db.sql` disimpan di `FotoStudio/assets/demo/` agar dapat ikut disimpan di repository GitHub. Folder `uploads/` tetap khusus untuk file unggahan runtime pelanggan/admin.

### 4. Buka Project di Apache NetBeans IDE 31
1. Buka NetBeans 31 → **File → New Project → Java with Ant → Java Application** (atau *Java Project with Existing Sources*).
2. Beri nama project `FotoStudio`, arahkan lokasi ke folder `FotoStudio/`, dan pastikan **Source Package Folders** menunjuk ke `FotoStudio/src`.
3. Pilih **JDK 21** (atau JDK lebih baru yang kompatibel) pada *Project Properties → Libraries → Java Platform*.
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

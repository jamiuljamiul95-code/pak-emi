-- =============================================================================
-- FOTOSTUDIO DATABASE SCHEMA & SEED DATA
-- Database : fotostudio_db
-- Engine   : InnoDB (Mendukung Foreign Key & Transaksi JDBC)
-- Charset  : utf8mb4 / utf8mb4_unicode_ci
-- Kompatibel dengan MySQL 8+ / MariaDB 10.4+ (XAMPP & phpMyAdmin)
-- =============================================================================

CREATE DATABASE IF NOT EXISTS `fotostudio_db`
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

USE `fotostudio_db`;

-- Nonaktifkan sementara cek FK saat import ulang agar bersih
SET FOREIGN_KEY_CHECKS = 0;

DROP TABLE IF EXISTS `activity_log`;
DROP TABLE IF EXISTS `notifikasi`;
DROP TABLE IF EXISTS `refund`;
DROP TABLE IF EXISTS `transaksi`;
DROP TABLE IF EXISTS `pembayaran`;
DROP TABLE IF EXISTS `jadwal`;
DROP TABLE IF EXISTS `booking`;
DROP TABLE IF EXISTS `galeri`;
DROP TABLE IF EXISTS `konsep_foto`;
DROP TABLE IF EXISTS `paket_foto`;
DROP TABLE IF EXISTS `pelanggan`;
DROP TABLE IF EXISTS `pengaturan`;
DROP TABLE IF EXISTS `admin`;

SET FOREIGN_KEY_CHECKS = 1;

-- =============================================================================
-- 1. TABEL ADMIN
-- Password disimpan menggunakan PBKDF2WithHmacSHA256 (bukan plaintext)
-- Format: pbkdf2$<iterations>$<salt_base64>$<hash_base64>
-- =============================================================================
CREATE TABLE `admin` (
  `id_admin`      INT UNSIGNED NOT NULL AUTO_INCREMENT,
  `username`      VARCHAR(50)  NOT NULL,
  `password_hash` VARCHAR(255) NOT NULL,
  `nama_lengkap`  VARCHAR(100) NOT NULL,
  `email`         VARCHAR(120) DEFAULT NULL,
  `created_at`    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at`    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id_admin`),
  UNIQUE KEY `uq_admin_username` (`username`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- =============================================================================
-- 2. TABEL PELANGGAN
-- Pelanggan tidak perlu login; diidentifikasi unik oleh nomor HP
-- =============================================================================
CREATE TABLE `pelanggan` (
  `id_pelanggan` INT UNSIGNED NOT NULL AUTO_INCREMENT,
  `nama_lengkap` VARCHAR(100) NOT NULL,
  `no_hp`        VARCHAR(20)  NOT NULL,
  `email`        VARCHAR(120) DEFAULT NULL,
  `catatan`      TEXT         DEFAULT NULL,
  `created_at`   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at`   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id_pelanggan`),
  UNIQUE KEY `uq_pelanggan_no_hp` (`no_hp`),
  KEY `idx_pelanggan_nama` (`nama_lengkap`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- =============================================================================
-- 3. TABEL PAKET FOTO
-- =============================================================================
CREATE TABLE `paket_foto` (
  `id_paket`     INT UNSIGNED  NOT NULL AUTO_INCREMENT,
  `nama_paket`   VARCHAR(80)   NOT NULL,
  `harga`        DECIMAL(12,2) NOT NULL,
  `durasi_menit` SMALLINT UNSIGNED NOT NULL DEFAULT 60,
  `maks_orang`   TINYINT UNSIGNED  NOT NULL DEFAULT 1,
  `fasilitas`    TEXT          NOT NULL,
  `deskripsi`    TEXT          DEFAULT NULL,
  `gambar_path`  VARCHAR(255)  DEFAULT NULL,
  `is_active`    TINYINT(1)    NOT NULL DEFAULT 1,
  `created_at`   DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at`   DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id_paket`),
  UNIQUE KEY `uq_paket_nama` (`nama_paket`),
  CONSTRAINT `chk_paket_harga` CHECK (`harga` >= 0),
  CONSTRAINT `chk_paket_durasi` CHECK (`durasi_menit` > 0),
  CONSTRAINT `chk_paket_maks_orang` CHECK (`maks_orang` >= 1)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- =============================================================================
-- 4. TABEL KONSEP / BACKGROUND FOTO
-- =============================================================================
CREATE TABLE `konsep_foto` (
  `id_konsep`   INT UNSIGNED NOT NULL AUTO_INCREMENT,
  `nama_konsep` VARCHAR(100) NOT NULL,
  `deskripsi`   TEXT         DEFAULT NULL,
  `gambar_path` VARCHAR(255) DEFAULT NULL,
  `is_active`   TINYINT(1)   NOT NULL DEFAULT 1,
  `created_at`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id_konsep`),
  UNIQUE KEY `uq_konsep_nama` (`nama_konsep`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- =============================================================================
-- 5. TABEL GALERI
-- Hanya menyimpan path relatif di dalam folder uploads/galeri/
-- =============================================================================
CREATE TABLE `galeri` (
  `id_galeri`   INT UNSIGNED NOT NULL AUTO_INCREMENT,
  `judul`       VARCHAR(120) NOT NULL,
  `kategori`    VARCHAR(60)  DEFAULT 'Umum',
  `deskripsi`   TEXT         DEFAULT NULL,
  `gambar_path` VARCHAR(255) NOT NULL,
  `id_paket`    INT UNSIGNED DEFAULT NULL,
  `id_konsep`   INT UNSIGNED DEFAULT NULL,
  `created_at`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id_galeri`),
  KEY `idx_galeri_kategori` (`kategori`),
  KEY `fk_galeri_paket` (`id_paket`),
  KEY `fk_galeri_konsep` (`id_konsep`),
  CONSTRAINT `fk_galeri_paket`  FOREIGN KEY (`id_paket`)  REFERENCES `paket_foto` (`id_paket`)   ON DELETE SET NULL ON UPDATE CASCADE,
  CONSTRAINT `fk_galeri_konsep` FOREIGN KEY (`id_konsep`) REFERENCES `konsep_foto` (`id_konsep`) ON DELETE SET NULL ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- =============================================================================
-- 6. TABEL BOOKING
-- Status booking dan status pembayaran dipisahkan secara tegas
-- =============================================================================
CREATE TABLE `booking` (
  `id_booking`         INT UNSIGNED  NOT NULL AUTO_INCREMENT,
  `kode_booking`       VARCHAR(25)   NOT NULL,
  `id_pelanggan`       INT UNSIGNED  NOT NULL,
  `id_paket`           INT UNSIGNED  NOT NULL,
  `id_konsep`          INT UNSIGNED  DEFAULT NULL,
  `tanggal_pemotretan` DATE          NOT NULL,
  `jam_mulai`          TIME          NOT NULL,
  `jam_selesai`        TIME          NOT NULL,
  `jumlah_orang`       TINYINT UNSIGNED NOT NULL,
  `catatan_pelanggan`  TEXT          DEFAULT NULL,
  `total_harga`        DECIMAL(12,2) NOT NULL,
  `nominal_dp_wajib`   DECIMAL(12,2) NOT NULL DEFAULT 0.00,
  `status_booking`     ENUM(
    'MENUNGGU_KONFIRMASI',
    'DITERIMA',
    'DITOLAK',
    'MENUNGGU_PEMBATALAN',
    'DIBATALKAN',
    'SELESAI',
    'KEDALUWARSA'
  ) NOT NULL DEFAULT 'MENUNGGU_KONFIRMASI',
  `status_pembayaran`  ENUM(
    'BELUM_DIBAYAR',
    'MENUNGGU_VERIFIKASI',
    'DP_TERVERIFIKASI',
    'LUNAS',
    'DITOLAK',
    'REFUND_DIPROSES',
    'REFUND_SELESAI'
  ) NOT NULL DEFAULT 'BELUM_DIBAYAR',
  `batas_waktu_bayar`  DATETIME      NOT NULL,
  `alasan_penolakan`   TEXT          DEFAULT NULL,
  `alasan_pembatalan`  TEXT          DEFAULT NULL,
  `created_at`         DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at`         DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id_booking`),
  UNIQUE KEY `uq_booking_kode` (`kode_booking`),
  KEY `idx_booking_tanggal_jam` (`tanggal_pemotretan`, `jam_mulai`),
  KEY `idx_booking_status` (`status_booking`, `status_pembayaran`),
  KEY `fk_booking_pelanggan` (`id_pelanggan`),
  KEY `fk_booking_paket` (`id_paket`),
  KEY `fk_booking_konsep` (`id_konsep`),
  CONSTRAINT `fk_booking_pelanggan` FOREIGN KEY (`id_pelanggan`) REFERENCES `pelanggan` (`id_pelanggan`) ON DELETE RESTRICT ON UPDATE CASCADE,
  CONSTRAINT `fk_booking_paket`     FOREIGN KEY (`id_paket`)     REFERENCES `paket_foto` (`id_paket`)    ON DELETE RESTRICT ON UPDATE CASCADE,
  CONSTRAINT `fk_booking_konsep`    FOREIGN KEY (`id_konsep`)    REFERENCES `konsep_foto` (`id_konsep`)  ON DELETE SET NULL ON UPDATE CASCADE,
  CONSTRAINT `chk_booking_orang`    CHECK (`jumlah_orang` >= 1),
  CONSTRAINT `chk_booking_harga`    CHECK (`total_harga` >= 0),
  CONSTRAINT `chk_booking_jam`      CHECK (`jam_selesai` > `jam_mulai`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- =============================================================================
-- 7. TABEL JADWAL
-- UNIQUE(tanggal, jam_mulai) mencegah DOUBLE BOOKING secara fisik di database.
-- Gunakan transaksi JDBC + SELECT ... FOR UPDATE saat menyimpan booking.
-- =============================================================================
CREATE TABLE `jadwal` (
  `id_jadwal`   INT UNSIGNED NOT NULL AUTO_INCREMENT,
  `tanggal`     DATE         NOT NULL,
  `jam_mulai`   TIME         NOT NULL,
  `jam_selesai` TIME         NOT NULL,
  `status_slot` ENUM('TERSEDIA', 'DIBOOKING', 'DITUTUP') NOT NULL DEFAULT 'TERSEDIA',
  `id_booking`  INT UNSIGNED DEFAULT NULL,
  `keterangan`  VARCHAR(255) DEFAULT NULL,
  `updated_at`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id_jadwal`),
  UNIQUE KEY `uq_jadwal_slot` (`tanggal`, `jam_mulai`),
  KEY `idx_jadwal_status` (`tanggal`, `status_slot`),
  KEY `fk_jadwal_booking` (`id_booking`),
  CONSTRAINT `fk_jadwal_booking` FOREIGN KEY (`id_booking`) REFERENCES `booking` (`id_booking`) ON DELETE SET NULL ON UPDATE CASCADE,
  CONSTRAINT `chk_jadwal_jam` CHECK (`jam_selesai` > `jam_mulai`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- =============================================================================
-- 8. TABEL PEMBAYARAN
-- Menyimpan pengajuan pembayaran (DP / Pelunasan / Penuh) beserta path bukti
-- =============================================================================
CREATE TABLE `pembayaran` (
  `id_pembayaran`        INT UNSIGNED  NOT NULL AUTO_INCREMENT,
  `id_booking`           INT UNSIGNED  NOT NULL,
  `jenis_pembayaran`     ENUM('DP', 'PELUNASAN', 'PENUH') NOT NULL,
  `metode_pembayaran`    ENUM('TRANSFER_BANK', 'QRIS_SIMULASI') NOT NULL,
  `nominal_dibayar`      DECIMAL(12,2) NOT NULL,
  `bukti_path`           VARCHAR(255)  NOT NULL,
  `status_verifikasi`    ENUM('MENUNGGU_VERIFIKASI', 'DISETUJUI', 'DITOLAK') NOT NULL DEFAULT 'MENUNGGU_VERIFIKASI',
  `alasan_penolakan`     TEXT          DEFAULT NULL,
  `id_admin_verifikator` INT UNSIGNED  DEFAULT NULL,
  `tanggal_upload`       DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `tanggal_verifikasi`   DATETIME      DEFAULT NULL,
  PRIMARY KEY (`id_pembayaran`),
  KEY `idx_pembayaran_status` (`status_verifikasi`),
  KEY `fk_pembayaran_booking` (`id_booking`),
  KEY `fk_pembayaran_admin` (`id_admin_verifikator`),
  CONSTRAINT `fk_pembayaran_booking` FOREIGN KEY (`id_booking`)           REFERENCES `booking` (`id_booking`) ON DELETE CASCADE ON UPDATE CASCADE,
  CONSTRAINT `fk_pembayaran_admin`   FOREIGN KEY (`id_admin_verifikator`) REFERENCES `admin` (`id_admin`)     ON DELETE SET NULL ON UPDATE CASCADE,
  CONSTRAINT `chk_pembayaran_nominal` CHECK (`nominal_dibayar` > 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- =============================================================================
-- 9. TABEL TRANSAKSI
-- Buku besar riwayat transaksi pembayaran dan refund
-- =============================================================================
CREATE TABLE `transaksi` (
  `id_transaksi`      INT UNSIGNED  NOT NULL AUTO_INCREMENT,
  `kode_transaksi`    VARCHAR(30)   NOT NULL,
  `id_booking`        INT UNSIGNED  NOT NULL,
  `id_pembayaran`     INT UNSIGNED  DEFAULT NULL,
  `jenis_transaksi`   ENUM('PEMBAYARAN', 'REFUND') NOT NULL,
  `metode`            VARCHAR(40)   NOT NULL,
  `nominal`           DECIMAL(12,2) NOT NULL,
  `status`            ENUM('BERHASIL', 'DIPROSES', 'DITOLAK') NOT NULL DEFAULT 'BERHASIL',
  `keterangan`        TEXT          DEFAULT NULL,
  `tanggal_transaksi` DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id_transaksi`),
  UNIQUE KEY `uq_transaksi_kode` (`kode_transaksi`),
  KEY `idx_transaksi_tanggal` (`tanggal_transaksi`),
  KEY `fk_transaksi_booking` (`id_booking`),
  KEY `fk_transaksi_pembayaran` (`id_pembayaran`),
  CONSTRAINT `fk_transaksi_booking`    FOREIGN KEY (`id_booking`)    REFERENCES `booking` (`id_booking`)       ON DELETE RESTRICT ON UPDATE CASCADE,
  CONSTRAINT `fk_transaksi_pembayaran` FOREIGN KEY (`id_pembayaran`) REFERENCES `pembayaran` (`id_pembayaran`) ON DELETE SET NULL ON UPDATE CASCADE,
  CONSTRAINT `chk_transaksi_nominal` CHECK (`nominal` >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- =============================================================================
-- 10. TABEL REFUND
-- =============================================================================
CREATE TABLE `refund` (
  `id_refund`         INT UNSIGNED  NOT NULL AUTO_INCREMENT,
  `id_booking`        INT UNSIGNED  NOT NULL,
  `id_transaksi`      INT UNSIGNED  DEFAULT NULL,
  `total_terbayar`    DECIMAL(12,2) NOT NULL,
  `persentase_refund` DECIMAL(5,2)  NOT NULL,
  `nominal_refund`    DECIMAL(12,2) NOT NULL,
  `status_refund`     ENUM('MENUNGGU', 'DIPROSES', 'SELESAI', 'DITOLAK') NOT NULL DEFAULT 'MENUNGGU',
  `alasan`            TEXT          DEFAULT NULL,
  `catatan_admin`     TEXT          DEFAULT NULL,
  `id_admin`          INT UNSIGNED  DEFAULT NULL,
  `created_at`        DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `processed_at`      DATETIME      DEFAULT NULL,
  PRIMARY KEY (`id_refund`),
  KEY `fk_refund_booking` (`id_booking`),
  KEY `fk_refund_transaksi` (`id_transaksi`),
  KEY `fk_refund_admin` (`id_admin`),
  CONSTRAINT `fk_refund_booking`   FOREIGN KEY (`id_booking`)   REFERENCES `booking` (`id_booking`)     ON DELETE RESTRICT ON UPDATE CASCADE,
  CONSTRAINT `fk_refund_transaksi` FOREIGN KEY (`id_transaksi`) REFERENCES `transaksi` (`id_transaksi`) ON DELETE SET NULL ON UPDATE CASCADE,
  CONSTRAINT `fk_refund_admin`     FOREIGN KEY (`id_admin`)     REFERENCES `admin` (`id_admin`)         ON DELETE SET NULL ON UPDATE CASCADE,
  CONSTRAINT `chk_refund_persen`   CHECK (`persentase_refund` BETWEEN 0 AND 100),
  CONSTRAINT `chk_refund_nominal`  CHECK (`nominal_refund` >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- =============================================================================
-- 11. TABEL NOTIFIKASI (Dalam Aplikasi)
-- =============================================================================
CREATE TABLE `notifikasi` (
  `id_notifikasi` INT UNSIGNED NOT NULL AUTO_INCREMENT,
  `tipe_penerima` ENUM('ADMIN', 'PELANGGAN') NOT NULL,
  `id_booking`    INT UNSIGNED DEFAULT NULL,
  `judul`         VARCHAR(120) NOT NULL,
  `pesan`         TEXT         NOT NULL,
  `kategori`      ENUM('BOOKING', 'PEMBAYARAN', 'PEMBATALAN', 'PENGINGAT', 'SISTEM') NOT NULL DEFAULT 'SISTEM',
  `is_read`       TINYINT(1)   NOT NULL DEFAULT 0,
  `created_at`    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id_notifikasi`),
  KEY `idx_notifikasi_unread` (`tipe_penerima`, `is_read`),
  KEY `fk_notifikasi_booking` (`id_booking`),
  CONSTRAINT `fk_notifikasi_booking` FOREIGN KEY (`id_booking`) REFERENCES `booking` (`id_booking`) ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- =============================================================================
-- 12. TABEL PENGATURAN (Key-Value Studio & Kebijakan)
-- =============================================================================
CREATE TABLE `pengaturan` (
  `kunci`      VARCHAR(80)  NOT NULL,
  `nilai`      TEXT         NOT NULL,
  `deskripsi`  VARCHAR(255) DEFAULT NULL,
  `updated_at` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`kunci`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- =============================================================================
-- 13. TABEL ACTIVITY LOG
-- =============================================================================
CREATE TABLE `activity_log` (
  `id_log`      INT UNSIGNED NOT NULL AUTO_INCREMENT,
  `id_admin`    INT UNSIGNED DEFAULT NULL,
  `aksi`        VARCHAR(80)  NOT NULL,
  `modul`       VARCHAR(60)  NOT NULL,
  `target_kode` VARCHAR(60)  DEFAULT NULL,
  `keterangan`  TEXT         DEFAULT NULL,
  `created_at`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id_log`),
  KEY `idx_activity_created` (`created_at`),
  KEY `fk_activity_admin` (`id_admin`),
  CONSTRAINT `fk_activity_admin` FOREIGN KEY (`id_admin`) REFERENCES `admin` (`id_admin`) ON DELETE SET NULL ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- =============================================================================
-- DATA DEMONSTRASI (SEED DATA)
-- =============================================================================

-- Akun Admin Awal (DEMO ONLY)
-- Username : admin
-- Password : AdminFoto2027!  (Wajib segera diganti melalui menu Pengaturan!)
INSERT INTO `admin` (`username`, `password_hash`, `nama_lengkap`, `email`) VALUES
('admin', 'pbkdf2$120000$w+UufDYJiOCyGkkGBvPBng==$ntSEvEqH3YW+P1emPMpQ0Xsq6vJcSozC70zwf15U4l4=', 'Administrator FotoStudio', 'admin@fotostudio.local');

-- Pengaturan Studio & Kebijakan (dapat diubah melalui Dashboard Admin)
INSERT INTO `pengaturan` (`kunci`, `nilai`, `deskripsi`) VALUES
('studio_nama', 'FotoStudio', 'Nama studio fotografi'),
('studio_tagline', 'Mengabadikan Momen Berharga dengan Sentuhan Elegan', 'Tagline studio'),
('studio_alamat', 'Jl. Melati Indah No. 24, Bandung', 'Alamat lengkap studio'),
('studio_telepon', '0812-3456-7890', 'Nomor telepon/WhatsApp studio'),
('studio_email', 'halo@fotostudio.local', 'Email resmi studio'),
('studio_peta_info', '-6.917464, 107.619123 (Dekat Taman Kota Bandung)', 'Informasi lokasi/peta studio'),
('studio_fasilitas', 'Ruang Tunggu Ber-AC, Ruang Ganti & Make-up, Pencahayaan Softbox Profesional, Properti Estetik, Wi-Fi Gratis', 'Daftar fasilitas studio'),
('jam_buka', '09:00', 'Jam mulai operasional (HH:mm)'),
('jam_tutup', '17:00', 'Jam selesai operasional (HH:mm)'),
('durasi_sesi_menit', '60', 'Durasi standar satu sesi pemotretan (menit)'),
('persentase_dp', '30', 'Persentase uang muka / DP (0-100)'),
('persentase_refund', '50', 'Persentase pengembalian dana saat pembatalan disetujui (0-100)'),
('batas_bayar_jam', '24', 'Batas waktu pembayaran setelah booking dibuat (jam)'),
('bank_nama', 'BCA (Contoh Demonstrasi)', 'Nama bank transfer'),
('bank_no_rekening', '1234567890', 'Nomor rekening transfer'),
('bank_atas_nama', 'FotoStudio Official', 'Nama pemilik rekening');

-- Paket Foto Awal (Harga & fasilitas adalah DATA DEMONSTRASI)
INSERT INTO `paket_foto` (`nama_paket`, `harga`, `durasi_menit`, `maks_orang`, `fasilitas`, `deskripsi`, `gambar_path`, `is_active`) VALUES
(
  'Basic',
  250000.00,
  60,
  2,
  '1 jam sesi foto; 1 pilihan background; 10 foto edit warna; Semua file softcopy JPG',
  'Cocok untuk foto profil, potret solo, atau pasangan yang menginginkan hasil bersih dan minimalis.',
  'uploads/galeri/paket-basic.jpg',
  1
),
(
  'Standard',
  450000.00,
  60,
  5,
  '1 jam sesi foto; 2 pilihan background; 20 foto edit profesional; 2 cetak ukuran 10R; Semua file softcopy JPG',
  'Pilihan ideal untuk wisuda, keluarga kecil, atau grup sahabat dengan variasi konsep.',
  'uploads/galeri/paket-standard.jpg',
  1
),
(
  'Premium',
  750000.00,
  60,
  8,
  '1 jam sesi foto; Semua background tersedia; 35 foto retouch & color grading; 4 cetak 10R + 1 frame eksklusif; Prioritas editing; Semua file softcopy',
  'Pengalaman studio lengkap untuk keluarga besar, pre-wedding indoor, atau kebutuhan katalog brand.',
  'uploads/galeri/paket-premium.jpg',
  1
);

-- Konsep / Background Foto Awal
INSERT INTO `konsep_foto` (`nama_konsep`, `deskripsi`, `gambar_path`, `is_active`) VALUES
('Soft Cream Minimalist', 'Nuansa krem hangat dengan pencahayaan lembut yang memberikan kesan tenang dan elegan.', 'uploads/konsep/soft-cream.jpg', 1),
('Dusty Rose Editorial', 'Latar dusty pink artistik cocok untuk potret personal, wisuda, dan konten fashion.', 'uploads/konsep/dusty-rose.jpg', 1),
('Classic Dark Moody', 'Latar gelap dramatis dengan sorotan directional light untuk karakter yang kuat dan mewah.', 'uploads/konsep/dark-moody.jpg', 1),
('Clean White Studio', 'Background putih bersih multifungsi untuk katalog produk, keluarga, maupun pasfoto modern.', 'uploads/konsep/clean-white.jpg', 1);

-- Galeri Demonstrasi (Letakkan file gambar sesuai path di folder uploads/galeri/)
INSERT INTO `galeri` (`judul`, `kategori`, `deskripsi`, `gambar_path`, `id_paket`, `id_konsep`) VALUES
('Potret Elegan Cream', 'Potret', 'Hasil sesi solo dengan nuansa Soft Cream Minimalist.', 'uploads/galeri/contoh-potret-1.jpg', 1, 1),
('Momen Wisuda Hangat', 'Wisuda', 'Dokumentasi kelulusan bersama keluarga kecil.', 'uploads/galeri/contoh-wisuda-1.jpg', 2, 2),
('Editorial Dusty Rose', 'Editorial', 'Sesi konsep fashion dengan pencahayaan halus.', 'uploads/galeri/contoh-editorial-1.jpg', 3, 2),
('Keluarga Harmonis', 'Keluarga', 'Potret keluarga dengan latar putih bersih.', 'uploads/galeri/contoh-keluarga-1.jpg', 3, 4);

-- Pelanggan Demonstrasi
INSERT INTO `pelanggan` (`nama_lengkap`, `no_hp`, `email`, `catatan`) VALUES
('Nadia Putri', '081234560001', 'nadia.putri@example.com', 'Preferensi pencahayaan hangat'),
('Raka Pratama', '081234560002', 'raka.pratama@example.com', 'Foto wisuda bersama orang tua');

-- Booking Demonstrasi (Tanggal relatif ke masa depan agar valid secara konteks)
INSERT INTO `booking` (
  `kode_booking`, `id_pelanggan`, `id_paket`, `id_konsep`,
  `tanggal_pemotretan`, `jam_mulai`, `jam_selesai`, `jumlah_orang`,
  `catatan_pelanggan`, `total_harga`, `nominal_dp_wajib`,
  `status_booking`, `status_pembayaran`, `batas_waktu_bayar`
) VALUES
(
  'FS-2027-0001', 1, 2, 1,
  DATE_ADD(CURDATE(), INTERVAL 3 DAY), '10:00:00', '11:00:00', 3,
  'Mohon siapkan kursi kayu estetik.', 450000.00, 135000.00,
  'DITERIMA', 'DP_TERVERIFIKASI', DATE_ADD(NOW(), INTERVAL 24 HOUR)
),
(
  'FS-2027-0002', 2, 1, 4,
  DATE_ADD(CURDATE(), INTERVAL 5 DAY), '14:00:00', '15:00:00', 2,
  'Bawa toga wisuda.', 250000.00, 75000.00,
  'MENUNGGU_KONFIRMASI', 'BELUM_DIBAYAR', DATE_ADD(NOW(), INTERVAL 24 HOUR)
);

-- Sinkronisasi Slot Jadwal dari Booking Demonstrasi
INSERT INTO `jadwal` (`tanggal`, `jam_mulai`, `jam_selesai`, `status_slot`, `id_booking`, `keterangan`) VALUES
(DATE_ADD(CURDATE(), INTERVAL 3 DAY), '10:00:00', '11:00:00', 'DIBOOKING', 1, 'Dipesan oleh FS-2027-0001'),
(DATE_ADD(CURDATE(), INTERVAL 5 DAY), '14:00:00', '15:00:00', 'DIBOOKING', 2, 'Menunggu konfirmasi FS-2027-0002');

-- Pembayaran & Transaksi Demonstrasi untuk FS-2027-0001
INSERT INTO `pembayaran` (
  `id_booking`, `jenis_pembayaran`, `metode_pembayaran`,
  `nominal_dibayar`, `bukti_path`, `status_verifikasi`,
  `id_admin_verifikator`, `tanggal_verifikasi`
) VALUES
(
  1, 'DP', 'TRANSFER_BANK',
  135000.00, 'uploads/pembayaran/demo-bukti-fs-2027-0001.png', 'DISETUJUI',
  1, NOW()
);

INSERT INTO `transaksi` (
  `kode_transaksi`, `id_booking`, `id_pembayaran`, `jenis_transaksi`,
  `metode`, `nominal`, `status`, `keterangan`
) VALUES
(
  'TRX-2027-0001', 1, 1, 'PEMBAYARAN',
  'TRANSFER_BANK', 135000.00, 'BERHASIL', 'DP 30% untuk booking FS-2027-0001 (Demo)'
);

-- Notifikasi & Activity Log Awal
INSERT INTO `notifikasi` (`tipe_penerima`, `id_booking`, `judul`, `pesan`, `kategori`, `is_read`) VALUES
('ADMIN', 2, 'Booking Baru Masuk', 'Booking FS-2027-0002 atas nama Raka Pratama menunggu konfirmasi.', 'BOOKING', 0),
('PELANGGAN', 1, 'Booking Diterima', 'Booking FS-2027-0001 telah diterima dan DP Anda sudah diverifikasi.', 'BOOKING', 0);

INSERT INTO `activity_log` (`id_admin`, `aksi`, `modul`, `target_kode`, `keterangan`) VALUES
(1, 'INIT_DATABASE', 'SISTEM', 'fotostudio_db', 'Inisialisasi database dan data demonstrasi FotoStudio.');

-- =============================================================================
-- MIGRASI SKEMA FOTOSTUDIO: Ubah FK jadwal.id_booking menjadi ON DELETE RESTRICT
-- Aman dijalankan pada database fotostudio_db yang sudah ada (tanpa menghapus data)
-- dan tidak membuat foreign key ganda.
--
-- Catatan:
-- ON DELETE RESTRICT mencegah penghapusan booking jika slot masih mengacu padanya.
-- Untuk pembatalan/penolakan/kedaluwarsa booking, lepaskan slot menggunakan
-- JadwalImple.lepasSlotDariBooking(conn, idBooking) di dalam transaksi JDBC.
-- =============================================================================

USE `fotostudio_db`;

-- Hapus constraint lama terlebih dahulu jika ada (MySQL 8 / MariaDB 10.4+)
SET @fk_exists := (
  SELECT COUNT(*)
  FROM information_schema.TABLE_CONSTRAINTS
  WHERE CONSTRAINT_SCHEMA = DATABASE()
    AND TABLE_NAME = 'jadwal'
    AND CONSTRAINT_NAME = 'fk_jadwal_booking'
    AND CONSTRAINT_TYPE = 'FOREIGN KEY'
);

SET @drop_sql := IF(
  @fk_exists > 0,
  'ALTER TABLE `jadwal` DROP FOREIGN KEY `fk_jadwal_booking`',
  'SELECT "Constraint fk_jadwal_booking tidak ditemukan, lanjut tambah baru"'
);

PREPARE stmt_drop FROM @drop_sql;
EXECUTE stmt_drop;
DEALLOCATE PREPARE stmt_drop;

-- Tambahkan constraint baru dengan ON DELETE RESTRICT
ALTER TABLE `jadwal`
  ADD CONSTRAINT `fk_jadwal_booking`
  FOREIGN KEY (`id_booking`) REFERENCES `booking` (`id_booking`)
  ON DELETE RESTRICT
  ON UPDATE CASCADE;

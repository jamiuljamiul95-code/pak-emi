package Interface;

import Entity.Jadwal;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

/**
 * Kontrak operasi data (DAO) untuk tabel {@code jadwal}.
 * Mencakup pemeriksaan ketersediaan, pencegahan overlap, dan reservasi transaksional.
 */
public interface JadwalInterface {

    /** Menampilkan seluruh slot jadwal diurutkan berdasarkan tanggal dan jam mulai. */
    List<Jadwal> findAll() throws SQLException;

    /** Menampilkan seluruh slot jadwal pada tanggal tertentu. */
    List<Jadwal> findByTanggal(LocalDate tanggal) throws SQLException;

    /** Mencari slot jadwal berdasarkan primary key {@code id_jadwal}. */
    Optional<Jadwal> findById(int idJadwal) throws SQLException;

    /** Memeriksa apakah rentang jam pada tanggal tersebut bebas dari slot DIBOOKING/DITUTUP. */
    boolean isSlotAvailable(LocalDate tanggal, LocalTime jamMulai, LocalTime jamSelesai) throws SQLException;

    /**
     * Memeriksa ketersediaan menggunakan koneksi transaksi yang sedang aktif
     * dengan row-level locking ({@code FOR UPDATE}).
     */
    boolean isSlotAvailable(Connection conn, LocalDate tanggal, LocalTime jamMulai, LocalTime jamSelesai, int excludeIdJadwal) throws SQLException;

    /** Menambahkan slot jadwal baru dengan pengecekan anti-overlap secara transaksional. */
    Jadwal insert(Jadwal jadwal) throws SQLException;

    /** Mengubah slot jadwal dengan mencegah overlap dan melindungi slot yang sudah DIBOOKING. */
    boolean update(Jadwal jadwal) throws SQLException;

    /** Menghapus slot jadwal. Slot berstatus DIBOOKING atau terhubung ke booking tidak boleh dihapus. */
    boolean delete(int idJadwal) throws SQLException;

    /**
     * Memesan slot untuk sebuah booking dalam transaksi JDBC yang dimiliki pemanggil.
     * Menolak jika slot sudah dipesan, ditutup, atau bertabrakan dengan slot lain.
     */
    Jadwal reservasiSlot(Connection conn, LocalDate tanggal, LocalTime jamMulai, LocalTime jamSelesai,
                         int idBooking, String keterangan) throws SQLException;

    /**
     * Melepaskan slot yang terhubung ke booking (misalnya saat pembatalan disetujui admin)
     * dalam transaksi JDBC yang dimiliki pemanggil.
     */
    boolean lepasSlotDariBooking(Connection conn, int idBooking) throws SQLException;

    /** Menutup slot waktu tertentu agar tidak bisa dipesan pelanggan. */
    Jadwal tutupSlot(LocalDate tanggal, LocalTime jamMulai, LocalTime jamSelesai, String keterangan) throws SQLException;

    /** Membuka kembali slot yang berstatus DITUTUP menjadi TERSEDIA (tidak berlaku untuk DIBOOKING). */
    boolean bukaKembaliSlot(int idJadwal) throws SQLException;
}

package Interface;

import Entity.Jadwal;
import Entity.Jadwal.StatusSlot;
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

    /**
     * Representasi satu slot jam operasional untuk halaman manajemen jadwal admin,
     * mencakup slot virtual (belum ada baris di tabel {@code jadwal}) maupun slot tersimpan.
     */
    final class JadwalSlotAdminItem {
        private final Integer idJadwal;
        private final LocalDate tanggal;
        private final LocalTime jamMulai;
        private final LocalTime jamSelesai;
        private final StatusSlot statusSlot;
        private final Integer idBooking;
        private final String kodeBooking;
        private final String namaPelanggan;
        private final String statusBooking;
        private final String keterangan;

        public JadwalSlotAdminItem(Integer idJadwal, LocalDate tanggal, LocalTime jamMulai, LocalTime jamSelesai,
                                   StatusSlot statusSlot, Integer idBooking, String kodeBooking,
                                   String namaPelanggan, String statusBooking, String keterangan) {
            this.idJadwal = idJadwal;
            this.tanggal = tanggal;
            this.jamMulai = jamMulai;
            this.jamSelesai = jamSelesai;
            this.statusSlot = statusSlot;
            this.idBooking = idBooking;
            this.kodeBooking = kodeBooking;
            this.namaPelanggan = namaPelanggan;
            this.statusBooking = statusBooking;
            this.keterangan = keterangan;
        }

        public Integer getIdJadwal() {
            return idJadwal;
        }

        public LocalDate getTanggal() {
            return tanggal;
        }

        public LocalTime getJamMulai() {
            return jamMulai;
        }

        public LocalTime getJamSelesai() {
            return jamSelesai;
        }

        public StatusSlot getStatusSlot() {
            return statusSlot;
        }

        public Integer getIdBooking() {
            return idBooking;
        }

        public String getKodeBooking() {
            return kodeBooking;
        }

        public String getNamaPelanggan() {
            return namaPelanggan;
        }

        public String getStatusBooking() {
            return statusBooking;
        }

        public String getKeterangan() {
            return keterangan;
        }
    }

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

    /**
     * Mengambil seluruh slot jam operasional (default 09:00–17:00, durasi 60 menit) pada tanggal tertentu
     * yang digabung dengan data tabel {@code jadwal}, {@code booking}, dan {@code pelanggan} untuk admin.
     */
    List<JadwalSlotAdminItem> getDaftarJadwalOperasionalAdmin(LocalDate tanggal) throws SQLException;
}

package Interface;

import Entity.Pembayaran;
import Entity.Pembayaran.MetodePembayaran;
import Entity.Transaksi;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

/**
 * Kontrak operasi data (DAO) dan unggah bukti untuk tabel {@code pembayaran}.
 */
public interface PembayaranInterface {

    /**
     * Informasi rekening bank studio yang diambil dari tabel {@code pengaturan}.
     */
    final class InfoRekening {
        private final String namaBank;
        private final String noRekening;
        private final String atasNama;

        public InfoRekening(String namaBank, String noRekening, String atasNama) {
            this.namaBank = namaBank;
            this.noRekening = noRekening;
            this.atasNama = atasNama;
        }

        public String getNamaBank() {
            return namaBank;
        }

        public String getNoRekening() {
            return noRekening;
        }

        public String getAtasNama() {
            return atasNama;
        }
    }

    /**
     * Menyimpan pembayaran DP beserta unggahan bukti ke folder {@code uploads/pembayaran/}.
     * Mengubah {@code booking.status_pembayaran} menjadi {@code MENUNGGU_VERIFIKASI}
     * tanpa otomatis menerima booking atau melunasi pembayaran.
     */
    Pembayaran kirimPembayaranDp(int idBooking, MetodePembayaran metode, Path fileBukti) throws SQLException;

    /** Mencari data pembayaran berdasarkan primary key {@code id_pembayaran}. */
    Optional<Pembayaran> findById(int idPembayaran) throws SQLException;

    /** Menampilkan seluruh riwayat pengajuan pembayaran untuk satu booking. */
    List<Pembayaran> findByBooking(int idBooking) throws SQLException;

    /** Mengambil pengajuan pembayaran terbaru untuk satu booking (jika ada). */
    Optional<Pembayaran> findLatestByBooking(int idBooking) throws SQLException;

    /**
     * Admin menyetujui bukti pembayaran dalam satu transaksi JDBC atomik:
     * kunci baris pembayaran & booking, cegah verifikasi ganda/transaksi ganda,
     * perbarui status pembayaran & booking, catat transaksi, activity_log, dan notifikasi.
     */
    void verifikasiSetujuiDp(int idPembayaran, int idAdmin) throws SQLException;

    /**
     * Admin menolak bukti pembayaran dengan alasan wajib dalam satu transaksi JDBC atomik:
     * perbarui status pembayaran menjadi DITOLAK, simpan alasan penolakan, tetapkan batas waktu
     * pembayaran baru berdasarkan pengaturan studio agar pelanggan dapat upload ulang dari
     * halaman Cek Booking, dan catat activity_log serta notifikasi.
     */
    void verifikasiTolakDp(int idPembayaran, int idAdmin, String alasan) throws SQLException;

    /**
     * Menghitung total nominal pembayaran yang sudah berstatus {@code DISETUJUI}
     * untuk satu booking.
     */
    BigDecimal getTotalTerbayarTerverifikasi(int idBooking) throws SQLException;

    /** Mengambil riwayat transaksi (pembayaran/refund) untuk satu booking. */
    List<Transaksi> findTransaksiByBooking(int idBooking) throws SQLException;

    /**
     * Mencatat pelunasan oleh admin dalam satu transaksi JDBC atomik:
     * memvalidasi DP sudah terverifikasi, menghitung sisa pembayaran langsung dari database,
     * mencegah pelunasan ganda/melebihi sisa/booking final, menyimpan baris pembayaran
     * ({@code PELUNASAN}) & transaksi, lalu mengubah status pembayaran ke {@code LUNAS}
     * apabila total terbayar tepat sama dengan total harga paket.
     */
    Pembayaran catatPelunasan(int idBooking, int idAdmin, MetodePembayaran metode, BigDecimal nominal) throws SQLException;

    /** Mengambil informasi rekening transfer bank dari tabel {@code pengaturan}. */
    InfoRekening getInfoRekening() throws SQLException;
}

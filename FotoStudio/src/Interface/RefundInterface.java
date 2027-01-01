package Interface;

import Entity.Refund;
import Entity.Refund.StatusRefund;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

/**
 * Kontrak DAO pengelolaan data refund pada tabel {@code refund}.
 */
public interface RefundInterface {

    /**
     * Baris refund yang telah digabung dengan informasi booking, pelanggan,
     * paket foto, admin pemroses, dan kode transaksi pengembalian (jika selesai).
     */
    final class RefundItem {
        private final Refund refund;
        private final String kodeBooking;
        private final String namaPelanggan;
        private final String noHpPelanggan;
        private final String namaPaket;
        private final String statusBooking;
        private final String statusPembayaranBooking;
        private final String namaAdmin;
        private final String kodeTransaksi;

        public RefundItem(Refund refund, String kodeBooking, String namaPelanggan,
                          String noHpPelanggan, String namaPaket, String statusBooking,
                          String statusPembayaranBooking, String namaAdmin, String kodeTransaksi) {
            this.refund = refund;
            this.kodeBooking = kodeBooking;
            this.namaPelanggan = namaPelanggan;
            this.noHpPelanggan = noHpPelanggan;
            this.namaPaket = namaPaket;
            this.statusBooking = statusBooking;
            this.statusPembayaranBooking = statusPembayaranBooking;
            this.namaAdmin = namaAdmin;
            this.kodeTransaksi = kodeTransaksi;
        }

        public Refund getRefund() {
            return refund;
        }

        public String getKodeBooking() {
            return kodeBooking;
        }

        public String getNamaPelanggan() {
            return namaPelanggan;
        }

        public String getNoHpPelanggan() {
            return noHpPelanggan;
        }

        public String getNamaPaket() {
            return namaPaket;
        }

        public String getStatusBooking() {
            return statusBooking;
        }

        public String getStatusPembayaranBooking() {
            return statusPembayaranBooking;
        }

        public String getNamaAdmin() {
            return namaAdmin;
        }

        public String getKodeTransaksi() {
            return kodeTransaksi;
        }
    }

    /**
     * Mengambil daftar refund dengan filter kata kunci (kode booking / nama pelanggan)
     * dan filter status refund opsional.
     */
    List<RefundItem> getDaftarRefund(String keyword, StatusRefund statusFilter) throws SQLException;

    /** Mengambil detail satu data refund berdasarkan ID. */
    Optional<RefundItem> findById(int idRefund) throws SQLException;

    /** Mengambil seluruh riwayat refund untuk satu booking. */
    List<RefundItem> findByBooking(int idBooking) throws SQLException;

    /** Membaca nilai default {@code persentase_refund} dari tabel {@code pengaturan} (fallback 50%). */
    BigDecimal getPersentaseRefundDefault() throws SQLException;

    /** Menghitung total nominal refund yang telah selesai ({@code status_refund = 'SELESAI'}). */
    BigDecimal getTotalRefundSelesai() throws SQLException;

    /**
     * Menandai refund sebagai {@code SELESAI} secara atomik dalam satu transaksi JDBC:
     * <ol>
     *   <li>Memvalidasi refund masih berstatus {@code DIPROSES} dan belum memiliki transaksi pengembalian.</li>
     *   <li>Mencatat transaksi baru pada tabel {@code transaksi} dengan {@code jenis_transaksi = 'REFUND'}.</li>
     *   <li>Memperbarui {@code refund} ({@code status_refund = 'SELESAI'}, {@code id_transaksi},
     *       {@code processed_at}, {@code id_admin}, {@code catatan_admin}).</li>
     *   <li>Memperbarui {@code booking.status_pembayaran} menjadi {@code REFUND_SELESAI} bila tidak ada
     *       refund lain yang masih terbuka untuk booking tersebut.</li>
     *   <li>Mencatat {@code activity_log} dan {@code notifikasi}.</li>
     * </ol>
     *
     * @return objek {@link RefundItem} terbaru setelah ditandai selesai.
     */
    RefundItem selesaikanRefund(int idRefund, int idAdmin, String metodePengembalian, String catatanAdmin)
            throws SQLException;
}

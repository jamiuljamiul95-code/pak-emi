package Interface;

import Entity.Booking;
import Entity.Pembayaran;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Kontrak agregasi data untuk Dashboard Admin serta manajemen keputusan booking.
 */
public interface DashboardInterface {

    /** Penyebab pembatalan atau penolakan booking yang menentukan aturan refund. */
    enum PenyebabPembatalan {
        PIHAK_STUDIO("Pembatalan dari pihak studio (Refund 100%)"),
        PERMINTAAN_PELANGGAN("Pembatalan atas permintaan pelanggan (Sesuai pengaturan)");

        private final String label;

        PenyebabPembatalan(String label) {
            this.label = label;
        }

        public String getLabel() {
            return label;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    /** Ringkasan statistik utama dashboard langsung dari database. */
    final class StatistikDashboard {
        private final int totalBooking;
        private final int bookingMenungguKonfirmasi;
        private final int bookingDiterima;
        private final int bookingMenungguPembatalan;
        private final int totalPelanggan;
        private final BigDecimal totalPendapatan;
        private final BigDecimal totalPembayaranMasuk;
        private final BigDecimal totalRefundSelesai;
        private final int pembayaranMenungguVerifikasi;
        private final int refundDiproses;

        public StatistikDashboard(int totalBooking, int bookingMenungguKonfirmasi, int bookingDiterima,
                                  int totalPelanggan, BigDecimal totalPendapatan,
                                  int pembayaranMenungguVerifikasi) {
            this(totalBooking, bookingMenungguKonfirmasi, bookingDiterima, 0, totalPelanggan,
                    totalPendapatan, totalPendapatan, BigDecimal.ZERO,
                    pembayaranMenungguVerifikasi, 0);
        }

        public StatistikDashboard(int totalBooking, int bookingMenungguKonfirmasi, int bookingDiterima,
                                  int totalPelanggan, BigDecimal totalPendapatan,
                                  BigDecimal totalPembayaranMasuk, BigDecimal totalRefundSelesai,
                                  int pembayaranMenungguVerifikasi, int refundDiproses) {
            this(totalBooking, bookingMenungguKonfirmasi, bookingDiterima, 0, totalPelanggan,
                    totalPendapatan, totalPembayaranMasuk, totalRefundSelesai,
                    pembayaranMenungguVerifikasi, refundDiproses);
        }

        public StatistikDashboard(int totalBooking, int bookingMenungguKonfirmasi, int bookingDiterima,
                                  int bookingMenungguPembatalan, int totalPelanggan, BigDecimal totalPendapatan,
                                  BigDecimal totalPembayaranMasuk, BigDecimal totalRefundSelesai,
                                  int pembayaranMenungguVerifikasi, int refundDiproses) {
            this.totalBooking = totalBooking;
            this.bookingMenungguKonfirmasi = bookingMenungguKonfirmasi;
            this.bookingDiterima = bookingDiterima;
            this.bookingMenungguPembatalan = bookingMenungguPembatalan;
            this.totalPelanggan = totalPelanggan;
            this.totalPendapatan = totalPendapatan != null ? totalPendapatan : BigDecimal.ZERO;
            this.totalPembayaranMasuk = totalPembayaranMasuk != null ? totalPembayaranMasuk : BigDecimal.ZERO;
            this.totalRefundSelesai = totalRefundSelesai != null ? totalRefundSelesai : BigDecimal.ZERO;
            this.pembayaranMenungguVerifikasi = pembayaranMenungguVerifikasi;
            this.refundDiproses = refundDiproses;
        }

        public int getTotalBooking() {
            return totalBooking;
        }

        public int getBookingMenungguKonfirmasi() {
            return bookingMenungguKonfirmasi;
        }

        public int getBookingDiterima() {
            return bookingDiterima;
        }

        public int getBookingMenungguPembatalan() {
            return bookingMenungguPembatalan;
        }

        public int getTotalPelanggan() {
            return totalPelanggan;
        }

        /** Pendapatan bersih: Total Pembayaran Terverifikasi - Total Refund Selesai. */
        public BigDecimal getTotalPendapatan() {
            return totalPendapatan;
        }

        public BigDecimal getTotalPembayaranMasuk() {
            return totalPembayaranMasuk;
        }

        public BigDecimal getTotalRefundSelesai() {
            return totalRefundSelesai;
        }

        public int getPembayaranMenungguVerifikasi() {
            return pembayaranMenungguVerifikasi;
        }

        public int getRefundDiproses() {
            return refundDiproses;
        }
    }

    /** Hasil eksekusi penolakan atau pembatalan booking oleh admin. */
    final class HasilPembatalan {
        private final boolean adaRefund;
        private final Integer idRefund;
        private final BigDecimal totalTerbayar;
        private final BigDecimal persentaseRefund;
        private final BigDecimal nominalRefund;
        private final String statusRefund;

        public HasilPembatalan(boolean adaRefund, Integer idRefund, BigDecimal totalTerbayar,
                               BigDecimal persentaseRefund, BigDecimal nominalRefund, String statusRefund) {
            this.adaRefund = adaRefund;
            this.idRefund = idRefund;
            this.totalTerbayar = totalTerbayar != null ? totalTerbayar : BigDecimal.ZERO;
            this.persentaseRefund = persentaseRefund != null ? persentaseRefund : BigDecimal.ZERO;
            this.nominalRefund = nominalRefund != null ? nominalRefund : BigDecimal.ZERO;
            this.statusRefund = statusRefund;
        }

        public boolean isAdaRefund() {
            return adaRefund;
        }

        public Integer getIdRefund() {
            return idRefund;
        }

        public BigDecimal getTotalTerbayar() {
            return totalTerbayar;
        }

        public BigDecimal getPersentaseRefund() {
            return persentaseRefund;
        }

        public BigDecimal getNominalRefund() {
            return nominalRefund;
        }

        public String getStatusRefund() {
            return statusRefund;
        }
    }

    /** Titik data grafik bulanan pendapatan. */
    final class TitikPendapatanBulan {
        private final String labelBulan;
        private final BigDecimal nominal;

        public TitikPendapatanBulan(String labelBulan, BigDecimal nominal) {
            this.labelBulan = labelBulan;
            this.nominal = nominal != null ? nominal : BigDecimal.ZERO;
        }

        public String getLabelBulan() {
            return labelBulan;
        }

        public BigDecimal getNominal() {
            return nominal;
        }
    }

    /** Titik data grafik bulanan jumlah booking. */
    final class TitikBookingBulan {
        private final String labelBulan;
        private final int jumlah;

        public TitikBookingBulan(String labelBulan, int jumlah) {
            this.labelBulan = labelBulan;
            this.jumlah = jumlah;
        }

        public String getLabelBulan() {
            return labelBulan;
        }

        public int getJumlah() {
            return jumlah;
        }
    }

    /** Baris ringkasan aktivitas admin dari tabel {@code activity_log}. */
    final class AktivitasItem {
        private final int idLog;
        private final String namaAdmin;
        private final String aksi;
        private final String modul;
        private final String targetKode;
        private final String keterangan;
        private final LocalDateTime createdAt;

        public AktivitasItem(int idLog, String namaAdmin, String aksi, String modul,
                             String targetKode, String keterangan, LocalDateTime createdAt) {
            this.idLog = idLog;
            this.namaAdmin = namaAdmin;
            this.aksi = aksi;
            this.modul = modul;
            this.targetKode = targetKode;
            this.keterangan = keterangan;
            this.createdAt = createdAt;
        }

        public int getIdLog() {
            return idLog;
        }

        public String getNamaAdmin() {
            return namaAdmin;
        }

        public String getAksi() {
            return aksi;
        }

        public String getModul() {
            return modul;
        }

        public String getTargetKode() {
            return targetKode;
        }

        public String getKeterangan() {
            return keterangan;
        }

        public LocalDateTime getCreatedAt() {
            return createdAt;
        }
    }

    /** Baris antrean verifikasi pembayaran yang digabung dengan informasi booking. */
    final class AntreanPembayaranItem {
        private final Pembayaran pembayaran;
        private final String kodeBooking;
        private final String namaPelanggan;
        private final String noHpPelanggan;
        private final String namaPaket;
        private final String statusBooking;
        private final String statusPembayaranBooking;
        private final BigDecimal totalHargaBooking;

        public AntreanPembayaranItem(Pembayaran pembayaran, String kodeBooking, String namaPelanggan,
                                     String noHpPelanggan, String namaPaket, String statusBooking,
                                     String statusPembayaranBooking, BigDecimal totalHargaBooking) {
            this.pembayaran = pembayaran;
            this.kodeBooking = kodeBooking;
            this.namaPelanggan = namaPelanggan;
            this.noHpPelanggan = noHpPelanggan;
            this.namaPaket = namaPaket;
            this.statusBooking = statusBooking;
            this.statusPembayaranBooking = statusPembayaranBooking;
            this.totalHargaBooking = totalHargaBooking;
        }

        public Pembayaran getPembayaran() {
            return pembayaran;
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

        public BigDecimal getTotalHargaBooking() {
            return totalHargaBooking;
        }
    }

    /** Mengambil 6 angka ringkasan dashboard melalui query agregasi SQL. */
    StatistikDashboard getStatistik() throws SQLException;

    /** Mengambil total pendapatan per bulan untuk N bulan terakhir. */
    List<TitikPendapatanBulan> getGrafikPendapatanBulanan(int jumlahBulan) throws SQLException;

    /** Mengambil jumlah booking per bulan untuk N bulan terakhir. */
    List<TitikBookingBulan> getGrafikBookingBulanan(int jumlahBulan) throws SQLException;

    /** Mengambil daftar booking untuk manajemen admin dengan filter kata kunci (kode/nama). */
    List<Booking> getDaftarBooking(String keyword, int limit) throws SQLException;

    /** Mengambil daftar pembayaran (seluruh atau hanya MENUNGGU_VERIFIKASI) beserta ringkasan booking. */
    List<AntreanPembayaranItem> getDaftarPembayaran(boolean hanyaMenunggu) throws SQLException;

    /** Mengambil log aktivitas admin terbaru dari tabel {@code activity_log}. */
    List<AktivitasItem> getAktivitasTerbaru(int limit) throws SQLException;

    /**
     * Menolak booking beserta alasan wajib secara transaksional menggunakan persentase refund
     * default dari tabel {@code pengaturan}.
     * Jika booking sudah memiliki pembayaran {@code DISETUJUI}, catatan refund dibuat otomatis.
     */
    HasilPembatalan tolakBooking(int idBooking, int idAdmin, String alasan) throws SQLException;

    /**
     * Menolak booking beserta alasan wajib dan persentase refund opsional (0–100).
     * Jika {@code persentaseRefund} bernilai {@code null}, digunakan nilai default dari {@code pengaturan}.
     */
    HasilPembatalan tolakBooking(int idBooking, int idAdmin, String alasan, BigDecimal persentaseRefund)
            throws SQLException;

    /**
     * Membatalkan booking (termasuk booking yang sebelumnya sudah {@code DITERIMA}) beserta alasan wajib.
     * Bila booking sudah memiliki pembayaran {@code DISETUJUI}, otomatis membuat baris refund
     * berstatus {@code DIPROSES} dan mengubah {@code status_pembayaran} ke {@code REFUND_DIPROSES}.
     * Slot jadwal dilepaskan dalam transaksi JDBC yang sama tanpa menghapus riwayat pembayaran.
     */
    HasilPembatalan batalkanBooking(int idBooking, int idAdmin, String alasan, BigDecimal persentaseRefund)
            throws SQLException;

    /**
     * Menolak booking berdasarkan penyebab pembatalan wajib:
     * {@code PIHAK_STUDIO} -> refund otomatis 100%,
     * {@code PERMINTAAN_PELANGGAN} -> persentase dari tabel {@code pengaturan}.
     */
    HasilPembatalan tolakBooking(int idBooking, int idAdmin, String alasan, PenyebabPembatalan penyebab)
            throws SQLException;

    /**
     * Membatalkan booking (termasuk persetujuan pengajuan batal pelanggan) berdasarkan penyebab wajib:
     * {@code PIHAK_STUDIO} -> refund otomatis 100%,
     * {@code PERMINTAAN_PELANGGAN} -> persentase dari tabel {@code pengaturan}.
     */
    HasilPembatalan batalkanBooking(int idBooking, int idAdmin, String alasan, PenyebabPembatalan penyebab)
            throws SQLException;

    /**
     * Menolak pengajuan pembatalan pelanggan yang berstatus {@code MENUNGGU_PEMBATALAN}.
     * Mengembalikan status booking ke status aktif sebelumnya berdasarkan {@code status_pembayaran}
     * ({@code DITERIMA} bila DP/LUNAS, selain itu {@code MENUNGGU_KONFIRMASI}) dan tetap mengunci slot.
     */
    void tolakPengajuanPembatalan(int idBooking, int idAdmin, String catatanAdmin) throws SQLException;

    /**
     * Menandai booking sebagai {@code SELESAI} secara transaksional.
     * Hanya diperbolehkan apabila {@code status_booking = 'DITERIMA'}, {@code status_pembayaran = 'LUNAS'},
     * total pembayaran terverifikasi memenuhi harga paket, dan waktu selesai sesi (WITA) sudah terlewati.
     */
    void tandaiBookingSelesai(int idBooking, int idAdmin) throws SQLException;
}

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

    /** Ringkasan 6 statistik utama dashboard langsung dari database. */
    final class StatistikDashboard {
        private final int totalBooking;
        private final int bookingMenungguKonfirmasi;
        private final int bookingDiterima;
        private final int totalPelanggan;
        private final BigDecimal totalPendapatan;
        private final int pembayaranMenungguVerifikasi;

        public StatistikDashboard(int totalBooking, int bookingMenungguKonfirmasi, int bookingDiterima,
                                  int totalPelanggan, BigDecimal totalPendapatan, int pembayaranMenungguVerifikasi) {
            this.totalBooking = totalBooking;
            this.bookingMenungguKonfirmasi = bookingMenungguKonfirmasi;
            this.bookingDiterima = bookingDiterima;
            this.totalPelanggan = totalPelanggan;
            this.totalPendapatan = totalPendapatan != null ? totalPendapatan : BigDecimal.ZERO;
            this.pembayaranMenungguVerifikasi = pembayaranMenungguVerifikasi;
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

        public int getTotalPelanggan() {
            return totalPelanggan;
        }

        public BigDecimal getTotalPendapatan() {
            return totalPendapatan;
        }

        public int getPembayaranMenungguVerifikasi() {
            return pembayaranMenungguVerifikasi;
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
     * Menerima booking secara transaksional.
     * Hanya diperbolehkan jika status pembayaran sudah {@code DP_TERVERIFIKASI} atau {@code LUNAS}.
     */
    void terimaBooking(int idBooking, int idAdmin) throws SQLException;

    /**
     * Menolak booking beserta alasan wajib secara transaksional:
     * mengubah {@code status_booking = 'DITOLAK'}, melepaskan slot jadwal, menolak bukti yang masih menunggu,
     * dan mencatat {@code activity_log} serta {@code notifikasi}.
     */
    void tolakBooking(int idBooking, int idAdmin, String alasan) throws SQLException;

    /**
     * Menandai booking sebagai {@code SELESAI} secara transaksional.
     * Hanya diperbolehkan apabila {@code status_booking = 'DITERIMA'} dan {@code status_pembayaran = 'LUNAS'}.
     */
    void tandaiBookingSelesai(int idBooking, int idAdmin) throws SQLException;
}

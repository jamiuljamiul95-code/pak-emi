package Interface;

import Entity.Booking.StatusBooking;
import Entity.Booking.StatusPembayaran;
import Entity.Transaksi.JenisTransaksi;
import Entity.Transaksi.StatusTransaksi;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

/**
 * Kontrak DAO untuk Laporan Booking dan Laporan Pendapatan admin berdasarkan periode.
 */
public interface LaporanInterface {

    enum PeriodeLaporan {
        HARI_INI("Hari Ini"),
        MINGGU_INI("Minggu Ini"),
        BULAN_INI("Bulan Ini"),
        KUSTOM("Rentang Khusus");

        private final String label;

        PeriodeLaporan(String label) {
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

    /** Ringkasan metrik jumlah booking pada suatu rentang tanggal. */
    final class RingkasanLaporanBooking {
        private final int totalBooking;
        private final int diterima;
        private final int menungguKonfirmasi;
        private final int dibatalkan;
        private final int selesai;

        public RingkasanLaporanBooking(int totalBooking, int diterima, int menungguKonfirmasi,
                int dibatalkan, int selesai) {
            this.totalBooking = totalBooking;
            this.diterima = diterima;
            this.menungguKonfirmasi = menungguKonfirmasi;
            this.dibatalkan = dibatalkan;
            this.selesai = selesai;
        }

        public int getTotalBooking() {
            return totalBooking;
        }

        public int getDiterima() {
            return diterima;
        }

        public int getMenungguKonfirmasi() {
            return menungguKonfirmasi;
        }

        public int getDibatalkan() {
            return dibatalkan;
        }

        public int getSelesai() {
            return selesai;
        }
    }

    /** Satu baris daftar booking pada laporan periode. */
    final class BarisLaporanBooking {
        private final String kodeBooking;
        private final LocalDateTime createdAt;
        private final String namaPelanggan;
        private final String noHpPelanggan;
        private final String namaPaket;
        private final String namaKonsep;
        private final LocalDate tanggalPemotretan;
        private final LocalTime jamMulai;
        private final LocalTime jamSelesai;
        private final BigDecimal totalHarga;
        private final StatusBooking statusBooking;
        private final StatusPembayaran statusPembayaran;

        public BarisLaporanBooking(String kodeBooking, LocalDateTime createdAt, String namaPelanggan,
                String noHpPelanggan, String namaPaket, String namaKonsep, LocalDate tanggalPemotretan,
                LocalTime jamMulai, LocalTime jamSelesai, BigDecimal totalHarga,
                StatusBooking statusBooking, StatusPembayaran statusPembayaran) {
            this.kodeBooking = kodeBooking;
            this.createdAt = createdAt;
            this.namaPelanggan = namaPelanggan;
            this.noHpPelanggan = noHpPelanggan;
            this.namaPaket = namaPaket;
            this.namaKonsep = namaKonsep;
            this.tanggalPemotretan = tanggalPemotretan;
            this.jamMulai = jamMulai;
            this.jamSelesai = jamSelesai;
            this.totalHarga = totalHarga;
            this.statusBooking = statusBooking;
            this.statusPembayaran = statusPembayaran;
        }

        public String getKodeBooking() {
            return kodeBooking;
        }

        public LocalDateTime getCreatedAt() {
            return createdAt;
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

        public String getNamaKonsep() {
            return namaKonsep;
        }

        public LocalDate getTanggalPemotretan() {
            return tanggalPemotretan;
        }

        public LocalTime getJamMulai() {
            return jamMulai;
        }

        public LocalTime getJamSelesai() {
            return jamSelesai;
        }

        public BigDecimal getTotalHarga() {
            return totalHarga;
        }

        public StatusBooking getStatusBooking() {
            return statusBooking;
        }

        public StatusPembayaran getStatusPembayaran() {
            return statusPembayaran;
        }
    }

    /**
     * Ringkasan pendapatan pada periode tertentu.
     * Pendapatan bersih = totalPembayaranTerverifikasi (DISETUJUI) - totalRefundSelesai (SELESAI).
     * Refund berstatus MENUNGGU atau DIPROSES tidak mengurangi pendapatan bersih.
     */
    final class RingkasanLaporanPendapatan {
        private final BigDecimal totalPembayaranTerverifikasi;
        private final int jumlahPembayaranTerverifikasi;
        private final BigDecimal totalRefundSelesai;
        private final int jumlahRefundSelesai;
        private final int jumlahRefundBelumSelesai;
        private final BigDecimal nominalRefundBelumSelesai;

        public RingkasanLaporanPendapatan(BigDecimal totalPembayaranTerverifikasi,
                int jumlahPembayaranTerverifikasi, BigDecimal totalRefundSelesai,
                int jumlahRefundSelesai, int jumlahRefundBelumSelesai,
                BigDecimal nominalRefundBelumSelesai) {
            this.totalPembayaranTerverifikasi = totalPembayaranTerverifikasi != null
                    ? totalPembayaranTerverifikasi : BigDecimal.ZERO;
            this.jumlahPembayaranTerverifikasi = jumlahPembayaranTerverifikasi;
            this.totalRefundSelesai = totalRefundSelesai != null
                    ? totalRefundSelesai : BigDecimal.ZERO;
            this.jumlahRefundSelesai = jumlahRefundSelesai;
            this.jumlahRefundBelumSelesai = jumlahRefundBelumSelesai;
            this.nominalRefundBelumSelesai = nominalRefundBelumSelesai != null
                    ? nominalRefundBelumSelesai : BigDecimal.ZERO;
        }

        public BigDecimal getTotalPembayaranTerverifikasi() {
            return totalPembayaranTerverifikasi;
        }

        public int getJumlahPembayaranTerverifikasi() {
            return jumlahPembayaranTerverifikasi;
        }

        public BigDecimal getTotalRefundSelesai() {
            return totalRefundSelesai;
        }

        public int getJumlahRefundSelesai() {
            return jumlahRefundSelesai;
        }

        public int getJumlahRefundBelumSelesai() {
            return jumlahRefundBelumSelesai;
        }

        public BigDecimal getNominalRefundBelumSelesai() {
            return nominalRefundBelumSelesai;
        }

        public BigDecimal getPendapatanBersih() {
            return totalPembayaranTerverifikasi.subtract(totalRefundSelesai);
        }
    }

    /** Satu baris rincian buku besar transaksi pada laporan pendapatan. */
    final class BarisLaporanTransaksi {
        private final LocalDateTime tanggalTransaksi;
        private final String kodeTransaksi;
        private final String kodeBooking;
        private final String namaPelanggan;
        private final JenisTransaksi jenisTransaksi;
        private final String metode;
        private final BigDecimal nominal;
        private final StatusTransaksi statusTransaksi;
        private final StatusBooking statusBooking;
        private final StatusPembayaran statusPembayaran;
        private final String keterangan;

        public BarisLaporanTransaksi(LocalDateTime tanggalTransaksi, String kodeTransaksi,
                String kodeBooking, String namaPelanggan, JenisTransaksi jenisTransaksi,
                String metode, BigDecimal nominal, StatusTransaksi statusTransaksi,
                StatusBooking statusBooking, StatusPembayaran statusPembayaran, String keterangan) {
            this.tanggalTransaksi = tanggalTransaksi;
            this.kodeTransaksi = kodeTransaksi;
            this.kodeBooking = kodeBooking;
            this.namaPelanggan = namaPelanggan;
            this.jenisTransaksi = jenisTransaksi;
            this.metode = metode;
            this.nominal = nominal;
            this.statusTransaksi = statusTransaksi;
            this.statusBooking = statusBooking;
            this.statusPembayaran = statusPembayaran;
            this.keterangan = keterangan;
        }

        public LocalDateTime getTanggalTransaksi() {
            return tanggalTransaksi;
        }

        public String getKodeTransaksi() {
            return kodeTransaksi;
        }

        public String getKodeBooking() {
            return kodeBooking;
        }

        public String getNamaPelanggan() {
            return namaPelanggan;
        }

        public JenisTransaksi getJenisTransaksi() {
            return jenisTransaksi;
        }

        public String getMetode() {
            return metode;
        }

        public BigDecimal getNominal() {
            return nominal;
        }

        public StatusTransaksi getStatusTransaksi() {
            return statusTransaksi;
        }

        public StatusBooking getStatusBooking() {
            return statusBooking;
        }

        public StatusPembayaran getStatusPembayaran() {
            return statusPembayaran;
        }

        public String getKeterangan() {
            return keterangan;
        }
    }

    RingkasanLaporanBooking getRingkasanBooking(LocalDate mulai, LocalDate selesai) throws SQLException;

    List<BarisLaporanBooking> getDaftarBookingPeriode(LocalDate mulai, LocalDate selesai) throws SQLException;

    RingkasanLaporanPendapatan getRingkasanPendapatan(LocalDate mulai, LocalDate selesai) throws SQLException;

    List<BarisLaporanTransaksi> getRincianTransaksiPeriode(LocalDate mulai, LocalDate selesai) throws SQLException;
}

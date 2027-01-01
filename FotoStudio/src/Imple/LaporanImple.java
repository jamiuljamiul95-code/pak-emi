package Imple;

import Entity.Booking.StatusBooking;
import Entity.Booking.StatusPembayaran;
import Entity.Transaksi.JenisTransaksi;
import Entity.Transaksi.StatusTransaksi;
import Interface.LaporanInterface;
import Koneksi.Koneksi;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Time;
import java.sql.Timestamp;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.List;

/**
 * Implementasi JDBC Laporan Booking &amp; Laporan Pendapatan berbasis data nyata database.
 *
 * <p>Prinsip perhitungan:</p>
 * <ul>
 *   <li>Hanya pembayaran berstatus {@code DISETUJUI} pada tabel {@code pembayaran} yang dihitung
 *       (setiap baris DP/Pelunasan/Penuh dijumlahkan sekali, tanpa penghitungan ganda).</li>
 *   <li>Hanya refund berstatus {@code SELESAI} pada tabel {@code refund} yang dikurangkan
 *       dari pendapatan bersih. Refund {@code MENUNGGU} atau {@code DIPROSES} hanya ditampilkan
 *       sebagai catatan informasional.</li>
 *   <li>Status booking, status pembayaran, dan status transaksi tetap terpisah.</li>
 * </ul>
 */
public class LaporanImple implements LaporanInterface {

    @Override
    public RingkasanLaporanBooking getRingkasanBooking(LocalDate mulai, LocalDate selesai) throws SQLException {
        validateRange(mulai, selesai);
        Timestamp startTs = Timestamp.valueOf(mulai.atStartOfDay());
        Timestamp endExclusiveTs = Timestamp.valueOf(selesai.plusDays(1).atStartOfDay());

        String sql = "SELECT COUNT(*) AS total_booking, "
                + "COALESCE(SUM(CASE WHEN status_booking = 'DITERIMA' THEN 1 ELSE 0 END), 0) AS jml_diterima, "
                + "COALESCE(SUM(CASE WHEN status_booking = 'MENUNGGU_KONFIRMASI' THEN 1 ELSE 0 END), 0) AS jml_menunggu, "
                + "COALESCE(SUM(CASE WHEN status_booking = 'DIBATALKAN' THEN 1 ELSE 0 END), 0) AS jml_dibatalkan, "
                + "COALESCE(SUM(CASE WHEN status_booking = 'SELESAI' THEN 1 ELSE 0 END), 0) AS jml_selesai "
                + "FROM booking "
                + "WHERE created_at >= ? AND created_at < ?";

        try (Connection conn = Koneksi.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setTimestamp(1, startTs);
            ps.setTimestamp(2, endExclusiveTs);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return new RingkasanLaporanBooking(
                            rs.getInt("total_booking"),
                            rs.getInt("jml_diterima"),
                            rs.getInt("jml_menunggu"),
                            rs.getInt("jml_dibatalkan"),
                            rs.getInt("jml_selesai")
                    );
                }
            }
        }
        return new RingkasanLaporanBooking(0, 0, 0, 0, 0);
    }

    @Override
    public List<BarisLaporanBooking> getDaftarBookingPeriode(LocalDate mulai, LocalDate selesai) throws SQLException {
        validateRange(mulai, selesai);
        Timestamp startTs = Timestamp.valueOf(mulai.atStartOfDay());
        Timestamp endExclusiveTs = Timestamp.valueOf(selesai.plusDays(1).atStartOfDay());

        String sql = "SELECT b.kode_booking, b.created_at, p.nama_lengkap, p.no_hp, "
                + "pf.nama_paket, kf.nama_konsep, b.tanggal_pemotretan, b.jam_mulai, b.jam_selesai, "
                + "b.total_harga, b.status_booking, b.status_pembayaran "
                + "FROM booking b "
                + "JOIN pelanggan p ON p.id_pelanggan = b.id_pelanggan "
                + "JOIN paket_foto pf ON pf.id_paket = b.id_paket "
                + "LEFT JOIN konsep_foto kf ON kf.id_konsep = b.id_konsep "
                + "WHERE b.created_at >= ? AND b.created_at < ? "
                + "ORDER BY b.created_at DESC, b.id_booking DESC";

        List<BarisLaporanBooking> list = new ArrayList<>();
        try (Connection conn = Koneksi.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setTimestamp(1, startTs);
            ps.setTimestamp(2, endExclusiveTs);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Timestamp created = rs.getTimestamp("created_at");
                    Date tgl = rs.getDate("tanggal_pemotretan");
                    Time jamMulai = rs.getTime("jam_mulai");
                    Time jamSelesai = rs.getTime("jam_selesai");
                    BigDecimal totalHarga = rs.getBigDecimal("total_harga");
                    list.add(new BarisLaporanBooking(
                            rs.getString("kode_booking"),
                            created != null ? created.toLocalDateTime() : null,
                            rs.getString("nama_lengkap"),
                            rs.getString("no_hp"),
                            rs.getString("nama_paket"),
                            rs.getString("nama_konsep"),
                            tgl != null ? tgl.toLocalDate() : null,
                            jamMulai != null ? jamMulai.toLocalTime() : null,
                            jamSelesai != null ? jamSelesai.toLocalTime() : null,
                            totalHarga != null ? totalHarga : BigDecimal.ZERO,
                            StatusBooking.valueOf(rs.getString("status_booking")),
                            StatusPembayaran.valueOf(rs.getString("status_pembayaran"))
                    ));
                }
            }
        }
        return list;
    }

    @Override
    public RingkasanLaporanPendapatan getRingkasanPendapatan(LocalDate mulai, LocalDate selesai) throws SQLException {
        validateRange(mulai, selesai);
        Timestamp startTs = Timestamp.valueOf(mulai.atStartOfDay());
        Timestamp endExclusiveTs = Timestamp.valueOf(selesai.plusDays(1).atStartOfDay());

        BigDecimal totalBayar = BigDecimal.ZERO;
        int jmlBayar = 0;
        BigDecimal totalRefundSelesai = BigDecimal.ZERO;
        int jmlRefundSelesai = 0;
        int jmlRefundBelumSelesai = 0;
        BigDecimal nominalRefundBelumSelesai = BigDecimal.ZERO;

        // 1. Pembayaran terverifikasi unik (DP / PELUNASAN / PENUH tanpa join berlebih)
        String sqlBayar = "SELECT COUNT(*) AS jml, COALESCE(SUM(nominal_dibayar), 0) AS total "
                + "FROM pembayaran "
                + "WHERE status_verifikasi = 'DISETUJUI' "
                + "AND COALESCE(tanggal_verifikasi, tanggal_upload) >= ? "
                + "AND COALESCE(tanggal_verifikasi, tanggal_upload) < ?";

        // 2. Refund selesai (hanya ini yang mengurangi pendapatan bersih)
        String sqlRefundSelesai = "SELECT COUNT(*) AS jml, COALESCE(SUM(nominal_refund), 0) AS total "
                + "FROM refund "
                + "WHERE status_refund = 'SELESAI' "
                + "AND COALESCE(processed_at, created_at) >= ? "
                + "AND COALESCE(processed_at, created_at) < ?";

        // 3. Refund belum selesai (informasional saja, TIDAK dikurangkan dari pendapatan bersih)
        String sqlRefundPending = "SELECT COUNT(*) AS jml, COALESCE(SUM(nominal_refund), 0) AS total "
                + "FROM refund "
                + "WHERE status_refund IN ('MENUNGGU', 'DIPROSES') "
                + "AND created_at >= ? AND created_at < ?";

        try (Connection conn = Koneksi.getConnection()) {
            try (PreparedStatement ps = conn.prepareStatement(sqlBayar)) {
                ps.setTimestamp(1, startTs);
                ps.setTimestamp(2, endExclusiveTs);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        jmlBayar = rs.getInt("jml");
                        BigDecimal val = rs.getBigDecimal("total");
                        totalBayar = val != null ? val : BigDecimal.ZERO;
                    }
                }
            }
            try (PreparedStatement ps = conn.prepareStatement(sqlRefundSelesai)) {
                ps.setTimestamp(1, startTs);
                ps.setTimestamp(2, endExclusiveTs);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        jmlRefundSelesai = rs.getInt("jml");
                        BigDecimal val = rs.getBigDecimal("total");
                        totalRefundSelesai = val != null ? val : BigDecimal.ZERO;
                    }
                }
            }
            try (PreparedStatement ps = conn.prepareStatement(sqlRefundPending)) {
                ps.setTimestamp(1, startTs);
                ps.setTimestamp(2, endExclusiveTs);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        jmlRefundBelumSelesai = rs.getInt("jml");
                        BigDecimal val = rs.getBigDecimal("total");
                        nominalRefundBelumSelesai = val != null ? val : BigDecimal.ZERO;
                    }
                }
            }
        }

        return new RingkasanLaporanPendapatan(
                totalBayar,
                jmlBayar,
                totalRefundSelesai,
                jmlRefundSelesai,
                jmlRefundBelumSelesai,
                nominalRefundBelumSelesai
        );
    }

    @Override
    public List<BarisLaporanTransaksi> getRincianTransaksiPeriode(LocalDate mulai, LocalDate selesai)
            throws SQLException {
        validateRange(mulai, selesai);
        Timestamp startTs = Timestamp.valueOf(mulai.atStartOfDay());
        Timestamp endExclusiveTs = Timestamp.valueOf(selesai.plusDays(1).atStartOfDay());

        String sql = "SELECT t.tanggal_transaksi, t.kode_transaksi, b.kode_booking, p.nama_lengkap, "
                + "t.jenis_transaksi, t.metode, t.nominal, t.status, "
                + "b.status_booking, b.status_pembayaran, t.keterangan "
                + "FROM transaksi t "
                + "JOIN booking b ON b.id_booking = t.id_booking "
                + "JOIN pelanggan p ON p.id_pelanggan = b.id_pelanggan "
                + "WHERE t.tanggal_transaksi >= ? AND t.tanggal_transaksi < ? "
                + "ORDER BY t.tanggal_transaksi DESC, t.id_transaksi DESC";

        List<BarisLaporanTransaksi> list = new ArrayList<>();
        try (Connection conn = Koneksi.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setTimestamp(1, startTs);
            ps.setTimestamp(2, endExclusiveTs);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Timestamp ts = rs.getTimestamp("tanggal_transaksi");
                    BigDecimal nominal = rs.getBigDecimal("nominal");
                    list.add(new BarisLaporanTransaksi(
                            ts != null ? ts.toLocalDateTime() : null,
                            rs.getString("kode_transaksi"),
                            rs.getString("kode_booking"),
                            rs.getString("nama_lengkap"),
                            JenisTransaksi.valueOf(rs.getString("jenis_transaksi")),
                            rs.getString("metode"),
                            nominal != null ? nominal : BigDecimal.ZERO,
                            StatusTransaksi.valueOf(rs.getString("status")),
                            StatusBooking.valueOf(rs.getString("status_booking")),
                            StatusPembayaran.valueOf(rs.getString("status_pembayaran")),
                            rs.getString("keterangan")
                    ));
                }
            }
        }
        return list;
    }

    /** Menghitung rentang tanggal [mulai, selesai] untuk preset filter berdasarkan zona waktu studio. */
    public static LocalDate[] hitungRentangPeriode(PeriodeLaporan periode, LocalDate acuan) {
        LocalDate hariIni = acuan != null ? acuan : LocalDateTime.now(Koneksi.APP_ZONE).toLocalDate();
        return switch (periode) {
            case HARI_INI -> new LocalDate[] { hariIni, hariIni };
            case MINGGU_INI -> new LocalDate[] {
                    hariIni.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)),
                    hariIni.with(TemporalAdjusters.nextOrSame(DayOfWeek.SUNDAY))
            };
            case BULAN_INI -> new LocalDate[] {
                    hariIni.withDayOfMonth(1),
                    hariIni.withDayOfMonth(hariIni.lengthOfMonth())
            };
            case KUSTOM -> new LocalDate[] { hariIni, hariIni };
        };
    }

    private void validateRange(LocalDate mulai, LocalDate selesai) {
        if (mulai == null || selesai == null) {
            throw new IllegalArgumentException("Tanggal mulai dan tanggal selesai wajib diisi.");
        }
        if (selesai.isBefore(mulai)) {
            throw new IllegalArgumentException("Tanggal selesai tidak boleh lebih awal dari tanggal mulai.");
        }
    }
}

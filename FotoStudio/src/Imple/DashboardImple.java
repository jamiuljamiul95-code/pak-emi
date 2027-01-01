package Imple;

import Entity.Booking;
import Entity.Booking.StatusBooking;
import Entity.Booking.StatusPembayaran;
import Entity.Pembayaran;
import Entity.Pembayaran.JenisPembayaran;
import Entity.Pembayaran.MetodePembayaran;
import Entity.Pembayaran.StatusVerifikasi;
import Interface.DashboardInterface;
import Interface.JadwalInterface;
import Koneksi.Koneksi;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Time;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Implementasi JDBC untuk query agregasi Dashboard Admin, grafik bulanan,
 * daftar booking/pembayaran, aktivitas terbaru, dan keputusan terima/tolak booking.
 */
public class DashboardImple implements DashboardInterface {

    private static final DateTimeFormatter LABEL_BULAN_FMT =
            DateTimeFormatter.ofPattern("MMM yy", Locale.of("id", "ID"));

    private final JadwalInterface jadwalDao;

    public DashboardImple() {
        this(new JadwalImple());
    }

    public DashboardImple(JadwalInterface jadwalDao) {
        this.jadwalDao = jadwalDao != null ? jadwalDao : new JadwalImple();
    }

    @Override
    public StatistikDashboard getStatistik() throws SQLException {
        int totalBooking = 0;
        int menungguKonfirmasi = 0;
        int diterima = 0;
        int totalPelanggan = 0;
        BigDecimal pendapatan = BigDecimal.ZERO;
        int pembayaranMenunggu = 0;

        String sqlBooking = "SELECT "
                + "COUNT(*) AS total_booking, "
                + "COALESCE(SUM(CASE WHEN status_booking = 'MENUNGGU_KONFIRMASI' THEN 1 ELSE 0 END), 0) AS menunggu_konfirmasi, "
                + "COALESCE(SUM(CASE WHEN status_booking = 'DITERIMA' THEN 1 ELSE 0 END), 0) AS diterima "
                + "FROM booking";
        String sqlPelanggan = "SELECT COUNT(*) AS total_pelanggan FROM pelanggan";
        String sqlPendapatan = "SELECT COALESCE(SUM(nominal), 0) AS total_pendapatan FROM transaksi "
                + "WHERE jenis_transaksi = 'PEMBAYARAN' AND status = 'BERHASIL'";
        String sqlMenungguVerif = "SELECT COUNT(*) AS menunggu_verif FROM pembayaran "
                + "WHERE status_verifikasi = 'MENUNGGU_VERIFIKASI'";

        try (Connection conn = Koneksi.getConnection()) {
            try (PreparedStatement ps = conn.prepareStatement(sqlBooking);
                 ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    totalBooking = rs.getInt("total_booking");
                    menungguKonfirmasi = rs.getInt("menunggu_konfirmasi");
                    diterima = rs.getInt("diterima");
                }
            }
            try (PreparedStatement ps = conn.prepareStatement(sqlPelanggan);
                 ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    totalPelanggan = rs.getInt("total_pelanggan");
                }
            }
            try (PreparedStatement ps = conn.prepareStatement(sqlPendapatan);
                 ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    BigDecimal val = rs.getBigDecimal("total_pendapatan");
                    pendapatan = val != null ? val : BigDecimal.ZERO;
                }
            }
            try (PreparedStatement ps = conn.prepareStatement(sqlMenungguVerif);
                 ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    pembayaranMenunggu = rs.getInt("menunggu_verif");
                }
            }
        }

        return new StatistikDashboard(
                totalBooking,
                menungguKonfirmasi,
                diterima,
                totalPelanggan,
                pendapatan,
                pembayaranMenunggu
        );
    }

    @Override
    public List<TitikPendapatanBulan> getGrafikPendapatanBulanan(int jumlahBulan) throws SQLException {
        int months = Math.max(1, Math.min(jumlahBulan, 12));
        YearMonth sekarang = YearMonth.now(Koneksi.APP_ZONE);
        YearMonth awal = sekarang.minusMonths(months - 1L);

        Map<String, BigDecimal> bucket = new LinkedHashMap<>();
        for (int i = 0; i < months; i++) {
            YearMonth ym = awal.plusMonths(i);
            bucket.put(ym.toString(), BigDecimal.ZERO);
        }

        LocalDate startDate = awal.atDay(1);
        LocalDate endExclusive = sekarang.plusMonths(1).atDay(1);

        String sql = "SELECT DATE_FORMAT(tanggal_transaksi, '%Y-%m') AS ym, COALESCE(SUM(nominal), 0) AS total "
                + "FROM transaksi "
                + "WHERE jenis_transaksi = 'PEMBAYARAN' AND status = 'BERHASIL' "
                + "AND tanggal_transaksi >= ? AND tanggal_transaksi < ? "
                + "GROUP BY DATE_FORMAT(tanggal_transaksi, '%Y-%m') "
                + "ORDER BY ym ASC";

        try (Connection conn = Koneksi.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setTimestamp(1, Timestamp.valueOf(startDate.atStartOfDay()));
            ps.setTimestamp(2, Timestamp.valueOf(endExclusive.atStartOfDay()));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String ym = rs.getString("ym");
                    BigDecimal total = rs.getBigDecimal("total");
                    if (bucket.containsKey(ym) && total != null) {
                        bucket.put(ym, total);
                    }
                }
            }
        }

        List<TitikPendapatanBulan> result = new ArrayList<>();
        for (Map.Entry<String, BigDecimal> entry : bucket.entrySet()) {
            YearMonth ym = YearMonth.parse(entry.getKey());
            result.add(new TitikPendapatanBulan(ym.format(LABEL_BULAN_FMT), entry.getValue()));
        }
        return result;
    }

    @Override
    public List<TitikBookingBulan> getGrafikBookingBulanan(int jumlahBulan) throws SQLException {
        int months = Math.max(1, Math.min(jumlahBulan, 12));
        YearMonth sekarang = YearMonth.now(Koneksi.APP_ZONE);
        YearMonth awal = sekarang.minusMonths(months - 1L);

        Map<String, Integer> bucket = new LinkedHashMap<>();
        for (int i = 0; i < months; i++) {
            YearMonth ym = awal.plusMonths(i);
            bucket.put(ym.toString(), 0);
        }

        LocalDate startDate = awal.atDay(1);
        LocalDate endExclusive = sekarang.plusMonths(1).atDay(1);

        String sql = "SELECT DATE_FORMAT(created_at, '%Y-%m') AS ym, COUNT(*) AS total "
                + "FROM booking "
                + "WHERE created_at >= ? AND created_at < ? "
                + "GROUP BY DATE_FORMAT(created_at, '%Y-%m') "
                + "ORDER BY ym ASC";

        try (Connection conn = Koneksi.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setTimestamp(1, Timestamp.valueOf(startDate.atStartOfDay()));
            ps.setTimestamp(2, Timestamp.valueOf(endExclusive.atStartOfDay()));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String ym = rs.getString("ym");
                    if (bucket.containsKey(ym)) {
                        bucket.put(ym, rs.getInt("total"));
                    }
                }
            }
        }

        List<TitikBookingBulan> result = new ArrayList<>();
        for (Map.Entry<String, Integer> entry : bucket.entrySet()) {
            YearMonth ym = YearMonth.parse(entry.getKey());
            result.add(new TitikBookingBulan(ym.format(LABEL_BULAN_FMT), entry.getValue()));
        }
        return result;
    }

    @Override
    public List<Booking> getDaftarBooking(String keyword, int limit) throws SQLException {
        int safeLimit = Math.max(1, Math.min(limit, 200));
        String trimmed = keyword != null ? keyword.trim() : "";
        boolean hasFilter = !trimmed.isEmpty();

        StringBuilder sql = new StringBuilder(
                "SELECT b.id_booking, b.kode_booking, b.id_pelanggan, b.id_paket, b.id_konsep, "
                        + "b.tanggal_pemotretan, b.jam_mulai, b.jam_selesai, b.jumlah_orang, "
                        + "b.catatan_pelanggan, b.total_harga, b.nominal_dp_wajib, "
                        + "b.status_booking, b.status_pembayaran, b.batas_waktu_bayar, "
                        + "b.alasan_penolakan, b.alasan_pembatalan, b.created_at, b.updated_at, "
                        + "p.nama_lengkap AS nama_pelanggan, p.no_hp AS no_hp_pelanggan, "
                        + "pf.nama_paket, kf.nama_konsep "
                        + "FROM booking b "
                        + "JOIN pelanggan p ON p.id_pelanggan = b.id_pelanggan "
                        + "JOIN paket_foto pf ON pf.id_paket = b.id_paket "
                        + "LEFT JOIN konsep_foto kf ON kf.id_konsep = b.id_konsep "
        );
        if (hasFilter) {
            sql.append("WHERE b.kode_booking LIKE ? OR p.nama_lengkap LIKE ? ");
        }
        sql.append("ORDER BY b.created_at DESC, b.id_booking DESC LIMIT ?");

        List<Booking> list = new ArrayList<>();
        try (Connection conn = Koneksi.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            int idx = 1;
            if (hasFilter) {
                String pattern = "%" + trimmed + "%";
                ps.setString(idx++, pattern);
                ps.setString(idx++, pattern);
            }
            ps.setInt(idx, safeLimit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapBookingRow(rs));
                }
            }
        }
        return list;
    }

    @Override
    public List<AntreanPembayaranItem> getDaftarPembayaran(boolean hanyaMenunggu) throws SQLException {
        StringBuilder sql = new StringBuilder(
                "SELECT pb.id_pembayaran, pb.id_booking, pb.jenis_pembayaran, pb.metode_pembayaran, "
                        + "pb.nominal_dibayar, pb.bukti_path, pb.status_verifikasi, pb.alasan_penolakan, "
                        + "pb.id_admin_verifikator, pb.tanggal_upload, pb.tanggal_verifikasi, "
                        + "b.kode_booking, b.status_booking, b.status_pembayaran, b.total_harga, "
                        + "p.nama_lengkap AS nama_pelanggan, p.no_hp AS no_hp_pelanggan, "
                        + "pf.nama_paket "
                        + "FROM pembayaran pb "
                        + "JOIN booking b ON b.id_booking = pb.id_booking "
                        + "JOIN pelanggan p ON p.id_pelanggan = b.id_pelanggan "
                        + "JOIN paket_foto pf ON pf.id_paket = b.id_paket "
        );
        if (hanyaMenunggu) {
            sql.append("WHERE pb.status_verifikasi = 'MENUNGGU_VERIFIKASI' ");
        }
        sql.append("ORDER BY CASE WHEN pb.status_verifikasi = 'MENUNGGU_VERIFIKASI' THEN 0 ELSE 1 END, "
                + "pb.tanggal_upload DESC, pb.id_pembayaran DESC LIMIT 150");

        List<AntreanPembayaranItem> list = new ArrayList<>();
        try (Connection conn = Koneksi.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString());
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Pembayaran pb = new Pembayaran();
                pb.setIdPembayaran(rs.getInt("id_pembayaran"));
                pb.setIdBooking(rs.getInt("id_booking"));
                pb.setJenisPembayaran(JenisPembayaran.valueOf(rs.getString("jenis_pembayaran")));
                pb.setMetodePembayaran(MetodePembayaran.valueOf(rs.getString("metode_pembayaran")));
                pb.setNominalDibayar(rs.getBigDecimal("nominal_dibayar"));
                pb.setBuktiPath(rs.getString("bukti_path"));
                pb.setStatusVerifikasi(StatusVerifikasi.valueOf(rs.getString("status_verifikasi")));
                pb.setAlasanPenolakan(rs.getString("alasan_penolakan"));
                int adminId = rs.getInt("id_admin_verifikator");
                pb.setIdAdminVerifikator(rs.wasNull() ? null : adminId);
                Timestamp upload = rs.getTimestamp("tanggal_upload");
                Timestamp verif = rs.getTimestamp("tanggal_verifikasi");
                pb.setTanggalUpload(upload != null ? upload.toLocalDateTime() : null);
                pb.setTanggalVerifikasi(verif != null ? verif.toLocalDateTime() : null);

                list.add(new AntreanPembayaranItem(
                        pb,
                        rs.getString("kode_booking"),
                        rs.getString("nama_pelanggan"),
                        rs.getString("no_hp_pelanggan"),
                        rs.getString("nama_paket"),
                        rs.getString("status_booking"),
                        rs.getString("status_pembayaran"),
                        rs.getBigDecimal("total_harga")
                ));
            }
        }
        return list;
    }

    @Override
    public List<AktivitasItem> getAktivitasTerbaru(int limit) throws SQLException {
        int safeLimit = Math.max(1, Math.min(limit, 100));
        String sql = "SELECT al.id_log, COALESCE(a.nama_lengkap, 'Sistem') AS nama_admin, "
                + "al.aksi, al.modul, al.target_kode, al.keterangan, al.created_at "
                + "FROM activity_log al "
                + "LEFT JOIN admin a ON a.id_admin = al.id_admin "
                + "ORDER BY al.created_at DESC, al.id_log DESC LIMIT ?";

        List<AktivitasItem> list = new ArrayList<>();
        try (Connection conn = Koneksi.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, safeLimit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Timestamp ts = rs.getTimestamp("created_at");
                    list.add(new AktivitasItem(
                            rs.getInt("id_log"),
                            rs.getString("nama_admin"),
                            rs.getString("aksi"),
                            rs.getString("modul"),
                            rs.getString("target_kode"),
                            rs.getString("keterangan"),
                            ts != null ? ts.toLocalDateTime() : null
                    ));
                }
            }
        }
        return list;
    }

    @Override
    public void terimaBooking(int idBooking, int idAdmin) throws SQLException {
        if (idBooking <= 0 || idAdmin <= 0) {
            throw new IllegalArgumentException("Data booking atau admin tidak valid.");
        }
        LocalDateTime sekarang = LocalDateTime.now(Koneksi.APP_ZONE);

        try (Connection conn = Koneksi.getConnection()) {
            boolean prev = conn.getAutoCommit();
            conn.setAutoCommit(false);
            try {
                String lockSql = "SELECT kode_booking, status_booking, status_pembayaran "
                        + "FROM booking WHERE id_booking = ? FOR UPDATE";
                String kodeBooking;
                StatusBooking statusBooking;
                StatusPembayaran statusPembayaran;
                try (PreparedStatement ps = conn.prepareStatement(lockSql)) {
                    ps.setInt(1, idBooking);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            throw new IllegalStateException("Booking tidak ditemukan.");
                        }
                        kodeBooking = rs.getString("kode_booking");
                        statusBooking = StatusBooking.valueOf(rs.getString("status_booking"));
                        statusPembayaran = StatusPembayaran.valueOf(rs.getString("status_pembayaran"));
                    }
                }

                if (statusBooking == StatusBooking.DITERIMA) {
                    throw new IllegalStateException("Booking " + kodeBooking + " sudah berstatus Diterima.");
                }
                if (statusBooking != StatusBooking.MENUNGGU_KONFIRMASI) {
                    throw new IllegalStateException("Booking berstatus " + statusBooking.getLabel() + " tidak dapat diterima.");
                }
                if (statusPembayaran != StatusPembayaran.DP_TERVERIFIKASI
                        && statusPembayaran != StatusPembayaran.LUNAS) {
                    throw new IllegalStateException(
                            "Booking belum dapat diterima karena pembayaran DP belum diverifikasi."
                    );
                }

                String updSql = "UPDATE booking SET status_booking = 'DITERIMA', alasan_penolakan = NULL "
                        + "WHERE id_booking = ? "
                        + "AND status_booking = 'MENUNGGU_KONFIRMASI' "
                        + "AND status_pembayaran IN ('DP_TERVERIFIKASI', 'LUNAS')";
                int affected;
                try (PreparedStatement ps = conn.prepareStatement(updSql)) {
                    ps.setInt(1, idBooking);
                    affected = ps.executeUpdate();
                }
                if (affected != 1) {
                    throw new IllegalStateException(
                            "Booking belum dapat diterima karena pembayaran DP belum diverifikasi."
                    );
                }

                insertLogTx(conn, idAdmin, "TERIMA_BOOKING", "BOOKING", kodeBooking,
                        "Admin menerima booking " + kodeBooking + " (status pembayaran: " + statusPembayaran.getLabel() + ").",
                        sekarang);
                insertNotifTx(conn, idBooking, "Booking Diterima",
                        "Booking " + kodeBooking + " telah diterima oleh admin.", "BOOKING", sekarang);

                conn.commit();
            } catch (RuntimeException | SQLException ex) {
                Koneksi.rollbackQuietly(conn);
                throw ex;
            } finally {
                conn.setAutoCommit(prev);
            }
        }
    }

    @Override
    public void tandaiBookingSelesai(int idBooking, int idAdmin) throws SQLException {
        if (idBooking <= 0 || idAdmin <= 0) {
            throw new IllegalArgumentException("Data booking atau admin tidak valid.");
        }
        LocalDateTime sekarang = LocalDateTime.now(Koneksi.APP_ZONE);

        try (Connection conn = Koneksi.getConnection()) {
            boolean prev = conn.getAutoCommit();
            conn.setAutoCommit(false);
            try {
                String lockSql = "SELECT kode_booking, total_harga, status_booking, status_pembayaran "
                        + "FROM booking WHERE id_booking = ? FOR UPDATE";
                String kodeBooking;
                BigDecimal totalHarga;
                StatusBooking statusBooking;
                StatusPembayaran statusPembayaran;
                try (PreparedStatement ps = conn.prepareStatement(lockSql)) {
                    ps.setInt(1, idBooking);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            throw new IllegalStateException("Booking tidak ditemukan.");
                        }
                        kodeBooking = rs.getString("kode_booking");
                        totalHarga = rs.getBigDecimal("total_harga");
                        statusBooking = StatusBooking.valueOf(rs.getString("status_booking"));
                        statusPembayaran = StatusPembayaran.valueOf(rs.getString("status_pembayaran"));
                    }
                }

                if (statusBooking == StatusBooking.SELESAI) {
                    throw new IllegalStateException("Booking " + kodeBooking + " sudah ditandai selesai.");
                }
                if (statusBooking != StatusBooking.DITERIMA) {
                    throw new IllegalStateException(
                            "Booking hanya dapat ditandai selesai apabila berstatus Diterima (saat ini: "
                                    + statusBooking.getLabel() + ")."
                    );
                }
                if (statusPembayaran != StatusPembayaran.LUNAS) {
                    throw new IllegalStateException(
                            "Booking hanya dapat ditandai selesai apabila pembayaran sudah Lunas (saat ini: "
                                    + statusPembayaran.getLabel() + ")."
                    );
                }

                // Verifikasi ulang total pembayaran terverifikasi di database
                String sumSql = "SELECT COALESCE(SUM(nominal_dibayar), 0) AS total_terbayar "
                        + "FROM pembayaran WHERE id_booking = ? AND status_verifikasi = 'DISETUJUI' FOR UPDATE";
                BigDecimal totalTerbayar = BigDecimal.ZERO;
                try (PreparedStatement ps = conn.prepareStatement(sumSql)) {
                    ps.setInt(1, idBooking);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next() && rs.getBigDecimal("total_terbayar") != null) {
                            totalTerbayar = rs.getBigDecimal("total_terbayar");
                        }
                    }
                }
                if (totalHarga != null && totalTerbayar.compareTo(totalHarga) < 0) {
                    throw new IllegalStateException(
                            "Total pembayaran terverifikasi belum memenuhi total harga paket."
                    );
                }

                String updSql = "UPDATE booking SET status_booking = 'SELESAI' "
                        + "WHERE id_booking = ? "
                        + "AND status_booking = 'DITERIMA' "
                        + "AND status_pembayaran = 'LUNAS'";
                int affected;
                try (PreparedStatement ps = conn.prepareStatement(updSql)) {
                    ps.setInt(1, idBooking);
                    affected = ps.executeUpdate();
                }
                if (affected != 1) {
                    throw new IllegalStateException("Status booking berubah sebelum penyelesaian. Silakan muat ulang.");
                }

                insertLogTx(conn, idAdmin, "SELESAIKAN_BOOKING", "BOOKING", kodeBooking,
                        "Admin menandai booking " + kodeBooking + " sebagai SELESAI (pembayaran LUNAS).",
                        sekarang);
                insertNotifTx(conn, idBooking, "Sesi Booking Selesai",
                        "Booking " + kodeBooking + " telah ditandai selesai. Terima kasih telah memilih FotoStudio.",
                        "BOOKING", sekarang);

                conn.commit();
            } catch (RuntimeException | SQLException ex) {
                Koneksi.rollbackQuietly(conn);
                throw ex;
            } finally {
                conn.setAutoCommit(prev);
            }
        }
    }

    @Override
    public void tolakBooking(int idBooking, int idAdmin, String alasan) throws SQLException {
        if (idBooking <= 0 || idAdmin <= 0) {
            throw new IllegalArgumentException("Data booking atau admin tidak valid.");
        }
        String alasanBersih = alasan != null ? alasan.trim() : "";
        if (alasanBersih.isEmpty()) {
            throw new IllegalArgumentException("Alasan penolakan booking wajib diisi.");
        }
        LocalDateTime sekarang = LocalDateTime.now(Koneksi.APP_ZONE);

        try (Connection conn = Koneksi.getConnection()) {
            boolean prev = conn.getAutoCommit();
            conn.setAutoCommit(false);
            try {
                String lockSql = "SELECT kode_booking, status_booking FROM booking WHERE id_booking = ? FOR UPDATE";
                String kodeBooking;
                StatusBooking statusBooking;
                try (PreparedStatement ps = conn.prepareStatement(lockSql)) {
                    ps.setInt(1, idBooking);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            throw new IllegalStateException("Booking tidak ditemukan.");
                        }
                        kodeBooking = rs.getString("kode_booking");
                        statusBooking = StatusBooking.valueOf(rs.getString("status_booking"));
                    }
                }

                if (statusBooking == StatusBooking.DITOLAK
                        || statusBooking == StatusBooking.DIBATALKAN
                        || statusBooking == StatusBooking.KEDALUWARSA
                        || statusBooking == StatusBooking.SELESAI) {
                    throw new IllegalStateException(
                            "Booking berstatus " + statusBooking.getLabel() + " sudah final dan tidak dapat ditolak."
                    );
                }

                // Tolak booking dan lepaskan slot jadwal terkait dalam transaksi yang sama
                String updBooking = "UPDATE booking SET status_booking = 'DITOLAK', alasan_penolakan = ? WHERE id_booking = ?";
                try (PreparedStatement ps = conn.prepareStatement(updBooking)) {
                    ps.setString(1, alasanBersih);
                    ps.setInt(2, idBooking);
                    ps.executeUpdate();
                }

                // Jika ada bukti pembayaran yang masih menggantung, tandai ditolak agar tidak tertinggal di antrean
                String updPembayaran = "UPDATE pembayaran SET status_verifikasi = 'DITOLAK', alasan_penolakan = ?, "
                        + "id_admin_verifikator = ?, tanggal_verifikasi = ? "
                        + "WHERE id_booking = ? AND status_verifikasi = 'MENUNGGU_VERIFIKASI'";
                int rejectedPay;
                try (PreparedStatement ps = conn.prepareStatement(updPembayaran)) {
                    ps.setString(1, "Booking ditolak admin: " + alasanBersih);
                    ps.setInt(2, idAdmin);
                    ps.setTimestamp(3, Timestamp.valueOf(sekarang));
                    ps.setInt(4, idBooking);
                    rejectedPay = ps.executeUpdate();
                }
                if (rejectedPay > 0) {
                    String updPayStatus = "UPDATE booking SET status_pembayaran = 'DITOLAK' WHERE id_booking = ? "
                            + "AND status_pembayaran = 'MENUNGGU_VERIFIKASI'";
                    try (PreparedStatement ps = conn.prepareStatement(updPayStatus)) {
                        ps.setInt(1, idBooking);
                        ps.executeUpdate();
                    }
                }

                jadwalDao.lepasSlotDariBooking(conn, idBooking);

                insertLogTx(conn, idAdmin, "TOLAK_BOOKING", "BOOKING", kodeBooking,
                        "Admin menolak booking " + kodeBooking + ". Alasan: " + alasanBersih, sekarang);
                insertNotifTx(conn, idBooking, "Booking Ditolak",
                        "Booking " + kodeBooking + " ditolak oleh admin. Alasan: " + alasanBersih,
                        "BOOKING", sekarang);

                conn.commit();
            } catch (RuntimeException | SQLException ex) {
                Koneksi.rollbackQuietly(conn);
                throw ex;
            } finally {
                conn.setAutoCommit(prev);
            }
        }
    }

    private void insertLogTx(Connection conn, int idAdmin, String aksi, String modul,
                             String targetKode, String keterangan, LocalDateTime waktu) throws SQLException {
        String sql = "INSERT INTO activity_log (id_admin, aksi, modul, target_kode, keterangan, created_at) "
                + "VALUES (?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idAdmin);
            ps.setString(2, aksi);
            ps.setString(3, modul);
            ps.setString(4, targetKode);
            ps.setString(5, keterangan);
            ps.setTimestamp(6, Timestamp.valueOf(waktu));
            ps.executeUpdate();
        }
    }

    private void insertNotifTx(Connection conn, int idBooking, String judul, String pesan,
                               String kategori, LocalDateTime waktu) throws SQLException {
        String sql = "INSERT INTO notifikasi (tipe_penerima, id_booking, judul, pesan, kategori, is_read, created_at) "
                + "VALUES ('PELANGGAN', ?, ?, ?, ?, 0, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idBooking);
            ps.setString(2, judul);
            ps.setString(3, pesan);
            ps.setString(4, kategori);
            ps.setTimestamp(5, Timestamp.valueOf(waktu));
            ps.executeUpdate();
        }
    }

    private Booking mapBookingRow(ResultSet rs) throws SQLException {
        Booking b = new Booking();
        b.setIdBooking(rs.getInt("id_booking"));
        b.setKodeBooking(rs.getString("kode_booking"));
        b.setIdPelanggan(rs.getInt("id_pelanggan"));
        b.setIdPaket(rs.getInt("id_paket"));
        int idKonsep = rs.getInt("id_konsep");
        b.setIdKonsep(rs.wasNull() ? null : idKonsep);

        Date tgl = rs.getDate("tanggal_pemotretan");
        Time mulai = rs.getTime("jam_mulai");
        Time selesai = rs.getTime("jam_selesai");
        b.setTanggalPemotretan(tgl != null ? tgl.toLocalDate() : null);
        b.setJamMulai(mulai != null ? mulai.toLocalTime() : null);
        b.setJamSelesai(selesai != null ? selesai.toLocalTime() : null);

        b.setJumlahOrang(rs.getInt("jumlah_orang"));
        b.setCatatanPelanggan(rs.getString("catatan_pelanggan"));
        b.setTotalHarga(rs.getBigDecimal("total_harga"));
        b.setNominalDpWajib(rs.getBigDecimal("nominal_dp_wajib"));
        b.setStatusBooking(StatusBooking.valueOf(rs.getString("status_booking")));
        b.setStatusPembayaran(StatusPembayaran.valueOf(rs.getString("status_pembayaran")));

        Timestamp batas = rs.getTimestamp("batas_waktu_bayar");
        Timestamp created = rs.getTimestamp("created_at");
        Timestamp updated = rs.getTimestamp("updated_at");
        b.setBatasWaktuBayar(batas != null ? batas.toLocalDateTime() : null);
        b.setCreatedAt(created != null ? created.toLocalDateTime() : null);
        b.setUpdatedAt(updated != null ? updated.toLocalDateTime() : null);

        b.setAlasanPenolakan(rs.getString("alasan_penolakan"));
        b.setAlasanPembatalan(rs.getString("alasan_pembatalan"));
        b.setNamaPelanggan(rs.getString("nama_pelanggan"));
        b.setNoHpPelanggan(rs.getString("no_hp_pelanggan"));
        b.setNamaPaket(rs.getString("nama_paket"));
        b.setNamaKonsep(rs.getString("nama_konsep"));
        return b;
    }
}

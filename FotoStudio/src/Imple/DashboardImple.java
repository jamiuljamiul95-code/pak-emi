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
import java.math.RoundingMode;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Time;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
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
        int menungguPembatalan = 0;
        int totalPelanggan = 0;
        BigDecimal totalPembayaranMasuk = BigDecimal.ZERO;
        BigDecimal totalRefundSelesai = BigDecimal.ZERO;
        int pembayaranMenunggu = 0;
        int refundDiproses = 0;

        String sqlBooking = "SELECT "
                + "COUNT(*) AS total_booking, "
                + "COALESCE(SUM(CASE WHEN status_booking = 'MENUNGGU_KONFIRMASI' THEN 1 ELSE 0 END), 0) AS menunggu_konfirmasi, "
                + "COALESCE(SUM(CASE WHEN status_booking = 'DITERIMA' THEN 1 ELSE 0 END), 0) AS diterima, "
                + "COALESCE(SUM(CASE WHEN status_booking = 'MENUNGGU_PEMBATALAN' THEN 1 ELSE 0 END), 0) AS menunggu_pembatalan "
                + "FROM booking";
        String sqlPelanggan = "SELECT COUNT(*) AS total_pelanggan FROM pelanggan";
        // Pendapatan bersih dihitung langsung dari tabel pembayaran (DISETUJUI) dikurangi refund (SELESAI)
        // untuk memastikan DP/pelunasan tidak terhitung ganda dan transaksi refund tidak menjadi pendapatan positif.
        String sqlBayarMasuk = "SELECT COALESCE(SUM(nominal_dibayar), 0) AS total_bayar "
                + "FROM pembayaran WHERE status_verifikasi = 'DISETUJUI'";
        String sqlRefund = "SELECT "
                + "COALESCE(SUM(CASE WHEN status_refund = 'SELESAI' THEN nominal_refund ELSE 0 END), 0) AS total_refund_selesai, "
                + "COALESCE(SUM(CASE WHEN status_refund = 'DIPROSES' THEN 1 ELSE 0 END), 0) AS jml_refund_diproses "
                + "FROM refund";
        String sqlMenungguVerif = "SELECT COUNT(*) AS menunggu_verif FROM pembayaran "
                + "WHERE status_verifikasi = 'MENUNGGU_VERIFIKASI'";

        try (Connection conn = Koneksi.getConnection()) {
            try (PreparedStatement ps = conn.prepareStatement(sqlBooking);
                 ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    totalBooking = rs.getInt("total_booking");
                    menungguKonfirmasi = rs.getInt("menunggu_konfirmasi");
                    diterima = rs.getInt("diterima");
                    menungguPembatalan = rs.getInt("menunggu_pembatalan");
                }
            }
            try (PreparedStatement ps = conn.prepareStatement(sqlPelanggan);
                 ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    totalPelanggan = rs.getInt("total_pelanggan");
                }
            }
            try (PreparedStatement ps = conn.prepareStatement(sqlBayarMasuk);
                 ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    BigDecimal val = rs.getBigDecimal("total_bayar");
                    totalPembayaranMasuk = val != null ? val : BigDecimal.ZERO;
                }
            }
            try (PreparedStatement ps = conn.prepareStatement(sqlRefund);
                 ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    BigDecimal val = rs.getBigDecimal("total_refund_selesai");
                    totalRefundSelesai = val != null ? val : BigDecimal.ZERO;
                    refundDiproses = rs.getInt("jml_refund_diproses");
                }
            }
            try (PreparedStatement ps = conn.prepareStatement(sqlMenungguVerif);
                 ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    pembayaranMenunggu = rs.getInt("menunggu_verif");
                }
            }
        }

        BigDecimal pendapatanBersih = totalPembayaranMasuk.subtract(totalRefundSelesai);

        return new StatistikDashboard(
                totalBooking,
                menungguKonfirmasi,
                diterima,
                menungguPembatalan,
                totalPelanggan,
                pendapatanBersih,
                totalPembayaranMasuk,
                totalRefundSelesai,
                pembayaranMenunggu,
                refundDiproses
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

        // Pembayaran yang benar-benar disetujui (DP, pelunasan, penuh)
        String sqlMasuk = "SELECT DATE_FORMAT(COALESCE(tanggal_verifikasi, tanggal_upload), '%Y-%m') AS ym, "
                + "COALESCE(SUM(nominal_dibayar), 0) AS total "
                + "FROM pembayaran "
                + "WHERE status_verifikasi = 'DISETUJUI' "
                + "AND COALESCE(tanggal_verifikasi, tanggal_upload) >= ? "
                + "AND COALESCE(tanggal_verifikasi, tanggal_upload) < ? "
                + "GROUP BY DATE_FORMAT(COALESCE(tanggal_verifikasi, tanggal_upload), '%Y-%m') "
                + "ORDER BY ym ASC";

        // Pengurangan dari refund yang sudah SELESAI (refund DIPROSES belum mengurangi pendapatan aktual)
        String sqlRefund = "SELECT DATE_FORMAT(COALESCE(processed_at, created_at), '%Y-%m') AS ym, "
                + "COALESCE(SUM(nominal_refund), 0) AS total "
                + "FROM refund "
                + "WHERE status_refund = 'SELESAI' "
                + "AND COALESCE(processed_at, created_at) >= ? "
                + "AND COALESCE(processed_at, created_at) < ? "
                + "GROUP BY DATE_FORMAT(COALESCE(processed_at, created_at), '%Y-%m') "
                + "ORDER BY ym ASC";

        try (Connection conn = Koneksi.getConnection()) {
            try (PreparedStatement ps = conn.prepareStatement(sqlMasuk)) {
                ps.setTimestamp(1, Timestamp.valueOf(startDate.atStartOfDay()));
                ps.setTimestamp(2, Timestamp.valueOf(endExclusive.atStartOfDay()));
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        String ym = rs.getString("ym");
                        BigDecimal total = rs.getBigDecimal("total");
                        if (bucket.containsKey(ym) && total != null) {
                            bucket.put(ym, bucket.get(ym).add(total));
                        }
                    }
                }
            }
            try (PreparedStatement ps = conn.prepareStatement(sqlRefund)) {
                ps.setTimestamp(1, Timestamp.valueOf(startDate.atStartOfDay()));
                ps.setTimestamp(2, Timestamp.valueOf(endExclusive.atStartOfDay()));
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        String ym = rs.getString("ym");
                        BigDecimal total = rs.getBigDecimal("total");
                        if (bucket.containsKey(ym) && total != null) {
                            bucket.put(ym, bucket.get(ym).subtract(total));
                        }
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
    public void tandaiBookingSelesai(int idBooking, int idAdmin) throws SQLException {
        if (idBooking <= 0 || idAdmin <= 0) {
            throw new IllegalArgumentException("Data booking atau admin tidak valid.");
        }
        LocalDateTime sekarang = LocalDateTime.now(Koneksi.APP_ZONE);

        try (Connection conn = Koneksi.getConnection()) {
            boolean prev = conn.getAutoCommit();
            conn.setAutoCommit(false);
            try {
                String lockSql = "SELECT kode_booking, id_paket, tanggal_pemotretan, jam_mulai, jam_selesai, "
                        + "total_harga, status_booking, status_pembayaran "
                        + "FROM booking WHERE id_booking = ? FOR UPDATE";
                String kodeBooking;
                int idPaket;
                LocalDate tanggalPemotretan;
                LocalTime jamMulai;
                LocalTime jamSelesai;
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
                        idPaket = rs.getInt("id_paket");
                        Date tgl = rs.getDate("tanggal_pemotretan");
                        Time mulai = rs.getTime("jam_mulai");
                        Time selesai = rs.getTime("jam_selesai");
                        tanggalPemotretan = tgl != null ? tgl.toLocalDate() : null;
                        jamMulai = mulai != null ? mulai.toLocalTime() : null;
                        jamSelesai = selesai != null ? selesai.toLocalTime() : null;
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

                // Ambil durasi paket untuk menghitung waktu selesai sesi dalam zona waktu Asia/Makassar (WITA)
                int durasiMenit = 0;
                try (PreparedStatement ps = conn.prepareStatement(
                        "SELECT durasi_menit FROM paket_foto WHERE id_paket = ?")) {
                    ps.setInt(1, idPaket);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next()) {
                            durasiMenit = rs.getInt("durasi_menit");
                        }
                    }
                }

                if (tanggalPemotretan == null || jamMulai == null) {
                    throw new IllegalStateException("Jadwal sesi pemotretan tidak lengkap.");
                }
                LocalDateTime waktuSelesaiSesi;
                if (durasiMenit > 0) {
                    waktuSelesaiSesi = LocalDateTime.of(tanggalPemotretan, jamMulai).plusMinutes(durasiMenit);
                } else if (jamSelesai != null) {
                    waktuSelesaiSesi = LocalDateTime.of(tanggalPemotretan, jamSelesai);
                } else {
                    throw new IllegalStateException("Durasi sesi paket tidak valid.");
                }

                if (sekarang.isBefore(waktuSelesaiSesi)) {
                    throw new IllegalStateException(
                            "Booking belum dapat diselesaikan karena sesi pemotretan belum berakhir."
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
                        "Admin menandai booking " + kodeBooking + " sebagai SELESAI setelah sesi berakhir (pembayaran LUNAS).",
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
    public HasilPembatalan tolakBooking(int idBooking, int idAdmin, String alasan) throws SQLException {
        return tolakBooking(idBooking, idAdmin, alasan, (BigDecimal) null);
    }

    @Override
    public HasilPembatalan tolakBooking(int idBooking, int idAdmin, String alasan, BigDecimal persentaseRefund)
            throws SQLException {
        return prosesTolakAtauBatalBooking(idBooking, idAdmin, alasan, persentaseRefund, null, false);
    }

    @Override
    public HasilPembatalan batalkanBooking(int idBooking, int idAdmin, String alasan, BigDecimal persentaseRefund)
            throws SQLException {
        return prosesTolakAtauBatalBooking(idBooking, idAdmin, alasan, persentaseRefund, null, true);
    }

    @Override
    public HasilPembatalan tolakBooking(int idBooking, int idAdmin, String alasan, PenyebabPembatalan penyebab)
            throws SQLException {
        if (penyebab == null) {
            throw new IllegalArgumentException("Penyebab pembatalan wajib dipilih.");
        }
        return prosesTolakAtauBatalBooking(idBooking, idAdmin, alasan, null, penyebab, false);
    }

    @Override
    public HasilPembatalan batalkanBooking(int idBooking, int idAdmin, String alasan, PenyebabPembatalan penyebab)
            throws SQLException {
        if (penyebab == null) {
            throw new IllegalArgumentException("Penyebab pembatalan wajib dipilih.");
        }
        return prosesTolakAtauBatalBooking(idBooking, idAdmin, alasan, null, penyebab, true);
    }

    @Override
    public void tolakPengajuanPembatalan(int idBooking, int idAdmin, String catatanAdmin) throws SQLException {
        if (idBooking <= 0 || idAdmin <= 0) {
            throw new IllegalArgumentException("Data booking atau admin tidak valid.");
        }
        String catatanBersih = catatanAdmin != null ? catatanAdmin.trim() : "";
        if (catatanBersih.isEmpty()) {
            throw new IllegalArgumentException("Alasan penolakan pengajuan pembatalan wajib diisi.");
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

                if (statusBooking != StatusBooking.MENUNGGU_PEMBATALAN) {
                    throw new IllegalStateException(
                            "Booking " + kodeBooking + " tidak sedang dalam status Menunggu Pembatalan (saat ini: "
                                    + statusBooking.getLabel() + ")."
                    );
                }

                // Skema belum memiliki kolom status_sebelum_pembatalan, sehingga status aktif dipulihkan
                // secara konsisten dari status_pembayaran terkini.
                StatusBooking statusPulih = (statusPembayaran == StatusPembayaran.DP_TERVERIFIKASI
                        || statusPembayaran == StatusPembayaran.LUNAS)
                        ? StatusBooking.DITERIMA
                        : StatusBooking.MENUNGGU_KONFIRMASI;

                String updSql = "UPDATE booking SET status_booking = ?, alasan_penolakan = ? "
                        + "WHERE id_booking = ? AND status_booking = 'MENUNGGU_PEMBATALAN'";
                int affected;
                try (PreparedStatement ps = conn.prepareStatement(updSql)) {
                    ps.setString(1, statusPulih.name());
                    ps.setString(2, "Pengajuan pembatalan ditolak admin: " + catatanBersih);
                    ps.setInt(3, idBooking);
                    affected = ps.executeUpdate();
                }
                if (affected != 1) {
                    throw new IllegalStateException("Status booking berubah sebelum diproses. Silakan muat ulang.");
                }

                insertLogTx(conn, idAdmin, "TOLAK_PENGAJUAN_BATAL", "BOOKING", kodeBooking,
                        "Admin menolak pengajuan pembatalan booking " + kodeBooking
                                + ". Status dikembalikan ke " + statusPulih.name()
                                + " (slot tetap terkunci). Catatan: " + catatanBersih,
                        sekarang);
                insertNotifTx(conn, idBooking, "Pengajuan Pembatalan Ditolak",
                        "Pengajuan pembatalan booking " + kodeBooking + " tidak disetujui admin. Catatan: "
                                + catatanBersih + " Slot jadwal Anda tetap terkunci.",
                        "PEMBATALAN", sekarang);

                conn.commit();
            } catch (RuntimeException | SQLException ex) {
                Koneksi.rollbackQuietly(conn);
                throw ex;
            } finally {
                conn.setAutoCommit(prev);
            }
        }
    }

    private HasilPembatalan prosesTolakAtauBatalBooking(int idBooking, int idAdmin, String alasan,
                                                        BigDecimal persentaseRefundInput,
                                                        PenyebabPembatalan penyebab, boolean isCancel)
            throws SQLException {
        if (idBooking <= 0 || idAdmin <= 0) {
            throw new IllegalArgumentException("Data booking atau admin tidak valid.");
        }
        String labelAksi = isCancel ? "pembatalan" : "penolakan";
        String alasanBersih = alasan != null ? alasan.trim() : "";
        if (alasanBersih.isEmpty()) {
            throw new IllegalArgumentException("Alasan " + labelAksi + " booking wajib diisi.");
        }
        LocalDateTime sekarang = LocalDateTime.now(Koneksi.APP_ZONE);

        try (Connection conn = Koneksi.getConnection()) {
            boolean prev = conn.getAutoCommit();
            conn.setAutoCommit(false);
            try {
                // 1. Kunci baris booking FOR UPDATE
                String lockSql = "SELECT kode_booking, status_booking, status_pembayaran, alasan_pembatalan "
                        + "FROM booking WHERE id_booking = ? FOR UPDATE";
                String kodeBooking;
                StatusBooking statusBooking;
                StatusPembayaran statusPembayaran;
                String alasanBatalSebelumnya;
                try (PreparedStatement ps = conn.prepareStatement(lockSql)) {
                    ps.setInt(1, idBooking);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            throw new IllegalStateException("Booking tidak ditemukan.");
                        }
                        kodeBooking = rs.getString("kode_booking");
                        statusBooking = StatusBooking.valueOf(rs.getString("status_booking"));
                        statusPembayaran = StatusPembayaran.valueOf(rs.getString("status_pembayaran"));
                        alasanBatalSebelumnya = rs.getString("alasan_pembatalan");
                    }
                }

                if (statusBooking == StatusBooking.DITOLAK
                        || statusBooking == StatusBooking.DIBATALKAN
                        || statusBooking == StatusBooking.KEDALUWARSA
                        || statusBooking == StatusBooking.SELESAI) {
                    throw new IllegalStateException(
                            "Booking berstatus " + statusBooking.getLabel() + " sudah final dan tidak dapat diproses."
                    );
                }

                // 2. Hitung total pembayaran unik yang benar-benar sudah DISETUJUI (terkunci FOR UPDATE)
                BigDecimal totalTerbayar = BigDecimal.ZERO;
                String sumPaySql = "SELECT COALESCE(SUM(nominal_dibayar), 0) AS total_terbayar "
                        + "FROM pembayaran WHERE id_booking = ? AND status_verifikasi = 'DISETUJUI' FOR UPDATE";
                try (PreparedStatement ps = conn.prepareStatement(sumPaySql)) {
                    ps.setInt(1, idBooking);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next() && rs.getBigDecimal("total_terbayar") != null) {
                            totalTerbayar = rs.getBigDecimal("total_terbayar");
                        }
                    }
                }

                // 3. Jika ada bukti pembayaran yang masih menunggu verifikasi, tolak agar tidak tertinggal di antrean
                String updPendingPay = "UPDATE pembayaran SET status_verifikasi = 'DITOLAK', alasan_penolakan = ?, "
                        + "id_admin_verifikator = ?, tanggal_verifikasi = ? "
                        + "WHERE id_booking = ? AND status_verifikasi = 'MENUNGGU_VERIFIKASI'";
                int rejectedPay;
                try (PreparedStatement ps = conn.prepareStatement(updPendingPay)) {
                    ps.setString(1, "Booking " + (isCancel ? "dibatalkan" : "ditolak") + " admin: " + alasanBersih);
                    ps.setInt(2, idAdmin);
                    ps.setTimestamp(3, Timestamp.valueOf(sekarang));
                    ps.setInt(4, idBooking);
                    rejectedPay = ps.executeUpdate();
                }

                // Pertahankan alasan pengajuan pelanggan bila admin menyetujui MENUNGGU_PEMBATALAN
                String alasanSimpan = alasanBersih;
                if (isCancel && statusBooking == StatusBooking.MENUNGGU_PEMBATALAN
                        && alasanBatalSebelumnya != null && !alasanBatalSebelumnya.isBlank()
                        && !alasanBersih.contains(alasanBatalSebelumnya.trim())) {
                    alasanSimpan = alasanBersih + " (Pengajuan pelanggan: " + alasanBatalSebelumnya.trim() + ")";
                }

                boolean butuhRefund = totalTerbayar.compareTo(BigDecimal.ZERO) > 0;
                Integer idRefundBaru = null;
                BigDecimal persentaseDipakai = BigDecimal.ZERO;
                BigDecimal nominalRefund = BigDecimal.ZERO;
                String statusRefundHasil = null;
                String infoPenyebab = penyebab != null ? penyebab.getLabel() : "Penyesuaian admin";

                if (butuhRefund) {
                    // Cegah duplikasi refund untuk booking yang sama agar pembayaran tidak pernah dihitung ganda
                    try (PreparedStatement ps = conn.prepareStatement(
                            "SELECT COUNT(*) AS jml FROM refund "
                                    + "WHERE id_booking = ? AND status_refund IN ('MENUNGGU', 'DIPROSES', 'SELESAI') FOR UPDATE")) {
                        ps.setInt(1, idBooking);
                        try (ResultSet rs = ps.executeQuery()) {
                            if (rs.next() && rs.getInt("jml") > 0) {
                                throw new IllegalStateException(
                                        "Booking " + kodeBooking + " sudah memiliki catatan refund."
                                );
                            }
                        }
                    }

                    if (penyebab == PenyebabPembatalan.PIHAK_STUDIO) {
                        persentaseDipakai = BigDecimal.valueOf(100).setScale(2, RoundingMode.HALF_UP);
                    } else if (penyebab == PenyebabPembatalan.PERMINTAAN_PELANGGAN) {
                        persentaseDipakai = RefundImple.loadPersentaseRefundDefault(conn);
                    } else if (persentaseRefundInput != null) {
                        persentaseDipakai = persentaseRefundInput.setScale(2, RoundingMode.HALF_UP);
                    } else {
                        persentaseDipakai = RefundImple.loadPersentaseRefundDefault(conn);
                    }

                    if (persentaseDipakai.compareTo(BigDecimal.ZERO) < 0
                            || persentaseDipakai.compareTo(BigDecimal.valueOf(100)) > 0) {
                        throw new IllegalArgumentException("Persentase refund harus antara 0% sampai 100%.");
                    }

                    nominalRefund = totalTerbayar.multiply(persentaseDipakai)
                            .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
                    if (nominalRefund.compareTo(totalTerbayar) > 0) {
                        nominalRefund = totalTerbayar;
                    }

                    // Buat catatan refund pada tabel refund dengan status awal DIPROSES
                    String insRefund = "INSERT INTO refund ("
                            + "id_booking, id_transaksi, total_terbayar, persentase_refund, nominal_refund, "
                            + "status_refund, alasan, catatan_admin, id_admin, created_at"
                            + ") VALUES (?, NULL, ?, ?, ?, 'DIPROSES', ?, ?, ?, ?)";
                    try (PreparedStatement ps = conn.prepareStatement(insRefund, Statement.RETURN_GENERATED_KEYS)) {
                        ps.setInt(1, idBooking);
                        ps.setBigDecimal(2, totalTerbayar);
                        ps.setBigDecimal(3, persentaseDipakai);
                        ps.setBigDecimal(4, nominalRefund);
                        ps.setString(5, alasanSimpan);
                        ps.setString(6, "Penyebab: " + infoPenyebab
                                + ". Dibuat otomatis saat " + labelAksi + " booking oleh admin.");
                        ps.setInt(7, idAdmin);
                        ps.setTimestamp(8, Timestamp.valueOf(sekarang));
                        ps.executeUpdate();
                        try (ResultSet keys = ps.getGeneratedKeys()) {
                            if (!keys.next()) {
                                throw new SQLException("Gagal membuat catatan refund.");
                            }
                            idRefundBaru = keys.getInt(1);
                        }
                    }
                    statusRefundHasil = "DIPROSES";
                }

                // 4. Perbarui status booking (dan status_pembayaran bila refund / bukti pending ditolak)
                String targetStatusBooking = isCancel ? StatusBooking.DIBATALKAN.name() : StatusBooking.DITOLAK.name();
                String kolomAlasan = isCancel ? "alasan_pembatalan" : "alasan_penolakan";
                String updBookingSql;
                if (butuhRefund) {
                    updBookingSql = "UPDATE booking SET status_booking = ?, status_pembayaran = 'REFUND_DIPROSES', "
                            + kolomAlasan + " = ? "
                            + "WHERE id_booking = ? AND status_booking IN ('MENUNGGU_KONFIRMASI', 'DITERIMA', 'MENUNGGU_PEMBATALAN')";
                } else if (rejectedPay > 0 && statusPembayaran == StatusPembayaran.MENUNGGU_VERIFIKASI) {
                    updBookingSql = "UPDATE booking SET status_booking = ?, status_pembayaran = 'DITOLAK', "
                            + kolomAlasan + " = ? "
                            + "WHERE id_booking = ? AND status_booking IN ('MENUNGGU_KONFIRMASI', 'DITERIMA', 'MENUNGGU_PEMBATALAN')";
                } else {
                    updBookingSql = "UPDATE booking SET status_booking = ?, "
                            + kolomAlasan + " = ? "
                            + "WHERE id_booking = ? AND status_booking IN ('MENUNGGU_KONFIRMASI', 'DITERIMA', 'MENUNGGU_PEMBATALAN')";
                }
                int affectedBooking;
                try (PreparedStatement ps = conn.prepareStatement(updBookingSql)) {
                    ps.setString(1, targetStatusBooking);
                    ps.setString(2, alasanSimpan);
                    ps.setInt(3, idBooking);
                    affectedBooking = ps.executeUpdate();
                }
                if (affectedBooking != 1) {
                    throw new IllegalStateException("Status booking berubah sebelum proses selesai. Silakan muat ulang.");
                }

                // 5. Lepaskan slot jadwal dalam transaksi yang sama
                jadwalDao.lepasSlotDariBooking(conn, idBooking);

                // 6. Catat activity_log & notifikasi pelanggan (riwayat booking & pembayaran tetap utuh)
                String aksiLog = isCancel
                        ? (butuhRefund ? "BATALKAN_BOOKING_REFUND" : "BATALKAN_BOOKING")
                        : (butuhRefund ? "TOLAK_BOOKING_REFUND" : "TOLAK_BOOKING");
                String ketLog = "Admin " + (isCancel ? "membatalkan" : "menolak") + " booking " + kodeBooking
                        + " (" + infoPenyebab + "). Alasan: " + alasanSimpan
                        + (butuhRefund
                        ? ". Refund #" + idRefundBaru + " dibuat (DIPROSES) sebesar Rp "
                        + nominalRefund.toPlainString() + " (" + persentaseDipakai.toPlainString() + "% dari Rp "
                        + totalTerbayar.toPlainString() + ")."
                        : ". Tidak ada pembayaran terverifikasi (tanpa refund).");
                insertLogTx(conn, idAdmin, aksiLog, "BOOKING", kodeBooking, ketLog, sekarang);

                String judulNotif = isCancel ? "Booking Dibatalkan" : "Booking Ditolak";
                String pesanNotif = "Booking " + kodeBooking + " " + (isCancel ? "dibatalkan" : "ditolak")
                        + " oleh admin (" + infoPenyebab + "). Alasan: " + alasanSimpan
                        + (butuhRefund
                        ? " Pengembalian dana sebesar Rp " + nominalRefund.toPlainString() + " sedang diproses."
                        : "");
                insertNotifTx(conn, idBooking, judulNotif, pesanNotif, isCancel ? "PEMBATALAN" : "BOOKING", sekarang);

                conn.commit();
                return new HasilPembatalan(butuhRefund, idRefundBaru, totalTerbayar,
                        persentaseDipakai, nominalRefund, statusRefundHasil);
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

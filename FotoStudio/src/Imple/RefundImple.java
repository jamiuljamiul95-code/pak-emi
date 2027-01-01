package Imple;

import Entity.Refund;
import Entity.Refund.StatusRefund;
import Interface.RefundInterface;
import Koneksi.Koneksi;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Implementasi JDBC untuk pengelolaan dan penyelesaian data pada tabel {@code refund}.
 */
public class RefundImple implements RefundInterface {

    public static final BigDecimal DEFAULT_PERSENTASE_REFUND = new BigDecimal("50.00");
    public static final String DEFAULT_METODE_REFUND = "TRANSFER_BANK";

    private static final String BASE_SELECT =
            "SELECT r.id_refund, r.id_booking, r.id_transaksi, r.total_terbayar, "
                    + "r.persentase_refund, r.nominal_refund, r.status_refund, "
                    + "r.alasan, r.catatan_admin, r.id_admin, r.created_at, r.processed_at, "
                    + "b.kode_booking, b.status_booking, b.status_pembayaran, "
                    + "p.nama_lengkap AS nama_pelanggan, p.no_hp AS no_hp_pelanggan, "
                    + "pf.nama_paket, "
                    + "a.nama_lengkap AS nama_admin, "
                    + "t.kode_transaksi "
                    + "FROM refund r "
                    + "JOIN booking b ON b.id_booking = r.id_booking "
                    + "JOIN pelanggan p ON p.id_pelanggan = b.id_pelanggan "
                    + "JOIN paket_foto pf ON pf.id_paket = b.id_paket "
                    + "LEFT JOIN admin a ON a.id_admin = r.id_admin "
                    + "LEFT JOIN transaksi t ON t.id_transaksi = r.id_transaksi ";

    @Override
    public List<RefundItem> getDaftarRefund(String keyword, StatusRefund statusFilter) throws SQLException {
        String trimmed = keyword != null ? keyword.trim() : "";
        boolean hasKeyword = !trimmed.isEmpty();
        boolean hasStatus = statusFilter != null;

        StringBuilder sql = new StringBuilder(BASE_SELECT);
        List<String> where = new ArrayList<>();
        if (hasKeyword) {
            where.add("(b.kode_booking LIKE ? OR p.nama_lengkap LIKE ?)");
        }
        if (hasStatus) {
            where.add("r.status_refund = ?");
        }
        if (!where.isEmpty()) {
            sql.append("WHERE ").append(String.join(" AND ", where)).append(" ");
        }
        sql.append("ORDER BY CASE r.status_refund "
                + "WHEN 'DIPROSES' THEN 0 "
                + "WHEN 'MENUNGGU' THEN 1 "
                + "WHEN 'SELESAI' THEN 2 "
                + "ELSE 3 END, "
                + "r.created_at DESC, r.id_refund DESC LIMIT 200");

        List<RefundItem> list = new ArrayList<>();
        try (Connection conn = Koneksi.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            int idx = 1;
            if (hasKeyword) {
                String pattern = "%" + trimmed + "%";
                ps.setString(idx++, pattern);
                ps.setString(idx++, pattern);
            }
            if (hasStatus) {
                ps.setString(idx, statusFilter.name());
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRefundItem(rs));
                }
            }
        }
        return list;
    }

    @Override
    public Optional<RefundItem> findById(int idRefund) throws SQLException {
        if (idRefund <= 0) {
            return Optional.empty();
        }
        String sql = BASE_SELECT + "WHERE r.id_refund = ?";
        try (Connection conn = Koneksi.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idRefund);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRefundItem(rs));
                }
            }
        }
        return Optional.empty();
    }

    @Override
    public List<RefundItem> findByBooking(int idBooking) throws SQLException {
        List<RefundItem> list = new ArrayList<>();
        if (idBooking <= 0) {
            return list;
        }
        String sql = BASE_SELECT + "WHERE r.id_booking = ? ORDER BY r.created_at DESC, r.id_refund DESC";
        try (Connection conn = Koneksi.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idBooking);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRefundItem(rs));
                }
            }
        }
        return list;
    }

    @Override
    public BigDecimal getPersentaseRefundDefault() throws SQLException {
        try (Connection conn = Koneksi.getConnection()) {
            return loadPersentaseRefundDefault(conn);
        }
    }

    @Override
    public BigDecimal getTotalRefundSelesai() throws SQLException {
        String sql = "SELECT COALESCE(SUM(nominal_refund), 0) AS total_refund_selesai "
                + "FROM refund WHERE status_refund = 'SELESAI'";
        try (Connection conn = Koneksi.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                BigDecimal val = rs.getBigDecimal("total_refund_selesai");
                return val != null ? val : BigDecimal.ZERO;
            }
        }
        return BigDecimal.ZERO;
    }

    @Override
    public RefundItem selesaikanRefund(int idRefund, int idAdmin, String metodePengembalian, String catatanAdmin)
            throws SQLException {
        if (idRefund <= 0 || idAdmin <= 0) {
            throw new IllegalArgumentException("Data refund atau admin tidak valid.");
        }
        String metode = (metodePengembalian != null && !metodePengembalian.trim().isEmpty())
                ? metodePengembalian.trim().toUpperCase()
                : DEFAULT_METODE_REFUND;
        if (metode.length() > 40) {
            metode = metode.substring(0, 40);
        }
        String catatan = catatanAdmin != null ? catatanAdmin.trim() : "";
        if (catatan.isEmpty()) {
            catatan = "Pengembalian dana telah diselesaikan oleh admin.";
        }
        LocalDateTime sekarangWita = LocalDateTime.now(Koneksi.APP_ZONE);

        try (Connection conn = Koneksi.getConnection()) {
            boolean prev = conn.getAutoCommit();
            conn.setAutoCommit(false);
            try {
                // 1. Cari id_booking terlebih dahulu agar urutan lock selalu booking -> refund (cegah deadlock)
                int idBooking;
                try (PreparedStatement ps = conn.prepareStatement(
                        "SELECT id_booking FROM refund WHERE id_refund = ?")) {
                    ps.setInt(1, idRefund);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            throw new IllegalStateException("Data refund tidak ditemukan.");
                        }
                        idBooking = rs.getInt("id_booking");
                    }
                }

                // 2. Kunci baris booking FOR UPDATE
                String kodeBooking;
                try (PreparedStatement ps = conn.prepareStatement(
                        "SELECT kode_booking FROM booking WHERE id_booking = ? FOR UPDATE")) {
                    ps.setInt(1, idBooking);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            throw new IllegalStateException("Booking terkait refund tidak ditemukan.");
                        }
                        kodeBooking = rs.getString("kode_booking");
                    }
                }

                // 3. Kunci baris refund FOR UPDATE dan validasi status
                StatusRefund statusSekarang;
                Integer existingTxId;
                BigDecimal nominalRefund;
                try (PreparedStatement ps = conn.prepareStatement(
                        "SELECT status_refund, id_transaksi, nominal_refund "
                                + "FROM refund WHERE id_refund = ? FOR UPDATE")) {
                    ps.setInt(1, idRefund);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            throw new IllegalStateException("Data refund tidak ditemukan.");
                        }
                        statusSekarang = StatusRefund.valueOf(rs.getString("status_refund"));
                        int txId = rs.getInt("id_transaksi");
                        existingTxId = rs.wasNull() ? null : txId;
                        nominalRefund = rs.getBigDecimal("nominal_refund");
                    }
                }

                if (statusSekarang == StatusRefund.SELESAI) {
                    throw new IllegalStateException(
                            "Refund ini sudah ditandai selesai dan tidak dapat diproses ulang."
                    );
                }
                if (statusSekarang != StatusRefund.DIPROSES) {
                    throw new IllegalStateException(
                            "Refund hanya dapat diselesaikan apabila berstatus DIPROSES (saat ini: "
                                    + statusSekarang.name() + ")."
                    );
                }
                if (existingTxId != null) {
                    throw new IllegalStateException(
                            "Refund ini sudah memiliki transaksi pengembalian dana dan tidak dapat diproses ulang."
                    );
                }
                if (nominalRefund == null || nominalRefund.compareTo(BigDecimal.ZERO) < 0) {
                    throw new IllegalStateException("Nominal refund tidak valid.");
                }

                // 4. Catat transaksi pengembalian dana (jenis_transaksi = 'REFUND', status = 'BERHASIL')
                String kodeTransaksi = generateKodeTransaksi(conn, sekarangWita.getYear());
                String insTx = "INSERT INTO transaksi ("
                        + "kode_transaksi, id_booking, id_pembayaran, jenis_transaksi, "
                        + "metode, nominal, status, keterangan, tanggal_transaksi"
                        + ") VALUES (?, ?, NULL, 'REFUND', ?, ?, 'BERHASIL', ?, ?)";
                String ketTx = "Pengembalian dana (refund #" + idRefund + ") untuk booking " + kodeBooking;
                int idTransaksiBaru;
                try (PreparedStatement ps = conn.prepareStatement(insTx, Statement.RETURN_GENERATED_KEYS)) {
                    ps.setString(1, kodeTransaksi);
                    ps.setInt(2, idBooking);
                    ps.setString(3, metode);
                    ps.setBigDecimal(4, nominalRefund);
                    ps.setString(5, ketTx);
                    ps.setTimestamp(6, Timestamp.valueOf(sekarangWita));
                    ps.executeUpdate();
                    try (ResultSet keys = ps.getGeneratedKeys()) {
                        if (!keys.next()) {
                            throw new SQLException("Gagal mendapatkan ID transaksi refund.");
                        }
                        idTransaksiBaru = keys.getInt(1);
                    }
                }

                // 5. Perbarui status refund menjadi SELESAI dengan guard WHERE untuk cegah klik/proses ganda
                String updRefund = "UPDATE refund SET status_refund = 'SELESAI', id_transaksi = ?, "
                        + "id_admin = ?, processed_at = ?, catatan_admin = ? "
                        + "WHERE id_refund = ? AND status_refund = 'DIPROSES' AND id_transaksi IS NULL";
                int affectedRefund;
                try (PreparedStatement ps = conn.prepareStatement(updRefund)) {
                    ps.setInt(1, idTransaksiBaru);
                    ps.setInt(2, idAdmin);
                    ps.setTimestamp(3, Timestamp.valueOf(sekarangWita));
                    ps.setString(4, catatan);
                    ps.setInt(5, idRefund);
                    affectedRefund = ps.executeUpdate();
                }
                if (affectedRefund != 1) {
                    throw new IllegalStateException(
                            "Refund sudah diproses oleh sesi lain dan tidak dapat dijalankan ulang."
                    );
                }

                // 6. Bila tidak ada refund lain yang masih terbuka, ubah status_pembayaran booking -> REFUND_SELESAI
                int openRefunds = 0;
                try (PreparedStatement ps = conn.prepareStatement(
                        "SELECT COUNT(*) AS jml FROM refund "
                                + "WHERE id_booking = ? AND status_refund IN ('MENUNGGU', 'DIPROSES')")) {
                    ps.setInt(1, idBooking);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next()) {
                            openRefunds = rs.getInt("jml");
                        }
                    }
                }
                if (openRefunds == 0) {
                    try (PreparedStatement ps = conn.prepareStatement(
                            "UPDATE booking SET status_pembayaran = 'REFUND_SELESAI' "
                                    + "WHERE id_booking = ? AND status_pembayaran = 'REFUND_DIPROSES'")) {
                        ps.setInt(1, idBooking);
                        ps.executeUpdate();
                    }
                }

                // 7. Catat log aktivitas & notifikasi pelanggan
                try (PreparedStatement ps = conn.prepareStatement(
                        "INSERT INTO activity_log (id_admin, aksi, modul, target_kode, keterangan, created_at) "
                                + "VALUES (?, 'SELESAIKAN_REFUND', 'REFUND', ?, ?, ?)")) {
                    ps.setInt(1, idAdmin);
                    ps.setString(2, kodeBooking);
                    ps.setString(3, "Admin menyelesaikan refund #" + idRefund
                            + " (transaksi " + kodeTransaksi + ") sebesar Rp "
                            + nominalRefund.toPlainString() + " via " + metode + ". Catatan: " + catatan);
                    ps.setTimestamp(4, Timestamp.valueOf(sekarangWita));
                    ps.executeUpdate();
                }

                try (PreparedStatement ps = conn.prepareStatement(
                        "INSERT INTO notifikasi (tipe_penerima, id_booking, judul, pesan, kategori, is_read, created_at) "
                                + "VALUES ('PELANGGAN', ?, 'Refund Selesai Diproses', ?, 'PEMBATALAN', 0, ?)")) {
                    ps.setInt(1, idBooking);
                    ps.setString(2, "Pengembalian dana untuk booking " + kodeBooking
                            + " sebesar Rp " + nominalRefund.toPlainString()
                            + " telah selesai diproses (" + kodeTransaksi + ").");
                    ps.setTimestamp(3, Timestamp.valueOf(sekarangWita));
                    ps.executeUpdate();
                }

                // 8. Ambil data lengkap terbaru sebelum commit agar tampilan langsung konsisten
                RefundItem updated;
                try (PreparedStatement ps = conn.prepareStatement(BASE_SELECT + "WHERE r.id_refund = ?")) {
                    ps.setInt(1, idRefund);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            throw new IllegalStateException("Gagal memuat ulang data refund.");
                        }
                        updated = mapRefundItem(rs);
                    }
                }

                conn.commit();
                return updated;
            } catch (RuntimeException | SQLException ex) {
                Koneksi.rollbackQuietly(conn);
                throw ex;
            } finally {
                conn.setAutoCommit(prev);
            }
        }
    }

    static BigDecimal loadPersentaseRefundDefault(Connection conn) throws SQLException {
        String sql = "SELECT nilai FROM pengaturan WHERE kunci = 'persentase_refund'";
        try (PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                String raw = rs.getString("nilai");
                if (raw != null && !raw.trim().isEmpty()) {
                    try {
                        BigDecimal val = new BigDecimal(raw.trim()).setScale(2, RoundingMode.HALF_UP);
                        if (val.compareTo(BigDecimal.ZERO) >= 0 && val.compareTo(BigDecimal.valueOf(100)) <= 0) {
                            return val;
                        }
                    } catch (NumberFormatException ignored) {
                        // Fallback ke nilai default
                    }
                }
            }
        }
        return DEFAULT_PERSENTASE_REFUND;
    }

    private String generateKodeTransaksi(Connection conn, int year) throws SQLException {
        String prefix = "TRX-" + year + "-";
        String sql = "SELECT kode_transaksi FROM transaksi WHERE kode_transaksi LIKE ? "
                + "ORDER BY kode_transaksi DESC LIMIT 1 FOR UPDATE";
        int nextSeq = 1;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, prefix + "%");
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    String last = rs.getString("kode_transaksi");
                    if (last != null && last.length() > prefix.length()) {
                        try {
                            nextSeq = Integer.parseInt(last.substring(prefix.length())) + 1;
                        } catch (NumberFormatException ignored) {
                            nextSeq = 1;
                        }
                    }
                }
            }
        }
        return String.format("%s%04d", prefix, nextSeq);
    }

    private RefundItem mapRefundItem(ResultSet rs) throws SQLException {
        Refund r = new Refund();
        r.setIdRefund(rs.getInt("id_refund"));
        r.setIdBooking(rs.getInt("id_booking"));
        int idTx = rs.getInt("id_transaksi");
        r.setIdTransaksi(rs.wasNull() ? null : idTx);
        r.setTotalTerbayar(rs.getBigDecimal("total_terbayar"));
        r.setPersentaseRefund(rs.getBigDecimal("persentase_refund"));
        r.setNominalRefund(rs.getBigDecimal("nominal_refund"));
        r.setStatusRefund(StatusRefund.valueOf(rs.getString("status_refund")));
        r.setAlasan(rs.getString("alasan"));
        r.setCatatanAdmin(rs.getString("catatan_admin"));
        int idAdmin = rs.getInt("id_admin");
        r.setIdAdmin(rs.wasNull() ? null : idAdmin);
        Timestamp created = rs.getTimestamp("created_at");
        Timestamp processed = rs.getTimestamp("processed_at");
        r.setCreatedAt(created != null ? created.toLocalDateTime() : null);
        r.setProcessedAt(processed != null ? processed.toLocalDateTime() : null);

        return new RefundItem(
                r,
                rs.getString("kode_booking"),
                rs.getString("nama_pelanggan"),
                rs.getString("no_hp_pelanggan"),
                rs.getString("nama_paket"),
                rs.getString("status_booking"),
                rs.getString("status_pembayaran"),
                rs.getString("nama_admin"),
                rs.getString("kode_transaksi")
        );
    }
}

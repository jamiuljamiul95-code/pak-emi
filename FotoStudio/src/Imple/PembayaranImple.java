package Imple;

import Entity.Booking.StatusBooking;
import Entity.Booking.StatusPembayaran;
import Entity.Pembayaran;
import Entity.Pembayaran.JenisPembayaran;
import Entity.Pembayaran.MetodePembayaran;
import Entity.Pembayaran.StatusVerifikasi;
import Entity.Transaksi;
import Entity.Transaksi.JenisTransaksi;
import Entity.Transaksi.StatusTransaksi;
import Interface.PembayaranInterface;
import Koneksi.Koneksi;
import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Implementasi JDBC untuk tabel {@code pembayaran} dan penyimpanan bukti lokal.
 * Database hanya menyimpan path relatif file ({@code uploads/pembayaran/<nama_unik>.<ext>}).
 */
public class PembayaranImple implements PembayaranInterface {

    public static final long MAX_FILE_SIZE_BYTES = 5L * 1024L * 1024L; // 5 MB
    public static final Set<String> ALLOWED_EXTENSIONS = Set.of("jpg", "jpeg", "png", "pdf");
    /**
     * Penanda kolom {@code bukti_path} (NOT NULL pada skema saat ini) untuk pelunasan
     * yang dicatat langsung oleh admin tanpa file unggahan baru.
     */
    public static final String BUKTI_DICATAT_ADMIN = "DICATAT_ADMIN";
    private static final int DEFAULT_BATAS_BAYAR_JAM = 24;
    private static final DateTimeFormatter FMT_WITA = DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm 'WITA'");

    private static final String SELECT_BASE =
            "SELECT id_pembayaran, id_booking, jenis_pembayaran, metode_pembayaran, nominal_dibayar, "
            + "bukti_path, status_verifikasi, alasan_penolakan, id_admin_verifikator, "
            + "tanggal_upload, tanggal_verifikasi FROM pembayaran";

    @Override
    public Pembayaran kirimPembayaranDp(int idBooking, MetodePembayaran metode, Path fileBukti) throws SQLException {
        if (idBooking <= 0) {
            throw new IllegalArgumentException("ID booking tidak valid.");
        }
        if (metode == null) {
            throw new IllegalArgumentException("Metode pembayaran wajib dipilih.");
        }

        // Validasi ekstensi, ukuran, keberadaan, dan magic bytes file bukti
        String extension = validateBuktiFile(fileBukti);

        Path savedAbsolutePath = null;
        try (Connection conn = Koneksi.getConnection()) {
            boolean previousAutoCommit = conn.getAutoCommit();
            conn.setAutoCommit(false);
            try {
                BookingSnapshot snapshot = lockBookingForPayment(conn, idBooking);
                LocalDateTime sekarangWita = LocalDateTime.now(Koneksi.APP_ZONE);

                if (snapshot.statusBooking == StatusBooking.DIBATALKAN
                        || snapshot.statusBooking == StatusBooking.DITOLAK
                        || snapshot.statusBooking == StatusBooking.KEDALUWARSA
                        || snapshot.statusBooking == StatusBooking.SELESAI) {
                    throw new IllegalStateException(
                            "Pembayaran tidak dapat dikirim untuk booking berstatus "
                            + snapshot.statusBooking.getLabel() + "."
                    );
                }

                if (snapshot.statusPembayaran == StatusPembayaran.MENUNGGU_VERIFIKASI) {
                    throw new IllegalStateException("Bukti pembayaran sebelumnya masih menunggu verifikasi admin.");
                }
                if (snapshot.statusPembayaran == StatusPembayaran.DP_TERVERIFIKASI
                        || snapshot.statusPembayaran == StatusPembayaran.LUNAS) {
                    throw new IllegalStateException("Pembayaran DP untuk booking ini sudah diverifikasi.");
                }

                if (snapshot.batasWaktuBayar != null && !sekarangWita.isBefore(snapshot.batasWaktuBayar)) {
                    throw new IllegalStateException("Batas waktu pembayaran telah berakhir. Silakan buat booking baru.");
                }

                if (snapshot.nominalDpWajib == null || snapshot.nominalDpWajib.compareTo(BigDecimal.ZERO) <= 0) {
                    throw new SQLException("Nominal DP wajib pada booking tidak valid.");
                }

                // Simpan file bukti ke uploads/pembayaran/ dengan nama unik
                Path pembayaranDir = resolvePembayaranDir();
                String safeKode = snapshot.kodeBooking.replaceAll("[^A-Za-z0-9\\-]", "");
                String uniqueName = "dp-" + safeKode + "-" + UUID.randomUUID() + "." + extension;
                Path target = pembayaranDir.resolve(uniqueName).normalize();
                if (!target.startsWith(pembayaranDir)) {
                    throw new SecurityException("Lokasi penyimpanan file bukti tidak valid.");
                }

                try {
                    Files.createDirectories(pembayaranDir);
                    Files.copy(fileBukti, target, StandardCopyOption.REPLACE_EXISTING);
                    savedAbsolutePath = target;
                } catch (IOException ex) {
                    throw new SQLException("Gagal menyimpan file bukti pembayaran ke penyimpanan lokal.", ex);
                }

                String relativePath = "uploads/pembayaran/" + uniqueName;

                Pembayaran pembayaran = new Pembayaran();
                pembayaran.setIdBooking(idBooking);
                pembayaran.setJenisPembayaran(JenisPembayaran.DP);
                pembayaran.setMetodePembayaran(metode);
                pembayaran.setNominalDibayar(snapshot.nominalDpWajib);
                pembayaran.setBuktiPath(relativePath);
                pembayaran.setStatusVerifikasi(StatusVerifikasi.MENUNGGU_VERIFIKASI);
                pembayaran.setTanggalUpload(sekarangWita);

                String insertSql = "INSERT INTO pembayaran ("
                        + "id_booking, jenis_pembayaran, metode_pembayaran, nominal_dibayar, "
                        + "bukti_path, status_verifikasi, tanggal_upload"
                        + ") VALUES (?, ?, ?, ?, ?, ?, ?)";
                try (PreparedStatement ps = conn.prepareStatement(insertSql, Statement.RETURN_GENERATED_KEYS)) {
                    ps.setInt(1, pembayaran.getIdBooking());
                    ps.setString(2, pembayaran.getJenisPembayaran().name());
                    ps.setString(3, pembayaran.getMetodePembayaran().name());
                    ps.setBigDecimal(4, pembayaran.getNominalDibayar());
                    ps.setString(5, pembayaran.getBuktiPath());
                    ps.setString(6, pembayaran.getStatusVerifikasi().name());
                    ps.setTimestamp(7, Timestamp.valueOf(sekarangWita));
                    ps.executeUpdate();
                    try (ResultSet keys = ps.getGeneratedKeys()) {
                        if (keys.next()) {
                            pembayaran.setIdPembayaran(keys.getInt(1));
                        }
                    }
                }

                // Penting: hanya ubah status_pembayaran menjadi MENUNGGU_VERIFIKASI.
                // Status booking TETAP menunggu keputusan admin dan TIDAK otomatis menjadi DITERIMA/LUNAS.
                // Jika sebelumnya ditolak lalu pelanggan upload ulang, bersihkan alasan penolakan lama pada booking.
                String updateBookingSql = "UPDATE booking SET status_pembayaran = ?, alasan_penolakan = NULL WHERE id_booking = ?";
                try (PreparedStatement ps = conn.prepareStatement(updateBookingSql)) {
                    ps.setString(1, StatusPembayaran.MENUNGGU_VERIFIKASI.name());
                    ps.setInt(2, idBooking);
                    ps.executeUpdate();
                }

                // Catat notifikasi untuk admin agar segera memeriksa bukti
                String notifSql = "INSERT INTO notifikasi (tipe_penerima, id_booking, judul, pesan, kategori, is_read, created_at) "
                        + "VALUES ('ADMIN', ?, ?, ?, 'PEMBAYARAN', 0, ?)";
                try (PreparedStatement ps = conn.prepareStatement(notifSql)) {
                    ps.setInt(1, idBooking);
                    ps.setString(2, "Bukti Pembayaran DP Masuk");
                    ps.setString(3, "Bukti pembayaran DP untuk booking " + snapshot.kodeBooking + " menunggu verifikasi admin.");
                    ps.setTimestamp(4, Timestamp.valueOf(sekarangWita));
                    ps.executeUpdate();
                }

                conn.commit();
                return pembayaran;
            } catch (RuntimeException | SQLException ex) {
                Koneksi.rollbackQuietly(conn);
                deleteQuietly(savedAbsolutePath);
                throw ex;
            } finally {
                try {
                    conn.setAutoCommit(previousAutoCommit);
                } catch (SQLException ignored) {
                    // Abaikan bila koneksi sudah tertutup
                }
            }
        }
    }

    @Override
    public Optional<Pembayaran> findById(int idPembayaran) throws SQLException {
        if (idPembayaran <= 0) {
            return Optional.empty();
        }
        String sql = SELECT_BASE + " WHERE id_pembayaran = ?";
        try (Connection conn = Koneksi.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idPembayaran);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRow(rs));
                }
            }
        }
        return Optional.empty();
    }

    @Override
    public List<Pembayaran> findByBooking(int idBooking) throws SQLException {
        if (idBooking <= 0) {
            return new ArrayList<>();
        }
        String sql = SELECT_BASE + " WHERE id_booking = ? ORDER BY tanggal_upload DESC, id_pembayaran DESC";
        List<Pembayaran> list = new ArrayList<>();
        try (Connection conn = Koneksi.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idBooking);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
        }
        return list;
    }

    @Override
    public Optional<Pembayaran> findLatestByBooking(int idBooking) throws SQLException {
        if (idBooking <= 0) {
            return Optional.empty();
        }
        String sql = SELECT_BASE + " WHERE id_booking = ? ORDER BY tanggal_upload DESC, id_pembayaran DESC LIMIT 1";
        try (Connection conn = Koneksi.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idBooking);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRow(rs));
                }
            }
        }
        return Optional.empty();
    }

    @Override
    public void verifikasiSetujuiDp(int idPembayaran, int idAdmin) throws SQLException {
        if (idPembayaran <= 0 || idAdmin <= 0) {
            throw new IllegalArgumentException("Data pembayaran atau admin tidak valid.");
        }
        LocalDateTime sekarangWita = LocalDateTime.now(Koneksi.APP_ZONE);

        try (Connection conn = Koneksi.getConnection()) {
            boolean previousAutoCommit = conn.getAutoCommit();
            conn.setAutoCommit(false);
            try {
                // 1. Baca id_booking terlebih dahulu lalu kunci booking -> pembayaran agar urutan lock konsisten
                int idBooking = findBookingIdByPembayaran(conn, idPembayaran);
                BookingSnapshot booking = lockBookingForPayment(conn, idBooking);
                Pembayaran pembayaran = lockPembayaranForUpdate(conn, idPembayaran);

                if (pembayaran.getStatusVerifikasi() != StatusVerifikasi.MENUNGGU_VERIFIKASI) {
                    throw new IllegalStateException(
                            "Bukti pembayaran ini sudah diproses dengan status: "
                                    + pembayaran.getStatusVerifikasi().getLabel() + "."
                    );
                }

                if (booking.statusBooking == StatusBooking.DIBATALKAN
                        || booking.statusBooking == StatusBooking.DITOLAK
                        || booking.statusBooking == StatusBooking.KEDALUWARSA
                        || booking.statusBooking == StatusBooking.SELESAI) {
                    throw new IllegalStateException(
                            "Verifikasi tidak dapat dilakukan karena booking berstatus "
                                    + booking.statusBooking.getLabel() + "."
                    );
                }
                if (booking.statusPembayaran != StatusPembayaran.MENUNGGU_VERIFIKASI) {
                    throw new IllegalStateException(
                            "Status pembayaran booking saat ini adalah "
                                    + booking.statusPembayaran.getLabel() + " (tidak menunggu verifikasi)."
                    );
                }

                // 3. Cegah pencatatan transaksi pembayaran ganda untuk bukti yang sama
                if (hasExistingTransaksiPembayaran(conn, idPembayaran)) {
                    throw new IllegalStateException("Transaksi untuk bukti pembayaran ini sudah tercatat sebelumnya.");
                }

                // 4. Perbarui status pembayaran menjadi DISETUJUI beserta admin & waktu verifikasi
                String updPembayaran = "UPDATE pembayaran SET status_verifikasi = 'DISETUJUI', "
                        + "alasan_penolakan = NULL, id_admin_verifikator = ?, tanggal_verifikasi = ? "
                        + "WHERE id_pembayaran = ? AND status_verifikasi = 'MENUNGGU_VERIFIKASI'";
                int affectedPay;
                try (PreparedStatement ps = conn.prepareStatement(updPembayaran)) {
                    ps.setInt(1, idAdmin);
                    ps.setTimestamp(2, Timestamp.valueOf(sekarangWita));
                    ps.setInt(3, idPembayaran);
                    affectedPay = ps.executeUpdate();
                }
                if (affectedPay != 1) {
                    throw new IllegalStateException("Bukti pembayaran sudah diverifikasi oleh proses lain.");
                }

                // 5. Tentukan status pembayaran booking sesuai jenis pembayaran (DP vs PENUH/PELUNASAN)
                StatusPembayaran nextPayStatus =
                        (pembayaran.getJenisPembayaran() == JenisPembayaran.DP)
                                ? StatusPembayaran.DP_TERVERIFIKASI
                                : StatusPembayaran.LUNAS;

                // 6. Jika booking sedang MENUNGGU_PEMBATALAN, pertahankan status booking & alasan pembatalannya
                //    dan hanya perbarui status pembayaran agar pengajuan pembatalan pelanggan tidak hilang.
                boolean sedangMenungguBatal = (booking.statusBooking == StatusBooking.MENUNGGU_PEMBATALAN);
                int affectedBooking;
                if (sedangMenungguBatal) {
                    String updBooking = "UPDATE booking SET status_pembayaran = ?, alasan_penolakan = NULL "
                            + "WHERE id_booking = ? AND status_pembayaran = 'MENUNGGU_VERIFIKASI' "
                            + "AND status_booking = 'MENUNGGU_PEMBATALAN'";
                    try (PreparedStatement ps = conn.prepareStatement(updBooking)) {
                        ps.setString(1, nextPayStatus.name());
                        ps.setInt(2, pembayaran.getIdBooking());
                        affectedBooking = ps.executeUpdate();
                    }
                } else {
                    String updBooking = "UPDATE booking SET status_booking = ?, status_pembayaran = ?, alasan_penolakan = NULL "
                            + "WHERE id_booking = ? AND status_pembayaran = 'MENUNGGU_VERIFIKASI'";
                    try (PreparedStatement ps = conn.prepareStatement(updBooking)) {
                        ps.setString(1, StatusBooking.DITERIMA.name());
                        ps.setString(2, nextPayStatus.name());
                        ps.setInt(3, pembayaran.getIdBooking());
                        affectedBooking = ps.executeUpdate();
                    }
                }
                if (affectedBooking != 1) {
                    throw new IllegalStateException("Status booking berubah sebelum verifikasi selesai. Silakan muat ulang.");
                }

                // 7. Catat buku besar transaksi pembayaran
                String kodeTransaksi = generateKodeTransaksi(conn, sekarangWita.getYear());
                String insTransaksi = "INSERT INTO transaksi ("
                        + "kode_transaksi, id_booking, id_pembayaran, jenis_transaksi, "
                        + "metode, nominal, status, keterangan, tanggal_transaksi"
                        + ") VALUES (?, ?, ?, 'PEMBAYARAN', ?, ?, 'BERHASIL', ?, ?)";
                String ketTrx = pembayaran.getJenisPembayaran().name() + " terverifikasi untuk booking "
                        + booking.kodeBooking
                        + (sedangMenungguBatal ? " (status booking tetap MENUNGGU_PEMBATALAN)" : "");
                try (PreparedStatement ps = conn.prepareStatement(insTransaksi)) {
                    ps.setString(1, kodeTransaksi);
                    ps.setInt(2, pembayaran.getIdBooking());
                    ps.setInt(3, idPembayaran);
                    ps.setString(4, pembayaran.getMetodePembayaran().name());
                    ps.setBigDecimal(5, pembayaran.getNominalDibayar());
                    ps.setString(6, ketTrx);
                    ps.setTimestamp(7, Timestamp.valueOf(sekarangWita));
                    ps.executeUpdate();
                }

                // 8. Catat activity_log & notifikasi pelanggan
                insertActivityLog(conn, idAdmin, "VERIFIKASI_PEMBAYARAN_SETUJU", "PEMBAYARAN",
                        booking.kodeBooking,
                        "Menyetujui bukti " + pembayaran.getJenisPembayaran().name() + " (" + kodeTransaksi + ") untuk "
                                + booking.kodeBooking
                                + (sedangMenungguBatal
                                ? ". Status booking tetap MENUNGGU_PEMBATALAN (pengajuan batal dipertahankan)."
                                : "."),
                        sekarangWita);
                insertNotifikasiPelanggan(conn, pembayaran.getIdBooking(), "Pembayaran DP Disetujui",
                        sedangMenungguBatal
                                ? "Pembayaran " + pembayaran.getJenisPembayaran().name() + " untuk booking "
                                + booking.kodeBooking + " telah diverifikasi. Pengajuan pembatalan Anda tetap menunggu keputusan admin."
                                : "Pembayaran " + pembayaran.getJenisPembayaran().name() + " untuk booking "
                                + booking.kodeBooking + " telah diverifikasi. Booking Anda diterima.",
                        sekarangWita);

                conn.commit();
            } catch (RuntimeException | SQLException ex) {
                Koneksi.rollbackQuietly(conn);
                throw ex;
            } finally {
                try {
                    conn.setAutoCommit(previousAutoCommit);
                } catch (SQLException ignored) {
                    // Abaikan bila koneksi sudah tertutup
                }
            }
        }
    }

    @Override
    public void verifikasiTolakDp(int idPembayaran, int idAdmin, String alasan) throws SQLException {
        if (idPembayaran <= 0 || idAdmin <= 0) {
            throw new IllegalArgumentException("Data pembayaran atau admin tidak valid.");
        }
        String alasanBersih = alasan != null ? alasan.trim() : "";
        if (alasanBersih.isEmpty()) {
            throw new IllegalArgumentException("Alasan penolakan bukti pembayaran wajib diisi.");
        }
        LocalDateTime sekarangWita = LocalDateTime.now(Koneksi.APP_ZONE);

        try (Connection conn = Koneksi.getConnection()) {
            boolean previousAutoCommit = conn.getAutoCommit();
            conn.setAutoCommit(false);
            try {
                // 1. Kunci booking terlebih dahulu lalu pembayaran agar urutan lock konsisten
                int idBooking = findBookingIdByPembayaran(conn, idPembayaran);
                BookingSnapshot booking = lockBookingForPayment(conn, idBooking);
                Pembayaran pembayaran = lockPembayaranForUpdate(conn, idPembayaran);

                if (pembayaran.getStatusVerifikasi() != StatusVerifikasi.MENUNGGU_VERIFIKASI) {
                    throw new IllegalStateException(
                            "Bukti pembayaran ini sudah diproses dengan status: "
                                    + pembayaran.getStatusVerifikasi().getLabel() + "."
                    );
                }
                if (booking.statusPembayaran != StatusPembayaran.MENUNGGU_VERIFIKASI) {
                    throw new IllegalStateException(
                            "Status pembayaran booking saat ini adalah "
                                    + booking.statusPembayaran.getLabel() + " (tidak menunggu verifikasi)."
                    );
                }

                // 2. Perbarui status pembayaran menjadi DITOLAK beserta alasan & admin verifikator
                String updPembayaran = "UPDATE pembayaran SET status_verifikasi = 'DITOLAK', "
                        + "alasan_penolakan = ?, id_admin_verifikator = ?, tanggal_verifikasi = ? "
                        + "WHERE id_pembayaran = ? AND status_verifikasi = 'MENUNGGU_VERIFIKASI'";
                int affectedPay;
                try (PreparedStatement ps = conn.prepareStatement(updPembayaran)) {
                    ps.setString(1, alasanBersih);
                    ps.setInt(2, idAdmin);
                    ps.setTimestamp(3, Timestamp.valueOf(sekarangWita));
                    ps.setInt(4, idPembayaran);
                    affectedPay = ps.executeUpdate();
                }
                if (affectedPay != 1) {
                    throw new IllegalStateException("Bukti pembayaran sudah diproses sebelumnya.");
                }

                // 3. Status pembayaran booking menjadi DITOLAK dan berikan batas waktu bayar baru
                //    berdasarkan pengaturan studio (batas_bayar_jam) agar pelanggan dapat upload ulang
                //    dari Cek Booking. Slot jadwal tetap terjaga selama batas pembayaran baru berlaku.
                int jamPerpanjangan = loadBatasBayarJam(conn);
                LocalDateTime batasBayarBaru = sekarangWita.plusHours(jamPerpanjangan);
                String formattedBatas = batasBayarBaru.format(FMT_WITA);

                String updBooking = "UPDATE booking SET status_pembayaran = 'DITOLAK', "
                        + "alasan_penolakan = ?, batas_waktu_bayar = ? "
                        + "WHERE id_booking = ? AND status_pembayaran = 'MENUNGGU_VERIFIKASI'";
                int affectedBooking;
                try (PreparedStatement ps = conn.prepareStatement(updBooking)) {
                    ps.setString(1, alasanBersih);
                    ps.setTimestamp(2, Timestamp.valueOf(batasBayarBaru));
                    ps.setInt(3, pembayaran.getIdBooking());
                    affectedBooking = ps.executeUpdate();
                }
                if (affectedBooking != 1) {
                    throw new IllegalStateException("Status booking berubah sebelum penolakan selesai. Silakan muat ulang.");
                }

                // 4. Catat activity_log & notifikasi pelanggan (termasuk batas bayar baru)
                insertActivityLog(conn, idAdmin, "VERIFIKASI_PEMBAYARAN_TOLAK", "PEMBAYARAN",
                        booking.kodeBooking,
                        "Menolak bukti pembayaran untuk " + booking.kodeBooking
                                + ". Alasan: " + alasanBersih
                                + " | Batas bayar ulang: " + formattedBatas + ".",
                        sekarangWita);
                insertNotifikasiPelanggan(conn, pembayaran.getIdBooking(), "Bukti Pembayaran Ditolak",
                        "Bukti pembayaran untuk booking " + booking.kodeBooking
                                + " ditolak. Alasan: " + alasanBersih
                                + ". Silakan unggah ulang bukti melalui menu Cek Booking sebelum "
                                + formattedBatas + ".",
                        sekarangWita);

                conn.commit();
            } catch (RuntimeException | SQLException ex) {
                Koneksi.rollbackQuietly(conn);
                throw ex;
            } finally {
                try {
                    conn.setAutoCommit(previousAutoCommit);
                } catch (SQLException ignored) {
                    // Abaikan bila koneksi sudah tertutup
                }
            }
        }
    }

    @Override
    public BigDecimal getTotalTerbayarTerverifikasi(int idBooking) throws SQLException {
        if (idBooking <= 0) {
            return BigDecimal.ZERO;
        }
        try (Connection conn = Koneksi.getConnection()) {
            return sumPembayaranDisetujui(conn, idBooking, false);
        }
    }

    @Override
    public List<Transaksi> findTransaksiByBooking(int idBooking) throws SQLException {
        if (idBooking <= 0) {
            return new ArrayList<>();
        }
        String sql = "SELECT id_transaksi, kode_transaksi, id_booking, id_pembayaran, jenis_transaksi, "
                + "metode, nominal, status, keterangan, tanggal_transaksi "
                + "FROM transaksi WHERE id_booking = ? "
                + "ORDER BY tanggal_transaksi DESC, id_transaksi DESC";
        List<Transaksi> list = new ArrayList<>();
        try (Connection conn = Koneksi.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idBooking);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Transaksi t = new Transaksi();
                    t.setIdTransaksi(rs.getInt("id_transaksi"));
                    t.setKodeTransaksi(rs.getString("kode_transaksi"));
                    t.setIdBooking(rs.getInt("id_booking"));
                    int idPb = rs.getInt("id_pembayaran");
                    t.setIdPembayaran(rs.wasNull() ? null : idPb);
                    t.setJenisTransaksi(JenisTransaksi.valueOf(rs.getString("jenis_transaksi")));
                    t.setMetode(rs.getString("metode"));
                    t.setNominal(rs.getBigDecimal("nominal"));
                    t.setStatus(StatusTransaksi.valueOf(rs.getString("status")));
                    t.setKeterangan(rs.getString("keterangan"));
                    Timestamp ts = rs.getTimestamp("tanggal_transaksi");
                    t.setTanggalTransaksi(ts != null ? ts.toLocalDateTime() : null);
                    list.add(t);
                }
            }
        }
        return list;
    }

    @Override
    public Pembayaran catatPelunasan(int idBooking, int idAdmin, MetodePembayaran metode, BigDecimal nominal)
            throws SQLException {
        if (idBooking <= 0 || idAdmin <= 0) {
            throw new IllegalArgumentException("Data booking atau admin tidak valid.");
        }
        if (metode == null) {
            throw new IllegalArgumentException("Metode pembayaran wajib dipilih.");
        }
        LocalDateTime sekarangWita = LocalDateTime.now(Koneksi.APP_ZONE);

        try (Connection conn = Koneksi.getConnection()) {
            boolean previousAutoCommit = conn.getAutoCommit();
            conn.setAutoCommit(false);
            try {
                // 1. Kunci baris booking untuk mencegah pelunasan ganda / race condition
                BookingSnapshot booking = lockBookingForPayment(conn, idBooking);

                if (booking.statusBooking == StatusBooking.KEDALUWARSA
                        || booking.statusBooking == StatusBooking.DIBATALKAN
                        || booking.statusBooking == StatusBooking.DITOLAK
                        || booking.statusBooking == StatusBooking.SELESAI) {
                    throw new IllegalStateException(
                            "Pelunasan tidak dapat dicatat untuk booking berstatus "
                                    + booking.statusBooking.getLabel() + "."
                    );
                }
                if (booking.statusPembayaran == StatusPembayaran.LUNAS) {
                    throw new IllegalStateException("Pembayaran untuk booking " + booking.kodeBooking + " sudah Lunas.");
                }
                if (booking.statusPembayaran != StatusPembayaran.DP_TERVERIFIKASI) {
                    throw new IllegalStateException(
                            "Pelunasan hanya dapat dicatat setelah pembayaran DP diverifikasi "
                                    + "(status saat ini: " + booking.statusPembayaran.getLabel() + ")."
                    );
                }

                // 2. Hitung sisa pembayaran langsung dari database (total harga - pembayaran DISETUJUI)
                BigDecimal totalHarga = booking.totalHarga != null ? booking.totalHarga : BigDecimal.ZERO;
                BigDecimal totalTerbayar = sumPembayaranDisetujui(conn, idBooking, true);
                BigDecimal sisa = totalHarga.subtract(totalTerbayar);

                if (sisa.compareTo(BigDecimal.ZERO) <= 0) {
                    throw new IllegalStateException("Tidak ada sisa pembayaran untuk booking " + booking.kodeBooking + ".");
                }

                BigDecimal nominalBayar = (nominal != null ? nominal : sisa);
                if (nominalBayar.compareTo(BigDecimal.ZERO) <= 0) {
                    throw new IllegalArgumentException("Nominal pelunasan harus lebih dari Rp 0.");
                }
                if (nominalBayar.compareTo(sisa) > 0) {
                    throw new IllegalArgumentException("Nominal pelunasan tidak boleh melebihi sisa pembayaran.");
                }
                BigDecimal totalSetelah = totalTerbayar.add(nominalBayar);
                if (totalSetelah.compareTo(totalHarga) > 0) {
                    throw new IllegalArgumentException("Total pembayaran tidak boleh melebihi total harga paket.");
                }

                // 3. Simpan record pembayaran PELUNASAN (disetujui langsung oleh admin)
                Pembayaran pembayaran = new Pembayaran();
                pembayaran.setIdBooking(idBooking);
                pembayaran.setJenisPembayaran(JenisPembayaran.PELUNASAN);
                pembayaran.setMetodePembayaran(metode);
                pembayaran.setNominalDibayar(nominalBayar);
                pembayaran.setBuktiPath(BUKTI_DICATAT_ADMIN);
                pembayaran.setStatusVerifikasi(StatusVerifikasi.DISETUJUI);
                pembayaran.setIdAdminVerifikator(idAdmin);
                pembayaran.setTanggalUpload(sekarangWita);
                pembayaran.setTanggalVerifikasi(sekarangWita);

                String insPay = "INSERT INTO pembayaran ("
                        + "id_booking, jenis_pembayaran, metode_pembayaran, nominal_dibayar, "
                        + "bukti_path, status_verifikasi, id_admin_verifikator, tanggal_upload, tanggal_verifikasi"
                        + ") VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";
                try (PreparedStatement ps = conn.prepareStatement(insPay, Statement.RETURN_GENERATED_KEYS)) {
                    ps.setInt(1, pembayaran.getIdBooking());
                    ps.setString(2, pembayaran.getJenisPembayaran().name());
                    ps.setString(3, pembayaran.getMetodePembayaran().name());
                    ps.setBigDecimal(4, pembayaran.getNominalDibayar());
                    ps.setString(5, pembayaran.getBuktiPath());
                    ps.setString(6, pembayaran.getStatusVerifikasi().name());
                    ps.setInt(7, idAdmin);
                    ps.setTimestamp(8, Timestamp.valueOf(sekarangWita));
                    ps.setTimestamp(9, Timestamp.valueOf(sekarangWita));
                    ps.executeUpdate();
                    try (ResultSet keys = ps.getGeneratedKeys()) {
                        if (keys.next()) {
                            pembayaran.setIdPembayaran(keys.getInt(1));
                        }
                    }
                }

                if (hasExistingTransaksiPembayaran(conn, pembayaran.getIdPembayaran())) {
                    throw new IllegalStateException("Transaksi untuk pelunasan ini sudah tercatat.");
                }

                // 4. Catat buku besar transaksi pelunasan
                String kodeTransaksi = generateKodeTransaksi(conn, sekarangWita.getYear());
                String insTrx = "INSERT INTO transaksi ("
                        + "kode_transaksi, id_booking, id_pembayaran, jenis_transaksi, "
                        + "metode, nominal, status, keterangan, tanggal_transaksi"
                        + ") VALUES (?, ?, ?, 'PEMBAYARAN', ?, ?, 'BERHASIL', ?, ?)";
                try (PreparedStatement ps = conn.prepareStatement(insTrx)) {
                    ps.setString(1, kodeTransaksi);
                    ps.setInt(2, idBooking);
                    ps.setInt(3, pembayaran.getIdPembayaran());
                    ps.setString(4, metode.name());
                    ps.setBigDecimal(5, nominalBayar);
                    ps.setString(6, "Pelunasan booking " + booking.kodeBooking);
                    ps.setTimestamp(7, Timestamp.valueOf(sekarangWita));
                    ps.executeUpdate();
                }

                // 5. Jika total terbayar tepat sama dengan total harga, ubah status menjadi LUNAS
                boolean menjadiLunas = totalSetelah.compareTo(totalHarga) == 0;
                if (menjadiLunas) {
                    String updBooking = "UPDATE booking SET status_pembayaran = 'LUNAS', alasan_penolakan = NULL "
                            + "WHERE id_booking = ? AND status_pembayaran = 'DP_TERVERIFIKASI'";
                    int affected;
                    try (PreparedStatement ps = conn.prepareStatement(updBooking)) {
                        ps.setInt(1, idBooking);
                        affected = ps.executeUpdate();
                    }
                    if (affected != 1) {
                        throw new IllegalStateException("Status pembayaran booking berubah sebelum pelunasan selesai.");
                    }
                }

                // 6. Catat activity_log & notifikasi pelanggan
                String ketLog = "Mencatat pelunasan (" + kodeTransaksi + ") sebesar " + nominalBayar.toPlainString()
                        + " via " + metode.name() + " untuk " + booking.kodeBooking
                        + (menjadiLunas ? " (Status: LUNAS)." : " (Pembayaran sebagian).");
                insertActivityLog(conn, idAdmin, "CATAT_PELUNASAN", "PEMBAYARAN",
                        booking.kodeBooking, ketLog, sekarangWita);
                insertNotifikasiPelanggan(conn, idBooking,
                        menjadiLunas ? "Pembayaran Lunas" : "Pembayaran Cicilan Diterima",
                        menjadiLunas
                                ? "Pembayaran pelunasan untuk booking " + booking.kodeBooking
                                        + " telah dicatat. Status pembayaran Anda kini LUNAS."
                                : "Pembayaran tambahan untuk booking " + booking.kodeBooking + " telah dicatat.",
                        sekarangWita);

                conn.commit();
                return pembayaran;
            } catch (RuntimeException | SQLException ex) {
                Koneksi.rollbackQuietly(conn);
                throw ex;
            } finally {
                try {
                    conn.setAutoCommit(previousAutoCommit);
                } catch (SQLException ignored) {
                    // Abaikan bila koneksi sudah tertutup
                }
            }
        }
    }

    /**
     * Mencari file bukti pembayaran lokal secara aman (hanya dalam folder
     * {@code uploads/pembayaran/} atau {@code assets/demo/}).
     */
    public static Path resolveBuktiFile(String relativePath) {
        if (relativePath == null || relativePath.isBlank()) {
            return null;
        }
        String normalized = relativePath.trim().replace('\\', '/');
        if (normalized.contains("..") || normalized.startsWith("/") || normalized.contains(":")) {
            return null;
        }
        if (!normalized.startsWith("uploads/pembayaran/") && !normalized.startsWith("assets/demo/")) {
            return null;
        }
        if (normalized.startsWith("uploads/pembayaran/")) {
            String fileName = normalized.substring("uploads/pembayaran/".length());
            if (!fileName.contains("/")) {
                Path configuredBase = Koneksi.getUploadsDir().resolve("pembayaran").normalize();
                Path configuredFile = configuredBase.resolve(fileName).normalize();
                if (configuredFile.startsWith(configuredBase) && Files.isRegularFile(configuredFile)) {
                    return configuredFile;
                }
            }
        }
        Path[] roots = new Path[] {
            Path.of(".").toAbsolutePath().normalize(),
            Path.of("FotoStudio").toAbsolutePath().normalize()
        };
        for (Path root : roots) {
            Path candidate = root.resolve(normalized).normalize();
            if (candidate.startsWith(root) && Files.isRegularFile(candidate)) {
                return candidate;
            }
        }
        return null;
    }

    @Override
    public InfoRekening getInfoRekening() throws SQLException {
        Map<String, String> map = new HashMap<>();
        String sql = "SELECT kunci, nilai FROM pengaturan "
                + "WHERE kunci IN ('bank_nama', 'bank_no_rekening', 'bank_atas_nama')";
        try (Connection conn = Koneksi.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                map.put(rs.getString("kunci"), rs.getString("nilai"));
            }
        }
        return new InfoRekening(
                map.getOrDefault("bank_nama", "BCA (Contoh Demonstrasi)"),
                map.getOrDefault("bank_no_rekening", "1234567890"),
                map.getOrDefault("bank_atas_nama", "FotoStudio Official")
        );
    }

    /**
     * Memvalidasi file bukti pembayaran (keberadaan, ekstensi, ukuran maks 5 MB, dan header file).
     *
     * @return ekstensi file dalam huruf kecil tanpa titik.
     */
    public static String validateBuktiFile(Path fileBukti) {
        if (fileBukti == null) {
            throw new IllegalArgumentException("File bukti pembayaran wajib dipilih.");
        }
        if (!Files.exists(fileBukti) || !Files.isRegularFile(fileBukti)) {
            throw new IllegalArgumentException("File bukti pembayaran tidak ditemukan atau tidak valid.");
        }
        String fileName = fileBukti.getFileName() != null ? fileBukti.getFileName().toString() : "";
        String ext = extractExtension(fileName);
        if (ext == null || !ALLOWED_EXTENSIONS.contains(ext)) {
            throw new IllegalArgumentException("Format file tidak diperbolehkan. Gunakan JPG, JPEG, PNG, atau PDF.");
        }
        try {
            long size = Files.size(fileBukti);
            if (size <= 0) {
                throw new IllegalArgumentException("File bukti pembayaran kosong.");
            }
            if (size > MAX_FILE_SIZE_BYTES) {
                throw new IllegalArgumentException("Ukuran file maksimal adalah 5 MB.");
            }
            if (!matchesMagicBytes(fileBukti, ext)) {
                throw new IllegalArgumentException("Isi file tidak sesuai dengan format " + ext.toUpperCase(Locale.ROOT) + ".");
            }
        } catch (IOException ex) {
            throw new IllegalArgumentException("File bukti pembayaran tidak dapat dibaca.");
        }
        return ext;
    }

    public static String extractExtension(String fileName) {
        if (fileName == null || fileName.isBlank()) {
            return null;
        }
        int dot = fileName.lastIndexOf('.');
        if (dot <= 0 || dot == fileName.length() - 1) {
            return null;
        }
        return fileName.substring(dot + 1).trim().toLowerCase(Locale.ROOT);
    }

    private static boolean matchesMagicBytes(Path file, String ext) throws IOException {
        byte[] header = new byte[8];
        int read;
        try (InputStream in = Files.newInputStream(file)) {
            read = in.read(header);
        }
        if (read < 4) {
            return false;
        }
        return switch (ext) {
            case "jpg", "jpeg" -> (header[0] & 0xFF) == 0xFF
                    && (header[1] & 0xFF) == 0xD8
                    && (header[2] & 0xFF) == 0xFF;
            case "png" -> (header[0] & 0xFF) == 0x89
                    && header[1] == 0x50
                    && header[2] == 0x4E
                    && header[3] == 0x47;
            case "pdf" -> header[0] == 0x25
                    && header[1] == 0x50
                    && header[2] == 0x44
                    && header[3] == 0x46;
            default -> false;
        };
    }

    private Path resolvePembayaranDir() {
        Path uploadsBase = Koneksi.getUploadsDir();
        // Jika dijalankan dari root repo yang membungkus folder FotoStudio/, simpan ke FotoStudio/uploads/pembayaran/
        if (!Files.exists(uploadsBase) && Files.isDirectory(Path.of("FotoStudio", "uploads"))) {
            uploadsBase = Path.of("FotoStudio", "uploads").toAbsolutePath().normalize();
        }
        return uploadsBase.resolve("pembayaran").normalize();
    }

    private void deleteQuietly(Path path) {
        if (path != null) {
            try {
                Files.deleteIfExists(path);
            } catch (IOException ignored) {
                // Abaikan jika gagal membersihkan file sementara
            }
        }
    }

    private int findBookingIdByPembayaran(Connection conn, int idPembayaran) throws SQLException {
        String sql = "SELECT id_booking FROM pembayaran WHERE id_pembayaran = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idPembayaran);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new IllegalStateException("Data pembayaran tidak ditemukan.");
                }
                return rs.getInt("id_booking");
            }
        }
    }

    private Pembayaran lockPembayaranForUpdate(Connection conn, int idPembayaran) throws SQLException {
        String sql = SELECT_BASE + " WHERE id_pembayaran = ? FOR UPDATE";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idPembayaran);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new IllegalStateException("Data pembayaran tidak ditemukan.");
                }
                return mapRow(rs);
            }
        }
    }

    private boolean hasExistingTransaksiPembayaran(Connection conn, int idPembayaran) throws SQLException {
        String sql = "SELECT id_transaksi FROM transaksi "
                + "WHERE id_pembayaran = ? AND jenis_transaksi = 'PEMBAYARAN' LIMIT 1 FOR UPDATE";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idPembayaran);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    private String generateKodeTransaksi(Connection conn, int year) throws SQLException {
        String prefix = "TRX-" + year + "-";
        String sql = "SELECT kode_transaksi FROM transaksi WHERE kode_transaksi LIKE ? "
                + "ORDER BY kode_transaksi DESC LIMIT 1 FOR UPDATE";
        int nextNumber = 1;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, prefix + "%");
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    String lastCode = rs.getString("kode_transaksi");
                    if (lastCode != null && lastCode.startsWith(prefix)) {
                        try {
                            nextNumber = Integer.parseInt(lastCode.substring(prefix.length())) + 1;
                        } catch (NumberFormatException ignored) {
                            nextNumber = 1;
                        }
                    }
                }
            }
        }
        return String.format("%s%04d", prefix, nextNumber);
    }

    private void insertActivityLog(Connection conn, int idAdmin, String aksi, String modul,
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

    private void insertNotifikasiPelanggan(Connection conn, int idBooking, String judul,
                                           String pesan, LocalDateTime waktu) throws SQLException {
        String sql = "INSERT INTO notifikasi (tipe_penerima, id_booking, judul, pesan, kategori, is_read, created_at) "
                + "VALUES ('PELANGGAN', ?, ?, ?, 'PEMBAYARAN', 0, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idBooking);
            ps.setString(2, judul);
            ps.setString(3, pesan);
            ps.setTimestamp(4, Timestamp.valueOf(waktu));
            ps.executeUpdate();
        }
    }

    private int loadBatasBayarJam(Connection conn) throws SQLException {
        String sql = "SELECT nilai FROM pengaturan WHERE kunci = 'batas_bayar_jam' LIMIT 1";
        try (PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                String raw = rs.getString("nilai");
                if (raw != null && !raw.isBlank()) {
                    try {
                        int jam = Integer.parseInt(raw.trim());
                        if (jam > 0) {
                            return jam;
                        }
                    } catch (NumberFormatException ignored) {
                        return DEFAULT_BATAS_BAYAR_JAM;
                    }
                }
            }
        }
        return DEFAULT_BATAS_BAYAR_JAM;
    }

    private BigDecimal sumPembayaranDisetujui(Connection conn, int idBooking, boolean forUpdate) throws SQLException {
        String sql = "SELECT COALESCE(SUM(nominal_dibayar), 0) AS total_terbayar "
                + "FROM pembayaran WHERE id_booking = ? AND status_verifikasi = 'DISETUJUI'"
                + (forUpdate ? " FOR UPDATE" : "");
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idBooking);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    BigDecimal sum = rs.getBigDecimal("total_terbayar");
                    return sum != null ? sum : BigDecimal.ZERO;
                }
            }
        }
        return BigDecimal.ZERO;
    }

    private BookingSnapshot lockBookingForPayment(Connection conn, int idBooking) throws SQLException {
        String sql = "SELECT kode_booking, total_harga, nominal_dp_wajib, status_booking, status_pembayaran, batas_waktu_bayar "
                + "FROM booking WHERE id_booking = ? FOR UPDATE";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idBooking);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new SQLException("Data booking tidak ditemukan.");
                }
                Timestamp batas = rs.getTimestamp("batas_waktu_bayar");
                return new BookingSnapshot(
                        rs.getString("kode_booking"),
                        rs.getBigDecimal("total_harga"),
                        rs.getBigDecimal("nominal_dp_wajib"),
                        StatusBooking.valueOf(rs.getString("status_booking")),
                        StatusPembayaran.valueOf(rs.getString("status_pembayaran")),
                        batas != null ? batas.toLocalDateTime() : null
                );
            }
        }
    }

    private Pembayaran mapRow(ResultSet rs) throws SQLException {
        Pembayaran p = new Pembayaran();
        p.setIdPembayaran(rs.getInt("id_pembayaran"));
        p.setIdBooking(rs.getInt("id_booking"));
        p.setJenisPembayaran(JenisPembayaran.valueOf(rs.getString("jenis_pembayaran")));
        p.setMetodePembayaran(MetodePembayaran.valueOf(rs.getString("metode_pembayaran")));
        p.setNominalDibayar(rs.getBigDecimal("nominal_dibayar"));
        p.setBuktiPath(rs.getString("bukti_path"));
        p.setStatusVerifikasi(StatusVerifikasi.valueOf(rs.getString("status_verifikasi")));
        p.setAlasanPenolakan(rs.getString("alasan_penolakan"));
        int adminId = rs.getInt("id_admin_verifikator");
        p.setIdAdminVerifikator(rs.wasNull() ? null : adminId);
        Timestamp upload = rs.getTimestamp("tanggal_upload");
        Timestamp verif = rs.getTimestamp("tanggal_verifikasi");
        p.setTanggalUpload(upload != null ? upload.toLocalDateTime() : null);
        p.setTanggalVerifikasi(verif != null ? verif.toLocalDateTime() : null);
        return p;
    }

    private static final class BookingSnapshot {
        final String kodeBooking;
        final BigDecimal totalHarga;
        final BigDecimal nominalDpWajib;
        final StatusBooking statusBooking;
        final StatusPembayaran statusPembayaran;
        final LocalDateTime batasWaktuBayar;

        BookingSnapshot(String kodeBooking, BigDecimal totalHarga, BigDecimal nominalDpWajib,
                        StatusBooking statusBooking, StatusPembayaran statusPembayaran,
                        LocalDateTime batasWaktuBayar) {
            this.kodeBooking = kodeBooking;
            this.totalHarga = totalHarga;
            this.nominalDpWajib = nominalDpWajib;
            this.statusBooking = statusBooking;
            this.statusPembayaran = statusPembayaran;
            this.batasWaktuBayar = batasWaktuBayar;
        }
    }
}

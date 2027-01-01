package Imple;

import Entity.Booking.StatusBooking;
import Entity.Booking.StatusPembayaran;
import Entity.Pembayaran;
import Entity.Pembayaran.JenisPembayaran;
import Entity.Pembayaran.MetodePembayaran;
import Entity.Pembayaran.StatusVerifikasi;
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
                String updateBookingSql = "UPDATE booking SET status_pembayaran = ? WHERE id_booking = ?";
                try (PreparedStatement ps = conn.prepareStatement(updateBookingSql)) {
                    ps.setString(1, StatusPembayaran.MENUNGGU_VERIFIKASI.name());
                    ps.setInt(2, idBooking);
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

    private BookingSnapshot lockBookingForPayment(Connection conn, int idBooking) throws SQLException {
        String sql = "SELECT kode_booking, nominal_dp_wajib, status_booking, status_pembayaran, batas_waktu_bayar "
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
        final BigDecimal nominalDpWajib;
        final StatusBooking statusBooking;
        final StatusPembayaran statusPembayaran;
        final LocalDateTime batasWaktuBayar;

        BookingSnapshot(String kodeBooking, BigDecimal nominalDpWajib, StatusBooking statusBooking,
                        StatusPembayaran statusPembayaran, LocalDateTime batasWaktuBayar) {
            this.kodeBooking = kodeBooking;
            this.nominalDpWajib = nominalDpWajib;
            this.statusBooking = statusBooking;
            this.statusPembayaran = statusPembayaran;
            this.batasWaktuBayar = batasWaktuBayar;
        }
    }
}

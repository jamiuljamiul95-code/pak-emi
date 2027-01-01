package Imple;

import Entity.KonsepFoto;
import Interface.KonsepFotoInterface;
import Koneksi.Koneksi;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

/**
 * Implementasi JDBC untuk operasi tabel {@code konsep_foto}.
 */
public class KonsepFotoImple implements KonsepFotoInterface {

    private static final long MAX_GAMBAR_BYTES = 5L * 1024L * 1024L;

    private static final String SELECT_BASE =
            "SELECT id_konsep, nama_konsep, deskripsi, gambar_path, is_active, created_at, updated_at "
            + "FROM konsep_foto";

    @Override
    public List<KonsepFoto> findAll() throws SQLException {
        String sql = SELECT_BASE + " ORDER BY nama_konsep ASC, id_konsep ASC";
        List<KonsepFoto> list = new ArrayList<>();
        try (Connection conn = Koneksi.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapRow(rs));
            }
        }
        return list;
    }

    @Override
    public List<KonsepFoto> findActive() throws SQLException {
        String sql = SELECT_BASE + " WHERE is_active = 1 ORDER BY nama_konsep ASC, id_konsep ASC";
        List<KonsepFoto> list = new ArrayList<>();
        try (Connection conn = Koneksi.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapRow(rs));
            }
        }
        return list;
    }

    @Override
    public Optional<KonsepFoto> findById(int idKonsep) throws SQLException {
        if (idKonsep <= 0) {
            return Optional.empty();
        }
        String sql = SELECT_BASE + " WHERE id_konsep = ?";
        try (Connection conn = Koneksi.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idKonsep);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRow(rs));
                }
            }
        }
        return Optional.empty();
    }

    @Override
    public KonsepFoto insert(KonsepFoto konsep) throws SQLException {
        validateKonsep(konsep, false);
        String sql = "INSERT INTO konsep_foto (nama_konsep, deskripsi, gambar_path, is_active) "
                + "VALUES (?, ?, ?, ?)";
        try (Connection conn = Koneksi.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, konsep.getNamaKonsep().trim());
            ps.setString(2, konsep.getDeskripsi());
            ps.setString(3, konsep.getGambarPath());
            ps.setBoolean(4, konsep.isActive());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    konsep.setIdKonsep(keys.getInt(1));
                }
            }
            return konsep;
        } catch (SQLIntegrityConstraintViolationException ex) {
            throw new SQLException("Nama konsep '" + konsep.getNamaKonsep() + "' sudah digunakan.", ex);
        }
    }

    @Override
    public boolean update(KonsepFoto konsep) throws SQLException {
        validateKonsep(konsep, true);
        String sql = "UPDATE konsep_foto SET "
                + "nama_konsep = ?, deskripsi = ?, gambar_path = ?, is_active = ? "
                + "WHERE id_konsep = ?";
        try (Connection conn = Koneksi.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, konsep.getNamaKonsep().trim());
            ps.setString(2, konsep.getDeskripsi());
            ps.setString(3, konsep.getGambarPath());
            ps.setBoolean(4, konsep.isActive());
            ps.setInt(5, konsep.getIdKonsep());
            return ps.executeUpdate() > 0;
        } catch (SQLIntegrityConstraintViolationException ex) {
            throw new SQLException("Nama konsep '" + konsep.getNamaKonsep() + "' sudah digunakan oleh konsep lain.", ex);
        }
    }

    @Override
    public boolean setActive(int idKonsep, boolean active) throws SQLException {
        if (idKonsep <= 0) {
            throw new IllegalArgumentException("ID konsep foto tidak valid.");
        }
        String sql = "UPDATE konsep_foto SET is_active = ? WHERE id_konsep = ?";
        try (Connection conn = Koneksi.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setBoolean(1, active);
            ps.setInt(2, idKonsep);
            return ps.executeUpdate() > 0;
        }
    }

    @Override
    public boolean isDipakaiBooking(int idKonsep) throws SQLException {
        if (idKonsep <= 0) {
            return false;
        }
        String sql = "SELECT COUNT(*) AS jml FROM booking WHERE id_konsep = ?";
        try (Connection conn = Koneksi.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idKonsep);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getInt("jml") > 0;
            }
        }
    }

    @Override
    public boolean delete(int idKonsep) throws SQLException {
        if (idKonsep <= 0) {
            throw new IllegalArgumentException("ID konsep foto tidak valid.");
        }
        // FK booking.id_konsep bersifat ON DELETE SET NULL, sehingga penghapusan konsep yang pernah dipakai
        // tetap harus diblokir di lapisan aplikasi agar riwayat booking tidak kehilangan referensi konsep.
        try (Connection conn = Koneksi.getConnection()) {
            boolean prev = conn.getAutoCommit();
            conn.setAutoCommit(false);
            try {
                try (PreparedStatement psCek = conn.prepareStatement(
                        "SELECT COUNT(*) AS jml FROM booking WHERE id_konsep = ? FOR UPDATE")) {
                    psCek.setInt(1, idKonsep);
                    try (ResultSet rs = psCek.executeQuery()) {
                        if (rs.next() && rs.getInt("jml") > 0) {
                            throw new IllegalStateException(
                                    "Konsep foto tidak dapat dihapus karena masih digunakan dalam booking. "
                                            + "Silakan nonaktifkan konsep ini."
                            );
                        }
                    }
                }
                int affected;
                try (PreparedStatement ps = conn.prepareStatement("DELETE FROM konsep_foto WHERE id_konsep = ?")) {
                    ps.setInt(1, idKonsep);
                    affected = ps.executeUpdate();
                }
                conn.commit();
                return affected > 0;
            } catch (RuntimeException | SQLException ex) {
                Koneksi.rollbackQuietly(conn);
                throw ex;
            } finally {
                conn.setAutoCommit(prev);
            }
        }
    }

    /**
     * Memvalidasi dan menyimpan gambar konsep foto ke folder {@code uploads/konsep/}
     * dengan nama unik (UUID). Hanya mengizinkan JPG/JPEG/PNG maksimal 5 MB yang lolos
     * pemeriksaan magic bytes.
     *
     * @return path relatif yang aman disimpan di kolom {@code gambar_path}.
     */
    public static String simpanGambarKonsep(File sourceFile) throws IOException {
        if (sourceFile == null || !sourceFile.exists() || !sourceFile.isFile()) {
            throw new IllegalArgumentException("File gambar konsep tidak ditemukan.");
        }
        Path sourcePath = sourceFile.toPath();
        long size = Files.size(sourcePath);
        if (size <= 0) {
            throw new IllegalArgumentException("File gambar konsep kosong.");
        }
        if (size > MAX_GAMBAR_BYTES) {
            throw new IllegalArgumentException("Ukuran gambar konsep maksimal 5 MB.");
        }

        String name = sourceFile.getName();
        int dot = name.lastIndexOf('.');
        String ext = (dot >= 0 && dot < name.length() - 1)
                ? name.substring(dot + 1).toLowerCase(Locale.ROOT)
                : "";
        if (!ext.equals("jpg") && !ext.equals("jpeg") && !ext.equals("png")) {
            throw new IllegalArgumentException("Format gambar konsep harus JPG, JPEG, atau PNG.");
        }

        byte[] header = new byte[8];
        int read;
        try (InputStream in = Files.newInputStream(sourcePath)) {
            read = in.read(header);
        }
        boolean isJpeg = read >= 3
                && (header[0] & 0xFF) == 0xFF
                && (header[1] & 0xFF) == 0xD8
                && (header[2] & 0xFF) == 0xFF;
        boolean isPng = read >= 8
                && (header[0] & 0xFF) == 0x89
                && (header[1] & 0xFF) == 0x50
                && (header[2] & 0xFF) == 0x4E
                && (header[3] & 0xFF) == 0x47
                && (header[4] & 0xFF) == 0x0D
                && (header[5] & 0xFF) == 0x0A
                && (header[6] & 0xFF) == 0x1A
                && (header[7] & 0xFF) == 0x0A;

        if ((ext.equals("png") && !isPng) || ((ext.equals("jpg") || ext.equals("jpeg")) && !isJpeg)) {
            throw new IllegalArgumentException(
                    "Isi file tidak sesuai dengan format gambar " + ext.toUpperCase(Locale.ROOT) + "."
            );
        }

        Path baseDir = Path.of("").toAbsolutePath().normalize();
        if (Files.isDirectory(baseDir.resolve("FotoStudio").resolve("src"))) {
            baseDir = baseDir.resolve("FotoStudio");
        }
        Path konsepDir = baseDir.resolve("uploads").resolve("konsep").normalize();
        Files.createDirectories(konsepDir);

        String uniqueName = "konsep-" + UUID.randomUUID() + "." + ext;
        Path target = konsepDir.resolve(uniqueName).normalize();
        if (!target.startsWith(konsepDir)) {
            throw new SecurityException("Lokasi penyimpanan gambar konsep tidak valid.");
        }
        Files.copy(sourcePath, target, StandardCopyOption.REPLACE_EXISTING);
        return "uploads/konsep/" + uniqueName;
    }

    private void validateKonsep(KonsepFoto konsep, boolean requireId) {
        if (konsep == null) {
            throw new IllegalArgumentException("Data konsep foto tidak boleh kosong.");
        }
        if (requireId && konsep.getIdKonsep() <= 0) {
            throw new IllegalArgumentException("ID konsep foto tidak valid.");
        }
        if (konsep.getNamaKonsep() == null || konsep.getNamaKonsep().isBlank()) {
            throw new IllegalArgumentException("Nama konsep wajib diisi.");
        }
    }

    private KonsepFoto mapRow(ResultSet rs) throws SQLException {
        KonsepFoto konsep = new KonsepFoto();
        konsep.setIdKonsep(rs.getInt("id_konsep"));
        konsep.setNamaKonsep(rs.getString("nama_konsep"));
        konsep.setDeskripsi(rs.getString("deskripsi"));
        konsep.setGambarPath(rs.getString("gambar_path"));
        konsep.setActive(rs.getBoolean("is_active"));
        Timestamp created = rs.getTimestamp("created_at");
        Timestamp updated = rs.getTimestamp("updated_at");
        konsep.setCreatedAt(created != null ? created.toLocalDateTime() : null);
        konsep.setUpdatedAt(updated != null ? updated.toLocalDateTime() : null);
        return konsep;
    }
}

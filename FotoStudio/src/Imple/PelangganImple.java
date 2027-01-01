package Imple;

import Entity.Pelanggan;
import Interface.PelangganInterface;
import Koneksi.Koneksi;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Implementasi JDBC untuk operasi tabel {@code pelanggan}.
 */
public class PelangganImple implements PelangganInterface {

    private static final String SELECT_BASE =
            "SELECT id_pelanggan, nama_lengkap, no_hp, email, catatan, created_at, updated_at "
            + "FROM pelanggan";

    @Override
    public List<Pelanggan> findAll() throws SQLException {
        String sql = SELECT_BASE + " ORDER BY nama_lengkap ASC, id_pelanggan ASC";
        List<Pelanggan> list = new ArrayList<>();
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
    public Optional<Pelanggan> findById(int idPelanggan) throws SQLException {
        if (idPelanggan <= 0) {
            return Optional.empty();
        }
        String sql = SELECT_BASE + " WHERE id_pelanggan = ?";
        try (Connection conn = Koneksi.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idPelanggan);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRow(rs));
                }
            }
        }
        return Optional.empty();
    }

    @Override
    public Optional<Pelanggan> findByNoHp(String noHp) throws SQLException {
        String normalized = normalizeNoHp(noHp);
        if (normalized == null) {
            return Optional.empty();
        }
        String sql = SELECT_BASE + " WHERE no_hp = ?";
        try (Connection conn = Koneksi.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, normalized);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRow(rs));
                }
            }
        }
        return Optional.empty();
    }

    @Override
    public List<Pelanggan> search(String keyword) throws SQLException {
        if (keyword == null || keyword.isBlank()) {
            return findAll();
        }
        String trimmed = keyword.trim();
        String textPattern = "%" + trimmed + "%";
        // Jika kata kunci menyerupai nomor HP (mis. +62 812 / 0812-3456), normalisasi juga untuk pencarian no_hp.
        String phoneQuery = normalizePhoneFragment(trimmed);
        String phonePattern = "%" + (phoneQuery != null ? phoneQuery : trimmed) + "%";

        String sql = SELECT_BASE
                + " WHERE nama_lengkap LIKE ? OR no_hp LIKE ? OR COALESCE(email, '') LIKE ?"
                + " ORDER BY nama_lengkap ASC, id_pelanggan ASC";
        List<Pelanggan> list = new ArrayList<>();
        try (Connection conn = Koneksi.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, textPattern);
            ps.setString(2, phonePattern);
            ps.setString(3, textPattern);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
        }
        return list;
    }

    @Override
    public Pelanggan insert(Pelanggan pelanggan) throws SQLException {
        String normalizedPhone = prepareAndValidate(pelanggan, false);
        String sql = "INSERT INTO pelanggan (nama_lengkap, no_hp, email, catatan) VALUES (?, ?, ?, ?)";
        try (Connection conn = Koneksi.getConnection()) {
            if (isNoHpExists(conn, normalizedPhone, 0)) {
                throw new SQLException("Nomor HP '" + normalizedPhone + "' sudah terdaftar.");
            }
            try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                bindFields(ps, pelanggan);
                ps.executeUpdate();
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (keys.next()) {
                        pelanggan.setIdPelanggan(keys.getInt(1));
                    }
                }
                return pelanggan;
            }
        } catch (SQLIntegrityConstraintViolationException ex) {
            throw new SQLException("Nomor HP '" + normalizedPhone + "' sudah terdaftar.", ex);
        }
    }

    @Override
    public boolean update(Pelanggan pelanggan) throws SQLException {
        String normalizedPhone = prepareAndValidate(pelanggan, true);
        String sql = "UPDATE pelanggan SET nama_lengkap = ?, no_hp = ?, email = ?, catatan = ? "
                + "WHERE id_pelanggan = ?";
        try (Connection conn = Koneksi.getConnection()) {
            if (isNoHpExists(conn, normalizedPhone, pelanggan.getIdPelanggan())) {
                throw new SQLException("Nomor HP '" + normalizedPhone + "' sudah digunakan pelanggan lain.");
            }
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                bindFields(ps, pelanggan);
                ps.setInt(5, pelanggan.getIdPelanggan());
                return ps.executeUpdate() > 0;
            }
        } catch (SQLIntegrityConstraintViolationException ex) {
            throw new SQLException("Nomor HP '" + normalizedPhone + "' sudah digunakan pelanggan lain.", ex);
        }
    }

    @Override
    public boolean delete(int idPelanggan) throws SQLException {
        if (idPelanggan <= 0) {
            throw new IllegalArgumentException("ID pelanggan tidak valid.");
        }
        String sql = "DELETE FROM pelanggan WHERE id_pelanggan = ?";
        try (Connection conn = Koneksi.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idPelanggan);
            return ps.executeUpdate() > 0;
        } catch (SQLIntegrityConstraintViolationException ex) {
            throw new SQLException("Data pelanggan tidak dapat dihapus karena masih memiliki riwayat booking.", ex);
        }
    }

    /**
     * Normalisasi nomor HP:
     * 1. Hilangkan spasi, tanda hubung, titik, dan tanda kurung.
     * 2. Ubah awalan "+62" atau "62" menjadi "0".
     *
     * Contoh:
     * - "0812 3456 7890"     -> "081234567890"
     * - "+62 812-3456-7890"  -> "081234567890"
     * - "6281234567890"      -> "081234567890"
     * - "(+62) 812.3456.789" -> "08123456789"
     */
    public static String normalizeNoHp(String rawNoHp) {
        if (rawNoHp == null) {
            return null;
        }
        String cleaned = rawNoHp.replaceAll("[\\s\\-.()]+", "").trim();
        if (cleaned.isEmpty()) {
            return null;
        }
        if (cleaned.startsWith("+62")) {
            cleaned = "0" + cleaned.substring(3);
        } else if (cleaned.startsWith("62")) {
            cleaned = "0" + cleaned.substring(2);
        }
        return cleaned;
    }

    /**
     * Mencari pelanggan berdasarkan nomor HP ter-normalisasi di dalam transaksi aktif (FOR UPDATE).
     */
    public Optional<Pelanggan> findByNoHpForUpdate(Connection conn, String noHp) throws SQLException {
        String normalized = normalizeNoHp(noHp);
        if (normalized == null) {
            return Optional.empty();
        }
        String sql = SELECT_BASE + " WHERE no_hp = ? FOR UPDATE";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, normalized);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRow(rs));
                }
            }
        }
        return Optional.empty();
    }

    /**
     * Menyimpan pelanggan baru di dalam transaksi JDBC milik pemanggil.
     * Pemanggil bertanggung jawab atas commit/rollback/close koneksi.
     */
    public Pelanggan insert(Connection conn, Pelanggan pelanggan) throws SQLException {
        if (conn == null) {
            throw new IllegalArgumentException("Koneksi transaksi tidak boleh null.");
        }
        String normalizedPhone = prepareAndValidate(pelanggan, false);
        if (isNoHpExists(conn, normalizedPhone, 0)) {
            throw new SQLException("Nomor HP '" + normalizedPhone + "' sudah terdaftar.");
        }
        String sql = "INSERT INTO pelanggan (nama_lengkap, no_hp, email, catatan) VALUES (?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            bindFields(ps, pelanggan);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    pelanggan.setIdPelanggan(keys.getInt(1));
                }
            }
            return pelanggan;
        } catch (SQLIntegrityConstraintViolationException ex) {
            throw new SQLException("Nomor HP '" + normalizedPhone + "' sudah terdaftar.", ex);
        }
    }

    private String normalizePhoneFragment(String rawKeyword) {
        if (!rawKeyword.matches("^[+0-9(][0-9\\s\\-.()]*$")) {
            return null;
        }
        return normalizeNoHp(rawKeyword);
    }

    private boolean isNoHpExists(Connection conn, String normalizedNoHp, int excludeId) throws SQLException {
        String sql = "SELECT 1 FROM pelanggan WHERE no_hp = ? AND id_pelanggan <> ? LIMIT 1";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, normalizedNoHp);
            ps.setInt(2, excludeId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    private void bindFields(PreparedStatement ps, Pelanggan pelanggan) throws SQLException {
        ps.setString(1, pelanggan.getNamaLengkap().trim());
        ps.setString(2, pelanggan.getNoHp());
        ps.setString(3, normalizeOptional(pelanggan.getEmail()));
        ps.setString(4, normalizeOptional(pelanggan.getCatatan()));
    }

    private String normalizeOptional(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }

    private String prepareAndValidate(Pelanggan pelanggan, boolean requireId) {
        if (pelanggan == null) {
            throw new IllegalArgumentException("Data pelanggan tidak boleh kosong.");
        }
        if (requireId && pelanggan.getIdPelanggan() <= 0) {
            throw new IllegalArgumentException("ID pelanggan tidak valid.");
        }
        if (pelanggan.getNamaLengkap() == null || pelanggan.getNamaLengkap().isBlank()) {
            throw new IllegalArgumentException("Nama lengkap pelanggan wajib diisi.");
        }
        String normalizedPhone = normalizeNoHp(pelanggan.getNoHp());
        if (normalizedPhone == null) {
            throw new IllegalArgumentException("Nomor HP pelanggan wajib diisi.");
        }
        if (!normalizedPhone.matches("^0[0-9]{8,14}$")) {
            throw new IllegalArgumentException("Format nomor HP tidak valid. Gunakan awalan 0, 62, atau +62 (9-15 digit).");
        }
        pelanggan.setNoHp(normalizedPhone);
        return normalizedPhone;
    }

    private Pelanggan mapRow(ResultSet rs) throws SQLException {
        Pelanggan pelanggan = new Pelanggan();
        pelanggan.setIdPelanggan(rs.getInt("id_pelanggan"));
        pelanggan.setNamaLengkap(rs.getString("nama_lengkap"));
        pelanggan.setNoHp(rs.getString("no_hp"));
        pelanggan.setEmail(rs.getString("email"));
        pelanggan.setCatatan(rs.getString("catatan"));
        Timestamp created = rs.getTimestamp("created_at");
        Timestamp updated = rs.getTimestamp("updated_at");
        pelanggan.setCreatedAt(created != null ? created.toLocalDateTime() : null);
        pelanggan.setUpdatedAt(updated != null ? updated.toLocalDateTime() : null);
        return pelanggan;
    }
}

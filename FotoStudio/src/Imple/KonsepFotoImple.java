package Imple;

import Entity.KonsepFoto;
import Interface.KonsepFotoInterface;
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
 * Implementasi JDBC untuk operasi tabel {@code konsep_foto}.
 */
public class KonsepFotoImple implements KonsepFotoInterface {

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
    public boolean delete(int idKonsep) throws SQLException {
        if (idKonsep <= 0) {
            throw new IllegalArgumentException("ID konsep foto tidak valid.");
        }
        String sql = "DELETE FROM konsep_foto WHERE id_konsep = ?";
        try (Connection conn = Koneksi.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idKonsep);
            return ps.executeUpdate() > 0;
        }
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

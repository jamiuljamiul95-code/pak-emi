package Imple;

import Entity.Admin;
import Interface.AdminInterface;
import Koneksi.Koneksi;
import fotostudio.PasswordUtil;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDateTime;
import java.util.Optional;

/**
 * Implementasi JDBC untuk autentikasi dan pengambilan data tabel {@code admin}.
 */
public class AdminImple implements AdminInterface {

    @Override
    public Optional<Admin> authenticate(String username, String plainPassword) throws SQLException {
        if (username == null || username.isBlank() || plainPassword == null || plainPassword.isEmpty()) {
            return Optional.empty();
        }
        String trimmedUser = username.trim();
        String sql = "SELECT id_admin, username, password_hash, nama_lengkap, email, created_at, updated_at "
                + "FROM admin WHERE username = ? LIMIT 1";

        try (Connection conn = Koneksi.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, trimmedUser);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return Optional.empty();
                }
                String storedHash = rs.getString("password_hash");
                if (!PasswordUtil.verifyPassword(plainPassword, storedHash)) {
                    return Optional.empty();
                }
                Admin admin = mapAdminWithoutHash(rs);
                return Optional.of(admin);
            }
        }
    }

    @Override
    public Optional<Admin> findById(int idAdmin) throws SQLException {
        if (idAdmin <= 0) {
            return Optional.empty();
        }
        String sql = "SELECT id_admin, username, nama_lengkap, email, created_at, updated_at "
                + "FROM admin WHERE id_admin = ? LIMIT 1";
        try (Connection conn = Koneksi.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idAdmin);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapAdminWithoutHash(rs));
                }
            }
        }
        return Optional.empty();
    }

    @Override
    public void logActivity(Integer idAdmin, String aksi, String modul, String targetKode, String keterangan) {
        String sql = "INSERT INTO activity_log (id_admin, aksi, modul, target_kode, keterangan, created_at) "
                + "VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection conn = Koneksi.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            if (idAdmin != null && idAdmin > 0) {
                ps.setInt(1, idAdmin);
            } else {
                ps.setNull(1, Types.INTEGER);
            }
            ps.setString(2, aksi != null ? aksi : "AKSI");
            ps.setString(3, modul != null ? modul : "SISTEM");
            ps.setString(4, targetKode);
            ps.setString(5, keterangan);
            ps.setTimestamp(6, Timestamp.valueOf(LocalDateTime.now(Koneksi.APP_ZONE)));
            ps.executeUpdate();
        } catch (SQLException ex) {
            System.err.println("Peringatan: gagal mencatat activity_log: " + ex.getMessage());
        }
    }

    private Admin mapAdminWithoutHash(ResultSet rs) throws SQLException {
        Admin admin = new Admin();
        admin.setIdAdmin(rs.getInt("id_admin"));
        admin.setUsername(rs.getString("username"));
        admin.setPasswordHash(null); // Tidak pernah menyimpan hash di memori UI
        admin.setNamaLengkap(rs.getString("nama_lengkap"));
        admin.setEmail(rs.getString("email"));
        Timestamp created = rs.getTimestamp("created_at");
        Timestamp updated = rs.getTimestamp("updated_at");
        admin.setCreatedAt(created != null ? created.toLocalDateTime() : null);
        admin.setUpdatedAt(updated != null ? updated.toLocalDateTime() : null);
        return admin;
    }
}

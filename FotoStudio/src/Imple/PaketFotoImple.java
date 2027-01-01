package Imple;

import Entity.PaketFoto;
import Interface.PaketFotoInterface;
import Koneksi.Koneksi;
import java.math.BigDecimal;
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
 * Implementasi JDBC untuk operasi tabel {@code paket_foto}.
 */
public class PaketFotoImple implements PaketFotoInterface {

    private static final String SELECT_BASE =
            "SELECT id_paket, nama_paket, harga, durasi_menit, maks_orang, fasilitas, "
            + "deskripsi, gambar_path, is_active, created_at, updated_at FROM paket_foto";

    @Override
    public List<PaketFoto> findAll() throws SQLException {
        String sql = SELECT_BASE + " ORDER BY harga ASC, id_paket ASC";
        List<PaketFoto> list = new ArrayList<>();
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
    public List<PaketFoto> findActive() throws SQLException {
        String sql = SELECT_BASE + " WHERE is_active = 1 ORDER BY harga ASC, id_paket ASC";
        List<PaketFoto> list = new ArrayList<>();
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
    public Optional<PaketFoto> findById(int idPaket) throws SQLException {
        if (idPaket <= 0) {
            return Optional.empty();
        }
        String sql = SELECT_BASE + " WHERE id_paket = ?";
        try (Connection conn = Koneksi.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idPaket);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRow(rs));
                }
            }
        }
        return Optional.empty();
    }

    @Override
    public PaketFoto insert(PaketFoto paket) throws SQLException {
        validatePaket(paket, false);
        String sql = "INSERT INTO paket_foto "
                + "(nama_paket, harga, durasi_menit, maks_orang, fasilitas, deskripsi, gambar_path, is_active) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = Koneksi.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            bindFields(ps, paket);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    paket.setIdPaket(keys.getInt(1));
                }
            }
            return paket;
        } catch (SQLIntegrityConstraintViolationException ex) {
            throw new SQLException("Nama paket '" + paket.getNamaPaket() + "' sudah digunakan.", ex);
        }
    }

    @Override
    public boolean update(PaketFoto paket) throws SQLException {
        validatePaket(paket, true);
        String sql = "UPDATE paket_foto SET "
                + "nama_paket = ?, harga = ?, durasi_menit = ?, maks_orang = ?, "
                + "fasilitas = ?, deskripsi = ?, gambar_path = ?, is_active = ? "
                + "WHERE id_paket = ?";
        try (Connection conn = Koneksi.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            bindFields(ps, paket);
            ps.setInt(9, paket.getIdPaket());
            return ps.executeUpdate() > 0;
        } catch (SQLIntegrityConstraintViolationException ex) {
            throw new SQLException("Nama paket '" + paket.getNamaPaket() + "' sudah digunakan oleh paket lain.", ex);
        }
    }

    @Override
    public boolean setActive(int idPaket, boolean active) throws SQLException {
        if (idPaket <= 0) {
            throw new IllegalArgumentException("ID paket foto tidak valid.");
        }
        String sql = "UPDATE paket_foto SET is_active = ? WHERE id_paket = ?";
        try (Connection conn = Koneksi.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setBoolean(1, active);
            ps.setInt(2, idPaket);
            return ps.executeUpdate() > 0;
        }
    }

    @Override
    public boolean isDipakaiBooking(int idPaket) throws SQLException {
        if (idPaket <= 0) {
            return false;
        }
        String sql = "SELECT COUNT(*) AS jml FROM booking WHERE id_paket = ?";
        try (Connection conn = Koneksi.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idPaket);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getInt("jml") > 0;
            }
        }
    }

    @Override
    public boolean delete(int idPaket) throws SQLException {
        if (idPaket <= 0) {
            throw new IllegalArgumentException("ID paket tidak valid.");
        }
        try (Connection conn = Koneksi.getConnection()) {
            boolean prev = conn.getAutoCommit();
            conn.setAutoCommit(false);
            try {
                try (PreparedStatement psCek = conn.prepareStatement(
                        "SELECT COUNT(*) AS jml FROM booking WHERE id_paket = ? FOR UPDATE")) {
                    psCek.setInt(1, idPaket);
                    try (ResultSet rs = psCek.executeQuery()) {
                        if (rs.next() && rs.getInt("jml") > 0) {
                            throw new IllegalStateException(
                                    "Paket foto tidak dapat dihapus karena sudah pernah digunakan dalam booking. "
                                            + "Silakan nonaktifkan paket ini."
                            );
                        }
                    }
                }
                int affected;
                try (PreparedStatement ps = conn.prepareStatement("DELETE FROM paket_foto WHERE id_paket = ?")) {
                    ps.setInt(1, idPaket);
                    affected = ps.executeUpdate();
                }
                conn.commit();
                return affected > 0;
            } catch (RuntimeException | SQLException ex) {
                Koneksi.rollbackQuietly(conn);
                if (ex instanceof SQLIntegrityConstraintViolationException) {
                    throw new IllegalStateException(
                            "Paket foto tidak dapat dihapus karena sudah pernah digunakan dalam booking. "
                                    + "Silakan nonaktifkan paket ini.",
                            ex
                    );
                }
                throw ex;
            } finally {
                conn.setAutoCommit(prev);
            }
        }
    }

    private void bindFields(PreparedStatement ps, PaketFoto paket) throws SQLException {
        ps.setString(1, paket.getNamaPaket().trim());
        ps.setBigDecimal(2, paket.getHarga());
        ps.setInt(3, paket.getDurasiMenit());
        ps.setInt(4, paket.getMaksOrang());
        ps.setString(5, paket.getFasilitas().trim());
        ps.setString(6, paket.getDeskripsi());
        ps.setString(7, paket.getGambarPath());
        ps.setBoolean(8, paket.isActive());
    }

    private void validatePaket(PaketFoto paket, boolean requireId) {
        if (paket == null) {
            throw new IllegalArgumentException("Data paket foto tidak boleh kosong.");
        }
        if (requireId && paket.getIdPaket() <= 0) {
            throw new IllegalArgumentException("ID paket foto tidak valid.");
        }
        if (paket.getNamaPaket() == null || paket.getNamaPaket().isBlank()) {
            throw new IllegalArgumentException("Nama paket wajib diisi.");
        }
        if (paket.getHarga() == null || paket.getHarga().compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Harga paket tidak boleh negatif.");
        }
        if (paket.getDurasiMenit() <= 0) {
            throw new IllegalArgumentException("Durasi pemotretan harus lebih dari 0 menit.");
        }
        if (paket.getMaksOrang() < 1) {
            throw new IllegalArgumentException("Maksimal jumlah orang minimal 1.");
        }
        if (paket.getFasilitas() == null || paket.getFasilitas().isBlank()) {
            throw new IllegalArgumentException("Fasilitas paket wajib diisi.");
        }
    }

    private PaketFoto mapRow(ResultSet rs) throws SQLException {
        PaketFoto paket = new PaketFoto();
        paket.setIdPaket(rs.getInt("id_paket"));
        paket.setNamaPaket(rs.getString("nama_paket"));
        paket.setHarga(rs.getBigDecimal("harga"));
        paket.setDurasiMenit(rs.getInt("durasi_menit"));
        paket.setMaksOrang(rs.getInt("maks_orang"));
        paket.setFasilitas(rs.getString("fasilitas"));
        paket.setDeskripsi(rs.getString("deskripsi"));
        paket.setGambarPath(rs.getString("gambar_path"));
        paket.setActive(rs.getBoolean("is_active"));
        Timestamp created = rs.getTimestamp("created_at");
        Timestamp updated = rs.getTimestamp("updated_at");
        paket.setCreatedAt(created != null ? created.toLocalDateTime() : null);
        paket.setUpdatedAt(updated != null ? updated.toLocalDateTime() : null);
        return paket;
    }
}

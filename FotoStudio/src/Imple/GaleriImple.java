package Imple;

import Entity.Galeri;
import Interface.GaleriInterface;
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
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

/**
 * Implementasi JDBC untuk tabel {@code galeri} dengan penyimpanan file gambar berbasis path
 * pada folder {@code uploads/galeri/}.
 */
public class GaleriImple implements GaleriInterface {

    private static final long MAX_GAMBAR_BYTES = 5L * 1024L * 1024L;

    private static final String SELECT_JOIN_BASE =
            "SELECT g.id_galeri, g.judul, g.kategori, g.deskripsi, g.gambar_path, "
            + "g.id_paket, g.id_konsep, g.created_at, "
            + "pf.nama_paket, kf.nama_konsep "
            + "FROM galeri g "
            + "LEFT JOIN paket_foto pf ON pf.id_paket = g.id_paket "
            + "LEFT JOIN konsep_foto kf ON kf.id_konsep = g.id_konsep ";

    @Override
    public List<GaleriItem> findAll(String keyword, String kategori) throws SQLException {
        String kw = keyword != null ? keyword.trim() : "";
        String kat = kategori != null ? kategori.trim() : "";
        boolean hasKw = !kw.isEmpty();
        boolean hasKat = !kat.isEmpty() && !"Semua Kategori".equalsIgnoreCase(kat);

        StringBuilder sql = new StringBuilder(SELECT_JOIN_BASE);
        List<String> where = new ArrayList<>();
        if (hasKw) {
            where.add("(g.judul LIKE ? OR g.kategori LIKE ? OR COALESCE(g.deskripsi, '') LIKE ?)");
        }
        if (hasKat) {
            where.add("g.kategori = ?");
        }
        if (!where.isEmpty()) {
            sql.append("WHERE ").append(String.join(" AND ", where)).append(" ");
        }
        sql.append("ORDER BY g.created_at DESC, g.id_galeri DESC");

        List<GaleriItem> list = new ArrayList<>();
        try (Connection conn = Koneksi.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            int idx = 1;
            if (hasKw) {
                String pattern = "%" + kw + "%";
                ps.setString(idx++, pattern);
                ps.setString(idx++, pattern);
                ps.setString(idx++, pattern);
            }
            if (hasKat) {
                ps.setString(idx, kat);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
        }
        return list;
    }

    @Override
    public List<String> getDaftarKategori() throws SQLException {
        String sql = "SELECT DISTINCT kategori FROM galeri "
                + "WHERE kategori IS NOT NULL AND TRIM(kategori) <> '' "
                + "ORDER BY kategori ASC";
        List<String> list = new ArrayList<>();
        try (Connection conn = Koneksi.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(rs.getString("kategori"));
            }
        }
        return list;
    }

    @Override
    public Optional<GaleriItem> findById(int idGaleri) throws SQLException {
        if (idGaleri <= 0) {
            return Optional.empty();
        }
        String sql = SELECT_JOIN_BASE + "WHERE g.id_galeri = ?";
        try (Connection conn = Koneksi.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idGaleri);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRow(rs));
                }
            }
        }
        return Optional.empty();
    }

    @Override
    public Galeri insert(Galeri galeri) throws SQLException {
        validateGaleri(galeri, false);
        String sql = "INSERT INTO galeri (judul, kategori, deskripsi, gambar_path, id_paket, id_konsep) "
                + "VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection conn = Koneksi.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            bindFields(ps, galeri);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    galeri.setIdGaleri(keys.getInt(1));
                }
            }
            return galeri;
        }
    }

    @Override
    public boolean update(Galeri galeri) throws SQLException {
        validateGaleri(galeri, true);
        String sql = "UPDATE galeri SET judul = ?, kategori = ?, deskripsi = ?, "
                + "gambar_path = ?, id_paket = ?, id_konsep = ? WHERE id_galeri = ?";
        try (Connection conn = Koneksi.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            bindFields(ps, galeri);
            ps.setInt(7, galeri.getIdGaleri());
            return ps.executeUpdate() > 0;
        }
    }

    @Override
    public boolean delete(int idGaleri) throws SQLException {
        if (idGaleri <= 0) {
            throw new IllegalArgumentException("ID foto galeri tidak valid.");
        }
        String gambarPath = null;
        boolean masihDipakai = false;
        int affected;

        try (Connection conn = Koneksi.getConnection()) {
            boolean prev = conn.getAutoCommit();
            conn.setAutoCommit(false);
            try {
                try (PreparedStatement ps = conn.prepareStatement(
                        "SELECT gambar_path FROM galeri WHERE id_galeri = ? FOR UPDATE")) {
                    ps.setInt(1, idGaleri);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            conn.rollback();
                            return false;
                        }
                        gambarPath = rs.getString("gambar_path");
                    }
                }
                try (PreparedStatement ps = conn.prepareStatement("DELETE FROM galeri WHERE id_galeri = ?")) {
                    ps.setInt(1, idGaleri);
                    affected = ps.executeUpdate();
                }
                if (gambarPath != null && !gambarPath.isBlank()) {
                    try (PreparedStatement ps = conn.prepareStatement(
                            "SELECT COUNT(*) AS jml FROM galeri WHERE gambar_path = ?")) {
                        ps.setString(1, gambarPath);
                        try (ResultSet rs = ps.executeQuery()) {
                            masihDipakai = rs.next() && rs.getInt("jml") > 0;
                        }
                    }
                }
                conn.commit();
            } catch (RuntimeException | SQLException ex) {
                Koneksi.rollbackQuietly(conn);
                throw ex;
            } finally {
                conn.setAutoCommit(prev);
            }
        }

        // Hapus file fisik HANYA jika berada di dalam uploads/galeri/ dan tidak dipakai baris lain.
        // File demonstrasi di assets/demo/ tidak pernah dihapus otomatis.
        if (affected > 0 && !masihDipakai && gambarPath != null && gambarPath.startsWith("uploads/galeri/")) {
            hapusFileUploadAman(gambarPath);
        }
        return affected > 0;
    }

    /**
     * Memvalidasi dan mengunggah gambar galeri ke {@code uploads/galeri/} dengan nama UUID unik.
     * Hanya menerima file JPG/JPEG/PNG maksimal 5 MB yang lolos validasi magic bytes.
     *
     * @return path relatif {@code uploads/galeri/<nama-unik>.<ext>}.
     */
    public static String simpanGambarGaleri(File sourceFile) throws IOException {
        if (sourceFile == null || !sourceFile.exists() || !sourceFile.isFile()) {
            throw new IllegalArgumentException("File gambar tidak ditemukan.");
        }
        Path sourcePath = sourceFile.toPath();
        long size = Files.size(sourcePath);
        if (size <= 0) {
            throw new IllegalArgumentException("File gambar kosong dan tidak dapat diunggah.");
        }
        if (size > MAX_GAMBAR_BYTES) {
            throw new IllegalArgumentException("Ukuran file gambar maksimal 5 MB.");
        }

        String name = sourceFile.getName();
        int dot = name.lastIndexOf('.');
        String ext = (dot >= 0 && dot < name.length() - 1)
                ? name.substring(dot + 1).toLowerCase(Locale.ROOT)
                : "";
        if (!ext.equals("jpg") && !ext.equals("jpeg") && !ext.equals("png")) {
            throw new IllegalArgumentException("Format gambar galeri harus JPG, JPEG, atau PNG.");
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
                    "Isi file tidak valid atau tidak sesuai format " + ext.toUpperCase(Locale.ROOT) + "."
            );
        }

        Path galeriDir = resolveGaleriDir();
        Files.createDirectories(galeriDir);

        String uniqueName = "galeri-" + UUID.randomUUID() + "." + ext;
        Path target = galeriDir.resolve(uniqueName).normalize();
        if (!target.startsWith(galeriDir)) {
            throw new SecurityException("Lokasi penyimpanan file galeri tidak valid.");
        }
        Files.copy(sourcePath, target, StandardCopyOption.REPLACE_EXISTING);
        return "uploads/galeri/" + uniqueName;
    }

    /** Menentukan path file fisik di disk dari path relatif database. */
    public static Path resolveExistingFilePath(String relativePath) {
        if (relativePath == null || relativePath.isBlank()) {
            return null;
        }
        Path direct = Path.of(relativePath);
        if (Files.isRegularFile(direct)) {
            return direct;
        }
        Path nested = Path.of("FotoStudio", relativePath);
        if (Files.isRegularFile(nested)) {
            return nested;
        }
        return direct;
    }

    private static Path resolveGaleriDir() {
        Path baseDir = Path.of("").toAbsolutePath().normalize();
        if (Files.isDirectory(baseDir.resolve("FotoStudio").resolve("src"))) {
            baseDir = baseDir.resolve("FotoStudio");
        }
        return baseDir.resolve("uploads").resolve("galeri").normalize();
    }

    private static void hapusFileUploadAman(String relativePath) {
        try {
            Path galeriDir = resolveGaleriDir();
            String fileName = relativePath.substring("uploads/galeri/".length());
            Path target = galeriDir.resolve(fileName).normalize();
            if (target.startsWith(galeriDir) && Files.isRegularFile(target)) {
                Files.deleteIfExists(target);
            }
        } catch (IOException ignored) {
            // Jangan gagal menghapus metadata DB bila pembersihan file lokal terkendala OS
        }
    }

    private void bindFields(PreparedStatement ps, Galeri g) throws SQLException {
        ps.setString(1, g.getJudul().trim());
        String kategori = (g.getKategori() == null || g.getKategori().isBlank()) ? "Umum" : g.getKategori().trim();
        ps.setString(2, kategori);
        String deskripsi = (g.getDeskripsi() == null || g.getDeskripsi().isBlank()) ? null : g.getDeskripsi().trim();
        if (deskripsi != null) {
            ps.setString(3, deskripsi);
        } else {
            ps.setNull(3, Types.VARCHAR);
        }
        ps.setString(4, g.getGambarPath().trim());
        if (g.getIdPaket() != null && g.getIdPaket() > 0) {
            ps.setInt(5, g.getIdPaket());
        } else {
            ps.setNull(5, Types.INTEGER);
        }
        if (g.getIdKonsep() != null && g.getIdKonsep() > 0) {
            ps.setInt(6, g.getIdKonsep());
        } else {
            ps.setNull(6, Types.INTEGER);
        }
    }

    private void validateGaleri(Galeri g, boolean requireId) {
        if (g == null) {
            throw new IllegalArgumentException("Data foto galeri tidak boleh kosong.");
        }
        if (requireId && g.getIdGaleri() <= 0) {
            throw new IllegalArgumentException("ID foto galeri tidak valid.");
        }
        if (g.getJudul() == null || g.getJudul().isBlank()) {
            throw new IllegalArgumentException("Judul foto wajib diisi.");
        }
        if (g.getGambarPath() == null || g.getGambarPath().isBlank()) {
            throw new IllegalArgumentException("Gambar foto wajib dipilih atau diunggah.");
        }
    }

    private GaleriItem mapRow(ResultSet rs) throws SQLException {
        Galeri g = new Galeri();
        g.setIdGaleri(rs.getInt("id_galeri"));
        g.setJudul(rs.getString("judul"));
        g.setKategori(rs.getString("kategori"));
        g.setDeskripsi(rs.getString("deskripsi"));
        g.setGambarPath(rs.getString("gambar_path"));
        int idPaket = rs.getInt("id_paket");
        g.setIdPaket(rs.wasNull() ? null : idPaket);
        int idKonsep = rs.getInt("id_konsep");
        g.setIdKonsep(rs.wasNull() ? null : idKonsep);
        Timestamp created = rs.getTimestamp("created_at");
        g.setCreatedAt(created != null ? created.toLocalDateTime() : null);
        return new GaleriItem(g, rs.getString("nama_paket"), rs.getString("nama_konsep"));
    }
}

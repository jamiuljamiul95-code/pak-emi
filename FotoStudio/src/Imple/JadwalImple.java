package Imple;

import Entity.Jadwal;
import Entity.Jadwal.StatusSlot;
import Interface.JadwalInterface;
import Koneksi.Koneksi;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.sql.Statement;
import java.sql.Time;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Implementasi JDBC untuk operasi tabel {@code jadwal}.
 * Menggunakan transaksi database dan row-level locking ({@code FOR UPDATE})
 * untuk mencegah overlap dan pemakaian ulang slot yang sudah dipesan.
 */
public class JadwalImple implements JadwalInterface {

    private static final String SELECT_BASE =
            "SELECT id_jadwal, tanggal, jam_mulai, jam_selesai, status_slot, id_booking, keterangan, updated_at "
            + "FROM jadwal";

    @Override
    public List<Jadwal> findAll() throws SQLException {
        String sql = SELECT_BASE + " ORDER BY tanggal ASC, jam_mulai ASC";
        List<Jadwal> list = new ArrayList<>();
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
    public List<Jadwal> findByTanggal(LocalDate tanggal) throws SQLException {
        if (tanggal == null) {
            throw new IllegalArgumentException("Tanggal tidak boleh kosong.");
        }
        String sql = SELECT_BASE + " WHERE tanggal = ? ORDER BY jam_mulai ASC";
        List<Jadwal> list = new ArrayList<>();
        try (Connection conn = Koneksi.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setDate(1, Date.valueOf(tanggal));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
        }
        return list;
    }

    @Override
    public Optional<Jadwal> findById(int idJadwal) throws SQLException {
        if (idJadwal <= 0) {
            return Optional.empty();
        }
        String sql = SELECT_BASE + " WHERE id_jadwal = ?";
        try (Connection conn = Koneksi.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idJadwal);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRow(rs));
                }
            }
        }
        return Optional.empty();
    }

    @Override
    public boolean isSlotAvailable(LocalDate tanggal, LocalTime jamMulai, LocalTime jamSelesai) throws SQLException {
        validateRentangWaktu(tanggal, jamMulai, jamSelesai);
        String sql = "SELECT COUNT(*) FROM jadwal "
                + "WHERE tanggal = ? "
                + "AND jam_mulai < ? AND jam_selesai > ? "
                + "AND (status_slot IN ('DIBOOKING', 'DITUTUP') OR id_booking IS NOT NULL)";
        try (Connection conn = Koneksi.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setDate(1, Date.valueOf(tanggal));
            ps.setTime(2, Time.valueOf(jamSelesai));
            ps.setTime(3, Time.valueOf(jamMulai));
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1) == 0;
                }
            }
        }
        return true;
    }

    @Override
    public boolean isSlotAvailable(Connection conn, LocalDate tanggal, LocalTime jamMulai,
                                   LocalTime jamSelesai, int excludeIdJadwal) throws SQLException {
        if (conn == null) {
            throw new IllegalArgumentException("Koneksi transaksi tidak boleh null.");
        }
        validateRentangWaktu(tanggal, jamMulai, jamSelesai);
        String sql = "SELECT id_jadwal FROM jadwal "
                + "WHERE tanggal = ? "
                + "AND jam_mulai < ? AND jam_selesai > ? "
                + "AND id_jadwal <> ? "
                + "AND (status_slot IN ('DIBOOKING', 'DITUTUP') OR id_booking IS NOT NULL) "
                + "FOR UPDATE";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setDate(1, Date.valueOf(tanggal));
            ps.setTime(2, Time.valueOf(jamSelesai));
            ps.setTime(3, Time.valueOf(jamMulai));
            ps.setInt(4, excludeIdJadwal);
            try (ResultSet rs = ps.executeQuery()) {
                return !rs.next();
            }
        }
    }

    @Override
    public Jadwal insert(Jadwal jadwal) throws SQLException {
        validateJadwal(jadwal, false);
        try (Connection conn = Koneksi.getConnection()) {
            boolean previousAutoCommit = conn.getAutoCommit();
            conn.setAutoCommit(false);
            try {
                if (hasAnyOverlapForUpdate(conn, jadwal.getTanggal(), jadwal.getJamMulai(), jadwal.getJamSelesai(), 0)) {
                    throw new SQLException("Slot jadwal bertabrakan (overlap) dengan jadwal lain pada tanggal tersebut.");
                }
                Jadwal saved = insertInternal(conn, jadwal);
                conn.commit();
                return saved;
            } catch (SQLException ex) {
                Koneksi.rollbackQuietly(conn);
                throw ex;
            } finally {
                conn.setAutoCommit(previousAutoCommit);
            }
        }
    }

    @Override
    public boolean update(Jadwal jadwal) throws SQLException {
        validateJadwal(jadwal, true);
        try (Connection conn = Koneksi.getConnection()) {
            boolean previousAutoCommit = conn.getAutoCommit();
            conn.setAutoCommit(false);
            try {
                Optional<Jadwal> existingOpt = findByIdForUpdate(conn, jadwal.getIdJadwal());
                if (existingOpt.isEmpty()) {
                    conn.rollback();
                    return false;
                }
                Jadwal existing = existingOpt.get();
                // Slot yang sudah dipesan tidak boleh dipakai ulang atau diubah ke booking lain secara langsung.
                if (isBooked(existing)) {
                    boolean changingIdentity =
                            !existing.getTanggal().equals(jadwal.getTanggal())
                            || !existing.getJamMulai().equals(jadwal.getJamMulai())
                            || !existing.getJamSelesai().equals(jadwal.getJamSelesai())
                            || jadwal.getStatusSlot() != StatusSlot.DIBOOKING
                            || !sameBookingId(existing.getIdBooking(), jadwal.getIdBooking());
                    if (changingIdentity) {
                        throw new SQLException(
                            "Slot yang sudah dipesan tidak dapat diubah waktu, status, atau booking-nya secara langsung. "
                            + "Gunakan proses pembatalan booking terlebih dahulu."
                        );
                    }
                }
                if (hasAnyOverlapForUpdate(conn, jadwal.getTanggal(), jadwal.getJamMulai(),
                        jadwal.getJamSelesai(), jadwal.getIdJadwal())) {
                    throw new SQLException("Perubahan slot bertabrakan (overlap) dengan jadwal lain.");
                }
                String sql = "UPDATE jadwal SET tanggal = ?, jam_mulai = ?, jam_selesai = ?, "
                        + "status_slot = ?, id_booking = ?, keterangan = ? WHERE id_jadwal = ?";
                int updated;
                try (PreparedStatement ps = conn.prepareStatement(sql)) {
                    bindFields(ps, jadwal);
                    ps.setInt(7, jadwal.getIdJadwal());
                    updated = ps.executeUpdate();
                } catch (SQLIntegrityConstraintViolationException ex) {
                    throw new SQLException("Slot jadwal pada tanggal dan jam mulai tersebut sudah ada.", ex);
                }
                conn.commit();
                return updated > 0;
            } catch (SQLException ex) {
                Koneksi.rollbackQuietly(conn);
                throw ex;
            } finally {
                conn.setAutoCommit(previousAutoCommit);
            }
        }
    }

    @Override
    public boolean delete(int idJadwal) throws SQLException {
        if (idJadwal <= 0) {
            throw new IllegalArgumentException("ID jadwal tidak valid.");
        }
        try (Connection conn = Koneksi.getConnection()) {
            boolean previousAutoCommit = conn.getAutoCommit();
            conn.setAutoCommit(false);
            try {
                Optional<Jadwal> existingOpt = findByIdForUpdate(conn, idJadwal);
                if (existingOpt.isEmpty()) {
                    conn.rollback();
                    return false;
                }
                if (isBooked(existingOpt.get())) {
                    throw new SQLException(
                        "Slot jadwal yang sudah dipesan tidak dapat dihapus. Batalkan booking terkait terlebih dahulu."
                    );
                }
                String sql = "DELETE FROM jadwal WHERE id_jadwal = ?";
                int deleted;
                try (PreparedStatement ps = conn.prepareStatement(sql)) {
                    ps.setInt(1, idJadwal);
                    deleted = ps.executeUpdate();
                }
                conn.commit();
                return deleted > 0;
            } catch (SQLException ex) {
                Koneksi.rollbackQuietly(conn);
                throw ex;
            } finally {
                conn.setAutoCommit(previousAutoCommit);
            }
        }
    }

    @Override
    public Jadwal reservasiSlot(Connection conn, LocalDate tanggal, LocalTime jamMulai,
                                LocalTime jamSelesai, int idBooking, String keterangan) throws SQLException {
        if (conn == null) {
            throw new IllegalArgumentException("Koneksi transaksi tidak boleh null.");
        }
        if (idBooking <= 0) {
            throw new IllegalArgumentException("ID booking tidak valid.");
        }
        validateRentangWaktu(tanggal, jamMulai, jamSelesai);

        // Kunci seluruh slot yang beririsan untuk mencegah double booking saat akses bersamaan.
        List<Jadwal> overlapping = findOverlappingForUpdate(conn, tanggal, jamMulai, jamSelesai);
        Jadwal exactAvailableSlot = null;

        for (Jadwal slot : overlapping) {
            if (isBooked(slot) || slot.getStatusSlot() == StatusSlot.DITUTUP) {
                throw new SQLException("Slot waktu " + tanggal + " " + jamMulai + "-" + jamSelesai
                        + " sudah dipesan atau sedang ditutup.");
            }
            boolean exactMatch = slot.getJamMulai().equals(jamMulai) && slot.getJamSelesai().equals(jamSelesai);
            if (exactMatch && slot.getStatusSlot() == StatusSlot.TERSEDIA && slot.getIdBooking() == null) {
                exactAvailableSlot = slot;
            } else {
                throw new SQLException("Slot waktu bertabrakan dengan slot jadwal lain yang sudah terdaftar.");
            }
        }

        if (exactAvailableSlot != null) {
            String sql = "UPDATE jadwal SET status_slot = ?, id_booking = ?, keterangan = ? "
                    + "WHERE id_jadwal = ? AND status_slot = 'TERSEDIA' AND id_booking IS NULL";
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, StatusSlot.DIBOOKING.name());
                ps.setInt(2, idBooking);
                ps.setString(3, keterangan);
                ps.setInt(4, exactAvailableSlot.getIdJadwal());
                if (ps.executeUpdate() == 0) {
                    throw new SQLException("Slot jadwal baru saja digunakan oleh pemesanan lain.");
                }
            }
            exactAvailableSlot.setStatusSlot(StatusSlot.DIBOOKING);
            exactAvailableSlot.setIdBooking(idBooking);
            exactAvailableSlot.setKeterangan(keterangan);
            return exactAvailableSlot;
        }

        Jadwal baru = new Jadwal();
        baru.setTanggal(tanggal);
        baru.setJamMulai(jamMulai);
        baru.setJamSelesai(jamSelesai);
        baru.setStatusSlot(StatusSlot.DIBOOKING);
        baru.setIdBooking(idBooking);
        baru.setKeterangan(keterangan);
        return insertInternal(conn, baru);
    }

    @Override
    public boolean lepasSlotDariBooking(Connection conn, int idBooking) throws SQLException {
        if (conn == null) {
            throw new IllegalArgumentException("Koneksi transaksi tidak boleh null.");
        }
        if (idBooking <= 0) {
            throw new IllegalArgumentException("ID booking tidak valid.");
        }
        String sql = "UPDATE jadwal SET status_slot = 'TERSEDIA', id_booking = NULL, "
                + "keterangan = 'Slot dibuka kembali setelah pembatalan booking' "
                + "WHERE id_booking = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idBooking);
            return ps.executeUpdate() > 0;
        }
    }

    @Override
    public Jadwal tutupSlot(LocalDate tanggal, LocalTime jamMulai, LocalTime jamSelesai, String keterangan)
            throws SQLException {
        validateRentangWaktu(tanggal, jamMulai, jamSelesai);
        try (Connection conn = Koneksi.getConnection()) {
            boolean previousAutoCommit = conn.getAutoCommit();
            conn.setAutoCommit(false);
            try {
                List<Jadwal> overlapping = findOverlappingForUpdate(conn, tanggal, jamMulai, jamSelesai);
                Jadwal exactAvailableSlot = null;
                for (Jadwal slot : overlapping) {
                    if (isBooked(slot)) {
                        throw new SQLException("Tidak dapat menutup slot karena sudah dipesan pelanggan.");
                    }
                    if (slot.getStatusSlot() == StatusSlot.DITUTUP) {
                        throw new SQLException("Slot pada rentang waktu tersebut sudah dalam keadaan ditutup.");
                    }
                    if (slot.getJamMulai().equals(jamMulai) && slot.getJamSelesai().equals(jamSelesai)) {
                        exactAvailableSlot = slot;
                    } else {
                        throw new SQLException("Rentang waktu yang akan ditutup bertabrakan dengan slot lain.");
                    }
                }

                String ket = (keterangan == null || keterangan.isBlank()) ? "Ditutup oleh admin" : keterangan.trim();
                Jadwal result;
                if (exactAvailableSlot != null) {
                    String sql = "UPDATE jadwal SET status_slot = 'DITUTUP', keterangan = ? WHERE id_jadwal = ?";
                    try (PreparedStatement ps = conn.prepareStatement(sql)) {
                        ps.setString(1, ket);
                        ps.setInt(2, exactAvailableSlot.getIdJadwal());
                        ps.executeUpdate();
                    }
                    exactAvailableSlot.setStatusSlot(StatusSlot.DITUTUP);
                    exactAvailableSlot.setKeterangan(ket);
                    result = exactAvailableSlot;
                } else {
                    Jadwal baru = new Jadwal();
                    baru.setTanggal(tanggal);
                    baru.setJamMulai(jamMulai);
                    baru.setJamSelesai(jamSelesai);
                    baru.setStatusSlot(StatusSlot.DITUTUP);
                    baru.setIdBooking(null);
                    baru.setKeterangan(ket);
                    result = insertInternal(conn, baru);
                }
                conn.commit();
                return result;
            } catch (SQLException ex) {
                Koneksi.rollbackQuietly(conn);
                throw ex;
            } finally {
                conn.setAutoCommit(previousAutoCommit);
            }
        }
    }

    @Override
    public boolean bukaKembaliSlot(int idJadwal) throws SQLException {
        if (idJadwal <= 0) {
            throw new IllegalArgumentException("ID jadwal tidak valid.");
        }
        try (Connection conn = Koneksi.getConnection()) {
            boolean previousAutoCommit = conn.getAutoCommit();
            conn.setAutoCommit(false);
            try {
                Optional<Jadwal> existingOpt = findByIdForUpdate(conn, idJadwal);
                if (existingOpt.isEmpty()) {
                    conn.rollback();
                    return false;
                }
                Jadwal existing = existingOpt.get();
                if (isBooked(existing)) {
                    throw new SQLException(
                        "Slot yang sudah dipesan tidak dapat dibuka kembali secara manual. "
                        + "Gunakan fitur pembatalan booking."
                    );
                }
                String sql = "UPDATE jadwal SET status_slot = 'TERSEDIA', keterangan = 'Dibuka kembali oleh admin' "
                        + "WHERE id_jadwal = ? AND status_slot = 'DITUTUP' AND id_booking IS NULL";
                int updated;
                try (PreparedStatement ps = conn.prepareStatement(sql)) {
                    ps.setInt(1, idJadwal);
                    updated = ps.executeUpdate();
                }
                conn.commit();
                return updated > 0;
            } catch (SQLException ex) {
                Koneksi.rollbackQuietly(conn);
                throw ex;
            } finally {
                conn.setAutoCommit(previousAutoCommit);
            }
        }
    }

    @Override
    public List<JadwalSlotAdminItem> getDaftarJadwalOperasionalAdmin(LocalDate tanggal) throws SQLException {
        if (tanggal == null) {
            throw new IllegalArgumentException("Tanggal jadwal wajib dipilih.");
        }

        LocalTime jamBuka = LocalTime.of(9, 0);
        LocalTime jamTutup = LocalTime.of(17, 0);
        int durasiMenit = 60;

        String sqlCfg = "SELECT kunci, nilai FROM pengaturan "
                + "WHERE kunci IN ('jam_buka', 'jam_tutup', 'durasi_sesi_menit')";
        String sqlRows = "SELECT j.id_jadwal, j.tanggal, j.jam_mulai, j.jam_selesai, j.status_slot, "
                + "j.id_booking, j.keterangan, "
                + "b.kode_booking, b.status_booking, p.nama_lengkap AS nama_pelanggan "
                + "FROM jadwal j "
                + "LEFT JOIN booking b ON b.id_booking = j.id_booking "
                + "LEFT JOIN pelanggan p ON p.id_pelanggan = b.id_pelanggan "
                + "WHERE j.tanggal = ? "
                + "ORDER BY j.jam_mulai ASC, j.id_jadwal ASC";

        Map<LocalTime, JadwalSlotAdminItem> dbByStart = new LinkedHashMap<>();
        try (Connection conn = Koneksi.getConnection()) {
            Map<String, String> cfg = new HashMap<>();
            try (PreparedStatement ps = conn.prepareStatement(sqlCfg);
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    cfg.put(rs.getString("kunci"), rs.getString("nilai"));
                }
            }
            jamBuka = parseLocalTime(cfg.get("jam_buka"), jamBuka);
            jamTutup = parseLocalTime(cfg.get("jam_tutup"), jamTutup);
            durasiMenit = parsePositiveInt(cfg.get("durasi_sesi_menit"), durasiMenit);

            try (PreparedStatement ps = conn.prepareStatement(sqlRows)) {
                ps.setDate(1, Date.valueOf(tanggal));
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        Time tMulai = rs.getTime("jam_mulai");
                        Time tSelesai = rs.getTime("jam_selesai");
                        LocalTime mulai = tMulai != null ? tMulai.toLocalTime() : null;
                        LocalTime selesai = tSelesai != null ? tSelesai.toLocalTime() : null;
                        int idBookingRaw = rs.getInt("id_booking");
                        Integer idBooking = rs.wasNull() ? null : idBookingRaw;
                        JadwalSlotAdminItem item = new JadwalSlotAdminItem(
                                rs.getInt("id_jadwal"),
                                tanggal,
                                mulai,
                                selesai,
                                StatusSlot.valueOf(rs.getString("status_slot")),
                                idBooking,
                                rs.getString("kode_booking"),
                                rs.getString("nama_pelanggan"),
                                rs.getString("status_booking"),
                                rs.getString("keterangan")
                        );
                        if (mulai != null) {
                            dbByStart.put(mulai, item);
                        }
                    }
                }
            }
        }

        List<JadwalSlotAdminItem> result = new ArrayList<>();
        LocalTime cursor = jamBuka;
        while (!cursor.plusMinutes(durasiMenit).isAfter(jamTutup)) {
            LocalTime slotEnd = cursor.plusMinutes(durasiMenit);
            JadwalSlotAdminItem existing = dbByStart.remove(cursor);
            if (existing != null) {
                result.add(existing);
            } else {
                // Slot operasional default belum memiliki baris di DB -> tersedia
                result.add(new JadwalSlotAdminItem(
                        null, tanggal, cursor, slotEnd,
                        StatusSlot.TERSEDIA, null, null, null, null, "Belum ada reservasi"
                ));
            }
            cursor = slotEnd;
        }
        // Tambahkan bila ada baris di luar jam operasional standar
        result.addAll(dbByStart.values());
        return result;
    }

    private LocalTime parseLocalTime(String raw, LocalTime fallback) {
        if (raw == null || raw.isBlank()) {
            return fallback;
        }
        try {
            return LocalTime.parse(raw.trim());
        } catch (RuntimeException ex) {
            return fallback;
        }
    }

    private int parsePositiveInt(String raw, int fallback) {
        if (raw == null || raw.isBlank()) {
            return fallback;
        }
        try {
            int val = Integer.parseInt(raw.trim());
            return val > 0 ? val : fallback;
        } catch (NumberFormatException ex) {
            return fallback;
        }
    }

    private Jadwal insertInternal(Connection conn, Jadwal jadwal) throws SQLException {
        String sql = "INSERT INTO jadwal (tanggal, jam_mulai, jam_selesai, status_slot, id_booking, keterangan) "
                + "VALUES (?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            bindFields(ps, jadwal);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    jadwal.setIdJadwal(keys.getInt(1));
                }
            }
            return jadwal;
        } catch (SQLIntegrityConstraintViolationException ex) {
            throw new SQLException("Slot jadwal pada tanggal dan jam mulai tersebut sudah ada.", ex);
        }
    }

    private Optional<Jadwal> findByIdForUpdate(Connection conn, int idJadwal) throws SQLException {
        String sql = SELECT_BASE + " WHERE id_jadwal = ? FOR UPDATE";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idJadwal);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRow(rs));
                }
            }
        }
        return Optional.empty();
    }

    private List<Jadwal> findOverlappingForUpdate(Connection conn, LocalDate tanggal,
                                                  LocalTime jamMulai, LocalTime jamSelesai) throws SQLException {
        String sql = SELECT_BASE
                + " WHERE tanggal = ? AND jam_mulai < ? AND jam_selesai > ? FOR UPDATE";
        List<Jadwal> list = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setDate(1, Date.valueOf(tanggal));
            ps.setTime(2, Time.valueOf(jamSelesai));
            ps.setTime(3, Time.valueOf(jamMulai));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
        }
        return list;
    }

    private boolean hasAnyOverlapForUpdate(Connection conn, LocalDate tanggal, LocalTime jamMulai,
                                           LocalTime jamSelesai, int excludeIdJadwal) throws SQLException {
        String sql = "SELECT id_jadwal FROM jadwal "
                + "WHERE tanggal = ? AND jam_mulai < ? AND jam_selesai > ? AND id_jadwal <> ? FOR UPDATE";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setDate(1, Date.valueOf(tanggal));
            ps.setTime(2, Time.valueOf(jamSelesai));
            ps.setTime(3, Time.valueOf(jamMulai));
            ps.setInt(4, excludeIdJadwal);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    private boolean isBooked(Jadwal jadwal) {
        return jadwal.getStatusSlot() == StatusSlot.DIBOOKING || jadwal.getIdBooking() != null;
    }

    private boolean sameBookingId(Integer a, Integer b) {
        return (a == null && b == null) || (a != null && a.equals(b));
    }

    private void bindFields(PreparedStatement ps, Jadwal jadwal) throws SQLException {
        ps.setDate(1, Date.valueOf(jadwal.getTanggal()));
        ps.setTime(2, Time.valueOf(jadwal.getJamMulai()));
        ps.setTime(3, Time.valueOf(jadwal.getJamSelesai()));
        ps.setString(4, jadwal.getStatusSlot().name());
        if (jadwal.getIdBooking() != null) {
            ps.setInt(5, jadwal.getIdBooking());
        } else {
            ps.setNull(5, Types.INTEGER);
        }
        ps.setString(6, jadwal.getKeterangan());
    }

    private void validateJadwal(Jadwal jadwal, boolean requireId) {
        if (jadwal == null) {
            throw new IllegalArgumentException("Data jadwal tidak boleh kosong.");
        }
        if (requireId && jadwal.getIdJadwal() <= 0) {
            throw new IllegalArgumentException("ID jadwal tidak valid.");
        }
        validateRentangWaktu(jadwal.getTanggal(), jadwal.getJamMulai(), jadwal.getJamSelesai());
        if (jadwal.getStatusSlot() == null) {
            throw new IllegalArgumentException("Status slot jadwal wajib diisi.");
        }
        if (jadwal.getStatusSlot() == StatusSlot.DIBOOKING && jadwal.getIdBooking() == null) {
            throw new IllegalArgumentException("Slot berstatus DIBOOKING wajib terhubung ke ID booking.");
        }
        if (jadwal.getStatusSlot() != StatusSlot.DIBOOKING && jadwal.getIdBooking() != null) {
            throw new IllegalArgumentException("Slot selain DIBOOKING tidak boleh terhubung ke ID booking.");
        }
    }

    private void validateRentangWaktu(LocalDate tanggal, LocalTime jamMulai, LocalTime jamSelesai) {
        if (tanggal == null) {
            throw new IllegalArgumentException("Tanggal jadwal wajib diisi.");
        }
        if (jamMulai == null || jamSelesai == null) {
            throw new IllegalArgumentException("Jam mulai dan jam selesai wajib diisi.");
        }
        if (!jamSelesai.isAfter(jamMulai)) {
            throw new IllegalArgumentException("Jam selesai harus lebih akhir dari jam mulai.");
        }
    }

    private Jadwal mapRow(ResultSet rs) throws SQLException {
        Jadwal jadwal = new Jadwal();
        jadwal.setIdJadwal(rs.getInt("id_jadwal"));
        Date tgl = rs.getDate("tanggal");
        Time mulai = rs.getTime("jam_mulai");
        Time selesai = rs.getTime("jam_selesai");
        jadwal.setTanggal(tgl != null ? tgl.toLocalDate() : null);
        jadwal.setJamMulai(mulai != null ? mulai.toLocalTime() : null);
        jadwal.setJamSelesai(selesai != null ? selesai.toLocalTime() : null);
        jadwal.setStatusSlot(StatusSlot.valueOf(rs.getString("status_slot")));
        int bookingId = rs.getInt("id_booking");
        jadwal.setIdBooking(rs.wasNull() ? null : bookingId);
        jadwal.setKeterangan(rs.getString("keterangan"));
        Timestamp updated = rs.getTimestamp("updated_at");
        jadwal.setUpdatedAt(updated != null ? updated.toLocalDateTime() : null);
        return jadwal;
    }
}

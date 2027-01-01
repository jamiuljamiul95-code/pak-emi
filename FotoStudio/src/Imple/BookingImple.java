package Imple;

import Entity.Booking;
import Entity.Booking.StatusBooking;
import Entity.Booking.StatusPembayaran;
import Entity.Jadwal;
import Entity.Jadwal.StatusSlot;
import Entity.KonsepFoto;
import Entity.PaketFoto;
import Entity.Pelanggan;
import Interface.BookingInterface;
import Interface.JadwalInterface;
import Koneksi.Koneksi;
import java.math.BigDecimal;
import java.math.RoundingMode;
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
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Implementasi JDBC untuk operasi tabel {@code booking}.
 *
 * <p>Fitur Tahap 5:
 * <ul>
 *   <li>Deteksi & retry deadlock otomatis (SQLState {@code 40001} / error code {@code 1213}) maksimal 3 kali
 *       dengan koneksi transaksi JDBC baru dan jeda bertahap.</li>
 *   <li>Mekanisme kedaluwarsa booking otomatis yang idempotent dengan zona waktu {@code Asia/Makassar}.</li>
 *   <li>Perlindungan konfirmasi saat nomor HP sudah terdaftar atas nama berbeda.</li>
 * </ul>
 */
public class BookingImple implements BookingInterface {

    public static final int MIN_HARI_BOOKING = 1;
    public static final int MAX_HARI_BOOKING = 30;
    public static final int MAX_DEADLOCK_RETRIES = 3;
    public static final String MSG_SLOT_CONFLICT = "Slot baru saja dipesan, silakan pilih jam lain.";

    private static final String DEADLOCK_SQL_STATE = "40001";
    private static final int MYSQL_DEADLOCK_ERROR_CODE = 1213;
    private static final long BASE_RETRY_DELAY_MS = 120L;

    private static final LocalTime DEFAULT_JAM_BUKA = LocalTime.of(9, 0);
    private static final LocalTime DEFAULT_JAM_TUTUP = LocalTime.of(17, 0);
    private static final int DEFAULT_DURASI_MENIT = 60;
    private static final BigDecimal DEFAULT_PERSEN_DP = new BigDecimal("30");
    private static final int DEFAULT_BATAS_BAYAR_JAM = 24;

    private static final String SELECT_JOIN_BASE =
            "SELECT b.id_booking, b.kode_booking, b.id_pelanggan, b.id_paket, b.id_konsep, "
            + "b.tanggal_pemotretan, b.jam_mulai, b.jam_selesai, b.jumlah_orang, "
            + "b.catatan_pelanggan, b.total_harga, b.nominal_dp_wajib, "
            + "b.status_booking, b.status_pembayaran, b.batas_waktu_bayar, "
            + "b.alasan_penolakan, b.alasan_pembatalan, b.created_at, b.updated_at, "
            + "p.nama_lengkap AS nama_pelanggan, p.no_hp AS no_hp_pelanggan, "
            + "pf.nama_paket, kf.nama_konsep "
            + "FROM booking b "
            + "JOIN pelanggan p ON p.id_pelanggan = b.id_pelanggan "
            + "JOIN paket_foto pf ON pf.id_paket = b.id_paket "
            + "LEFT JOIN konsep_foto kf ON kf.id_konsep = b.id_konsep";

    private final PelangganImple pelangganDao;
    private final JadwalInterface jadwalDao;

    public BookingImple() {
        this(new PelangganImple(), new JadwalImple());
    }

    public BookingImple(PelangganImple pelangganDao, JadwalInterface jadwalDao) {
        this.pelangganDao = pelangganDao != null ? pelangganDao : new PelangganImple();
        this.jadwalDao = jadwalDao != null ? jadwalDao : new JadwalImple();
    }

    @Override
    public Optional<Pelanggan> cekPelangganTerdaftar(String noHp) throws SQLException {
        return pelangganDao.findByNoHp(noHp);
    }

    @Override
    public int prosesBookingKedaluwarsa() throws SQLException {
        LocalDateTime sekarangWita = LocalDateTime.now(Koneksi.APP_ZONE);
        try (Connection conn = Koneksi.getConnection()) {
            boolean previousAutoCommit = conn.getAutoCommit();
            conn.setAutoCommit(false);
            try {
                // Ambil hanya booking aktif yang status pembayarannya BELUM_DIBAYAR atau DITOLAK
                // dan sudah melewati batas_waktu_bayar.
                // Status MENUNGGU_VERIFIKASI, DP_TERVERIFIKASI, LUNAS, DIBATALKAN, DITOLAK, SELESAI, KEDALUWARSA tidak disentuh.
                String selectSql = "SELECT id_booking FROM booking "
                        + "WHERE status_booking IN ('MENUNGGU_KONFIRMASI', 'DITERIMA') "
                        + "AND status_pembayaran IN ('BELUM_DIBAYAR', 'DITOLAK') "
                        + "AND batas_waktu_bayar <= ? "
                        + "FOR UPDATE";
                List<Integer> expiredIds = new ArrayList<>();
                try (PreparedStatement ps = conn.prepareStatement(selectSql)) {
                    ps.setTimestamp(1, Timestamp.valueOf(sekarangWita));
                    try (ResultSet rs = ps.executeQuery()) {
                        while (rs.next()) {
                            expiredIds.add(rs.getInt("id_booking"));
                        }
                    }
                }

                int totalUpdated = 0;
                String updateSql = "UPDATE booking SET status_booking = 'KEDALUWARSA' "
                        + "WHERE id_booking = ? "
                        + "AND status_booking IN ('MENUNGGU_KONFIRMASI', 'DITERIMA') "
                        + "AND status_pembayaran IN ('BELUM_DIBAYAR', 'DITOLAK') "
                        + "AND batas_waktu_bayar <= ?";

                for (int idBooking : expiredIds) {
                    int affected;
                    try (PreparedStatement psUpdate = conn.prepareStatement(updateSql)) {
                        psUpdate.setInt(1, idBooking);
                        psUpdate.setTimestamp(2, Timestamp.valueOf(sekarangWita));
                        affected = psUpdate.executeUpdate();
                    }
                    if (affected > 0) {
                        jadwalDao.lepasSlotDariBooking(conn, idBooking);
                        totalUpdated++;
                    }
                }

                conn.commit();
                return totalUpdated;
            } catch (RuntimeException | SQLException ex) {
                Koneksi.rollbackQuietly(conn);
                throw ex;
            } finally {
                conn.setAutoCommit(previousAutoCommit);
            }
        }
    }

    @Override
    public Booking buatBooking(BookingRequest request) throws SQLException {
        validateRequestDasar(request);

        String normalizedPhone = PelangganImple.normalizeNoHp(request.getNoHp());
        if (normalizedPhone == null || !normalizedPhone.matches("^0[0-9]{8,14}$")) {
            throw new IllegalArgumentException("Format nomor HP tidak valid. Gunakan awalan 0, 62, atau +62 (9-15 digit).");
        }

        String namaPelanggan = request.getNamaPelanggan().trim();
        LocalDate tanggal = request.getTanggalPemotretan();
        validateTanggalBooking(tanggal);

        // Bersihkan dulu booking BELUM_DIBAYAR yang sudah kedaluwarsa sebelum transaksi booking baru
        prosesBookingKedaluwarsa();

        for (int attempt = 1; attempt <= MAX_DEADLOCK_RETRIES; attempt++) {
            try {
                return buatBookingSekaliTransaksi(request, normalizedPhone, namaPelanggan, tanggal);
            } catch (SQLException ex) {
                if (isDeadlockException(ex)) {
                    if (attempt < MAX_DEADLOCK_RETRIES) {
                        sleepBackoff(attempt);
                        continue;
                    }
                    throw new SQLException(MSG_SLOT_CONFLICT);
                }
                if (isSlotConflictException(ex)) {
                    throw new SQLException(MSG_SLOT_CONFLICT);
                }
                throw ex;
            }
        }
        throw new SQLException(MSG_SLOT_CONFLICT);
    }

    private Booking buatBookingSekaliTransaksi(BookingRequest request, String normalizedPhone,
                                               String namaPelanggan, LocalDate tanggal) throws SQLException {
        // Setiap percobaan membuka koneksi JDBC baru dan menutupnya otomatis lewat try-with-resources.
        try (Connection conn = Koneksi.getConnection()) {
            boolean previousAutoCommit = conn.getAutoCommit();
            conn.setAutoCommit(false);
            try {
                BigDecimalHolder config = loadPengaturan(conn);

                // 1-4. Cari pelanggan ter-normalisasi atau buat pelanggan baru bila belum terdaftar.
                Pelanggan pelanggan;
                Optional<Pelanggan> existingOpt = pelangganDao.findByNoHpForUpdate(conn, normalizedPhone);
                if (existingOpt.isPresent()) {
                    pelanggan = existingOpt.get();
                    boolean sameName = pelanggan.getNamaLengkap() != null
                            && pelanggan.getNamaLengkap().trim().equalsIgnoreCase(namaPelanggan);
                    if (!sameName && !request.isKonfirmasiGunakanDataLama()) {
                        throw new IllegalStateException(
                                "Nomor HP ini sudah terdaftar atas nama " + pelanggan.getNamaLengkap()
                                + ". Apakah Anda ingin menggunakan data pelanggan tersebut?"
                        );
                    }
                } else {
                    Pelanggan baru = new Pelanggan();
                    baru.setNamaLengkap(namaPelanggan);
                    baru.setNoHp(normalizedPhone);
                    pelanggan = pelangganDao.insert(conn, baru);
                }

                // 5. Validasi paket foto masih aktif
                PaketFoto paket = findActivePaket(conn, request.getIdPaket())
                        .orElseThrow(() -> new IllegalArgumentException("Paket foto yang dipilih tidak ditemukan atau sedang nonaktif."));

                // 6. Validasi konsep foto (bila dipilih, harus ada dan aktif)
                KonsepFoto konsep = null;
                if (request.getIdKonsep() != null) {
                    konsep = findActiveKonsep(conn, request.getIdKonsep())
                            .orElseThrow(() -> new IllegalArgumentException("Konsep foto yang dipilih tidak ditemukan atau sedang nonaktif."));
                }

                // 7. Validasi jam operasional dan durasi sesi
                LocalTime jamMulai = request.getJamMulai();
                int durasiMenit = config.getDurasiSesiMenit();
                LocalTime jamSelesai = jamMulai.plusMinutes(durasiMenit);
                validateJamOperasional(jamMulai, jamSelesai, config);

                // 8. Validasi jumlah orang sesuai kapasitas paket
                if (request.getJumlahOrang() < 1) {
                    throw new IllegalArgumentException("Jumlah orang minimal 1.");
                }
                if (request.getJumlahOrang() > paket.getMaksOrang()) {
                    throw new IllegalArgumentException(
                            "Jumlah orang (" + request.getJumlahOrang() + ") melebihi kapasitas paket "
                            + paket.getNamaPaket() + " (maksimal " + paket.getMaksOrang() + " orang)."
                    );
                }

                // Pengecekan ketersediaan awal dengan row lock
                if (!jadwalDao.isSlotAvailable(conn, tanggal, jamMulai, jamSelesai, 0)) {
                    throw new SQLException(MSG_SLOT_CONFLICT);
                }

                // Hitung total, DP wajib, batas waktu bayar (Asia/Makassar), dan kode booking unik
                LocalDateTime sekarangWita = LocalDateTime.now(Koneksi.APP_ZONE);
                BigDecimal totalHarga = paket.getHarga().setScale(2, RoundingMode.HALF_UP);
                BigDecimal nominalDp = totalHarga
                        .multiply(config.getPersentaseDp())
                        .divide(new BigDecimal("100"), 2, RoundingMode.HALF_UP);
                LocalDateTime batasBayar = sekarangWita.plusHours(config.getBatasBayarJam());
                String kodeBooking = generateKodeBooking(conn, sekarangWita.getYear());
                String catatan = normalizeOptional(request.getCatatanPelanggan());

                Booking booking = new Booking();
                booking.setKodeBooking(kodeBooking);
                booking.setIdPelanggan(pelanggan.getIdPelanggan());
                booking.setIdPaket(paket.getIdPaket());
                booking.setIdKonsep(konsep != null ? konsep.getIdKonsep() : null);
                booking.setTanggalPemotretan(tanggal);
                booking.setJamMulai(jamMulai);
                booking.setJamSelesai(jamSelesai);
                booking.setJumlahOrang(request.getJumlahOrang());
                booking.setCatatanPelanggan(catatan);
                booking.setTotalHarga(totalHarga);
                booking.setNominalDpWajib(nominalDp);
                booking.setStatusBooking(StatusBooking.MENUNGGU_KONFIRMASI);
                booking.setStatusPembayaran(StatusPembayaran.BELUM_DIBAYAR);
                booking.setBatasWaktuBayar(batasBayar);
                booking.setNamaPelanggan(pelanggan.getNamaLengkap());
                booking.setNoHpPelanggan(pelanggan.getNoHp());
                booking.setNamaPaket(paket.getNamaPaket());
                booking.setNamaKonsep(konsep != null ? konsep.getNamaKonsep() : null);

                int idBooking = insertBookingRow(conn, booking);
                booking.setIdBooking(idBooking);

                // Reservasi slot pada transaksi yang sama (gagal = rollback booking & pelanggan baru)
                jadwalDao.reservasiSlot(
                        conn,
                        tanggal,
                        jamMulai,
                        jamSelesai,
                        idBooking,
                        "Dipesan oleh " + kodeBooking
                );

                conn.commit();
                return booking;
            } catch (RuntimeException | SQLException ex) {
                Koneksi.rollbackQuietly(conn);
                throw ex;
            } finally {
                try {
                    conn.setAutoCommit(previousAutoCommit);
                } catch (SQLException ignored) {
                    // Abaikan bila koneksi sudah diputus server saat deadlock
                }
            }
        }
    }

    /**
     * Mendeteksi exception deadlock database berdasarkan SQLState 40001
     * atau vendor error code 1213 (MySQL/MariaDB).
     */
    public static boolean isDeadlockException(SQLException ex) {
        SQLException current = ex;
        while (current != null) {
            if (DEADLOCK_SQL_STATE.equals(current.getSQLState())
                    || current.getErrorCode() == MYSQL_DEADLOCK_ERROR_CODE) {
                return true;
            }
            current = current.getNextException();
        }
        return false;
    }

    private boolean isSlotConflictException(SQLException ex) {
        if (MSG_SLOT_CONFLICT.equals(ex.getMessage())) {
            return true;
        }
        if (ex instanceof SQLIntegrityConstraintViolationException && ex.getErrorCode() == 1062) {
            return true;
        }
        String msg = ex.getMessage();
        if (msg == null) {
            return false;
        }
        String lower = msg.toLowerCase();
        return lower.contains("sudah dipesan")
                || lower.contains("sedang ditutup")
                || lower.contains("baru saja digunakan")
                || lower.contains("bertabrakan");
    }

    private void sleepBackoff(int attempt) {
        try {
            Thread.sleep(BASE_RETRY_DELAY_MS * attempt);
        } catch (InterruptedException ie) {
            Thread.currentThread().interrupt();
        }
    }

    @Override
    public Optional<Booking> findById(int idBooking) throws SQLException {
        if (idBooking <= 0) {
            return Optional.empty();
        }
        String sql = SELECT_JOIN_BASE + " WHERE b.id_booking = ?";
        try (Connection conn = Koneksi.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idBooking);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapBookingRow(rs));
                }
            }
        }
        return Optional.empty();
    }

    @Override
    public Optional<Booking> findByKodeBookingAndNoHp(String kodeBooking, String noHp) throws SQLException {
        if (kodeBooking == null || kodeBooking.isBlank()) {
            return Optional.empty();
        }
        String normalizedPhone = PelangganImple.normalizeNoHp(noHp);
        if (normalizedPhone == null) {
            return Optional.empty();
        }
        String sql = SELECT_JOIN_BASE + " WHERE b.kode_booking = ? AND p.no_hp = ?";
        try (Connection conn = Koneksi.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, kodeBooking.trim().toUpperCase());
            ps.setString(2, normalizedPhone);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapBookingRow(rs));
                }
            }
        }
        return Optional.empty();
    }

    @Override
    public Booking ajukanPembatalanPelanggan(String kodeBooking, String noHp, String alasan) throws SQLException {
        if (kodeBooking == null || kodeBooking.isBlank()) {
            throw new IllegalArgumentException("Kode booking wajib diisi.");
        }
        String normalizedPhone = PelangganImple.normalizeNoHp(noHp);
        if (normalizedPhone == null) {
            throw new IllegalArgumentException("Nomor HP tidak valid.");
        }
        String alasanBersih = alasan != null ? alasan.trim() : "";
        if (alasanBersih.isEmpty()) {
            throw new IllegalArgumentException("Alasan pengajuan pembatalan wajib diisi.");
        }

        String kodeNormalized = kodeBooking.trim().toUpperCase();
        LocalDateTime sekarang = LocalDateTime.now(Koneksi.APP_ZONE);

        try (Connection conn = Koneksi.getConnection()) {
            boolean prev = conn.getAutoCommit();
            conn.setAutoCommit(false);
            try {
                String lockSql = "SELECT b.id_booking, b.kode_booking, b.status_booking "
                        + "FROM booking b "
                        + "JOIN pelanggan p ON p.id_pelanggan = b.id_pelanggan "
                        + "WHERE b.kode_booking = ? AND p.no_hp = ? FOR UPDATE";
                int idBooking;
                String kodeDb;
                StatusBooking statusSaatIni;
                try (PreparedStatement ps = conn.prepareStatement(lockSql)) {
                    ps.setString(1, kodeNormalized);
                    ps.setString(2, normalizedPhone);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            throw new IllegalStateException(
                                    "Booking tidak ditemukan atau nomor HP tidak sesuai dengan data booking."
                            );
                        }
                        idBooking = rs.getInt("id_booking");
                        kodeDb = rs.getString("kode_booking");
                        statusSaatIni = StatusBooking.valueOf(rs.getString("status_booking"));
                    }
                }

                if (statusSaatIni == StatusBooking.MENUNGGU_PEMBATALAN) {
                    throw new IllegalStateException(
                            "Pengajuan pembatalan untuk booking " + kodeDb
                                    + " sudah dikirim dan sedang menunggu keputusan admin."
                    );
                }
                if (statusSaatIni == StatusBooking.SELESAI
                        || statusSaatIni == StatusBooking.KEDALUWARSA
                        || statusSaatIni == StatusBooking.DIBATALKAN
                        || statusSaatIni == StatusBooking.DITOLAK) {
                    throw new IllegalStateException(
                            "Booking berstatus " + statusSaatIni.getLabel()
                                    + " tidak dapat diajukan pembatalannya."
                    );
                }
                if (statusSaatIni != StatusBooking.MENUNGGU_KONFIRMASI && statusSaatIni != StatusBooking.DITERIMA) {
                    throw new IllegalStateException(
                            "Status booking saat ini (" + statusSaatIni.getLabel()
                                    + ") tidak mengizinkan pengajuan pembatalan."
                    );
                }

                // Slot jadwal tetap terkunci hingga admin menyetujui atau menolak pengajuan pembatalan
                String updSql = "UPDATE booking SET status_booking = 'MENUNGGU_PEMBATALAN', alasan_pembatalan = ? "
                        + "WHERE id_booking = ? AND status_booking IN ('MENUNGGU_KONFIRMASI', 'DITERIMA')";
                int affected;
                try (PreparedStatement ps = conn.prepareStatement(updSql)) {
                    ps.setString(1, alasanBersih);
                    ps.setInt(2, idBooking);
                    affected = ps.executeUpdate();
                }
                if (affected != 1) {
                    throw new IllegalStateException(
                            "Status booking berubah saat pengajuan diproses. Silakan muat ulang."
                    );
                }

                String notifSql = "INSERT INTO notifikasi "
                        + "(tipe_penerima, id_booking, judul, pesan, kategori, is_read, created_at) "
                        + "VALUES ('ADMIN', ?, ?, ?, 'PEMBATALAN', 0, ?)";
                try (PreparedStatement ps = conn.prepareStatement(notifSql)) {
                    ps.setInt(1, idBooking);
                    ps.setString(2, "Pengajuan Pembatalan: " + kodeDb);
                    ps.setString(3, "Pelanggan mengajukan pembatalan untuk booking " + kodeDb
                            + ". Alasan: " + alasanBersih + " (Slot tetap terkunci menunggu keputusan admin).");
                    ps.setTimestamp(4, Timestamp.valueOf(sekarang));
                    ps.executeUpdate();
                }

                String logSql = "INSERT INTO activity_log (id_admin, aksi, modul, target_kode, keterangan, created_at) "
                        + "VALUES (NULL, 'AJUKAN_PEMBATALAN', 'BOOKING', ?, ?, ?)";
                try (PreparedStatement ps = conn.prepareStatement(logSql)) {
                    ps.setString(1, kodeDb);
                    ps.setString(2, "Pelanggan mengajukan pembatalan booking " + kodeDb + ". Alasan: " + alasanBersih);
                    ps.setTimestamp(3, Timestamp.valueOf(sekarang));
                    ps.executeUpdate();
                }

                Booking refreshed = null;
                try (PreparedStatement ps = conn.prepareStatement(SELECT_JOIN_BASE + " WHERE b.id_booking = ?")) {
                    ps.setInt(1, idBooking);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next()) {
                            refreshed = mapBookingRow(rs);
                        }
                    }
                }

                conn.commit();
                return refreshed;
            } catch (RuntimeException | SQLException ex) {
                Koneksi.rollbackQuietly(conn);
                throw ex;
            } finally {
                conn.setAutoCommit(prev);
            }
        }
    }

    @Override
    public List<Booking> findAll() throws SQLException {
        String sql = SELECT_JOIN_BASE + " ORDER BY b.created_at DESC, b.id_booking DESC";
        List<Booking> list = new ArrayList<>();
        try (Connection conn = Koneksi.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapBookingRow(rs));
            }
        }
        return list;
    }

    @Override
    public List<Booking> findByPelanggan(int idPelanggan) throws SQLException {
        if (idPelanggan <= 0) {
            return new ArrayList<>();
        }
        String sql = SELECT_JOIN_BASE + " WHERE b.id_pelanggan = ? ORDER BY b.created_at DESC, b.id_booking DESC";
        List<Booking> list = new ArrayList<>();
        try (Connection conn = Koneksi.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idPelanggan);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapBookingRow(rs));
                }
            }
        }
        return list;
    }

    @Override
    public boolean updateStatusBooking(int idBooking, StatusBooking statusBaru, String alasan) throws SQLException {
        if (idBooking <= 0) {
            throw new IllegalArgumentException("ID booking tidak valid.");
        }
        if (statusBaru == null) {
            throw new IllegalArgumentException("Status booking baru wajib diisi.");
        }

        try (Connection conn = Koneksi.getConnection()) {
            boolean previousAutoCommit = conn.getAutoCommit();
            conn.setAutoCommit(false);
            try {
                Optional<StatusBooking> currentOpt = findStatusForUpdate(conn, idBooking);
                if (currentOpt.isEmpty()) {
                    conn.rollback();
                    return false;
                }
                StatusBooking current = currentOpt.get();
                validateStatusTransition(current, statusBaru);

                String alasanBersih = normalizeOptional(alasan);
                String sql;
                if (statusBaru == StatusBooking.DITOLAK) {
                    sql = "UPDATE booking SET status_booking = ?, alasan_penolakan = ? WHERE id_booking = ?";
                } else if (statusBaru == StatusBooking.DIBATALKAN || statusBaru == StatusBooking.MENUNGGU_PEMBATALAN) {
                    sql = "UPDATE booking SET status_booking = ?, alasan_pembatalan = ? WHERE id_booking = ?";
                } else {
                    sql = "UPDATE booking SET status_booking = ? WHERE id_booking = ?";
                }

                int updated;
                try (PreparedStatement ps = conn.prepareStatement(sql)) {
                    ps.setString(1, statusBaru.name());
                    if (statusBaru == StatusBooking.DITOLAK
                            || statusBaru == StatusBooking.DIBATALKAN
                            || statusBaru == StatusBooking.MENUNGGU_PEMBATALAN) {
                        ps.setString(2, alasanBersih);
                        ps.setInt(3, idBooking);
                    } else {
                        ps.setInt(2, idBooking);
                    }
                    updated = ps.executeUpdate();
                }

                if (updated > 0 && isSlotReleasingStatus(statusBaru)) {
                    jadwalDao.lepasSlotDariBooking(conn, idBooking);
                }

                conn.commit();
                return updated > 0;
            } catch (RuntimeException | SQLException ex) {
                Koneksi.rollbackQuietly(conn);
                throw ex;
            } finally {
                conn.setAutoCommit(previousAutoCommit);
            }
        }
    }

    @Override
    public boolean batalkanBooking(int idBooking, String alasan) throws SQLException {
        return updateStatusBooking(idBooking, StatusBooking.DIBATALKAN, alasan);
    }

    @Override
    public boolean cekKetersediaanJadwal(LocalDate tanggal, LocalTime jamMulai, LocalTime jamSelesai)
            throws SQLException {
        prosesBookingKedaluwarsa();
        return jadwalDao.isSlotAvailable(tanggal, jamMulai, jamSelesai);
    }

    @Override
    public List<SlotJamInfo> getDaftarSlotOperasional(LocalDate tanggal) throws SQLException {
        if (tanggal == null) {
            throw new IllegalArgumentException("Tanggal wajib diisi.");
        }
        // Bersihkan dulu booking BELUM_DIBAYAR yang melewati batas waktu sebelum menampilkan slot
        prosesBookingKedaluwarsa();

        BigDecimalHolder config;
        List<Jadwal> existingSlots = jadwalDao.findByTanggal(tanggal);
        try (Connection conn = Koneksi.getConnection()) {
            config = loadPengaturan(conn);
        }

        List<SlotJamInfo> result = new ArrayList<>();
        LocalTime cursor = config.getJamBuka();
        LocalTime tutup = config.getJamTutup();
        int durasi = config.getDurasiSesiMenit();

        while (!cursor.plusMinutes(durasi).isAfter(tutup)) {
            LocalTime mulai = cursor;
            LocalTime selesai = cursor.plusMinutes(durasi);

            boolean tersedia = true;
            String label = "Tersedia";

            for (Jadwal slot : existingSlots) {
                boolean overlap = slot.getJamMulai().isBefore(selesai) && slot.getJamSelesai().isAfter(mulai);
                if (!overlap) {
                    continue;
                }
                if (slot.getStatusSlot() == StatusSlot.DIBOOKING || slot.getIdBooking() != null) {
                    tersedia = false;
                    label = "Sudah Dipesan";
                    break;
                }
                if (slot.getStatusSlot() == StatusSlot.DITUTUP) {
                    tersedia = false;
                    label = "Ditutup";
                    break;
                }
            }

            result.add(new SlotJamInfo(mulai, selesai, tersedia, label));
            cursor = selesai;
        }
        return result;
    }

    @Override
    public BigDecimalHolder getPengaturanRingkas() throws SQLException {
        try (Connection conn = Koneksi.getConnection()) {
            return loadPengaturan(conn);
        }
    }

    private BigDecimalHolder loadPengaturan(Connection conn) throws SQLException {
        Map<String, String> map = new HashMap<>();
        String sql = "SELECT kunci, nilai FROM pengaturan "
                + "WHERE kunci IN ('jam_buka', 'jam_tutup', 'durasi_sesi_menit', 'persentase_dp', 'batas_bayar_jam')";
        try (PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                map.put(rs.getString("kunci"), rs.getString("nilai"));
            }
        }
        LocalTime jamBuka = parseTime(map.get("jam_buka"), DEFAULT_JAM_BUKA);
        LocalTime jamTutup = parseTime(map.get("jam_tutup"), DEFAULT_JAM_TUTUP);
        int durasi = parseInt(map.get("durasi_sesi_menit"), DEFAULT_DURASI_MENIT);
        if (durasi <= 0) {
            durasi = DEFAULT_DURASI_MENIT;
        }
        BigDecimal dp = parseBigDecimal(map.get("persentase_dp"), DEFAULT_PERSEN_DP);
        int batasBayar = parseInt(map.get("batas_bayar_jam"), DEFAULT_BATAS_BAYAR_JAM);
        return new BigDecimalHolder(jamBuka, jamTutup, durasi, dp, batasBayar);
    }

    private Optional<PaketFoto> findActivePaket(Connection conn, int idPaket) throws SQLException {
        String sql = "SELECT id_paket, nama_paket, harga, durasi_menit, maks_orang, is_active "
                + "FROM paket_foto WHERE id_paket = ? AND is_active = 1";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idPaket);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    PaketFoto p = new PaketFoto();
                    p.setIdPaket(rs.getInt("id_paket"));
                    p.setNamaPaket(rs.getString("nama_paket"));
                    p.setHarga(rs.getBigDecimal("harga"));
                    p.setDurasiMenit(rs.getInt("durasi_menit"));
                    p.setMaksOrang(rs.getInt("maks_orang"));
                    p.setActive(rs.getBoolean("is_active"));
                    return Optional.of(p);
                }
            }
        }
        return Optional.empty();
    }

    private Optional<KonsepFoto> findActiveKonsep(Connection conn, int idKonsep) throws SQLException {
        String sql = "SELECT id_konsep, nama_konsep, is_active FROM konsep_foto WHERE id_konsep = ? AND is_active = 1";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idKonsep);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    KonsepFoto k = new KonsepFoto();
                    k.setIdKonsep(rs.getInt("id_konsep"));
                    k.setNamaKonsep(rs.getString("nama_konsep"));
                    k.setActive(rs.getBoolean("is_active"));
                    return Optional.of(k);
                }
            }
        }
        return Optional.empty();
    }

    private int insertBookingRow(Connection conn, Booking booking) throws SQLException {
        String sql = "INSERT INTO booking ("
                + "kode_booking, id_pelanggan, id_paket, id_konsep, "
                + "tanggal_pemotretan, jam_mulai, jam_selesai, jumlah_orang, "
                + "catatan_pelanggan, total_harga, nominal_dp_wajib, "
                + "status_booking, status_pembayaran, batas_waktu_bayar"
                + ") VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, booking.getKodeBooking());
            ps.setInt(2, booking.getIdPelanggan());
            ps.setInt(3, booking.getIdPaket());
            if (booking.getIdKonsep() != null) {
                ps.setInt(4, booking.getIdKonsep());
            } else {
                ps.setNull(4, Types.INTEGER);
            }
            ps.setDate(5, Date.valueOf(booking.getTanggalPemotretan()));
            ps.setTime(6, Time.valueOf(booking.getJamMulai()));
            ps.setTime(7, Time.valueOf(booking.getJamSelesai()));
            ps.setInt(8, booking.getJumlahOrang());
            ps.setString(9, booking.getCatatanPelanggan());
            ps.setBigDecimal(10, booking.getTotalHarga());
            ps.setBigDecimal(11, booking.getNominalDpWajib());
            ps.setString(12, booking.getStatusBooking().name());
            ps.setString(13, booking.getStatusPembayaran().name());
            ps.setTimestamp(14, Timestamp.valueOf(booking.getBatasWaktuBayar()));

            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getInt(1);
                }
            }
        }
        throw new SQLException("Gagal membuat data booking baru.");
    }

    private String generateKodeBooking(Connection conn, int year) throws SQLException {
        String prefix = "FS-" + year + "-";
        String sql = "SELECT kode_booking FROM booking WHERE kode_booking LIKE ? "
                + "ORDER BY kode_booking DESC LIMIT 1 FOR UPDATE";
        int nextNumber = 1;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, prefix + "%");
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    String lastCode = rs.getString("kode_booking");
                    if (lastCode != null && lastCode.startsWith(prefix)) {
                        String suffix = lastCode.substring(prefix.length());
                        try {
                            nextNumber = Integer.parseInt(suffix) + 1;
                        } catch (NumberFormatException ignored) {
                            nextNumber = 1;
                        }
                    }
                }
            }
        }
        return String.format("%s%04d", prefix, nextNumber);
    }

    private Optional<StatusBooking> findStatusForUpdate(Connection conn, int idBooking) throws SQLException {
        String sql = "SELECT status_booking FROM booking WHERE id_booking = ? FOR UPDATE";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idBooking);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(StatusBooking.valueOf(rs.getString("status_booking")));
                }
            }
        }
        return Optional.empty();
    }

    private void validateStatusTransition(StatusBooking current, StatusBooking next) {
        if (current == next) {
            return;
        }
        if (current == StatusBooking.SELESAI) {
            throw new IllegalArgumentException("Booking yang sudah selesai tidak dapat diubah statusnya.");
        }
        if (current == StatusBooking.DIBATALKAN || current == StatusBooking.DITOLAK || current == StatusBooking.KEDALUWARSA) {
            throw new IllegalArgumentException(
                    "Booking dengan status '" + current.getLabel() + "' sudah final dan tidak dapat diubah kembali."
            );
        }
    }

    private boolean isSlotReleasingStatus(StatusBooking status) {
        return status == StatusBooking.DIBATALKAN
                || status == StatusBooking.DITOLAK
                || status == StatusBooking.KEDALUWARSA;
    }

    private void validateRequestDasar(BookingRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("Data booking tidak boleh kosong.");
        }
        if (request.getNamaPelanggan() == null || request.getNamaPelanggan().isBlank()) {
            throw new IllegalArgumentException("Nama pelanggan wajib diisi.");
        }
        if (request.getNoHp() == null || request.getNoHp().isBlank()) {
            throw new IllegalArgumentException("Nomor HP wajib diisi.");
        }
        if (request.getIdPaket() <= 0) {
            throw new IllegalArgumentException("Paket foto wajib dipilih.");
        }
        if (request.getTanggalPemotretan() == null) {
            throw new IllegalArgumentException("Tanggal pemotretan wajib dipilih.");
        }
        if (request.getJamMulai() == null) {
            throw new IllegalArgumentException("Jam sesi pemotretan wajib dipilih.");
        }
    }

    private void validateTanggalBooking(LocalDate tanggal) {
        LocalDate hariIni = LocalDate.now(Koneksi.APP_ZONE);
        LocalDate minTanggal = hariIni.plusDays(MIN_HARI_BOOKING);
        LocalDate maxTanggal = hariIni.plusDays(MAX_HARI_BOOKING);
        if (tanggal.isBefore(hariIni)) {
            throw new IllegalArgumentException("Tanggal pemotretan tidak boleh di masa lalu.");
        }
        if (tanggal.isBefore(minTanggal)) {
            throw new IllegalArgumentException("Booking harus dilakukan minimal 1 hari sebelum tanggal pemotretan.");
        }
        if (tanggal.isAfter(maxTanggal)) {
            throw new IllegalArgumentException("Booking hanya dapat dilakukan maksimal 30 hari ke depan (s.d. " + maxTanggal + ").");
        }
    }

    private void validateJamOperasional(LocalTime jamMulai, LocalTime jamSelesai, BigDecimalHolder config) {
        LocalTime buka = config.getJamBuka();
        LocalTime tutup = config.getJamTutup();
        if (jamMulai.isBefore(buka) || jamSelesai.isAfter(tutup)) {
            throw new IllegalArgumentException(
                    "Jam sesi harus berada dalam jam operasional studio (" + formatJam(buka)
                    + " - " + formatJam(tutup) + ")."
            );
        }
        if (jamMulai.getMinute() != buka.getMinute() || jamMulai.getSecond() != 0) {
            throw new IllegalArgumentException("Jam mulai sesi harus mengikuti jadwal sesi per jam.");
        }
    }

    private Booking mapBookingRow(ResultSet rs) throws SQLException {
        Booking b = new Booking();
        b.setIdBooking(rs.getInt("id_booking"));
        b.setKodeBooking(rs.getString("kode_booking"));
        b.setIdPelanggan(rs.getInt("id_pelanggan"));
        b.setIdPaket(rs.getInt("id_paket"));
        int idKonsep = rs.getInt("id_konsep");
        b.setIdKonsep(rs.wasNull() ? null : idKonsep);

        Date tgl = rs.getDate("tanggal_pemotretan");
        Time mulai = rs.getTime("jam_mulai");
        Time selesai = rs.getTime("jam_selesai");
        b.setTanggalPemotretan(tgl != null ? tgl.toLocalDate() : null);
        b.setJamMulai(mulai != null ? mulai.toLocalTime() : null);
        b.setJamSelesai(selesai != null ? selesai.toLocalTime() : null);

        b.setJumlahOrang(rs.getInt("jumlah_orang"));
        b.setCatatanPelanggan(rs.getString("catatan_pelanggan"));
        b.setTotalHarga(rs.getBigDecimal("total_harga"));
        b.setNominalDpWajib(rs.getBigDecimal("nominal_dp_wajib"));
        b.setStatusBooking(StatusBooking.valueOf(rs.getString("status_booking")));
        b.setStatusPembayaran(StatusPembayaran.valueOf(rs.getString("status_pembayaran")));

        Timestamp batasBayar = rs.getTimestamp("batas_waktu_bayar");
        Timestamp created = rs.getTimestamp("created_at");
        Timestamp updated = rs.getTimestamp("updated_at");
        b.setBatasWaktuBayar(batasBayar != null ? batasBayar.toLocalDateTime() : null);
        b.setCreatedAt(created != null ? created.toLocalDateTime() : null);
        b.setUpdatedAt(updated != null ? updated.toLocalDateTime() : null);

        b.setAlasanPenolakan(rs.getString("alasan_penolakan"));
        b.setAlasanPembatalan(rs.getString("alasan_pembatalan"));

        b.setNamaPelanggan(rs.getString("nama_pelanggan"));
        b.setNoHpPelanggan(rs.getString("no_hp_pelanggan"));
        b.setNamaPaket(rs.getString("nama_paket"));
        b.setNamaKonsep(rs.getString("nama_konsep"));
        return b;
    }

    private String normalizeOptional(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }

    private LocalTime parseTime(String raw, LocalTime fallback) {
        if (raw == null || raw.isBlank()) {
            return fallback;
        }
        try {
            return LocalTime.parse(raw.trim());
        } catch (RuntimeException ex) {
            return fallback;
        }
    }

    private int parseInt(String raw, int fallback) {
        if (raw == null || raw.isBlank()) {
            return fallback;
        }
        try {
            return Integer.parseInt(raw.trim());
        } catch (NumberFormatException ex) {
            return fallback;
        }
    }

    private BigDecimal parseBigDecimal(String raw, BigDecimal fallback) {
        if (raw == null || raw.isBlank()) {
            return fallback;
        }
        try {
            return new BigDecimal(raw.trim());
        } catch (NumberFormatException ex) {
            return fallback;
        }
    }

    private String formatJam(LocalTime time) {
        return String.format("%02d:%02d", time.getHour(), time.getMinute());
    }
}

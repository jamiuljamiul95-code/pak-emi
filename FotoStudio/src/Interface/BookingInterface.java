package Interface;

import Entity.Booking;
import Entity.Booking.StatusBooking;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

/**
 * Kontrak operasi data (DAO) dan aturan transaksi untuk tabel {@code booking}.
 */
public interface BookingInterface {

    /**
     * Request pembuatan booking baru dari halaman pelanggan.
     */
    final class BookingRequest {
        private final String namaPelanggan;
        private final String noHp;
        private final int idPaket;
        private final Integer idKonsep;
        private final LocalDate tanggalPemotretan;
        private final LocalTime jamMulai;
        private final int jumlahOrang;
        private final String catatanPelanggan;
        private final boolean konfirmasiGunakanDataLama;

        public BookingRequest(String namaPelanggan, String noHp, int idPaket, Integer idKonsep,
                              LocalDate tanggalPemotretan, LocalTime jamMulai,
                              int jumlahOrang, String catatanPelanggan) {
            this(namaPelanggan, noHp, idPaket, idKonsep, tanggalPemotretan,
                    jamMulai, jumlahOrang, catatanPelanggan, false);
        }

        public BookingRequest(String namaPelanggan, String noHp, int idPaket, Integer idKonsep,
                              LocalDate tanggalPemotretan, LocalTime jamMulai,
                              int jumlahOrang, String catatanPelanggan,
                              boolean konfirmasiGunakanDataLama) {
            this.namaPelanggan = namaPelanggan;
            this.noHp = noHp;
            this.idPaket = idPaket;
            this.idKonsep = idKonsep;
            this.tanggalPemotretan = tanggalPemotretan;
            this.jamMulai = jamMulai;
            this.jumlahOrang = jumlahOrang;
            this.catatanPelanggan = catatanPelanggan;
            this.konfirmasiGunakanDataLama = konfirmasiGunakanDataLama;
        }

        public String getNamaPelanggan() {
            return namaPelanggan;
        }

        public String getNoHp() {
            return noHp;
        }

        public int getIdPaket() {
            return idPaket;
        }

        public Integer getIdKonsep() {
            return idKonsep;
        }

        public LocalDate getTanggalPemotretan() {
            return tanggalPemotretan;
        }

        public LocalTime getJamMulai() {
            return jamMulai;
        }

        public int getJumlahOrang() {
            return jumlahOrang;
        }

        public String getCatatanPelanggan() {
            return catatanPelanggan;
        }

        public boolean isKonfirmasiGunakanDataLama() {
            return konfirmasiGunakanDataLama;
        }
    }

    /**
     * Informasi satu slot jam operasional beserta status ketersediaannya.
     */
    final class SlotJamInfo {
        private final LocalTime jamMulai;
        private final LocalTime jamSelesai;
        private final boolean tersedia;
        private final String labelStatus;

        public SlotJamInfo(LocalTime jamMulai, LocalTime jamSelesai, boolean tersedia, String labelStatus) {
            this.jamMulai = jamMulai;
            this.jamSelesai = jamSelesai;
            this.tersedia = tersedia;
            this.labelStatus = labelStatus;
        }

        public LocalTime getJamMulai() {
            return jamMulai;
        }

        public LocalTime getJamSelesai() {
            return jamSelesai;
        }

        public boolean isTersedia() {
            return tersedia;
        }

        public String getLabelStatus() {
            return labelStatus;
        }
    }

    /**
     * Membuat booking baru dalam satu transaksi JDBC atomik:
     * kedaluwarsa otomatis -> normalisasi HP -> cari/simpan pelanggan -> validasi paket/konsep/tanggal/jam/kapasitas
     * -> simpan booking -> reservasi slot jadwal -> commit (dengan retry deadlock maksimal 3 kali).
     */
    Booking buatBooking(BookingRequest request) throws SQLException;

    /**
     * Mengecek apakah nomor HP (setelah dinormalisasi) sudah terdaftar pada tabel {@code pelanggan}.
     */
    Optional<Entity.Pelanggan> cekPelangganTerdaftar(String noHp) throws SQLException;

    /**
     * Mengubah booking berstatus pembayaran {@code BELUM_DIBAYAR} yang telah melewati
     * {@code batas_waktu_bayar} (zona waktu {@code Asia/Makassar}) menjadi {@code KEDALUWARSA}
     * dan melepaskan slot jadwalnya secara atomik dan idempotent.
     *
     * @return jumlah booking yang baru diubah menjadi kedaluwarsa.
     */
    int prosesBookingKedaluwarsa() throws SQLException;

    /** Mendapatkan detail booking lengkap berdasarkan {@code id_booking}. */
    Optional<Booking> findById(int idBooking) throws SQLException;

    /** Mendapatkan detail booking berdasarkan {@code kode_booking} dan nomor HP ter-normalisasi. */
    Optional<Booking> findByKodeBookingAndNoHp(String kodeBooking, String noHp) throws SQLException;

    /** Menampilkan seluruh riwayat booking (terbaru terlebih dahulu). */
    List<Booking> findAll() throws SQLException;

    /** Menampilkan riwayat booking untuk satu pelanggan. */
    List<Booking> findByPelanggan(int idPelanggan) throws SQLException;

    /**
     * Mengubah status booking secara transaksional.
     * Jika status baru adalah DIBATALKAN, DITOLAK, atau KEDALUWARSA,
     * slot jadwal terkait otomatis dilepaskan lewat {@code lepasSlotDariBooking()}.
     */
    boolean updateStatusBooking(int idBooking, StatusBooking statusBaru, String alasan) throws SQLException;

    /**
     * Membatalkan booking tanpa menghapus riwayat, sekaligus melepaskan slot jadwal terkait.
     */
    boolean batalkanBooking(int idBooking, String alasan) throws SQLException;

    /**
     * Mengajukan pembatalan booking oleh pelanggan berdasarkan kode booking dan nomor HP.
     * Mengubah status ke {@code MENUNGGU_PEMBATALAN}, menyimpan alasan, dan tetap mengunci slot jadwal
     * hingga admin menyetujui atau menolak pengajuan.
     */
    Booking ajukanPembatalanPelanggan(String kodeBooking, String noHp, String alasan) throws SQLException;

    /** Mengecek apakah rentang jam pada tanggal tertentu tersedia untuk dipesan. */
    boolean cekKetersediaanJadwal(LocalDate tanggal, LocalTime jamMulai, LocalTime jamSelesai) throws SQLException;

    /** Mengambil seluruh daftar slot jam operasional pada tanggal tertentu beserta statusnya. */
    List<SlotJamInfo> getDaftarSlotOperasional(LocalDate tanggal) throws SQLException;

    /** Mengambil ringkasan pengaturan studio dari tabel {@code pengaturan}. */
    BigDecimalHolder getPengaturanRingkas() throws SQLException;

    /**
     * Ringkasan konfigurasi studio yang dibutuhkan halaman booking.
     */
    final class BigDecimalHolder {
        private final LocalTime jamBuka;
        private final LocalTime jamTutup;
        private final int durasiSesiMenit;
        private final java.math.BigDecimal persentaseDp;
        private final int batasBayarJam;

        public BigDecimalHolder(LocalTime jamBuka, LocalTime jamTutup, int durasiSesiMenit,
                                java.math.BigDecimal persentaseDp, int batasBayarJam) {
            this.jamBuka = jamBuka;
            this.jamTutup = jamTutup;
            this.durasiSesiMenit = durasiSesiMenit;
            this.persentaseDp = persentaseDp;
            this.batasBayarJam = batasBayarJam;
        }

        public LocalTime getJamBuka() {
            return jamBuka;
        }

        public LocalTime getJamTutup() {
            return jamTutup;
        }

        public int getDurasiSesiMenit() {
            return durasiSesiMenit;
        }

        public java.math.BigDecimal getPersentaseDp() {
            return persentaseDp;
        }

        public int getBatasBayarJam() {
            return batasBayarJam;
        }
    }
}

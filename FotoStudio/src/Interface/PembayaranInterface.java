package Interface;

import Entity.Pembayaran;
import Entity.Pembayaran.MetodePembayaran;
import java.nio.file.Path;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

/**
 * Kontrak operasi data (DAO) dan unggah bukti untuk tabel {@code pembayaran}.
 */
public interface PembayaranInterface {

    /**
     * Informasi rekening bank studio yang diambil dari tabel {@code pengaturan}.
     */
    final class InfoRekening {
        private final String namaBank;
        private final String noRekening;
        private final String atasNama;

        public InfoRekening(String namaBank, String noRekening, String atasNama) {
            this.namaBank = namaBank;
            this.noRekening = noRekening;
            this.atasNama = atasNama;
        }

        public String getNamaBank() {
            return namaBank;
        }

        public String getNoRekening() {
            return noRekening;
        }

        public String getAtasNama() {
            return atasNama;
        }
    }

    /**
     * Menyimpan pembayaran DP beserta unggahan bukti ke folder {@code uploads/pembayaran/}.
     * Mengubah {@code booking.status_pembayaran} menjadi {@code MENUNGGU_VERIFIKASI}
     * tanpa otomatis menerima booking atau melunasi pembayaran.
     */
    Pembayaran kirimPembayaranDp(int idBooking, MetodePembayaran metode, Path fileBukti) throws SQLException;

    /** Mencari data pembayaran berdasarkan primary key {@code id_pembayaran}. */
    Optional<Pembayaran> findById(int idPembayaran) throws SQLException;

    /** Menampilkan seluruh riwayat pengajuan pembayaran untuk satu booking. */
    List<Pembayaran> findByBooking(int idBooking) throws SQLException;

    /** Mengambil informasi rekening transfer bank dari tabel {@code pengaturan}. */
    InfoRekening getInfoRekening() throws SQLException;
}

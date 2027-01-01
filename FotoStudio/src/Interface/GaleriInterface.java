package Interface;

import Entity.Galeri;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

/**
 * Kontrak DAO untuk manajemen foto portofolio pada tabel {@code galeri}.
 * Menggunakan penyimpanan berbasis path relatif ({@code uploads/galeri/} atau {@code assets/demo/}).
 *
 * <p><b>Catatan skema:</b> Tabel {@code galeri} saat ini belum memiliki kolom {@code is_active},
 * sehingga fitur aktif/nonaktif foto belum diaktifkan tanpa persetujuan migrasi skema database.</p>
 */
public interface GaleriInterface {

    /** Baris galeri lengkap dengan nama paket dan konsep terkait (jika terhubung). */
    final class GaleriItem {
        private final Galeri galeri;
        private final String namaPaket;
        private final String namaKonsep;

        public GaleriItem(Galeri galeri, String namaPaket, String namaKonsep) {
            this.galeri = galeri;
            this.namaPaket = namaPaket;
            this.namaKonsep = namaKonsep;
        }

        public Galeri getGaleri() {
            return galeri;
        }

        public String getNamaPaket() {
            return namaPaket;
        }

        public String getNamaKonsep() {
            return namaKonsep;
        }
    }

    /** Mengambil daftar foto galeri dengan filter kata kunci (judul/kategori) dan kategori opsional. */
    List<GaleriItem> findAll(String keyword, String kategori) throws SQLException;

    /** Mengambil daftar kategori unik yang tersedia di tabel {@code galeri}. */
    List<String> getDaftarKategori() throws SQLException;

    /** Mencari satu foto galeri berdasarkan {@code id_galeri}. */
    Optional<GaleriItem> findById(int idGaleri) throws SQLException;

    /** Menambahkan data foto galeri baru. */
    Galeri insert(Galeri galeri) throws SQLException;

    /** Memperbarui metadata atau path gambar foto galeri. */
    boolean update(Galeri galeri) throws SQLException;

    /** Menghapus data foto galeri secara aman (tanpa menghapus file demo di {@code assets/demo/}). */
    boolean delete(int idGaleri) throws SQLException;
}

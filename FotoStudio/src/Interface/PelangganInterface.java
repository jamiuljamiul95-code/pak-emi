package Interface;

import Entity.Pelanggan;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

/**
 * Kontrak operasi data (DAO) untuk tabel {@code pelanggan}.
 */
public interface PelangganInterface {

    /** Menampilkan seluruh data pelanggan. */
    List<Pelanggan> findAll() throws SQLException;

    /** Mencari pelanggan berdasarkan primary key {@code id_pelanggan}. */
    Optional<Pelanggan> findById(int idPelanggan) throws SQLException;

    /** Mencari pelanggan berdasarkan nomor HP unik ({@code no_hp}). */
    Optional<Pelanggan> findByNoHp(String noHp) throws SQLException;

    /** Mencari pelanggan berdasarkan kata kunci nama, nomor HP, atau email. */
    List<Pelanggan> search(String keyword) throws SQLException;

    /** Menambahkan data pelanggan baru dan mengisi {@code idPelanggan} yang dihasilkan database. */
    Pelanggan insert(Pelanggan pelanggan) throws SQLException;

    /** Mengubah data pelanggan yang sudah ada. */
    boolean update(Pelanggan pelanggan) throws SQLException;

    /** Menghapus data pelanggan berdasarkan {@code id_pelanggan}. */
    boolean delete(int idPelanggan) throws SQLException;
}

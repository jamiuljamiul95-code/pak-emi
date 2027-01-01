package Interface;

import Entity.KonsepFoto;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

/**
 * Kontrak operasi data (DAO) untuk tabel {@code konsep_foto}.
 */
public interface KonsepFotoInterface {

    /** Menampilkan seluruh konsep/background foto (aktif maupun nonaktif). */
    List<KonsepFoto> findAll() throws SQLException;

    /** Menampilkan hanya konsep foto yang aktif untuk pelanggan. */
    List<KonsepFoto> findActive() throws SQLException;

    /** Mencari konsep foto berdasarkan primary key {@code id_konsep}. */
    Optional<KonsepFoto> findById(int idKonsep) throws SQLException;

    /** Menambahkan konsep foto baru dan mengisi {@code idKonsep} yang dihasilkan database. */
    KonsepFoto insert(KonsepFoto konsep) throws SQLException;

    /** Mengubah data konsep foto yang sudah ada. */
    boolean update(KonsepFoto konsep) throws SQLException;

    /** Menghapus konsep foto berdasarkan {@code id_konsep}. */
    boolean delete(int idKonsep) throws SQLException;
}

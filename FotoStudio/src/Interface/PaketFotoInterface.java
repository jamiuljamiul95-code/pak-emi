package Interface;

import Entity.PaketFoto;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

/**
 * Kontrak operasi data (DAO) untuk tabel {@code paket_foto}.
 */
public interface PaketFotoInterface {

    /** Menampilkan seluruh paket foto (aktif maupun nonaktif). */
    List<PaketFoto> findAll() throws SQLException;

    /** Menampilkan hanya paket foto yang sedang aktif untuk pelanggan. */
    List<PaketFoto> findActive() throws SQLException;

    /** Mencari paket foto berdasarkan primary key {@code id_paket}. */
    Optional<PaketFoto> findById(int idPaket) throws SQLException;

    /** Menambahkan paket foto baru dan mengisi {@code idPaket} yang dihasilkan database. */
    PaketFoto insert(PaketFoto paket) throws SQLException;

    /** Mengubah data paket foto yang sudah ada. Mengembalikan {@code true} jika baris terubah. */
    boolean update(PaketFoto paket) throws SQLException;

    /** Menghapus paket foto berdasarkan {@code id_paket}. Mengembalikan {@code true} jika terhapus. */
    boolean delete(int idPaket) throws SQLException;
}

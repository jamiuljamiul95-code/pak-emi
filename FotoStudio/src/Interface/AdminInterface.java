package Interface;

import Entity.Admin;
import java.sql.SQLException;
import java.util.Optional;

/**
 * Kontrak operasi data (DAO) dan autentikasi untuk tabel {@code admin}.
 */
public interface AdminInterface {

    /**
     * Memverifikasi kredensial admin menggunakan {@code PasswordUtil}.
     * Objek {@link Admin} yang dikembalikan tidak menyimpan {@code passwordHash}.
     *
     * @return Optional berisi Admin jika cocok, atau empty jika username/password salah.
     */
    Optional<Admin> authenticate(String username, String plainPassword) throws SQLException;

    /** Mencari admin berdasarkan {@code id_admin} (tanpa mengembalikan hash password). */
    Optional<Admin> findById(int idAdmin) throws SQLException;

    /** Mencatat aktivitas login/logout admin ke tabel {@code activity_log}. */
    void logActivity(Integer idAdmin, String aksi, String modul, String targetKode, String keterangan);
}

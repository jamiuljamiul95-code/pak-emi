package fotostudio;

import Koneksi.Koneksi;
import fotostudio.halaman.PaketFotoPage;
import java.sql.Connection;
import java.sql.SQLException;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;

/**
 * Titik masuk utama (Entry Point) aplikasi desktop FotoStudio.
 * Memverifikasi koneksi database MySQL/MariaDB terlebih dahulu.
 * Jika berhasil, membuka halaman daftar paket foto ({@link PaketFotoPage}).
 */
public class Main {

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception ignored) {
                // Gunakan Look & Feel default jika gagal memuat tema sistem
            }

            try (Connection conn = Koneksi.getConnection()) {
                if (conn == null || !conn.isValid(3)) {
                    throw new SQLException("Koneksi ke database tidak valid.");
                }
            } catch (SQLException ex) {
                String error = "Gagal terhubung ke database MySQL/MariaDB (fotostudio_db).\n\n"
                        + "Periksa hal berikut:\n"
                        + "1. MySQL/MariaDB di XAMPP sudah dijalankan (Start).\n"
                        + "2. File database/fotostudio_db.sql sudah diimpor via phpMyAdmin.\n"
                        + "3. File config.properties sudah dibuat dari config.properties.example.\n"
                        + "4. Library MySQL Connector/J sudah ditambahkan di NetBeans.\n\n"
                        + "Detail teknis: " + ex.getMessage();

                JOptionPane.showMessageDialog(
                        null,
                        error,
                        "FotoStudio - Koneksi Database Gagal",
                        JOptionPane.ERROR_MESSAGE
                );
                return;
            }

            PaketFotoPage halamanPaket = new PaketFotoPage();
            halamanPaket.setVisible(true);
        });
    }
}

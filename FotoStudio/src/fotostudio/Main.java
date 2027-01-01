package fotostudio;

import Koneksi.Koneksi;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.SQLException;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;

/**
 * Titik masuk utama (Entry Point) aplikasi desktop FotoStudio.
 * Tahap 1-2: Memverifikasi Look & Feel Swing dan koneksi database MySQL.
 * Tahap 4+: Akan memanggil halaman SplashScreen -> PilihanAkses.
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
                DatabaseMetaData meta = conn.getMetaData();
                String info = "Koneksi database berhasil!\n"
                        + "Database : " + conn.getCatalog() + "\n"
                        + "Server   : " + meta.getDatabaseProductName() + " " + meta.getDatabaseProductVersion() + "\n\n"
                        + "Tahap fondasi (Struktur Project, Database, Koneksi, dan Entity) siap digunakan.\n"
                        + "Langkah berikutnya: Tahap 3 (Design System & Komponen) dan Tahap 4 (Form GUI).";

                JOptionPane.showMessageDialog(
                        null,
                        info,
                        "FotoStudio - Cek Fondasi",
                        JOptionPane.INFORMATION_MESSAGE
                );
            } catch (SQLException ex) {
                String error = "Gagal terhubung ke database MySQL (fotostudio_db).\n\n"
                        + "Periksa hal berikut:\n"
                        + "1. MySQL di XAMPP sudah dijalankan (Start).\n"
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
            }
        });
    }
}

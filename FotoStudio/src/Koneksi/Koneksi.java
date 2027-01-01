package Koneksi;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.time.ZoneId;
import java.util.Properties;

/**
 * Kelas utilitas koneksi JDBC ke database MySQL (fotostudio_db).
 * Konfigurasi dibaca dari file "config.properties" atau environment variable
 * (FOTOSTUDIO_DB_HOST, FOTOSTUDIO_DB_PORT, FOTOSTUDIO_DB_NAME, FOTOSTUDIO_DB_USER, FOTOSTUDIO_DB_PASSWORD)
 * agar kredensial database tidak perlu ditulis langsung di source code.
 */
public final class Koneksi {

    public static final String DEFAULT_TIMEZONE = "Asia/Makassar";
    public static final ZoneId APP_ZONE = ZoneId.of(DEFAULT_TIMEZONE);

    private static final String CONFIG_FILE = "config.properties";
    private static final String DRIVER_CLASS = "com.mysql.cj.jdbc.Driver";

    private static final Properties PROPERTIES = new Properties();
    private static volatile boolean configLoaded = false;

    private Koneksi() {
        // Kelas utilitas tidak untuk diinstansiasi
    }

    private static synchronized void loadConfigIfNeeded() {
        if (configLoaded) {
            return;
        }
        Path configPath = Path.of(CONFIG_FILE);
        if (Files.isRegularFile(configPath)) {
            try (InputStream in = Files.newInputStream(configPath)) {
                PROPERTIES.load(in);
            } catch (IOException ex) {
                throw new IllegalStateException("Gagal membaca file konfigurasi " + CONFIG_FILE, ex);
            }
        }
        configLoaded = true;
    }

    private static String getSetting(String envKey, String propKey, String defaultValue) {
        String envVal = System.getenv(envKey);
        if (envVal != null && !envVal.isBlank()) {
            return envVal.trim();
        }
        loadConfigIfNeeded();
        String propVal = PROPERTIES.getProperty(propKey);
        if (propVal != null) {
            return propVal.trim();
        }
        return defaultValue;
    }

    public static String getJdbcUrl() {
        String host = getSetting("FOTOSTUDIO_DB_HOST", "db.host", "127.0.0.1");
        String port = getSetting("FOTOSTUDIO_DB_PORT", "db.port", "3306");
        String dbName = getSetting("FOTOSTUDIO_DB_NAME", "db.name", "fotostudio_db");
        String timezone = getSetting("FOTOSTUDIO_DB_TIMEZONE", "db.timezone", DEFAULT_TIMEZONE);
        String useSsl = getSetting("FOTOSTUDIO_DB_USE_SSL", "db.useSSL", "false");
        String allowPublicKey = getSetting("FOTOSTUDIO_DB_ALLOW_PUBLIC_KEY", "db.allowPublicKeyRetrieval", "true");

        return "jdbc:mysql://" + host + ":" + port + "/" + dbName
                + "?useUnicode=true"
                + "&characterEncoding=UTF-8"
                + "&serverTimezone=" + timezone
                + "&allowPublicKeyRetrieval=" + allowPublicKey
                + "&useSSL=" + useSsl;
    }

    /**
     * Membuka koneksi baru ke MySQL.
     * Pemanggil wajib menutup koneksi menggunakan try-with-resources.
     */
    public static Connection getConnection() throws SQLException {
        try {
            Class.forName(DRIVER_CLASS);
        } catch (ClassNotFoundException ex) {
            throw new SQLException(
                "Driver MySQL Connector/J tidak ditemukan. Tambahkan mysql-connector-j JAR ke Libraries project di NetBeans.",
                ex
            );
        }

        String user = getSetting("FOTOSTUDIO_DB_USER", "db.user", "root");
        String password = getSetting("FOTOSTUDIO_DB_PASSWORD", "db.password", "");

        return DriverManager.getConnection(getJdbcUrl(), user, password);
    }

    /**
     * Mengembalikan lokasi folder uploads dari konfigurasi (default: uploads).
     */
    public static Path getUploadsDir() {
        String dir = getSetting("FOTOSTUDIO_UPLOADS_DIR", "storage.uploads.dir", "uploads");
        return Path.of(dir).toAbsolutePath().normalize();
    }

    /**
     * Mengembalikan lokasi folder backups dari konfigurasi (default: backups).
     */
    public static Path getBackupsDir() {
        String dir = getSetting("FOTOSTUDIO_BACKUPS_DIR", "storage.backups.dir", "backups");
        return Path.of(dir).toAbsolutePath().normalize();
    }

    /**
     * Menguji apakah database dapat diakses dengan konfigurasi saat ini.
     */
    public static boolean testConnection() {
        try (Connection conn = getConnection()) {
            return conn != null && !conn.isClosed() && conn.isValid(3);
        } catch (SQLException ex) {
            return false;
        }
    }

    /**
     * Melakukan rollback aman saat terjadi exception dalam transaksi JDBC.
     */
    public static void rollbackQuietly(Connection conn) {
        if (conn != null) {
            try {
                if (!conn.getAutoCommit()) {
                    conn.rollback();
                }
            } catch (SQLException ignored) {
                // Abaikan agar error utama transaksi tidak tertimpa
            }
        }
    }

    /**
     * Memuat ulang konfigurasi dari config.properties jika file diubah saat runtime.
     */
    public static synchronized void reloadConfig() {
        PROPERTIES.clear();
        configLoaded = false;
        loadConfigIfNeeded();
    }
}

package sem3matkul.core;

import io.github.cdimascio.dotenv.Dotenv;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 * Koneksi Database MariaDB / MySQL yang dipakai bersama antar modul.
 * Host, port, user, dan password dibaca dari .env (atau default lokal),
 * sedangkan nama database bisa dibedakan tiap modul lewat constructor.
 */
public class Database {

    private final String url;
    private final String user;
    private final String pass;

    /** Memakai database dari DB_NAME / DB_URL, default "perpustakaan". */
    public Database() {
        this(null);
    }

    /** Memakai database tertentu; namaDatabase mengalahkan DB_NAME dan nama database di DB_URL. */
    public Database(String namaDatabase) {
        boolean namaDitentukan = namaDatabase != null && !namaDatabase.isBlank();
        Dotenv dotenv = null;
        try {
            dotenv = Dotenv.configure().ignoreIfMissing().load();
        } catch (Exception ignored) {
        }

        String dbHost = getEnvOrDefault(dotenv, "DB_HOST", "localhost");
        String dbPort = getEnvOrDefault(dotenv, "DB_PORT", "3306");
        String dbName = namaDitentukan ? namaDatabase : getEnvOrDefault(dotenv, "DB_NAME", "perpustakaan");

        user = getEnvOrDefault(dotenv, "DB_USER", "root");
        pass = getEnvOrDefault(dotenv, "DB_PASS", "");

        String customUrl = getEnvOrDefault(dotenv, "DB_URL", null);
        if (customUrl != null && !customUrl.isBlank()) {
            url = namaDitentukan
                    ? customUrl.replaceFirst("^(jdbc:[^/]+//[^/?]+)(/[^?]*)?", "$1/" + namaDatabase)
                    : customUrl;
        } else {
            url = String.format("jdbc:mysql://%s:%s/%s?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=Asia/Jakarta",
                    dbHost, dbPort, dbName);
        }
    }

    private static String getEnvOrDefault(Dotenv dotenv, String key, String defaultValue) {
        if (dotenv != null) {
            String val = dotenv.get(key);
            if (val != null && !val.isBlank()) {
                return val;
            }
        }
        String sysVal = System.getenv(key);
        if (sysVal != null && !sysVal.isBlank()) {
            return sysVal;
        }
        return defaultValue;
    }

    /**
     * Membuka koneksi baru ke database.
     */
    public Connection connect() throws SQLException {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException e) {
            throw new SQLException("MySQL driver (com.mysql.cj.jdbc.Driver) tidak ditemukan", e);
        }
        return DriverManager.getConnection(url, user, pass);
    }

    public String getUrl() {
        return url;
    }

    public String getUser() {
        return user;
    }
}

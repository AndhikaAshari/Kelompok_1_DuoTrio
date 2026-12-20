package arena7.util;

import java.io.IOException;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/** Pembuat koneksi JDBC. Setiap pemanggil menutup koneksinya sendiri (try-with-resources). */
public final class KoneksiDB {

    private KoneksiDB() { }

    public static Connection buka() throws SQLException {
        try {
            return DriverManager.getConnection(
                    KonfigurasiDB.ambil("db.url"),
                    KonfigurasiDB.ambil("db.user"),
                    KonfigurasiDB.muat().getProperty("db.password", ""));
        } catch (IOException e) {
            throw new SQLException(e.getMessage(), e);
        }
    }
}

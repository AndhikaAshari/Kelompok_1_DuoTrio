package arena7.util;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

/**
 * Membaca kredensial basis data dari file db.properties.
 * Kredensial TIDAK ditanam di kode. Urutan pencarian file:
 * 1) system property -Darena7.config=/path/db.properties
 * 2) ./config/db.properties
 * 3) ../config/db.properties   (saat dijalankan dari folder source/)
 */
public final class KonfigurasiDB {

    private static Properties cache;

    private KonfigurasiDB() { }

    public static synchronized Properties muat() throws IOException {
        if (cache != null) {
            return cache;
        }
        String[] kandidat = {
            System.getProperty("arena7.config", ""),
            "config/db.properties",
            "../config/db.properties"
        };
        for (String path : kandidat) {
            if (path.isEmpty()) {
                continue;
            }
            File f = new File(path);
            if (f.isFile()) {
                Properties p = new Properties();
                try (InputStream in = new FileInputStream(f)) {
                    p.load(in);
                }
                cache = p;
                return cache;
            }
        }
        throw new IOException("File config/db.properties tidak ditemukan. "
                + "Salin config/db.properties.example menjadi config/db.properties lalu isi kredensial.");
    }

    public static String ambil(String kunci) throws IOException {
        String nilai = muat().getProperty(kunci);
        if (nilai == null) {
            throw new IOException("Kunci '" + kunci + "' belum ada di db.properties.");
        }
        return nilai.trim();
    }
}

package arena7.util;

/** Alat bantu SQL. Nilai tetap dikirim lewat PreparedStatement; kelas ini hanya mengamankan pola LIKE. */
public final class SqlUtil {

    private SqlUtil() { }

    /** Menetralkan karakter khusus LIKE (\, %, _) agar dicari sebagai teks biasa. */
    public static String escapeLike(String teks) {
        return teks.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }
}

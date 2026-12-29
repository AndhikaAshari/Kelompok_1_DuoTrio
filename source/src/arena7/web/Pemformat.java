package arena7.web;

import arena7.util.Format;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

/** Format tampilan tanggal, jam, dan rupiah untuk halaman website (bentuk yang lazim di Indonesia). */
public final class Pemformat {

    private static final DateTimeFormatter TANGGAL = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter WAKTU = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final DateTimeFormatter JAM = DateTimeFormatter.ofPattern("HH:mm");

    private Pemformat() { }

    public static String tanggal(LocalDate t) { return t.format(TANGGAL); }
    public static String waktu(LocalDateTime w) { return w.format(WAKTU); }
    public static String jam(LocalTime j) { return j.format(JAM); }
    public static String jam(int jam) { return String.format("%02d:00", jam); }
    public static String rupiah(BigDecimal nilai) { return Format.rupiah(nilai); }
}

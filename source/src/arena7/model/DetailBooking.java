package arena7.model;

import java.math.BigDecimal;
import java.time.LocalTime;

/** Satu jam sewa beserta tarif yang berlaku saat booking dibuat (baris detail_booking). Tidak dapat diubah. */
public final class DetailBooking {

    private final LocalTime jamMulai;
    private final LocalTime jamSelesai;
    private final JenisTarif jenisTarif;
    private final BigDecimal harga;

    public DetailBooking(LocalTime jamMulai, LocalTime jamSelesai, JenisTarif jenisTarif, BigDecimal harga) {
        if (!jamSelesai.isAfter(jamMulai)) {
            throw new IllegalArgumentException("Jam selesai harus setelah jam mulai.");
        }
        if (harga == null || harga.signum() <= 0) {
            throw new IllegalArgumentException("Harga harus lebih dari 0.");
        }
        this.jamMulai = jamMulai;
        this.jamSelesai = jamSelesai;
        this.jenisTarif = jenisTarif;
        this.harga = harga;
    }

    public LocalTime getJamMulai() { return jamMulai; }
    public LocalTime getJamSelesai() { return jamSelesai; }
    public JenisTarif getJenisTarif() { return jenisTarif; }
    public BigDecimal getHarga() { return harga; }
}

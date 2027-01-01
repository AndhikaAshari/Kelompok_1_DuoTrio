package arena7.model;

import java.math.BigDecimal;

/**
 * Transaksi uang atas sebuah booking. Subclass menentukan nominal dan perubahan status booking
 * (abstraksi dan polimorfisme): PembayaranDP, Pelunasan, dan Refund.
 */
public abstract class Pembayaran {

    private final Booking booking;
    private final BigDecimal nominal;
    private final int idPengguna;
    private final String keterangan;

    protected Pembayaran(Booking booking, BigDecimal nominal, int idPengguna, String keterangan) {
        if (nominal == null || nominal.signum() <= 0) {
            throw new IllegalArgumentException("Nominal pembayaran harus lebih dari 0.");
        }
        this.booking = booking;
        this.nominal = nominal;
        this.idPengguna = idPengguna;
        this.keterangan = keterangan;
    }

    /** Nilai kolom pembayaran.jenis. */
    public abstract String getJenis();

    /** Status booking setelah transaksi ini tersimpan. */
    public abstract StatusBooking statusSesudah();

    public Booking getBooking() { return booking; }
    public BigDecimal getNominal() { return nominal; }
    public int getIdPengguna() { return idPengguna; }
    public String getKeterangan() { return keterangan; }
}

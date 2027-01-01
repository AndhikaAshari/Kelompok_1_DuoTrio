package arena7.model;

import java.math.BigDecimal;

/** Sisa biaya (total dikurangi yang sudah dibayar). */
public class Pelunasan extends Pembayaran {

    public Pelunasan(Booking booking, BigDecimal sudahDibayar, int idPengguna) {
        super(booking, booking.getTotalBiaya().subtract(sudahDibayar), idPengguna, "Pelunasan");
    }

    @Override public String getJenis() { return "PELUNASAN"; }
    @Override public StatusBooking statusSesudah() { return StatusBooking.LUNAS; }
}

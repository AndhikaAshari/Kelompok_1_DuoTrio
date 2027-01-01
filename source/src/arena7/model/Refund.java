package arena7.model;

import java.math.BigDecimal;

/** Pengembalian uang karena booking dibatalkan. */
public class Refund extends Pembayaran {

    public Refund(Booking booking, BigDecimal nominal, int persen, int idPengguna) {
        super(booking, nominal, idPengguna, "Refund " + persen + "%");
    }

    @Override public String getJenis() { return "REFUND"; }
    @Override public StatusBooking statusSesudah() { return StatusBooking.DIBATALKAN; }
}

package arena7.model;

/** DP 30% yang mengonfirmasi booking. */
public class PembayaranDP extends Pembayaran {

    public PembayaranDP(Booking booking, int idPengguna) {
        super(booking, booking.hitungDp(), idPengguna, "DP 30%");
    }

    @Override public String getJenis() { return "DP"; }
    @Override public StatusBooking statusSesudah() { return StatusBooking.TERKONFIRMASI; }
}

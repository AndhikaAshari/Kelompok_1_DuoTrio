package arena7.model;

import java.math.BigDecimal;

/** Rincian pembatalan yang ditinjau petugas sebelum disimpan. */
public final class RencanaPembatalan {

    private final Booking booking;
    private final BigDecimal sudahDibayar;
    private final int persen;
    private final BigDecimal nominalRefund;

    public RencanaPembatalan(Booking booking, BigDecimal sudahDibayar, int persen) {
        this.booking = booking;
        this.sudahDibayar = sudahDibayar;
        this.persen = persen;
        this.nominalRefund = AturanRefund.nominal(sudahDibayar, persen);
    }

    public Booking getBooking() { return booking; }
    public BigDecimal getSudahDibayar() { return sudahDibayar; }
    public int getPersen() { return persen; }
    public BigDecimal getNominalRefund() { return nominalRefund; }
}

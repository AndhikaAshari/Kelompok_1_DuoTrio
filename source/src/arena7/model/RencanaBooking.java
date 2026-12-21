package arena7.model;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Booking beserta rincian per jamnya (pola header-detail). Total header harus sama dengan jumlah detail. */
public final class RencanaBooking {

    private final Booking booking;
    private final List<DetailBooking> detail;

    public RencanaBooking(Booking booking, List<DetailBooking> detail) {
        if (detail == null || detail.isEmpty()) {
            throw new IllegalArgumentException("Detail booking tidak boleh kosong.");
        }
        BigDecimal jumlah = BigDecimal.ZERO;
        for (DetailBooking d : detail) {
            jumlah = jumlah.add(d.getHarga());
        }
        if (jumlah.compareTo(booking.getTotalBiaya()) != 0) {
            throw new IllegalArgumentException("Total booking tidak sama dengan jumlah detail.");
        }
        this.booking = booking;
        this.detail = Collections.unmodifiableList(new ArrayList<>(detail));
    }

    public Booking getBooking() { return booking; }
    public List<DetailBooking> getDetail() { return detail; }
}

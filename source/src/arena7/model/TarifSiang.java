package arena7.model;

import java.math.BigDecimal;
import java.time.LocalTime;

/** Tarif jam siang: 08.00 sampai sebelum 17.00. */
public class TarifSiang implements Tarif {

    public static final LocalTime MULAI = LocalTime.of(8, 0);
    public static final LocalTime SELESAI = LocalTime.of(17, 0);

    private final BigDecimal harga;

    public TarifSiang(BigDecimal harga) {
        if (harga == null || harga.signum() <= 0) {
            throw new IllegalArgumentException("Harga tarif harus lebih dari 0.");
        }
        this.harga = harga;
    }

    @Override
    public JenisTarif getJenis() {
        return JenisTarif.SIANG;
    }

    @Override
    public BigDecimal hargaPerJam() {
        return harga;
    }

    @Override
    public boolean berlakuPada(LocalTime jam) {
        return !jam.isBefore(MULAI) && jam.isBefore(SELESAI);
    }
}

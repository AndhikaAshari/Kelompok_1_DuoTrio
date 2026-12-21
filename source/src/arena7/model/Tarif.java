package arena7.model;

import java.math.BigDecimal;
import java.time.LocalTime;

/**
 * Kontrak tarif per jam. BookingService menghitung total lewat tipe ini tanpa
 * mengetahui implementasinya (polimorfisme): TarifSiang atau TarifMalam.
 */
public interface Tarif {

    JenisTarif getJenis();

    BigDecimal hargaPerJam();

    /** @return true bila jam mulai sewa (per jam penuh) termasuk dalam rentang tarif ini. */
    boolean berlakuPada(LocalTime jamMulaiSewa);
}

package arena7.model;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDateTime;

/**
 * Besar refund menurut jarak waktu pembatalan ke jam main:
 * minimal 24 jam = 100%, minimal 3 jam = 50%, kurang dari 3 jam = 0%.
 */
public final class AturanRefund {

    private AturanRefund() { }

    public static int persen(LocalDateTime waktuBatal, LocalDateTime waktuMain) {
        long menit = Duration.between(waktuBatal, waktuMain).toMinutes();
        if (menit >= 24 * 60) {
            return 100;
        }
        return menit >= 3 * 60 ? 50 : 0;
    }

    public static BigDecimal nominal(BigDecimal sudahDibayar, int persen) {
        return sudahDibayar.multiply(BigDecimal.valueOf(persen))
                .divide(BigDecimal.valueOf(100), 0, RoundingMode.HALF_UP);
    }
}

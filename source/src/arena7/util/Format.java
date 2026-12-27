package arena7.util;

import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;

/** Format tampilan. Hanya untuk tampilan; nilai uang di basis data tetap DECIMAL. */
public final class Format {

    private Format() { }

    /** 250000 -> "Rp 250.000" */
    public static String rupiah(BigDecimal nilai) {
        DecimalFormatSymbols simbol = new DecimalFormatSymbols(Locale.forLanguageTag("id-ID"));
        simbol.setGroupingSeparator('.');
        return "Rp " + new DecimalFormat("#,##0", simbol).format(nilai);
    }
}

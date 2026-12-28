package arena7.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/** Ketersediaan satu lapangan pada satu tanggal, per jam mulai, lengkap dengan tarif jam tersebut. */
public final class JadwalLapangan {

    public enum StatusJam { KOSONG, TERISI, LEWAT }

    private final Lapangan lapangan;
    private final LocalDate tanggal;
    private final Map<Integer, StatusJam> status;
    private final Map<Integer, BigDecimal> harga;

    public JadwalLapangan(Lapangan lapangan, LocalDate tanggal, Map<Integer, StatusJam> status,
                          Map<Integer, BigDecimal> harga) {
        this.lapangan = lapangan;
        this.tanggal = tanggal;
        this.status = Collections.unmodifiableMap(new LinkedHashMap<>(status));
        this.harga = Collections.unmodifiableMap(new LinkedHashMap<>(harga));
    }

    public Lapangan getLapangan() { return lapangan; }
    public LocalDate getTanggal() { return tanggal; }
    /** Status per jam mulai, urut dari jam buka. */
    public Map<Integer, StatusJam> getStatus() { return status; }
    public StatusJam statusJam(int jam) { return status.get(jam); }
    /** Harga sewa per jam untuk jam mulai tersebut, atau null bila tarif belum diatur. */
    public BigDecimal hargaJam(int jam) { return harga.get(jam); }
}

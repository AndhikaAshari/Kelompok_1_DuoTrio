package arena7.web;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;
import java.util.function.LongSupplier;

/**
 * Membatasi tebakan kata sandi: setelah 5 kegagalan dalam 10 menit untuk satu nomor, login nomor itu
 * dikunci sampai kegagalan tertua keluar dari jendela waktu.
 */
public final class PembatasPercobaan {

    public static final int MAKS_GAGAL = 5;
    public static final long JENDELA_MS = 10L * 60 * 1000;

    private final Map<String, Deque<Long>> gagal = new HashMap<>();
    private final LongSupplier waktu;

    public PembatasPercobaan() {
        this(System::currentTimeMillis);
    }

    public PembatasPercobaan(LongSupplier waktu) {
        this.waktu = waktu;
    }

    public synchronized boolean terkunci(String kunci) {
        return bersihkan(kunci).size() >= MAKS_GAGAL;
    }

    /** Sisa waktu kunci dalam menit (dibulatkan ke atas), 0 bila tidak terkunci. */
    public synchronized long sisaMenit(String kunci) {
        Deque<Long> d = bersihkan(kunci);
        if (d.size() < MAKS_GAGAL) {
            return 0;
        }
        long sisaMs = d.peekFirst() + JENDELA_MS - waktu.getAsLong();
        return Math.max(1, (sisaMs + 59_999) / 60_000);
    }

    public synchronized void catatGagal(String kunci) {
        bersihkan(kunci).addLast(waktu.getAsLong());
    }

    public synchronized void reset(String kunci) {
        gagal.remove(kunci);
    }

    private Deque<Long> bersihkan(String kunci) {
        Deque<Long> d = gagal.computeIfAbsent(kunci, k -> new ArrayDeque<Long>());
        long batas = waktu.getAsLong() - JENDELA_MS;
        while (!d.isEmpty() && d.peekFirst() <= batas) {
            d.removeFirst();
        }
        return d;
    }
}

package arena7.web;

import arena7.model.AkunPelanggan;

import java.security.SecureRandom;
import java.util.Iterator;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.LongSupplier;

/** Menyimpan sesi login di memori. Sesi berakhir 2 jam setelah aktivitas terakhir. */
public final class SesiManager {

    public static final long MASA_BERLAKU_MS = 2L * 60 * 60 * 1000;

    private final Map<String, Sesi> sesi = new ConcurrentHashMap<>();
    private final SecureRandom acak = new SecureRandom();
    private final LongSupplier waktu;

    public SesiManager() {
        this(System::currentTimeMillis);
    }

    /** Konstruktor dengan sumber waktu agar kedaluwarsa dapat diuji. */
    public SesiManager(LongSupplier waktu) {
        this.waktu = waktu;
    }

    /** Sesi baru untuk akun yang berhasil login. Token acak 256 bit dan token CSRF terpisah. */
    public Sesi buat(AkunPelanggan akun) {
        bersihkan();
        Sesi s = new Sesi(tokenAcak(32), akun, tokenAcak(16), waktu.getAsLong() + MASA_BERLAKU_MS);
        sesi.put(s.getToken(), s);
        return s;
    }

    /** @return sesi yang masih berlaku (masa berlakunya diperpanjang), atau null. */
    public Sesi cari(String token) {
        if (token == null || token.isEmpty()) {
            return null;
        }
        Sesi s = sesi.get(token);
        if (s == null) {
            return null;
        }
        long sekarang = waktu.getAsLong();
        if (sekarang > s.getKedaluwarsa()) {
            sesi.remove(token);
            return null;
        }
        s.setKedaluwarsa(sekarang + MASA_BERLAKU_MS);
        return s;
    }

    public void hapus(String token) {
        if (token != null) {
            sesi.remove(token);
        }
    }

    public int jumlahAktif() {
        bersihkan();
        return sesi.size();
    }

    private void bersihkan() {
        long sekarang = waktu.getAsLong();
        Iterator<Sesi> it = sesi.values().iterator();
        while (it.hasNext()) {
            if (sekarang > it.next().getKedaluwarsa()) {
                it.remove();
            }
        }
    }

    private String tokenAcak(int byteCount) {
        byte[] b = new byte[byteCount];
        acak.nextBytes(b);
        StringBuilder sb = new StringBuilder();
        for (byte x : b) {
            sb.append(String.format("%02x", x));
        }
        return sb.toString();
    }
}

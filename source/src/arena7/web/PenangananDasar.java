package arena7.web;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

/**
 * Kelas dasar semua halaman website (pola template method). Kelas dasar mengurus hal yang sama untuk setiap
 * halaman: membaca permintaan, mencari sesi, memeriksa login, memeriksa token CSRF pada POST, menangkap
 * kesalahan, dan mengirim jawaban dengan header keamanan. Subclass hanya mengisi jalur() dan tangani().
 */
public abstract class PenangananDasar implements HttpHandler {

    public static final String NAMA_COOKIE = "SID";

    protected final SesiManager sesiManager;

    protected PenangananDasar(SesiManager sesiManager) {
        this.sesiManager = sesiManager;
    }

    /** Jalur tepat yang dilayani, misalnya "/masuk". */
    protected abstract String jalur();

    /** Isi halaman. sesi null bila pengunjung belum login. */
    protected abstract Tanggapan tangani(Permintaan permintaan, Sesi sesi) throws Exception;

    /** Halaman yang hanya boleh dibuka setelah login. */
    protected boolean butuhLogin() {
        return false;
    }

    protected boolean metodeDiizinkan(String metode) {
        return "GET".equals(metode) || "POST".equals(metode);
    }

    @Override
    public final void handle(HttpExchange ex) throws IOException {
        Tanggapan t;
        try {
            Permintaan p = new Permintaan(ex);
            Sesi sesi = sesiManager.cari(p.cookie(NAMA_COOKIE));
            if (!p.getJalur().equals(jalur())) {
                t = halamanGalat(404, "Halaman tidak ditemukan.", sesi);
            } else if (!metodeDiizinkan(p.getMetode())) {
                t = halamanGalat(405, "Metode tidak diizinkan.", sesi);
            } else if (butuhLogin() && sesi == null) {
                t = Tanggapan.alihkan("/masuk");
            } else if (butuhLogin() && "POST".equals(p.getMetode()) && !csrfSah(p, sesi)) {
                t = halamanGalat(403, "Permintaan ditolak (token keamanan tidak cocok). Muat ulang halaman lalu coba lagi.", sesi);
            } else {
                t = tangani(p, sesi);
            }
        } catch (PermintaanDitolakException e) {
            t = halamanGalat(e.getStatus(), e.getMessage(), null);
        } catch (Exception e) {
            System.err.println("[web] Kesalahan tak terduga: " + e);
            e.printStackTrace();
            t = halamanGalat(500, "Terjadi kesalahan pada server. Coba lagi beberapa saat, atau hubungi petugas.", null);
        }
        kirim(ex, t);
    }

    protected static Tanggapan halamanGalat(int status, String pesan, Sesi sesi) {
        String isi = "<div class=\"kartu\"><h1>Maaf</h1>" + Halaman.pesan("galat", pesan)
                + "<a class=\"tombol\" href=\"/jadwal\">Kembali ke jadwal</a></div>";
        return Tanggapan.html(status, Halaman.layout("Kesalahan", sesi, isi));
    }

    /** Basis data tidak dapat dihubungi: pesan ramah, bukan jejak kesalahan. */
    protected static Tanggapan layananTerganggu(Sesi sesi) {
        return halamanGalat(503, "Layanan data sedang tidak tersedia. Coba lagi beberapa saat, atau hubungi petugas GOR.", sesi);
    }

    private static boolean csrfSah(Permintaan p, Sesi sesi) {
        byte[] a = p.form("csrf").getBytes(StandardCharsets.UTF_8);
        byte[] b = sesi.getCsrf().getBytes(StandardCharsets.UTF_8);
        return MessageDigest.isEqual(a, b);
    }

    public static String cookieSesi(String token) {
        return NAMA_COOKIE + "=" + token + "; Path=/; HttpOnly; SameSite=Lax; Max-Age="
                + (SesiManager.MASA_BERLAKU_MS / 1000);
    }

    public static String cookieHapus() {
        return NAMA_COOKIE + "=; Path=/; HttpOnly; SameSite=Lax; Max-Age=0";
    }

    private static void kirim(HttpExchange ex, Tanggapan t) throws IOException {
        ex.getResponseHeaders().set("Cache-Control", "no-store");
        ex.getResponseHeaders().set("X-Content-Type-Options", "nosniff");
        ex.getResponseHeaders().set("X-Frame-Options", "DENY");
        ex.getResponseHeaders().set("Referrer-Policy", "same-origin");
        ex.getResponseHeaders().set("Content-Security-Policy",
                "default-src 'none'; style-src 'unsafe-inline'; form-action 'self'; base-uri 'none'; frame-ancestors 'none'");
        for (String c : t.getCookie()) {
            ex.getResponseHeaders().add("Set-Cookie", c);
        }
        if (t.isPengalihan()) {
            ex.getResponseHeaders().set("Location", t.getLokasi());
            ex.sendResponseHeaders(t.getStatus(), -1);
            ex.close();
            return;
        }
        byte[] isi = t.getIsi().getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().set("Content-Type", "text/html; charset=utf-8");
        ex.sendResponseHeaders(t.getStatus(), isi.length);
        try (OutputStream out = ex.getResponseBody()) {
            out.write(isi);
        }
    }
}

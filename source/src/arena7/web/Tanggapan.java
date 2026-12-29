package arena7.web;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Hasil penanganan sebuah permintaan: kode status, isi HTML atau alamat pengalihan, dan cookie yang diatur. */
public final class Tanggapan {

    private final int status;
    private final String isi;
    private final String lokasi;
    private final List<String> cookie = new ArrayList<>();

    private Tanggapan(int status, String isi, String lokasi) {
        this.status = status;
        this.isi = isi;
        this.lokasi = lokasi;
    }

    public static Tanggapan html(String isi) {
        return new Tanggapan(200, isi, null);
    }

    public static Tanggapan html(int status, String isi) {
        return new Tanggapan(status, isi, null);
    }

    /** Pengalihan 303 (See Other), dipakai setelah POST agar muat ulang halaman tidak mengulang kiriman. */
    public static Tanggapan alihkan(String lokasi) {
        return new Tanggapan(303, "", lokasi);
    }

    public Tanggapan denganCookie(String headerSetCookie) {
        cookie.add(headerSetCookie);
        return this;
    }

    public int getStatus() { return status; }
    public String getIsi() { return isi; }
    public String getLokasi() { return lokasi; }
    public boolean isPengalihan() { return lokasi != null; }
    public List<String> getCookie() { return Collections.unmodifiableList(cookie); }
}

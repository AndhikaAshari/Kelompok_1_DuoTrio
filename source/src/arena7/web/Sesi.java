package arena7.web;

import arena7.model.AkunPelanggan;

/** Sesi login satu pelanggan: akun, token CSRF, waktu kedaluwarsa, dan satu pesan singkat (flash). */
public final class Sesi {

    private final String token;
    private final AkunPelanggan akun;
    private final String csrf;
    private volatile long kedaluwarsa;
    private String flashJenis;
    private String flashPesan;

    Sesi(String token, AkunPelanggan akun, String csrf, long kedaluwarsa) {
        this.token = token;
        this.akun = akun;
        this.csrf = csrf;
        this.kedaluwarsa = kedaluwarsa;
    }

    public String getToken() { return token; }
    public AkunPelanggan getAkun() { return akun; }
    public String getCsrf() { return csrf; }
    long getKedaluwarsa() { return kedaluwarsa; }
    void setKedaluwarsa(long nilai) { kedaluwarsa = nilai; }

    /** Pesan yang ditampilkan sekali pada halaman berikutnya. jenis: sukses, galat, atau info. */
    public synchronized void setFlash(String jenis, String pesan) {
        flashJenis = jenis;
        flashPesan = pesan;
    }

    /** @return {jenis, pesan} lalu menghapusnya, atau null bila tidak ada. */
    public synchronized String[] ambilFlash() {
        if (flashPesan == null) {
            return null;
        }
        String[] hasil = {flashJenis, flashPesan};
        flashJenis = null;
        flashPesan = null;
        return hasil;
    }
}

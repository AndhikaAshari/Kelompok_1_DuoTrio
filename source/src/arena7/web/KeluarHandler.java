package arena7.web;

/** Logout. Hanya POST (dengan token CSRF) agar tidak dapat dipicu lewat tautan atau gambar dari situs lain. */
public class KeluarHandler extends PenangananDasar {

    public KeluarHandler(SesiManager sesiManager) {
        super(sesiManager);
    }

    @Override protected String jalur() { return "/keluar"; }
    @Override protected boolean butuhLogin() { return true; }
    @Override protected boolean metodeDiizinkan(String metode) { return "POST".equals(metode); }

    @Override
    protected Tanggapan tangani(Permintaan p, Sesi sesi) {
        sesiManager.hapus(sesi.getToken());
        return Tanggapan.alihkan("/masuk").denganCookie(cookieHapus());
    }
}

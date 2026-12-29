package arena7.web;

import arena7.dao.DAOException;
import arena7.model.AkunPelanggan;
import arena7.service.AutentikasiException;
import arena7.service.PelangganAuthService;
import arena7.service.ValidasiException;

/** Login pelanggan dengan nomor HP dan kata sandi. Percobaan gagal dibatasi (PembatasPercobaan). */
public class MasukHandler extends PenangananDasar {

    private final PelangganAuthService auth;
    private final PembatasPercobaan pembatas;

    public MasukHandler(SesiManager sesiManager, PelangganAuthService auth, PembatasPercobaan pembatas) {
        super(sesiManager);
        this.auth = auth;
        this.pembatas = pembatas;
    }

    @Override protected String jalur() { return "/masuk"; }

    @Override
    protected Tanggapan tangani(Permintaan p, Sesi sesi) {
        if (sesi != null) {
            return Tanggapan.alihkan("/jadwal");
        }
        if (!"POST".equals(p.getMetode())) {
            return Tanggapan.html(formulir("", null));
        }
        String hp = p.form("hp");
        String kunci = PelangganAuthService.normalisasiTelepon(hp);
        if (pembatas.terkunci(kunci)) {
            return Tanggapan.html(429, formulir(hp, "Terlalu banyak percobaan gagal. Coba lagi dalam "
                    + pembatas.sisaMenit(kunci) + " menit."));
        }
        try {
            AkunPelanggan akun = auth.login(hp, p.form("sandi"));
            pembatas.reset(kunci);
            Sesi baru = sesiManager.buat(akun);          // sesi baru setiap login (mencegah session fixation)
            baru.setFlash("sukses", "Selamat datang kembali, " + akun.getNama() + ".");
            return Tanggapan.alihkan("/jadwal").denganCookie(cookieSesi(baru.getToken()));
        } catch (ValidasiException e) {
            return Tanggapan.html(400, formulir(hp, e.getMessage()));
        } catch (AutentikasiException e) {
            pembatas.catatGagal(kunci);
            return Tanggapan.html(401, formulir(hp, e.getMessage()));
        } catch (DAOException e) {
            return layananTerganggu(null);
        }
    }

    private String formulir(String hp, String galat) {
        StringBuilder sb = new StringBuilder("<div class=\"kartu\"><h1>Masuk</h1>");
        if (galat != null) {
            sb.append(Halaman.pesan("galat", galat));
        }
        sb.append("<form method=\"post\" action=\"/masuk\">")
          .append("<label for=\"hp\">Nomor HP</label>")
          .append("<input id=\"hp\" name=\"hp\" type=\"tel\" inputmode=\"tel\" maxlength=\"20\" autocomplete=\"tel\" placeholder=\"081234567890\" required value=\"").append(Halaman.esc(hp)).append("\">")
          .append("<label for=\"sandi\">Kata sandi</label>")
          .append("<input id=\"sandi\" name=\"sandi\" type=\"password\" maxlength=\"64\" autocomplete=\"current-password\" required>")
          .append("<button class=\"tombol penuh\" type=\"submit\">Masuk</button></form>")
          .append("<p class=\"redup\">Belum punya akun? <a href=\"/daftar\">Daftar</a></p></div>");
        return Halaman.layout("Masuk", null, sb.toString());
    }
}

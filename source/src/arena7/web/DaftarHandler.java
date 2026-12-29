package arena7.web;

import arena7.dao.DAOException;
import arena7.model.AkunPelanggan;
import arena7.service.PelangganAuthService;
import arena7.service.ValidasiException;

/** Pendaftaran akun pelanggan. Setelah berhasil, pelanggan langsung masuk. */
public class DaftarHandler extends PenangananDasar {

    private final PelangganAuthService auth;

    public DaftarHandler(SesiManager sesiManager, PelangganAuthService auth) {
        super(sesiManager);
        this.auth = auth;
    }

    @Override protected String jalur() { return "/daftar"; }

    @Override
    protected Tanggapan tangani(Permintaan p, Sesi sesi) {
        if (sesi != null) {
            return Tanggapan.alihkan("/jadwal");
        }
        if (!"POST".equals(p.getMetode())) {
            return Tanggapan.html(formulir("", "", "", null));
        }
        try {
            AkunPelanggan akun = auth.daftar(p.form("nama"), p.form("hp"), p.form("email"),
                    p.form("sandi"), p.form("konfirmasi"));
            Sesi baru = sesiManager.buat(akun);
            baru.setFlash("sukses", "Akun berhasil dibuat. Selamat datang, " + akun.getNama() + "!");
            return Tanggapan.alihkan("/jadwal").denganCookie(cookieSesi(baru.getToken()));
        } catch (ValidasiException e) {
            return Tanggapan.html(400, formulir(p.form("nama"), p.form("hp"), p.form("email"), e.getMessage()));
        } catch (DAOException e) {
            return layananTerganggu(null);
        }
    }

    private String formulir(String nama, String hp, String email, String galat) {
        StringBuilder sb = new StringBuilder("<div class=\"kartu\"><h1>Daftar Akun</h1>");
        if (galat != null) {
            sb.append(Halaman.pesan("galat", galat));
        }
        sb.append("<form method=\"post\" action=\"/daftar\" autocomplete=\"on\">")
          .append("<label for=\"nama\">Nama lengkap</label>")
          .append("<input id=\"nama\" name=\"nama\" maxlength=\"100\" autocomplete=\"name\" required value=\"").append(Halaman.esc(nama)).append("\">")
          .append("<label for=\"hp\">Nomor HP</label>")
          .append("<input id=\"hp\" name=\"hp\" type=\"tel\" inputmode=\"tel\" maxlength=\"20\" autocomplete=\"tel\" placeholder=\"081234567890\" required value=\"").append(Halaman.esc(hp)).append("\">")
          .append("<label for=\"email\">Email (opsional)</label>")
          .append("<input id=\"email\" name=\"email\" type=\"email\" maxlength=\"100\" autocomplete=\"email\" value=\"").append(Halaman.esc(email)).append("\">")
          .append("<label for=\"sandi\">Kata sandi (8-64 karakter, huruf dan angka)</label>")
          .append("<input id=\"sandi\" name=\"sandi\" type=\"password\" maxlength=\"64\" autocomplete=\"new-password\" required>")
          .append("<label for=\"konfirmasi\">Ulangi kata sandi</label>")
          .append("<input id=\"konfirmasi\" name=\"konfirmasi\" type=\"password\" maxlength=\"64\" autocomplete=\"new-password\" required>")
          .append("<button class=\"tombol penuh\" type=\"submit\">Daftar</button></form>")
          .append("<p class=\"redup\">Sudah punya akun? <a href=\"/masuk\">Masuk</a></p></div>");
        return Halaman.layout("Daftar", null, sb.toString());
    }
}

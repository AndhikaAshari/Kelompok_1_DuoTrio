import arena7.model.AkunPelanggan;
import arena7.web.Halaman;
import arena7.web.Permintaan;
import arena7.web.PermintaanDitolakException;
import arena7.web.Sesi;
import arena7.web.SesiManager;
import arena7.web.Tanggapan;

import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Uji dasar website tanpa basis data dan tanpa server: pengaman HTML, penguraian formulir, sesi, dan kerangka halaman.
 * Jalankan dari folder source/ : java -cp out CekWebDasar
 */
public class CekWebDasar {
    static int lulus = 0, gagal = 0;

    static void cek(String nama, boolean ok) {
        System.out.println((ok ? "[LULUS] " : "[GAGAL] ") + nama);
        if (ok) lulus++; else gagal++;
    }

    public static void main(String[] args) throws Exception {
        // ---- pengaman HTML
        cek("esc: tag script dinetralkan", Halaman.esc("<script>alert(1)</script>").equals("&lt;script&gt;alert(1)&lt;/script&gt;"));
        cek("esc: tanda kutip ganda dan tunggal", Halaman.esc("a\"b'c").equals("a&quot;b&#39;c"));
        cek("esc: ampersand dahulu, tidak ganda", Halaman.esc("a&b").equals("a&amp;b") && Halaman.esc("&lt;").equals("&amp;lt;"));
        cek("esc: null menjadi kosong", Halaman.esc(null).isEmpty());
        cek("esc: huruf biasa dan Unicode tetap", Halaman.esc("Gita Permata \u00e9").equals("Gita Permata \u00e9"));
        cek("pesan: isi dan kelas diamankan", Halaman.pesan("galat", "<b>x</b>").contains("&lt;b&gt;") && !Halaman.pesan("galat", "<b>x</b>").contains("<b>"));

        // ---- penguraian formulir
        Map<String, String> f = Permintaan.uraikan("a=1&b=dua+kata&c=%C3%A9&d&e=%26%3D");
        cek("uraikan: nilai biasa", f.get("a").equals("1"));
        cek("uraikan: + menjadi spasi", f.get("b").equals("dua kata"));
        cek("uraikan: UTF-8 (%C3%A9 = \u00e9)", f.get("c").equals("\u00e9"));
        cek("uraikan: nama tanpa nilai = kosong", f.get("d").equals(""));
        cek("uraikan: %26 dan %3D didekode menjadi & dan =", f.get("e").equals("&="));
        cek("uraikan: nama sama berulang, yang pertama dipakai", Permintaan.uraikan("x=1&x=2").get("x").equals("1"));
        cek("uraikan: teks kosong/null menghasilkan peta kosong", Permintaan.uraikan("").isEmpty() && Permintaan.uraikan(null).isEmpty());
        boolean ditolak = false; int status = 0;
        try { Permintaan.uraikan("a=%zz"); } catch (PermintaanDitolakException e) { ditolak = true; status = e.getStatus(); }
        cek("uraikan: persen rusak ditolak dengan status 400", ditolak && status == 400);

        // ---- sesi
        AtomicLong waktu = new AtomicLong(1_000_000L);
        SesiManager sm = new SesiManager(waktu::get);
        AkunPelanggan akun = new AkunPelanggan(7, "Gita", "081234567890");
        Sesi a = sm.buat(akun), b = sm.buat(akun);
        cek("sesi: token 64 hex, CSRF 32 hex", a.getToken().matches("[0-9a-f]{64}") && a.getCsrf().matches("[0-9a-f]{32}"));
        cek("sesi: token dan CSRF unik per sesi", !a.getToken().equals(b.getToken()) && !a.getCsrf().equals(b.getCsrf()) && !a.getToken().equals(a.getCsrf()));
        cek("sesi: cari token valid mengembalikan sesi yang sama", sm.cari(a.getToken()) == a);
        cek("sesi: token kosong/acak/null tidak menemukan apa pun", sm.cari("") == null && sm.cari("abc") == null && sm.cari(null) == null);
        waktu.addAndGet(SesiManager.MASA_BERLAKU_MS - 1000);
        cek("sesi: masih berlaku sebelum batas, dan diperpanjang", sm.cari(a.getToken()) != null);
        waktu.addAndGet(SesiManager.MASA_BERLAKU_MS - 1000);
        cek("sesi: aktif terus-menerus tetap berlaku (perpanjangan bergeser)", sm.cari(a.getToken()) != null);
        waktu.addAndGet(SesiManager.MASA_BERLAKU_MS + 1);
        cek("sesi: lewat masa berlaku tanpa aktivitas -> null", sm.cari(a.getToken()) == null);
        cek("sesi: sesi lain yang tidak aktif juga kedaluwarsa dan dibersihkan", sm.cari(b.getToken()) == null && sm.jumlahAktif() == 0);
        Sesi c = sm.buat(akun);
        sm.hapus(c.getToken());
        cek("sesi: hapus (logout) membuat token tidak berlaku", sm.cari(c.getToken()) == null);
        sm.hapus("tidak-ada"); sm.hapus(null);
        cek("sesi: hapus token tidak dikenal tidak menimbulkan error", true);

        // ---- flash
        Sesi d = sm.buat(akun);
        cek("flash: kosong pada awalnya", d.ambilFlash() == null);
        d.setFlash("sukses", "Tersimpan");
        String[] fl = d.ambilFlash();
        cek("flash: terambil sekali, lalu hilang", fl != null && fl[0].equals("sukses") && fl[1].equals("Tersimpan") && d.ambilFlash() == null);

        // ---- kerangka halaman
        String tamu = Halaman.layout("Masuk", null, "<p>isi</p>");
        cek("layout: viewport HP, bahasa Indonesia, UTF-8", tamu.contains("name=\"viewport\" content=\"width=device-width, initial-scale=1\"") && tamu.contains("lang=\"id\"") && tamu.contains("charset=\"utf-8\""));
        cek("layout tamu: ada Masuk dan Daftar, tidak ada tombol Keluar", tamu.contains("href=\"/masuk\"") && tamu.contains("href=\"/daftar\"") && !tamu.contains("action=\"/keluar\""));
        Sesi e = sm.buat(new AkunPelanggan(8, "<b>Eko</b>", "081111111111"));
        e.setFlash("sukses", "Halo <i>dunia</i>");
        String masuk = Halaman.layout("Riwayat", e, "<p>isi</p>");
        cek("layout pelanggan: menu, tombol Keluar (POST) membawa token CSRF", masuk.contains("href=\"/booking\"") && masuk.contains("action=\"/keluar\"") && masuk.contains("name=\"csrf\" value=\"" + e.getCsrf() + "\""));
        cek("layout pelanggan: nama dan flash diamankan dari HTML", masuk.contains("&lt;b&gt;Eko&lt;/b&gt;") && masuk.contains("Halo &lt;i&gt;dunia&lt;/i&gt;") && !masuk.contains("<b>Eko"));
        cek("layout: flash hanya tampil sekali", !Halaman.layout("Riwayat", e, "x").contains("Halo &lt;i&gt;"));
        cek("layout: judul diamankan", Halaman.layout("<x>", null, "").contains("<title>&lt;x&gt; - Arena 7</title>"));

        // ---- tanggapan
        Tanggapan alih = Tanggapan.alihkan("/jadwal");
        cek("tanggapan: pengalihan memakai status 303 dan lokasi", alih.getStatus() == 303 && alih.isPengalihan() && alih.getLokasi().equals("/jadwal"));
        Tanggapan ok = Tanggapan.html("x").denganCookie("SID=1");
        cek("tanggapan: html 200 dengan cookie", ok.getStatus() == 200 && !ok.isPengalihan() && ok.getCookie().size() == 1);
        cek("cookie sesi: HttpOnly, SameSite=Lax, Max-Age 7200", arena7.web.PenangananDasar.cookieSesi("t").contains("HttpOnly") && arena7.web.PenangananDasar.cookieSesi("t").contains("SameSite=Lax") && arena7.web.PenangananDasar.cookieSesi("t").contains("Max-Age=7200"));
        cek("cookie hapus: Max-Age=0", arena7.web.PenangananDasar.cookieHapus().contains("Max-Age=0"));

        System.out.println("\nHasil: " + lulus + " lulus, " + gagal + " gagal");
        if (gagal > 0) System.exit(1);
    }
}

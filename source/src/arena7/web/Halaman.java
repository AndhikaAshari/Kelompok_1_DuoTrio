package arena7.web;

/** Pembentuk kerangka HTML (tampilan HP lebih dulu) dan pengaman keluaran. */
public final class Halaman {

    private Halaman() { }

    /** Mengamankan teks dari pengguna sebelum masuk ke HTML (mencegah XSS). */
    public static String esc(String teks) {
        if (teks == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder(teks.length() + 16);
        for (int i = 0; i < teks.length(); i++) {
            char c = teks.charAt(i);
            switch (c) {
                case '&': sb.append("&amp;"); break;
                case '<': sb.append("&lt;"); break;
                case '>': sb.append("&gt;"); break;
                case '"': sb.append("&quot;"); break;
                case '\'': sb.append("&#39;"); break;
                default: sb.append(c);
            }
        }
        return sb.toString();
    }

    public static String pesan(String jenis, String teks) {
        return "<div class=\"pesan " + esc(jenis) + "\" role=\"alert\">" + esc(teks) + "</div>";
    }

    /** Isian tersembunyi berisi token CSRF untuk setiap formulir POST yang butuh login. */
    public static String csrf(Sesi sesi) {
        return "<input type=\"hidden\" name=\"csrf\" value=\"" + esc(sesi.getCsrf()) + "\">";
    }

    /**
     * Halaman lengkap. Bila sesi tidak null: menu pelanggan, tombol keluar, dan pesan flash (ditampilkan sekali).
     */
    public static String layout(String judul, Sesi sesi, String isi) {
        StringBuilder nav = new StringBuilder();
        nav.append("<a href=\"/jadwal\">Jadwal</a>");
        if (sesi != null) {
            nav.append("<a href=\"/booking\">Booking</a><a href=\"/riwayat\">Riwayat</a>")
               .append("<form method=\"post\" action=\"/keluar\" class=\"inline\">").append(csrf(sesi))
               .append("<button type=\"submit\">Keluar</button></form>");
        } else {
            nav.append("<a href=\"/masuk\">Masuk</a><a href=\"/daftar\">Daftar</a>");
        }
        String sapa = sesi == null ? "" : "<div class=\"sapa\">Halo, " + esc(sesi.getAkun().getNama()) + "</div>";
        String flash = "";
        if (sesi != null) {
            String[] f = sesi.ambilFlash();
            if (f != null) {
                flash = pesan(f[0], f[1]);
            }
        }
        return "<!DOCTYPE html>\n<html lang=\"id\">\n<head>\n<meta charset=\"utf-8\">\n"
                + "<meta name=\"viewport\" content=\"width=device-width, initial-scale=1\">\n"
                + "<title>" + esc(judul) + " - Arena 7</title>\n<style>" + CSS + "</style>\n</head>\n<body>\n"
                + "<header><div class=\"merek\">Arena 7 <small>Sewa Lapangan Futsal</small></div>" + sapa
                + "<nav>" + nav + "</nav></header>\n<main>" + flash + isi + "</main>\n"
                + "<footer>GOR Arena 7 &middot; Pembayaran DP dan pelunasan dilakukan langsung ke petugas.</footer>\n"
                + "</body>\n</html>\n";
    }

    private static final String CSS =
            ":root{--hijau:#00695c;--merah:#c62828;--teks:#212121}"
            + "*{box-sizing:border-box}"
            + "body{margin:0;font-family:system-ui,-apple-system,'Segoe UI',Roboto,sans-serif;background:#f5f7f8;color:var(--teks);line-height:1.45}"
            + "header{background:var(--hijau);color:#fff;padding:.6rem 1rem}"
            + ".merek{font-weight:700;font-size:1.2rem}.merek small{font-weight:400;font-size:.8rem;opacity:.85;margin-left:.4rem}"
            + ".sapa{font-size:.9rem;opacity:.9}"
            + "nav{display:flex;flex-wrap:wrap;gap:0 1rem;align-items:center}"
            + "nav a,nav button{color:#fff;background:none;border:0;font:inherit;padding:.5rem 0;min-height:44px;text-decoration:underline;cursor:pointer}"
            + "form.inline{display:inline;margin:0}"
            + "main{max-width:560px;margin:0 auto;padding:1rem}"
            + "footer{max-width:560px;margin:0 auto;padding:1rem;font-size:.8rem;color:#607d8b}"
            + ".kartu{background:#fff;border-radius:10px;padding:1rem;margin-bottom:1rem;box-shadow:0 1px 3px rgba(0,0,0,.12)}"
            + "h1{font-size:1.35rem;margin:.2rem 0 .8rem}h2{font-size:1.1rem;margin:.1rem 0 .5rem}"
            + "label{display:block;margin:.7rem 0 .25rem;font-weight:600}"
            + "input[type=hidden]{display:none}"
            + "input,select{width:100%;min-height:46px;padding:.55rem .7rem;font-size:1rem;border:1px solid #90a4ae;border-radius:8px;background:#fff}"
            + ".tombol{display:inline-block;min-height:46px;padding:.65rem 1.1rem;font-size:1rem;font-weight:600;border:0;border-radius:8px;"
            + "background:var(--hijau);color:#fff;cursor:pointer;text-decoration:none;text-align:center}"
            + ".tombol.sekunder{background:#546e7a}.tombol.bahaya{background:var(--merah)}.tombol.penuh{width:100%;margin-top:1rem}"
            + ".pesan{padding:.7rem .9rem;border-radius:8px;margin-bottom:1rem}"
            + ".sukses{background:#e8f5e9;color:#1b5e20}.galat{background:#ffebee;color:#b71c1c}.info{background:#e3f2fd;color:#0d47a1}"
            + ".slot{display:grid;grid-template-columns:repeat(4,1fr);gap:.4rem;margin-top:.5rem}"
            + ".slot a,.slot span{display:block;text-align:center;padding:.65rem 0;border-radius:8px;font-size:.95rem;text-decoration:none;min-height:44px}"
            + ".slot .kosong{background:#e8f5e9;color:#1b5e20;border:1px solid #a5d6a7}"
            + ".slot .terisi{background:#cfd8dc;color:#546e7a}.slot .lewat{background:#f5f5f5;color:#b0bec5}"
            + ".lencana{display:inline-block;padding:.15rem .6rem;border-radius:99px;font-size:.8rem;font-weight:600;background:#eceff1}"
            + ".lencana.MENUNGGU_DP{background:#fff3e0;color:#e65100}.lencana.TERKONFIRMASI{background:#e3f2fd;color:#0d47a1}"
            + ".lencana.LUNAS{background:#e8f5e9;color:#1b5e20}.lencana.DIBATALKAN{background:#ffebee;color:#b71c1c}"
            + ".baris{display:flex;justify-content:space-between;gap:.5rem;margin:.2rem 0}.redup{color:#607d8b;font-size:.9rem}"
            + "table{width:100%;border-collapse:collapse}td,th{padding:.35rem .2rem;text-align:left;border-bottom:1px solid #eceff1}"
            + "@media (min-width:600px){.slot{grid-template-columns:repeat(5,1fr)}}";
}

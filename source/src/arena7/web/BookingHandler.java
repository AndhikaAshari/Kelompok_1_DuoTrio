package arena7.web;

import arena7.dao.DAOException;
import arena7.model.Booking;
import arena7.model.DetailBooking;
import arena7.model.Lapangan;
import arena7.model.RencanaBooking;
import arena7.service.BookingService;
import arena7.service.LapanganService;
import arena7.service.ValidasiException;

import java.time.LocalDate;
import java.util.List;

/**
 * Pemesanan lapangan oleh pelanggan dalam dua langkah: isi formulir, tinjau rincian (belum disimpan),
 * lalu konfirmasi. Semua aturan (bentrok, tarif, batas tanggal) dijalankan BookingService yang sama
 * dengan aplikasi petugas.
 */
public class BookingHandler extends PenangananDasar {

    private final BookingService bookingService;
    private final LapanganService lapanganService;

    public BookingHandler(SesiManager sesiManager, BookingService bookingService, LapanganService lapanganService) {
        super(sesiManager);
        this.bookingService = bookingService;
        this.lapanganService = lapanganService;
    }

    @Override protected String jalur() { return "/booking"; }
    @Override protected boolean butuhLogin() { return true; }

    @Override
    protected Tanggapan tangani(Permintaan p, Sesi sesi) {
        try {
            if (!"POST".equals(p.getMetode())) {
                String tgl = p.query("tanggal").isEmpty() ? LocalDate.now().plusDays(1).toString() : p.query("tanggal");
                String jam = p.query("jam").isEmpty() ? "19:00" : p.query("jam");
                return Tanggapan.html(formulir(sesi, p.query("lapangan"), tgl, jam,
                        p.query("durasi").isEmpty() ? "1" : p.query("durasi"), null));
            }
            String lapangan = p.form("lapangan"), tanggal = p.form("tanggal"), jam = p.form("jam"), durasi = p.form("durasi");
            int idLapangan = angka(lapangan);
            int idPelanggan = sesi.getAkun().getIdPelanggan();
            try {
                if ("simpan".equals(p.form("aksi"))) {
                    RencanaBooking r = bookingService.buatBookingPelanggan(idPelanggan, idLapangan, tanggal, jam, durasi);
                    Booking b = r.getBooking();
                    sesi.setFlash("sukses", "Booking " + b.getKodeBooking() + " berhasil dibuat. Bayar DP "
                            + Pemformat.rupiah(b.hitungDp()) + " ke petugas sebelum " + Pemformat.waktu(b.getBatasDp())
                            + ", atau booking dibatalkan otomatis.");
                    return Tanggapan.alihkan("/riwayat");
                }
                RencanaBooking r = bookingService.susunBookingPelanggan(idPelanggan, idLapangan, tanggal, jam, durasi);
                return Tanggapan.html(tinjau(sesi, r, lapangan, tanggal, jam, durasi));
            } catch (ValidasiException e) {
                return Tanggapan.html(400, formulir(sesi, lapangan, tanggal, jam, durasi, e.getMessage()));
            }
        } catch (DAOException e) {
            return layananTerganggu(sesi);
        }
    }

    private static int angka(String teks) {
        try {
            return Integer.parseInt(teks.trim());
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private String formulir(Sesi sesi, String lapangan, String tanggal, String jam, String durasi, String galat)
            throws DAOException {
        StringBuilder sb = new StringBuilder("<div class=\"kartu\"><h1>Booking Lapangan</h1>");
        if (galat != null) {
            sb.append(Halaman.pesan("galat", galat));
        }
        sb.append("<form method=\"post\" action=\"/booking\">").append(Halaman.csrf(sesi))
          .append("<input type=\"hidden\" name=\"aksi\" value=\"tinjau\">")
          .append("<label for=\"lapangan\">Lapangan</label><select id=\"lapangan\" name=\"lapangan\" required>");
        for (Lapangan l : lapanganService.daftarAktif()) {
            sb.append("<option value=\"").append(l.getIdLapangan()).append("\"")
              .append(String.valueOf(l.getIdLapangan()).equals(lapangan.trim()) ? " selected" : "").append(">")
              .append(Halaman.esc(l.toString())).append("</option>");
        }
        sb.append("</select><label for=\"tanggal\">Tanggal main</label>")
          .append("<input id=\"tanggal\" name=\"tanggal\" type=\"date\" required value=\"").append(Halaman.esc(tanggal))
          .append("\" min=\"").append(LocalDate.now()).append("\" max=\"")
          .append(LocalDate.now().plusDays(BookingService.HARI_KE_DEPAN_MAKS)).append("\">")
          .append("<label for=\"jam\">Jam mulai</label><select id=\"jam\" name=\"jam\" required>");
        for (int h = 8; h <= 22; h++) {
            String j = Pemformat.jam(h);
            sb.append("<option value=\"").append(j).append("\"").append(j.equals(jam.trim()) ? " selected" : "").append(">")
              .append(j).append("</option>");
        }
        sb.append("</select><label for=\"durasi\">Durasi</label><select id=\"durasi\" name=\"durasi\" required>");
        for (int d = BookingService.DURASI_MIN; d <= BookingService.DURASI_MAKS; d++) {
            sb.append("<option value=\"").append(d).append("\"").append(String.valueOf(d).equals(durasi.trim()) ? " selected" : "")
              .append(">").append(d).append(" jam</option>");
        }
        sb.append("</select><button class=\"tombol penuh\" type=\"submit\">Lihat rincian</button></form>")
          .append("<p class=\"redup\">Anda belum membayar apa pun pada langkah ini. Rincian biaya ditampilkan dulu sebelum disimpan.</p></div>");
        return Halaman.layout("Booking", sesi, sb.toString());
    }

    private String tinjau(Sesi sesi, RencanaBooking r, String lapangan, String tanggal, String jam, String durasi)
            throws DAOException {
        Booking b = r.getBooking();
        String namaLapangan = "Lapangan " + b.getIdLapangan();
        for (Lapangan l : lapanganService.daftarAktif()) {
            if (l.getIdLapangan() == b.getIdLapangan()) {
                namaLapangan = l.getNamaLapangan();
            }
        }
        StringBuilder sb = new StringBuilder("<div class=\"kartu\"><h1>Periksa Pesanan</h1>");
        sb.append("<div class=\"baris\"><span>Lapangan</span><strong>").append(Halaman.esc(namaLapangan)).append("</strong></div>")
          .append("<div class=\"baris\"><span>Tanggal</span><strong>").append(Pemformat.tanggal(b.getTanggalMain())).append("</strong></div>")
          .append("<div class=\"baris\"><span>Jam</span><strong>").append(Pemformat.jam(b.getJamMulai())).append(" - ")
          .append(Pemformat.jam(b.getJamSelesai())).append(" (").append(b.getDurasiJam()).append(" jam)</strong></div>")
          .append("<table><tbody>");
        for (DetailBooking d : r.getDetail()) {
            sb.append("<tr><td>").append(Pemformat.jam(d.getJamMulai())).append("-").append(Pemformat.jam(d.getJamSelesai()))
              .append("</td><td>Tarif ").append(d.getJenisTarif().name().toLowerCase()).append("</td><td>")
              .append(Pemformat.rupiah(d.getHarga())).append("</td></tr>");
        }
        sb.append("</tbody></table>")
          .append("<div class=\"baris\"><span>Total biaya</span><strong>").append(Pemformat.rupiah(b.getTotalBiaya())).append("</strong></div>")
          .append("<div class=\"baris\"><span>DP (30%)</span><strong>").append(Pemformat.rupiah(b.hitungDp())).append("</strong></div>")
          .append("<div class=\"baris\"><span>Bayar DP sebelum</span><strong>").append(Pemformat.waktu(b.getBatasDp())).append("</strong></div>")
          .append(Halaman.pesan("info", "DP dibayar langsung ke petugas GOR. Booking tanpa DP sampai batas waktu dibatalkan otomatis."))
          .append("<form method=\"post\" action=\"/booking\">").append(Halaman.csrf(sesi))
          .append("<input type=\"hidden\" name=\"aksi\" value=\"simpan\">")
          .append("<input type=\"hidden\" name=\"lapangan\" value=\"").append(Halaman.esc(lapangan)).append("\">")
          .append("<input type=\"hidden\" name=\"tanggal\" value=\"").append(Halaman.esc(tanggal)).append("\">")
          .append("<input type=\"hidden\" name=\"jam\" value=\"").append(Halaman.esc(jam)).append("\">")
          .append("<input type=\"hidden\" name=\"durasi\" value=\"").append(Halaman.esc(durasi)).append("\">")
          .append("<button class=\"tombol penuh\" type=\"submit\">Konfirmasi Booking</button></form>")
          .append("<p><a class=\"tombol sekunder penuh\" href=\"/booking?lapangan=").append(b.getIdLapangan())
          .append("&amp;tanggal=").append(b.getTanggalMain()).append("&amp;jam=").append(Pemformat.jam(b.getJamMulai()))
          .append("&amp;durasi=").append(b.getDurasiJam()).append("\">Ubah pesanan</a></p></div>");
        return Halaman.layout("Periksa Pesanan", sesi, sb.toString());
    }
}

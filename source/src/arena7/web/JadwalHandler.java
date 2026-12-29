package arena7.web;

import arena7.dao.DAOException;
import arena7.model.JadwalLapangan;
import arena7.model.JadwalLapangan.StatusJam;
import arena7.service.BookingService;
import arena7.service.KetersediaanService;
import arena7.service.ValidasiException;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/** Jadwal ketersediaan semua lapangan pada satu tanggal. Boleh dilihat tanpa login. */
public class JadwalHandler extends PenangananDasar {

    private final KetersediaanService ketersediaan;

    public JadwalHandler(SesiManager sesiManager, KetersediaanService ketersediaan) {
        super(sesiManager);
        this.ketersediaan = ketersediaan;
    }

    @Override protected String jalur() { return "/jadwal"; }
    @Override protected boolean metodeDiizinkan(String metode) { return "GET".equals(metode); }

    @Override
    protected Tanggapan tangani(Permintaan p, Sesi sesi) {
        int status = 200;
        String galat = null;
        List<JadwalLapangan> jadwal;
        try {
            try {
                jadwal = ketersediaan.jadwal(p.query("tanggal"));
            } catch (ValidasiException e) {
                galat = e.getMessage();
                status = 400;
                jadwal = ketersediaan.jadwal("");          // tampilkan hari ini sebagai gantinya
            }
        } catch (DAOException | ValidasiException e) {      // ValidasiException di sini hanya dari pemanggilan cadangan
            return layananTerganggu(sesi);
        }
        LocalDate tanggal = jadwal.isEmpty() ? LocalDate.now() : jadwal.get(0).getTanggal();

        StringBuilder sb = new StringBuilder();
        sb.append("<div class=\"kartu\"><h1>Jadwal Lapangan</h1>");
        if (galat != null) {
            sb.append(Halaman.pesan("galat", galat));
        }
        sb.append("<form method=\"get\" action=\"/jadwal\"><label for=\"tanggal\">Tanggal</label>")
          .append("<input id=\"tanggal\" name=\"tanggal\" type=\"date\" required value=\"").append(tanggal)
          .append("\" min=\"").append(LocalDate.now()).append("\" max=\"")
          .append(LocalDate.now().plusDays(BookingService.HARI_KE_DEPAN_MAKS)).append("\">")
          .append("<button class=\"tombol penuh\" type=\"submit\">Lihat jadwal</button></form>")
          .append("<p class=\"redup\">Ketuk jam hijau untuk memesan. Abu-abu: sudah terisi atau sudah lewat.</p></div>");

        if (jadwal.isEmpty()) {
            sb.append(Halaman.pesan("info", "Belum ada lapangan yang aktif."));
        }
        for (JadwalLapangan j : jadwal) {
            sb.append("<div class=\"kartu\"><h2>").append(Halaman.esc(j.getLapangan().getNamaLapangan()))
              .append(" <span class=\"redup\">").append(Halaman.esc(j.getLapangan().getJenisLantai())).append("</span></h2>");
            if (j.hargaJam(10) != null && j.hargaJam(19) != null) {
                sb.append("<div class=\"redup\">Siang ").append(Pemformat.rupiah(j.hargaJam(10)))
                  .append("/jam &middot; Malam ").append(Pemformat.rupiah(j.hargaJam(19))).append("/jam</div>");
            }
            sb.append("<div class=\"slot\">");
            for (Map.Entry<Integer, StatusJam> e : j.getStatus().entrySet()) {
                String jam = Pemformat.jam(e.getKey());
                if (e.getValue() == StatusJam.KOSONG) {
                    sb.append("<a class=\"kosong\" href=\"/booking?lapangan=").append(j.getLapangan().getIdLapangan())
                      .append("&amp;tanggal=").append(tanggal).append("&amp;jam=").append(jam).append("\">").append(jam).append("</a>");
                } else {
                    sb.append("<span class=\"").append(e.getValue() == StatusJam.TERISI ? "terisi" : "lewat").append("\">")
                      .append(jam).append("</span>");
                }
            }
            sb.append("</div></div>");
        }
        if (sesi == null) {
            sb.append("<p class=\"redup\">Untuk memesan, <a href=\"/masuk\">masuk</a> atau <a href=\"/daftar\">daftar</a> terlebih dahulu.</p>");
        }
        return Tanggapan.html(status, Halaman.layout("Jadwal", sesi, sb.toString()));
    }
}

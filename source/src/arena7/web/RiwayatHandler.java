package arena7.web;

import arena7.dao.DAOException;
import arena7.model.RingkasanBooking;
import arena7.model.StatusBooking;
import arena7.service.BookingService;

import java.time.LocalDateTime;
import java.util.List;

/** Riwayat booking milik pelanggan yang sedang login, dengan tombol batal untuk booking yang menunggu DP. */
public class RiwayatHandler extends PenangananDasar {

    private final BookingService bookingService;

    public RiwayatHandler(SesiManager sesiManager, BookingService bookingService) {
        super(sesiManager);
        this.bookingService = bookingService;
    }

    @Override protected String jalur() { return "/riwayat"; }
    @Override protected boolean butuhLogin() { return true; }
    @Override protected boolean metodeDiizinkan(String metode) { return "GET".equals(metode); }

    @Override
    protected Tanggapan tangani(Permintaan p, Sesi sesi) {
        List<RingkasanBooking> daftar;
        try {
            daftar = bookingService.riwayat(sesi.getAkun().getIdPelanggan());
        } catch (DAOException e) {
            return layananTerganggu(sesi);
        }
        StringBuilder sb = new StringBuilder("<h1>Riwayat Booking</h1>");
        if (daftar.isEmpty()) {
            sb.append("<div class=\"kartu\">Belum ada booking. <a href=\"/jadwal\">Lihat jadwal</a> untuk memesan.</div>");
        }
        LocalDateTime sekarang = LocalDateTime.now();
        for (RingkasanBooking b : daftar) {
            sb.append("<div class=\"kartu\"><div class=\"baris\"><h2>").append(Halaman.esc(b.getKodeBooking()))
              .append("</h2><span class=\"lencana ").append(b.getStatus().name()).append("\">")
              .append(b.getStatus().name().replace('_', ' ')).append("</span></div>")
              .append("<div class=\"baris\"><span>").append(Halaman.esc(b.getNamaLapangan())).append("</span><span>")
              .append(Pemformat.tanggal(b.getTanggalMain())).append(", ").append(Pemformat.jam(b.getJamMulai()))
              .append("-").append(Pemformat.jam(b.getJamSelesai())).append("</span></div>")
              .append("<div class=\"baris\"><span>Total</span><strong>").append(Pemformat.rupiah(b.getTotalBiaya())).append("</strong></div>")
              .append("<div class=\"redup\">Dipesan lewat ").append(b.getSumber().getLabel()).append("</div>");
            if (b.getStatus() == StatusBooking.MENUNGGU_DP) {
                boolean lewat = sekarang.isAfter(b.getBatasDp());
                sb.append(Halaman.pesan(lewat ? "galat" : "info", lewat
                        ? "Batas pembayaran DP (" + Pemformat.waktu(b.getBatasDp()) + ") sudah terlewat. Booking akan dibatalkan otomatis."
                        : "Bayar DP " + Pemformat.rupiah(b.hitungDp()) + " ke petugas sebelum " + Pemformat.waktu(b.getBatasDp()) + "."))
                  .append("<form method=\"post\" action=\"/batal\">").append(Halaman.csrf(sesi))
                  .append("<input type=\"hidden\" name=\"kode\" value=\"").append(Halaman.esc(b.getKodeBooking())).append("\">")
                  .append("<button class=\"tombol bahaya penuh\" type=\"submit\">Batalkan booking</button></form>");
            } else if (b.getStatus() == StatusBooking.TERKONFIRMASI || b.getStatus() == StatusBooking.LUNAS) {
                sb.append("<div class=\"redup\">Untuk pembatalan dan refund, hubungi petugas GOR.</div>");
            }
            sb.append("</div>");
        }
        return Tanggapan.html(Halaman.layout("Riwayat", sesi, sb.toString()));
    }
}

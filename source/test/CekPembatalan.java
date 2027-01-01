import arena7.dao.impl.*;
import arena7.model.*;
import arena7.service.*;
import java.time.*;

/** Uji aturan refund dan pembatalan oleh petugas. Jalankan pada database yang baru diimpor. */
public class CekPembatalan {
    static int lulus = 0, gagal = 0;
    static void cek(String n, boolean ok) { System.out.println((ok ? "[LULUS] " : "[GAGAL] ") + n); if (ok) lulus++; else gagal++; }
    interface Aksi { void jalan() throws Exception; }
    static boolean ditolak(Aksi a, String isi) {
        try { a.jalan(); return false; } catch (ValidasiException e) { return e.getMessage().contains(isi); }
        catch (Exception e) { System.out.println(e); return false; }
    }

    public static void main(String[] x) throws Exception {
        LocalDateTime main = LocalDateTime.of(2026, 12, 20, 19, 0);
        cek("Tepat 24 jam = 100%", AturanRefund.persen(main.minusHours(24), main) == 100);
        cek("23 jam 59 menit = 50%", AturanRefund.persen(main.minusHours(24).plusMinutes(1), main) == 50);
        cek("Tepat 3 jam = 50%", AturanRefund.persen(main.minusHours(3), main) == 50);
        cek("2 jam 59 menit = 0%", AturanRefund.persen(main.minusHours(3).plusMinutes(1), main) == 0);

        Clock jam = Clock.fixed(main.minusHours(12).atZone(ZoneId.systemDefault()).toInstant(), ZoneId.systemDefault());
        BookingDAOImpl booking = new BookingDAOImpl();
        PembayaranDAOImpl bayar = new PembayaranDAOImpl();
        PembatalanService s = new PembatalanService(booking, bayar, new PembatalanDAOImpl(), jam);
        String kode = "BK-20261220-001";                       // TERKONFIRMASI, DP 90000

        cek("Alasan kosong ditolak", ditolak(() -> s.batalkan(kode, "", 2), "wajib diisi"));
        cek("Booking sudah main ditolak", ditolak(() -> s.susun("BK-20261203-001"), "sudah lewat"));
        cek("Sudah dibatalkan ditolak", ditolak(() -> s.susun("BK-20261209-001"), "sudah dibatalkan"));
        RencanaPembatalan r = s.batalkan(kode, "Hujan deras", 2);
        cek("Refund 50% dari DP = 45000", r.getNominalRefund().intValue() == 45000);
        cek("Status DIBATALKAN", booking.cariByKode(kode).getStatus() == StatusBooking.DIBATALKAN);
        cek("Slot kembali tersedia", !booking.adaBentrok(1, main.toLocalDate(), LocalTime.of(19, 0), LocalTime.of(21, 0)));
        cek("Batal dua kali ditolak", ditolak(() -> s.batalkan(kode, "Hujan deras", 2), "sudah dibatalkan"));
        System.out.println("Hasil: " + lulus + " lulus, " + gagal + " gagal");
    }
}

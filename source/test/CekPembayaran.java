import arena7.dao.impl.*;
import arena7.model.*;
import arena7.service.*;
import java.time.*;

/** Uji integrasi DP, pelunasan, dan pembatalan otomatis. Jalankan pada database yang baru diimpor. */
public class CekPembayaran {
    static int lulus = 0, gagal = 0;
    static void cek(String n, boolean ok) { System.out.println((ok ? "[LULUS] " : "[GAGAL] ") + n); if (ok) lulus++; else gagal++; }
    interface Aksi { void jalan() throws Exception; }
    static boolean ditolak(Aksi a, String isi) {
        try { a.jalan(); return false; } catch (ValidasiException e) { return e.getMessage().contains(isi); }
        catch (Exception e) { System.out.println(e); return false; }
    }

    public static void main(String[] x) throws Exception {
        Clock jam = Clock.fixed(LocalDateTime.of(2026, 12, 11, 9, 0).atZone(ZoneId.systemDefault()).toInstant(),
                ZoneId.systemDefault());
        BookingDAOImpl booking = new BookingDAOImpl();
        PembayaranDAOImpl bayarDAO = new PembayaranDAOImpl();
        PembayaranService s = new PembayaranService(booking, bayarDAO, jam);
        String kode = "BK-20261222-001";

        cek("Nominal kosong ditolak", ditolak(() -> s.bayar(kode, "", 2), "wajib diisi"));
        cek("Nominal bukan angka ditolak", ditolak(() -> s.bayar(kode, "90.000", 2), "angka"));
        cek("DP kurang 1 rupiah ditolak", ditolak(() -> s.bayar(kode, "89999", 2), "sama dengan tagihan"));
        cek("DP 30% diterima", s.bayar(kode, "90000", 2) instanceof PembayaranDP);
        cek("Status TERKONFIRMASI", booking.cariByKode(kode).getStatus() == StatusBooking.TERKONFIRMASI);
        cek("Pelunasan diterima", s.bayar(kode, "210000", 2) instanceof Pelunasan);
        cek("Status LUNAS", booking.cariByKode(kode).getStatus() == StatusBooking.LUNAS);
        cek("Total dibayar = total biaya",
                bayarDAO.totalDibayar(booking.cariByKode(kode).getIdBooking()).intValue() == 300000);
        cek("Booking lunas tidak bisa dibayar lagi", ditolak(() -> s.bayar(kode, "1", 2), "tidak memiliki tagihan"));
        cek("Kode tidak ada ditolak", ditolak(() -> s.bayar("BK-X", "1", 2), "tidak ditemukan"));

        BookingService bs = new BookingService(booking, new TarifDAOImpl(), jam);
        String baru = bs.buatBooking(1, 1, "2026-12-28", "10:00", "1", 2).getBooking().getKodeBooking();
        PembayaranService nanti = new PembayaranService(booking, bayarDAO, Clock.offset(jam, Duration.ofHours(3)));
        cek("DP lewat batas ditolak", ditolak(() -> nanti.bayar(baru, "30000", 2), "sudah lewat"));
        cek("Booking kedaluwarsa dibatalkan otomatis",
                booking.cariByKode(baru).getStatus() == StatusBooking.DIBATALKAN);
        String lama = bs.buatBooking(1, 1, "2026-12-29", "10:00", "1", 2).getBooking().getKodeBooking();
        BookingService telat = new BookingService(booking, new TarifDAOImpl(), Clock.offset(jam, Duration.ofHours(3)));
        cek("Slot tanpa DP yang kedaluwarsa bisa dipesan lagi",
                telat.buatBooking(2, 1, "2026-12-29", "10:00", "1", 2).getBooking().getKodeBooking() != null
                        && booking.cariByKode(lama).getStatus() == StatusBooking.DIBATALKAN);
        System.out.println("Hasil: " + lulus + " lulus, " + gagal + " gagal");
    }
}

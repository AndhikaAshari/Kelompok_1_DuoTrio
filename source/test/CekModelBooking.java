import arena7.model.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.List;

/** Pengecekan manual model Booking dan Tarif (tanpa library uji). Jalankan: java -cp out:test CekModelBooking */
public class CekModelBooking {
    static int lulus = 0, gagal = 0;
    static void cek(String nama, boolean ok) {
        System.out.println((ok ? "[LULUS] " : "[GAGAL] ") + nama);
        if (ok) lulus++; else gagal++;
    }
    static boolean melempar(Runnable r, Class<? extends Throwable> t) {
        try { r.run(); return false; } catch (Throwable e) { return t.isInstance(e); }
    }
    static BigDecimal bd(int n) { return new BigDecimal(n); }

    // total = jumlah harga tiap jam, tarif dipilih secara polimorfik
    static BigDecimal total(List<Tarif> daftar, LocalTime mulai, int jam) {
        BigDecimal t = BigDecimal.ZERO;
        for (int i = 0; i < jam; i++) {
            LocalTime j = mulai.plusHours(i);
            for (Tarif x : daftar) if (x.berlakuPada(j)) { t = t.add(x.hargaPerJam()); break; }
        }
        return t;
    }

    public static void main(String[] a) {
        List<Tarif> l1 = List.of(new TarifSiang(bd(100000)), new TarifMalam(bd(150000)));

        // --- Tarif ---
        cek("Tarif: 08:00 siang", l1.get(0).berlakuPada(LocalTime.of(8, 0)));
        cek("Tarif: 16:00 siang, bukan malam", l1.get(0).berlakuPada(LocalTime.of(16, 0)) && !l1.get(1).berlakuPada(LocalTime.of(16, 0)));
        cek("Tarif: 17:00 batas -> malam, bukan siang", l1.get(1).berlakuPada(LocalTime.of(17, 0)) && !l1.get(0).berlakuPada(LocalTime.of(17, 0)));
        cek("Tarif: 22:00 malam; 23:00 di luar operasional", l1.get(1).berlakuPada(LocalTime.of(22, 0)) && !l1.get(1).berlakuPada(LocalTime.of(23, 0)));
        cek("Tarif: 07:00 di luar operasional", !l1.get(0).berlakuPada(LocalTime.of(7, 0)));
        cek("Tarif: harga 0 ditolak", melempar(() -> new TarifSiang(BigDecimal.ZERO), IllegalArgumentException.class));
        cek("Total 19:00-21:00 L1 = 300000 (cocok data uji)", total(l1, LocalTime.of(19, 0), 2).compareTo(bd(300000)) == 0);
        cek("Total 16:00-18:00 L1 = 250000 (melewati pergantian tarif)", total(l1, LocalTime.of(16, 0), 2).compareTo(bd(250000)) == 0);
        List<Tarif> l3 = List.of(new TarifSiang(bd(80000)), new TarifMalam(bd(120000)));
        cek("Total 10:00-12:00 L3 = 160000 (cocok data uji)", total(l3, LocalTime.of(10, 0), 2).compareTo(bd(160000)) == 0);

        // --- Booking ---
        LocalDateTime now = LocalDateTime.of(2026, 12, 11, 8, 0);
        Booking b = Booking.baru(3, 2, LocalDate.of(2026, 12, 22), LocalTime.of(18, 0), LocalTime.of(20, 0), bd(300000), now, 2);
        cek("Booking baru berstatus MENUNGGU_DP", b.getStatus() == StatusBooking.MENUNGGU_DP);
        cek("Batas DP = dibuat + 2 jam", b.getBatasDp().equals(now.plusHours(2)));
        cek("DP 30% dari 300000 = 90000", b.hitungDp().compareTo(bd(90000)) == 0);
        cek("DP 30% dari 250000 = 75000", Booking.baru(1, 1, LocalDate.now(), LocalTime.of(16, 0), LocalTime.of(18, 0), bd(250000), now, 2).hitungDp().compareTo(bd(75000)) == 0);
        cek("DP dibulatkan: 30% dari 33335 = 10001", Booking.baru(1, 1, LocalDate.now(), LocalTime.of(9, 0), LocalTime.of(10, 0), bd(33335), now, 2).hitungDp().compareTo(bd(10001)) == 0);
        cek("Durasi 2 jam", b.getDurasiJam() == 2);
        cek("Waktu main 2026-12-22 18:00", b.waktuMain().equals(LocalDateTime.of(2026, 12, 22, 18, 0)));

        cek("Transisi: MENUNGGU_DP tidak boleh langsung LUNAS", melempar(b::lunasi, IllegalStateException.class));
        b.konfirmasiDp();
        cek("Transisi: konfirmasiDp -> TERKONFIRMASI", b.getStatus() == StatusBooking.TERKONFIRMASI);
        cek("Transisi: konfirmasi dua kali ditolak", melempar(b::konfirmasiDp, IllegalStateException.class));
        b.lunasi();
        cek("Transisi: lunasi -> LUNAS", b.getStatus() == StatusBooking.LUNAS);
        b.batalkan();
        cek("Transisi: LUNAS boleh dibatalkan -> DIBATALKAN", b.getStatus() == StatusBooking.DIBATALKAN);
        cek("Transisi: DIBATALKAN status akhir", melempar(b::konfirmasiDp, IllegalStateException.class) && melempar(b::batalkan, IllegalStateException.class));
        cek("DIBATALKAN tidak menahan slot", !b.getStatus().menahanSlot() && StatusBooking.MENUNGGU_DP.menahanSlot());

        // --- Bentrok (AB-03) ---
        Booking x = Booking.baru(1, 1, LocalDate.of(2026, 12, 20), LocalTime.of(19, 0), LocalTime.of(21, 0), bd(300000), now, 2);
        LocalDate d = LocalDate.of(2026, 12, 20);
        cek("Bentrok: tumpang tindih sebagian (20:00-22:00)", x.bentrokDengan(1, d, LocalTime.of(20, 0), LocalTime.of(22, 0)));
        cek("Bentrok: dalam rentang (19:00-20:00)", x.bentrokDengan(1, d, LocalTime.of(19, 0), LocalTime.of(20, 0)));
        cek("Bentrok: membungkus (18:00-22:00)", x.bentrokDengan(1, d, LocalTime.of(18, 0), LocalTime.of(22, 0)));
        cek("Tidak bentrok: bersambung tepat (21:00-22:00)", !x.bentrokDengan(1, d, LocalTime.of(21, 0), LocalTime.of(22, 0)));
        cek("Tidak bentrok: bersambung tepat (17:00-19:00)", !x.bentrokDengan(1, d, LocalTime.of(17, 0), LocalTime.of(19, 0)));
        cek("Tidak bentrok: lapangan berbeda", !x.bentrokDengan(2, d, LocalTime.of(19, 0), LocalTime.of(21, 0)));
        cek("Tidak bentrok: tanggal berbeda", !x.bentrokDengan(1, d.plusDays(1), LocalTime.of(19, 0), LocalTime.of(21, 0)));

        // --- Batas DP & validasi konstruktor ---
        cek("DP belum lewat batas (09:59)", !b.dpLewatBatas(now.plusHours(1)) );
        Booking y = Booking.baru(1, 1, d, LocalTime.of(9, 0), LocalTime.of(10, 0), bd(100000), now, 2);
        cek("DP lewat batas (10:01) -> true", y.dpLewatBatas(now.plusHours(2).plusMinutes(1)));
        cek("DP tepat di batas (10:00) -> belum lewat", !y.dpLewatBatas(now.plusHours(2)));
        cek("Jam selesai <= mulai ditolak", melempar(() -> Booking.baru(1, 1, d, LocalTime.of(10, 0), LocalTime.of(10, 0), bd(1), now, 2), IllegalArgumentException.class));
        cek("Total negatif ditolak", melempar(() -> Booking.baru(1, 1, d, LocalTime.of(9, 0), LocalTime.of(10, 0), bd(-1), now, 2), IllegalArgumentException.class));

        // --- Sumber booking (website) ---
        cek("Booking.baru bersumber PETUGAS dan memiliki pencatat", y.getSumber() == SumberBooking.PETUGAS && y.getIdPengguna() == 2);
        Booking w = Booking.baruDariWeb(3, 1, d, LocalTime.of(9, 0), LocalTime.of(10, 0), bd(100000), now);
        cek("Booking.baruDariWeb bersumber WEB tanpa pencatat (idPengguna 0)", w.getSumber() == SumberBooking.WEB && w.getIdPengguna() == 0);
        cek("Booking WEB tetap MENUNGGU_DP dengan batas DP 2 jam", w.getStatus() == StatusBooking.MENUNGGU_DP && w.getBatasDp().equals(now.plusHours(2)));
        cek("Booking WEB tetap menghitung DP 30%", w.hitungDp().intValue() == 30000);
        cek("Konstruktor lama (tanpa sumber) bersumber PETUGAS", new Booking(1, 1, d, LocalTime.of(9, 0), LocalTime.of(10, 0), bd(1), StatusBooking.LUNAS, now, 2).getSumber() == SumberBooking.PETUGAS) ;
        cek("Booking.dpDari: 30% dibulatkan ke rupiah (333333 -> 100000, 250001 -> 75000)", Booking.dpDari(bd(333333)).intValue() == 100000 && Booking.dpDari(bd(250001)).intValue() == 75000);
        cek("SumberBooking punya label tampilan", SumberBooking.WEB.getLabel().equals("Website") && SumberBooking.PETUGAS.getLabel().equals("Petugas"));
        System.out.println("\nHasil: " + lulus + " lulus, " + gagal + " gagal");
        if (gagal > 0) System.exit(1);
    }
}

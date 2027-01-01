import arena7.dao.impl.LaporanDAOImpl;
import arena7.model.HasilLaporan;
import arena7.service.*;
import java.time.LocalDate;

/** Uji angka laporan terhadap data_uji.sql. */
public class CekLaporan {
    static int lulus = 0, gagal = 0;
    static void cek(String n, boolean ok) { System.out.println((ok ? "[LULUS] " : "[GAGAL] ") + n); if (ok) lulus++; else gagal++; }

    public static void main(String[] x) throws Exception {
        JenisLaporan pendapatan = new LaporanPendapatan(new LaporanDAOImpl());
        JenisLaporan okupansi = new LaporanOkupansi(new LaporanDAOImpl());
        HasilLaporan a = pendapatan.susun(LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 9));
        System.out.println(a.getRingkasan());
        cek("8 transaksi sampai 9 Des", a.getBaris().size() == 8);
        cek("Pendapatan bersih 768.000", a.getRingkasan().endsWith("Rp 768.000"));
        cek("Rentang tanpa data kosong",
                pendapatan.susun(LocalDate.of(2025, 1, 1), LocalDate.of(2025, 1, 2)).getBaris().isEmpty());
        HasilLaporan b = okupansi.susun(LocalDate.of(2026, 12, 3), LocalDate.of(2026, 12, 3));
        cek("3 lapangan selalu tampil", b.getBaris().size() == 3);
        cek("Lapangan 1 terpakai 2 dari 15 jam", b.getBaris().get(0)[1].equals("2") && b.getBaris().get(0)[2].equals("15"));
        cek("Booking batal tidak dihitung",
                okupansi.susun(LocalDate.of(2026, 12, 9), LocalDate.of(2026, 12, 9)).getRingkasan().contains("terpakai: 0"));
        System.out.println("Hasil: " + lulus + " lulus, " + gagal + " gagal");
    }
}

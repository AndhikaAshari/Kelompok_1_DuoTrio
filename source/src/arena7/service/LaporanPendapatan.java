package arena7.service;

import arena7.dao.DAOException;
import arena7.dao.LaporanDAO;
import arena7.model.HasilLaporan;
import arena7.util.Format;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** Pendapatan bersih = DP + pelunasan - refund, menurut tanggal bayar. */
public class LaporanPendapatan implements JenisLaporan {

    private final LaporanDAO dao;

    public LaporanPendapatan(LaporanDAO dao) {
        this.dao = dao;
    }

    @Override
    public HasilLaporan susun(LocalDate dari, LocalDate sampai) throws DAOException {
        List<String[]> baris = new ArrayList<>();
        BigDecimal masuk = BigDecimal.ZERO, keluar = BigDecimal.ZERO;
        for (Object[] r : dao.arusUang(dari, sampai)) {
            BigDecimal n = (BigDecimal) r[4];
            boolean refund = "REFUND".equals(String.valueOf(r[3]));
            if (refund) {
                keluar = keluar.add(n);
            } else {
                masuk = masuk.add(n);
            }
            baris.add(new String[]{String.valueOf(r[0]).substring(0, 10), String.valueOf(r[1]), String.valueOf(r[2]),
                    String.valueOf(r[3]), (refund ? "-" : "") + Format.rupiah(n)});
        }
        return new HasilLaporan("Laporan Pendapatan Arena 7", "Tanggal bayar " + dari + " s.d. " + sampai,
                new String[]{"Tanggal", "Kode", "Lapangan", "Jenis", "Nominal"}, baris,
                "Transaksi: " + baris.size() + " | Masuk: " + Format.rupiah(masuk) + " | Refund: "
                + Format.rupiah(keluar) + " | Pendapatan bersih: " + Format.rupiah(masuk.subtract(keluar)));
    }
}

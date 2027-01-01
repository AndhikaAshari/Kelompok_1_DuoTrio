package arena7.service;

import arena7.dao.DAOException;
import arena7.dao.LaporanDAO;
import arena7.model.HasilLaporan;
import arena7.util.Format;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Okupansi = jam terpakai dibagi jam buka (08.00-23.00, 15 jam per hari), menurut tanggal main. */
public class LaporanOkupansi implements JenisLaporan {

    private static final int JAM_PER_HARI = BookingService.JAM_TUTUP - BookingService.JAM_BUKA.getHour();

    private final LaporanDAO dao;

    public LaporanOkupansi(LaporanDAO dao) {
        this.dao = dao;
    }

    @Override
    public HasilLaporan susun(LocalDate dari, LocalDate sampai) throws DAOException {
        long tersedia = (ChronoUnit.DAYS.between(dari, sampai) + 1) * JAM_PER_HARI;
        List<String[]> baris = new ArrayList<>();
        long totalJam = 0;
        BigDecimal totalNilai = BigDecimal.ZERO;
        for (Object[] r : dao.pemakaianLapangan(dari, sampai)) {
            long jam = ((Number) r[1]).longValue();
            BigDecimal nilai = new BigDecimal(r[2].toString());
            totalJam += jam;
            totalNilai = totalNilai.add(nilai);
            baris.add(new String[]{String.valueOf(r[0]), String.valueOf(jam), String.valueOf(tersedia),
                    persen(jam, tersedia), Format.rupiah(nilai)});
        }
        return new HasilLaporan("Laporan Okupansi Lapangan Arena 7", "Tanggal main " + dari + " s.d. " + sampai,
                new String[]{"Lapangan", "Jam terpakai", "Jam tersedia", "Okupansi", "Nilai booking"}, baris,
                "Total jam terpakai: " + totalJam + " | Okupansi rata-rata: "
                + persen(totalJam, tersedia * Math.max(1, baris.size())) + " | Nilai booking: "
                + Format.rupiah(totalNilai));
    }

    private static String persen(long bagian, long seluruh) {
        return String.format(Locale.US, "%.1f%%", bagian * 100.0 / seluruh);
    }
}

package arena7.service;

import arena7.dao.BookingDAO;
import arena7.dao.DAOException;
import arena7.dao.LapanganDAO;
import arena7.dao.TarifDAO;
import arena7.model.JadwalLapangan;
import arena7.model.JadwalLapangan.StatusJam;
import arena7.model.Lapangan;
import arena7.model.Tarif;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Jadwal ketersediaan semua lapangan pada satu tanggal (jam kosong, terisi, atau sudah lewat). */
public class KetersediaanService {

    public static final int JAM_PERTAMA = 8;     // jam mulai paling awal
    public static final int JAM_TERAKHIR = 22;   // jam mulai paling akhir (selesai 23:00)

    private static final DateTimeFormatter FORMAT_TANGGAL =
            DateTimeFormatter.ofPattern("uuuu-MM-dd").withResolverStyle(ResolverStyle.STRICT);

    private final LapanganDAO lapanganDAO;
    private final BookingDAO bookingDAO;
    private final TarifDAO tarifDAO;
    private final Clock jam;

    public KetersediaanService(LapanganDAO lapanganDAO, BookingDAO bookingDAO, TarifDAO tarifDAO) {
        this(lapanganDAO, bookingDAO, tarifDAO, Clock.systemDefaultZone());
    }

    public KetersediaanService(LapanganDAO lapanganDAO, BookingDAO bookingDAO, TarifDAO tarifDAO, Clock jam) {
        this.lapanganDAO = lapanganDAO;
        this.bookingDAO = bookingDAO;
        this.tarifDAO = tarifDAO;
        this.jam = jam;
    }

    /** @param tanggalTeks kosong = hari ini, selain itu yyyy-MM-dd dalam rentang hari ini sampai 30 hari ke depan */
    public List<JadwalLapangan> jadwal(String tanggalTeks) throws ValidasiException, DAOException {
        LocalDateTime sekarang = LocalDateTime.now(jam);
        LocalDate tanggal = sekarang.toLocalDate();
        if (tanggalTeks != null && !tanggalTeks.trim().isEmpty()) {
            try {
                tanggal = LocalDate.parse(tanggalTeks.trim(), FORMAT_TANGGAL);
            } catch (DateTimeParseException e) {
                throw new ValidasiException("Tanggal tidak valid. Gunakan format yyyy-MM-dd, misalnya 2026-12-28.");
            }
        }
        if (tanggal.isBefore(sekarang.toLocalDate())) {
            throw new ValidasiException("Tanggal yang sudah lewat tidak dapat dilihat.");
        }
        if (tanggal.isAfter(sekarang.toLocalDate().plusDays(BookingService.HARI_KE_DEPAN_MAKS))) {
            throw new ValidasiException("Jadwal hanya dapat dilihat sampai "
                    + BookingService.HARI_KE_DEPAN_MAKS + " hari ke depan.");
        }
        boolean hariIni = tanggal.equals(sekarang.toLocalDate());

        List<JadwalLapangan> hasil = new ArrayList<>();
        for (Lapangan l : lapanganDAO.daftarAktif()) {
            Set<Integer> terisi = bookingDAO.jamTerisi(l.getIdLapangan(), tanggal);
            List<Tarif> tarif = tarifDAO.daftarTarif(l.getIdLapangan());
            Map<Integer, StatusJam> status = new LinkedHashMap<>();
            Map<Integer, BigDecimal> harga = new LinkedHashMap<>();
            for (int h = JAM_PERTAMA; h <= JAM_TERAKHIR; h++) {
                if (hariIni && h <= sekarang.getHour()) {
                    status.put(h, StatusJam.LEWAT);          // sama dengan aturan "jam mulai hari ini sudah lewat"
                } else if (terisi.contains(h)) {
                    status.put(h, StatusJam.TERISI);
                } else {
                    status.put(h, StatusJam.KOSONG);
                }
                for (Tarif t : tarif) {
                    if (t.berlakuPada(LocalTime.of(h, 0))) {
                        harga.put(h, t.hargaPerJam());
                        break;
                    }
                }
            }
            hasil.add(new JadwalLapangan(l, tanggal, status, harga));
        }
        return hasil;
    }
}

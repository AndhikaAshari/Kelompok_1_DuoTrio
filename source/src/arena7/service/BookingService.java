package arena7.service;

import arena7.dao.BookingDAO;
import arena7.dao.DAOException;
import arena7.dao.SlotBentrokException;
import arena7.dao.TarifDAO;
import arena7.model.Booking;
import arena7.model.DetailBooking;
import arena7.model.RencanaBooking;
import arena7.model.RingkasanBooking;
import arena7.model.StatusBooking;
import arena7.model.SumberBooking;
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
import java.util.List;

/**
 * Aturan bisnis booking (P1): validasi masukan (F4), pemeriksaan bentrok (AB-03),
 * dan penghitungan total memakai tarif siang/malam (AB-02).
 */
public class BookingService {

    public static final LocalTime JAM_BUKA = LocalTime.of(8, 0);
    public static final int JAM_TUTUP = 23;
    public static final int DURASI_MIN = 1;
    public static final int DURASI_MAKS = 4;
    public static final int HARI_KE_DEPAN_MAKS = 30;

    private static final DateTimeFormatter FORMAT_JAM =
            DateTimeFormatter.ofPattern("HH:mm").withResolverStyle(ResolverStyle.STRICT);
    private static final DateTimeFormatter FORMAT_TANGGAL =
            DateTimeFormatter.ofPattern("uuuu-MM-dd").withResolverStyle(ResolverStyle.STRICT);

    private final BookingDAO bookingDAO;
    private final TarifDAO tarifDAO;
    private final Clock jam;

    public BookingService(BookingDAO bookingDAO, TarifDAO tarifDAO) {
        this(bookingDAO, tarifDAO, Clock.systemDefaultZone());
    }

    /** Konstruktor dengan Clock agar pengujian dapat memakai waktu tetap. */
    public BookingService(BookingDAO bookingDAO, TarifDAO tarifDAO, Clock jam) {
        this.bookingDAO = bookingDAO;
        this.tarifDAO = tarifDAO;
        this.jam = jam;
    }

    /** Memvalidasi dan menghitung rincian (total, DP, batas DP) tanpa menyimpan apa pun. */
    public RencanaBooking susunBooking(int idPelanggan, int idLapangan, String tanggalTeks, String jamMulaiTeks,
                                       String durasiTeks, int idPengguna) throws ValidasiException, DAOException {
        return susun(idPelanggan, idLapangan, tanggalTeks, jamMulaiTeks, durasiTeks, SumberBooking.PETUGAS, idPengguna);
    }

    /** Satu jalur validasi dan perhitungan untuk booking petugas dan booking pelanggan (website). */
    private RencanaBooking susun(int idPelanggan, int idLapangan, String tanggalTeks, String jamMulaiTeks,
                                 String durasiTeks, SumberBooking sumber, int idPengguna)
            throws ValidasiException, DAOException {
        if (idPelanggan <= 0) {
            throw new ValidasiException("Pelanggan wajib dipilih.");
        }
        if (idLapangan <= 0) {
            throw new ValidasiException("Lapangan wajib dipilih.");
        }
        LocalDate tanggal = bacaTanggal(tanggalTeks, "Tanggal main");
        LocalTime mulai = bacaJamMulai(jamMulaiTeks);
        int durasi = bacaDurasi(durasiTeks);

        LocalDateTime sekarang = LocalDateTime.now(jam);
        if (tanggal.isBefore(sekarang.toLocalDate())) {
            throw new ValidasiException("Tanggal main tidak boleh sudah lewat.");
        }
        if (tanggal.isAfter(sekarang.toLocalDate().plusDays(HARI_KE_DEPAN_MAKS))) {
            throw new ValidasiException("Tanggal main paling jauh " + HARI_KE_DEPAN_MAKS + " hari dari hari ini.");
        }
        if (tanggal.equals(sekarang.toLocalDate()) && !mulai.isAfter(sekarang.toLocalTime())) {
            throw new ValidasiException("Jam mulai hari ini sudah lewat. Pilih jam yang lebih akhir.");
        }
        int jamSelesai = mulai.getHour() + durasi;
        if (jamSelesai > JAM_TUTUP) {
            throw new ValidasiException("Booking tidak boleh melewati pukul " + JAM_TUTUP + ":00 "
                    + "(jam mulai " + jamMulaiTeks.trim() + " + " + durasi + " jam).");
        }
        LocalTime selesai = LocalTime.of(jamSelesai, 0);

        List<Tarif> daftarTarif = tarifDAO.daftarTarif(idLapangan);
        if (daftarTarif.isEmpty()) {
            throw new ValidasiException("Tarif untuk lapangan ini belum diatur.");
        }
        List<DetailBooking> detail = new ArrayList<>();
        BigDecimal total = BigDecimal.ZERO;
        for (int i = 0; i < durasi; i++) {
            LocalTime awal = mulai.plusHours(i);
            Tarif tarif = pilihTarif(daftarTarif, awal);
            detail.add(new DetailBooking(awal, awal.plusHours(1), tarif.getJenis(), tarif.hargaPerJam()));
            total = total.add(tarif.hargaPerJam());
        }
        Booking booking = sumber == SumberBooking.WEB
                ? Booking.baruDariWeb(idPelanggan, idLapangan, tanggal, mulai, selesai, total, sekarang)
                : Booking.baru(idPelanggan, idLapangan, tanggal, mulai, selesai, total, sekarang, idPengguna);
        return new RencanaBooking(booking, detail);
    }

    /** Menyimpan booking baru (status MENUNGGU_DP). Mengembalikan rencana yang sudah memiliki kode booking. */
    public RencanaBooking buatBooking(int idPelanggan, int idLapangan, String tanggalTeks, String jamMulaiTeks,
                                      String durasiTeks, int idPengguna)
            throws ValidasiException, DAOException {
        return simpanRencana(susunBooking(idPelanggan, idLapangan, tanggalTeks, jamMulaiTeks, durasiTeks, idPengguna));
    }

    /**
     * Pencarian booking (F5).
     * @param status null = semua status
     * @param tanggalTeks kosong = semua tanggal, selain itu format yyyy-MM-dd
     */
    public List<RingkasanBooking> cari(String kata, StatusBooking status, String tanggalTeks)
            throws ValidasiException, DAOException {
        String k = kata == null ? "" : kata.trim();
        if (k.length() > 100) {
            throw new ValidasiException("Kata kunci pencarian maksimal 100 karakter.");
        }
        LocalDate tanggal = null;
        if (tanggalTeks != null && !tanggalTeks.trim().isEmpty()) {
            tanggal = bacaTanggal(tanggalTeks, "Tanggal pencarian");
        }
        bookingDAO.batalkanKedaluwarsa(LocalDateTime.now(jam));
        return bookingDAO.cari(k, status, tanggal);
    }

    /** Menyimpan rencana setelah memeriksa bentrok. Dipakai oleh jalur petugas dan jalur pelanggan. */
    private RencanaBooking simpanRencana(RencanaBooking rencana) throws ValidasiException, DAOException {
        Booking b = rencana.getBooking();
        bookingDAO.batalkanKedaluwarsa(LocalDateTime.now(jam));   // slot tanpa DP dilepas lebih dahulu (AB-06)
        if (bookingDAO.adaBentrok(b.getIdLapangan(), b.getTanggalMain(), b.getJamMulai(), b.getJamSelesai())) {
            throw pesanBentrok(b);
        }
        try {
            bookingDAO.simpan(b, rencana.getDetail());
        } catch (SlotBentrokException e) {        // dua pemesan menyimpan slot yang sama bersamaan
            throw pesanBentrok(b);
        }
        return rencana;
    }

    /** Menghitung rincian booking pelanggan (website) tanpa menyimpan: sumber WEB, tanpa petugas pencatat. */
    public RencanaBooking susunBookingPelanggan(int idPelanggan, int idLapangan, String tanggalTeks,
                                                String jamMulaiTeks, String durasiTeks)
            throws ValidasiException, DAOException {
        return susun(idPelanggan, idLapangan, tanggalTeks, jamMulaiTeks, durasiTeks, SumberBooking.WEB, 0);
    }

    /** Menyimpan booking pelanggan (website): status MENUNGGU_DP, batas DP 2 jam. */
    public RencanaBooking buatBookingPelanggan(int idPelanggan, int idLapangan, String tanggalTeks,
                                               String jamMulaiTeks, String durasiTeks)
            throws ValidasiException, DAOException {
        return simpanRencana(susunBookingPelanggan(idPelanggan, idLapangan, tanggalTeks, jamMulaiTeks, durasiTeks));
    }

    /** Riwayat booking milik satu pelanggan, terbaru dahulu. */
    public List<RingkasanBooking> riwayat(int idPelanggan) throws DAOException {
        return bookingDAO.daftarByPelanggan(idPelanggan);
    }

    /**
     * Pelanggan membatalkan bookingnya sendiri. Hanya booking MENUNGGU_DP milik pelanggan itu; booking yang sudah
     * dibayar DP dibatalkan petugas karena menyangkut refund.
     */
    public void batalkanOlehPelanggan(int idPelanggan, String kodeBooking) throws ValidasiException, DAOException {
        String kode = kodeBooking == null ? "" : kodeBooking.trim();
        if (kode.isEmpty() || kode.length() > 20) {
            throw new ValidasiException("Kode booking tidak valid.");
        }
        Booking b = bookingDAO.cariByKode(kode);
        if (b == null || b.getIdPelanggan() != idPelanggan) {      // pesan sama agar kode orang lain tidak terbongkar
            throw new ValidasiException("Booking tidak ditemukan.");
        }
        if (b.getStatus() != StatusBooking.MENUNGGU_DP) {
            throw new ValidasiException("Hanya booking berstatus MENUNGGU_DP yang dapat dibatalkan sendiri. "
                    + "Untuk booking yang sudah dibayar DP, hubungi petugas GOR.");
        }
        if (!bookingDAO.batalkanMenungguDp(b.getIdBooking(), "Dibatalkan pelanggan melalui website", false)) {
            throw new ValidasiException("Status booking sudah berubah. Muat ulang halaman riwayat.");
        }
    }

    // ------------------------------------------------------------------ bantu

    private Tarif pilihTarif(List<Tarif> daftar, LocalTime awal) throws ValidasiException {
        for (Tarif t : daftar) {
            if (t.berlakuPada(awal)) {          // polimorfisme: TarifSiang / TarifMalam
                return t;
            }
        }
        throw new ValidasiException("Tarif untuk jam " + awal.format(FORMAT_JAM) + " belum diatur.");
    }

    private ValidasiException pesanBentrok(Booking b) {
        return new ValidasiException("Slot sudah terisi: lapangan tersebut sudah dipesan pada "
                + b.getTanggalMain() + " yang tumpang tindih dengan jam " + b.getJamMulai().format(FORMAT_JAM)
                + "-" + b.getJamSelesai().format(FORMAT_JAM) + ". Pilih jam atau lapangan lain.");
    }

    private LocalDate bacaTanggal(String teks, String nama) throws ValidasiException {
        if (teks == null || teks.trim().isEmpty()) {
            throw new ValidasiException(nama + " wajib diisi.");
        }
        try {
            return LocalDate.parse(teks.trim(), FORMAT_TANGGAL);
        } catch (DateTimeParseException e) {
            throw new ValidasiException(nama + " tidak valid. Gunakan format yyyy-MM-dd, misalnya 2026-12-28.");
        }
    }

    private LocalTime bacaJamMulai(String teks) throws ValidasiException {
        if (teks == null || teks.trim().isEmpty()) {
            throw new ValidasiException("Jam mulai wajib diisi.");
        }
        LocalTime t;
        try {
            t = LocalTime.parse(teks.trim(), FORMAT_JAM);
        } catch (DateTimeParseException e) {
            throw new ValidasiException("Jam mulai tidak valid. Gunakan format HH:mm, misalnya 19:00.");
        }
        if (t.getMinute() != 0) {
            throw new ValidasiException("Jam mulai harus jam penuh (menit 00), misalnya 19:00.");
        }
        if (t.isBefore(JAM_BUKA)) {
            throw new ValidasiException("Jam mulai paling awal " + JAM_BUKA.format(FORMAT_JAM) + ".");
        }
        return t;
    }

    private int bacaDurasi(String teks) throws ValidasiException {
        if (teks == null || teks.trim().isEmpty()) {
            throw new ValidasiException("Durasi wajib diisi.");
        }
        int d;
        try {
            d = Integer.parseInt(teks.trim());
        } catch (NumberFormatException e) {
            throw new ValidasiException("Durasi harus berupa angka bulat " + DURASI_MIN + " sampai " + DURASI_MAKS + " jam.");
        }
        if (d < DURASI_MIN || d > DURASI_MAKS) {
            throw new ValidasiException("Durasi harus " + DURASI_MIN + " sampai " + DURASI_MAKS + " jam.");
        }
        return d;
    }
}

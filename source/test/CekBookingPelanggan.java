import arena7.dao.BookingDAO;
import arena7.dao.impl.BookingDAOImpl;
import arena7.dao.impl.LapanganDAOImpl;
import arena7.dao.impl.TarifDAOImpl;
import arena7.model.Booking;
import arena7.model.JadwalLapangan;
import arena7.model.JadwalLapangan.StatusJam;
import arena7.model.RencanaBooking;
import arena7.model.RingkasanBooking;
import arena7.model.StatusBooking;
import arena7.model.SumberBooking;
import arena7.service.BookingService;
import arena7.service.KetersediaanService;
import arena7.service.ValidasiException;
import arena7.util.KoneksiDB;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

/**
 * Uji ketersediaan, booking pelanggan (WEB), riwayat, dan pembatalan sendiri terhadap basis data.
 * MENAMBAH data: impor ulang schema.sql dan data_uji.sql setelahnya. Waktu dikunci 2026-12-11 10:00.
 * Jalankan dari folder source/ : java -cp "out;lib/*" CekBookingPelanggan   (Linux/macOS: ganti ; dengan :)
 */
public class CekBookingPelanggan {
    static int lulus = 0, gagal = 0;
    interface Aksi { Object jalan() throws Exception; }
    interface AksiKosong { void jalan() throws Exception; }

    static void cek(String nama, boolean ok) {
        System.out.println((ok ? "[LULUS] " : "[GAGAL] ") + nama);
        if (ok) lulus++; else gagal++;
    }
    static String galat(Aksi a, Class<?> jenis) {
        try { a.jalan(); return null; } catch (Exception e) { return jenis.isInstance(e) ? e.getMessage() : "JENIS-LAIN:" + e; }
    }
    static String galatV(AksiKosong a, Class<?> jenis) {
        return galat(() -> { a.jalan(); return null; }, jenis);
    }
    static int hitung(String sql, Object... p) throws Exception {
        try (Connection c = KoneksiDB.buka(); PreparedStatement ps = c.prepareStatement(sql)) {
            for (int i = 0; i < p.length; i++) ps.setObject(i + 1, p[i]);
            ResultSet rs = ps.executeQuery(); rs.next(); return rs.getInt(1);
        }
    }

    public static void main(String[] args) throws Exception {
        Clock jam = Clock.fixed(LocalDateTime.of(2026, 12, 11, 10, 0).atZone(ZoneId.systemDefault()).toInstant(), ZoneId.systemDefault());
        BookingDAO dao = new BookingDAOImpl();
        BookingService s = new BookingService(dao, new TarifDAOImpl(), jam);
        KetersediaanService k = new KetersediaanService(new LapanganDAOImpl(), dao, new TarifDAOImpl(), jam);
        String m;

        // ---- ketersediaan
        List<JadwalLapangan> hariIni = k.jadwal("");
        cek("Jadwal tanpa tanggal = hari ini, 3 lapangan", hariIni.size() == 3 && hariIni.get(0).getTanggal().toString().equals("2026-12-11"));
        cek("Hari ini: jam <= 10 sudah LEWAT, jam 11 KOSONG", hariIni.get(0).statusJam(8) == StatusJam.LEWAT && hariIni.get(0).statusJam(10) == StatusJam.LEWAT && hariIni.get(0).statusJam(11) == StatusJam.KOSONG);
        List<JadwalLapangan> d20 = k.jadwal("2026-12-20");
        cek("20 Des Lapangan 1: jam 19 dan 20 TERISI (BK-20261220-001), jam 18 dan 21 KOSONG",
            d20.get(0).statusJam(19) == StatusJam.TERISI && d20.get(0).statusJam(20) == StatusJam.TERISI
            && d20.get(0).statusJam(18) == StatusJam.KOSONG && d20.get(0).statusJam(21) == StatusJam.KOSONG);
        cek("20 Des Lapangan 2 tidak terisi sama sekali", d20.get(1).getStatus().values().stream().noneMatch(x -> x == StatusJam.TERISI));
        cek("Jadwal mencakup jam 8 sampai 22 (15 jam)", d20.get(0).getStatus().size() == 15);
        cek("Harga Lapangan 1: jam 16 = 100000 (siang), jam 17 = 150000 (malam)", d20.get(0).hargaJam(16).intValue() == 100000 && d20.get(0).hargaJam(17).intValue() == 150000);
        cek("Harga Lapangan 3: jam 10 = 80000, jam 19 = 120000", d20.get(2).hargaJam(10).intValue() == 80000 && d20.get(2).hargaJam(19).intValue() == 120000);
        cek("Booking MENUNGGU_DP menahan slot (22 Des L2 jam 18-19 TERISI)", k.jadwal("2026-12-22").get(1).statusJam(18) == StatusJam.TERISI && k.jadwal("2026-12-22").get(1).statusJam(19) == StatusJam.TERISI);
        m = galat(() -> k.jadwal("20-12-2026"), ValidasiException.class);
        cek("Format tanggal salah ditolak: " + m, m != null && m.contains("yyyy-MM-dd"));
        m = galat(() -> k.jadwal("2026-12-10"), ValidasiException.class);
        cek("Tanggal lampau ditolak: " + m, m != null && m.contains("lewat"));
        m = galat(() -> k.jadwal("2027-01-11"), ValidasiException.class);
        cek("Lebih dari 30 hari ditolak: " + m, m != null && m.contains("30 hari"));

        // ---- booking pelanggan
        RencanaBooking r = s.susunBookingPelanggan(1, 3, "2026-12-28", "14:00", "2");
        cek("susunBookingPelanggan: total 160000, sumber WEB, tanpa pencatat", r.getBooking().getTotalBiaya().intValue() == 160000 && r.getBooking().getSumber() == SumberBooking.WEB && r.getBooking().getIdPengguna() == 0);
        cek("susunBookingPelanggan tidak menyimpan", hitung("SELECT COUNT(*) FROM booking") == 8);
        RencanaBooking b = s.buatBookingPelanggan(1, 3, "2026-12-28", "14:00", "2");
        String kode = b.getBooking().getKodeBooking();
        cek("buatBookingPelanggan berhasil, kode " + kode, "BK-20261228-001".equals(kode));
        Booking dibaca = dao.cariByKode(kode);
        cek("Tersimpan: WEB, MENUNGGU_DP, id_pengguna NULL (0), batas DP = 12:00", dibaca.getSumber() == SumberBooking.WEB
            && dibaca.getStatus() == StatusBooking.MENUNGGU_DP && dibaca.getIdPengguna() == 0 && dibaca.getBatasDp().equals(LocalDateTime.of(2026, 12, 11, 12, 0)));
        cek("Kolom id_pengguna di basis data benar-benar NULL", hitung("SELECT COUNT(*) FROM booking WHERE kode_booking = ? AND id_pengguna IS NULL AND sumber = 'WEB'", kode) == 1);
        cek("Detail tersimpan 2 baris", hitung("SELECT COUNT(*) FROM detail_booking d JOIN booking b USING(id_booking) WHERE b.kode_booking = ?", kode) == 2);
        cek("Slot kini TERISI pada jadwal (28 Des L3 jam 14-15)", k.jadwal("2026-12-28").get(2).statusJam(14) == StatusJam.TERISI && k.jadwal("2026-12-28").get(2).statusJam(15) == StatusJam.TERISI && k.jadwal("2026-12-28").get(2).statusJam(16) == StatusJam.KOSONG);
        m = galat(() -> s.buatBookingPelanggan(2, 3, "2026-12-28", "15:00", "2"), ValidasiException.class);
        cek("Pelanggan lain di slot yang sama ditolak (bentrok): " + m, m != null && m.contains("Slot sudah terisi"));
        m = galat(() -> s.buatBookingPelanggan(0, 3, "2026-12-28", "10:00", "2"), ValidasiException.class);
        cek("Pelanggan kosong ditolak: " + m, m != null && m.contains("Pelanggan"));
        m = galat(() -> s.buatBookingPelanggan(1, 3, "2026-12-28", "10:00", "9"), ValidasiException.class);
        cek("Durasi 9 ditolak (aturan yang sama dengan petugas): " + m, m != null && m.contains("1 sampai 4"));
        m = galat(() -> s.buatBookingPelanggan(1, 3, "2026-12-10", "10:00", "2"), ValidasiException.class);
        cek("Tanggal lampau ditolak: " + m, m != null && m.contains("sudah lewat"));
        cek("Jalur petugas tetap berfungsi (sumber PETUGAS)", s.buatBooking(3, 2, "2026-12-29", "09:00", "1", 2).getBooking().getSumber() == SumberBooking.PETUGAS);

        // ---- riwayat
        List<RingkasanBooking> rb = s.riwayat(1);
        cek("Riwayat Budi: 3 booking, terbaru dahulu (" + rb.get(0).getKodeBooking() + ")", rb.size() == 3 && rb.get(0).getKodeBooking().equals(kode));
        cek("Riwayat memuat sumber WEB dan batas DP", rb.get(0).getSumber() == SumberBooking.WEB && rb.get(0).getBatasDp() != null);
        cek("Riwayat hanya milik pelanggan itu (Fajar = 1 booking)", s.riwayat(5).size() == 1 && s.riwayat(5).get(0).getNamaPelanggan().equals("Fajar Nugroho"));
        cek("Pelanggan tanpa booking: riwayat kosong", s.riwayat(9999).isEmpty());
        cek("Pencarian petugas menampilkan sumber WEB", s.cari(kode, null, "").get(0).getSumber() == SumberBooking.WEB);

        // ---- pembatalan oleh pelanggan
        int pembatalanSebelum = hitung("SELECT COUNT(*) FROM pembatalan");
        m = galatV(() -> s.batalkanOlehPelanggan(2, kode), ValidasiException.class);
        cek("Pelanggan lain tidak dapat membatalkan booking orang lain: " + m, m != null && m.equals("Booking tidak ditemukan."));
        m = galatV(() -> s.batalkanOlehPelanggan(1, "BK-00000000-999"), ValidasiException.class);
        cek("Kode tidak ada: pesan sama dengan booking orang lain", m != null && m.equals("Booking tidak ditemukan."));
        m = galatV(() -> s.batalkanOlehPelanggan(1, ""), ValidasiException.class);
        cek("Kode kosong ditolak", m != null && m.contains("tidak valid"));
        m = galatV(() -> s.batalkanOlehPelanggan(1, "BK-20261220-001"), ValidasiException.class);
        cek("Booking TERKONFIRMASI tidak dapat dibatalkan sendiri: " + m, m != null && m.contains("hubungi petugas"));
        cek("Tidak ada pembatalan tercatat dari percobaan yang ditolak", hitung("SELECT COUNT(*) FROM pembatalan") == pembatalanSebelum);
        s.batalkanOlehPelanggan(1, kode);
        cek("Batal berhasil: status DIBATALKAN", dao.cariByKode(kode).getStatus() == StatusBooking.DIBATALKAN);
        cek("Tercatat di pembatalan: otomatis 0, refund 0, pencatat NULL", hitung("SELECT COUNT(*) FROM pembatalan p JOIN booking b USING(id_booking) WHERE b.kode_booking = ? AND p.otomatis = 0 AND p.persen_refund = 0 AND p.nominal_refund = 0 AND p.id_pengguna IS NULL", kode) == 1);
        cek("Slot kembali KOSONG setelah dibatalkan", k.jadwal("2026-12-28").get(2).statusJam(14) == StatusJam.KOSONG);
        cek("Total pembatalan bertambah tepat 1", hitung("SELECT COUNT(*) FROM pembatalan") == pembatalanSebelum + 1);
        m = galatV(() -> s.batalkanOlehPelanggan(1, kode), ValidasiException.class);
        cek("Membatalkan dua kali ditolak: " + m, m != null && m.contains("MENUNGGU_DP"));
        cek("Slot dapat dipesan lagi setelah batal", s.buatBookingPelanggan(2, 3, "2026-12-28", "14:00", "2").getBooking().getKodeBooking() != null);
        // batalkanMenungguDp langsung (dipakai juga untuk pembatalan otomatis)
        Booking tunggu = dao.cariByKode("BK-20261222-001");
        cek("batalkanMenungguDp otomatis=true mengembalikan true dan mencatat otomatis=1", dao.batalkanMenungguDp(tunggu.getIdBooking(), "Otomatis: DP tidak dibayar", true)
            && hitung("SELECT COUNT(*) FROM pembatalan WHERE id_booking = ? AND otomatis = 1", tunggu.getIdBooking()) == 1);
        cek("batalkanMenungguDp pada booking yang sudah DIBATALKAN mengembalikan false tanpa catatan ganda", !dao.batalkanMenungguDp(tunggu.getIdBooking(), "ulang", true)
            && hitung("SELECT COUNT(*) FROM pembatalan WHERE id_booking = ?", tunggu.getIdBooking()) == 1);
        cek("batalkanMenungguDp pada booking TERKONFIRMASI mengembalikan false dan status tetap", !dao.batalkanMenungguDp(dao.cariByKode("BK-20261220-001").getIdBooking(), "x", false)
            && dao.cariByKode("BK-20261220-001").getStatus() == StatusBooking.TERKONFIRMASI);

        System.out.println("\nHasil: " + lulus + " lulus, " + gagal + " gagal");
        if (gagal > 0) System.exit(1);
    }
}

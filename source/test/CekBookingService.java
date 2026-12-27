/**
 * Uji integrasi service dan DAO booking terhadap basis data sungguhan (tanpa library uji).
 * PENTING: uji ini MENAMBAH data (2 booking dan 1 pelanggan). Jalankan pada database yang baru diimpor
 * dari schema.sql + data_uji.sql, lalu impor ulang kedua berkas itu setelahnya.
 * Waktu dikunci ke 2026-12-11 10:00 lewat Clock sehingga hasil tidak bergantung pada tanggal komputer.
 * Jalankan dari folder source/ : javac -cp "out;lib/*" -d out test/CekBookingService.java
 *                                java  -cp "out;lib/*" CekBookingService   (gunakan ':' di Linux/macOS)
 */
import arena7.dao.impl.*;
import arena7.dao.*;
import arena7.model.*;
import arena7.service.*;
import java.time.*;
import java.util.List;

public class CekBookingService {
    static int lulus = 0, gagal = 0;
    static void cek(String n, boolean ok) { System.out.println((ok ? "[LULUS] " : "[GAGAL] ") + n); if (ok) lulus++; else gagal++; }
    interface Aksi { Object jalan() throws Exception; }
    static String pesan(Aksi a, Class<?> jenis) {
        try { a.jalan(); return null; } catch (Exception e) { return jenis.isInstance(e) ? e.getMessage() : "JENIS-LAIN:" + e; }
    }
    public static void main(String[] x) throws Exception {
        // waktu tetap: 2026-12-11 10:00
        Clock jam = Clock.fixed(LocalDateTime.of(2026, 12, 11, 10, 0).atZone(ZoneId.systemDefault()).toInstant(), ZoneId.systemDefault());
        BookingDAO dao = new BookingDAOImpl();
        BookingService s = new BookingService(dao, new TarifDAOImpl(), jam);
        PelangganService ps = new PelangganService(new PelangganDAOImpl());
        LapanganService ls = new LapanganService(new LapanganDAOImpl());

        // ---- data master
        cek("Lapangan aktif = 3", ls.daftarAktif().size() == 3);
        cek("Cari pelanggan 'budi' = 1", ps.cari("budi").size() == 1);
        cek("Cari pelanggan nomor '0812000000' = 5", ps.cari("0812000000").size() == 5);
        cek("Cari pelanggan kosong = semua (5)", ps.cari("").size() == 5);
        cek("Cari pelanggan '%' tidak dianggap wildcard (0)", ps.cari("%").size() == 0);
        cek("Cari pelanggan injection tidak error & kosong", ps.cari("' OR '1'='1").isEmpty());

        // ---- validasi booking
        String m;
        m = pesan(() -> s.susunBooking(0, 1, "2026-12-28", "19:00", "2", 2), ValidasiException.class);
        cek("Pelanggan kosong ditolak: " + m, m != null && m.contains("Pelanggan wajib"));
        m = pesan(() -> s.susunBooking(1, 0, "2026-12-28", "19:00", "2", 2), ValidasiException.class);
        cek("Lapangan kosong ditolak: " + m, m != null && m.contains("Lapangan wajib"));
        m = pesan(() -> s.susunBooking(1, 1, "", "19:00", "2", 2), ValidasiException.class);
        cek("Tanggal kosong ditolak: " + m, m != null && m.contains("wajib diisi"));
        m = pesan(() -> s.susunBooking(1, 1, "28/12/2026", "19:00", "2", 2), ValidasiException.class);
        cek("Format tanggal salah ditolak: " + m, m != null && m.contains("yyyy-MM-dd"));
        m = pesan(() -> s.susunBooking(1, 1, "2026-02-30", "19:00", "2", 2), ValidasiException.class);
        cek("Tanggal tidak ada (30 Feb) ditolak: " + m, m != null && m.contains("tidak valid"));
        m = pesan(() -> s.susunBooking(1, 1, "2026-12-28", "7pm", "2", 2), ValidasiException.class);
        cek("Format jam salah ditolak: " + m, m != null && m.contains("HH:mm"));
        m = pesan(() -> s.susunBooking(1, 1, "2026-12-28", "19:30", "2", 2), ValidasiException.class);
        cek("Jam bukan jam penuh ditolak: " + m, m != null && m.contains("jam penuh"));
        m = pesan(() -> s.susunBooking(1, 1, "2026-12-28", "07:00", "2", 2), ValidasiException.class);
        cek("Jam sebelum buka ditolak: " + m, m != null && m.contains("paling awal"));
        m = pesan(() -> s.susunBooking(1, 1, "2026-12-28", "19:00", "abc", 2), ValidasiException.class);
        cek("Durasi bukan angka ditolak: " + m, m != null && m.contains("angka"));
        m = pesan(() -> s.susunBooking(1, 1, "2026-12-28", "19:00", "0", 2), ValidasiException.class);
        cek("Durasi 0 ditolak: " + m, m != null && m.contains("1 sampai 4"));
        m = pesan(() -> s.susunBooking(1, 1, "2026-12-28", "19:00", "5", 2), ValidasiException.class);
        cek("Durasi 5 ditolak: " + m, m != null && m.contains("1 sampai 4"));
        m = pesan(() -> s.susunBooking(1, 1, "2026-12-28", "22:00", "2", 2), ValidasiException.class);
        cek("Melewati 23:00 ditolak: " + m, m != null && m.contains("23:00"));
        cek("Tepat sampai 23:00 diterima", pesan(() -> s.susunBooking(1, 1, "2026-12-28", "22:00", "1", 2), ValidasiException.class) == null);
        m = pesan(() -> s.susunBooking(1, 1, "2026-12-10", "19:00", "2", 2), ValidasiException.class);
        cek("Tanggal lampau ditolak: " + m, m != null && m.contains("sudah lewat"));
        m = pesan(() -> s.susunBooking(1, 1, "2027-01-11", "19:00", "2", 2), ValidasiException.class);
        cek("Lebih dari 30 hari ditolak: " + m, m != null && m.contains("30 hari"));
        cek("Tepat 30 hari (2027-01-10) diterima", pesan(() -> s.susunBooking(1, 1, "2027-01-10", "19:00", "2", 2), ValidasiException.class) == null);
        m = pesan(() -> s.susunBooking(1, 1, "2026-12-11", "10:00", "1", 2), ValidasiException.class);
        cek("Hari ini jam sudah lewat/sedang berjalan ditolak: " + m, m != null && m.contains("sudah lewat"));
        cek("Hari ini jam depan (11:00) diterima", pesan(() -> s.susunBooking(1, 1, "2026-12-11", "11:00", "1", 2), ValidasiException.class) == null);
        m = pesan(() -> s.susunBooking(1, 99, "2026-12-28", "19:00", "2", 2), ValidasiException.class);
        cek("Lapangan tanpa tarif ditolak: " + m, m != null && m.contains("Tarif"));

        // ---- perhitungan total/DP
        RencanaBooking r = s.susunBooking(1, 1, "2026-12-28", "16:00", "2", 2);
        cek("Total 16-18 L1 = 250000 (siang+malam)", r.getBooking().getTotalBiaya().intValue() == 250000);
        cek("Detail: jam 16 SIANG 100000, jam 17 MALAM 150000",
            r.getDetail().get(0).getJenisTarif() == JenisTarif.SIANG && r.getDetail().get(1).getJenisTarif() == JenisTarif.MALAM
            && r.getDetail().get(1).getHarga().intValue() == 150000);
        cek("DP 30% = 75000", r.getBooking().hitungDp().intValue() == 75000);
        cek("Batas DP = 12:00 (jam fixed + 2)", r.getBooking().getBatasDp().equals(LocalDateTime.of(2026, 12, 11, 12, 0)));
        cek("Total L3 10-12 = 160000", s.susunBooking(1, 3, "2026-12-28", "10:00", "2", 2).getBooking().getTotalBiaya().intValue() == 160000);
        cek("susunBooking tidak menyimpan (tetap 8 booking)", s.cari("", null, "").size() == 8);

        // ---- bentrok
        m = pesan(() -> s.buatBooking(1, 1, "2026-12-20", "20:00", "2", 2), ValidasiException.class);
        cek("Bentrok sebagian dengan BK-20261220-001 ditolak: " + m, m != null && m.contains("Slot sudah terisi"));
        m = pesan(() -> s.buatBooking(1, 1, "2026-12-20", "18:00", "4", 2), ValidasiException.class);
        cek("Bentrok membungkus ditolak", m != null && m.contains("Slot sudah terisi"));
        cek("Bersambung tepat 21:00-22:00 diterima (tidak bentrok)", !dao.adaBentrok(1, LocalDate.of(2026, 12, 20), LocalTime.of(21, 0), LocalTime.of(22, 0)));
        cek("Slot booking DIBATALKAN (BK-20261210-001) tidak menahan slot", !dao.adaBentrok(2, LocalDate.of(2026, 12, 10), LocalTime.of(9, 0), LocalTime.of(10, 0)));
        cek("Lapangan lain di jam yang sama tidak bentrok", !dao.adaBentrok(2, LocalDate.of(2026, 12, 20), LocalTime.of(19, 0), LocalTime.of(21, 0)));

        // ---- simpan transaksi
        RencanaBooking b1 = s.buatBooking(2, 1, "2026-12-28", "16:00", "2", 2);
        cek("Simpan berhasil, kode = BK-20261228-001: " + b1.getBooking().getKodeBooking(), "BK-20261228-001".equals(b1.getBooking().getKodeBooking()));
        Booking dibaca = dao.cariByKode("BK-20261228-001");
        cek("Baca ulang: status MENUNGGU_DP, total 250000, batas DP 12:00",
            dibaca != null && dibaca.getStatus() == StatusBooking.MENUNGGU_DP && dibaca.getTotalBiaya().intValue() == 250000
            && dibaca.getBatasDp().equals(LocalDateTime.of(2026, 12, 11, 12, 0)));
        RencanaBooking b2 = s.buatBooking(3, 2, "2026-12-28", "09:00", "1", 3);
        cek("Kode kedua di tanggal yang sama = -002 pada lapangan lain: " + b2.getBooking().getKodeBooking(), "BK-20261228-002".equals(b2.getBooking().getKodeBooking()));
        m = pesan(() -> s.buatBooking(3, 1, "2026-12-28", "17:00", "1", 3), ValidasiException.class);
        cek("Booking kedua di slot yang baru disimpan ditolak (bentrok)", m != null && m.contains("Slot sudah terisi"));
        cek("Detail tersimpan 2 baris untuk booking pertama", jumlahDetail("BK-20261228-001") == 2);

        // ---- transaksi atomik: pelanggan tidak ada -> FK gagal -> tidak ada sisa
        int sebelum = s.cari("", null, "").size();
        m = pesan(() -> s.buatBooking(9999, 1, "2026-12-29", "10:00", "2", 2), DAOException.class);
        cek("FK pelanggan salah -> DAOException, pesan jelas: " + m, m != null && m.contains("gagal disimpan"));
        cek("Rollback: jumlah booking tidak berubah", s.cari("", null, "").size() == sebelum);
        cek("Rollback: tidak ada detail yatim", jumlahDetailYatim() == 0);

        // ---- ubah status
        Booking bk = dao.cariByKode("BK-20261228-001");
        cek("ubahStatus MENUNGGU_DP->TERKONFIRMASI berhasil", dao.ubahStatus(bk.getIdBooking(), StatusBooking.MENUNGGU_DP, StatusBooking.TERKONFIRMASI));
        cek("ubahStatus dengan status asal usang ditolak (false)", !dao.ubahStatus(bk.getIdBooking(), StatusBooking.MENUNGGU_DP, StatusBooking.TERKONFIRMASI));
        cek("ubahStatus transisi ilegal -> IllegalArgumentException", pesan(() -> dao.ubahStatus(bk.getIdBooking(), StatusBooking.MENUNGGU_DP, StatusBooking.LUNAS), IllegalArgumentException.class) != null);
        cek("cariByKode kode tidak ada = null", dao.cariByKode("BK-00000000-999") == null);

        // ---- pencarian F5
        cek("Cari 'budi' = 2", s.cari("budi", null, "").size() == 2);
        cek("Cari kode 'BK-202612' = 10", s.cari("BK-202612", null, "").size() == 10);
        cek("Cari status LUNAS = 3", s.cari("", StatusBooking.LUNAS, "").size() == 3);
        cek("Cari status DIBATALKAN = 2", s.cari("", StatusBooking.DIBATALKAN, "").size() == 2);
        cek("Cari tanggal 2026-12-20 = 1", s.cari("", null, "2026-12-20").size() == 1);
        cek("Cari kombinasi budi+TERKONFIRMASI+2026-12-20 = 1", s.cari("budi", StatusBooking.TERKONFIRMASI, "2026-12-20").size() == 1);
        cek("Hasil kosong ditangani (list kosong)", s.cari("tidakada", null, "").isEmpty());
        cek("Karakter % dicari sebagai teks (0 hasil)", s.cari("%", null, "").isEmpty());
        cek("Kata injection tidak merusak (0 hasil, tidak error)", s.cari("'; DROP TABLE booking; --", null, "").isEmpty());
        cek("Tabel booking masih ada setelah injection", s.cari("", null, "").size() == 10);
        m = pesan(() -> s.cari("", null, "20-12-2026"), ValidasiException.class);
        cek("Format tanggal pencarian salah ditolak: " + m, m != null && m.contains("yyyy-MM-dd"));
        m = pesan(() -> s.cari("x".repeat(101), null, ""), ValidasiException.class);
        cek("Kata kunci >100 karakter ditolak", m != null);
        RingkasanBooking pertama = s.cari("", null, "").get(0);
        cek("Urutan terbaru dulu: " + pertama.getKodeBooking(), pertama.getTanggalMain().equals(LocalDate.of(2026, 12, 28)));
        cek("Ringkasan memuat nama pelanggan & lapangan", s.cari("BK-20261220-001", null, "").get(0).getNamaLapangan().equals("Lapangan 1"));

        // ---- pelanggan baru
        m = pesan(() -> ps.tambah("", "081234567890", ""), ValidasiException.class);
        cek("Nama kosong ditolak: " + m, m != null && m.contains("Nama"));
        m = pesan(() -> ps.tambah("Gita", "12345", ""), ValidasiException.class);
        cek("Telepon tidak valid ditolak: " + m, m != null && m.contains("Nomor telepon"));
        m = pesan(() -> ps.tambah("Gita", "081234567890", "bukan-email"), ValidasiException.class);
        cek("Email tidak valid ditolak: " + m, m != null && m.contains("email"));
        m = pesan(() -> ps.tambah("Gita", "081200000001", ""), ValidasiException.class);
        cek("Telepon duplikat ditolak: " + m, m != null && m.contains("sudah terdaftar"));
        Pelanggan baru = ps.tambah("  Gita Permata ", "081234567890", "gita@contoh.test");
        cek("Pelanggan baru tersimpan dengan id>0 dan nama di-trim", baru.getIdPelanggan() > 0 && baru.getNama().equals("Gita Permata"));
        cek("Pelanggan baru dapat dicari", ps.cari("gita").size() == 1);

        System.out.println("\nHasil: " + lulus + " lulus, " + gagal + " gagal");
    }
    static int jumlahDetail(String kode) throws Exception {
        try (var c = arena7.util.KoneksiDB.buka(); var p = c.prepareStatement("SELECT COUNT(*) FROM detail_booking d JOIN booking b USING(id_booking) WHERE b.kode_booking=?")) {
            p.setString(1, kode); var rs = p.executeQuery(); rs.next(); return rs.getInt(1); }
    }
    static int jumlahDetailYatim() throws Exception {
        try (var c = arena7.util.KoneksiDB.buka(); var p = c.prepareStatement("SELECT COUNT(*) FROM detail_booking d LEFT JOIN booking b USING(id_booking) WHERE b.id_booking IS NULL")) {
            var rs = p.executeQuery(); rs.next(); return rs.getInt(1); }
    }
}

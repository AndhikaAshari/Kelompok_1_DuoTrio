import arena7.dao.impl.*;
import arena7.service.*;

/** Uji data master lapangan/tarif dan kelola pengguna. Jalankan pada database yang baru diimpor. */
public class CekDataMaster {
    static int lulus = 0, gagal = 0;
    static void cek(String n, boolean ok) { System.out.println((ok ? "[LULUS] " : "[GAGAL] ") + n); if (ok) lulus++; else gagal++; }
    interface Aksi { void jalan() throws Exception; }
    static boolean ditolak(Aksi a, String isi) {
        try { a.jalan(); return false; } catch (ValidasiException e) { return e.getMessage().contains(isi); }
        catch (Exception e) { System.out.println(e); return false; }
    }

    public static void main(String[] x) throws Exception {
        LapanganService l = new LapanganService(new LapanganDAOImpl());
        cek("Nama ganda ditolak", ditolak(() -> l.simpan(0, "Lapangan 1", "Vinyl", true, "90000", "120000"), "sudah dipakai"));
        cek("Harga bukan angka ditolak", ditolak(() -> l.simpan(0, "Lapangan 4", "Vinyl", true, "abc", "120000"), "Harga siang"));
        l.simpan(0, "Lapangan 4", "Sintetis", true, "90000", "120000");
        cek("Lapangan baru tersimpan", l.daftarAktif().size() == 4);
        l.simpan(1, "Lapangan 1", "Vinyl", false, "110000", "160000");
        cek("Lapangan nonaktif hilang dari daftar", l.daftarAktif().size() == 3);
        cek("Tarif lapangan nonaktif kosong", new TarifDAOImpl().daftarTarif(1).isEmpty());

        PenggunaService p = new PenggunaService(new PenggunaDAOImpl());
        cek("Sandi lemah ditolak", ditolak(() -> p.tambah("kasir3", "abc", "Kasir", "PETUGAS"), "Kata sandi"));
        cek("Username ganda ditolak", ditolak(() -> p.tambah("admin", "rahasia123", "X", "ADMIN"), "sudah dipakai"));
        p.tambah("kasir3", "rahasia123", "Kasir Tiga", "PETUGAS");
        cek("Pengguna baru dapat login", new PenggunaDAOImpl().autentikasi("kasir3", "rahasia123") != null);
        cek("Tidak bisa menonaktifkan diri sendiri", ditolak(() -> p.ubahAktif(1, false, 1), "sedang dipakai"));
        System.out.println("Hasil: " + lulus + " lulus, " + gagal + " gagal");
    }
}

package arena7.model;

import java.util.EnumSet;
import java.util.Set;

/** Petugas: menangani transaksi harian dan laporan, tanpa data master dan kelola pengguna. */
public class Petugas extends Pengguna {

    public Petugas(int id, String username, String namaLengkap) {
        super(id, username, namaLengkap);
    }

    @Override
    public String getPeran() {
        return "PETUGAS";
    }

    @Override
    public Set<Fitur> getHakAkses() {
        return EnumSet.of(Fitur.BOOKING, Fitur.PEMBAYARAN, Fitur.PEMBATALAN, Fitur.LAPORAN);
    }
}

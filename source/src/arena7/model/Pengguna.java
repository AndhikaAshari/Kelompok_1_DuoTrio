package arena7.model;

import java.util.Set;

/**
 * Kelas abstrak pengguna aplikasi (abstraksi). Atribut bersifat private final
 * (enkapsulasi): setelah login, identitas dan hak akses tidak dapat diubah.
 * Perilaku hak akses ditentukan subclass (pewarisan + polimorfisme).
 */
public abstract class Pengguna {

    private final int id;
    private final String username;
    private final String namaLengkap;

    protected Pengguna(int id, String username, String namaLengkap) {
        this.id = id;
        this.username = username;
        this.namaLengkap = namaLengkap;
    }

    public int getId() { return id; }
    public String getUsername() { return username; }
    public String getNamaLengkap() { return namaLengkap; }

    /** Nama peran seperti tersimpan di kolom pengguna.peran. */
    public abstract String getPeran();

    /** Fitur yang boleh diakses oleh peran ini. */
    public abstract Set<Fitur> getHakAkses();

    public boolean boleh(Fitur fitur) {
        return getHakAkses().contains(fitur);
    }

    @Override
    public String toString() {
        return namaLengkap + " (" + getPeran() + ")";
    }
}

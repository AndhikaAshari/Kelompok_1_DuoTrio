package arena7.model;

/** Membuat subclass Pengguna yang sesuai dengan nilai kolom peran di basis data. */
public final class PenggunaFactory {

    private PenggunaFactory() { }

    public static Pengguna buat(int id, String username, String namaLengkap, String peran) {
        switch (peran) {
            case "ADMIN":
                return new Admin(id, username, namaLengkap);
            case "PETUGAS":
                return new Petugas(id, username, namaLengkap);
            default:
                throw new IllegalArgumentException("Peran tidak dikenal: " + peran);
        }
    }
}

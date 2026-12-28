package arena7.model;

/** Akun pelanggan yang sudah login di website. Tidak dapat diubah; tidak memuat hash kata sandi. */
public final class AkunPelanggan {

    private final int idPelanggan;
    private final String nama;
    private final String noTelepon;

    public AkunPelanggan(int idPelanggan, String nama, String noTelepon) {
        this.idPelanggan = idPelanggan;
        this.nama = nama;
        this.noTelepon = noTelepon;
    }

    public int getIdPelanggan() { return idPelanggan; }
    public String getNama() { return nama; }
    public String getNoTelepon() { return noTelepon; }

    @Override
    public String toString() {
        return nama + " (" + noTelepon + ")";
    }
}

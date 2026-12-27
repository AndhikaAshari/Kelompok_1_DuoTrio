package arena7.model;

/** Pelanggan penyewa lapangan. Tidak dapat diubah setelah dibuat; toString() dipakai oleh JComboBox. */
public final class Pelanggan {

    private final int idPelanggan;
    private final String nama;
    private final String noTelepon;
    private final String email;

    public Pelanggan(int idPelanggan, String nama, String noTelepon, String email) {
        this.idPelanggan = idPelanggan;
        this.nama = nama;
        this.noTelepon = noTelepon;
        this.email = email;
    }

    public int getIdPelanggan() { return idPelanggan; }
    public String getNama() { return nama; }
    public String getNoTelepon() { return noTelepon; }
    public String getEmail() { return email; }

    @Override
    public String toString() {
        return nama + " - " + noTelepon;
    }
}

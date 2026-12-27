package arena7.model;

/** Lapangan futsal. Tidak dapat diubah setelah dibuat; toString() dipakai oleh JComboBox. */
public final class Lapangan {

    private final int idLapangan;
    private final String namaLapangan;
    private final String jenisLantai;
    private final boolean aktif;

    public Lapangan(int idLapangan, String namaLapangan, String jenisLantai, boolean aktif) {
        this.idLapangan = idLapangan;
        this.namaLapangan = namaLapangan;
        this.jenisLantai = jenisLantai;
        this.aktif = aktif;
    }

    public int getIdLapangan() { return idLapangan; }
    public String getNamaLapangan() { return namaLapangan; }
    public String getJenisLantai() { return jenisLantai; }
    public boolean isAktif() { return aktif; }

    @Override
    public String toString() {
        return namaLapangan + " (" + jenisLantai + ")";
    }
}

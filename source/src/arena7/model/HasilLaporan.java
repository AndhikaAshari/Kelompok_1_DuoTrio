package arena7.model;

import java.util.List;

/** Isi satu laporan siap tampil dan cetak: judul, parameter, tabel, dan total. */
public final class HasilLaporan {

    private final String judul;
    private final String parameter;
    private final String[] kolom;
    private final List<String[]> baris;
    private final String ringkasan;

    public HasilLaporan(String judul, String parameter, String[] kolom, List<String[]> baris, String ringkasan) {
        this.judul = judul;
        this.parameter = parameter;
        this.kolom = kolom.clone();
        this.baris = java.util.Collections.unmodifiableList(baris);
        this.ringkasan = ringkasan;
    }

    public String getJudul() { return judul; }
    public String getParameter() { return parameter; }
    public String[] getKolom() { return kolom.clone(); }
    public List<String[]> getBaris() { return baris; }
    public String getRingkasan() { return ringkasan; }
}

package arena7.web;

/** Permintaan HTTP tidak dapat diproses (format rusak, terlalu besar, dsb.). Membawa kode status HTTP. */
public class PermintaanDitolakException extends Exception {

    private static final long serialVersionUID = 1L;
    private final int status;

    public PermintaanDitolakException(int status, String pesan) {
        super(pesan);
        this.status = status;
    }

    public int getStatus() {
        return status;
    }
}

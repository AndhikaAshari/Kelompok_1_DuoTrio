package arena7.dao;

/** Nomor telepon sudah dipakai pelanggan lain (pelanggaran kolom UNIQUE saat menyimpan). */
public class NomorSudahAdaException extends DAOException {

    private static final long serialVersionUID = 1L;

    public NomorSudahAdaException(Throwable penyebab) {
        super("Nomor telepon sudah terdaftar.", penyebab);
    }
}

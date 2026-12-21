package arena7.service;

/** Input pengguna tidak memenuhi aturan (field wajib, format, batas nilai, duplikasi). */
public class ValidasiException extends Exception {

    public ValidasiException(String pesan) {
        super(pesan);
    }
}

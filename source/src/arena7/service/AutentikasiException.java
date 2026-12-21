package arena7.service;

/** Username atau kata sandi tidak cocok. */
public class AutentikasiException extends Exception {

    public AutentikasiException(String pesan) {
        super(pesan);
    }
}

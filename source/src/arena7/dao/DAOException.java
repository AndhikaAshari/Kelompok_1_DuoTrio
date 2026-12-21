package arena7.dao;

/** Pembungkus kegagalan akses data agar GUI tidak bergantung pada java.sql. */
public class DAOException extends Exception {

    public DAOException(String pesan, Throwable penyebab) {
        super(pesan, penyebab);
    }
}

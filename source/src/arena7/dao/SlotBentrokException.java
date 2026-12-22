package arena7.dao;

/** Slot lapangan sudah terisi booking lain (terdeteksi saat menyimpan di dalam transaksi). */
public class SlotBentrokException extends DAOException {

    private static final long serialVersionUID = 1L;

    public SlotBentrokException(String pesan) {
        super(pesan, null);
    }
}

package arena7.dao;

import arena7.model.Pembayaran;

import java.math.BigDecimal;

/** Kontrak akses data pembayaran. */
public interface PembayaranDAO {

    /** Jumlah DP dan pelunasan yang sudah diterima untuk satu booking. */
    BigDecimal totalDibayar(int idBooking) throws DAOException;

    /**
     * Mencatat pembayaran DAN mengubah status booking dalam satu transaksi.
     * @return false bila status booking sudah diubah pengguna lain (tidak ada yang tersimpan)
     */
    boolean bayar(Pembayaran pembayaran) throws DAOException;
}

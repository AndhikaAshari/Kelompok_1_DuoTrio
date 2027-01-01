package arena7.dao;

import arena7.model.RencanaPembatalan;

/** Kontrak akses data pembatalan oleh petugas. */
public interface PembatalanDAO {

    /**
     * Mengubah status, mencatat baris REFUND (bila ada), dan mencatat pembatalan dalam satu transaksi.
     * @return false bila status booking sudah diubah pengguna lain
     */
    boolean batalkan(RencanaPembatalan rencana, String alasan, int idPengguna) throws DAOException;
}

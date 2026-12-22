package arena7.dao;

import arena7.model.Tarif;

import java.util.List;

/** Kontrak akses data tarif. */
public interface TarifDAO {

    /** Tarif siang dan malam milik satu lapangan (kosong bila lapangan belum punya tarif). */
    List<Tarif> daftarTarif(int idLapangan) throws DAOException;
}

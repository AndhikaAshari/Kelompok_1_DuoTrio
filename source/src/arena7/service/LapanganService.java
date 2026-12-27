package arena7.service;

import arena7.dao.DAOException;
import arena7.dao.LapanganDAO;
import arena7.model.Lapangan;

import java.util.List;

public class LapanganService {

    private final LapanganDAO lapanganDAO;

    public LapanganService(LapanganDAO lapanganDAO) {
        this.lapanganDAO = lapanganDAO;
    }

    public List<Lapangan> daftarAktif() throws DAOException {
        return lapanganDAO.daftarAktif();
    }
}

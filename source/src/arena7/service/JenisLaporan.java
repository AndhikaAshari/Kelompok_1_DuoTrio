package arena7.service;

import arena7.dao.DAOException;
import arena7.model.HasilLaporan;

import java.time.LocalDate;

/** Kontrak laporan berparameter (interface): form memanggil susun() tanpa tahu jenis laporannya. */
public interface JenisLaporan {

    HasilLaporan susun(LocalDate dari, LocalDate sampai) throws DAOException;
}

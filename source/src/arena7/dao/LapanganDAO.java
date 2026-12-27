package arena7.dao;

import arena7.model.Lapangan;

import java.util.List;

/** Kontrak akses data lapangan. Operasi tambah/ubah/hapus ditambahkan pada modul data master. */
public interface LapanganDAO {

    List<Lapangan> daftarAktif() throws DAOException;
}

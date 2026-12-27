package arena7.dao;

import arena7.model.Pelanggan;

import java.util.List;

/** Kontrak akses data pelanggan. Operasi ubah/hapus ditambahkan pada modul data master. */
public interface PelangganDAO {

    /** Pencarian nama atau nomor telepon (sebagian). Kata kosong = semua pelanggan (maks. 50, urut nama). */
    List<Pelanggan> cari(String kata) throws DAOException;

    boolean adaNoTelepon(String noTelepon) throws DAOException;

    /** Menyimpan pelanggan baru; mengembalikan objek baru yang sudah memiliki id. */
    Pelanggan simpan(Pelanggan baru) throws DAOException;
}

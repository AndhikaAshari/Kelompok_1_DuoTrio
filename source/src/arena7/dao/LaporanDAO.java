package arena7.dao;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/** Kontrak pembacaan data laporan (rentang tanggal inklusif). */
public interface LaporanDAO {

    /** Arus uang menurut tanggal bayar: {waktu, kode, lapangan, jenis, nominal(BigDecimal)}. */
    List<Object[]> arusUang(LocalDate dari, LocalDate sampai) throws DAOException;

    /** Per lapangan menurut tanggal main: {nama, jumlahJam(Number), nilai(BigDecimal)}; booking batal diabaikan. */
    List<Object[]> pemakaianLapangan(LocalDate dari, LocalDate sampai) throws DAOException;
}

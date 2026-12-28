package arena7.model;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

/**
 * Header transaksi booking. Status bersifat private dan hanya berubah lewat
 * konfirmasiDp(), lunasi(), dan batalkan() yang memeriksa transisi (enkapsulasi).
 */
public class Booking {

    public static final BigDecimal PERSEN_DP = new BigDecimal("0.30");

    private int idBooking;
    private String kodeBooking;
    private final int idPelanggan;
    private final int idLapangan;
    private final LocalDate tanggalMain;
    private final LocalTime jamMulai;
    private final LocalTime jamSelesai;
    private final BigDecimal totalBiaya;
    private StatusBooking status;
    private final LocalDateTime batasDp;
    private final int idPengguna;
    private SumberBooking sumber = SumberBooking.PETUGAS;

    public Booking(int idPelanggan, int idLapangan, LocalDate tanggalMain, LocalTime jamMulai,
                   LocalTime jamSelesai, BigDecimal totalBiaya, StatusBooking status,
                   LocalDateTime batasDp, int idPengguna) {
        if (!jamSelesai.isAfter(jamMulai)) {
            throw new IllegalArgumentException("Jam selesai harus setelah jam mulai.");
        }
        if (totalBiaya == null || totalBiaya.signum() < 0) {
            throw new IllegalArgumentException("Total biaya tidak boleh negatif.");
        }
        this.idPelanggan = idPelanggan;
        this.idLapangan = idLapangan;
        this.tanggalMain = tanggalMain;
        this.jamMulai = jamMulai;
        this.jamSelesai = jamSelesai;
        this.totalBiaya = totalBiaya;
        this.status = status;
        this.batasDp = batasDp;
        this.idPengguna = idPengguna;
    }

    /** Booking baru: status MENUNGGU_DP, batas DP = waktu dibuat + 2 jam (AB-05). */
    public static Booking baru(int idPelanggan, int idLapangan, LocalDate tanggal, LocalTime mulai,
                               LocalTime selesai, BigDecimal total, LocalDateTime sekarang, int idPengguna) {
        return new Booking(idPelanggan, idLapangan, tanggal, mulai, selesai, total,
                StatusBooking.MENUNGGU_DP, sekarang.plusHours(2), idPengguna);
    }

    // ----- perilaku -----
    /** Booking yang dibaca dari basis data dengan sumber tertentu. */
    public Booking(int idPelanggan, int idLapangan, LocalDate tanggalMain, LocalTime jamMulai,
                   LocalTime jamSelesai, BigDecimal totalBiaya, StatusBooking status,
                   LocalDateTime batasDp, int idPengguna, SumberBooking sumber) {
        this(idPelanggan, idLapangan, tanggalMain, jamMulai, jamSelesai, totalBiaya, status, batasDp, idPengguna);
        this.sumber = sumber;
    }

    /** Booking dari website pelanggan: tanpa petugas pencatat (idPengguna = 0), sumber WEB. */
    public static Booking baruDariWeb(int idPelanggan, int idLapangan, LocalDate tanggal, LocalTime mulai,
                                      LocalTime selesai, BigDecimal total, LocalDateTime sekarang) {
        return new Booking(idPelanggan, idLapangan, tanggal, mulai, selesai, total,
                StatusBooking.MENUNGGU_DP, sekarang.plusHours(2), 0, SumberBooking.WEB);
    }

    /** DP = 30% dari total, dibulatkan ke rupiah. */
    public BigDecimal hitungDp() {
        return dpDari(totalBiaya);
    }

    /** Aturan DP 30% dibulatkan ke rupiah, dipakai juga untuk tampilan riwayat. */
    public static BigDecimal dpDari(BigDecimal total) {
        return total.multiply(PERSEN_DP).setScale(0, RoundingMode.HALF_UP);
    }

    public int getDurasiJam() {
        return (int) Duration.between(jamMulai, jamSelesai).toHours();
    }

    /** Aturan bentrok AB-03: lapangan dan tanggal sama, mulai_baru < selesai_lama dan selesai_baru > mulai_lama. */
    public boolean bentrokDengan(int idLapanganLain, LocalDate tanggalLain, LocalTime mulaiLain, LocalTime selesaiLain) {
        return idLapangan == idLapanganLain
                && tanggalMain.equals(tanggalLain)
                && jamMulai.isBefore(selesaiLain)
                && jamSelesai.isAfter(mulaiLain);
    }

    /** Waktu mulai bermain, dipakai menghitung jarak pembatalan untuk refund. */
    public LocalDateTime waktuMain() {
        return LocalDateTime.of(tanggalMain, jamMulai);
    }

    public boolean dpLewatBatas(LocalDateTime sekarang) {
        return status == StatusBooking.MENUNGGU_DP && sekarang.isAfter(batasDp);
    }

    public void konfirmasiDp() {
        pindahKe(StatusBooking.TERKONFIRMASI);
    }

    public void lunasi() {
        pindahKe(StatusBooking.LUNAS);
    }

    public void batalkan() {
        pindahKe(StatusBooking.DIBATALKAN);
    }

    private void pindahKe(StatusBooking tujuan) {
        if (!status.bolehPindahKe(tujuan)) {
            throw new IllegalStateException("Status " + status + " tidak dapat diubah menjadi " + tujuan + ".");
        }
        status = tujuan;
    }

    // ----- getter -----
    public int getIdBooking() { return idBooking; }
    public void setIdBooking(int idBooking) { this.idBooking = idBooking; }
    public String getKodeBooking() { return kodeBooking; }
    public void setKodeBooking(String kodeBooking) { this.kodeBooking = kodeBooking; }
    public int getIdPelanggan() { return idPelanggan; }
    public int getIdLapangan() { return idLapangan; }
    public LocalDate getTanggalMain() { return tanggalMain; }
    public LocalTime getJamMulai() { return jamMulai; }
    public LocalTime getJamSelesai() { return jamSelesai; }
    public BigDecimal getTotalBiaya() { return totalBiaya; }
    public StatusBooking getStatus() { return status; }
    public LocalDateTime getBatasDp() { return batasDp; }
    public int getIdPengguna() { return idPengguna; }
    public SumberBooking getSumber() { return sumber; }
}

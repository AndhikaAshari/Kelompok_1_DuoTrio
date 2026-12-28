package arena7.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

/** Baris hasil pencarian booking: gabungan booking, nama pelanggan, dan nama lapangan (hanya untuk dibaca). */
public final class RingkasanBooking {

    private final int idBooking;
    private final String kodeBooking;
    private final String namaPelanggan;
    private final String namaLapangan;
    private final LocalDate tanggalMain;
    private final LocalTime jamMulai;
    private final LocalTime jamSelesai;
    private final BigDecimal totalBiaya;
    private final StatusBooking status;
    private final SumberBooking sumber;
    private final LocalDateTime batasDp;

    public RingkasanBooking(int idBooking, String kodeBooking, String namaPelanggan, String namaLapangan,
                            LocalDate tanggalMain, LocalTime jamMulai, LocalTime jamSelesai,
                            BigDecimal totalBiaya, StatusBooking status, SumberBooking sumber,
                            LocalDateTime batasDp) {
        this.idBooking = idBooking;
        this.kodeBooking = kodeBooking;
        this.namaPelanggan = namaPelanggan;
        this.namaLapangan = namaLapangan;
        this.tanggalMain = tanggalMain;
        this.jamMulai = jamMulai;
        this.jamSelesai = jamSelesai;
        this.totalBiaya = totalBiaya;
        this.status = status;
        this.sumber = sumber;
        this.batasDp = batasDp;
    }

    public int getIdBooking() { return idBooking; }
    public String getKodeBooking() { return kodeBooking; }
    public String getNamaPelanggan() { return namaPelanggan; }
    public String getNamaLapangan() { return namaLapangan; }
    public LocalDate getTanggalMain() { return tanggalMain; }
    public LocalTime getJamMulai() { return jamMulai; }
    public LocalTime getJamSelesai() { return jamSelesai; }
    public BigDecimal getTotalBiaya() { return totalBiaya; }
    public StatusBooking getStatus() { return status; }
    public SumberBooking getSumber() { return sumber; }
    public LocalDateTime getBatasDp() { return batasDp; }
    public BigDecimal hitungDp() { return Booking.dpDari(totalBiaya); }
}

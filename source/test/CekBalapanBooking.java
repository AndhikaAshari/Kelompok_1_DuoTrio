/**
 * Uji dua petugas menyimpan slot yang sama bersamaan (15 putaran). Hasil yang benar: di setiap putaran tepat
 * satu berhasil dan satu mendapat SlotBentrokException (tidak pernah booking ganda). Menambah data pada
 * 1-11 Januari 2027; impor ulang data_uji.sql setelahnya. Jalankan seperti CekBookingService.
 */
import arena7.dao.*; import arena7.dao.impl.*; import arena7.model.*;
import java.math.BigDecimal; import java.time.*; import java.util.*; import java.util.concurrent.*;
public class CekBalapanBooking {
    public static void main(String[] a) throws Exception {
        int ulang = 15, aman = 0, ganda = 0; Map<String,Integer> hasilJenis = new TreeMap<>();
        for (int r = 0; r < ulang; r++) {
            LocalDate tgl = LocalDate.of(2027, 1, 1).plusDays(r % 10);
            int lap = 1 + (r / 10);               // pakai kombinasi tanggal/lapangan baru tiap putaran
            BookingDAO dao = new BookingDAOImpl();
            ExecutorService ex = Executors.newFixedThreadPool(2); CountDownLatch mulai = new CountDownLatch(1);
            List<Future<String>> f = new ArrayList<>();
            for (int i = 0; i < 2; i++) {
                final int n = i;
                f.add(ex.submit(() -> {
                    Booking b = Booking.baru(1 + n, lap, tgl, LocalTime.of(19, 0), LocalTime.of(21, 0), new BigDecimal(300000), LocalDateTime.of(2026,12,12,10,0), 2);
                    List<DetailBooking> d = List.of(new DetailBooking(LocalTime.of(19,0), LocalTime.of(20,0), JenisTarif.MALAM, new BigDecimal(150000)),
                                                    new DetailBooking(LocalTime.of(20,0), LocalTime.of(21,0), JenisTarif.MALAM, new BigDecimal(150000)));
                    mulai.await();
                    try { dao.simpan(b, d); return "OK"; } catch (SlotBentrokException e) { return "BENTROK"; } catch (DAOException e) { return "DAO:" + e.getCause().getClass().getSimpleName(); }
                }));
            }
            mulai.countDown(); String r1 = f.get(0).get(), r2 = f.get(1).get(); ex.shutdown();
            int ok = (r1.equals("OK") ? 1 : 0) + (r2.equals("OK") ? 1 : 0);
            if (ok == 1) aman++; else ganda++;
            hasilJenis.merge(r1 + "+" + r2, 1, Integer::sum);
        }
        System.out.println("Putaran=" + ulang + " tepat-satu-berhasil=" + aman + " ganda/gagal-semua=" + ganda + " sebaran=" + hasilJenis);
    }
}

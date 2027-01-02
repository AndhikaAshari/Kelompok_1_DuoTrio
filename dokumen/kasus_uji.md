# Kasus Uji F1-F6

Lingkungan uji otomatis: Linux, JDK 21, MariaDB 10.11 (driver MariaDB), data `schema.sql` + `data_uji.sql`.
Kolom "Di Laragon" diisi setelah kelompok mengulang uji di komputer sendiri dan menyimpan tangkapan layar.

| No | Fitur | Jenis | Input | Hasil harapan | Hasil uji otomatis | Bukti | Di Laragon |
|----|-------|-------|-------|---------------|--------------------|-------|------------|
| 1 | F1 | Normal | Login admin / admin123 | Menu utama sesuai peran | Lulus (autentikasi) | CekDataMaster, demo GUI | |
| 2 | F1 | Salah | Sandi pelanggan berisi SQL injection | Ditolak tanpa error | Lulus | CekAkunPelanggan | |
| 3 | F2 P1 | Normal | Booking baru 1 jam | Status MENUNGGU_DP | Lulus | CekBookingService | |
| 4 | F2 P1 | Salah | Slot yang sudah terisi | Ditolak | Lulus | CekBookingService | |
| 5 | F2 P2 | Normal | DP 90000 untuk BK-20261222-001 | TERKONFIRMASI | Lulus | CekPembayaran | |
| 6 | F2 P2 | Batas | DP 89999 | Ditolak | Lulus | CekPembayaran | |
| 7 | F2 P2 | Batas | Bayar DP 3 jam setelah booking | Dibatalkan otomatis | Lulus | CekPembayaran | |
| 8 | F2 P3 | Lintas modul | Pelunasan 210000 setelah DP | LUNAS, total dibayar 300000 | Lulus | CekPembayaran | |
| 9 | F2 P4 | Lintas modul | Batalkan 12 jam sebelum main | Refund 45000, slot kosong lagi | Lulus | CekPembatalan | |
| 10 | F2 P4 | Batas | Tepat 24 jam dan 3 jam sebelum main | 100% dan 50% | Lulus | CekPembatalan | |
| 11 | F3 | Normal | Baca ulang status setelah simpan | Data menetap di database | Lulus | CekPembayaran | |
| 12 | F4 | Salah | Tanggal 2026-02-30, jam 19:30 | Pesan jelas, tidak crash | Lulus | CekBookingService | |
| 13 | F4 | Salah | Nomor telepon dan nama lapangan ganda | Ditolak | Lulus | CekBookingService, CekDataMaster | |
| 14 | F5 | Normal/batas | Cari "budi", cari "%" | 1 hasil; 0 hasil | Lulus | CekBookingService | |
| 15 | F6 | Normal | Pendapatan 2026-12-01 s.d. 2026-12-09 | Bersih Rp 768.000 | Lulus | CekLaporan | |
| 16 | F6 | Batas | Okupansi pada tanggal berisi booking batal saja | Jam terpakai 0 | Lulus | CekLaporan | |

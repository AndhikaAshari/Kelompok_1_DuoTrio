# Catatan Serah Terima: Andhika -> Nazriel

Pekerjaan Andhika (login, booking, tarif, pencarian) selesai. Dokumen ini menjelaskan apa yang sudah ada,
bagaimana memakainya, dan apa yang harus dikerjakan berikutnya.

## 1. Yang sudah selesai
| Fitur | Kelas utama |
|---|---|
| Login, hash sandi, peran (F1) | `AuthService`, `PenggunaDAOImpl`, `PasswordUtil`, `LoginForm` |
| Booking + bentrok + tarif siang/malam (P1, F2, F4) | `Booking`, `Tarif*`, `BookingService`, `BookingDAOImpl`, `BookingForm` |
| Pencarian pelanggan dan booking (F5) | `PelangganService`, `BookingService.cari`, `BookingTableModel` |

Menu Booking sudah terhubung (`MenuUtamaForm.bukaModul`). Tombol lain masih menampilkan pesan "belum tersedia".

## 2. Yang dapat langsung dipakai pada modul pembayaran
- `BookingDAO.cariByKode(kode)` mengembalikan `Booking` (id, status, total, batas DP) atau `null`.
- `BookingDAO.ubahStatus(id, dari, ke)` mengubah status hanya bila status saat ini masih `dari`. Mengembalikan
  `false` bila petugas lain sudah mengubahnya lebih dulu.
- `Booking.hitungDp()` (30% dibulatkan), `Booking.konfirmasiDp()`, `Booking.lunasi()`, `Booking.batalkan()`
  memvalidasi transisi status. `Booking.dpLewatBatas(sekarang)` dipakai pembatalan otomatis.
- `Pembayaran` sebaiknya diperlakukan seperti `Booking`: konstruktor memvalidasi, atribut private.
- Pola yang sudah dipakai dan sebaiknya diikuti: `TugasLatar.jalankan(...)` untuk SwingWorker,
  `ValidasiException` untuk masukan salah, `Format.rupiah(...)`, `SqlUtil.escapeLike(...)`, `Clock` pada
  konstruktor service agar mudah diuji.

## 3. Hal yang harus diperhatikan
1. **DP dan perubahan status harus satu transaksi.** Pembayaran DP menulis ke `pembayaran` DAN mengubah
   `booking.status`. Jangan memanggil dua DAO terpisah. Buka satu `Connection`, `setAutoCommit(false)`, tulis
   keduanya, lalu `commit()`; bila gagal `rollback()`. Contoh polanya ada di `BookingDAOImpl.simpan`.
2. **Pembatalan otomatis (AB-06)** belum ada. Tambahkan `batalkanKedaluwarsa()` pada `BookingDAO`: cari
   booking `MENUNGGU_DP` dengan `batas_dp` lewat, ubah ke `DIBATALKAN`, dan isi `pembatalan` dengan
   `otomatis = 1`, `persen_refund = 0`. Panggil saat aplikasi dibuka dan sebelum daftar booking dimuat.
3. **Aturan tambahan yang saya putuskan** dan belum tertulis di Tabel 2.2 laporan: jam mulai pada hari ini harus
   belum lewat. Sebaiknya ditambahkan sebagai AB-10 di Bab II.
4. `RingkasanBooking` hanya untuk tampilan tabel. Operasi tulis memakai `Booking`.
5. Menambah modul ke menu: tambahkan satu `case` di `MenuUtamaForm.bukaModul`.

## 4. Pengujian
| Uji | Hasil saat serah terima |
|---|---|
| `CekModelBooking` | 35 lulus, 0 gagal |
| `CekBookingService` | 68 lulus, 0 gagal |
| `CekBalapanBooking` | 30 dari 30 putaran: tepat satu booking berhasil, tidak pernah ganda |
| GUI `BookingForm` | Dicoba: hitung, simpan, bentrok, pencarian, hasil kosong |

Diuji pada MariaDB 10.11 dengan driver MariaDB, bukan MySQL asli. **Jalankan ulang ketiga uji di Laragon** sebelum
mulai bekerja, dan catat bila ada perbedaan.

## 5. Temuan dan perbaikan
- Pada uji dua petugas menyimpan slot yang sama bersamaan, tidak pernah terjadi booking ganda, tetapi petugas
  yang kalah mendapat pesan umum "Booking gagal disimpan" karena database menggagalkan transaksinya (deadlock).
  Diperbaiki di `BookingDAOImpl.simpan`: setelah deadlock, slot diperiksa ulang dan pesan "Slot sudah terisi"
  ditampilkan. Setelah perbaikan 30 putaran seluruhnya benar.
- Kolom tanggal di form belum memberi petunjuk format. Ditambahkan tooltip `yyyy-MM-dd`.

## 6. Perubahan terhadap rancangan (untuk diperbarui di Bab III oleh Ikhsan)
- Ditambahkan `DetailBooking` dan `RencanaBooking` (booking beserta rincian per jam) dan `RingkasanBooking`
  (baris hasil pencarian).
- `TarifSiang` dan `TarifMalam` hanya menerima harga; rentang jam adalah konstanta di kelasnya.
- `Booking` tidak menyimpan `dibuat_pada`; kolom itu diisi default basis data.
- Layanan `LapanganService` dan `PelangganService` dibuat sebagai bagian dari booking; CRUD lengkap
  (ubah dan hapus) milik modul data master.

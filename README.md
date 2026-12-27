# Arena 7 - Sistem Penyewaan Lapangan Futsal

Proyek Akhir **IF21W0508 - Praktikum Pemrograman II** (Studi kasus SK-10).
Aplikasi desktop Java Swing untuk GOR "Arena 7": booking lapangan, DP, pelunasan, dan pembatalan/refund.

## Anggota Kelompok 1 - Kelas B
| No | NIM | Nama | Username GitHub |
|----|-----------|------------------------------------|----------|
| 1 | 243040034 | Andhika Ashari (ketua) | AndhikaAshari |
| 2 | 243040026 | Muhammad Nazriel Bintang Putra Darajat | [username] |
| 3 | 243040017 | Ikhsan Ferdiansyah | [username] |

## Lingkungan Pengembangan
| Komponen | Versi |
|---|---|
| JDK | [isi, mis. 21] |
| IDE | [isi, mis. NetBeans 22] |
| Laragon | [isi] |
| MySQL | [isi] |
| MySQL Connector/J | [isi] |

## Cara Menjalankan
1. **Start** Laragon (Apache/MySQL). Pastikan MySQL aktif.
2. **Impor database** (urutan penting), lewat HeidiSQL (bawaan Laragon) atau terminal:
   ```
   mysql -u root < database/schema.sql
   mysql -u root < database/data_uji.sql
   ```
3. **Konfigurasi**: salin `config/db.properties.example` menjadi `config/db.properties`, lalu isi `db.user` dan `db.password` sesuai MySQL Anda.
4. Letakkan `mysql-connector-j-x.x.x.jar` di `source/lib/`.
5. **Build dan jalankan** dari folder `source/`:
   - Windows: `build.bat` lalu `run.bat`
   - Linux/macOS: `./build.sh` lalu `java -cp 'out:lib/*' arena7.Main`
   - Atau buka folder `source/` di IDE (src = `src`, library = jar di `lib`) dan jalankan `arena7.Main`.

## Akun Uji (data sintetis)
| Username | Kata sandi | Peran |
|---|---|---|
| admin | admin123 | ADMIN |
| petugas1 | petugas123 | PETUGAS |
| petugas2 | petugas123 | PETUGAS |

Menambah pengguna baru: `java -cp out arena7.util.PasswordUtil <sandi>` mencetak `salt` dan `password_hash` untuk `INSERT INTO pengguna`.

## Struktur Proyek
```
source/src/arena7/
  model/    kelas domain (Pengguna, Admin, Petugas, Fitur, ...)
  dao/      interface DAO + DAOException
  dao/impl/ implementasi JDBC (PreparedStatement)
  service/  validasi dan aturan bisnis
  view/     form Swing (tanpa SQL)
  util/     konfigurasi, koneksi, hash sandi
  report/   laporan dan cetak (Tahap 2)
database/   schema.sql, data_uji.sql
config/     db.properties.example
dokumen/    diagram, rancangan, laporan
```

## Pengujian
Berkas uji ada di `source/test/` (tanpa library uji, dijalankan dari folder `source/` setelah build):
| Berkas | Isi | Perlu database |
|---|---|---|
| `CekModelBooking` | 35 pengecekan model Booking, Tarif, status, bentrok | Tidak |
| `CekBookingService` | 68 pengecekan validasi, bentrok, transaksi, pencarian | Ya (menambah data) |
| `CekBalapanBooking` | Dua penyimpanan bersamaan pada slot yang sama | Ya (menambah data) |

Dua uji terakhir mengubah data: impor ulang `schema.sql` dan `data_uji.sql` setelahnya.
```
javac -cp "out;lib/*" -d out test/*.java
java  -cp "out;lib/*" CekModelBooking
```
(Linux/macOS: ganti `;` dengan `:`.)

## Status
- Selesai: skema dan data uji, login (F1), modul booking (proses 1) dengan deteksi bentrok dan tarif siang/malam, pencarian pelanggan dan booking (F5).
- Berikutnya: pembayaran, DP, pelunasan, dan pembatalan otomatis; lalu pembatalan, refund, dan laporan.

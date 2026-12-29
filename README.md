# Arena 7 - Sistem Penyewaan Lapangan Futsal

Proyek Akhir **IF21W0508 - Praktikum Pemrograman II** (Studi kasus SK-10).
Aplikasi desktop Java Swing untuk GOR "Arena 7" (petugas dan admin): booking lapangan, DP, pelunasan, dan pembatalan/refund.
Pelanggan memesan lapangan sendiri lewat website yang dapat dibuka di HP.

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

## Website Pelanggan (HP)
Pelanggan melihat jadwal, mendaftar, memesan lapangan, melihat riwayat, dan membatalkan booking yang belum dibayar DP
lewat browser HP. Website memakai server HTTP bawaan JDK (`com.sun.net.httpserver`), tanpa library tambahan, dan
berjalan di dalam aplikasi Swing.

1. Login ke aplikasi Swing sebagai **admin**, lalu klik **Server Web Pelanggan** dan **Mulai Server** (port 8080).
2. Form menampilkan alamat seperti `http://192.168.1.10:8080/`. Buka alamat itu di browser HP yang terhubung ke
   Wi-Fi yang sama dengan komputer. Izinkan Java pada Windows Firewall (jaringan privat) bila diminta.
3. Pembayaran DP dan pelunasan tetap dicatat petugas di aplikasi Swing. Booking dari website ditandai sumber *Website*.

| Nomor HP (username) | Kata sandi | Nama |
|---|---|---|
| 081200000001 | pelanggan123 | Budi Santoso |
| 081200000002 | pelanggan123 | Citra Lestari |
| 081200000003 | pelanggan123 | Dewi Anggraini |

Pelanggan baru mendaftar sendiri di halaman Daftar. Rincian rute, keamanan, dan keterbatasan: `dokumen/web_pelanggan.md`.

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
  web/      website pelanggan: server HTTP, sesi, halaman HTML ramah HP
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
| `CekAkunPelanggan` | Pendaftaran dan login pelanggan, hash sandi, validasi | Ya (menambah data) |
| `CekBookingPelanggan` | Ketersediaan jadwal, booking WEB, riwayat, pembatalan sendiri | Ya (menambah data) |
| `CekWebDasar` | Pengaman HTML, penguraian formulir, sesi, kerangka halaman | Tidak |
| `CekWeb` | Website dari ujung ke ujung lewat HTTP sungguhan (JDK 11+) | Ya (menambah data) |

Uji yang bertanda *menambah data* mengubah isi tabel: impor ulang `schema.sql` dan `data_uji.sql` sebelum tiap uji dan setelahnya.
```
javac -cp "out;lib/*" -d out test/*.java
java  -cp "out;lib/*" CekModelBooking
```
(Linux/macOS: ganti `;` dengan `:`.)

## Status
- Selesai: skema dan data uji, login (F1), modul booking (proses 1) dengan deteksi bentrok dan tarif siang/malam, pencarian pelanggan dan booking (F5), website pelanggan (daftar, jadwal, booking, riwayat, batal).
- Berikutnya: pembayaran, DP, pelunasan, dan pembatalan otomatis; lalu pembatalan, refund, dan laporan.

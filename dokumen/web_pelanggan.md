# Website Pelanggan Arena 7

Dokumen teknis fitur tambahan: pelanggan memesan lapangan lewat browser HP. Fitur ini tidak menggantikan fitur wajib
F1-F6 pada aplikasi Swing; ia memakai service, DAO, dan basis data yang sama.

## 1. Teknologi
- `com.sun.net.httpserver.HttpServer` bawaan JDK (paket `arena7.web`). Tidak ada library tambahan.
- Halaman HTML dibuat di sisi server (server-side rendering), CSS ditanam di halaman, tanpa JavaScript.
- Dijalankan dari aplikasi Swing oleh Admin (menu **Server Web Pelanggan**). Mendengarkan semua antarmuka jaringan
  pada port yang dipilih (bawaan 8080).

## 2. Aktor dan kebutuhan
| Aktor | Kebutuhan |
|---|---|
| Pelanggan (penyewa) | Mendaftar akun, masuk, melihat jadwal dan tarif, memesan lapangan, melihat riwayat, membatalkan booking yang masih menunggu DP |
| Petugas | Menerima DP dan pelunasan; booking dari website tampil di pencarian dengan sumber *Website* |
| Admin | Menyalakan dan mematikan server web |

## 3. Rute
| Rute | Metode | Login | Fungsi |
|---|---|---|---|
| `/` | GET | tidak | Dialihkan ke `/jadwal` |
| `/jadwal?tanggal=` | GET | tidak | Jam kosong, terisi, dan lewat tiap lapangan beserta tarif |
| `/daftar` | GET, POST | tidak | Pendaftaran akun (nomor HP = username), langsung login |
| `/masuk` | GET, POST | tidak | Login, dibatasi 5 kegagalan per 10 menit per nomor |
| `/keluar` | POST | ya + CSRF | Logout |
| `/booking` | GET, POST | ya + CSRF | Formulir, tinjau rincian (belum disimpan), konfirmasi |
| `/riwayat` | GET | ya | Booking milik pelanggan, tombol batal untuk MENUNGGU_DP |
| `/batal` | POST | ya + CSRF | Membatalkan booking MENUNGGU_DP milik sendiri |

## 4. Perubahan basis data
- `pelanggan`: kolom `password_hash` dan `salt` (boleh NULL; pelanggan tanpa akun web tetap ada).
- `booking`: kolom `sumber` (`PETUGAS` atau `WEB`), `id_pengguna` boleh NULL hanya bila sumber = WEB
  (constraint `ck_booking_pencatat`).
- Pembatalan oleh pelanggan memakai tabel `pembatalan` yang sudah ada: `otomatis = 0`, refund 0, `id_pengguna` NULL.

## 5. Aturan bisnis tambahan
| Kode | Aturan |
|---|---|
| AB-10 | Jam mulai pada hari ini harus belum lewat (berlaku untuk petugas dan pelanggan) |
| AB-11 | Booking dari website tetap MENUNGGU_DP dengan batas DP 2 jam; DP dibayar ke petugas |
| AB-12 | Pelanggan hanya dapat membatalkan booking miliknya yang berstatus MENUNGGU_DP, tanpa refund |
| AB-13 | Kata sandi pelanggan 8-64 karakter, memuat huruf dan angka |
| AB-14 | Nomor HP yang sudah terdaftar tidak dapat didaftarkan ulang; pelanggan lama meminta petugas mengaktifkan akun |

## 6. Keamanan
| Ancaman | Penanganan |
|---|---|
| SQL injection | Semua query memakai `PreparedStatement` |
| XSS | Semua teks dari pengguna melewati `Halaman.esc()` sebelum masuk HTML; header CSP `default-src 'none'` |
| CSRF | Token acak per sesi pada setiap POST yang butuh login, dibandingkan dengan `MessageDigest.isEqual` |
| Pencurian sandi di basis data | SHA-256 dengan salt acak per pelanggan |
| Session fixation | Sesi baru dibuat setiap login; token dari klien tidak dipakai |
| Pembajakan cookie lewat skrip | Cookie `HttpOnly; SameSite=Lax`, token 256 bit, masa berlaku 2 jam (bergeser) |
| Tebak sandi | Pembatas percobaan: 5 kegagalan per 10 menit per nomor |
| Booking orang lain | Kepemilikan diperiksa di service; pesan sama untuk kode yang salah dan milik orang lain |
| Permintaan raksasa | Isi permintaan dibatasi 8 KB |
| Booking ganda | Pemeriksaan bentrok di dalam transaksi dengan `FOR UPDATE`, diuji 2 pemesan bersamaan |

## 7. Keterbatasan (perlu dijelaskan saat presentasi)
- **HTTP tanpa HTTPS.** Lalu lintas tidak terenkripsi, jadi cocok untuk jaringan lokal GOR, bukan internet publik.
  Sandi pelanggan terbaca oleh perangkat lain di jaringan yang sama bila jaringannya tidak tepercaya.
- Tidak ada verifikasi nomor HP (tanpa SMS/OTP), sehingga nomor orang lain dapat didaftarkan.
- Pembayaran tidak online; DP dan pelunasan dicatat petugas.
- Sesi disimpan di memori: server dimatikan berarti semua pelanggan harus masuk lagi.
- Pembatas percobaan per nomor dapat dipakai untuk mengunci akun orang lain sementara (10 menit).
- Booking yang DP-nya lewat batas dibatalkan otomatis oleh aplikasi Swing saat menu pembayaran atau
  pembatalan dibuka; sebelum itu riwayat hanya menampilkan peringatan.
- Server web ikut berhenti saat aplikasi Swing ditutup.

## 8. Pengujian
`CekWebDasar` (36), `CekAkunPelanggan` (28), `CekBookingPelanggan` (42), dan `CekWeb` (108 pengecekan lewat HTTP
sungguhan). Hasil dicatat di Bab V laporan.

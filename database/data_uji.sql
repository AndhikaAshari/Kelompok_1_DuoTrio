-- =====================================================================
-- data_uji.sql : data sintetis untuk pengujian (bukan data asli)
-- Impor SETELAH schema.sql
-- Akun uji   : admin / admin123   (ADMIN)
--              petugas1 / petugas123 , petugas2 / petugas123   (PETUGAS)
--              Akun pelanggan (website): nomor telepon 081200000001 / 081200000002 / 081200000003,
--              kata sandi pelanggan123 (Budi, Citra, Dewi)
-- Catatan    : booking 'BK-20261222-001' berstatus MENUNGGU_DP dengan batas_dp
--              2026-12-31 23:59 agar tidak langsung dibatalkan otomatis saat pengujian
--              Desember 2026. Setelah lewat batas itu aplikasi akan membatalkannya.
-- =====================================================================
USE db_arena7;

INSERT INTO pengguna (username, password_hash, salt, nama_lengkap, peran, aktif) VALUES
('admin','7164dc254b6c61b3013407de19897d040067e9b5d635eadef83bde51cd109fc5','a1f3c5e7092b4d6f8a0c2e4b6d8f1a3c','Administrator Arena 7','ADMIN',1),
('petugas1','4573cd9219ca4f969cee84a4b602a6846e288fb08fb1f709054b96cafcdce421','7be41d90c2a85f36e1b4d7a9c0f2e583','Petugas Satu','PETUGAS',1),
('petugas2','0a9e51e899f773900d40818576412045a42525561616159df9f8258358da95bc','c93d05b7e1a24f68d0b3c5e7a9f1d246','Petugas Dua','PETUGAS',1);

INSERT INTO pelanggan (nama, no_telepon, email, password_hash, salt) VALUES
('Budi Santoso', '081200000001', 'budi.santoso@contoh.test', '98ab34257b497c220c7de7e94bd86da17d553b7a4301a76c92c6de2a158e838c', 'b3c1a0e9d27f4586a1c3e5f70928d4b6'),
('Citra Lestari', '081200000002', 'citra.lestari@contoh.test', '8d3d2faf3be743ac5abb91c67dcc3246db8612be0209fbe96287db13ea50528d', '0d5e7a9c1b3f4680b2d4f6a8c0e29134'),
('Dewi Anggraini', '081200000003', NULL, '9a7b147ccece84c15865add845bb76285bff6e3c6338b792e09b626f964b45f7', 'e8f6d4b2a0c1397586a4c2e0f8d6b351'),
('Eko Prasetyo',   '081200000004', 'eko.prasetyo@contoh.test', NULL, NULL),
('Fajar Nugroho',  '081200000005', NULL, NULL, NULL);

INSERT INTO lapangan (nama_lapangan, jenis_lantai, aktif) VALUES
('Lapangan 1', 'Vinyl',     1),
('Lapangan 2', 'Vinyl',     1),
('Lapangan 3', 'Interlock', 1);

-- Siang 08:00-17:00, malam 17:00-23:00
INSERT INTO tarif (id_lapangan, jenis, jam_mulai, jam_selesai, harga_per_jam) VALUES
(1, 'SIANG', '08:00:00', '17:00:00', 100000),
(1, 'MALAM', '17:00:00', '23:00:00', 150000),
(2, 'SIANG', '08:00:00', '17:00:00', 100000),
(2, 'MALAM', '17:00:00', '23:00:00', 150000),
(3, 'SIANG', '08:00:00', '17:00:00',  80000),
(3, 'MALAM', '17:00:00', '23:00:00', 120000);

-- Booking (id_pengguna 2 = petugas1, 3 = petugas2)
INSERT INTO booking (kode_booking, id_pelanggan, id_lapangan, tanggal_main, jam_mulai, jam_selesai,
                     total_biaya, status, batas_dp, dibuat_pada, id_pengguna, sumber) VALUES
('BK-20261203-001', 1, 1, '2026-12-03', '19:00:00', '21:00:00', 300000, 'LUNAS',        '2026-12-01 12:00:00', '2026-12-01 10:00:00', 2, 'PETUGAS'),
('BK-20261205-001', 2, 2, '2026-12-05', '15:00:00', '17:00:00', 200000, 'LUNAS',        '2026-12-03 14:00:00', '2026-12-03 12:00:00', 2, 'PETUGAS'),
('BK-20261207-001', 3, 1, '2026-12-07', '16:00:00', '18:00:00', 250000, 'LUNAS',        '2026-12-05 11:00:00', '2026-12-05 09:00:00', 3, 'PETUGAS'),
('BK-20261209-001', 4, 3, '2026-12-09', '20:00:00', '21:00:00', 120000, 'DIBATALKAN',   '2026-12-07 16:00:00', '2026-12-07 14:00:00', 3, 'PETUGAS'),
('BK-20261210-001', 5, 2, '2026-12-10', '09:00:00', '10:00:00', 100000, 'DIBATALKAN',   '2026-12-09 11:00:00', '2026-12-09 09:00:00', 2, 'PETUGAS'),
('BK-20261220-001', 1, 1, '2026-12-20', '19:00:00', '21:00:00', 300000, 'TERKONFIRMASI','2026-12-10 12:00:00', '2026-12-10 10:00:00', 2, 'PETUGAS'),
('BK-20261221-001', 2, 3, '2026-12-21', '10:00:00', '12:00:00', 160000, 'TERKONFIRMASI','2026-12-10 15:00:00', '2026-12-10 13:00:00', NULL, 'WEB'),
('BK-20261222-001', 3, 2, '2026-12-22', '18:00:00', '20:00:00', 300000, 'MENUNGGU_DP',  '2026-12-31 23:59:00', '2026-12-11 08:00:00', NULL, 'WEB');

-- Detail per jam (tarif yang berlaku saat booking)
INSERT INTO detail_booking (id_booking, jam_mulai, jam_selesai, jenis_tarif, harga) VALUES
(1, '19:00:00', '20:00:00', 'MALAM', 150000), (1, '20:00:00', '21:00:00', 'MALAM', 150000),
(2, '15:00:00', '16:00:00', 'SIANG', 100000), (2, '16:00:00', '17:00:00', 'SIANG', 100000),
(3, '16:00:00', '17:00:00', 'SIANG', 100000), (3, '17:00:00', '18:00:00', 'MALAM', 150000),
(4, '20:00:00', '21:00:00', 'MALAM', 120000),
(5, '09:00:00', '10:00:00', 'SIANG', 100000),
(6, '19:00:00', '20:00:00', 'MALAM', 150000), (6, '20:00:00', '21:00:00', 'MALAM', 150000),
(7, '10:00:00', '11:00:00', 'SIANG',  80000), (7, '11:00:00', '12:00:00', 'SIANG',  80000),
(8, '18:00:00', '19:00:00', 'MALAM', 150000), (8, '19:00:00', '20:00:00', 'MALAM', 150000);

-- Pembayaran (DP = 30% dari total)
INSERT INTO pembayaran (id_booking, jenis, nominal, waktu_bayar, id_pengguna, keterangan) VALUES
(1, 'DP',        90000,  '2026-12-01 10:30:00', 2, 'DP 30%'),
(1, 'PELUNASAN', 210000, '2026-12-03 18:45:00', 2, 'Pelunasan saat main'),
(2, 'DP',        60000,  '2026-12-03 12:20:00', 2, 'DP 30%'),
(2, 'PELUNASAN', 140000, '2026-12-05 14:50:00', 2, 'Pelunasan saat main'),
(3, 'DP',        75000,  '2026-12-05 09:30:00', 3, 'DP 30%'),
(3, 'PELUNASAN', 175000, '2026-12-07 15:50:00', 3, 'Pelunasan saat main'),
(4, 'DP',        36000,  '2026-12-07 14:30:00', 3, 'DP 30%'),
(4, 'REFUND',    18000,  '2026-12-09 08:10:00', 3, 'Refund 50% dari DP'),
(6, 'DP',        90000,  '2026-12-10 10:30:00', 2, 'DP 30%'),
(7, 'DP',        48000,  '2026-12-10 13:30:00', 3, 'DP 30%');

-- Pembatalan: #4 manual (12 jam sebelum main -> refund 50%), #5 otomatis (DP tidak dibayar)
INSERT INTO pembatalan (id_booking, waktu_batal, alasan, persen_refund, nominal_refund, otomatis, id_pengguna, id_pembayaran_refund) VALUES
(4, '2026-12-09 08:10:00', 'Pelanggan berhalangan hadir', 50, 18000, 0, 3, 8),
(5, '2026-12-09 11:00:00', 'Otomatis: DP tidak dibayar sampai batas waktu', 0, 0, 1, NULL, NULL);

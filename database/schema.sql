-- =====================================================================
-- Arena 7 - Sistem Penyewaan Lapangan Futsal
-- schema.sql : struktur tabel (MySQL 8 / Laragon)
-- Cara impor : mysql -u root < database/schema.sql   (atau lewat HeidiSQL)
-- Urutan impor: schema.sql dahulu, lalu data_uji.sql
-- =====================================================================
CREATE DATABASE IF NOT EXISTS db_arena7
    CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE db_arena7;

-- Hapus dari tabel anak ke tabel induk agar skema bisa diimpor ulang
DROP TABLE IF EXISTS pembatalan;
DROP TABLE IF EXISTS pembayaran;
DROP TABLE IF EXISTS detail_booking;
DROP TABLE IF EXISTS booking;
DROP TABLE IF EXISTS tarif;
DROP TABLE IF EXISTS lapangan;
DROP TABLE IF EXISTS pelanggan;
DROP TABLE IF EXISTS pengguna;

-- 1. Pengguna aplikasi (F1). Kata sandi disimpan sebagai SHA-256(salt + sandi).
CREATE TABLE pengguna (
    id_pengguna    INT AUTO_INCREMENT PRIMARY KEY,
    username       VARCHAR(30)  NOT NULL UNIQUE,
    password_hash  CHAR(64)     NOT NULL,
    salt           CHAR(32)     NOT NULL,
    nama_lengkap   VARCHAR(100) NOT NULL,
    peran          ENUM('ADMIN','PETUGAS') NOT NULL,
    aktif          TINYINT(1)   NOT NULL DEFAULT 1
) ENGINE=InnoDB;

-- 2. Pelanggan penyewa lapangan. Pelanggan yang mendaftar lewat website memiliki akun:
--    nomor telepon menjadi username; password_hash dan salt terisi (SHA-256(salt + sandi)).
--    Pelanggan yang dicatat petugas tanpa akun web memiliki password_hash NULL.
CREATE TABLE pelanggan (
    id_pelanggan   INT AUTO_INCREMENT PRIMARY KEY,
    nama           VARCHAR(100) NOT NULL,
    no_telepon     VARCHAR(15)  NOT NULL UNIQUE,
    email          VARCHAR(100) NULL,
    password_hash  CHAR(64)     NULL,
    salt           CHAR(32)     NULL,
    CONSTRAINT ck_pelanggan_akun CHECK ((password_hash IS NULL) = (salt IS NULL))
) ENGINE=InnoDB;

-- 3. Lapangan (GOR memiliki 3 lapangan)
CREATE TABLE lapangan (
    id_lapangan    INT AUTO_INCREMENT PRIMARY KEY,
    nama_lapangan  VARCHAR(50)  NOT NULL UNIQUE,
    jenis_lantai   VARCHAR(30)  NOT NULL,
    aktif          TINYINT(1)   NOT NULL DEFAULT 1
) ENGINE=InnoDB;

-- 4. Tarif per lapangan dan jenis jam (siang / malam)
CREATE TABLE tarif (
    id_tarif       INT AUTO_INCREMENT PRIMARY KEY,
    id_lapangan    INT          NOT NULL,
    jenis          ENUM('SIANG','MALAM') NOT NULL,
    jam_mulai      TIME         NOT NULL,
    jam_selesai    TIME         NOT NULL,
    harga_per_jam  DECIMAL(10,2) NOT NULL,
    CONSTRAINT uq_tarif UNIQUE (id_lapangan, jenis),
    CONSTRAINT ck_tarif_harga CHECK (harga_per_jam > 0),
    CONSTRAINT ck_tarif_jam CHECK (jam_selesai > jam_mulai),
    CONSTRAINT fk_tarif_lapangan FOREIGN KEY (id_lapangan) REFERENCES lapangan(id_lapangan)
) ENGINE=InnoDB;

-- 5. Booking (header transaksi)
--    status: MENUNGGU_DP -> TERKONFIRMASI -> LUNAS, atau DIBATALKAN
--    sumber: PETUGAS (dicatat petugas di aplikasi Swing) atau WEB (dipesan pelanggan lewat website).
--    id_pengguna = petugas pencatat; boleh NULL hanya untuk booking WEB.
CREATE TABLE booking (
    id_booking     INT AUTO_INCREMENT PRIMARY KEY,
    kode_booking   VARCHAR(20)  NOT NULL UNIQUE,
    id_pelanggan   INT          NOT NULL,
    id_lapangan    INT          NOT NULL,
    tanggal_main   DATE         NOT NULL,
    jam_mulai      TIME         NOT NULL,
    jam_selesai    TIME         NOT NULL,
    total_biaya    DECIMAL(12,2) NOT NULL,
    status         ENUM('MENUNGGU_DP','TERKONFIRMASI','LUNAS','DIBATALKAN') NOT NULL DEFAULT 'MENUNGGU_DP',
    batas_dp       DATETIME     NOT NULL,
    dibuat_pada    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    id_pengguna    INT          NULL,
    sumber         ENUM('PETUGAS','WEB') NOT NULL DEFAULT 'PETUGAS',
    CONSTRAINT ck_booking_pencatat CHECK (sumber = 'WEB' OR id_pengguna IS NOT NULL),
    CONSTRAINT ck_booking_jam CHECK (jam_selesai > jam_mulai),
    CONSTRAINT ck_booking_total CHECK (total_biaya >= 0),
    CONSTRAINT fk_booking_pelanggan FOREIGN KEY (id_pelanggan) REFERENCES pelanggan(id_pelanggan),
    CONSTRAINT fk_booking_lapangan  FOREIGN KEY (id_lapangan)  REFERENCES lapangan(id_lapangan),
    CONSTRAINT fk_booking_pengguna  FOREIGN KEY (id_pengguna)  REFERENCES pengguna(id_pengguna),
    INDEX idx_booking_slot (id_lapangan, tanggal_main, status)
) ENGINE=InnoDB;

-- 6. Detail booking: satu baris per jam, menyimpan tarif yang berlaku saat itu
CREATE TABLE detail_booking (
    id_detail      INT AUTO_INCREMENT PRIMARY KEY,
    id_booking     INT          NOT NULL,
    jam_mulai      TIME         NOT NULL,
    jam_selesai    TIME         NOT NULL,
    jenis_tarif    ENUM('SIANG','MALAM') NOT NULL,
    harga          DECIMAL(10,2) NOT NULL,
    CONSTRAINT fk_detail_booking FOREIGN KEY (id_booking) REFERENCES booking(id_booking)
        ON DELETE CASCADE
) ENGINE=InnoDB;

-- 7. Pembayaran: DP, pelunasan, dan refund (arus uang masuk/keluar)
CREATE TABLE pembayaran (
    id_pembayaran  INT AUTO_INCREMENT PRIMARY KEY,
    id_booking     INT          NOT NULL,
    jenis          ENUM('DP','PELUNASAN','REFUND') NOT NULL,
    nominal        DECIMAL(12,2) NOT NULL,
    waktu_bayar    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    id_pengguna    INT          NOT NULL,
    keterangan     VARCHAR(200) NULL,
    CONSTRAINT ck_pembayaran_nominal CHECK (nominal > 0),
    CONSTRAINT fk_pembayaran_booking  FOREIGN KEY (id_booking)  REFERENCES booking(id_booking),
    CONSTRAINT fk_pembayaran_pengguna FOREIGN KEY (id_pengguna) REFERENCES pengguna(id_pengguna)
) ENGINE=InnoDB;

-- 8. Pembatalan (manual oleh petugas atau otomatis karena DP tidak dibayar)
CREATE TABLE pembatalan (
    id_pembatalan  INT AUTO_INCREMENT PRIMARY KEY,
    id_booking     INT          NOT NULL UNIQUE,
    waktu_batal    DATETIME     NOT NULL,
    alasan         VARCHAR(200) NOT NULL,
    persen_refund  DECIMAL(5,2) NOT NULL DEFAULT 0,
    nominal_refund DECIMAL(12,2) NOT NULL DEFAULT 0,
    otomatis       TINYINT(1)   NOT NULL DEFAULT 0,
    id_pengguna    INT          NULL,   -- NULL jika dibatalkan otomatis oleh sistem
    id_pembayaran_refund INT    NULL,   -- baris REFUND di tabel pembayaran (jika ada)
    CONSTRAINT ck_batal_persen CHECK (persen_refund BETWEEN 0 AND 100),
    CONSTRAINT fk_batal_booking   FOREIGN KEY (id_booking)   REFERENCES booking(id_booking),
    CONSTRAINT fk_batal_pengguna  FOREIGN KEY (id_pengguna)  REFERENCES pengguna(id_pengguna),
    CONSTRAINT fk_batal_pembayaran FOREIGN KEY (id_pembayaran_refund) REFERENCES pembayaran(id_pembayaran)
) ENGINE=InnoDB;

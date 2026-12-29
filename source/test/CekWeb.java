import arena7.util.KoneksiDB;
import arena7.web.PembatasPercobaan;
import arena7.web.WebServer;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.time.Duration;
import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Uji website dari ujung ke ujung: menjalankan WebServer pada port acak lalu mengirim permintaan HTTP sungguhan
 * (butuh JDK 11 ke atas). Memakai basis data sungguhan dan MENAMBAH data: impor ulang schema.sql dan data_uji.sql
 * setelahnya. Jalankan dari folder source/ : java -cp "out;lib/*" CekWeb   (Linux/macOS: ganti ; dengan :)
 */
public class CekWeb {
    static int lulus = 0, gagal = 0;
    static String basis;
    static final HttpClient HTTP = HttpClient.newBuilder().followRedirects(HttpClient.Redirect.NEVER)
            .connectTimeout(Duration.ofSeconds(5)).build();

    static void cek(String nama, boolean ok) {
        System.out.println((ok ? "[LULUS] " : "[GAGAL] ") + nama);
        if (ok) lulus++; else gagal++;
    }

    /** Hasil sebuah permintaan. */
    static class Resp {
        final HttpResponse<String> r;
        Resp(HttpResponse<String> r) { this.r = r; }
        int status() { return r.statusCode(); }
        String body() { return r.body(); }
        String header(String n) { return r.headers().firstValue(n).orElse(""); }
        List<String> cookies() { return r.headers().allValues("set-cookie"); }
        boolean memuat(String s) { return r.body().contains(s); }
    }

    /** Satu "peramban": menyimpan cookie SID seperti HP sungguhan. */
    static class Klien {
        String sid = "";
        Resp get(String jalur) throws Exception { return kirim(HttpRequest.newBuilder(URI.create(basis + jalur)).GET()); }
        Resp post(String jalur, String... pasang) throws Exception { return postMentah(jalur, formulir(pasang)); }
        Resp postMentah(String jalur, String isi) throws Exception {
            return kirim(HttpRequest.newBuilder(URI.create(basis + jalur))
                    .header("Content-Type", "application/x-www-form-urlencoded")
                    .POST(HttpRequest.BodyPublishers.ofString(isi)));
        }
        Resp metode(String m, String jalur) throws Exception {
            return kirim(HttpRequest.newBuilder(URI.create(basis + jalur)).method(m, HttpRequest.BodyPublishers.noBody()));
        }
        private Resp kirim(HttpRequest.Builder b) throws Exception {
            if (!sid.isEmpty()) b.header("Cookie", "SID=" + sid);
            Resp resp = new Resp(HTTP.send(b.build(), HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8)));
            for (String c : resp.cookies()) {
                if (c.startsWith("SID=")) {
                    sid = c.contains("Max-Age=0") ? "" : c.substring(4, c.indexOf(';'));
                }
            }
            return resp;
        }
        /** Mengambil token CSRF dari halaman apa pun yang tampil untuk pengguna yang sudah login. */
        String csrf() throws Exception {
            Matcher m = Pattern.compile("name=\"csrf\" value=\"([0-9a-f]+)\"").matcher(get("/tidakada").body());
            return m.find() ? m.group(1) : "";
        }
    }

    static String formulir(String... pasang) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i + 1 < pasang.length; i += 2) {
            if (sb.length() > 0) sb.append('&');
            sb.append(URLEncoder.encode(pasang[i], StandardCharsets.UTF_8)).append('=')
              .append(URLEncoder.encode(pasang[i + 1], StandardCharsets.UTF_8));
        }
        return sb.toString();
    }

    static String sql(String q, Object... p) throws Exception {
        try (Connection c = KoneksiDB.buka(); PreparedStatement ps = c.prepareStatement(q)) {
            for (int i = 0; i < p.length; i++) ps.setObject(i + 1, p[i]);
            ResultSet rs = ps.executeQuery();
            return rs.next() ? String.valueOf(rs.getObject(1)) : null;
        }
    }

    static Klien masukSebagai(String hp, String sandi) throws Exception {
        Klien k = new Klien();
        Resp r = k.post("/masuk", "hp", hp, "sandi", sandi);
        if (r.status() != 303) throw new IllegalStateException("login " + hp + " gagal, status " + r.status());
        return k;
    }

    public static void main(String[] args) throws Exception {
        WebServer ws = new WebServer();
        basis = "http://127.0.0.1:" + ws.mulai(0);
        try {
            uji();
        } finally {
            ws.berhenti();
        }
        System.out.println("\nHasil: " + lulus + " lulus, " + gagal + " gagal");
        if (gagal > 0) System.exit(1);
    }

    static void uji() throws Exception {
        Klien tamu = new Klien();

        // ================= dasar
        Resp r = tamu.get("/");
        cek("GET / dialihkan 303 ke /jadwal", r.status() == 303 && r.header("Location").equals("/jadwal"));
        r = tamu.get("/masuk");
        cek("GET /masuk 200 berisi formulir login", r.status() == 200 && r.memuat("<form method=\"post\" action=\"/masuk\""));
        cek("Halaman ramah HP: viewport, bahasa id, CSS responsif", r.memuat("width=device-width, initial-scale=1") && r.memuat("lang=\"id\"") && r.memuat("@media (min-width:600px)"));
        cek("Header keamanan: CSP, nosniff, no-store, X-Frame-Options",
            r.header("Content-Security-Policy").contains("default-src 'none'") && r.header("X-Content-Type-Options").equals("nosniff")
            && r.header("Cache-Control").equals("no-store") && r.header("X-Frame-Options").equals("DENY"));
        cek("Content-Type text/html UTF-8", r.header("Content-Type").equals("text/html; charset=utf-8"));
        cek("Halaman tidak ada: 404", tamu.get("/tidakada").status() == 404);
        cek("Subjalur /masuk/x: 404 (jalur harus tepat)", tamu.get("/masuk/x").status() == 404);
        cek("Metode PUT dan DELETE: 405", tamu.metode("PUT", "/masuk").status() == 405 && tamu.metode("DELETE", "/masuk").status() == 405);
        cek("GET /keluar: 405 (hanya POST)", tamu.get("/keluar").status() == 405);
        r = tamu.postMentah("/masuk", "hp=" + "a".repeat(20000));
        cek("Isi permintaan > 8 KB ditolak 413", r.status() == 413);
        cek("Persen rusak ditolak 400", tamu.postMentah("/masuk", "hp=%zz").status() == 400);

        // ================= login
        r = tamu.post("/masuk", "hp", "", "sandi", "");
        cek("Login kosong: 400 dengan pesan", r.status() == 400 && r.memuat("wajib diisi"));
        r = tamu.post("/masuk", "hp", "081200000001", "sandi", "salahsandi1");
        cek("Sandi salah: 401, pesan umum, tanpa cookie", r.status() == 401 && r.memuat("Nomor HP atau kata sandi salah.") && r.cookies().isEmpty());
        r = tamu.post("/masuk", "hp", "089999999999", "sandi", "pelanggan123");
        cek("Nomor tidak terdaftar: pesan sama dengan sandi salah", r.status() == 401 && r.memuat("Nomor HP atau kata sandi salah."));
        r = tamu.post("/masuk", "hp", "081200000001' OR '1'='1", "sandi", "x");
        cek("SQL injection pada login: bukan 500 dan tidak lolos", (r.status() == 401 || r.status() == 400) && r.cookies().isEmpty());
        r = tamu.post("/masuk", "hp", "081200000003", "sandi", "<script>");
        cek("Nomor tanpa sandi cocok: pesan tidak memantulkan sandi", r.status() == 401 && !r.memuat("<script>"));

        Klien budi = new Klien();
        r = budi.post("/masuk", "hp", "081200000001", "sandi", "pelanggan123");
        cek("Login benar: 303 ke /jadwal", r.status() == 303 && r.header("Location").equals("/jadwal"));
        String cookie = r.cookies().isEmpty() ? "" : r.cookies().get(0);
        cek("Cookie sesi: HttpOnly, SameSite=Lax, Path=/, Max-Age 7200", cookie.startsWith("SID=") && cookie.contains("HttpOnly") && cookie.contains("SameSite=Lax") && cookie.contains("Path=/") && cookie.contains("Max-Age=7200"));
        cek("Token sesi 64 karakter heksadesimal", budi.sid.matches("[0-9a-f]{64}"));
        cek("Sudah login: /masuk dan /daftar dialihkan", budi.get("/masuk").status() == 303 && budi.get("/daftar").status() == 303);
        r = budi.get("/tidakada");
        cek("Halaman untuk pengguna login: nama, menu, tombol Keluar", r.memuat("Budi Santoso") && r.memuat("href=\"/booking\"") && r.memuat("action=\"/keluar\""));
        cek("Pesan selamat datang tampil sekali (flash)", r.memuat("Selamat datang kembali") && !budi.get("/tidakada").memuat("Selamat datang kembali"));

        // ================= session fixation
        Klien fix = new Klien(); fix.sid = "tokenyangdisodorkan";
        fix.post("/masuk", "hp", "081200000002", "sandi", "pelanggan123");
        cek("Token yang disodorkan sebelum login tidak dipakai (sesi baru)", !fix.sid.equals("tokenyangdisodorkan") && fix.sid.matches("[0-9a-f]{64}"));

        // ================= logout dan CSRF
        String csrfBudi = budi.csrf();
        cek("Token CSRF tersedia (32 hex)", csrfBudi.matches("[0-9a-f]{32}"));
        cek("POST /keluar tanpa CSRF: 403", budi.post("/keluar").status() == 403);
        cek("POST /keluar CSRF salah: 403", budi.post("/keluar", "csrf", "0".repeat(32)).status() == 403);
        cek("Sesi tetap hidup setelah percobaan ditolak", budi.get("/tidakada").memuat("Budi Santoso"));
        cek("GET /keluar saat login: 405", budi.get("/keluar").status() == 405);
        String sidLama = budi.sid;
        r = budi.post("/keluar", "csrf", budi.csrf());
        cek("Logout: 303 ke /masuk dan cookie dihapus", r.status() == 303 && r.header("Location").equals("/masuk") && r.cookies().get(0).contains("Max-Age=0"));
        Klien bekas = new Klien(); bekas.sid = sidLama;
        cek("Token lama tidak berlaku lagi setelah logout", !bekas.get("/tidakada").memuat("Budi Santoso") && bekas.get("/tidakada").memuat("href=\"/masuk\""));

        // ================= pendaftaran
        r = tamu.get("/daftar");
        cek("GET /daftar 200 berisi isian nama, hp, email, sandi, konfirmasi", r.status() == 200 && r.memuat("name=\"nama\"") && r.memuat("name=\"hp\"") && r.memuat("name=\"email\"") && r.memuat("name=\"sandi\"") && r.memuat("name=\"konfirmasi\""));
        cek("Isian sandi memakai type=password dan autocomplete new-password", r.memuat("type=\"password\"") && r.memuat("autocomplete=\"new-password\""));
        r = tamu.post("/daftar", "nama", "Ina Uji", "hp", "081355550001", "email", "", "sandi", "Rahasia12345", "konfirmasi", "Beda12345");
        cek("Konfirmasi tidak sama: 400; isian nama dan HP dipertahankan, sandi tidak dikembalikan", r.status() == 400 && r.memuat("Konfirmasi kata sandi tidak sama") && r.memuat("value=\"Ina Uji\"") && r.memuat("value=\"081355550001\"") && !r.memuat("Rahasia12345"));
        r = tamu.post("/daftar", "nama", "\"><script>alert(1)</script>", "hp", "123", "email", "", "sandi", "x", "konfirmasi", "x");
        cek("XSS pada isian dikembalikan dalam bentuk aman", r.status() == 400 && r.memuat("&quot;&gt;&lt;script&gt;alert(1)&lt;/script&gt;") && !r.memuat("<script>alert(1)"));
        r = tamu.post("/daftar", "nama", "Palsu", "hp", "081200000001", "email", "", "sandi", "Rahasia12345", "konfirmasi", "Rahasia12345");
        cek("HP sudah terdaftar: 400", r.status() == 400 && r.memuat("sudah terdaftar"));
        String hpBaru = "0813" + String.format("%08d", System.nanoTime() % 100000000L);
        Klien ina = new Klien();
        r = ina.post("/daftar", "nama", "Ina Uji", "hp", hpBaru, "email", "ina@contoh.test", "sandi", "Rahasia12345", "konfirmasi", "Rahasia12345");
        cek("Daftar berhasil: 303 dan langsung login (cookie sesi)", r.status() == 303 && ina.sid.matches("[0-9a-f]{64}"));
        r = ina.get("/tidakada");
        cek("Pesan akun berhasil dibuat tampil sekali", r.memuat("Akun berhasil dibuat") && r.memuat("Ina Uji") && !ina.get("/tidakada").memuat("Akun berhasil dibuat"));
        String hash = sql("SELECT password_hash FROM pelanggan WHERE no_telepon = ?", hpBaru);
        cek("Basis data: sandi tersimpan sebagai hash, bukan teks biasa", hash != null && hash.length() == 64 && !hash.contains("Rahasia"));
        Klien ina2 = masukSebagai(hpBaru, "Rahasia12345");
        cek("Akun baru dapat login dari peramban lain", ina2.get("/tidakada").memuat("Ina Uji"));
        cek("Sesi dua peramban terpisah (Ina dan Budi)", !ina2.get("/tidakada").memuat("Budi Santoso"));

        // ================= pembatasan percobaan login
        Klien penebak = new Klien();
        boolean semua401 = true;
        for (int i = 0; i < PembatasPercobaan.MAKS_GAGAL; i++) {
            semua401 &= penebak.post("/masuk", "hp", "081200000002", "sandi", "tebakan" + i + "x1").status() == 401;
        }
        cek(PembatasPercobaan.MAKS_GAGAL + " tebakan salah berturut-turut: semuanya 401", semua401);
        r = penebak.post("/masuk", "hp", "081200000002", "sandi", "pelanggan123");
        cek("Percobaan berikutnya dikunci (429) walau sandi benar, tanpa cookie", r.status() == 429 && r.memuat("Terlalu banyak percobaan") && r.cookies().isEmpty());
        cek("Nomor lain tidak ikut terkunci", masukSebagai("081200000003", "pelanggan123").get("/tidakada").memuat("Dewi Anggraini"));
        ujiPembatas();
        ujiBooking();
    }

    /** Uji unit PembatasPercobaan dengan jam palsu. */
    static void ujiPembatas() {
        AtomicLong t = new AtomicLong(0);
        long menit = 60_000L;
        PembatasPercobaan p = new PembatasPercobaan(t::get);
        cek("Pembatas: awalnya tidak terkunci", !p.terkunci("a") && p.sisaMenit("a") == 0);
        for (int i = 0; i < PembatasPercobaan.MAKS_GAGAL - 1; i++) { p.catatGagal("a"); t.addAndGet(menit); }
        cek("Pembatas: " + (PembatasPercobaan.MAKS_GAGAL - 1) + " kegagalan belum mengunci", !p.terkunci("a"));
        p.catatGagal("a");
        cek("Pembatas: kegagalan ke-" + PembatasPercobaan.MAKS_GAGAL + " mengunci", p.terkunci("a"));
        cek("Pembatas: kunci nomor lain tidak terpengaruh", !p.terkunci("b"));
        cek("Pembatas: sisa waktu kunci dihitung dari kegagalan tertua (6 menit)", p.sisaMenit("a") == 6);
        t.addAndGet(6 * menit);
        cek("Pembatas: setelah kegagalan tertua keluar dari jendela 10 menit, kunci terbuka", !p.terkunci("a"));
        p.catatGagal("a");
        cek("Pembatas: kegagalan baru kembali ke batas -> terkunci lagi", p.terkunci("a"));
        p.reset("a");
        cek("Pembatas: reset (login berhasil) membuka kunci", !p.terkunci("a"));
        t.addAndGet(60 * menit);
        for (int i = 0; i < PembatasPercobaan.MAKS_GAGAL; i++) p.catatGagal("c");
        t.addAndGet(PembatasPercobaan.JENDELA_MS);
        cek("Pembatas: semua kegagalan kedaluwarsa setelah 10 menit", !p.terkunci("c"));
    }

    static int hitungBooking(String kondisi, Object... p) throws Exception {
        return Integer.parseInt(sql("SELECT COUNT(*) FROM booking WHERE " + kondisi, p));
    }

    static String daftarBaru(String nama, String hp) throws Exception {
        Klien k = new Klien();
        Resp r = k.post("/daftar", "nama", nama, "hp", hp, "email", "", "sandi", "Rahasia12345", "konfirmasi", "Rahasia12345");
        if (r.status() != 303) throw new IllegalStateException("daftar gagal " + r.status());
        return hp;
    }

    static String kodeTerbaru(int idPelanggan) throws Exception {
        return sql("SELECT kode_booking FROM booking WHERE id_pelanggan = ? ORDER BY id_booking DESC LIMIT 1", idPelanggan);
    }

    static void ujiBooking() throws Exception {
        String tgl = LocalDate.now().plusDays(20).toString();
        String tgl2 = LocalDate.now().plusDays(22).toString();
        Klien tamu = new Klien();

        // ================= jadwal (boleh dilihat tanpa login)
        Resp r = tamu.get("/jadwal");
        cek("Jadwal tanpa login: 200, tiga lapangan, jam hijau dapat diketuk", r.status() == 200 && r.memuat("Jadwal Lapangan") && r.memuat("Lapangan 1") && r.memuat("Lapangan 2") && r.memuat("Lapangan 3") && r.memuat("class=\"kosong\""));
        cek("Jadwal memuat tarif siang dan malam per jam", r.memuat("Siang Rp 100.000/jam") && r.memuat("Malam Rp 150.000/jam") && r.memuat("Siang Rp 80.000/jam"));
        cek("Jadwal tamu: ajakan masuk atau daftar; pilihan tanggal type=date", r.memuat("href=\"/masuk\">masuk</a>") && r.memuat("type=\"date\""));
        cek("Tata letak HP: grid 4 kolom, target sentuh 44px", r.memuat("grid-template-columns:repeat(4,1fr)") && r.memuat("min-height:44px"));
        r = tamu.get("/jadwal?tanggal=abc");
        cek("Tanggal tidak valid: 400 dengan pesan, tetap menampilkan jadwal hari ini", r.status() == 400 && r.memuat("Tanggal tidak valid") && r.memuat("Lapangan 1"));
        cek("Tanggal lampau: 400", tamu.get("/jadwal?tanggal=2020-01-01").status() == 400);
        cek("Lebih dari 30 hari: 400", tamu.get("/jadwal?tanggal=" + LocalDate.now().plusDays(31)).status() == 400);
        cek("Tanggal berisi skrip tidak dipantulkan mentah", !tamu.get("/jadwal?tanggal=%22%3E%3Cscript%3Ealert(1)%3C/script%3E").memuat("<script>alert"));
        cek("POST /jadwal: 405", tamu.post("/jadwal").status() == 405);

        // ================= akses tanpa login
        cek("Tamu membuka /booking dan /riwayat: dialihkan ke /masuk", tamu.get("/booking").header("Location").equals("/masuk") && tamu.get("/riwayat").header("Location").equals("/masuk"));
        cek("Tamu POST /batal: dialihkan ke /masuk, tidak ada yang berubah", tamu.post("/batal", "kode", "BK-20261222-001").header("Location").equals("/masuk") && tamu.get("/batal").status() == 405);
        cek("Data uji BK-20261222-001 tetap MENUNGGU_DP setelah percobaan tamu", sql("SELECT status FROM booking WHERE kode_booking = 'BK-20261222-001'").equals("MENUNGGU_DP"));

        // ================= formulir booking
        Klien budi = masukSebagai("081200000001", "pelanggan123");
        r = budi.get("/booking");
        cek("Formulir booking: lapangan, tanggal, jam, durasi, token CSRF", r.status() == 200 && r.memuat("name=\"lapangan\"") && r.memuat("name=\"tanggal\"") && r.memuat("name=\"jam\"") && r.memuat("name=\"durasi\"") && r.memuat("name=\"csrf\""));
        cek("Formulir menampilkan 3 lapangan dan jam 08:00 sampai 22:00", r.memuat("Lapangan 3") && r.memuat("value=\"08:00\"") && r.memuat("value=\"22:00\"") && !r.memuat("value=\"23:00\""));
        r = budi.get("/booking?lapangan=3&tanggal=" + tgl + "&jam=14:00&durasi=2");
        cek("Tautan dari jadwal mengisi formulir (lapangan 3, tanggal, 14:00, 2 jam)", r.memuat("<option value=\"3\" selected>") && r.memuat("value=\"" + tgl + "\"") && r.memuat("<option value=\"14:00\" selected>") && r.memuat("<option value=\"2\" selected>"));
        cek("POST /booking tanpa CSRF: 403", budi.post("/booking", "aksi", "simpan", "lapangan", "3", "tanggal", tgl, "jam", "14:00", "durasi", "2").status() == 403);

        // ================= langkah tinjau (tidak menyimpan)
        int sebelum = hitungBooking("1 = 1");
        String csrf = budi.csrf();
        r = budi.post("/booking", "csrf", csrf, "aksi", "tinjau", "lapangan", "3", "tanggal", tgl, "jam", "14:00", "durasi", "2");
        cek("Tinjau: rincian total Rp 160.000, DP Rp 48.000, batas DP, per jam tarif siang", r.status() == 200 && r.memuat("Periksa Pesanan") && r.memuat("Rp 160.000") && r.memuat("Rp 48.000") && r.memuat("Bayar DP sebelum") && r.memuat("Tarif siang"));
        cek("Tinjau menyediakan tombol Konfirmasi dan Ubah pesanan", r.memuat("Konfirmasi Booking") && r.memuat("Ubah pesanan"));
        cek("Tinjau TIDAK menyimpan apa pun ke basis data", hitungBooking("1 = 1") == sebelum);

        // ================= validasi
        r = budi.post("/booking", "csrf", csrf, "aksi", "tinjau", "lapangan", "3", "tanggal", tgl, "jam", "14:00", "durasi", "9");
        cek("Durasi 9: 400, pesan jelas, pilihan lain dipertahankan", r.status() == 400 && r.memuat("Durasi harus 1 sampai 4 jam") && r.memuat("<option value=\"3\" selected>") && r.memuat("<option value=\"14:00\" selected>"));
        r = budi.post("/booking", "csrf", csrf, "aksi", "tinjau", "lapangan", "3", "tanggal", "", "jam", "14:00", "durasi", "2");
        cek("Tanggal kosong: 400", r.status() == 400 && r.memuat("wajib diisi"));
        r = budi.post("/booking", "csrf", csrf, "aksi", "tinjau", "lapangan", "3", "tanggal", "2020-01-01", "jam", "14:00", "durasi", "2");
        cek("Tanggal lampau: 400", r.status() == 400 && r.memuat("sudah lewat"));
        r = budi.post("/booking", "csrf", csrf, "aksi", "tinjau", "lapangan", "3", "tanggal", LocalDate.now().plusDays(45).toString(), "jam", "14:00", "durasi", "2");
        cek("Lebih dari 30 hari: 400", r.status() == 400 && r.memuat("30 hari"));
        r = budi.post("/booking", "csrf", csrf, "aksi", "tinjau", "lapangan", "3", "tanggal", tgl, "jam", "22:00", "durasi", "2");
        cek("Melewati pukul 23:00: 400", r.status() == 400 && r.memuat("23:00"));
        r = budi.post("/booking", "csrf", csrf, "aksi", "tinjau", "lapangan", "3", "tanggal", tgl, "jam", "99:99", "durasi", "2");
        cek("Jam tidak valid: 400", r.status() == 400 && r.memuat("Jam mulai tidak valid"));
        r = budi.post("/booking", "csrf", csrf, "aksi", "tinjau", "lapangan", "abc", "tanggal", tgl, "jam", "14:00", "durasi", "2");
        cek("Lapangan bukan angka: 400, bukan 500", r.status() == 400 && r.memuat("Lapangan wajib dipilih"));
        r = budi.post("/booking", "csrf", csrf, "aksi", "tinjau", "lapangan", "999", "tanggal", tgl, "jam", "14:00", "durasi", "2");
        cek("Lapangan yang tidak ada (tanpa tarif): 400", r.status() == 400 && r.memuat("Tarif untuk lapangan ini belum diatur"));
        r = budi.post("/booking", "csrf", csrf, "aksi", "tinjau", "lapangan", "3' OR '1'='1", "tanggal", tgl, "jam", "14:00", "durasi", "2");
        cek("SQL injection pada lapangan: 400, bukan 500", r.status() == 400);
        r = budi.post("/booking", "csrf", csrf, "aksi", "tinjau", "lapangan", "3", "tanggal", "\"><script>alert(1)</script>", "jam", "14:00", "durasi", "2");
        cek("XSS pada tanggal: dikembalikan dalam bentuk aman", r.status() == 400 && r.memuat("&quot;&gt;&lt;script&gt;") && !r.memuat("<script>alert"));
        cek("Semua percobaan tidak sah di atas tidak menyimpan apa pun", hitungBooking("1 = 1") == sebelum);

        // ================= simpan
        r = budi.post("/booking", "csrf", csrf, "aksi", "simpan", "lapangan", "3", "tanggal", tgl, "jam", "14:00", "durasi", "2");
        cek("Konfirmasi: 303 ke /riwayat", r.status() == 303 && r.header("Location").equals("/riwayat"));
        String kode = kodeTerbaru(1);
        cek("Basis data: booking WEB, MENUNGGU_DP, pencatat NULL, total 160000, 2 baris detail",
            sql("SELECT CONCAT(sumber,'|',status,'|',IFNULL(id_pengguna,'NULL'),'|',total_biaya) FROM booking WHERE kode_booking = ?", kode).equals("WEB|MENUNGGU_DP|NULL|160000.00")
            && sql("SELECT COUNT(*) FROM detail_booking d JOIN booking b USING(id_booking) WHERE b.kode_booking = ?", kode).equals("2"));
        r = budi.get("/riwayat");
        cek("Riwayat: kode, status, total, ajakan bayar DP Rp 48.000, sumber Website", r.status() == 200 && r.memuat(kode) && r.memuat("MENUNGGU DP") && r.memuat("Rp 160.000") && r.memuat("Bayar DP Rp 48.000") && r.memuat("Dipesan lewat Website"));
        cek("Pesan sukses (flash) memuat kode dan DP, tampil sekali", r.memuat("berhasil dibuat") && r.memuat("Rp 48.000") && !budi.get("/riwayat").memuat("berhasil dibuat"));
        r = budi.get("/riwayat");
        cek("Riwayat hanya milik Budi (booking Eko tidak tampak)", r.memuat("BK-20261203-001") && !r.memuat("BK-20261209-001"));
        cek("Booking LUNAS/TERKONFIRMASI: arahan hubungi petugas, tanpa tombol batal untuknya", r.memuat("hubungi petugas GOR"));
        r = tamu.get("/jadwal?tanggal=" + tgl);
        cek("Jadwal menandai 14:00 dan 15:00 sebagai terisi (abu-abu)", r.memuat("<span class=\"terisi\">14:00</span>") && r.memuat("<span class=\"terisi\">15:00</span>") && r.memuat("jam=16:00"));

        // ================= bentrok antar pelanggan
        Klien dewi = masukSebagai("081200000003", "pelanggan123");
        String csrfD = dewi.csrf();
        int sebelumB = hitungBooking("1 = 1");
        r = dewi.post("/booking", "csrf", csrfD, "aksi", "simpan", "lapangan", "3", "tanggal", tgl, "jam", "15:00", "durasi", "2");
        cek("Pelanggan lain memesan slot yang tumpang tindih: 400 'Slot sudah terisi'", r.status() == 400 && r.memuat("Slot sudah terisi"));
        r = dewi.post("/booking", "csrf", csrfD, "aksi", "tinjau", "lapangan", "3", "tanggal", tgl, "jam", "14:00", "durasi", "1");
        cek("Meninjau slot terisi tetap dapat, tetapi menyimpannya ditolak", r.status() == 200 && dewi.post("/booking", "csrf", csrfD, "aksi", "simpan", "lapangan", "3", "tanggal", tgl, "jam", "14:00", "durasi", "1").status() == 400);
        cek("Percobaan bentrok tidak menambah booking", hitungBooking("1 = 1") == sebelumB);
        r = dewi.post("/booking", "csrf", csrfD, "aksi", "simpan", "lapangan", "3", "tanggal", tgl, "jam", "16:00", "durasi", "1");
        cek("Slot bersambung tepat (16:00) diterima", r.status() == 303);

        // ================= pembatalan
        String csrfDewi = dewi.csrf();
        int pembatalan0 = Integer.parseInt(sql("SELECT COUNT(*) FROM pembatalan"));
        cek("POST /batal tanpa CSRF: 403", budi.post("/batal", "kode", kode).status() == 403);
        r = dewi.post("/batal", "csrf", csrfDewi, "kode", kode);
        cek("Pelanggan lain membatalkan booking Budi: dialihkan, pesan 'tidak ditemukan'", r.status() == 303 && dewi.get("/riwayat").memuat("Booking tidak ditemukan."));
        cek("Booking Budi tetap MENUNGGU_DP setelah percobaan Dewi", sql("SELECT status FROM booking WHERE kode_booking = ?", kode).equals("MENUNGGU_DP"));
        budi.post("/batal", "csrf", budi.csrf(), "kode", "BK-20261220-001");
        cek("Booking TERKONFIRMASI tidak dapat dibatalkan sendiri (pesan hubungi petugas)", budi.get("/riwayat").memuat("hanya booking berstatus MENUNGGU_DP".substring(0, 0) + "Hanya booking berstatus MENUNGGU_DP") && sql("SELECT status FROM booking WHERE kode_booking = 'BK-20261220-001'").equals("TERKONFIRMASI"));
        budi.post("/batal", "csrf", budi.csrf(), "kode", "x".repeat(100));
        cek("Kode terlalu panjang ditolak dengan pesan", budi.get("/riwayat").memuat("Kode booking tidak valid"));
        cek("Semua percobaan ditolak tidak mencatat pembatalan", Integer.parseInt(sql("SELECT COUNT(*) FROM pembatalan")) == pembatalan0);
        r = budi.post("/batal", "csrf", budi.csrf(), "kode", kode);
        cek("Budi membatalkan bookingnya sendiri: 303 ke /riwayat", r.status() == 303 && r.header("Location").equals("/riwayat"));
        r = budi.get("/riwayat");
        cek("Riwayat menunjukkan DIBATALKAN dan pesan sukses", r.memuat("DIBATALKAN") && r.memuat("berhasil dibatalkan"));
        cek("Basis data: DIBATALKAN dan tercatat di pembatalan (bukan otomatis, refund 0)", sql("SELECT status FROM booking WHERE kode_booking = ?", kode).equals("DIBATALKAN")
            && sql("SELECT COUNT(*) FROM pembatalan p JOIN booking b USING(id_booking) WHERE b.kode_booking = ? AND p.otomatis = 0 AND p.nominal_refund = 0 AND p.id_pengguna IS NULL", kode).equals("1"));
        cek("Slot kembali hijau pada jadwal setelah dibatalkan", tamu.get("/jadwal?tanggal=" + tgl).memuat("jam=14:00") );
        budi.post("/batal", "csrf", budi.csrf(), "kode", kode);
        cek("Membatalkan dua kali: ditolak, tidak ada catatan ganda", budi.get("/riwayat").memuat("Hanya booking berstatus MENUNGGU_DP") && sql("SELECT COUNT(*) FROM pembatalan p JOIN booking b USING(id_booking) WHERE b.kode_booking = ?", kode).equals("1"));
        cek("Setelah batal, Dewi dapat memesan slot 14:00 yang sama", dewi.post("/booking", "csrf", dewi.csrf(), "aksi", "simpan", "lapangan", "3", "tanggal", tgl, "jam", "14:00", "durasi", "1").status() == 303);

        // ================= dua pemesan bersamaan lewat HTTP
        String hpA = daftarBaru("Raka Uji", "0814" + String.format("%08d", System.nanoTime() % 100000000L));
        Thread.sleep(3);
        String hpB = daftarBaru("Sari Uji", "0815" + String.format("%08d", System.nanoTime() % 100000000L));
        Klien a = masukSebagai(hpA, "Rahasia12345"), b = masukSebagai(hpB, "Rahasia12345");
        String ca = a.csrf(), cb = b.csrf();
        int tepatSatu = 0;
        for (int i = 0; i < 6; i++) {
            final String jam = String.format("%02d:00", 8 + i);
            final Resp[] hasil = new Resp[2];
            Thread ta = new Thread(() -> { try { hasil[0] = a.post("/booking", "csrf", ca, "aksi", "simpan", "lapangan", "1", "tanggal", tgl2, "jam", jam, "durasi", "1"); } catch (Exception e) { throw new RuntimeException(e); } });
            Thread tb = new Thread(() -> { try { hasil[1] = b.post("/booking", "csrf", cb, "aksi", "simpan", "lapangan", "1", "tanggal", tgl2, "jam", jam, "durasi", "1"); } catch (Exception e) { throw new RuntimeException(e); } });
            ta.start(); tb.start(); ta.join(); tb.join();
            boolean satuSukses = (hasil[0].status() == 303) != (hasil[1].status() == 303);
            boolean yangKalah400 = hasil[0].status() == 400 || hasil[1].status() == 400;
            if (satuSukses && yangKalah400) tepatSatu++;
        }
        cek("Dua pemesan bersamaan (6 putaran): selalu tepat satu berhasil dan yang lain 400 (bukan 500)", tepatSatu == 6);
        cek("Tidak ada slot ganda di basis data pada tanggal uji", sql("SELECT COUNT(*) FROM (SELECT jam_mulai FROM booking WHERE tanggal_main = ? AND id_lapangan = 1 AND status <> 'DIBATALKAN' GROUP BY jam_mulai HAVING COUNT(*) > 1) x", tgl2).equals("0"));

        // ================= konsistensi dengan sisi petugas
        cek("Semua booking WEB tidak memiliki petugas pencatat; booking petugas selalu memilikinya", hitungBooking("sumber = 'WEB' AND id_pengguna IS NOT NULL") == 0 && hitungBooking("sumber = 'PETUGAS' AND id_pengguna IS NULL") == 0);
    }
}

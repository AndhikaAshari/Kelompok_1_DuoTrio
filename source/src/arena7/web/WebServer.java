package arena7.web;

import arena7.dao.PelangganDAO;
import arena7.dao.impl.PelangganAkunDAOImpl;
import arena7.dao.impl.PelangganDAOImpl;
import arena7.service.PelangganAuthService;
import arena7.dao.BookingDAO;
import arena7.dao.impl.BookingDAOImpl;
import arena7.dao.impl.LapanganDAOImpl;
import arena7.dao.impl.TarifDAOImpl;
import arena7.service.BookingService;
import arena7.service.KetersediaanService;
import arena7.service.LapanganService;

import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadFactory;

/**
 * Server HTTP website pelanggan memakai com.sun.net.httpserver bawaan JDK (tanpa library tambahan).
 * Dijalankan dari menu Admin di aplikasi Swing. Mendengarkan semua antarmuka jaringan sehingga HP
 * pada Wi-Fi yang sama dapat membuka http://alamat-ip-komputer:port/.
 */
public class WebServer {

    private final PelangganAuthService auth;
    private final BookingService bookingService;
    private final LapanganService lapanganService;
    private final KetersediaanService ketersediaan;

    private HttpServer server;
    private ExecutorService pool;

    public WebServer() {
        PelangganDAO pelangganDAO = new PelangganDAOImpl();
        this.auth = new PelangganAuthService(pelangganDAO, new PelangganAkunDAOImpl());
        BookingDAO bookingDAO = new BookingDAOImpl();
        this.bookingService = new BookingService(bookingDAO, new TarifDAOImpl());
        this.lapanganService = new LapanganService(new LapanganDAOImpl());
        this.ketersediaan = new KetersediaanService(new LapanganDAOImpl(), bookingDAO, new TarifDAOImpl());
    }

    /**
     * Memulai server. Port 0 memilih port bebas otomatis.
     * @return port yang dipakai
     */
    public synchronized int mulai(int port) throws IOException {
        if (server != null) {
            throw new IllegalStateException("Server sudah berjalan.");
        }
        SesiManager sesi = new SesiManager();
        PembatasPercobaan pembatas = new PembatasPercobaan();
        HttpServer baru = HttpServer.create(new InetSocketAddress(port), 0);
        pasang(baru, new BerandaHandler(sesi));
        pasang(baru, new DaftarHandler(sesi, auth));
        pasang(baru, new MasukHandler(sesi, auth, pembatas));
        pasang(baru, new KeluarHandler(sesi));
        pasang(baru, new JadwalHandler(sesi, ketersediaan));
        pasang(baru, new BookingHandler(sesi, bookingService, lapanganService));
        pasang(baru, new RiwayatHandler(sesi, bookingService));
        pasang(baru, new BatalHandler(sesi, bookingService));
        pool = Executors.newFixedThreadPool(8, new ThreadFactory() {
            private int nomor = 0;
            @Override
            public Thread newThread(Runnable r) {
                Thread t = new Thread(r, "arena7-web-" + (++nomor));
                t.setDaemon(true);
                return t;
            }
        });
        baru.setExecutor(pool);
        baru.start();
        server = baru;
        return baru.getAddress().getPort();
    }

    public synchronized void berhenti() {
        if (server != null) {
            server.stop(1);
            pool.shutdown();
            server = null;
            pool = null;
        }
    }

    public synchronized boolean berjalan() {
        return server != null;
    }

    public synchronized int getPort() {
        return server == null ? -1 : server.getAddress().getPort();
    }

    private static void pasang(HttpServer s, PenangananDasar h) {
        s.createContext(h.jalur(), h);
    }
}

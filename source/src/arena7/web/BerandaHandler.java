package arena7.web;

/** Alamat "/" langsung membawa pengunjung ke jadwal lapangan. */
public class BerandaHandler extends PenangananDasar {

    public BerandaHandler(SesiManager sesiManager) {
        super(sesiManager);
    }

    @Override protected String jalur() { return "/"; }

    @Override
    protected Tanggapan tangani(Permintaan p, Sesi sesi) {
        return Tanggapan.alihkan("/jadwal");
    }
}

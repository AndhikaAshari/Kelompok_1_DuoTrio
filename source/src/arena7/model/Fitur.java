package arena7.model;

/** Fitur/menu aplikasi yang dapat dibatasi berdasarkan peran pengguna. */
public enum Fitur {
    BOOKING("Booking Lapangan"),
    PEMBAYARAN("Pembayaran (DP & Pelunasan)"),
    PEMBATALAN("Pembatalan & Refund"),
    LAPORAN("Laporan"),
    MASTER_DATA("Data Master"),
    KELOLA_PENGGUNA("Kelola Pengguna"),
    SERVER_WEB("Server Web Pelanggan");

    private final String label;

    Fitur(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}

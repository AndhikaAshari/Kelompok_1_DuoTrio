package arena7.model;

/** Dari mana booking berasal: dicatat petugas di aplikasi Swing atau dipesan pelanggan lewat website. */
public enum SumberBooking {
    PETUGAS("Petugas"),
    WEB("Website");

    private final String label;

    SumberBooking(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}

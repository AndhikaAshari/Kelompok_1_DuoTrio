package arena7.model;

/**
 * Status booking beserta transisi yang sah:
 * MENUNGGU_DP -> TERKONFIRMASI -> LUNAS, dan ketiganya dapat -> DIBATALKAN.
 * Aturan transisi ditaruh di sini agar tidak tersebar di form atau DAO.
 */
public enum StatusBooking {
    MENUNGGU_DP, TERKONFIRMASI, LUNAS, DIBATALKAN;

    public boolean bolehPindahKe(StatusBooking tujuan) {
        switch (this) {
            case MENUNGGU_DP:
                return tujuan == TERKONFIRMASI || tujuan == DIBATALKAN;
            case TERKONFIRMASI:
                return tujuan == LUNAS || tujuan == DIBATALKAN;
            case LUNAS:
                return tujuan == DIBATALKAN;
            default:                       // DIBATALKAN adalah status akhir
                return false;
        }
    }

    /** Booking yang masih menahan slot lapangan (dipakai pemeriksaan bentrok). */
    public boolean menahanSlot() {
        return this != DIBATALKAN;
    }
}

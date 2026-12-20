package arena7.model;

import java.util.EnumSet;
import java.util.Set;

/** Admin: boleh mengakses semua fitur. */
public class Admin extends Pengguna {

    public Admin(int id, String username, String namaLengkap) {
        super(id, username, namaLengkap);
    }

    @Override
    public String getPeran() {
        return "ADMIN";
    }

    @Override
    public Set<Fitur> getHakAkses() {
        return EnumSet.allOf(Fitur.class);
    }
}

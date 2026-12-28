package arena7.view;

import arena7.model.RingkasanBooking;
import arena7.util.Format;

import javax.swing.table.AbstractTableModel;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/** Model tabel hasil pencarian booking. Tabel tidak dapat diedit langsung. */
public class BookingTableModel extends AbstractTableModel {

    private static final String[] KOLOM = {"Kode", "Pelanggan", "Lapangan", "Tanggal", "Jam", "Total", "Status", "Sumber"};
    private static final DateTimeFormatter JAM = DateTimeFormatter.ofPattern("HH:mm");

    private List<RingkasanBooking> data = new ArrayList<>();

    public void setData(List<RingkasanBooking> baru) {
        data = new ArrayList<>(baru);
        fireTableDataChanged();
    }

    @Override public int getRowCount() { return data.size(); }
    @Override public int getColumnCount() { return KOLOM.length; }
    @Override public String getColumnName(int kolom) { return KOLOM[kolom]; }

    @Override
    public Object getValueAt(int baris, int kolom) {
        RingkasanBooking b = data.get(baris);
        switch (kolom) {
            case 0: return b.getKodeBooking();
            case 1: return b.getNamaPelanggan();
            case 2: return b.getNamaLapangan();
            case 3: return b.getTanggalMain().toString();
            case 4: return b.getJamMulai().format(JAM) + "-" + b.getJamSelesai().format(JAM);
            case 5: return Format.rupiah(b.getTotalBiaya());
            case 6: return b.getStatus().name();
            default: return b.getSumber().getLabel();
        }
    }
}

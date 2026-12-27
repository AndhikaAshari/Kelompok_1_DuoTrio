package arena7.view;

import arena7.dao.DAOException;
import arena7.service.ValidasiException;

import javax.swing.JOptionPane;
import javax.swing.SwingWorker;
import java.awt.Component;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;

/**
 * Menjalankan akses data di thread latar belakang (SwingWorker) agar jendela tidak membeku.
 * Pembacaan field dilakukan di EDT SEBELUM memanggil jalankan(); callback berhasil/gagal
 * berjalan kembali di EDT sehingga aman memperbarui tampilan.
 */
public final class TugasLatar {

    private TugasLatar() { }

    public static <T> void jalankan(Callable<T> kerja, Consumer<T> berhasil, Consumer<Throwable> gagal) {
        new SwingWorker<T, Void>() {
            @Override
            protected T doInBackground() throws Exception {
                return kerja.call();
            }

            @Override
            protected void done() {
                try {
                    berhasil.accept(get());
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException e) {
                    gagal.accept(e.getCause());
                }
            }
        }.execute();
    }

    /** Pesan kesalahan seragam: masukan salah = peringatan, kegagalan data = kesalahan. */
    public static void tampilkanKesalahan(Component induk, Throwable sebab) {
        if (sebab instanceof ValidasiException) {
            JOptionPane.showMessageDialog(induk, sebab.getMessage(), "Periksa Masukan", JOptionPane.WARNING_MESSAGE);
        } else if (sebab instanceof DAOException) {
            JOptionPane.showMessageDialog(induk, sebab.getMessage(), "Kesalahan Basis Data", JOptionPane.ERROR_MESSAGE);
        } else {
            JOptionPane.showMessageDialog(induk, "Terjadi kesalahan tak terduga: " + sebab,
                    "Kesalahan", JOptionPane.ERROR_MESSAGE);
        }
    }
}

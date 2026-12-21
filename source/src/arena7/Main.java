package arena7;

import arena7.view.LoginForm;

import javax.swing.*;

/** Titik masuk aplikasi Arena 7. */
public class Main {

    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {
            // memakai tampilan bawaan Swing bila gagal
        }
        SwingUtilities.invokeLater(() -> new LoginForm().setVisible(true));
    }
}

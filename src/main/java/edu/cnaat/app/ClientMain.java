package edu.cnaat.app;

import edu.cnaat.ui.ClientWindow;
import edu.cnaat.ui.DashboardTheme;

import javax.swing.SwingUtilities;
import javax.swing.UIManager;

public final class ClientMain {
    private ClientMain() {
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            DashboardTheme.installDefaults();
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception ex) {
                System.err.println("Using default Swing look and feel: " + ex.getMessage());
            }
            new ClientWindow().setVisible(true);
        });
    }
}

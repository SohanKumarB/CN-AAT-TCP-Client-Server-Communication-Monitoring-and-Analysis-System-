package edu.cnaat.app;

import edu.cnaat.logging.CsvEventLogger;
import edu.cnaat.monitoring.MonitoringService;
import edu.cnaat.server.TcpServer;
import edu.cnaat.ui.DashboardTheme;
import edu.cnaat.ui.ServerDashboard;

import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import java.nio.file.Path;

public final class ServerMain {
    private ServerMain() {
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            DashboardTheme.installDefaults();
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception ex) {
                System.err.println("Using default Swing look and feel: " + ex.getMessage());
            }
            MonitoringService monitoring = new MonitoringService();
            CsvEventLogger logger = new CsvEventLogger(
                    Path.of("logs", "communication.csv"));
            TcpServer server = new TcpServer(monitoring, logger);
            new ServerDashboard(monitoring, server, logger).setVisible(true);
        });
    }
}

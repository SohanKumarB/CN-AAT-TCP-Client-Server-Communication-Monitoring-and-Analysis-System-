package edu.cnaat.ui;

import edu.cnaat.logging.CsvEventLogger;
import edu.cnaat.monitoring.ClientSnapshot;
import edu.cnaat.monitoring.MonitorEvent;
import edu.cnaat.monitoring.MonitorSnapshot;
import edu.cnaat.monitoring.MonitoringService;
import edu.cnaat.server.TcpServer;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.SwingWorker;
import javax.swing.Timer;
import javax.swing.border.EmptyBorder;
import javax.swing.table.AbstractTableModel;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.nio.file.Path;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;

@SuppressWarnings("serial")
public final class ServerDashboard extends JFrame {
    private static final DateTimeFormatter TIME =
            DateTimeFormatter.ofPattern("HH:mm:ss").withZone(ZoneId.systemDefault());
    private final MonitoringService monitoring;
    private final TcpServer server;
    private final CsvEventLogger logger;
    private final JTextField portField = new JTextField("5000", 6);
    private final JLabel serverState = new JLabel("Offline");
    private final JLabel[] metricValues = new JLabel[6];
    private final ClientTableModel clientModel = new ClientTableModel();
    private final EventTableModel eventModel = new EventTableModel();
    private final JTable clientTable = new JTable(clientModel);
    private final JTable eventTable = new JTable(eventModel);
    private final TrafficChartPanel trafficChart = new TrafficChartPanel();
    private final JButton startButton = new JButton("Start server");
    private final JButton stopButton = new JButton("Stop");
    private final Timer refreshTimer;

    public ServerDashboard(
            MonitoringService monitoring, TcpServer server, CsvEventLogger logger) {
        super("TCP Monitor — Server dashboard");
        this.monitoring = monitoring;
        this.server = server;
        this.logger = logger;

        DashboardTheme.installDefaults();
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setMinimumSize(new Dimension(980, 680));
        setSize(1360, 850);
        setLocationRelativeTo(null);
        setContentPane(buildContent());
        refreshTimer = new Timer(250, event -> refresh());
        refreshTimer.start();
        addWindowListener(new java.awt.event.WindowAdapter() {
            @Override
            public void windowClosed(java.awt.event.WindowEvent event) {
                refreshTimer.stop();
                server.stop();
            }
        });
        refresh();
    }

    private JPanel buildContent() {
        JPanel root = new JPanel(new BorderLayout(0, 14));
        root.setBackground(DashboardTheme.GROUND);
        root.setBorder(new EmptyBorder(20, 22, 18, 22));

        JPanel header = new JPanel(new BorderLayout(12, 8));
        header.setOpaque(false);
        JPanel titleBlock = new JPanel();
        titleBlock.setOpaque(false);
        titleBlock.setLayout(new javax.swing.BoxLayout(titleBlock, javax.swing.BoxLayout.Y_AXIS));
        JLabel title = new JLabel("TCP Monitor");
        title.setForeground(DashboardTheme.TEXT);
        title.setFont(DashboardTheme.font(23, Font.BOLD));
        JLabel subtitle = new JLabel("Live connections, message delivery and application payload");
        subtitle.setForeground(DashboardTheme.MUTED);
        subtitle.setFont(DashboardTheme.font(13, Font.PLAIN));
        titleBlock.add(title);
        titleBlock.add(javax.swing.Box.createVerticalStrut(5));
        titleBlock.add(subtitle);
        header.add(titleBlock, BorderLayout.WEST);
        header.add(buildControls(), BorderLayout.EAST);
        root.add(header, BorderLayout.NORTH);

        JPanel center = new JPanel(new BorderLayout(0, 12));
        center.setOpaque(false);
        center.add(buildMetrics(), BorderLayout.NORTH);

        JPanel lower = new JPanel(new BorderLayout(0, 12));
        lower.setOpaque(false);
        lower.add(buildChart(), BorderLayout.NORTH);

        JSplitPane tables = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT,
                buildTablePanel("Connected clients", clientTable),
                buildTablePanel("Recent network activity", eventTable));
        tables.setResizeWeight(0.38);
        tables.setContinuousLayout(true);
        tables.setBorder(null);
        tables.setBackground(DashboardTheme.GROUND);
        tables.setDividerSize(12);
        tables.setMinimumSize(new Dimension(600, 260));
        lower.add(tables, BorderLayout.CENTER);

        center.add(lower, BorderLayout.CENTER);
        root.add(center, BorderLayout.CENTER);
        JLabel footer = new JLabel("TCP / UTF-8 line protocol     ·     CSV: "
                + logger.logFile() + "     ·     Payload counts exclude protocol framing");
        footer.setFont(DashboardTheme.font(11, Font.PLAIN));
        footer.setForeground(DashboardTheme.FAINT);
        root.add(footer, BorderLayout.SOUTH);
        return root;
    }

    private JPanel buildControls() {
        JPanel controls = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        controls.setOpaque(false);
        JLabel portLabel = new JLabel("Port");
        portLabel.setForeground(DashboardTheme.MUTED);
        portLabel.setFont(DashboardTheme.font(13, Font.PLAIN));
        DashboardTheme.configureField(portField);
        portField.setPreferredSize(new Dimension(78, 35));

        DashboardTheme.configureButton(startButton, true);
        DashboardTheme.configureButton(stopButton, false);
        stopButton.setEnabled(false);
        JButton history = new JButton("History");
        JButton export = new JButton("Export CSV");
        DashboardTheme.configureButton(history, false);
        DashboardTheme.configureButton(export, false);

        serverState.setFont(DashboardTheme.font(13, Font.BOLD));
        serverState.setForeground(DashboardTheme.FAINT);
        controls.add(portLabel);
        controls.add(portField);
        controls.add(startButton);
        controls.add(stopButton);
        controls.add(serverState);
        controls.add(history);
        controls.add(export);
        startButton.addActionListener(event -> startServer());
        stopButton.addActionListener(event -> server.stop());
        history.addActionListener(event -> showHistory());
        export.addActionListener(event -> exportCsv());
        return controls;
    }

    private JPanel buildMetrics() {
        JPanel strip = new JPanel(new GridLayout(1, metricValues.length, 0, 0));
        strip.setBackground(DashboardTheme.SURFACE);
        strip.setBorder(BorderFactory.createLineBorder(DashboardTheme.BORDER));
        String[] labels = {
                "Active clients", "Total connections", "Messages received",
                "Messages delivered", "Application bytes received",
                "Application bytes delivered"
        };
        for (int i = 0; i < labels.length; i++) {
            JPanel cell = new JPanel(new BorderLayout(0, 7));
            cell.setBackground(DashboardTheme.SURFACE);
            cell.setBorder(BorderFactory.createEmptyBorder(13, 15, 13, 15));
            if (i > 0) {
                cell.setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createMatteBorder(0, 1, 0, 0, DashboardTheme.BORDER),
                        BorderFactory.createEmptyBorder(13, 15, 13, 15)));
            }
            JLabel label = new JLabel(labels[i]);
            label.setForeground(DashboardTheme.MUTED);
            label.setFont(DashboardTheme.font(12, Font.PLAIN));
            metricValues[i] = new JLabel("0");
            metricValues[i].setForeground(DashboardTheme.TEXT);
            metricValues[i].setFont(DashboardTheme.font(23, Font.PLAIN));
            metricValues[i].setHorizontalAlignment(SwingConstants.LEFT);
            cell.add(label, BorderLayout.NORTH);
            cell.add(metricValues[i], BorderLayout.CENTER);
            strip.add(cell);
        }
        strip.setPreferredSize(new Dimension(800, 78));
        return strip;
    }

    private JPanel buildChart() {
        JPanel panel = new JPanel(new BorderLayout(0, 9));
        panel.setBackground(DashboardTheme.SURFACE);
        panel.setBorder(DashboardTheme.panelBorder());
        JLabel heading = new JLabel("Cumulative payload · latest 90 samples");
        heading.setForeground(DashboardTheme.TEXT);
        heading.setFont(DashboardTheme.font(15, Font.BOLD));
        panel.add(heading, BorderLayout.NORTH);
        panel.add(trafficChart, BorderLayout.CENTER);
        return panel;
    }

    private JPanel buildTablePanel(String title, JTable table) {
        JPanel panel = new JPanel(new BorderLayout(0, 8));
        panel.setBackground(DashboardTheme.SURFACE);
        panel.setBorder(DashboardTheme.panelBorder());
        JLabel heading = new JLabel(title);
        heading.setForeground(DashboardTheme.TEXT);
        heading.setFont(DashboardTheme.font(15, Font.BOLD));
        DashboardTheme.configureTable(table);
        JScrollPane scroll = new JScrollPane(table);
        scroll.getViewport().setBackground(DashboardTheme.SURFACE);
        scroll.setBorder(BorderFactory.createLineBorder(DashboardTheme.BORDER));
        panel.add(heading, BorderLayout.NORTH);
        panel.add(scroll, BorderLayout.CENTER);
        return panel;
    }

    private void startServer() {
        try {
            int port = Integer.parseInt(portField.getText().trim());
            if (port < 1 || port > 65535) {
                throw new NumberFormatException("Port must be from 1 to 65535");
            }
            int actualPort = server.start(port);
            serverState.setText("Listening · " + actualPort);
            serverState.setForeground(DashboardTheme.GREEN);
            startButton.setEnabled(false);
            stopButton.setEnabled(true);
            portField.setEnabled(false);
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Enter a port from 1 to 65535.",
                    "Invalid port", JOptionPane.WARNING_MESSAGE);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(),
                    "Could not start server", JOptionPane.ERROR_MESSAGE);
        }
        refresh();
    }

    private void refresh() {
        MonitorSnapshot snapshot = monitoring.snapshot();
        metricValues[0].setText(Integer.toString(snapshot.activeClients()));
        metricValues[1].setText(Long.toString(snapshot.totalConnections()));
        metricValues[2].setText(Long.toString(snapshot.messagesReceived()));
        metricValues[3].setText(Long.toString(snapshot.messagesSent()));
        metricValues[4].setText(String.format(java.util.Locale.ROOT, "%,d B",
                snapshot.bytesReceived()));
        metricValues[5].setText(String.format(java.util.Locale.ROOT, "%,d B",
                snapshot.bytesSent()));
        clientModel.setRows(snapshot.clients());
        eventModel.setRows(snapshot.recentEvents());
        trafficChart.addSample(snapshot.bytesReceived(), snapshot.bytesSent());
        if (!server.isRunning()) {
            serverState.setText("Offline");
            serverState.setForeground(DashboardTheme.FAINT);
            startButton.setEnabled(true);
            stopButton.setEnabled(false);
            portField.setEnabled(true);
        }
    }

    private void exportCsv() {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Export communication history");
        chooser.setSelectedFile(Path.of("tcp-monitor-history.csv").toFile());
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        Path destination = chooser.getSelectedFile().toPath();
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() throws Exception {
                logger.exportTo(destination);
                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                    JOptionPane.showMessageDialog(ServerDashboard.this,
                            "CSV exported to:\n" + destination.toAbsolutePath(),
                            "Export complete", JOptionPane.INFORMATION_MESSAGE);
                } catch (Exception ex) {
                    showError("Could not export CSV", ex);
                }
            }
        }.execute();
    }

    private void showHistory() {
        new SwingWorker<List<MonitorEvent>, Void>() {
            @Override
            protected List<MonitorEvent> doInBackground() throws Exception {
                return logger.readAll();
            }

            @Override
            protected void done() {
                try {
                    List<MonitorEvent> history = get();
                    HistoryDialog dialog = new HistoryDialog(ServerDashboard.this, history);
                    dialog.setVisible(true);
                } catch (Exception ex) {
                    showError("Could not read CSV history", ex);
                }
            }
        }.execute();
    }

    private void showError(String title, Exception ex) {
        Throwable cause = ex.getCause() == null ? ex : ex.getCause();
        JOptionPane.showMessageDialog(this, cause.getMessage(), title,
                JOptionPane.ERROR_MESSAGE);
    }

    @SuppressWarnings("serial")
    private static final class ClientTableModel extends AbstractTableModel {
        private final String[] columns = {
                "Client", "Remote endpoint", "Connected", "In", "Out", "Payload"
        };
        private List<ClientSnapshot> rows = List.of();

        void setRows(List<ClientSnapshot> rows) {
            this.rows = List.copyOf(rows);
            fireTableDataChanged();
        }

        @Override
        public int getRowCount() {
            return rows.size();
        }

        @Override
        public int getColumnCount() {
            return columns.length;
        }

        @Override
        public String getColumnName(int column) {
            return columns[column];
        }

        @Override
        public Object getValueAt(int rowIndex, int columnIndex) {
            ClientSnapshot client = rows.get(rowIndex);
            return switch (columnIndex) {
                case 0 -> client.clientId();
                case 1 -> client.remoteAddress();
                case 2 -> TIME.format(client.connectedAt());
                case 3 -> client.messagesReceived();
                case 4 -> client.messagesSent();
                case 5 -> String.format(java.util.Locale.ROOT, "%,d B", client.totalBytes());
                default -> "";
            };
        }
    }

    @SuppressWarnings("serial")
    private static final class EventTableModel extends AbstractTableModel {
        private final String[] columns = {"Time", "Event", "Client", "Bytes", "Details"};
        private List<MonitorEvent> rows = List.of();

        void setRows(List<MonitorEvent> rows) {
            this.rows = List.copyOf(rows);
            fireTableDataChanged();
        }

        @Override
        public int getRowCount() {
            return rows.size();
        }

        @Override
        public int getColumnCount() {
            return columns.length;
        }

        @Override
        public String getColumnName(int column) {
            return columns[column];
        }

        @Override
        public Object getValueAt(int rowIndex, int columnIndex) {
            MonitorEvent event = rows.get(rowIndex);
            return switch (columnIndex) {
                case 0 -> TIME.format(event.timestamp());
                case 1 -> event.type().name().replace('_', ' ');
                case 2 -> event.clientId().isBlank() ? "—" : event.clientId();
                case 3 -> event.payloadBytes() == 0 ? "—" : event.payloadBytes();
                case 4 -> event.message();
                default -> "";
            };
        }
    }

    @SuppressWarnings("serial")
    private static final class HistoryDialog extends javax.swing.JDialog {
        private HistoryDialog(JFrame owner, List<MonitorEvent> events) {
            super(owner, "CSV communication history", true);
            setSize(1050, 560);
            setLocationRelativeTo(owner);
            JPanel content = new JPanel(new BorderLayout(0, 10));
            content.setBackground(DashboardTheme.GROUND);
            content.setBorder(new EmptyBorder(16, 16, 16, 16));
            JLabel title = new JLabel("Historical events · " + events.size() + " records");
            title.setFont(DashboardTheme.font(16, Font.BOLD));
            title.setForeground(DashboardTheme.TEXT);
            EventTableModel model = new EventTableModel();
            model.setRows(events);
            JTable table = new JTable(model);
            DashboardTheme.configureTable(table);
            JScrollPane scroll = new JScrollPane(table);
            scroll.getViewport().setBackground(DashboardTheme.SURFACE);
            JButton close = new JButton("Close");
            DashboardTheme.configureButton(close, false);
            close.addActionListener(event -> dispose());
            JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
            actions.setOpaque(false);
            actions.add(close);
            content.add(title, BorderLayout.NORTH);
            content.add(scroll, BorderLayout.CENTER);
            content.add(actions, BorderLayout.SOUTH);
            setContentPane(content);
        }
    }
}

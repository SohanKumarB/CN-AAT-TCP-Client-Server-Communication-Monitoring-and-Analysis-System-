package edu.cnaat.ui;

import edu.cnaat.client.TcpChatClient;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.Font;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@SuppressWarnings("serial")
public final class ClientWindow extends JFrame {
    private final JTextField hostField = new JTextField("127.0.0.1", 16);
    private final JTextField portField = new JTextField("5000", 6);
    private final JTextField messageField = new JTextField();
    private final JTextArea transcript = new JTextArea();
    private final JLabel connectionState = new JLabel("Disconnected");
    private final JButton connectButton = new JButton("Connect");
    private final JButton disconnectButton = new JButton("Disconnect");
    private final JButton sendButton = new JButton("Send");
    private final ExecutorService connector = Executors.newSingleThreadExecutor(task -> {
        Thread thread = new Thread(task, "tcp-client-connector");
        thread.setDaemon(true);
        return thread;
    });
    private final TcpChatClient client;

    public ClientWindow() {
        super("TCP Monitor — Client");
        DashboardTheme.installDefaults();
        client = new TcpChatClient(new TcpChatClient.Listener() {
            @Override
            public void onLine(String line) {
                SwingUtilities.invokeLater(() -> showServerFrame(line));
            }

            @Override
            public void onDisconnected() {
                SwingUtilities.invokeLater(() -> setConnected(false));
            }

            @Override
            public void onError(String message) {
                SwingUtilities.invokeLater(() -> appendLine("[connection] " + message));
            }
        });

        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setSize(760, 620);
        setMinimumSize(new java.awt.Dimension(560, 460));
        setLocationRelativeTo(null);
        setContentPane(buildContent());
        addWindowListener(new java.awt.event.WindowAdapter() {
            @Override
            public void windowClosed(java.awt.event.WindowEvent event) {
                client.close();
                connector.shutdownNow();
            }
        });
    }

    private JPanel buildContent() {
        JPanel root = new JPanel(new BorderLayout(0, 14));
        root.setBackground(DashboardTheme.GROUND);
        root.setBorder(new EmptyBorder(20, 22, 18, 22));

        JPanel header = new JPanel(new BorderLayout(8, 4));
        header.setOpaque(false);
        JPanel titles = new JPanel();
        titles.setOpaque(false);
        titles.setLayout(new javax.swing.BoxLayout(titles, javax.swing.BoxLayout.Y_AXIS));
        JLabel title = new JLabel("TCP Client");
        title.setForeground(DashboardTheme.TEXT);
        title.setFont(DashboardTheme.font(22, Font.BOLD));
        JLabel subtitle = new JLabel("Send text over a real TCP connection to the server");
        subtitle.setForeground(DashboardTheme.MUTED);
        subtitle.setFont(DashboardTheme.font(13, Font.PLAIN));
        titles.add(title);
        titles.add(javax.swing.Box.createVerticalStrut(5));
        titles.add(subtitle);
        connectionState.setForeground(DashboardTheme.FAINT);
        connectionState.setFont(DashboardTheme.font(13, Font.BOLD));
        header.add(titles, BorderLayout.WEST);
        header.add(connectionState, BorderLayout.EAST);
        root.add(header, BorderLayout.NORTH);

        JPanel body = new JPanel(new BorderLayout(0, 12));
        body.setOpaque(false);
        body.add(buildConnectionPanel(), BorderLayout.NORTH);
        transcript.setEditable(false);
        transcript.setLineWrap(true);
        transcript.setWrapStyleWord(true);
        transcript.setBackground(DashboardTheme.SURFACE);
        transcript.setForeground(DashboardTheme.TEXT);
        transcript.setCaretColor(DashboardTheme.TEXT);
        transcript.setFont(DashboardTheme.font(14, Font.PLAIN));
        transcript.setBorder(new EmptyBorder(12, 12, 12, 12));
        JScrollPane transcriptScroll = new JScrollPane(transcript);
        transcriptScroll.setBorder(BorderFactory.createLineBorder(DashboardTheme.BORDER));
        transcriptScroll.getViewport().setBackground(DashboardTheme.SURFACE);
        body.add(transcriptScroll, BorderLayout.CENTER);
        body.add(buildComposer(), BorderLayout.SOUTH);
        root.add(body, BorderLayout.CENTER);

        JLabel note = new JLabel("Messages are newline-framed UTF-8 text; the server echoes them to every connected client.");
        note.setForeground(DashboardTheme.FAINT);
        note.setFont(DashboardTheme.font(11, Font.PLAIN));
        root.add(note, BorderLayout.SOUTH);
        return root;
    }

    private JPanel buildConnectionPanel() {
        JPanel panel = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 8, 0));
        panel.setOpaque(false);
        JLabel hostLabel = new JLabel("Server address");
        hostLabel.setForeground(DashboardTheme.MUTED);
        JLabel portLabel = new JLabel("Port");
        portLabel.setForeground(DashboardTheme.MUTED);
        DashboardTheme.configureField(hostField);
        DashboardTheme.configureField(portField);
        DashboardTheme.configureButton(connectButton, true);
        DashboardTheme.configureButton(disconnectButton, false);
        disconnectButton.setEnabled(false);
        panel.add(hostLabel);
        panel.add(hostField);
        panel.add(portLabel);
        panel.add(portField);
        panel.add(connectButton);
        panel.add(disconnectButton);
        connectButton.addActionListener(event -> connect());
        disconnectButton.addActionListener(event -> client.disconnect());
        return panel;
    }

    private JPanel buildComposer() {
        JPanel composer = new JPanel(new BorderLayout(8, 0));
        composer.setOpaque(false);
        DashboardTheme.configureField(messageField);
        DashboardTheme.configureButton(sendButton, true);
        sendButton.setEnabled(false);
        composer.add(messageField, BorderLayout.CENTER);
        composer.add(sendButton, BorderLayout.EAST);
        sendButton.addActionListener(event -> sendMessage());
        messageField.addActionListener(event -> sendMessage());
        return composer;
    }

    private void connect() {
        String host = hostField.getText().trim();
        final int port;
        try {
            port = Integer.parseInt(portField.getText().trim());
            if (host.isEmpty() || port < 1 || port > 65535) {
                throw new NumberFormatException();
            }
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Enter a host and a port from 1 to 65535.",
                    "Invalid connection details", JOptionPane.WARNING_MESSAGE);
            return;
        }
        connectButton.setEnabled(false);
        connectionState.setText("Connecting…");
        connectionState.setForeground(DashboardTheme.BLUE);
        connector.submit(() -> {
            try {
                client.connect(host, port);
                SwingUtilities.invokeLater(() -> setConnected(true));
            } catch (Exception ex) {
                SwingUtilities.invokeLater(() -> {
                    setConnected(false);
                    appendLine("[connection] " + ex.getMessage());
                    connectionState.setText("Connection failed");
                    JOptionPane.showMessageDialog(this, ex.getMessage(),
                            "Could not connect", JOptionPane.ERROR_MESSAGE);
                });
            }
        });
    }

    private void sendMessage() {
        String message = messageField.getText();
        if (!client.isConnected()) {
            return;
        }
        if (message.isBlank()) {
            return;
        }
        try {
            client.send(message);
            messageField.setText("");
        } catch (Exception ex) {
            appendLine("[send error] " + ex.getMessage());
        }
    }

    private void showServerFrame(String line) {
        String[] fields = line.split("\t", 3);
        if (fields.length == 0) {
            appendLine(line);
        } else if ("WELCOME".equals(fields[0]) && fields.length == 3) {
            connectionState.setText("Connected · " + fields[1]);
            connectionState.setForeground(DashboardTheme.GREEN);
            appendLine("[server] " + fields[2] + " (your ID: " + fields[1] + ")");
        } else if ("MESSAGE".equals(fields[0]) && fields.length == 3) {
            appendLine(fields[1] + ": " + fields[2]);
        } else if (("SYSTEM".equals(fields[0]) || "ERROR".equals(fields[0]))
                && fields.length >= 2) {
            appendLine("[" + fields[0].toLowerCase(java.util.Locale.ROOT) + "] "
                    + fields[fields.length - 1]);
        } else {
            appendLine("[server] " + line);
        }
    }

    private void setConnected(boolean connected) {
        connectButton.setEnabled(!connected);
        disconnectButton.setEnabled(connected);
        sendButton.setEnabled(connected);
        hostField.setEnabled(!connected);
        portField.setEnabled(!connected);
        if (!connected && !connectionState.getText().equals("Connection failed")) {
            connectionState.setText("Disconnected");
            connectionState.setForeground(DashboardTheme.FAINT);
        }
    }

    private void appendLine(String line) {
        transcript.append(line + System.lineSeparator());
        transcript.setCaretPosition(transcript.getDocument().getLength());
    }
}

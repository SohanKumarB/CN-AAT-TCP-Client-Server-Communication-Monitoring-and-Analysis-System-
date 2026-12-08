package edu.cnaat.server;

import edu.cnaat.logging.CsvEventLogger;
import edu.cnaat.monitoring.MonitorEvent;
import edu.cnaat.monitoring.MonitoringService;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.SocketException;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.atomic.AtomicLong;

public final class TcpServer implements AutoCloseable {
    private final MonitoringService monitoring;
    private final CsvEventLogger logger;
    private final AtomicLong nextClientId = new AtomicLong(1);
    private final Map<String, ClientConnection> clients = new ConcurrentHashMap<>();

    private volatile boolean running;
    private volatile ServerSocket serverSocket;
    private ExecutorService clientWorkers;
    private Thread acceptThread;

    public TcpServer(MonitoringService monitoring, CsvEventLogger logger) {
        this.monitoring = monitoring;
        this.logger = logger;
    }

    public synchronized int start(int port) throws IOException {
        if (running) {
            throw new IllegalStateException("The server is already running");
        }
        if (port < 0 || port > 65535) {
            throw new IllegalArgumentException("Port must be between 0 and 65535");
        }

        ServerSocket listeningSocket = new ServerSocket();
        listeningSocket.setReuseAddress(true);
        listeningSocket.bind(new InetSocketAddress(port));

        serverSocket = listeningSocket;
        clientWorkers = Executors.newCachedThreadPool(task -> {
            Thread worker = new Thread(task, "tcp-client-worker");
            worker.setDaemon(true);
            return worker;
        });
        running = true;
        int actualPort = listeningSocket.getLocalPort();
        persist(monitoring.serverStarted(actualPort));

        acceptThread = new Thread(this::acceptClients, "tcp-accept-loop");
        acceptThread.setDaemon(true);
        acceptThread.start();
        return actualPort;
    }

    public boolean isRunning() {
        return running;
    }

    public synchronized void stop() {
        if (!running) {
            return;
        }
        running = false;
        ServerSocket listeningSocket = serverSocket;
        serverSocket = null;
        if (listeningSocket != null) {
            try {
                listeningSocket.close();
            } catch (IOException ex) {
                recordError("", "", "Could not close listening socket: " + ex.getMessage());
            }
        }
        for (ClientConnection connection : clients.values()) {
            connection.close();
        }
        ExecutorService workers = clientWorkers;
        clientWorkers = null;
        if (workers != null) {
            workers.shutdownNow();
        }
        Thread acceptingThread = acceptThread;
        acceptThread = null;
        if (acceptingThread != null && acceptingThread != Thread.currentThread()) {
            try {
                acceptingThread.join(1000);
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
                System.err.println("Interrupted while stopping TCP accept loop");
            }
        }
        persist(monitoring.serverStopped());
    }

    @Override
    public void close() {
        stop();
    }

    private void acceptClients() {
        while (running) {
            Socket acceptedSocket = null;
            try {
                ServerSocket listeningSocket = serverSocket;
                if (listeningSocket == null) {
                    break;
                }
                acceptedSocket = listeningSocket.accept();
                acceptedSocket.setKeepAlive(true);
                acceptedSocket.setTcpNoDelay(true);
                String clientId = "client-" + nextClientId.getAndIncrement();
                ExecutorService workers = clientWorkers;
                if (workers == null) {
                    acceptedSocket.close();
                    continue;
                }
                Socket clientSocket = acceptedSocket;
                workers.execute(() -> handleClient(clientSocket, clientId));
                acceptedSocket = null;
            } catch (SocketException ex) {
                closeAcceptedSocket(acceptedSocket);
                if (running) {
                    recordError("", "", "Accept failed: " + ex.getMessage());
                }
                break;
            } catch (IOException ex) {
                closeAcceptedSocket(acceptedSocket);
                if (running) {
                    recordError("", "", "Could not accept client: " + ex.getMessage());
                }
            } catch (RejectedExecutionException ex) {
                closeAcceptedSocket(acceptedSocket);
                recordError("", "", "Client worker was unavailable: " + ex.getMessage());
            }
        }
    }

    private void closeAcceptedSocket(Socket socket) {
        if (socket == null) {
            return;
        }
        try {
            socket.close();
        } catch (IOException ex) {
            recordError("", "", "Could not close accepted client: " + ex.getMessage());
        }
    }

    private void handleClient(Socket socket, String clientId) {
        String address = socket.getInetAddress().getHostAddress() + ":" + socket.getPort();
        ClientConnection connection = null;
        boolean registered = false;
        try (socket;
             BufferedReader reader = new BufferedReader(new InputStreamReader(
                     socket.getInputStream(), StandardCharsets.UTF_8));
             BufferedWriter writer = new BufferedWriter(new OutputStreamWriter(
                     socket.getOutputStream(), StandardCharsets.UTF_8))) {
            connection = new ClientConnection(clientId, address, socket, writer);
            clients.put(clientId, connection);
            persist(monitoring.clientConnected(clientId, address));
            registered = true;
            connection.sendSystem("WELCOME\t" + clientId + "\tConnected to the TCP monitor");

            String line;
            while (running && (line = reader.readLine()) != null) {
                if (!line.startsWith("TEXT\t")) {
                    recordError(clientId, address, "Received an unsupported message frame");
                    connection.sendSystem("ERROR\tExpected a TEXT message");
                    continue;
                }
                String payload = line.substring("TEXT\t".length());
                long payloadBytes = payload.getBytes(StandardCharsets.UTF_8).length;
                persist(monitoring.messageReceived(
                        clientId, address, payloadBytes, payload));
                broadcast(clientId, payload, payloadBytes);
            }
        } catch (SocketException ex) {
            if (running) {
                recordError(clientId, address, "Client socket error: " + ex.getMessage());
            }
        } catch (IOException ex) {
            if (running) {
                recordError(clientId, address, "Client communication failed: " + ex.getMessage());
            }
        } finally {
            clients.remove(clientId);
            if (connection != null) {
                connection.close();
            }
            if (registered) {
                persist(monitoring.clientDisconnected(clientId, address));
            }
        }
    }

    private void broadcast(String senderId, String payload, long payloadBytes) {
        String frame = "MESSAGE\t" + senderId + "\t" + payload;
        ClientConnection sender = clients.get(senderId);
        String senderAddress = sender == null ? "" : sender.remoteAddress;
        persist(monitoring.messageBroadcast(
                senderId, senderAddress, payloadBytes, payload));
        for (ClientConnection recipient : clients.values()) {
            try {
                recipient.send(frame);
                persist(monitoring.messageSent(recipient.clientId, recipient.remoteAddress,
                        payloadBytes, "From " + senderId + ": " + payload));
            } catch (IOException ex) {
                recordError(recipient.clientId, recipient.remoteAddress,
                        "Could not deliver message: " + ex.getMessage());
                recipient.close();
            }
        }
    }

    private void recordError(String clientId, String address, String message) {
        MonitorEvent event = monitoring.error(clientId, address, message);
        persist(event);
        System.err.println(message);
    }

    private void persist(MonitorEvent event) {
        try {
            logger.append(event);
        } catch (IOException ex) {
            String message = "CSV logging failed for " + event.type() + ": " + ex.getMessage();
            monitoring.error(event.clientId(), event.remoteAddress(), message);
            System.err.println(message);
        }
    }

    private static final class ClientConnection {
        private final String clientId;
        private final String remoteAddress;
        private final Socket socket;
        private final BufferedWriter writer;

        private ClientConnection(
                String clientId, String remoteAddress, Socket socket, BufferedWriter writer) {
            this.clientId = clientId;
            this.remoteAddress = remoteAddress;
            this.socket = socket;
            this.writer = writer;
        }

        private synchronized void send(String line) throws IOException {
            writer.write(line);
            writer.newLine();
            writer.flush();
        }

        private void sendSystem(String line) throws IOException {
            send(line);
        }

        private void close() {
            try {
                socket.close();
            } catch (IOException ignored) {
                // Closing an already-closed client socket is expected during shutdown.
            }
        }
    }
}

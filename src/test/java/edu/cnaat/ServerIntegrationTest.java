package edu.cnaat;

import edu.cnaat.client.TcpChatClient;
import edu.cnaat.logging.CsvEventLogger;
import edu.cnaat.monitoring.MonitorEvent;
import edu.cnaat.monitoring.MonitorSnapshot;
import edu.cnaat.monitoring.MonitoringService;
import edu.cnaat.server.TcpServer;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

public final class ServerIntegrationTest {
    private ServerIntegrationTest() {
    }

    public static void main(String[] args) throws Exception {
        Path temporaryDirectory = Files.createTempDirectory("tcp-monitor-test-");
        CsvEventLogger logger = new CsvEventLogger(
                temporaryDirectory.resolve("communication.csv"));
        MonitoringService monitoring = new MonitoringService();

        try (TcpServer server = new TcpServer(monitoring, logger)) {
            int port = server.start(0);
            try (TestClient first = new TestClient(port);
                 TestClient second = new TestClient(port)) {
                String firstWelcome = first.readLine();
                String secondWelcome = second.readLine();
                check(firstWelcome.startsWith("WELCOME\tclient-"), "first client welcomed");
                check(secondWelcome.startsWith("WELCOME\tclient-"), "second client welcomed");

                String firstId = firstWelcome.split("\t", 3)[1];
                String secondId = secondWelcome.split("\t", 3)[1];
                first.send("Hello");
                check(first.readLine().equals("MESSAGE\t" + firstId + "\tHello"),
                        "sender receives its broadcast");
                check(second.readLine().equals("MESSAGE\t" + firstId + "\tHello"),
                        "other client receives broadcast");

                String unicodeAndTabMessage = "Hi\t✓";
                second.send(unicodeAndTabMessage);
                check(first.readLine().equals(
                        "MESSAGE\t" + secondId + "\t" + unicodeAndTabMessage),
                        "message content preserves tabs and UTF-8");
                check(second.readLine().equals(
                        "MESSAGE\t" + secondId + "\t" + unicodeAndTabMessage),
                        "sender receives second broadcast");

                await(() -> {
                    MonitorSnapshot snapshot = monitoring.snapshot();
                    return snapshot.messagesReceived() == 2 && snapshot.messagesSent() == 4;
                }, Duration.ofSeconds(3), "monitor counters updated");

                MonitorSnapshot snapshot = monitoring.snapshot();
                check(snapshot.activeClients() == 2, "two active clients");
                check(snapshot.totalConnections() == 2, "connection total");
                check(snapshot.bytesReceived() == 11, "UTF-8 inbound payload bytes");
                check(snapshot.bytesSent() == 22, "per-recipient outbound payload bytes");
                check(snapshot.totalBytesTransferred() == 33, "combined payload byte total");
            }

            await(() -> monitoring.snapshot().activeClients() == 0,
                    Duration.ofSeconds(3), "disconnects detected");
            check(logger.readAll().stream().anyMatch(
                    event -> event.message().equals("Hi\t✓")),
                    "CSV round-trips quoted UTF-8/tab message content");
            check(logger.readAll().stream().anyMatch(
                    event -> event.type().name().equals("CLIENT_DISCONNECTED")),
                    "CSV records disconnection events");
            server.stop();
        }

        List<String> csvLines = Files.readAllLines(logger.logFile(), StandardCharsets.UTF_8);
        check(csvLines.get(0).startsWith("timestamp,type,client_id"),
                "CSV header written once");
        testFiveSimultaneousClients(temporaryDirectory.resolve("five-clients.csv"));
        testClientTransport(temporaryDirectory.resolve("client-transport.csv"));
        System.out.println("PASS: real TCP multi-client broadcast, exact UTF-8 payload bytes, "
                + "client transport, disconnect monitoring and CSV history");
    }

    private static void testFiveSimultaneousClients(Path logFile) throws Exception {
        MonitoringService monitoring = new MonitoringService();
        CsvEventLogger logger = new CsvEventLogger(logFile);
        List<TestClient> clients = new ArrayList<>();
        try (TcpServer server = new TcpServer(monitoring, logger)) {
            int port = server.start(0);
            try {
                for (int i = 0; i < 5; i++) {
                    clients.add(new TestClient(port));
                }

                List<String> clientIds = new ArrayList<>();
                for (TestClient client : clients) {
                    String welcome = client.readLine();
                    check(welcome.startsWith("WELCOME\tclient-"),
                            "each simultaneous client receives a welcome");
                    clientIds.add(welcome.split("\t", 3)[1]);
                }
                check(new HashSet<>(clientIds).size() == 5,
                        "five simultaneous connections receive unique IDs");
                await(() -> monitoring.snapshot().activeClients() == 5,
                        Duration.ofSeconds(3), "five clients active concurrently");
                check(monitoring.snapshot().totalConnections() == 5,
                        "five concurrent connections counted");

                String firstMessage = "Hello from Client 1";
                clients.get(0).send(firstMessage);
                String firstFrame = "MESSAGE\t" + clientIds.get(0) + "\t" + firstMessage;
                for (TestClient client : clients) {
                    check(firstFrame.equals(client.readLine()),
                            "broadcast reaches all five clients including the sender");
                }

                clients.get(0).close();
                await(() -> monitoring.snapshot().activeClients() == 4,
                        Duration.ofSeconds(3), "closed client removed without affecting peers");
                check(monitoring.snapshot().totalConnections() == 5,
                        "disconnect does not reduce total connections");

                String secondMessage = "Peers still connected";
                clients.get(1).send(secondMessage);
                String secondFrame = "MESSAGE\t" + clientIds.get(1) + "\t" + secondMessage;
                for (int i = 1; i < clients.size(); i++) {
                    check(secondFrame.equals(clients.get(i).readLine()),
                            "remaining clients continue broadcasting after a disconnect");
                }

                await(() -> {
                    MonitorSnapshot snapshot = monitoring.snapshot();
                    return snapshot.messagesReceived() == 2 && snapshot.messagesSent() == 9;
                }, Duration.ofSeconds(3), "five-client message counters updated");
                MonitorSnapshot snapshot = monitoring.snapshot();
                check(snapshot.bytesReceived() == firstMessage.length() + secondMessage.length(),
                        "five-client inbound bytes count payloads once");
                check(snapshot.bytesSent() == firstMessage.length() * 5L
                                + secondMessage.length() * 4L,
                        "delivered bytes count one payload per connected recipient");

                List<MonitorEvent> events = logger.readAll();
                check(events.stream().anyMatch(event ->
                                event.type().name().equals("MESSAGE_BROADCAST")),
                        "CSV records broadcast events");
                check(events.stream().anyMatch(event ->
                                event.type().name().equals("MESSAGE_DELIVERED")),
                        "CSV records per-client delivery events");
                check(events.stream().anyMatch(event ->
                                event.type().name().equals("CLIENT_DISCONNECTED")
                                        && event.clientId().equals(clientIds.get(0))),
                        "CSV records the disconnected client");
            } finally {
                for (TestClient client : clients) {
                    client.close();
                }
            }
        }
        await(() -> monitoring.snapshot().activeClients() == 0,
                Duration.ofSeconds(3), "all five-client test sockets released");
    }

    private static void testClientTransport(Path logFile) throws Exception {
        MonitoringService monitoring = new MonitoringService();
        CsvEventLogger logger = new CsvEventLogger(logFile);
        LinkedBlockingQueue<String> incoming = new LinkedBlockingQueue<>();
        TcpChatClient client = new TcpChatClient(new TcpChatClient.Listener() {
            @Override
            public void onLine(String line) {
                incoming.add(line);
            }

            @Override
            public void onDisconnected() {
            }

            @Override
            public void onError(String message) {
                throw new AssertionError(message);
            }
        });
        try (TcpServer server = new TcpServer(monitoring, logger)) {
            int port = server.start(0);
            try (client) {
                client.connect("127.0.0.1", port);
                String welcome = incoming.poll(3, TimeUnit.SECONDS);
                check(welcome != null && welcome.startsWith("WELCOME\tclient-"),
                        "Java TCP client receives server welcome");
                String clientId = welcome.split("\t", 3)[1];
                String payload = "From Swing client";
                client.send(payload);
                String broadcast = incoming.poll(3, TimeUnit.SECONDS);
                check(("MESSAGE\t" + clientId + "\t" + payload).equals(broadcast),
                        "Java TCP client sends and receives a broadcast");
                await(() -> monitoring.snapshot().messagesSent() == 1,
                        Duration.ofSeconds(3), "Java client delivery counted");
            }
            await(() -> monitoring.snapshot().activeClients() == 0,
                    Duration.ofSeconds(3), "Java client disconnect detected");
        }
    }

    private static void await(Check condition, Duration timeout, String description)
            throws Exception {
        Instant deadline = Instant.now().plus(timeout);
        while (!condition.isTrue() && Instant.now().isBefore(deadline)) {
            Thread.sleep(20);
        }
        check(condition.isTrue(), description);
    }

    private static void check(boolean passed, String description) {
        if (!passed) {
            throw new AssertionError(description);
        }
    }

    @FunctionalInterface
    private interface Check {
        boolean isTrue() throws Exception;
    }

    private static final class TestClient implements AutoCloseable {
        private final Socket socket;
        private final BufferedReader reader;
        private final BufferedWriter writer;

        private TestClient(int port) throws Exception {
            socket = new Socket("127.0.0.1", port);
            reader = new BufferedReader(new InputStreamReader(
                    socket.getInputStream(), StandardCharsets.UTF_8));
            writer = new BufferedWriter(new OutputStreamWriter(
                    socket.getOutputStream(), StandardCharsets.UTF_8));
        }

        private String readLine() throws Exception {
            String line = reader.readLine();
            if (line == null) {
                throw new AssertionError("Server closed the connection unexpectedly");
            }
            return line;
        }

        private void send(String message) throws Exception {
            writer.write("TEXT\t");
            writer.write(message);
            writer.newLine();
            writer.flush();
        }

        @Override
        public void close() throws Exception {
            socket.close();
        }
    }
}

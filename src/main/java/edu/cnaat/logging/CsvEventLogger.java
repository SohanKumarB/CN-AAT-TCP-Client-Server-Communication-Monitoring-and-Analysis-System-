package edu.cnaat.logging;

import edu.cnaat.monitoring.MonitorEvent;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

public final class CsvEventLogger {
    private static final String HEADER =
            "timestamp,type,client_id,remote_address,payload_bytes,message";

    private final Path logFile;

    public CsvEventLogger(Path logFile) {
        this.logFile = logFile.toAbsolutePath().normalize();
    }

    public Path logFile() {
        return logFile;
    }

    public synchronized void append(MonitorEvent event) throws IOException {
        Path parent = logFile.getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        boolean needsHeader = !Files.exists(logFile) || Files.size(logFile) == 0;
        try (var writer = Files.newBufferedWriter(logFile, StandardCharsets.UTF_8,
                StandardOpenOption.CREATE, StandardOpenOption.APPEND)) {
            if (needsHeader) {
                writer.write(HEADER);
                writer.newLine();
            }
            writer.write(toCsvRow(event));
            writer.newLine();
        }
    }

    public synchronized void exportTo(Path destination) throws IOException {
        Path target = destination.toAbsolutePath().normalize();
        if (target.equals(logFile)) {
            return;
        }
        Path parent = target.getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        if (Files.exists(logFile)) {
            Files.copy(logFile, target, StandardCopyOption.REPLACE_EXISTING);
        } else {
            Files.writeString(target, HEADER + System.lineSeparator(),
                    StandardCharsets.UTF_8, StandardOpenOption.CREATE,
                    StandardOpenOption.TRUNCATE_EXISTING);
        }
    }

    public synchronized List<MonitorEvent> readAll() throws IOException {
        if (!Files.exists(logFile)) {
            return List.of();
        }
        List<String> lines = Files.readAllLines(logFile, StandardCharsets.UTF_8);
        List<MonitorEvent> events = new ArrayList<>();
        for (int i = 1; i < lines.size(); i++) {
            List<String> fields = parseCsvRow(lines.get(i));
            if (fields.size() != 6) {
                throw new IOException("Malformed CSV record at line " + (i + 1));
            }
            try {
                events.add(new MonitorEvent(
                        Instant.parse(fields.get(0)),
                        parseEventType(fields.get(1)),
                        fields.get(2),
                        fields.get(3),
                        Long.parseLong(fields.get(4)),
                        fields.get(5)));
            } catch (IllegalArgumentException ex) {
                throw new IOException("Invalid CSV record at line " + (i + 1), ex);
            }
        }
        return List.copyOf(events);
    }

    private static MonitorEvent.Type parseEventType(String value) throws IOException {
        try {
            return MonitorEvent.Type.valueOf(value);
        } catch (IllegalArgumentException ex) {
            return switch (value) {
                case "CONNECTED" -> MonitorEvent.Type.CLIENT_CONNECTED;
                case "DISCONNECTED" -> MonitorEvent.Type.CLIENT_DISCONNECTED;
                case "MESSAGE_SENT" -> MonitorEvent.Type.MESSAGE_DELIVERED;
                case "ERROR" -> MonitorEvent.Type.CONNECTION_ERROR;
                default -> throw new IOException("Unknown CSV event type: " + value, ex);
            };
        }
    }

    private static String toCsvRow(MonitorEvent event) {
        return String.join(",",
                quote(event.timestamp().toString()),
                quote(event.type().name()),
                quote(event.clientId()),
                quote(event.remoteAddress()),
                Long.toString(event.payloadBytes()),
                quote(event.message()));
    }

    private static String quote(String value) {
        return "\"" + value.replace("\"", "\"\"") + "\"";
    }

    private static List<String> parseCsvRow(String row) throws IOException {
        List<String> fields = new ArrayList<>();
        StringBuilder field = new StringBuilder();
        boolean quoted = false;
        for (int i = 0; i < row.length(); i++) {
            char current = row.charAt(i);
            if (current == '"') {
                if (quoted && i + 1 < row.length() && row.charAt(i + 1) == '"') {
                    field.append('"');
                    i++;
                } else {
                    quoted = !quoted;
                }
            } else if (current == ',' && !quoted) {
                fields.add(field.toString());
                field.setLength(0);
            } else {
                field.append(current);
            }
        }
        if (quoted) {
            throw new IOException("Unterminated quoted CSV value");
        }
        fields.add(field.toString());
        return fields;
    }
}

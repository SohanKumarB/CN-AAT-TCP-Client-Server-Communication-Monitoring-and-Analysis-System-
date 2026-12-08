package edu.cnaat.monitoring;

import java.util.List;

public record MonitorSnapshot(
        boolean serverRunning,
        int listeningPort,
        long totalConnections,
        long messagesReceived,
        long messagesSent,
        long bytesReceived,
        long bytesSent,
        List<ClientSnapshot> clients,
        List<MonitorEvent> recentEvents) {

    public MonitorSnapshot {
        clients = List.copyOf(clients);
        recentEvents = List.copyOf(recentEvents);
    }

    public int activeClients() {
        return clients.size();
    }

    public long totalBytesTransferred() {
        return bytesReceived + bytesSent;
    }
}

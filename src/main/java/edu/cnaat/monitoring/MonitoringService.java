package edu.cnaat.monitoring;

import java.time.Instant;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class MonitoringService {
    private static final int MAX_RECENT_EVENTS = 500;

    private final Map<String, ClientSnapshot> clients = new LinkedHashMap<>();
    private final ArrayDeque<MonitorEvent> recentEvents = new ArrayDeque<>();
    private boolean serverRunning;
    private int listeningPort = -1;
    private long totalConnections;
    private long messagesReceived;
    private long messagesSent;
    private long bytesReceived;
    private long bytesSent;

    public synchronized MonitorEvent serverStarted(int port) {
        serverRunning = true;
        listeningPort = port;
        return addEvent(MonitorEvent.Type.SERVER_STARTED, "", "", 0,
                "Listening on port " + port);
    }

    public synchronized MonitorEvent serverStopped() {
        serverRunning = false;
        listeningPort = -1;
        return addEvent(MonitorEvent.Type.SERVER_STOPPED, "", "", 0, "Server stopped");
    }

    public synchronized MonitorEvent clientConnected(
            String clientId, String remoteAddress) {
        clients.put(clientId, new ClientSnapshot(
                clientId, remoteAddress, Instant.now(), 0, 0, 0, 0));
        totalConnections++;
        return addEvent(MonitorEvent.Type.CLIENT_CONNECTED, clientId, remoteAddress, 0,
                "Client connected");
    }

    public synchronized MonitorEvent clientDisconnected(
            String clientId, String remoteAddress) {
        clients.remove(clientId);
        return addEvent(MonitorEvent.Type.CLIENT_DISCONNECTED, clientId, remoteAddress, 0,
                "Client disconnected");
    }

    public synchronized MonitorEvent messageReceived(
            String clientId, String remoteAddress, long payloadBytes, String message) {
        ClientSnapshot current = clients.get(clientId);
        if (current != null) {
            clients.put(clientId, new ClientSnapshot(
                    current.clientId(), current.remoteAddress(), current.connectedAt(),
                    current.messagesReceived() + 1, current.messagesSent(),
                    current.bytesReceived() + payloadBytes, current.bytesSent()));
        }
        messagesReceived++;
        bytesReceived += payloadBytes;
        return addEvent(MonitorEvent.Type.MESSAGE_RECEIVED, clientId, remoteAddress,
                payloadBytes, message);
    }

    public synchronized MonitorEvent messageSent(
            String clientId, String remoteAddress, long payloadBytes, String message) {
        ClientSnapshot current = clients.get(clientId);
        if (current != null) {
            clients.put(clientId, new ClientSnapshot(
                    current.clientId(), current.remoteAddress(), current.connectedAt(),
                    current.messagesReceived(), current.messagesSent() + 1,
                    current.bytesReceived(), current.bytesSent() + payloadBytes));
        }
        messagesSent++;
        bytesSent += payloadBytes;
        return addEvent(MonitorEvent.Type.MESSAGE_DELIVERED, clientId, remoteAddress,
                payloadBytes, "Delivered: " + message);
    }

    public synchronized MonitorEvent messageBroadcast(
            String clientId, String remoteAddress, long payloadBytes, String message) {
        return addEvent(MonitorEvent.Type.MESSAGE_BROADCAST, clientId, remoteAddress,
                payloadBytes, "Broadcast: " + message);
    }

    public synchronized MonitorEvent error(
            String clientId, String remoteAddress, String message) {
        return addEvent(MonitorEvent.Type.CONNECTION_ERROR, clientId, remoteAddress, 0, message);
    }

    public synchronized MonitorSnapshot snapshot() {
        List<ClientSnapshot> clientCopies = new ArrayList<>(clients.values());
        List<MonitorEvent> eventCopies = new ArrayList<>(recentEvents);
        return new MonitorSnapshot(serverRunning, listeningPort, totalConnections,
                messagesReceived, messagesSent, bytesReceived, bytesSent,
                clientCopies, eventCopies);
    }

    private MonitorEvent addEvent(
            MonitorEvent.Type type,
            String clientId,
            String remoteAddress,
            long payloadBytes,
            String message) {
        MonitorEvent event = new MonitorEvent(
                Instant.now(), type, clientId, remoteAddress, payloadBytes, message);
        recentEvents.addFirst(event);
        while (recentEvents.size() > MAX_RECENT_EVENTS) {
            recentEvents.removeLast();
        }
        return event;
    }
}

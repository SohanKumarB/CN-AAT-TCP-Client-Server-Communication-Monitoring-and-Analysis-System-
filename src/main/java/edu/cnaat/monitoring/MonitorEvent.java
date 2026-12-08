package edu.cnaat.monitoring;

import java.time.Instant;

public record MonitorEvent(
        Instant timestamp,
        Type type,
        String clientId,
        String remoteAddress,
        long payloadBytes,
        String message) {

    public enum Type {
        SERVER_STARTED,
        SERVER_STOPPED,
        CLIENT_CONNECTED,
        CLIENT_DISCONNECTED,
        MESSAGE_RECEIVED,
        MESSAGE_BROADCAST,
        MESSAGE_DELIVERED,
        CONNECTION_ERROR
    }
}

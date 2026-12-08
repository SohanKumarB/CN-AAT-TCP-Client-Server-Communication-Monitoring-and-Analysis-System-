package edu.cnaat.monitoring;

import java.time.Instant;

public record ClientSnapshot(
        String clientId,
        String remoteAddress,
        Instant connectedAt,
        long messagesReceived,
        long messagesSent,
        long bytesReceived,
        long bytesSent) {

    public long totalBytes() {
        return bytesReceived + bytesSent;
    }
}

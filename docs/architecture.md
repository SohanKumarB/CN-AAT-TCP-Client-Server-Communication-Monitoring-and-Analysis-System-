# Architecture and data flow

## Architecture

The server process owns the listening TCP socket, a worker per accepted client, the
thread-safe monitoring service, CSV event logger, and Swing dashboard. Each client
uses its own TCP socket and Swing client window. No simulated connections or packet
capture are involved.

```mermaid
flowchart LR
    A[Client window A] <-->|TCP / UTF-8 lines| S[Multi-client TCP server]
    B[Client window B] <-->|TCP / UTF-8 lines| S
    S -->|connection and message events| M[Monitoring service]
    M -->|immutable snapshots| D[Swing dashboard]
    S -->|CSV event records| L[(logs/communication.csv)]
    L -->|historical records and export| D
```

## Data flow

1. The dashboard binds the configured port (all local interfaces) and starts a
   dedicated accept thread.
2. Each accepted socket receives a unique process-local ID and is served by an
   independent worker. A welcome frame identifies that connection.
3. A client sends `TEXT<TAB>message<newline>`. Messages are UTF-8 and single-line.
4. The worker counts the UTF-8 bytes of the message text, records the receive event,
   then broadcasts `MESSAGE<TAB>sender-id<TAB>message` to each currently connected
   client, including the sender.
5. Each successful recipient delivery increments that recipient's sent count and
   the global delivered-message/payload totals.
6. The dashboard polls immutable monitoring snapshots on a Swing timer and updates
   its tables and chart on the event-dispatch thread.
7. Connection, disconnection, message, server lifecycle, and error events are
   appended to the CSV file.

## Sequence

```mermaid
sequenceDiagram
    participant C1 as Client A
    participant S as TCP server
    participant M as Monitoring service
    participant C2 as Client B
    participant D as Swing dashboard
    C1->>S: TCP connect
    S->>M: connected(client ID, endpoint)
    S-->>C1: WELCOME frame
    C2->>S: TCP connect
    S->>M: connected(client ID, endpoint)
    C2-->>C2: WELCOME frame
    C1->>S: TEXT frame + message
    S->>M: received(message bytes)
    S-->>C1: MESSAGE broadcast
    S-->>C2: MESSAGE broadcast
    S->>M: delivered(message bytes per recipient)
    D->>M: request snapshot
    M-->>D: counters, active clients, recent events
```

## Core class relationships

```mermaid
classDiagram
    class ServerMain
    class ClientMain
    class ServerDashboard
    class ClientWindow
    class TcpServer
    class TcpChatClient
    class MonitoringService
    class CsvEventLogger
    class MonitorEvent
    class MonitorSnapshot
    ServerMain --> ServerDashboard
    ServerMain --> TcpServer
    ServerMain --> MonitoringService
    ServerMain --> CsvEventLogger
    ServerDashboard --> MonitoringService
    ServerDashboard --> CsvEventLogger
    TcpServer --> MonitoringService
    TcpServer --> CsvEventLogger
    ClientMain --> ClientWindow
    ClientWindow --> TcpChatClient
    MonitoringService --> MonitorEvent
    MonitoringService --> MonitorSnapshot
```

## Measurement boundary

Byte counters measure UTF-8 message-body bytes at the application layer. The
`TEXT`/`MESSAGE` envelope, line delimiter, TCP/IP headers, retransmissions, and
other traffic on the network interface are not included. The graph shows cumulative
received and delivered application payload for the current server process.

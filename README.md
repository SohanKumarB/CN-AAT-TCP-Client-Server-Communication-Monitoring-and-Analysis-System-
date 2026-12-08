# TCP Client-Server Communication Monitoring and Analysis System

A Java 17 and Swing Computer Networks project using real TCP sockets. The server
accepts multiple clients concurrently, assigns each a connection ID, broadcasts
messages to all connected clients, reports connection and communication activity
in a live dashboard, and records timestamped events in CSV.

## Architecture at a glance

```text
Swing TCP clients ⇄ TCP sockets ⇄ concurrent server workers
                                   ├── thread-safe monitoring counters/events
                                   ├── real-time Swing dashboard
                                   └── logs/communication.csv
```

The server binds to all local interfaces so it can accept LAN connections. Each
connection is handled independently. The GUI reads monitor snapshots on Swing's
event-dispatch thread; socket work runs on background threads.

See [docs/architecture.md](docs/architecture.md) for architecture, data flow,
sequence, and class diagrams. See [docs/test-cases.md](docs/test-cases.md) for
the test matrix and expected observations.

## Folder structure

```text
cnAAT/
├── README.md
├── build.bat
├── run-server.bat
├── run-client.bat
├── test.bat
├── docs/
│   ├── architecture.md
│   └── test-cases.md
└── src/
    ├── main/java/edu/cnaat/
    │   ├── app/       ServerMain.java, ClientMain.java
    │   ├── client/    TcpChatClient.java
    │   ├── logging/   CsvEventLogger.java
    │   ├── monitoring/MonitorEvent.java, ClientSnapshot.java,
    │   │              MonitorSnapshot.java, MonitoringService.java
    │   ├── server/    TcpServer.java
    │   └── ui/        ServerDashboard.java, ClientWindow.java,
    │                  DashboardTheme.java, TrafficChartPanel.java
    └── test/java/edu/cnaat/ServerIntegrationTest.java
```

## Module responsibilities and source files

| File | Role |
| --- | --- |
| `app/ServerMain.java` | Creates the monitor, CSV logger and server; opens the dashboard |
| `app/ClientMain.java` | Launches a standalone client window |
| `server/TcpServer.java` | Listens on TCP, assigns IDs, handles client sockets and broadcasts frames |
| `client/TcpChatClient.java` | Connects, sends one-line UTF-8 messages and reads server frames |
| `monitoring/MonitoringService.java` | Synchronized connection records, message/byte counters and bounded event history |
| `monitoring/MonitorEvent.java` | Immutable timestamped event record used by the dashboard and CSV |
| `monitoring/ClientSnapshot.java` | Immutable per-connection counters and endpoint details |
| `monitoring/MonitorSnapshot.java` | Immutable dashboard view of counters, clients and recent events |
| `logging/CsvEventLogger.java` | Appends, reads and exports escaped UTF-8 CSV records |
| `ui/ServerDashboard.java` | Server controls, metric strip, client/activity tables, chart and CSV history |
| `ui/ClientWindow.java` | Host/port connection controls, message transcript and composer |
| `ui/DashboardTheme.java` | Shared Swing colours, table/input/button styling |
| `ui/TrafficChartPanel.java` | Custom chart of actual cumulative received/delivered payload bytes |
| `test/ServerIntegrationTest.java` | Real two-client loopback test and CSV/counter assertions |

## Requirements

- JDK 17 or newer (`javac` and `java` available on `PATH`)
- Windows 10/11 scripts are supplied; source also compiles with a standard Java 17
  compiler on other platforms
- No third-party libraries, database, or build tool required

The included scripts compile with `javac --release 17`. On Windows, open a terminal
in this directory:

```bat
build.bat
test.bat
```

## Run the server and clients

1. Run `run-server.bat`. The server dashboard opens with port `5000` prefilled.
2. Click **Start server**. The server listens on all local interfaces; the dashboard
   changes to a listening state.
3. Run `run-client.bat` once per client window.
4. For same-computer tests, connect each client to `127.0.0.1` and port `5000`.
5. For two laptops on the same Wi-Fi/LAN:
   - Start the server on one laptop.
   - On that laptop, use `ipconfig` and note its active Wi-Fi/Ethernet IPv4 address.
   - Allow inbound TCP traffic on the selected port in Windows Defender Firewall
     (for example, on a private/trusted LAN profile).
   - On the other laptop, run `run-client.bat` and connect to that IPv4 address and
     port. Do not use `127.0.0.1` from the remote laptop; that refers to itself.
   - Ensure the Wi-Fi network does not enable client/AP isolation.
6. Send text from either client. Every connected client, including the sender, sees
   the server-broadcast message. Check the counts and recent events in the server
   dashboard.
7. Use **History** to view the persisted CSV events or **Export CSV** to save a copy.

Generated records are written to `logs/communication.csv` relative to the directory
from which the server is launched. The server creates the directory when the first
event is recorded.

## Protocol and measurement scope

The simple academic protocol is UTF-8 newline-delimited text:

```text
Client → server: TEXT<TAB>message<newline>
Server → client: WELCOME<TAB>client-id<TAB>text<newline>
Server → clients: MESSAGE<TAB>sender-id<TAB>message<newline>
```

Messages are single-line; the client UI sends plain text. Tabs in message bodies are
preserved. Payload byte counters use `message.getBytes(UTF_8).length`: one inbound
message counts once, and each successful broadcast delivery counts once per
recipient. Protocol framing bytes and TCP/IP headers are not counted. This is
application-level communication monitoring, **not raw packet capture**.

CSV columns: `timestamp,type,client_id,remote_address,payload_bytes,message`.
Values are quoted and embedded quotes escaped. The server records successful
connections/disconnections, received and delivered messages, lifecycle events, and
socket or logging errors.

## Automated and manual testing

Run `test.bat`. The test uses two real local TCP connections and verifies:

- unique welcome IDs and simultaneous active clients;
- both clients receive each broadcast;
- tab and multibyte UTF-8 message content survives framing;
- exact received bytes (11) and delivered bytes (22) for its known sample;
- disconnect detection and CSV history readback.

The manual scenarios and expected dashboard changes are in
[docs/test-cases.md](docs/test-cases.md).

## Dashboard and screenshots

The server dashboard is the actual running Swing UI, not a mockup. To capture a
demonstration screenshot, start the server and at least two clients, exchange
several messages, then use Windows Snipping Tool (`Win`+`Shift`+`S`) to capture the
dashboard with the live client and activity tables visible. Capture the client
transcripts separately if needed. No screenshots are checked into the project.

## Troubleshooting

- **Address already in use:** choose another port in the server dashboard and use
  the same port in clients.
- **Connection refused:** confirm the server is listening, host and port match, and
  the client uses the server laptop's LAN IPv4 address rather than its own
  `127.0.0.1`.
- **LAN connection times out:** verify Windows Firewall allows inbound TCP on that
  port, both computers are on a reachable private network, and access-point/client
  isolation is off.
- **`javac` not found:** install a JDK (not only a JRE), then open a new terminal
  whose `PATH` includes the JDK `bin` folder.
- **CSV write error:** ensure the process can write to the project `logs` folder;
  errors are printed to the console and surfaced in recent dashboard activity.

This demonstration protocol has no authentication or encryption and is intended
for trusted local lab networks only. Do not expose it directly to the public
internet.

# Test cases and expected results

`test.bat` runs the automated loopback integration test without external libraries.
It opens ephemeral local TCP ports, connects five real sockets simultaneously,
broadcasts between clients, checks exact message-body byte totals, verifies continued
communication after a disconnect, and reads the resulting CSV.

| Case | Action | Expected result |
| --- | --- | --- |
| Start server | Start on an unused port | Dashboard shows listening state and the selected port |
| One client | Connect to `127.0.0.1:<port>` | Client receives a welcome frame; active count becomes 1 |
| Multiple clients | Connect at least five clients | Each gets a unique ID; all remain independently usable |
| Message exchange | Send text from one client | Server receives it and broadcasts it to all connected clients |
| Dashboard counters | Send messages and wait for refresh | Received/delivered counts and payload bytes update |
| Payload byte accuracy | Send ASCII and multibyte UTF-8 text | Counts equal `message.getBytes(UTF_8).length` per receive/delivery |
| Graceful disconnect | Use the client Disconnect button while peers remain connected | Server logs disconnection, active count decreases, and remaining clients continue communicating |
| Unexpected disconnect | Close a client window or terminate its process | Worker observes socket closure and removes the active client |
| CSV history | Generate events, then use History or Export CSV | Timestamped events appear in the history table/exported CSV |
| Invalid port | Enter a non-numeric or out-of-range port | Clear validation message; server remains stopped |
| LAN client | Connect from another computer on the same LAN | Works when the server port is allowed through the host firewall |

The dashboard's sample chart uses only the monitor's measured cumulative payload
counters; it does not fabricate traffic. LAN availability depends on host firewall
rules and network isolation settings and should be tested on the intended network.

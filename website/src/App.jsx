import { useEffect, useMemo, useState } from "react";
import {
  Activity,
  ArrowDown,
  ArrowRight,
  ArrowUpRight,
  Cable,
  Check,
  ChevronRight,
  Code2,
  FileClock,
  FileText,
  Image,
  Layers3,
  Menu,
  MessageSquareText,
  Network,
  Server,
  ShieldAlert,
  Waypoints,
  X,
} from "lucide-react";

const REPOSITORY =
  "https://github.com/SohanKumarB/CN-AAT-TCP-Client-Server-Communication-Monitoring-and-Analysis-System-";

const demoClients = [
  {
    id: "client-1",
    endpoint: "127.0.0.1:56012",
    connected: "19:34:12",
    received: 1,
    delivered: 3,
    payload: 19,
  },
  {
    id: "client-2",
    endpoint: "127.0.0.1:56018",
    connected: "19:36:08",
    received: 1,
    delivered: 3,
    payload: 12,
  },
  {
    id: "client-3",
    endpoint: "127.0.0.1:56024",
    connected: "19:38:41",
    received: 1,
    delivered: 3,
    payload: 15,
  },
];

const demoEvents = [
  { time: "19:42:11", type: "MESSAGE_DELIVERED", client: "client-3", bytes: "19 B" },
  { time: "19:42:11", type: "MESSAGE_DELIVERED", client: "client-2", bytes: "19 B" },
  { time: "19:42:11", type: "MESSAGE_DELIVERED", client: "client-1", bytes: "19 B" },
  { time: "19:42:11", type: "MESSAGE_BROADCAST", client: "client-1", bytes: "19 B" },
  { time: "19:42:11", type: "MESSAGE_RECEIVED", client: "client-1", bytes: "19 B" },
  { time: "19:38:41", type: "CLIENT_CONNECTED", client: "client-3", bytes: "—" },
];

const documentation = [
  {
    id: "abstract",
    title: "Abstract",
    icon: FileText,
    content: (
      <>
        <p>
          The TCP Client-Server Communication Monitoring and Analysis System is
          a Java 17 desktop project for observing text communication over real
          TCP sockets. A Swing dashboard reports connected clients, message
          delivery, application payload bytes and timestamped events while a
          separate Swing client can send and receive messages.
        </p>
        <p>
          Each accepted socket is handled independently. The server broadcasts
          a received message to the connections currently registered, including
          its sender, and appends monitoring events to a CSV log.
        </p>
      </>
    ),
  },
  {
    id: "problem",
    title: "Problem statement",
    icon: Activity,
    content: (
      <p>
        A basic socket exchange can pass text without making the server’s
        activity easy to inspect. This project brings connection state,
        message flow and application-level byte counts into one desktop
        monitor, so a student can follow what happens as TCP clients join,
        communicate and disconnect.
      </p>
    ),
  },
  {
    id: "objectives",
    title: "Objectives",
    icon: Check,
    content: (
      <ul>
        <li>Accept TCP clients and handle each connection on a worker thread.</li>
        <li>Assign connection IDs and broadcast UTF-8 messages to connected clients.</li>
        <li>Track active connections, message counts and payload bytes in a Swing dashboard.</li>
        <li>Record timestamped server, client, message and error events as CSV.</li>
        <li>Keep the client interface and the server monitor as separate desktop windows.</li>
      </ul>
    ),
  },
  {
    id: "requirements",
    title: "System requirements",
    icon: Code2,
    content: (
      <>
        <ul>
          <li>JDK 17 or newer, with `javac` and `java` available on PATH.</li>
          <li>Windows batch scripts are included for building, running and testing.</li>
          <li>TCP port 5000 is the default; the dashboard lets the operator choose another port.</li>
          <li>Local clients can use `127.0.0.1`; LAN clients use the server computer’s reachable IPv4 address.</li>
          <li>No third-party Java libraries or database are required by the source project.</li>
        </ul>
        <p>
          For LAN use, the host firewall must allow inbound traffic on the chosen
          port and the Wi-Fi network must permit client-to-client communication.
        </p>
      </>
    ),
  },
  {
    id: "modules",
    title: "Modules",
    icon: Layers3,
    content: (
      <ul>
        <li><strong>TCP server:</strong> listens for sockets, assigns IDs and runs client handlers.</li>
        <li><strong>TCP client:</strong> connects to a host and port, sends UTF-8 lines and reads broadcasts.</li>
        <li><strong>Monitoring service:</strong> keeps synchronized counters, client snapshots and recent events.</li>
        <li><strong>Swing dashboard:</strong> shows metrics, connected clients, network activity and cumulative payload.</li>
        <li><strong>CSV event logger:</strong> appends, reads and exports timestamped event records.</li>
      </ul>
    ),
  },
  {
    id: "working",
    title: "Working process",
    icon: Waypoints,
    content: (
      <ol>
        <li>The server binds the configured port and starts a dedicated accept loop.</li>
        <li>Each accepted socket receives a unique connection ID and a communication handler.</li>
        <li>A client sends `TEXT` followed by a tab and its single-line message.</li>
        <li>The server counts the message’s UTF-8 payload bytes and broadcasts a `MESSAGE` frame.</li>
        <li>Successful deliveries update recipient and total counters; connection and message events are logged.</li>
        <li>The dashboard refreshes its Swing components from thread-safe monitoring snapshots.</li>
      </ol>
    ),
  },
  {
    id: "testing",
    title: "Testing",
    icon: FileClock,
    content: (
      <>
        <p>
          `test.bat` compiles the Java 17 sources and runs a loopback integration
          test. The test source exercises two real TCP sockets, broadcast to
          sender and recipient, tab and UTF-8 message content, byte counters,
          disconnect monitoring, CSV readback and the Java client transport.
        </p>
        <p className="doc-notice">
          The current test also checks for the legacy event name `DISCONNECTED`,
          while the server’s event enum is `CLIENT_DISCONNECTED`. Align that
          assertion before treating the test run as passing.
        </p>
      </>
    ),
  },
  {
    id: "limitations",
    title: "Limitations",
    icon: ShieldAlert,
    content: (
      <ul>
        <li>The line protocol carries single-line UTF-8 text, not binary messages.</li>
        <li>Byte counters measure message-body payload, not TCP/IP headers or total wire traffic.</li>
        <li>The protocol has no authentication or encryption and is intended for trusted lab networks.</li>
        <li>LAN reachability depends on local firewall and access-point settings.</li>
      </ul>
    ),
  },
  {
    id: "future",
    title: "Future enhancements",
    icon: ArrowUpRight,
    content: (
      <ul>
        <li>Add authentication and encrypted transport for networks beyond a trusted lab.</li>
        <li>Support structured message framing and configurable connection limits.</li>
        <li>Provide log filtering, date ranges and richer CSV export options.</li>
        <li>Add automated tests for larger client groups and unexpected disconnects.</li>
      </ul>
    ),
  },
];

const screenshotFiles = import.meta.glob(
  "./assets/screenshots/*.{png,jpg,jpeg,webp}",
  { eager: true, query: "?url", import: "default" },
);

const screenshotSlots = [
  {
    filename: "server-dashboard.png",
    title: "Server dashboard",
    description: "Start the server and show its live monitoring window.",
  },
  {
    filename: "client-window.png",
    title: "TCP client window",
    description: "Show the client transcript and its connection controls.",
  },
  {
    filename: "traffic-chart.png",
    title: "Payload and activity",
    description: "Capture the graph, connected clients and event history.",
  },
];

function SectionHeading({ title, description, className = "" }) {
  return (
    <div className={`section-heading ${className}`}>
      <h2>{title}</h2>
      {description && <p>{description}</p>}
    </div>
  );
}

function TcpArtwork() {
  return (
    <div className="tcp-artwork" aria-hidden="true">
      <svg viewBox="0 0 900 700" role="presentation" focusable="false">
        <defs>
          <filter id="network-shadow" x="-.2" y="-.2" width="1.5" height="1.6">
            <feGaussianBlur in="SourceAlpha" stdDeviation="11" /><feOffset dy="12" />
            <feComponentTransfer><feFuncA type="linear" slope=".18" /></feComponentTransfer>
            <feMerge><feMergeNode /><feMergeNode in="SourceGraphic" /></feMerge>
          </filter>
          <marker id="network-arrow" markerWidth="12" markerHeight="12" refX="10" refY="6" orient="auto">
            <path d="M1 1 L10 6 L1 11" className="network-arrowhead" />
          </marker>
        </defs>
        <g className="network-links">
          <path d="M244 190 C292 190 300 285 350 305" markerEnd="url(#network-arrow)" />
          <path d="M244 350 C285 350 310 355 350 355" markerEnd="url(#network-arrow)" />
          <path d="M244 510 C292 510 300 425 350 405" markerEnd="url(#network-arrow)" />
          <path d="M605 355 C628 355 646 355 670 355" markerEnd="url(#network-arrow)" />
        </g>
        <g className="flow-packets">
          <circle className="flow-packet packet-one" cx="294" cy="245" r="10" />
          <circle className="flow-packet packet-two" cx="303" cy="350" r="8" />
          <circle className="flow-packet packet-three" cx="294" cy="455" r="10" />
          <circle className="flow-packet packet-four" cx="640" cy="355" r="9" />
        </g>
        <g className="network-client" filter="url(#network-shadow)">
          <rect x="54" y="145" width="190" height="90" rx="18" />
          <circle className="client-status" cx="83" cy="176" r="10" />
          <path className="client-glyph" d="M75 199h16m-8-7 7 7-7 7" />
          <text x="108" y="180" className="network-label">TCP CLIENT A</text>
          <text x="108" y="205" className="network-detail">Socket connected</text>
        </g>
        <g className="network-client" filter="url(#network-shadow)">
          <rect x="54" y="305" width="190" height="90" rx="18" />
          <circle className="client-status" cx="83" cy="336" r="10" />
          <path className="client-glyph" d="M75 359h16m-8-7 7 7-7 7" />
          <text x="108" y="340" className="network-label">TCP CLIENT B</text>
          <text x="108" y="365" className="network-detail">Message sender</text>
        </g>
        <g className="network-client" filter="url(#network-shadow)">
          <rect x="54" y="465" width="190" height="90" rx="18" />
          <circle className="client-status" cx="83" cy="496" r="10" />
          <path className="client-glyph" d="M75 519h16m-8-7 7 7-7 7" />
          <text x="108" y="500" className="network-label">TCP CLIENT C</text>
          <text x="108" y="525" className="network-detail">Message recipient</text>
        </g>
        <g className="network-server" filter="url(#network-shadow)">
          <rect className="server-shell" x="350" y="220" width="255" height="270" rx="26" />
          <rect className="server-header" x="370" y="241" width="215" height="53" rx="12" />
          <circle className="server-status" cx="394" cy="267" r="7" />
          <text x="412" y="273" className="server-title">TCP SERVER</text>
          <rect className="server-slot" x="370" y="313" width="215" height="46" rx="10" />
          <rect className="server-slot" x="370" y="370" width="215" height="46" rx="10" />
          <rect className="server-slot" x="370" y="427" width="215" height="42" rx="10" />
          <circle className="server-led" cx="391" cy="336" r="6" />
          <circle className="server-led" cx="391" cy="393" r="6" />
          <circle className="server-led" cx="391" cy="448" r="6" />
          <text x="409" y="342" className="server-operation">Accept connections</text>
          <text x="409" y="399" className="server-operation">Broadcast messages</text>
          <text x="409" y="454" className="server-operation">Track activity</text>
        </g>
        <g className="network-monitor" filter="url(#network-shadow)">
          <rect className="monitor-card" x="670" y="245" width="190" height="230" rx="18" />
          <path className="monitor-heading" d="M688 245h154a18 18 0 0 1 18 18v30H670v-30a18 18 0 0 1 18-18z" />
          <text x="689" y="277" className="monitor-title">SERVER MONITOR</text>
          <path className="monitor-grid" d="M690 322h150M690 348h150M690 374h150M690 400h150" />
          <path className="monitor-chart" d="M692 385l34-15 28 8 30-29 26 10 29-34" />
          <circle className="monitor-point" cx="839" cy="325" r="6" />
          <text x="690" y="436" className="monitor-log">Events · CSV log</text>
          <text x="690" y="457" className="monitor-log-secondary">Receive · broadcast · deliver</text>
        </g>
      </svg>
      <span className="art-caption art-caption-top">TCP system architecture</span>
      <span className="art-caption art-caption-bottom">TCP message flow</span>
    </div>
  );
}

function DemoChart() {
  return (
    <div className="chart-wrap" data-ui="true">
      <div className="chart-legend">
        <span><i className="legend-received" />Received</span>
        <span><i className="legend-delivered" />Delivered</span>
        <span className="chart-note">Cumulative payload · DEMO DATA</span>
      </div>
      <svg
        className="payload-chart"
        viewBox="0 0 640 190"
        role="img"
        aria-label="Illustrative cumulative payload chart: 46 bytes received and 138 bytes delivered"
      >
        <g className="chart-grid">
          <line x1="52" y1="20" x2="620" y2="20" />
          <line x1="52" y1="65" x2="620" y2="65" />
          <line x1="52" y1="110" x2="620" y2="110" />
          <line x1="52" y1="155" x2="620" y2="155" />
        </g>
        <g className="chart-axis-labels">
          <text x="0" y="24">150 B</text>
          <text x="0" y="69">100 B</text>
          <text x="8" y="114">50 B</text>
          <text x="24" y="159">0 B</text>
          <text x="52" y="182">19:39</text>
          <text x="550" y="182">19:42</text>
        </g>
        <polyline
          className="chart-line chart-line-delivered"
          points="52,155 133,141 214,128 295,109 376,88 457,65 538,42 620,31"
        />
        <polyline
          className="chart-line chart-line-received"
          points="52,155 133,150 214,145 295,138 376,132 457,126 538,121 620,114"
        />
        <circle className="chart-dot-delivered" cx="620" cy="31" r="4" />
        <circle className="chart-dot-received" cx="620" cy="114" r="4" />
      </svg>
    </div>
  );
}

function ScreenshotSlot({ slot }) {
  const imagePath = `./assets/screenshots/${slot.filename}`;
  const imageUrl = screenshotFiles[imagePath];

  return (
    <figure className={`screenshot-slot ${imageUrl ? "has-screenshot" : ""}`}>
      {imageUrl ? (
        <img src={imageUrl} alt={slot.title} loading="lazy" />
      ) : (
        <div className="screenshot-placeholder">
          <Image size={26} strokeWidth={1.5} aria-hidden="true" />
          <strong>{slot.title}</strong>
          <span>Real screenshot slot</span>
          <small>Add <code>{slot.filename}</code> to <code>src/assets/screenshots/</code></small>
        </div>
      )}
      <figcaption>{slot.description}</figcaption>
    </figure>
  );
}

function App() {
  const [sender, setSender] = useState("client-1");
  const [message, setMessage] = useState("Hello from client-1");
  const [selectedClient, setSelectedClient] = useState("client-1");
  const [selectedDoc, setSelectedDoc] = useState("abstract");
  const [menuOpen, setMenuOpen] = useState(false);
  const activeDoc = useMemo(
    () => documentation.find((item) => item.id === selectedDoc) ?? documentation[0],
    [selectedDoc],
  );
  const payloadBytes = new TextEncoder().encode(message).length;

  useEffect(() => {
    const reduceMotion = window.matchMedia("(prefers-reduced-motion: reduce)").matches;
    if (reduceMotion || !("IntersectionObserver" in window)) {
      return undefined;
    }

    document.documentElement.classList.add("motion-ready");
    const observer = new IntersectionObserver(
      (entries) => {
        entries.forEach((entry) => {
          if (entry.isIntersecting) {
            entry.target.classList.add("is-visible");
            observer.unobserve(entry.target);
          }
        });
      },
      { threshold: 0.12 },
    );
    document.querySelectorAll(".reveal").forEach((element) => observer.observe(element));

    return () => {
      observer.disconnect();
      document.documentElement.classList.remove("motion-ready");
    };
  }, []);

  return (
    <>
      <a className="skip-link" href="#main">Skip to content</a>
      <header className="site-header page-frame">
        <a className="wordmark" href="#top" aria-label="TCP Monitor home">
          <span className="wordmark-mark"><Cable size={17} /></span>
          <span>TCP Monitor</span>
        </a>
        <nav className={`site-nav${menuOpen ? " is-open" : ""}`} id="main-navigation" aria-label="Main navigation">
          <a href="#overview" onClick={() => setMenuOpen(false)}>Overview</a>
          <a href="#architecture" onClick={() => setMenuOpen(false)}>Architecture</a>
          <a href="#demo" onClick={() => setMenuOpen(false)}>Live Demo</a>
          <a href="#screenshots" onClick={() => setMenuOpen(false)}>Screenshots</a>
          <a href="#documentation" onClick={() => setMenuOpen(false)}>Documentation</a>
        </nav>
        <a className="header-link" href={REPOSITORY} target="_blank" rel="noreferrer">
          GitHub <ArrowUpRight size={15} aria-hidden="true" />
        </a>
        <button className="menu-toggle" type="button" aria-label={menuOpen ? "Close navigation" : "Open navigation"} aria-expanded={menuOpen} aria-controls="main-navigation" onClick={() => setMenuOpen((open) => !open)}>
          {menuOpen ? <X size={20} aria-hidden="true" /> : <Menu size={20} aria-hidden="true" />}
        </button>
      </header>

      <main id="main">
        <section className="hero" id="top">
          <div className="hero-copy">
            <h1>TCP,<br />Connected.</h1>
            <p className="hero-summary">
              A Java 17 TCP client-server monitor that makes connections,
              messages and server activity easier to see.
            </p>
            <div className="hero-actions">
              <a className="button button-primary" href="#overview">
                Explore Project <ArrowRight size={17} aria-hidden="true" />
              </a>
            </div>
            <p className="hero-project-name">
              TCP Client-Server Communication Monitoring and Analysis System
            </p>
          </div>
          <div className="hero-art reveal">
            <TcpArtwork />
          </div>
          <a className="hero-scroll" href="#overview">
            Discover the project <ArrowDown size={15} aria-hidden="true" />
          </a>
        </section>

        <section className="overview section-block page-frame" id="overview">
          <SectionHeading
            title="A socket is only the start."
            description="This project makes the connection and the message path visible to the person running the server."
          />
          <div className="overview-columns">
            <article className="overview-copy reveal">
              <h3>The problem</h3>
              <p>
                A bare TCP connection gives you a byte stream, not a clear view
                of who connected, which client sent a message, or how much
                application payload was delivered.
              </p>
            </article>
            <div className="overview-objectives reveal">
              <h3>What the project does</h3>
              <ul className="arrow-list">
                <li><Check size={17} /> Handles connections with independent server workers.</li>
                <li><Check size={17} /> Gives every accepted connection a client ID.</li>
                <li><Check size={17} /> Broadcasts each message to connected clients, sender included.</li>
                <li><Check size={17} /> Tracks payload counts and saves timestamped events to CSV.</li>
              </ul>
            </div>
          </div>
          <div className="stack-strip reveal">
            <span>Built with</span>
            <strong>Java 17</strong>
            <strong>Java Socket API</strong>
            <strong>Swing</strong>
            <strong>ExecutorService</strong>
            <strong>CSV logging</strong>
          </div>
        </section>

        <section className="demo-section section-block" id="demo">
          <div className="page-frame">
            <SectionHeading
              title="Inside the monitor"
              description="A browser-built preview of the Java dashboard’s metrics, client table, cumulative payload graph and recent events."
            />
            <div className="demo-disclaimer">
              <span className="demo-dot" aria-hidden="true" />
              <p><strong>DEMO DATA</strong> · Illustrative snapshot only. This page does not connect to the Java server or represent live traffic.</p>
            </div>
            <div className="monitor-window">
              <div className="monitor-topbar">
                <div className="monitor-brand"><span className="monitor-mark"><Activity size={15} /></span><strong>TCP Monitor</strong><span>Server dashboard preview</span></div>
                <div className="monitor-port"><span className="monitor-state" /> Listening · demo · :5000</div>
              </div>

              <div className="metric-strip" data-ui="true">
                <div><span>Active clients</span><strong>3</strong></div>
                <div><span>Total connections</span><strong>3</strong></div>
                <div><span>Messages received</span><strong>3</strong></div>
                <div><span>Messages delivered</span><strong>9</strong></div>
                <div><span>Bytes received</span><strong>46 <small>B</small></strong></div>
                <div><span>Bytes delivered</span><strong>138 <small>B</small></strong></div>
              </div>

              <div className="monitor-content">
                <section className="monitor-panel chart-panel">
                  <div className="panel-title-row">
                    <div><h3>Cumulative payload</h3><p>Message body · UTF-8 bytes</p></div>
                    <span className="sample-label">ILLUSTRATIVE</span>
                  </div>
                  <DemoChart />
                </section>
                <section className="monitor-panel activity-panel">
                  <div className="panel-title-row">
                    <div><h3>Recent activity</h3><p>Example event sequence</p></div>
                    <FileClock size={17} aria-hidden="true" />
                  </div>
                  <ol className="activity-list">
                    {demoEvents.slice(0, 5).map((event, index) => (
                      <li key={`${event.time}-${event.type}-${event.client}-${index}`}>
                        <time>{event.time}</time>
                        <span className="activity-event">{event.type.replaceAll("_", " ")}</span>
                        <span className="activity-client">{event.client}</span>
                        <span className="activity-bytes">{event.bytes}</span>
                      </li>
                    ))}
                  </ol>
                </section>
              </div>

              <section className="monitor-panel clients-panel">
                <div className="panel-title-row">
                  <div><h3>Connected clients</h3><p>Three illustrative rows · select one to inspect</p></div>
                  <span className="sample-label">STATIC SAMPLE</span>
                </div>
                <div className="table-scroll">
                  <table className="client-table">
                    <thead>
                      <tr>
                        <th>Client ID</th><th>Remote endpoint</th><th>Connected</th>
                        <th>Messages in</th><th>Delivered</th><th>Payload</th>
                      </tr>
                    </thead>
                    <tbody>
                      {demoClients.map((client) => (
                        <tr
                          key={client.id}
                          className={selectedClient === client.id ? "selected-row" : ""}
                          onClick={() => setSelectedClient(client.id)}
                        >
                          <td>
                            <button
                              className="client-id-button"
                              type="button"
                              aria-pressed={selectedClient === client.id}
                              onClick={() => setSelectedClient(client.id)}
                            >
                              <span className="client-state" />{client.id}
                            </button>
                          </td>
                          <td>{client.endpoint}</td>
                          <td>{client.connected}</td>
                          <td>{client.received}</td>
                          <td>{client.delivered}</td>
                          <td>{client.payload} B</td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
                <p className="selected-client-note">
                  Selected sample: <strong>{selectedClient}</strong> · connection and counters are illustrative, not live.
                </p>
              </section>
            </div>

            <div className="demo-footnote">
              <span>Payload accounting</span>
              <p>These sample messages contain 19 B, 12 B and 15 B: 46 B received in total. With three recipients per message, delivered payload totals 138 B.</p>
            </div>
          </div>
        </section>

        <section className="protocol-section section-block page-frame" id="protocol">
          <div className="protocol-heading reveal">
            <SectionHeading
              title="Follow one message."
              description="Explore the line format used in the Java project. This protocol preview formats text only; it never opens a socket."
            />
            <div className="protocol-explainer">
              <p>Client to server</p>
              <code>TEXT&lt;TAB&gt;message</code>
              <ArrowDown size={17} aria-hidden="true" />
              <p>Server to every connected client</p>
              <code>MESSAGE&lt;TAB&gt;sender-id&lt;TAB&gt;message</code>
            </div>
          </div>
          <div className="protocol-tool reveal">
            <div className="protocol-controls">
              <label htmlFor="sender-select">Sender</label>
              <select id="sender-select" value={sender} onChange={(event) => setSender(event.target.value)}>
                {demoClients.map((client) => <option key={client.id} value={client.id}>{client.id}</option>)}
              </select>
              <label htmlFor="message-input">Message text</label>
              <input
                id="message-input"
                type="text"
                maxLength={140}
                value={message}
                onChange={(event) => setMessage(event.target.value)}
                placeholder="Type a single-line message"
              />
              <span className="byte-count">UTF-8 payload: {payloadBytes} B</span>
            </div>
            <div className="protocol-output" aria-live="polite">
              <div className="frame-output">
                <span>Client frame</span>
                <code><b>TEXT</b><i>TAB</i>{message || "message"}</code>
              </div>
              <div className="output-connector" aria-hidden="true"><ArrowRight size={18} /></div>
              <div className="broadcast-outputs">
                <span>Illustrative broadcast frames · no network activity</span>
                {demoClients.map((client) => (
                  <code key={client.id} className={client.id === sender ? "sender-output" : ""}>
                    <b>MESSAGE</b><i>TAB</i>{sender}<i>TAB</i>{message || "message"}
                    <small>{client.id}{client.id === sender ? " · sender also receives" : ""}</small>
                  </code>
                ))}
              </div>
            </div>
          </div>
        </section>

        <section className="architecture-section section-block" id="architecture">
          <div className="page-frame">
            <SectionHeading
              title="From socket to screen."
              description="Each part maps to a module in the Java source: the connection handlers feed the monitor and CSV logger, while Swing renders snapshots."
            />
            <div className="architecture-diagram reveal" role="group" aria-label="Java project architecture diagram">
              <div className="architecture-clients">
                <p>Real TCP clients</p>
                <div className="architecture-node"><MessageSquareText size={17} /><span>Client window A</span></div>
                <div className="architecture-node"><MessageSquareText size={17} /><span>Client window B</span></div>
                <div className="architecture-node"><MessageSquareText size={17} /><span>Client window …</span></div>
                <small>Separate sockets · UTF-8 text</small>
              </div>
              <div className="architecture-link"><span>TCP</span><i /></div>
              <div className="architecture-server">
                <div className="server-node">
                  <Server size={23} />
                  <strong>Java TCP server</strong>
                  <span>Accept loop · client workers · broadcast</span>
                </div>
              </div>
              <div className="architecture-link architecture-branch"><span>events + snapshots</span><i /></div>
              <div className="architecture-modules">
                <div className="architecture-node"><Activity size={17} /><span>Monitoring service</span></div>
                <div className="architecture-node"><FileText size={17} /><span>CSV event logger</span></div>
                <div className="architecture-node"><Layers3 size={17} /><span>Swing dashboard</span></div>
                <small>Thread-safe state · logs/communication.csv</small>
              </div>
            </div>
            <div className="architecture-caption">
              <span><ArrowRight size={15} /> Message data</span>
              <span><ArrowRight size={15} /> Monitoring updates</span>
              <span>Dashboard refreshes on Swing’s event-dispatch thread</span>
            </div>
          </div>
        </section>

        <section className="features-section section-block page-frame">
          <SectionHeading
            title="What the code does."
            description="A feature inventory grounded in the existing server, client, monitor and Swing classes."
          />
          <div className="feature-list">
            <article className="feature-row reveal">
              <span className="feature-icon"><Network size={20} /></span>
              <h3>Concurrent connections</h3>
              <p>A dedicated accept thread and cached worker pool let individual client handlers run independently.</p>
              <span className="feature-file">TcpServer.java</span>
            </article>
            <article className="feature-row reveal">
              <span className="feature-icon"><MessageSquareText size={20} /></span>
              <h3>Message broadcast</h3>
              <p>The server broadcasts each received message to currently registered clients, including its sender.</p>
              <span className="feature-file">TcpServer.java</span>
            </article>
            <article className="feature-row reveal">
              <span className="feature-icon"><Activity size={20} /></span>
              <h3>Per-client monitoring</h3>
              <p>Connection IDs, endpoints, connection time, message counts and UTF-8 payload totals appear in snapshots.</p>
              <span className="feature-file">MonitoringService.java</span>
            </article>
            <article className="feature-row reveal">
              <span className="feature-icon"><FileClock size={20} /></span>
              <h3>Event history</h3>
              <p>Lifecycle, receive, broadcast, delivery, disconnect and error events are written to CSV.</p>
              <span className="feature-file">CsvEventLogger.java</span>
            </article>
            <article className="feature-row reveal">
              <span className="feature-icon"><Layers3 size={20} /></span>
              <h3>Live Swing dashboard</h3>
              <p>The existing desktop dashboard refreshes metrics, client and activity tables, and a cumulative payload chart.</p>
              <span className="feature-file">ServerDashboard.java</span>
            </article>
          </div>
        </section>

        <section className="screenshots-section section-block page-frame" id="screenshots">
          <SectionHeading
            title="Screens from the project."
            description="These slots are ready for genuine captures of the Java Swing server and client windows."
          />
          <div className="screenshot-grid">
            {screenshotSlots.map((slot) => <ScreenshotSlot key={slot.filename} slot={slot} />)}
          </div>
          <p className="screenshot-instructions">
            Add the matching image files to <code>website\src\assets\screenshots\</code>; the gallery will use them in place of these labelled slots.
          </p>
        </section>

        <section className="documentation-section section-block" id="documentation">
          <div className="page-frame">
            <SectionHeading
              title="Project documentation"
              description="Purpose, implementation, run requirements, test coverage and known boundaries of the existing Java project."
            />
            <div className="docs-links" aria-label="Project files on GitHub">
              <a href={`${REPOSITORY}/blob/main/docs/architecture.md`} target="_blank" rel="noreferrer">Architecture notes <ArrowUpRight size={15} aria-hidden="true" /></a>
              <a href={`${REPOSITORY}/blob/main/docs/test-cases.md`} target="_blank" rel="noreferrer">Test cases <ArrowUpRight size={15} aria-hidden="true" /></a>
              <a href={`${REPOSITORY}/blob/main/README.md`} target="_blank" rel="noreferrer">Project README <ArrowUpRight size={15} aria-hidden="true" /></a>
            </div>
            <div className="documentation-layout">
              <nav className="documentation-nav" aria-label="Documentation topics">
                {documentation.map((item) => {
                  const Icon = item.icon;
                  return (
                    <button
                      type="button"
                      key={item.id}
                      className={selectedDoc === item.id ? "doc-tab active" : "doc-tab"}
                      aria-current={selectedDoc === item.id ? "page" : undefined}
                      onClick={() => setSelectedDoc(item.id)}
                    >
                      <Icon size={16} aria-hidden="true" />
                      <span>{item.title}</span>
                      <ChevronRight className="doc-chevron" size={15} aria-hidden="true" />
                    </button>
                  );
                })}
              </nav>
              <article className="documentation-content" aria-live="polite">
                <h3>{activeDoc.title}</h3>
                <div className="doc-copy">{activeDoc.content}</div>
              </article>
            </div>
          </div>
        </section>
      </main>

      <footer className="site-footer page-frame">
        <div className="footer-title">
          <span className="wordmark-mark"><Cable size={17} /></span>
          <p>TCP, Connected.</p>
        </div>
        <div className="footer-bottom">
          <p>Java 17 · Swing · TCP sockets · UTF-8 · CSV</p>
          <a href={REPOSITORY} target="_blank" rel="noreferrer">
            View the source on GitHub <ArrowUpRight size={16} aria-hidden="true" />
          </a>
        </div>
      </footer>
    </>
  );
}

export default App;

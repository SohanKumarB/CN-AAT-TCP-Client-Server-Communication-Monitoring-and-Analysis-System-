package edu.cnaat.client;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicBoolean;

public final class TcpChatClient implements AutoCloseable {
    public interface Listener {
        void onLine(String line);

        void onDisconnected();

        void onError(String message);
    }

    private final Listener listener;
    private final AtomicBoolean disconnectReported = new AtomicBoolean();
    private volatile boolean connected;
    private Socket socket;
    private BufferedReader reader;
    private BufferedWriter writer;
    private Thread readerThread;

    public TcpChatClient(Listener listener) {
        this.listener = listener;
    }

    public synchronized void connect(String host, int port) throws IOException {
        if (connected) {
            throw new IllegalStateException("Already connected");
        }
        Socket newSocket = new Socket();
        try {
            newSocket.connect(new InetSocketAddress(host, port), 5000);
            newSocket.setTcpNoDelay(true);
        } catch (IOException ex) {
            try {
                newSocket.close();
            } catch (IOException closeError) {
                ex.addSuppressed(closeError);
            }
            throw ex;
        }
        socket = newSocket;
        reader = new BufferedReader(new InputStreamReader(
                newSocket.getInputStream(), StandardCharsets.UTF_8));
        writer = new BufferedWriter(new OutputStreamWriter(
                newSocket.getOutputStream(), StandardCharsets.UTF_8));
        connected = true;
        disconnectReported.set(false);
        readerThread = new Thread(this::readMessages, "tcp-server-reader");
        readerThread.setDaemon(true);
        readerThread.start();
    }

    public boolean isConnected() {
        return connected;
    }

    public synchronized void send(String message) throws IOException {
        if (!connected || writer == null) {
            throw new IOException("Not connected to a server");
        }
        if (message.indexOf('\n') >= 0 || message.indexOf('\r') >= 0) {
            throw new IllegalArgumentException("Messages must be a single line");
        }
        writer.write("TEXT\t");
        writer.write(message);
        writer.newLine();
        writer.flush();
    }

    public synchronized void disconnect() {
        connected = false;
        Socket current = socket;
        socket = null;
        reader = null;
        writer = null;
        if (current != null) {
            try {
                current.close();
            } catch (IOException ex) {
                listener.onError("Could not close connection: " + ex.getMessage());
            }
        }
        notifyDisconnected();
    }

    @Override
    public void close() {
        disconnect();
    }

    private void readMessages() {
        BufferedReader input;
        synchronized (this) {
            input = reader;
        }
        if (input == null) {
            return;
        }
        try {
            String line;
            while (connected && (line = input.readLine()) != null) {
                listener.onLine(line);
            }
        } catch (IOException ex) {
            if (connected) {
                listener.onError("Connection lost: " + ex.getMessage());
            }
        } finally {
            connected = false;
            Socket current = socket;
            socket = null;
            if (current != null) {
                try {
                    current.close();
                } catch (IOException ex) {
                    listener.onError("Could not close connection: " + ex.getMessage());
                }
            }
            reader = null;
            writer = null;
            notifyDisconnected();
        }
    }

    private void notifyDisconnected() {
        if (disconnectReported.compareAndSet(false, true)) {
            listener.onDisconnected();
        }
    }
}

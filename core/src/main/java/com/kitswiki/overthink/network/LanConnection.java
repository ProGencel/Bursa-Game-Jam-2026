package com.kitswiki.overthink.network;

import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.atomic.AtomicReference;

public class LanConnection implements AutoCloseable {

    public static final int PORT = 54555;

    // Both streams carry complete state. Pending messages can be replaced by newer ones.
    private final BlockingQueue<String> outgoing = new ArrayBlockingQueue<>(1);
    private final AtomicReference<String> incoming = new AtomicReference<>();

    private volatile boolean connected, closed;
    private volatile String error;

    private ServerSocket listener;
    private Socket socket;
    private Thread writer;

    public static LanConnection host(int port) {
        LanConnection connection = new LanConnection();
        connection.start(true, null, port);
        return connection;
    }

    public static LanConnection join(String ip, int port) {
        LanConnection connection = new LanConnection();
        connection.start(false, ip, port);
        return connection;
    }

    private void start(boolean host, String ip, int port) {
        Thread thread = new Thread(() -> {
            try {
                if(host)
                {
                    try(ServerSocket server = new ServerSocket()) {
                        synchronized(this) {
                            if(closed) return;
                            listener = server;
                            server.setReuseAddress(true);
                            server.bind(new InetSocketAddress(port));
                        }

                        try(Socket peer = server.accept()) {
                            server.close();
                            communicate(peer);
                        }
                    }
                }
                else
                {
                    try(Socket peer = new Socket()) {
                        synchronized(this) {
                            if(closed) return;
                            socket = peer;
                        }
                        peer.connect(new InetSocketAddress(ip, port), 5000);
                        communicate(peer);
                    }
                }
            } catch(IOException e) {
                if(!closed) error = e.getMessage();
            } finally {
                close();
            }
        }, "LAN-Reader");

        thread.setDaemon(true);
        thread.start();
    }

    private void communicate(Socket peer) throws IOException {
        peer.setTcpNoDelay(true);
        peer.setSoTimeout(8000);

        BufferedReader reader = new BufferedReader(new InputStreamReader(peer.getInputStream(), StandardCharsets.UTF_8));
        BufferedWriter out = new BufferedWriter(new OutputStreamWriter(peer.getOutputStream(), StandardCharsets.UTF_8));

        synchronized(this) {
            if(closed) return;

            socket = peer;
            writer = new Thread(() -> writeMessages(out), "LAN-Writer");
            writer.setDaemon(true);
            writer.start();
            connected = true;
        }

        String message;

        while(!closed && (message = reader.readLine()) != null)
        {
            incoming.set(message);
        }
    }

    private void writeMessages(BufferedWriter out) {
        try {
            while(!closed)
            {
                out.write(outgoing.take());
                out.newLine();
                out.flush();
            }
        } catch(InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch(IOException e) {
            if(!closed) error = e.getMessage();
        } finally {
            close();
        }
    }

    public boolean isConnected() {
        return connected;
    }

    public boolean isClosed() {
        return closed;
    }

    public String getError() {
        return error;
    }

    public synchronized void send(String message) {
        if(!connected) return;
        outgoing.poll();
        outgoing.offer(message);
    }

    public String receive() {
        return incoming.getAndSet(null);
    }

    @Override
    public synchronized void close() {
        if(closed) return;

        closed = true;
        connected = false;

        try {
            if(listener != null) listener.close();
        } catch(IOException ignored) {}

        try {
            if(socket != null) socket.close();
        } catch(IOException ignored) {}

        outgoing.clear();
        if(writer != null) writer.interrupt();
    }
}

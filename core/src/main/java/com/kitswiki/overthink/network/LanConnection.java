package com.kitswiki.overthink.network;

import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.*;

public class LanConnection implements AutoCloseable {

    private final BlockingQueue<String> outgoing = new LinkedBlockingQueue<>();
    private final ConcurrentLinkedQueue<String> incoming = new ConcurrentLinkedQueue<>();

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
                    try(ServerSocket server = new ServerSocket(port)) {
                        synchronized(this) {
                            if(closed) return;
                            listener = server;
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
                        peer.connect(new InetSocketAddress(ip, port), 5000);
                        communicate(peer);
                    }
                }
            } catch(IOException e) {
                if(!closed) error = e.toString();
            } finally {
                close();
            }
        }, "LAN-Reader");

        thread.setDaemon(true);
        thread.start();
    }

    private void communicate(Socket peer) throws IOException {
        peer.setTcpNoDelay(true);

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
            incoming.offer(message);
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
            if(!closed) error = e.toString();
        } finally {
            close();
        }
    }

    public boolean isConnected() {
        return connected;
    }

    public String getError() {
        return error;
    }

    public void send(String message) {
        if(connected) outgoing.offer(message);
    }

    public String receive() {
        return incoming.poll();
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

        if(writer != null) writer.interrupt();
    }
}

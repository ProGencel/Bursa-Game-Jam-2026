package com.kitswiki.overthink.network;

import java.io.*;
import java.net.*;
import java.nio.channels.DatagramChannel;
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

    private final String roomCode;
    private ServerSocket listener;
    private DatagramSocket discovery;
    private Socket socket;
    private Thread writer;

    private LanConnection(String roomCode) {
        this.roomCode = roomCode;
    }

    public static LanConnection host(int port) {
        LanConnection connection = new LanConnection(LanDiscovery.newCode());
        connection.start(true, port);
        return connection;
    }

    public static LanConnection join(String code, int port) {
        if(!isRoomCode(code)) throw new IllegalArgumentException("Invalid room code");
        LanConnection connection = new LanConnection(code);
        connection.start(false, port);
        return connection;
    }

    public static boolean isRoomCode(String code) {
        return LanDiscovery.isCode(code);
    }

    public String getRoomCode() {
        return roomCode;
    }

    private void start(boolean host, int port) {
        Thread thread = new Thread(() -> {
            try {
                if(host) acceptRoom(port);
                else joinRoom(port);
            } catch(IOException e) {
                if(!closed && error == null)
                    error = host ? "Oda açılamadı veya bağlantı kesildi." : "Odaya bağlanılamadı.";
            } finally {
                close();
            }
        }, "LAN-Reader");
        thread.setDaemon(true);
        thread.start();
    }

    private void acceptRoom(int port) throws IOException {
        try(ServerSocket server = new ServerSocket(); DatagramSocket udp = DatagramChannel.open(StandardProtocolFamily.INET).socket()) {
            synchronized(this) {
                if(closed) return;
                listener = server;
                discovery = udp;
                server.setReuseAddress(true);
                server.bind(new InetSocketAddress(port));
                udp.bind(new InetSocketAddress(port));
            }
            Thread announcer = new Thread(() -> {
                try {
                    LanDiscovery.announce(udp, roomCode);
                } catch(IOException failure) {
                    if(!udp.isClosed())
                    {
                        error = "Oda keşfi başlatılamadı.";
                        close();
                    }
                }
            }, "LAN-Discovery");
            announcer.setDaemon(true);
            announcer.start();

            while(!closed)
            {
                try(Socket peer = server.accept()) {
                    if(!track(peer)) return;
                    peer.setSoTimeout(1500);
                    var reader = reader(peer);
                    try {
                        if(!("OVERTHINK-1 JOIN " + roomCode).equals(reader.readLine())) continue;
                        var out = writer(peer);
                        out.write("OVERTHINK-1 OK");
                        out.newLine();
                        out.flush();
                        udp.close();
                        server.close();
                        communicate(peer, reader, out);
                        return;
                    } catch(IOException failure) {
                        if(connected) throw failure;
                    }
                }
            }
        }
    }

    private void joinRoom(int port) throws IOException {
        InetAddress address;
        try(DatagramSocket udp = DatagramChannel.open(StandardProtocolFamily.INET).socket()) {
            synchronized(this) {
                if(closed) return;
                discovery = udp;
                udp.bind(new InetSocketAddress(0));
            }
            try {
                address = LanDiscovery.find(udp, roomCode, port);
            } catch(SocketTimeoutException timeout) {
                error = "Oda bulunamadı. Kodu ve aynı ağda olduğunuzu kontrol et.";
                throw timeout;
            }
        }

        try(Socket peer = new Socket()) {
            if(!track(peer)) return;
            peer.connect(new InetSocketAddress(address, port), 3000);
            peer.setSoTimeout(3000);
            var out = writer(peer);
            var reader = reader(peer);
            out.write("OVERTHINK-1 JOIN " + roomCode);
            out.newLine();
            out.flush();
            if(!"OVERTHINK-1 OK".equals(reader.readLine())) throw new IOException("Room did not accept join");
            communicate(peer, reader, out);
        }
    }

    private synchronized boolean track(Socket peer) {
        if(closed) return false;
        socket = peer;
        return true;
    }

    private static BufferedReader reader(Socket peer) throws IOException {
        return new BufferedReader(new InputStreamReader(peer.getInputStream(), StandardCharsets.UTF_8));
    }

    private static BufferedWriter writer(Socket peer) throws IOException {
        return new BufferedWriter(new OutputStreamWriter(peer.getOutputStream(), StandardCharsets.UTF_8));
    }

    private void communicate(Socket peer, BufferedReader reader, BufferedWriter out) throws IOException {
        peer.setTcpNoDelay(true);
        peer.setSoTimeout(8000);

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
            if(!closed) error = "Bağlantı kesildi.";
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

        if(discovery != null) discovery.close();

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

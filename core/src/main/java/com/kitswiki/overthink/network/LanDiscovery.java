package com.kitswiki.overthink.network;

import java.io.IOException;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;

final class LanDiscovery {

    private static final String ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final String DISCOVER = "OVERTHINK-1 FIND ";
    private static final String FOUND = "OVERTHINK-1 ROOM ";

    private LanDiscovery() {}

    static String newCode() {
        StringBuilder code = new StringBuilder(6);
        for(int i = 0; i < 6; i++) code.append(ALPHABET.charAt(ThreadLocalRandom.current().nextInt(ALPHABET.length())));
        return code.toString();
    }

    static boolean isCode(String code) {
        return code.length() == 6 && code.chars().allMatch(c -> ALPHABET.indexOf(c) >= 0);
    }

    static void announce(DatagramSocket socket, String code) throws IOException {
        byte[] payload = (FOUND + code).getBytes(StandardCharsets.US_ASCII);
        DatagramPacket request = new DatagramPacket(new byte[64], 64);
        while(!socket.isClosed())
        {
            request.setLength(request.getData().length);
            socket.receive(request);
            if((DISCOVER + code).equals(message(request)))
                socket.send(new DatagramPacket(payload, payload.length, request.getSocketAddress()));
        }
    }

    static InetAddress find(DatagramSocket socket, String code, int port) throws IOException {
        socket.setBroadcast(true);
        Set<InetAddress> targets = new LinkedHashSet<>();
        targets.add(InetAddress.getByName("255.255.255.255"));
        for(NetworkInterface adapter : Collections.list(NetworkInterface.getNetworkInterfaces()))
        {
            if(!adapter.isUp() || adapter.isLoopback()) continue;
            for(InterfaceAddress address : adapter.getInterfaceAddresses())
                if(address.getBroadcast() != null) targets.add(address.getBroadcast());
        }
        // A local host also works when both players run on the same computer.
        targets.add(InetAddress.getByName("127.0.0.1"));

        byte[] payload = (DISCOVER + code).getBytes(StandardCharsets.US_ASCII);
        DatagramPacket response = new DatagramPacket(new byte[64], 64);
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
        while(System.nanoTime() < deadline)
        {
            for(InetAddress target : targets)
            {
                try {
                    socket.send(new DatagramPacket(payload, payload.length, target, port));
                } catch(IOException error) {
                    if(socket.isClosed()) throw error;
                }
            }
            long retry = Math.min(deadline, System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(400));
            while(System.nanoTime() < retry)
            {
                socket.setSoTimeout((int) Math.max(1, TimeUnit.NANOSECONDS.toMillis(retry - System.nanoTime())));
                response.setLength(response.getData().length);
                try {
                    socket.receive(response);
                } catch(SocketTimeoutException timeout) {
                    break;
                }
                if(response.getPort() == port && (FOUND + code).equals(message(response))) return response.getAddress();
            }
        }
        throw new SocketTimeoutException("Room discovery timed out");
    }

    private static String message(DatagramPacket packet) {
        return new String(packet.getData(), packet.getOffset(), packet.getLength(), StandardCharsets.US_ASCII);
    }
}

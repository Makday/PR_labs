package com.utm.lanchat.net;

import java.io.IOException;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetSocketAddress;
import java.net.SocketException;
import java.util.Arrays;

public class Transport {
    private final DatagramSocket sharedSocket;   // bound to the chat port, receives broadcasts
    private final DatagramSocket privateSocket;  // ephemeral port, sends everything, receives unicast
    private final DatagramHandler handler;
    private final int port;

    public Transport(int port, DatagramHandler handler) throws SocketException {
        this.port = port;
        this.handler = handler;

        sharedSocket = new DatagramSocket(null);
        sharedSocket.setReuseAddress(true);
        sharedSocket.bind(new InetSocketAddress(port));

        privateSocket = new DatagramSocket(0);
        privateSocket.setBroadcast(true);
    }

    public void start() {
        startReceiver(sharedSocket, "shared-receiver");
        startReceiver(privateSocket, "private-receiver");
    }

    private void startReceiver(DatagramSocket socket, String threadName) {
        Thread t = new Thread(() -> receive(socket), threadName);
        t.setDaemon(true);
        t.start();
    }

    public void broadcast(byte[] data) throws IOException {
        InetSocketAddress address = new InetSocketAddress("255.255.255.255", port);
        DatagramPacket packet = new DatagramPacket(data, data.length, address);
        privateSocket.send(packet);
    }

    public void unicast(InetSocketAddress address, byte[] data) throws IOException {
        DatagramPacket packet = new DatagramPacket(data, data.length, address);
        privateSocket.send(packet);
    }

    public void close() {
        sharedSocket.close();
        privateSocket.close();
    }

    private void receive(DatagramSocket socket) {
        byte[] buf = new byte[2048];
        DatagramPacket in = new DatagramPacket(buf, buf.length);
        while (!socket.isClosed()) {
            in.setLength(buf.length);
            
            try {
                socket.receive(in);
            } catch (SocketException e) {
                break;
            } catch (IOException e) {
                System.err.println("Receive failed: " + e.getMessage());
                break;
            }

            byte[] data = Arrays.copyOfRange(in.getData(), in.getOffset(), in.getOffset() + in.getLength());
            InetSocketAddress sender = (InetSocketAddress) in.getSocketAddress();
            try {
                handler.onDatagram(data, sender);
            } catch (RuntimeException e) {
                System.err.println("Handler failed: " + e.getMessage());
            }
        }
    }
}

package com.utm.lanchat.net;

import java.io.IOException;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetSocketAddress;
import java.net.SocketException;
import java.util.Arrays;

public class UdpTransport implements Transport {
    private final DatagramSocket sharedSocket;   // bound to the chat port, receives broadcasts
    private final DatagramSocket privateSocket;  // ephemeral port, sends everything, receives unicast
    private final int port;

    public UdpTransport(int port) throws SocketException {
        this.port = port;

        sharedSocket = new DatagramSocket(null);
        sharedSocket.setReuseAddress(true);
        sharedSocket.bind(new InetSocketAddress(port));

        privateSocket = new DatagramSocket(0);
        privateSocket.setBroadcast(true);
    }

    public void start(DatagramHandler handler) {
        startReceiver(sharedSocket, "shared-receiver", handler);
        startReceiver(privateSocket, "private-receiver", handler);
    }

    private void startReceiver(DatagramSocket socket, String threadName, DatagramHandler handler) {
        Thread t = new Thread(() -> receive(socket, handler), threadName);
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

    private void receive(DatagramSocket socket, DatagramHandler handler) {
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

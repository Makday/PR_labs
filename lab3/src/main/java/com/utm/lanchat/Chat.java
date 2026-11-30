package com.utm.lanchat;

import java.io.IOException;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.net.SocketException;
import java.net.UnknownHostException;
import java.nio.charset.StandardCharsets;
import com.fasterxml.jackson.databind.ObjectMapper;

public class Chat {
    private static int MESSAGE_LIMIT = 500;
    private ObjectMapper mapper;

    //private final DatagramSocket socket;
    private final int port;
    
    public Chat(int port) throws SocketException {
        //this.socket = new DatagramSocket(new InetSocketAddress("0.0.0.0", port));
        this.port = port;
        this.mapper = new ObjectMapper();
    }
    
    public void send(String msg) throws SocketException, UnknownHostException, IOException {
        byte[] data = msg.getBytes(StandardCharsets.UTF_8);
        try (DatagramSocket socket = new DatagramSocket()) {
            socket.setBroadcast(true);
            InetAddress address = InetAddress.getByName("255.255.255.255");
            DatagramPacket packet = new DatagramPacket(data, data.length, address, port);
            socket.send(packet);
            IO.println("Reached sending");
        }

    }

    public void sendMessage(Message msg) throws SocketException, UnknownHostException, IOException {
        byte[] data = mapper.writeValueAsBytes(msg);
        try (DatagramSocket socket = new DatagramSocket()) {
            socket.setBroadcast(true);
            InetAddress address = InetAddress.getByName("255.255.255.255");
            DatagramPacket packet = new DatagramPacket(data, data.length, address, port);
            socket.send(packet);
            IO.println("Reached sending");
        }

    }
}

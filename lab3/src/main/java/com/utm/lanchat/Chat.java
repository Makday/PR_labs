package com.utm.lanchat;

import java.io.IOException;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.net.SocketException;
import java.nio.charset.StandardCharsets;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

public class Chat {
    private static int MESSAGE_LIMIT = 500;
    private ObjectMapper mapper;
    private Thread receiver;
    private final int port;
    
    public Chat(int port) throws SocketException {
        this.port = port;
        this.mapper = new ObjectMapper();

        this.receiver = new Thread(this::receive, "chat-receiver");
        this.receiver.setDaemon(true);
        this.receiver.start();
    }
    
    public void send(String msg) throws IOException {
        byte[] data = msg.getBytes(StandardCharsets.UTF_8);
        try (DatagramSocket socket = new DatagramSocket()) {
            socket.setBroadcast(true);
            InetAddress address = InetAddress.getByName("255.255.255.255");
            DatagramPacket packet = new DatagramPacket(data, data.length, address, port);
            socket.send(packet);
            IO.println("Reached sending");
        }
    }

    public void sendMessage(Message msg) throws IOException {
        byte[] data = mapper.writeValueAsBytes(msg);
        try (DatagramSocket socket = new DatagramSocket()) {
            socket.setBroadcast(true);
            InetAddress address = InetAddress.getByName("255.255.255.255");
            DatagramPacket packet = new DatagramPacket(data, data.length, address, port);
            socket.send(packet);
            IO.println("Reached sending");
        }
    }

    public void receive() {
        byte[] buf = new byte[1024];
        DatagramPacket in = new DatagramPacket(buf, buf.length);

        try (DatagramSocket socket = new DatagramSocket(port);) {
            while (true) {
                socket.receive(in);

                try {
                    Message msg = mapper.readValue(in.getData(), Message.class);
                    IO.println("[general] " + msg.author() + ": " + msg.text());
                } catch (JsonProcessingException e) {
                    System.err.println("Ignored malformed message: " + e.getOriginalMessage());
                }
            }
        } catch (SocketException e) {
            System.err.println("Socket error on port " + port + ": " + e.getMessage());
        } catch (IOException e) {
            System.err.println("Receive failed: " + e.getMessage());
        }
    }
}

package com.utm.lanchat;

import java.io.IOException;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.SocketException;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

public class Chat {
    private static int MESSAGE_LIMIT = 500;
    private String name;
    private ObjectMapper mapper;
    private Thread receiver;
    private final int port;

    private UserTable userTable;
    
    public Chat(String name, int port) throws SocketException {
        this.name = name;
        this.port = port;
        this.mapper = new ObjectMapper();

        this.receiver = new Thread(this::receive, "chat-receiver");
        this.receiver.setDaemon(true);
        this.receiver.start();

        this.userTable = new UserTable();
    }
    
    public void broadcast(byte[] data) throws IOException {
        try (DatagramSocket socket = new DatagramSocket()) {
            socket.setBroadcast(true);
            InetAddress address = InetAddress.getByName("255.255.255.255");
            DatagramPacket packet = new DatagramPacket(data, data.length, address, port);
            socket.send(packet);
        }
    }

    public void unicast(InetSocketAddress address, byte[] data) throws IOException {
        try (DatagramSocket socket = new DatagramSocket()) {
            DatagramPacket packet = new DatagramPacket(data, data.length, address);
            socket.send(packet);
        }
    }

    public void send(Message msg) throws IOException {
        byte[] data = mapper.writeValueAsBytes(msg);
        broadcast(data);
    }

    public void send(InetSocketAddress address, Message msg) throws IOException {
        byte[] data = mapper.writeValueAsBytes(msg);
        unicast(address, data);
    }

    public void join(String name) throws IOException {
        send(new Message("lanchat", MessageType.JOIN, name, ""));
    }

    public void receive() {
        byte[] buf = new byte[1024];
        DatagramPacket in = new DatagramPacket(buf, buf.length);

        try (DatagramSocket socket = new DatagramSocket(port);) {
            while (true) {
                in.setLength(buf.length);
                socket.receive(in);
                InetSocketAddress sender = (InetSocketAddress) in.getSocketAddress();
                try {
                    Message msg = mapper.readValue(in.getData(), in.getOffset(), in.getLength(), Message.class);
                    handleMsg(msg, sender);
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

    public void handleMsg(Message msg, InetSocketAddress sender) throws IOException {
        switch (msg.type()) {
            case MessageType.CHAT -> handleChat(msg);
            case MessageType.JOIN -> handleJoin(msg, sender);
            case MessageType.WELCOME -> handleWelcome(msg, sender);
            case MessageType.NAME_TAKEN -> handleNameTaken(msg);
            case null, default -> {}
        }
    }

    void handleChat(Message msg){
        IO.println("[general] " + msg.author() + ": " + msg.text());
    };

    // Someone else sent Join request to me
    void handleJoin(Message msg, InetSocketAddress sender) throws IOException {
        if (msg.author().equals(name)) {
            send(sender, new Message("lanchat", MessageType.NAME_TAKEN, name, ""));
        } else {
            userTable.insert(msg.author(), sender);
        }
    };

    // Someone else welcomes me, I acknowledge him and add to my routing table to remember
    void handleWelcome(Message msg, InetSocketAddress sender) {
        userTable.insert(msg.author(), sender);
    };

    void handleNameTaken(Message msg) {
        throw new IllegalArgumentException("This name is already taken");
    };
}

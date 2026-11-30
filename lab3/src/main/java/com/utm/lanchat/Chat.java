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
    private final DatagramSocket sharedSocket;   // bound to the chat port, receives broadcasts
    private final DatagramSocket privateSocket;  // ephemeral port, sends everything, receives unicast

    private static final int MESSAGE_LIMIT = 500;
    private String name;
    private final ObjectMapper mapper;
    private final int port;

    private UserTable userTable;
    
    public Chat(String name, int port) throws SocketException {
        this.name = name;
        this.port = port;
        this.mapper = new ObjectMapper();
        this.userTable = new UserTable();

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

    public void send(Message msg) throws IOException {
        byte[] data = mapper.writeValueAsBytes(msg);
        broadcast(data);
    }

    public void send(InetSocketAddress address, Message msg) throws IOException {
        byte[] data = mapper.writeValueAsBytes(msg);
        unicast(address, data);
    }

    public void join() throws IOException {
        send(new Message("lanchat", MessageType.JOIN, name, ""));
    }

    public void receive(DatagramSocket socket) {
        byte[] buf = new byte[1024];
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

            InetSocketAddress sender = (InetSocketAddress) in.getSocketAddress();
            try {
                Message msg = mapper.readValue(in.getData(), in.getOffset(), in.getLength(), Message.class);
                handleMsg(msg, sender);
            } catch (IOException | RuntimeException e) {
                System.err.println("Dropped datagram from " + sender + ": " + e.getMessage());
            }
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
    }

    // Someone else sent Join request to me
    void handleJoin(Message msg, InetSocketAddress sender) throws IOException {
        if (msg.author().equals(name)) {
            send(sender, new Message("lanchat", MessageType.NAME_TAKEN, name, ""));
        } else {
            userTable.insert(msg.author(), sender);
            send(sender, new Message("lanchat", MessageType.WELCOME, name, ""));
        }
    }

    // Someone else welcomes me, I acknowledge him and add to my routing table to remember
    void handleWelcome(Message msg, InetSocketAddress sender) {
        userTable.insert(msg.author(), sender);
    }

    void handleNameTaken(Message msg) {
        throw new IllegalArgumentException("This name is already taken");
    }
}

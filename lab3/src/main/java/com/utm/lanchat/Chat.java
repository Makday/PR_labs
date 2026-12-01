package com.utm.lanchat;

import java.io.IOException;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetSocketAddress;
import java.net.SocketException;
import java.util.UUID;

import com.fasterxml.jackson.databind.ObjectMapper;

public class Chat {
    private static final int MESSAGE_LIMIT = 500;
    private static final int JOIN_WAIT_MS = 1000;
    private volatile boolean joining = false;

    private final DatagramSocket sharedSocket;   // bound to the chat port, receives broadcasts
    private final DatagramSocket privateSocket;  // ephemeral port, sends everything, receives unicast

    private final String name;
    private final String id = UUID.randomUUID().toString();
    private final ObjectMapper mapper;
    private final int port;

    private final UserTable userTable;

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

    private Message msg(MessageType type, String text) {
        return new Message("lanchat", type, id, name, text);
    }

    private Message msg(MessageType type) {
        return new Message("lanchat", type, id, name, "");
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
    
    private void broadcast(byte[] data) throws IOException {
        InetSocketAddress address = new InetSocketAddress("255.255.255.255", port);
        DatagramPacket packet = new DatagramPacket(data, data.length, address);
        privateSocket.send(packet);
    }

    private void unicast(InetSocketAddress address, byte[] data) throws IOException {
        DatagramPacket packet = new DatagramPacket(data, data.length, address);
        privateSocket.send(packet);
    }

    private void send(Message msg) throws IOException {
        byte[] data = mapper.writeValueAsBytes(msg);
        broadcast(data);
    }

    private void send(InetSocketAddress address, Message msg) throws IOException {
        byte[] data = mapper.writeValueAsBytes(msg);
        unicast(address, data);
    }

    public void sendChat(String text) throws IOException {
        if (text.length() > MESSAGE_LIMIT) {
            throw new IllegalArgumentException("message too long (" + text.length() + " > " + MESSAGE_LIMIT + " characters)");
        }
        send(msg(MessageType.CHAT, text));
    }

    public void join() throws IOException, InterruptedException {
        joining = true;
        send(msg(MessageType.JOIN));
        Thread.sleep(JOIN_WAIT_MS); 
        joining = false;
    }

    public void quit() throws IOException {
        send(msg(MessageType.LEAVE));
        sharedSocket.close();
        privateSocket.close();
        System.exit(0);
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

            InetSocketAddress sender = (InetSocketAddress) in.getSocketAddress();
            try {
                Message msg = mapper.readValue(in.getData(), in.getOffset(), in.getLength(), Message.class);
                handleMsg(msg, sender);
            } catch (IOException | RuntimeException e) {
                System.err.println("Dropped datagram from " + sender + ": " + e.getMessage());
            }
        }
    }

    private void handleMsg(Message msg, InetSocketAddress sender) throws IOException {
        switch (msg.type()) {
            case MessageType.CHAT -> handleChat(msg);
            case MessageType.JOIN -> handleJoin(msg, sender);
            case MessageType.WELCOME -> handleWelcome(msg, sender);
            case MessageType.NAME_TAKEN -> handleNameTaken(msg);
            case MessageType.LEAVE -> handleLeave(msg);
            case null, default -> {}
        }
    }

    private void handleChat(Message msg){
        IO.println("[general] " + msg.author() + ": " + msg.text());
    }

    // Someone else sent Join request to me
    private void handleJoin(Message msg, InetSocketAddress sender) throws IOException {
        if(msg.id().equals(id)) return;     // my own echo

        if (msg.author().equals(name)) {
            send(sender, msg(MessageType.NAME_TAKEN));
        } else {
            userTable.insert(msg.author(), sender);
            send(sender, msg(MessageType.WELCOME));
        }
    }

    // Someone else welcomes me, I acknowledge him and add to my routing table to remember
    private void handleWelcome(Message msg, InetSocketAddress sender) {
        if (msg.id().equals(id) || msg.author().equals(name)) return;   // not from me, not a name clash
        userTable.insert(msg.author(), sender);
    }

    private void handleNameTaken(Message msg) {
        if (!joining) return;                          // only meaningful during my join
        if (msg.id().equals(id)) return;               // not my own message
        if (!msg.author().equals(name)) return;        // it must be about MY name
        System.err.println("error: name '" + name + "' is already in use");
        System.exit(1);
    }

    private void handleLeave(Message msg) {
        if (msg.id().equals(id)) return;
        userTable.remove(msg.author());
    }
}

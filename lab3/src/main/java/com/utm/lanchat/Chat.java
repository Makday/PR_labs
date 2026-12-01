package com.utm.lanchat;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.util.Set;
import java.util.UUID;

public class Chat implements DatagramHandler{
    public static final int MESSAGE_LIMIT = 500;
    private static final int JOIN_WAIT_MS = 1000;
    private volatile boolean joining = false;

    private final String name;
    private final String id = UUID.randomUUID().toString();
    private final Transport transport;
    private final Codec codec;
    private final ConsoleView consoleView;

    private final UserTable userTable;

    public Chat(String name, int port) throws IOException {
        this.name = name;
        this.userTable = new UserTable();
        codec = new Codec();
        transport = new Transport(port, this);
        consoleView = new ConsoleView();
    }

    public void start() { transport.start(); }

    private Message msg(MessageType type, String text) {
        return new Message("lanchat", type, id, name, text);
    }

    private Message msg(MessageType type) {
        return new Message("lanchat", type, id, name, "");
    }
    
    private void send(Message msg) throws IOException {
        byte[] data = codec.encode(msg);
        transport.broadcast(data);
    }

    private void send(InetSocketAddress address, Message msg) throws IOException {
        byte[] data = codec.encode(msg);
        transport.unicast(address, data);
    }

    public void sendChat(String text) throws IOException {
        if (text.length() > MESSAGE_LIMIT) {
            throw new IllegalArgumentException("message too long (" + text.length() + " > " + MESSAGE_LIMIT + " characters)");
        }
        send(msg(MessageType.CHAT, text));
    }

    public void sendPrivate(String to, String text) throws IOException {
        if (text.length() > MESSAGE_LIMIT) {
            throw new IllegalArgumentException("message too long (" + text.length() + " > " + MESSAGE_LIMIT + " characters)");
        }
        InetSocketAddress dest = userTable.get(to);
        if (dest == null) throw new IllegalArgumentException("user '" + to + "' is not online");
        send(dest, msg(MessageType.PRIVATE, text));
    }

    public void join() throws IOException, InterruptedException {
        joining = true;
        send(msg(MessageType.JOIN));
        Thread.sleep(JOIN_WAIT_MS); 
        joining = false;
    }

    public void quit() throws IOException {
        send(msg(MessageType.LEAVE));
        transport.close();
        System.exit(0);
    }

    public void printUsers() {
        Set<String> names = userTable.names();
        consoleView.onUsers(names);
    }

    @Override
    public void onDatagram(byte[] data, InetSocketAddress sender) {
        try {
            Message msg = codec.decode(data);
            handleMsg(msg, sender);
        } catch (IOException | RuntimeException e) {
            System.err.println("Dropped datagram from " + sender + ": " + e.getMessage());
        }
    }

    private void handleMsg(Message msg, InetSocketAddress sender) throws IOException {
        switch (msg.type()) {
            case MessageType.CHAT -> handleChat(msg);
            case MessageType.JOIN -> handleJoin(msg, sender);
            case MessageType.WELCOME -> handleWelcome(msg, sender);
            case MessageType.PRIVATE -> handlePrivate(msg);
            case MessageType.NAME_TAKEN -> handleNameTaken(msg);
            case MessageType.LEAVE -> handleLeave(msg);
            case null, default -> {}
        }
    }

    private void handleChat(Message msg){
        if (msg.text() == null) return;
        consoleView.onChat(msg.author(), msg.text());
    }

    // Someone else sent Join request to me
    private void handleJoin(Message msg, InetSocketAddress sender) throws IOException {
        if(msg.id().equals(id)) return;     // my own echo

        if (msg.author().equals(name)) {
            send(sender, msg(MessageType.NAME_TAKEN));
        } else {
            userTable.insert(msg.author(), sender);
            send(sender, msg(MessageType.WELCOME));
            consoleView.onJoined(msg.author());
        }
    }

    // Someone else welcomes me, I acknowledge him and add to my routing table to remember
    private void handleWelcome(Message msg, InetSocketAddress sender) {
        if (msg.id().equals(id) || msg.author().equals(name)) return;   // not from me, not a name clash
        userTable.insert(msg.author(), sender);
    }

    private void handlePrivate(Message msg) {
        if (msg.text() == null) return;
        if (msg.id().equals(id)) return;
        consoleView.onPrivate(msg.author(), msg.text());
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
        consoleView.onLeft(msg.author());
    }
}

package com.utm.lanchat.chat;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

import com.utm.lanchat.net.DatagramHandler;
import com.utm.lanchat.net.Transport;
import com.utm.lanchat.protocol.Codec;
import com.utm.lanchat.protocol.Message;
import com.utm.lanchat.protocol.MessageType;
import com.utm.lanchat.ui.ConsoleView;

public class Chat implements DatagramHandler{
    public static final int MESSAGE_LIMIT = 500;
    private static final int JOIN_WAIT_MS = 1000;

    private static final int HEARTBEAT_MS = 5000;
    private static final int TIMEOUT_MS = 15000;
    private volatile boolean joining = false;

    private final ScheduledExecutorService scheduler =
        Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "heartbeat");
            t.setDaemon(true);
            return t;
        });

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

    public void start() {
        transport.start();
        scheduler.scheduleAtFixedRate(this::tick, HEARTBEAT_MS, HEARTBEAT_MS, TimeUnit.MILLISECONDS);
    }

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
        scheduler.shutdownNow();
        System.exit(0);
    }

    public void printUsers() {
        Set<String> names = userTable.names();
        consoleView.onUsers(names);
    }

    private void tick() {
        try {
            send(msg(MessageType.HEARTBEAT));
            for (String gone : userTable.removeExpired(System.currentTimeMillis(), TIMEOUT_MS))
                consoleView.onLeft(gone);
        } catch (IOException | RuntimeException e) {
            System.err.println("heartbeat failed: " + e.getMessage());
        }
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
            case MessageType.PRIVATE -> handlePrivate(msg, sender);
            case MessageType.NAME_TAKEN -> handleNameTaken(msg);
            case MessageType.HEARTBEAT -> handleHeartBeat(msg, sender);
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
        if (msg.id().equals(id)) return;
        if (msg.author().equals(name)) {
            send(sender, msg(MessageType.NAME_TAKEN));
            return;
        }
        touch(msg, sender);
        send(sender, msg(MessageType.WELCOME));
    }

    // Someone else welcomes me, I acknowledge him and add to my routing table to remember
    private void handleWelcome(Message msg, InetSocketAddress sender) {
        if (msg.id().equals(id) || msg.author().equals(name)) return;
        touch(msg, sender);
    }

    private void handlePrivate(Message msg, InetSocketAddress sender) {
        if (msg.text() == null) return;
        if (msg.id().equals(id)) return;
        touch(msg, sender);
        consoleView.onPrivate(msg.author(), msg.text());
    }

    private void handleNameTaken(Message msg) {
        if (!joining) return;                          // only meaningful during my join
        if (msg.id().equals(id)) return;               // not my own message
        if (!msg.author().equals(name)) return;        // it must be about MY name
        System.err.println("error: name '" + name + "' is already in use");
        System.exit(1);
    }

    private void handleHeartBeat(Message msg, InetSocketAddress sender) {
        if (msg.id().equals(id)) return;
        touch(msg, sender);
    }

    private void touch(Message msg, InetSocketAddress sender) {
        boolean isNew = userTable.insert(msg.author(), msg.id(), sender, System.currentTimeMillis());
        if (isNew) consoleView.onJoined(msg.author());
    }

    private void handleLeave(Message msg) {
        if (msg.id().equals(id)) return;
        if (userTable.remove(msg.author())) consoleView.onLeft(msg.author());
    }
}

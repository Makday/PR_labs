package com.utm.lanchat.chat;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.util.UUID;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

import com.utm.lanchat.net.DatagramHandler;
import com.utm.lanchat.net.Transport;
import com.utm.lanchat.protocol.Codec;
import com.utm.lanchat.protocol.Message;
import com.utm.lanchat.protocol.MessageType;
import static com.utm.lanchat.protocol.MessageType.*;
import com.utm.lanchat.protocol.Protocol;

public class Chat implements DatagramHandler{
    private static final int JOIN_WAIT_MS = 1000;
    private static final int HEARTBEAT_MS = 5000;
    private static final int TIMEOUT_MS = 15000;

    private final String name;
    private final String id = UUID.randomUUID().toString();
    private final ChatListener listener;
    private final UserTable userTable = new UserTable();
    private final Codec codec;
    private final Transport transport;
    private final ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor(r -> {
        Thread t = new Thread(r, "heartbeat");
        t.setDaemon(true);
        return t;
    });
    private volatile boolean nameTaken = false;

    public Chat(String name, int port, ChatListener listener, Transport transport, Codec codec) throws IOException {
        this.name = name;
        this.listener = listener;
        this.transport = transport;
        this.codec = codec;
    }

    public void start() {
        transport.start(this);
        scheduler.scheduleAtFixedRate(this::tick, HEARTBEAT_MS, HEARTBEAT_MS, TimeUnit.MILLISECONDS);
    }

    public void join() throws IOException, InterruptedException {
        broadcast(JOIN);
        Thread.sleep(JOIN_WAIT_MS);                  // WELCOME / NAME_TAKEN replies arrive meanwhile
        if (nameTaken) {
            close();
            throw new IllegalStateException("name '" + name + "' is already in use");
        }
    }

    public void quit() throws IOException {
        try { broadcast(LEAVE); } finally { close(); }
    }
    private void close() {
        scheduler.shutdownNow();
        transport.close();
    }

    private void broadcast(MessageType type) throws IOException { broadcast(type, ""); }

    private void broadcast(MessageType type, String text) throws IOException {
        transport.broadcast(codec.encode(new Message(Protocol.APP, type, id, name, text)));
    }

     private void unicast(InetSocketAddress to, MessageType type, String text) throws IOException {
        transport.unicast(to, codec.encode(new Message(Protocol.APP, type, id, name, text)));
    }

    private static long now() { return System.currentTimeMillis(); }

    public void sendChat(String text) throws IOException {
        Protocol.checkLength(text);
        broadcast(CHAT, text);
    }

    public void sendPrivate(String to, String text) throws IOException {
        Protocol.checkLength(text);
        InetSocketAddress dest = userTable.get(to);
        if (dest == null) throw new IllegalArgumentException("user '" + to + "' is not online");
        unicast(dest, PRIVATE, text);
    }

    public void printUsers() {
        listener.onUsers(userTable.names());
    }

     private void tick() {
        try {
            broadcast(HEARTBEAT);
            userTable.removeExpired(now(), TIMEOUT_MS).forEach(listener::onLeft);
        } catch (IOException | RuntimeException e) {
            System.err.println("heartbeat failed: " + e.getMessage());
        }
    }

    @Override
    public void onDatagram(byte[] data, InetSocketAddress sender) {
        Message msg;
        try {
            msg = codec.decode(data);
        } catch (IOException | RuntimeException e) {
            System.err.println("Dropped datagram from " + sender + ": " + e.getMessage());
            return;
        }
        try {
            dispatch(msg, sender);
        } catch (IOException e) {
            System.err.println("Handler failed: " + e.getMessage());
        }
    }

    private void dispatch(Message msg, InetSocketAddress from) throws IOException {
        if (msg.id().equals(id)) {                         // my own broadcast coming back
            if (msg.type() == CHAT) listener.onChat(msg.author(), msg.text());   // the author sees it once
            return;
        }
        if (msg.author().equals(name)) {                   // another process using my name
            if (msg.type() == NAME_TAKEN) nameTaken = true;
            else if (msg.type() == JOIN) unicast(from, NAME_TAKEN, "");
            return;
        }
        if (msg.type() != LEAVE && userTable.seen(msg.author(), msg.id(), from, now()))
            listener.onJoined(msg.author());               // any message proves the peer is alive

        switch (msg.type()) {
            case JOIN    -> unicast(from, WELCOME, "");
            case CHAT    -> listener.onChat(msg.author(), msg.text());
            case PRIVATE -> listener.onPrivate(msg.author(), msg.text());
            case LEAVE   -> { if (userTable.remove(msg.author(), msg.id())) listener.onLeft(msg.author()); }
            default      -> {}                             // WELCOME, HEARTBEAT, NAME_TAKEN: nothing more to do
        }
    }

}

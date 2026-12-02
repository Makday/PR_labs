package org.example;

import java.io.OutputStream;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

public class Topic {
    // one subscriber one open HTTP answer that we keep writing into
    public record Connection(OutputStream out, String client) {}

    public final String name;
    public final List<Connection> subscribers = new CopyOnWriteArrayList<>();
    private final List<Message> messages = new ArrayList<>();
    private long lastId = 0;

    public Topic(String name) { this.name = name; }

    // synchronized only one thread at a time may hand out an id
    public synchronized Message add(String sender, String body) {
        Message m = new Message(++lastId, name, sender, body, Instant.now().toString());
        messages.add(m);
        return m;
    }

    public synchronized int size() { return messages.size(); }
}

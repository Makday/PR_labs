package md.utm.broker;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.LinkedBlockingQueue;

import md.utm.core.Message;
import md.utm.core.PublishRequest;

public class Broker {
    private final Map<String, List<Subscriber>> subscribers;
    private final Map<String, Integer> ids;
    private final BlockingQueue<Message> pending;
    private final Thread delivery;

    private final Map<String, List<Message>> history;
    private final Storage storage;

    public Broker(Set<String> topics, Storage storage) throws IOException {
        this.subscribers = new HashMap<>();
        this.ids = new HashMap<>();
        this.pending = new LinkedBlockingQueue<>();

        this.storage = storage;
        this.history = new HashMap<>();

        for (String topic : topics) {
            subscribers.put(topic, new CopyOnWriteArrayList<Subscriber>());
            List<Message> saved = storage.load(topic);
            history.put(topic, saved);
            ids.put(topic, saved.isEmpty() ? 1 : saved.getLast().id() + 1);
        }

        this.delivery = Thread.ofPlatform()
            .name("delivery")
            .daemon()
            .unstarted(this::deliveryLoop);
    }

    public void start() { delivery.start(); }

    public void stop()  { delivery.interrupt(); }
    
    private Message markMessage(PublishRequest request, String topic) {
        int id = ids.get(topic);
        Message msg = new Message(id, topic, LocalDateTime.now(),request.sender(), request.body());
        ids.put(topic, id + 1);
        return msg;
    }

    public synchronized Message publish(PublishRequest request, String topic) throws IOException {
        Message msg = markMessage(request, topic);

        List<Message> list = history.get(topic);
        list.add(msg);
        try {
            storage.save(topic, list);
        } catch (IOException e) {
            list.removeLast();
            ids.put(topic, msg.id());
            throw e;
        }

        pending.add(msg);
        return msg;
    }

    public synchronized Map<String, Integer> sizes() {
        Map<String, Integer> result = new TreeMap<>();
        history.forEach((topic, list) -> result.put(topic, list.size()));
        return result;
    }

    public void subscribe(Subscriber sub, String topic) {
        subscribers.get(topic).add(sub);
    }

    public void unsubscribe(Subscriber sub, String topic) {
        subscribers.get(topic).remove(sub);
    }

    private void deliveryLoop() {
        while (true) {
            Message msg;
            try {
                msg = pending.take();
            } catch (InterruptedException e) {
                return;
            }
             
            List<Subscriber> subs = subscribers.get(msg.topic());

            if (subs.isEmpty()) {
                Log.line("-", msg.topic(), msg.id(), "no subscribers");
            }

            for (Subscriber s : subs) {
                try {
                    s.deliver(msg);
                    Log.line(s.client(), msg.topic(), msg.id(), "delivered");
                } catch (IOException e) {
                    subs.remove(s);
                    s.close();
                    Log.line(s.client(), msg.topic(), msg.id(), "subscriber gone, removed");
                }
            }
        }
    }

    public boolean hasTopic(String topic) {
        return subscribers.containsKey(topic);
    }
}
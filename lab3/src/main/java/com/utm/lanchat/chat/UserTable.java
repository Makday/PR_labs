package com.utm.lanchat.chat;

import java.net.InetSocketAddress;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public class UserTable {
    private final Map<String, Peer> table = new ConcurrentHashMap<>(); // Name -> peer

    public UserTable(){}

    public boolean insert(String name, String id, InetSocketAddress address, long now) {
        Peer old = table.put(name, new Peer(id, address, now));
        return old == null;
    }

    public InetSocketAddress get(String name) {
        Peer peer = table.get(name);
        return peer == null ? null : peer.address();
    }

    public boolean remove(String name) {
        return table.remove(name) != null;
    }

    public boolean seen(String name, String id, InetSocketAddress address, long now) {
        boolean[] isNew = {false};
        table.compute(name, (k, old) -> {
            if (old == null) { isNew[0] = true; return new Peer(id, address, now); }
            return old.id().equals(id) ? new Peer(id, address, now) : old;
        });
        return isNew[0];
    }

    public boolean remove(String name, String id) {
        boolean[] removed = {false};
        table.computeIfPresent(name, (k, p) -> {
            if (p.id().equals(id)) { removed[0] = true; return null; }
            return p;
        });
        return removed[0];
    }

    public List<String> removeExpired(long now, long timeoutMs) {
        List<String> removed = new ArrayList<>();
        for (var entry : table.entrySet()) {
            if (now - entry.getValue().lastHeard() > timeoutMs
                    && table.remove(entry.getKey(), entry.getValue())) {
                removed.add(entry.getKey());
            }
        }
        return removed;
    }

    public Set<String> names() {
        return Set.copyOf(table.keySet());
    }
}
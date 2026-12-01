package com.utm.lanchat;

import java.net.InetSocketAddress;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public class UserTable {
    private final Map<String, InetSocketAddress> table = new ConcurrentHashMap<>(); // Name -> socket

    public UserTable(){}

    public void insert(String name, String IP, int port) {
        table.put(name, new InetSocketAddress(IP, port));
    }

    public void insert(String name, InetSocketAddress address) {
        table.put(name, address);
    }

    public InetSocketAddress get(String name) {
        return table.get(name);
    }

    public void remove(String name) {
        table.remove(name);
    }

    public Set<String> names() {
        return Set.copyOf(table.keySet());
    }
}
package com.utm.lanchat;

import java.net.InetSocketAddress;
import java.util.HashMap;
import java.util.Map;

public class UserTable {
    Map<String, InetSocketAddress> table;// Name -> socket

    public UserTable(){
        this.table = new HashMap<String, InetSocketAddress>();
    }

    public void insert(String name, String IP, int port) {
        table.put(name, new InetSocketAddress(IP, port));
    }

    public void insert(String name, InetSocketAddress address) {
        table.put(name, address);
    }

    public void remove(String name) {
        table.remove(name);
    }
}

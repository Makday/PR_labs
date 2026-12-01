package com.utm.lanchat;

import java.net.InetSocketAddress;

public record Peer(String id, InetSocketAddress address, long lastHeard) {}

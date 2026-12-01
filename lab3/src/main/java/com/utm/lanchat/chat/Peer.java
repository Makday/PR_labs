package com.utm.lanchat.chat;

import java.net.InetSocketAddress;

public record Peer(String id, InetSocketAddress address, long lastHeard) {}

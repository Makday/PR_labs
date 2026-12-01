package com.utm.lanchat.net;

import java.net.InetSocketAddress;

public interface DatagramHandler {
    void onDatagram(byte[] data, InetSocketAddress sender);
}
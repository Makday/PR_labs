package com.utm.lanchat;

import java.net.InetSocketAddress;

public interface DatagramHandler {
    void onDatagram(byte[] data, InetSocketAddress sender);
}
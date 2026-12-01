package com.utm.lanchat.net;

import java.io.IOException;
import java.net.InetSocketAddress;

public interface Transport {
    void start(DatagramHandler handler);
    void broadcast(byte[] data) throws IOException;
    void unicast(InetSocketAddress to, byte[] data) throws IOException;
    void close();
}

package com.utm.lanchat;

import java.io.IOException;
import java.io.PrintWriter;
import java.net.InetSocketAddress;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

import com.utm.lanchat.net.DatagramHandler;
import com.utm.lanchat.net.Transport;
import com.utm.lanchat.protocol.JsonCodec;

public class LoggingTransport implements Transport {
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.SSS");

    private final Transport transport;
    private final InetSocketAddress broadcastAddress;
    private final PrintWriter out;
    private final JsonCodec codec = new JsonCodec();

   public LoggingTransport(Transport transport, int port, Path file) throws IOException {
        this.transport = transport;
        this.broadcastAddress = new InetSocketAddress("255.255.255.255", port);
        this.out = new PrintWriter(Files.newBufferedWriter(file,
                StandardOpenOption.CREATE, StandardOpenOption.APPEND), true);
    }

    @Override
    public void start(DatagramHandler handler) {
        transport.start((data, sender) -> {
            logReceived(sender, data);
            handler.onDatagram(data, sender);
        });
    }

    @Override
    public void broadcast(byte[] data) throws IOException {
        transport.broadcast(data);
        write("SEND", broadcastAddress, kindOf(data), data.length, "");
    }

    @Override
    public void unicast(InetSocketAddress to, byte[] data) throws IOException {
        transport.unicast(to, data);
        write("SEND", to, kindOf(data), data.length, "");
    }

    @Override
    public void close() {
        transport.close();
        out.close();
    }

    private void logReceived(InetSocketAddress from, byte[] data) {
        try {
            write("RECV", from, codec.decode(data).type().name(), data.length, "");
        } catch (IOException | RuntimeException e) {
            write("DROP", from, "INVALID", data.length, " reason=" + clean(e.getMessage()));
        }
    }

    private String kindOf(byte[] data) {
        try {
            return codec.decode(data).type().name();
        } catch (IOException | RuntimeException e) {
            return "UNKNOWN";
        }
    }

    private static String clean(String reason) {
        if (reason == null) return "unknown";
        return reason.lines().findFirst().orElse("").replaceAll("\\p{Cntrl}", "?");
    }

    private synchronized void write(String direction, InetSocketAddress endpoint, String kind, int size, String extra) {
        out.printf("%s %s %s:%d %s %d%s%n", LocalDateTime.now().format(TIME), direction,
                endpoint.getAddress().getHostAddress(), endpoint.getPort(), kind, size, extra);
    }
}

//Path.of("lanchat-" + name + "-" + port + ".log")

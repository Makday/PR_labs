package md.utm.broker.http;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import java.util.concurrent.Executors;
import java.util.stream.Collectors;

import com.sun.net.httpserver.HttpServer;

import md.utm.broker.Broker;
import md.utm.broker.Storage;
import md.utm.broker.auth.Tokens;

public class HttpBrokerMain {
    public static void main() throws IOException {
        InetSocketAddress socket = new InetSocketAddress(8080);
        HttpServer server = HttpServer.create(socket, 0);

        Set<String> topics = loadTopics(Path.of("topics.txt"));
        Tokens tokens = Tokens.load(Path.of("tokens.json"));

        Storage storage = new Storage(Path.of("data"));
        Broker broker = new Broker(topics, storage);
        
        broker.start();

        server.createContext("/topics", new RouteHandler(broker, topics, tokens));
        server.setExecutor(Executors.newVirtualThreadPerTaskExecutor());
        server.start();

        IO.println("Server started on: " + socket.toString());
    }

    private static Set<String> loadTopics(Path file) throws IOException {
        return Files.readAllLines(file).stream()
            .map(String::strip)
            .filter(line -> !line.isEmpty() && !line.startsWith("#"))
            .collect(Collectors.toUnmodifiableSet());
    }
}
package md.utm.broker;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.util.Set;
import java.util.concurrent.Executors;

import com.sun.net.httpserver.HttpServer;

public class Main {
    public static void main() throws IOException {
        IO.println("Server started");
        HttpServer server = HttpServer.create(new InetSocketAddress(8080), 0);

        Set<String> topics = Set.of("grades", "orders", "news");
        Broker broker = new Broker(topics);
        broker.start();

        server.createContext("/topics", new PublishHandler(broker, topics));
        server.setExecutor(Executors.newVirtualThreadPerTaskExecutor());
        server.start();
    }
}
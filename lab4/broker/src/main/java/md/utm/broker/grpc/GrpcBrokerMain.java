package md.utm.broker.grpc;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import java.util.concurrent.Executors;
import java.util.stream.Collectors;

import io.grpc.Server;
import io.grpc.ServerBuilder;
import io.grpc.ServerInterceptors;
import md.utm.broker.Broker;
import md.utm.broker.Storage;
import md.utm.broker.auth.Tokens;

public class GrpcBrokerMain {
    public static void main() throws IOException, InterruptedException {
        Set<String> topics = loadTopics(Path.of("topics.txt"));
        Tokens tokens = Tokens.load(Path.of("tokens.json"));

        Storage storage = new Storage(Path.of("data"));
        Broker broker = new Broker(topics, storage);
        
        broker.start();

        Server server = ServerBuilder.forPort(50051)
            .addService(ServerInterceptors.intercept(new BrokerService(broker, tokens), new TokenInterceptor()))
            .executor(Executors.newVirtualThreadPerTaskExecutor())
            .build()
            .start();
        
        IO.println("gRPC broker listening on: " + server.getPort());
        server.awaitTermination();
    }

    private static Set<String> loadTopics(Path file) throws IOException {
        return Files.readAllLines(file).stream()
            .map(String::strip)
            .filter(line -> !line.isEmpty() && !line.startsWith("#"))
            .collect(Collectors.toUnmodifiableSet());
    }
}
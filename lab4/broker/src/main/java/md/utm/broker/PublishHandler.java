package md.utm.broker;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Set;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;

import md.utm.core.PublishRequest;
import tools.jackson.databind.ObjectMapper;

public class PublishHandler implements HttpHandler{
    private final Broker broker;
    private final Set<String> topics;
    private final ObjectMapper mapper;

    public PublishHandler(Broker broker, Set<String> topics) {
        this.broker = broker;
        this.topics = topics;

        this.mapper = new ObjectMapper();
    }

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        if (!exchange.getRequestMethod().equals("POST")) {
            exchange.getResponseHeaders().set("Allow", "POST");
            exchange.sendResponseHeaders(405, -1);
            exchange.close();
            return;
        }

        String[] parts = exchange.getRequestURI().getPath().split("/");

        if (parts.length != 4 || !parts[3].equals("messages") || parts[2].isBlank()) {
            exchange.sendResponseHeaders(404, -1);
            exchange.close();
            return;
        }

        String topic = parts[2];
        IO.println(topic);

        if (!topics.contains(topic)) {
            exchange.sendResponseHeaders(404, -1);
            exchange.close();
            return;
        }
        
        PublishRequest request = mapper.readValue(exchange.getRequestBody().readAllBytes(), PublishRequest.class);
        broker.publish(request, topic);

        IO.println(request);

        byte[] reply = "ok".getBytes(StandardCharsets.UTF_8);
        exchange.sendResponseHeaders(202, reply.length);
        exchange.getResponseBody().write(reply);
        exchange.close();
    }
}

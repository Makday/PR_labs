package md.utm.broker;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.util.Set;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;

import md.utm.core.Message;
import md.utm.core.PublishRequest;
import tools.jackson.core.JacksonException;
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
        String[] parts = exchange.getRequestURI().getPath().split("/");

        if (parts.length != 4 || parts[2].isBlank() || !topics.contains(parts[2])) {
            exchange.sendResponseHeaders(404, -1);
            exchange.close();
            return;
        }

        String topic = parts[2];
        String method = exchange.getRequestMethod();

        // IO.println(topic); Let as debug artifact for now

        switch (parts[3]) {
            case "messages" -> {
                if (method.equals("POST")) handlePublisher(exchange, topic);
                else methodNotAllowed(exchange, "POST");
            }
            case "stream" -> {
                if (method.equals("GET")) handleSubscriber(exchange, topic);
                else methodNotAllowed(exchange, "GET");
            }
            default -> {
                exchange.sendResponseHeaders(404, -1);
                exchange.close();
            }
        }
    }

    private void handlePublisher(HttpExchange exchange, String topic) throws JacksonException, IOException {
        PublishRequest request = mapper.readValue(exchange.getRequestBody().readAllBytes(), PublishRequest.class);
        Message msg = broker.publish(request, topic);

        byte[] reply = ByteBuffer.allocate(4).putInt(msg.id()).array();

        exchange.sendResponseHeaders(202, reply.length);
        exchange.getResponseBody().write(reply);
        exchange.close();
    }

    private void handleSubscriber(HttpExchange exchange, String topic) throws IOException {
        exchange.getResponseHeaders().set("Content-Type", "application/x-ndjson");
        exchange.sendResponseHeaders(200, 0);
        broker.subscribe(new HttpSubscriber(exchange, mapper), topic);
    }

    private void methodNotAllowed(HttpExchange exchange, String allowed) throws IOException {
        exchange.getResponseHeaders().set("Allow", allowed);
        exchange.sendResponseHeaders(405, -1);
        exchange.close();
    }
}

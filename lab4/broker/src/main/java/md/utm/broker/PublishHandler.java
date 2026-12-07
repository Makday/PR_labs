package md.utm.broker;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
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

        if (parts.length == 2) {
            handleTopics(exchange);
            return;
        }

        if (parts.length != 4 || parts[2].isBlank() || !topics.contains(parts[2])) {
            String topic = parts.length > 2 && !parts[2].isBlank() ? parts[2] : null;
            Log.line(client(exchange), topic, null, "404 " + exchange.getRequestMethod() + " " + exchange.getRequestURI().getPath());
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
                else methodNotAllowed(exchange, topic, "POST");
            }
            case "stream" -> {
                if (method.equals("GET")) handleSubscriber(exchange, topic);
                else methodNotAllowed(exchange, topic, "GET");
            }
            default -> {
                Log.line(client(exchange), topic, null, "404 " + method + " " + exchange.getRequestURI().getPath());
                exchange.sendResponseHeaders(404, -1);
                exchange.close();
            }
        }
    }

    private void handlePublisher(HttpExchange exchange, String topic) throws JacksonException, IOException {
        PublishRequest request;
        try {
            request = mapper.readValue(exchange.getRequestBody().readAllBytes(), PublishRequest.class);
        } catch (JacksonException e) {
            badRequest(exchange, topic, "invalid JSON");
            return;
        }
        if (request.sender() == null || request.sender().isBlank() || request.body() == null) {
            badRequest(exchange, topic, "sender and body are required");
            return;
        }

        Message msg;
        try {
            msg = broker.publish(request, topic);
        } catch (IOException e) {
            Log.line(client(exchange), topic, null, "500 could not save: " + e.getMessage());
            exchange.sendResponseHeaders(500, -1);
            exchange.close();
            return;
        }
        
        Log.line(client(exchange), topic, msg.id(), "202 published by " + msg.sender());

        byte[] reply = mapper.writeValueAsBytes(msg);
        exchange.getResponseHeaders().set("Content-Type", "application/json");
        exchange.sendResponseHeaders(202, reply.length);
        exchange.getResponseBody().write(reply);
        exchange.close();
    }

    private void handleSubscriber(HttpExchange exchange, String topic) throws IOException {
        exchange.getResponseHeaders().set("Content-Type", "application/x-ndjson");
        exchange.sendResponseHeaders(200, 0);
        broker.subscribe(new HttpSubscriber(exchange, mapper), topic);
        Log.line(client(exchange), topic, null, "200 subscribed");
    }

    private void handleTopics(HttpExchange exchange) throws IOException {
        if (!exchange.getRequestMethod().equals("GET")) {
            methodNotAllowed(exchange, null, "GET");
            return;
        }

        byte[] reply = mapper.writeValueAsBytes(broker.sizes());
        exchange.getResponseHeaders().set("Content-Type", "application/json");
        exchange.sendResponseHeaders(200, reply.length);
        exchange.getResponseBody().write(reply);
        exchange.close();
        Log.line(client(exchange), null, null, "200 list topics");
    }

    private void methodNotAllowed(HttpExchange exchange, String topic, String allowed) throws IOException {
        Log.line(client(exchange), topic, null, "405 " + exchange.getRequestMethod() + " not allowed");
        exchange.getResponseHeaders().set("Allow", allowed);
        exchange.sendResponseHeaders(405, -1);
        exchange.close();
    }

    private void badRequest(HttpExchange exchange, String topic, String reason) throws IOException {
        Log.line(client(exchange), topic, null, "400 " + reason);
        byte[] reply = reason.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "text/plain; charset=utf-8");
        exchange.sendResponseHeaders(400, reply.length);
        exchange.getResponseBody().write(reply);
        exchange.close();
    }

    static String client(HttpExchange exchange) {
        var addr = exchange.getRemoteAddress();
        return addr.getAddress().getHostAddress() + ":" + addr.getPort();
    }
}

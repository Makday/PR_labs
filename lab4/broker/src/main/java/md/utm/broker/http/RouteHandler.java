package md.utm.broker.http;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;

import md.utm.broker.Broker;
import md.utm.broker.Log;
import md.utm.broker.auth.Grant;
import md.utm.broker.auth.Tokens;
import md.utm.core.Message;
import md.utm.core.PublishRequest;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

public class RouteHandler implements HttpHandler{
    private final Broker broker;
    private final Set<String> topics;
    private final Tokens tokens;
    private final ObjectMapper mapper;

    private record Route (String method, Pattern path, Action action) {}

    @FunctionalInterface 
    private interface Action {
        void run(HttpExchange exchange, String topic) throws IOException;
    }

    private final List<Route> routes = List.of(
        new Route("GET",  Pattern.compile("^/topics/?$"),                 (ex, t) -> handleTopics(ex)),
        new Route("POST", Pattern.compile("^/topics/([^/]+)/messages/?$"), this::handlePublisher),
        new Route("GET",  Pattern.compile("^/topics/([^/]+)/stream/?$"),   this::handleSubscriber)
    );

    public RouteHandler(Broker broker, Set<String> topics, Tokens tokens) {
        this.broker = broker;
        this.topics = topics;
        this.tokens = tokens;

        this.mapper = new ObjectMapper();
    }

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        String path = exchange.getRequestURI().getPath();
        String method = exchange.getRequestMethod();
        List<String> allowed = new ArrayList<>();

        for (Route r : routes) {
            Matcher m = r.path().matcher(path);
            if (!m.matches()) continue;
            if (!r.method().equals(method)) {
                allowed.add(r.method());
                continue;
            }

            String topic = m.groupCount() > 0 ? m.group(1) : null;
            if (topic != null && !topics.contains(topic)) { notFound(exchange, topic); return; }
            r.action().run(exchange, topic);
            return;
        }

        if (!allowed.isEmpty()) methodNotAllowed(exchange, null, String.join(", ", allowed));
        else notFound(exchange, null);
    }

    private void handlePublisher(HttpExchange exchange, String topic) throws JacksonException, IOException {
        Grant grant = tokens.find(bearerToken(exchange));
        if (grant == null) {
            exchange.getResponseHeaders().set("WWW-Authenticate", "Bearer");
            reject(exchange, topic, 401, "missing or unknown token");
            return;
        }
        if (!grant.allows(topic)) {
            reject(exchange, topic, 403, grant.publisher() + " may not publish to " + topic);
            return;
        }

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
        if (!request.sender().equals(grant.publisher())) {
            reject(exchange, topic, 403, "token belongs to " + grant.publisher() + ", not " + request.sender());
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
        reject(exchange, topic, 400, reason);
    }

    // error status + reason as text, logged
    private void reject(HttpExchange exchange, String topic, int status, String reason) throws IOException {
        Log.line(client(exchange), topic, null, status + " " + reason);
        byte[] reply = reason.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "text/plain; charset=utf-8");
        exchange.sendResponseHeaders(status, reply.length);
        exchange.getResponseBody().write(reply);
        exchange.close();
    }

    // "Authorization: Bearer abc" → "abc"; anything else → null
    private static String bearerToken(HttpExchange exchange) {
        String header = exchange.getRequestHeaders().getFirst("Authorization");
        if (header == null || !header.regionMatches(true, 0, "Bearer ", 0, 7)) return null;
        return header.substring(7).strip();
    }

    static String client(HttpExchange exchange) {
        var addr = exchange.getRemoteAddress();
        return addr.getAddress().getHostAddress() + ":" + addr.getPort();
    }

    private void notFound(HttpExchange exchange, String topic) throws IOException {
        Log.line(client(exchange), topic, null,
            "404 " + exchange.getRequestMethod() + " " + exchange.getRequestURI().getPath());
        exchange.sendResponseHeaders(404, -1);
        exchange.close();
    }
}

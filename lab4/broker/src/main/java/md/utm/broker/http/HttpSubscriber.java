package md.utm.broker.http;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;

import com.sun.net.httpserver.HttpExchange;

import md.utm.broker.Subscriber;
import md.utm.core.Message;
import tools.jackson.databind.ObjectMapper;

public class HttpSubscriber implements Subscriber{
    private final HttpExchange exchange;
    private final ObjectMapper mapper;
    
    public HttpSubscriber(HttpExchange exchange, ObjectMapper mapper) {
        this.exchange = exchange;
        this.mapper = mapper;
    }

    public String client() { return RouteHandler.client(exchange); }

    public void deliver(Message m) throws IOException {
        OutputStream out = exchange.getResponseBody();
        out.write((mapper.writeValueAsString(m) + "\n").getBytes(StandardCharsets.UTF_8));
        out.flush();
    }

    public void close() {
        exchange.close();
    }
}

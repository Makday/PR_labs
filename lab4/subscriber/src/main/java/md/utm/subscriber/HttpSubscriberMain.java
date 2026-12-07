package md.utm.subscriber;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpResponse.BodyHandlers;
import java.time.Duration;
import java.util.stream.Stream;

import md.utm.core.Message;
import tools.jackson.databind.ObjectMapper;

public class HttpSubscriberMain {
    public static void main(String[] args) throws IOException, InterruptedException {
        if (args.length < 2) {
            System.err.println("Usage: java subscriber <broker_address> <topic>");
            System.exit(1);
        }

        String socket = args[0];
        String topic = args[1];

        HttpClient client = HttpClient.newHttpClient();

        HttpRequest request = HttpRequest.newBuilder()
            .uri(URI.create("http://" + socket + "/topics/" + topic + "/stream"))
            .timeout(Duration.ofMinutes(1))
            .header("Accept", "application/json")
            .GET()
            .build();

        HttpResponse<Stream<String>> response = client.send(request, BodyHandlers.ofLines());

        if (response.statusCode() != 200) {
            System.err.println("subscribe failed: " + response.statusCode());
            System.exit(1);
        }

        ObjectMapper mapper = new ObjectMapper();

        response.body().forEach(line -> {
            Message m = mapper.readValue(line, Message.class);
            IO.println("[" + m.topic() + "] " + m.sender() + ": " + m.body());
        });

        IO.println("broker closed the stream");
    }
}

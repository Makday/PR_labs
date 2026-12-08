package md.utm.publisher.http;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpResponse.BodyHandlers;
import java.time.Duration;

import md.utm.publisher.Publisher;

public class HttpPublisher extends Publisher{
    private HttpClient client;

    public HttpPublisher(String socket, String topic, String name, String token) {
        super(socket, topic, name, token);

        this.client = HttpClient.newHttpClient();
    }

    public String publish(String body) throws IOException, InterruptedException {
        HttpRequest.Builder builder = HttpRequest.newBuilder()
            .uri(URI.create("http://" + socket + "/topics/" + topic + "/messages"))
            .timeout(Duration.ofMinutes(1))
            .header("Content-Type", "application/json")
            .POST(HttpRequest.BodyPublishers.ofString(body));

        if (token != null) {
            builder.header("Authorization", "Bearer " + token);
        }

        HttpRequest request = builder.build();

        HttpResponse<String> response = client.send(request, BodyHandlers.ofString());

        if (response.statusCode() == 202) {
            return "published: " + response.body();
        }
        return "rejected (" + response.statusCode() + "): " + response.body();
    }
}

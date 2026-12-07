package md.utm.publisher;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpResponse.BodyHandlers;
import java.time.Duration;

public class HttpPublisher extends Publisher{
    private HttpClient client;

    public HttpPublisher(String socket, String topic, String name) {
        super(socket, topic, name);

        this.client = HttpClient.newBuilder().build();
    }

    public String publish(String body) throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder()
            .uri(URI.create("http://" + socket + "/topics/" + topic + "/messages"))
            .timeout(Duration.ofMinutes(1))
            .header("Content-Type", "application/json")
            .POST(HttpRequest.BodyPublishers.ofString(body))
            .build();

        HttpResponse<String> response = client.send(request, BodyHandlers.ofString());

        if (response.statusCode() == 202) {
            return "published: " + response.body();
        }
        return "rejected (" + response.statusCode() + "): " + response.body();
    }
}

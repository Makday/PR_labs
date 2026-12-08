package md.utm.publisher;

import java.io.IOException;

public abstract class Publisher {
    protected final String socket;
    protected final String topic;
    protected final String name;
    protected final String token;


    public Publisher(String socket, String topic, String name, String token) {
        this.socket = socket;
        this.topic = topic;
        this.name = name;
        this.token = token;
    }

    public abstract String publish(String body) throws IOException, InterruptedException;
}

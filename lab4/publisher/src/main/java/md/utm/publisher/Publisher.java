package md.utm.publisher;

import java.io.IOException;

public abstract class Publisher {
    protected final String socket;
    protected final String topic;
    protected final String name;


    public Publisher(String socket, String topic, String name) {
        this.socket = socket;
        this.topic = topic;
        this.name = name;
    }

    public abstract String publish(String body) throws IOException, InterruptedException;
}

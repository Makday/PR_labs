package md.utm.publisher.grpc;

import java.io.IOException;

import md.utm.core.PublishRequest;
import md.utm.publisher.Publisher;
import tools.jackson.databind.ObjectMapper;

public class GrpcPublisherMain {
    public static void main(String[] args) throws IOException, InterruptedException {
        if (args.length < 3) {
            System.err.println("Usage: java publisher <broker_address> <topic> <user_name>");
            System.exit(1);
        }

        String socket = args[0];
        String topic = args[1];
        String name = args[2];
        String token = System.getenv("BROKER_TOKEN");
        if (token == null) {
            System.err.println("warning: BROKER_TOKEN not set, the broker will reject publishes (401)");
        }

        ObjectMapper mapper = new ObjectMapper();
        Publisher publisher = new GrpcPublisher(socket, topic, name, token);

        String line;
        String body;
        String response;
        while ((line = IO.readln()) != null) {
            body = mapper.writeValueAsString(new PublishRequest(name, line));
            try {
                response = publisher.publish(body);
                IO.println(response);
            } catch (IOException e) {
                IO.println("not sent, broker unreachable: " + e);
            }
        }
    }   
}

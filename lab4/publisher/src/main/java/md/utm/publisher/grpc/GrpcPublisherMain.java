package md.utm.publisher.grpc;

import java.io.IOException;

import md.utm.publisher.Publisher;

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
            System.err.println("warning: BROKER_TOKEN not set, the broker will reject publishes (UNAUTHENTICATED)");
        }

        Publisher publisher = new GrpcPublisher(socket, topic, name, token);

        String line;
        String response;
        while ((line = IO.readln()) != null) {
            // gRPC: the plain line is the body; GrpcPublisher builds the protobuf message
            try {
                response = publisher.publish(line);
                IO.println(response);
            } catch (IOException e) {
                IO.println("not sent, broker unreachable: " + e);
            }
        }
    }
}

package md.utm.subscriber;

import java.io.IOException;
import java.util.Iterator;

import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;
import io.grpc.StatusRuntimeException;
import md.utm.core.grpc.BrokerGrpc;
import md.utm.core.grpc.Message;
import md.utm.core.grpc.SubscribeRequest;

public class GrpcSubscriberMain {
     public static void main(String[] args) throws IOException, InterruptedException {
        if (args.length < 2) {
            System.err.println("Usage: java subscriber <broker_address> <topic>");
            System.exit(1);
        }

        String socket = args[0];
        String topic = args[1];

        ManagedChannel channel = ManagedChannelBuilder.forTarget(socket).usePlaintext().build();
        BrokerGrpc.BrokerBlockingStub stub = BrokerGrpc.newBlockingStub(channel);


        SubscribeRequest request = SubscribeRequest.newBuilder().setTopic(topic).build();
        Iterator<Message> messages = stub.subscribe(request);

        try {
            while (messages.hasNext()) {
                Message m = messages.next();
                IO.println("[" + m.getTopic() + "] " + m.getSender() + ": " + m.getBody());
            }
            IO.println("broker closed the stream");
        } catch (StatusRuntimeException e) {
            IO.println("stream ended: " + e.getStatus().getCode() + " " + e.getStatus().getDescription());
        }
        channel.shutdownNow();
    }
}

package md.utm.broker.grpc;

import io.grpc.stub.ServerCallStreamObserver;
import io.grpc.stub.StreamObserver;
import md.utm.broker.Broker;
import md.utm.broker.Log;
import md.utm.core.Message;
import md.utm.core.grpc.BrokerGrpc;
import md.utm.core.grpc.ListTopicsReply;
import md.utm.core.grpc.ListTopicsRequest;
import md.utm.core.grpc.PublishReply;
import md.utm.core.grpc.PublishRequest;
import md.utm.core.grpc.SubscribeRequest;
import md.utm.broker.Subscriber;
import md.utm.broker.auth.Grant;
import md.utm.broker.auth.Tokens;

import java.io.IOException;

import io.grpc.Status;

public class BrokerService extends BrokerGrpc.BrokerImplBase {
    private final Broker broker;
    private final Tokens tokens;

    public BrokerService(Broker broker, Tokens tokens) {
        this.broker = broker;
        this.tokens = tokens;
    }

    @Override
    public void listTopics(ListTopicsRequest request, StreamObserver<ListTopicsReply> out) {
        ListTopicsReply.Builder reply = ListTopicsReply.newBuilder();
        broker.sizes().forEach(reply::putSizes);
        out.onNext(reply.build());
        out.onCompleted();
    }

    @Override
    public void publish(PublishRequest request, StreamObserver<PublishReply> out) {
        String topic = request.getTopic();

        if (!broker.hasTopic(topic)) {
            reject(out, topic, Status.NOT_FOUND, "No such topic");
            return;
        }

        Grant grant = tokens.find(Tokens.bearer(TokenInterceptor.AUTH.get()));
        if (grant == null) {
            reject(out, topic, Status.UNAUTHENTICATED, "missing or unknown token");
            return;
        }
        if (!grant.allows(topic)) {
            reject(out, topic, Status.PERMISSION_DENIED, grant.publisher() + " may not publish to " + topic);
            return;
        }

        if (request.getSender().isBlank() || request.getBody().isBlank()) {
            reject(out, topic, Status.INVALID_ARGUMENT, "sender and body are required");
            return;
        }

        if (!request.getSender().equals(grant.publisher())) {
            reject(out, topic, Status.PERMISSION_DENIED,
                "token belongs to " + grant.publisher() + ", not " + request.getSender());
            return;
        }

        Message msg;
        try {
            msg = broker.publish(new md.utm.core.PublishRequest(request.getSender(), request.getBody()), topic);
        } catch (IOException e) {
            reject(out, topic, Status.INTERNAL, "could not save: " + e.getMessage());
            return;
        }
        Log.line(TokenInterceptor.CLIENT.get(), topic, msg.id(), "OK published by " + msg.sender());

        out.onNext(PublishReply.newBuilder().setId(msg.id()).build());
        out.onCompleted();
    }

    @Override
    public void subscribe(SubscribeRequest request, StreamObserver<md.utm.core.grpc.Message> out) {
        String topic = request.getTopic();

        if (!broker.hasTopic(topic)) {
            reject(out, topic, Status.NOT_FOUND, "No such topic");
            return;
        }
        
        ServerCallStreamObserver<md.utm.core.grpc.Message> stream = (ServerCallStreamObserver<md.utm.core.grpc.Message>) out;
        Subscriber sub = new GrpcSubscriber(stream, TokenInterceptor.CLIENT.get());

        stream.setOnCancelHandler(() -> {
            broker.unsubscribe(sub, topic);
            Log.line(sub.client(), topic, null, "unsubscribed (cancelled)");
        });

        broker.subscribe(sub, topic);
        Log.line(sub.client(), topic, null, "OK subscribed");
    }

    private static void reject(StreamObserver<?> out, String topic, Status status, String reason) {
        Log.line(TokenInterceptor.CLIENT.get(), topic, null, status.getCode() + " " + reason);
        out.onError(status.withDescription(reason).asRuntimeException());
    }
}
package md.utm.broker.grpc;

import java.io.IOException;
import java.time.Instant;
import java.time.ZoneId;

import com.google.protobuf.Timestamp;

import io.grpc.StatusRuntimeException;
import io.grpc.stub.ServerCallStreamObserver;
import md.utm.broker.Subscriber;
import md.utm.core.Message;

public class GrpcSubscriber implements Subscriber{
    private final ServerCallStreamObserver<md.utm.core.grpc.Message> out;
    private final String client;

    public GrpcSubscriber(ServerCallStreamObserver<md.utm.core.grpc.Message> out, String client) {
        this.out = out;
        this.client = client;
    }

    @Override
    public String client() {
        return client;
    }

    @Override
    public void deliver(Message msg) throws IOException {
        if (out.isCancelled()) {
            throw new IOException("subscriber died");
        }
        
        try {
            md.utm.core.grpc.Message protoMsg = toProto(msg);
            out.onNext(protoMsg);
        } catch (StatusRuntimeException e) {
            throw new IOException("subscriber died", e);
        }   
    }

    @Override
    public void close() {
        try { out.onCompleted(); } catch (RuntimeException ignored) { }
    }

    static md.utm.core.grpc.Message toProto(Message m) {
        Instant t = m.time().atZone(ZoneId.systemDefault()).toInstant();
        return md.utm.core.grpc.Message.newBuilder()
            .setId(m.id())
            .setTopic(m.topic())
            .setSender(m.sender())
            .setBody(m.body())
            .setTime(Timestamp.newBuilder().setSeconds(t.getEpochSecond()).setNanos(t.getNano()))
            .build();
    }
}

package md.utm.publisher.grpc;

import java.io.IOException;

import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;
import io.grpc.Metadata;
import io.grpc.StatusRuntimeException;
import io.grpc.stub.MetadataUtils;
import md.utm.core.grpc.BrokerGrpc;
import md.utm.core.grpc.PublishReply;
import md.utm.core.grpc.PublishRequest;
import md.utm.publisher.Publisher;
import io.grpc.Status;

public class GrpcPublisher extends Publisher {
    private BrokerGrpc.BrokerBlockingStub stub;

    public GrpcPublisher(String socket, String topic, String name, String token) {
        super(socket, topic, name, token);

        ManagedChannel channel = ManagedChannelBuilder.forTarget(socket).usePlaintext().build();
        BrokerGrpc.BrokerBlockingStub s = BrokerGrpc.newBlockingStub(channel);

         if (token != null) {
            Metadata md = new Metadata();
            md.put(Metadata.Key.of("authorization", Metadata.ASCII_STRING_MARSHALLER), "Bearer " + token);
            s = s.withInterceptors(MetadataUtils.newAttachHeadersInterceptor(md));
        }

        this.stub = s;
    }

    @Override
    public String publish(String body) throws IOException {
        PublishRequest request = PublishRequest.newBuilder()
            .setSender(name)
            .setBody(body)
            .setTopic(topic)
            .build();

         try {
            PublishReply reply = stub.publish(request);
            return "published #" + reply.getId();
        } catch (StatusRuntimeException e) {
            if (e.getStatus().getCode() == Status.Code.UNAVAILABLE) {
                throw new IOException("broker unreachable", e);
            }
            return "rejected (" + e.getStatus().getCode() + "): " + e.getStatus().getDescription();
        }
    } 
}

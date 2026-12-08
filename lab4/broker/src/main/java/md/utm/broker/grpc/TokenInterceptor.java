package md.utm.broker.grpc;

import io.grpc.Context;
import io.grpc.Contexts;
import io.grpc.Grpc;
import io.grpc.Metadata;
import io.grpc.ServerCall;
import io.grpc.ServerCallHandler;
import io.grpc.ServerInterceptor;

// Copies the "authorization" metadata and the client's address of each call
// to where BrokerService can read them.
public class TokenInterceptor implements ServerInterceptor {
    static final Context.Key<String> AUTH = Context.key("authorization");
    static final Context.Key<String> CLIENT = Context.key("client");
    private static final Metadata.Key<String> HEADER =
        Metadata.Key.of("authorization", Metadata.ASCII_STRING_MARSHALLER);

    @Override
    public <Q, A> ServerCall.Listener<Q> interceptCall(ServerCall<Q, A> call, Metadata headers,
                                                      ServerCallHandler<Q, A> next) {
        // "/127.0.0.1:54321" → "127.0.0.1:54321"
        String client = String.valueOf(call.getAttributes().get(Grpc.TRANSPORT_ATTR_REMOTE_ADDR)).replaceFirst("^/", "");
        Context ctx = Context.current()
            .withValue(AUTH, headers.get(HEADER))
            .withValue(CLIENT, client);
        return Contexts.interceptCall(ctx, call, headers, next);
    }
}

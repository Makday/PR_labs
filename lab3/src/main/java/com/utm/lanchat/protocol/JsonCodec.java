package com.utm.lanchat.protocol;

import java.io.IOException;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

public class JsonCodec implements Codec{
    private final ObjectMapper mapper;
 
    public JsonCodec() {
        mapper = new ObjectMapper();
    }

    public byte[] encode(Message msg) {
        try {
            return mapper.writeValueAsBytes(msg);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("cannot encode message", e);
        }
    }

    public Message decode(byte[] data) throws IOException {
        Message msg = mapper.readValue(data, Message.class);
        validate(msg);
        return msg;
    }

    private void validate(Message msg) {
        if (msg == null) throw new IllegalArgumentException("empty message");
        if (!Protocol.APP.equals(msg.app())) throw new IllegalArgumentException("not a lanchat message");
        if (msg.type() == null) throw new IllegalArgumentException("missing type");
        if (msg.id() == null) throw new IllegalArgumentException("missing id");
        Protocol.checkName(msg.author());
        Protocol.checkLength(msg.text());
    }
}

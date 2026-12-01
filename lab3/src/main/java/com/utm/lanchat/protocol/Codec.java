package com.utm.lanchat.protocol;

import java.io.IOException;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.utm.lanchat.chat.Chat;

public class Codec {
    private static final String APP = "lanchat";
    private final ObjectMapper mapper;
 
    public Codec() {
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
        if (!APP.equals(msg.app())) throw new IllegalArgumentException("not a lanchat message");
        if (msg.type() == null) throw new IllegalArgumentException("missing type");
        if (msg.id() == null) throw new IllegalArgumentException("missing id");
        // TODO: validate the name as well, I have not implemented shit for it
        if (msg.text() != null && msg.text().length() > Chat.MESSAGE_LIMIT) throw new IllegalArgumentException("text too long");
    }
}

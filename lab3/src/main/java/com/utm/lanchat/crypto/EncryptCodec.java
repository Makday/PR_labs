package com.utm.lanchat.crypto;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

import com.utm.lanchat.protocol.Codec;
import com.utm.lanchat.protocol.Message;
import com.utm.lanchat.protocol.MessageType;
import com.utm.lanchat.protocol.Protocol;

public class EncryptCodec implements Codec {
    private final Codec codec;
    private final Crypto crypto;

    public EncryptCodec(Codec codec, Crypto crypto) {
        this.codec = codec;
        this.crypto = crypto;
    }

    @Override
    public byte[] encode(Message msg) {
        if (msg.type() == MessageType.PRIVATE)
            msg = withText(msg, crypto.encrypt(msg.text(), aad(msg)));
        return codec.encode(msg);
    }

    @Override
    public Message decode(byte[] data) throws IOException {
        Message msg = codec.decode(data);
        if (msg.type() == MessageType.PRIVATE)
            msg = withText(msg, crypto.decrypt(msg.text(), aad(msg)));
        Protocol.checkLength(msg.text());
        return msg;
    }

    private static Message withText(Message m, String text) {
        return new Message(m.app(), m.type(), m.id(), m.author(), text);
    }

    private static byte[] aad(Message m) {
        return (m.type() + "|" + m.author()).getBytes(StandardCharsets.UTF_8);
    }
}
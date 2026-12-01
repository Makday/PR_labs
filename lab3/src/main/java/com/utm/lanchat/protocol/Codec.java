package com.utm.lanchat.protocol;

import java.io.IOException;

public interface Codec {
    byte[] encode(Message msg);
    Message decode(byte[] data) throws IOException;
}
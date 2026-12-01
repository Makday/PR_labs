package com.utm.lanchat.protocol;

public record Message(String app, MessageType type, String id, String author, String text) {
    public Message {
        if (text == null) text = "";
    }
}

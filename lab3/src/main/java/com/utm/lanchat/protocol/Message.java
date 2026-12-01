package com.utm.lanchat.protocol;

public record Message(String app, MessageType type, String id, String author, String text) {}

package com.utm.lanchat;

public record Message(String app, MessageType type, String id, String author, String text) {}

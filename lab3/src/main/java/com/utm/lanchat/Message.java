package com.utm.lanchat;

public record Message(String app, MessageType type, String author, String text) {}

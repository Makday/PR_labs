package org.example;

// Message.java
public record Message(long id, String topic, String sender, String body, String time) {}

package md.utm.core;

import java.time.LocalDateTime;

public record Message(int Id, String topic, LocalDateTime time, String sender, String body) {}

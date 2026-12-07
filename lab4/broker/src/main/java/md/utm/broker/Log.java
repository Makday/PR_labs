package md.utm.broker;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public final class Log {
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.SSS");

    private Log() {}

    public static synchronized void line(String client, String topic, Object id, String result) {
        System.out.printf("%s  %-21s  %-8s  %-5s  %s%n",
            LocalDateTime.now().format(TIME),
            client,
            topic == null ? "-" : topic,
            id == null ? "-" : id,
            result);
    }
}

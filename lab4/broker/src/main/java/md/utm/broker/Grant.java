package md.utm.broker;

import java.util.Set;

public record Grant(String publisher, Set<String> topics) {
    public boolean allows(String topic) {
        return topics.contains(topic);
    }
}

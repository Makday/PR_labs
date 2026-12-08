package md.utm.broker.auth;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Map;

import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

public class Tokens {
    private final Map<String, Grant> grants;

    private Tokens(Map<String, Grant> grants) {
        this.grants = Map.copyOf(grants);
    }

    public static Tokens load(Path file) throws IOException {
        Map<String, Grant> grants = new ObjectMapper()
            .readValue(file.toFile(), new TypeReference<Map<String, Grant>>() {});
        return new Tokens(grants);
    }

    public Grant find(String token) {
        return token == null ? null : grants.get(token);
    }

    // "Bearer abc" → "abc"; anything else (null, "Basic …") → null
    public static String bearer(String header) {
        if (header == null || !header.regionMatches(true, 0, "Bearer ", 0, 7)) return null;
        return header.substring(7).strip();
    }
}

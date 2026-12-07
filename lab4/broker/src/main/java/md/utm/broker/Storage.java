package md.utm.broker;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;

import md.utm.core.Message;
import tools.jackson.databind.ObjectMapper;

public class Storage {
    private final Path dir;
    private final ObjectMapper mapper = new ObjectMapper();

    public Storage(Path dir) throws IOException {
        this.dir = dir;
        Files.createDirectories(dir);
    }
    
    public List<Message> load(String topic) throws IOException {
        Path file = dir.resolve(topic + ".json");
        if (!Files.exists(file)) return new ArrayList<>();
        return new ArrayList<>(List.of(mapper.readValue(file.toFile(), Message[].class)));
    }

    public void save(String topic, List<Message> messages) throws IOException {
        Path file = dir.resolve(topic + ".json");
        Path tmp  = dir.resolve(topic + ".json.tmp");
        Files.write(tmp, mapper.writeValueAsBytes(messages));
        Files.move(tmp, file,
            StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
    }
}

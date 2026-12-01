package com.utm.lanchat.ui;

import java.io.IOException;
import java.util.Map;

import com.utm.lanchat.chat.Chat;

@FunctionalInterface
interface Command { void run(String args) throws IOException; }

public class Cli {
    private final Chat chat;
    private boolean running = true;

    private final Map<String, Command> commands;

    public Cli(Chat chat) {
        this.chat = chat;
        this.commands = Map.of(
            "quit",  args -> running = false,
            "msg",   this::msg,
            "users", args -> chat.printUsers()
        );
    }

    public void run() throws IOException {
        String line;
        while (running && (line = IO.readln()) != null) {
            line = line.strip();
            if (line.isEmpty()) continue;
            try {
                if (line.startsWith("/")) execute(line.substring(1));
                else chat.sendChat(line);
            } catch (IllegalArgumentException | IOException e) {
                System.err.println("error: " + e.getMessage());
            }
        }
        chat.quit();
    }

    private void execute(String line) throws IOException {
        String[] parts = line.split("\\s+", 2);
        var handler = commands.get(parts[0]);
        if (handler == null) throw new IllegalArgumentException("unknown command: /" + parts[0]);
        handler.run(parts.length > 1 ? parts[1] : "");
    }

    private void msg(String args) throws IOException {
        String[] parts = args.split("\\s+", 2);
        if (parts.length < 2 || parts[1].isBlank())
            throw new IllegalArgumentException("usage: /msg <name> <text>");
        chat.sendPrivate(parts[0], parts[1]);
    }
}

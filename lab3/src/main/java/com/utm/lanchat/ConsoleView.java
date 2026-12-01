package com.utm.lanchat;

import java.util.Set;

public class ConsoleView implements ChatListener {
    @Override
    public void onChat(String author, String text) {
        IO.println("[general] " + author + ": " + text);
    }

    public void onPrivate(String author, String text) {
        IO.println("[private] " + author + ": " + text);
    }
     
    public void onJoined(String name) {
        IO.println("* " + name + " joined the chat");
    }

    public void onLeft(String name) {
        IO.println("* " + name + " left the chat");
    }

    public void onUsers(Set<String> names) {
        IO.println(names.isEmpty() ? "* nobody else is online" : "* online: " + String.join(", ", names));
    }
}

package com.utm.lanchat.ui;

import java.util.Set;

import com.utm.lanchat.chat.ChatListener;

public class ConsoleView implements ChatListener {
    @Override
    public void onChat(String author, String text) {
        IO.println("[general] " + author + ": " + text);
    }

    @Override
    public void onPrivate(String author, String text) {
        IO.println("[private] " + author + ": " + text);
    }
     
    @Override
    public void onJoined(String name) {
        IO.println("* " + name + " joined the chat");
    }

    @Override
    public void onLeft(String name) {
        IO.println("* " + name + " left the chat");
    }

    @Override
    public void onUsers(Set<String> names) {
        IO.println(names.isEmpty() ? "* nobody else is online" : "* online: " + String.join(", ", names));
    }
}

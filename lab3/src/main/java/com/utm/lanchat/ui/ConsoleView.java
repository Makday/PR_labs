package com.utm.lanchat.ui;

import java.util.Set;

import com.utm.lanchat.chat.ChatListener;

public class ConsoleView implements ChatListener {
    public static final String RESET = "\u001B[0m";

    public static final String YELLOW = "\u001B[33m";
    public static final String BLUE = "\u001B[34m";

    @Override
    public void onChat(String author, String text) {
        IO.println("[general] " + author + ": " + text);
    }

    @Override
    public void onPrivate(String author, String text) {
        IO.println(BLUE + "[private] " + author + ": " + text + RESET);
    }
     
    @Override
    public void onJoined(String name) {
        IO.println(YELLOW + "* " + name + " joined the chat" + RESET);
    }

    @Override
    public void onLeft(String name) {
        IO.println(YELLOW + "* " + name + " left the chat" + RESET);
    }

    @Override
    public void onUsers(Set<String> names) {
        String output = names.isEmpty() ? "* nobody else is online" : "* online: " + String.join(", ", names); 
        IO.println(YELLOW + output + RESET);
    }
}

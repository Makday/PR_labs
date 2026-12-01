package com.utm.lanchat.chat;

import java.util.Set;

public interface ChatListener {
    void onChat(String author, String text);
    void onPrivate(String author, String text);
    void onJoined(String name);
    void onLeft(String name);
    void onUsers(Set<String> names);
}

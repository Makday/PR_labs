package com.utm.lanchat;

import com.utm.lanchat.chat.Chat;
import com.utm.lanchat.ui.Cli;

public class Main {

    static final int MAX_NAME_LENGTH = 20;

    static boolean isAllowedChar(char c) {
        return (c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z')
            || (c >= '0' && c <= '9') || c == '_' || c == '-';
    }

    static String parseName(String name) {
        if (name.isEmpty() || name.length() > MAX_NAME_LENGTH)
            throw new IllegalArgumentException("name must be 1-" + MAX_NAME_LENGTH + " characters long");

        for (char c : name.toCharArray()) {
            if (!isAllowedChar(c))
                throw new IllegalArgumentException("name contains invalid character '" + c + "' (allowed: A-Z a-z 0-9 _ -)");
        }
        return name;
    }

    static int parsePort(String s) {
        int port;

        try {
            port = Integer.parseInt(s);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("port must be a number");
        }

        if (port < 1024 || port > 65535)
            throw new IllegalArgumentException("port must be between 1024 and 65535");
        return port;
    }

    public static void main(String[] args) throws Exception{
        try {
            if (args.length < 2) throw new IllegalArgumentException("missing arguments");
            String name = parseName(args[0]);
            int port = parsePort(args[1]);
            System.out.println("lanchat starting as " + name + " on port " + port);

            Chat chat = new Chat(name, port);
            chat.start();      // receivers first
            chat.join();       // try to join the chat
            //chat.sendChat("Something like a test string");
            new Cli(chat).run();
        } catch (IllegalArgumentException e) {
            System.err.println("error: " + e.getMessage());
            System.err.println("usage: java lanchat <name> <port>");
            System.exit(1);
        }
    }
}

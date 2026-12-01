package com.utm.lanchat.protocol;

public final class Protocol {
    public static final String APP = "lanchat";
    public static final int MESSAGE_LIMIT = 500;
    public static final int MAX_NAME_LENGTH = 20;
    static final int MIN_PASSPHRASE_LENGTH = 8;

    private Protocol() {}

    public static String checkName(String name) {
        if (name == null || name.isEmpty() || name.length() > MAX_NAME_LENGTH)
            throw new IllegalArgumentException("name must be 1-" + MAX_NAME_LENGTH + " characters long");
        for (char c : name.toCharArray()) {
            if (!isAllowedChar(c)) throw new IllegalArgumentException("name contains invalid character '" + c + "'");
        }
        return name;
    }

    public static String checkPass(String pass) {
        if (pass == null || pass.isEmpty() || pass.length() < MIN_PASSPHRASE_LENGTH)
            throw new IllegalArgumentException("passphrase must be at least " + MIN_PASSPHRASE_LENGTH + " characters long");
        return pass;
    }

    public static void checkLength(String text) {
        if (text.length() > MESSAGE_LIMIT)
            throw new IllegalArgumentException("message too long (" + text.length() + " > " + MESSAGE_LIMIT + ")");
    }

    private static boolean isAllowedChar(char c) {
        return (c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z')
            || (c >= '0' && c <= '9') || c == '_' || c == '-';
    }
}
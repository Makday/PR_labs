package com.utm.lanchat;

import java.nio.file.Path;

import com.utm.lanchat.chat.Chat;
import com.utm.lanchat.crypto.Crypto;
import com.utm.lanchat.crypto.EncryptCodec;
import com.utm.lanchat.net.Transport;
import com.utm.lanchat.net.UdpTransport;
import com.utm.lanchat.protocol.Codec;
import com.utm.lanchat.protocol.JsonCodec;
import com.utm.lanchat.protocol.Protocol;
import com.utm.lanchat.ui.Cli;
import com.utm.lanchat.ui.ConsoleView;

public class Main {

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
            if (args.length < 3) throw new IllegalArgumentException("missing arguments");
            String name = Protocol.checkName(args[0]);
            int port = parsePort(args[1]);
            String passphrase = Protocol.checkPass(args[2]);

            System.out.println("lanchat starting as " + name + " on port " + port);

            Crypto crypto = new Crypto(passphrase);
            Codec codec = new EncryptCodec(new JsonCodec(), crypto);
            Transport transport = new LoggingTransport(
                new UdpTransport(port),
                port,
                Path.of("lanchat-" + name + "-" + port + ".log"));

            Chat chat = new Chat(name, port, new ConsoleView(), transport, codec);
            
            chat.start();
            chat.join();
            new Cli(chat).run();

        } catch (IllegalArgumentException e) {
            System.err.println("error: " + e.getMessage());
            System.err.println("usage: java lanchat <name> <port> <passphrase>");
            System.exit(1);
        } catch (IllegalStateException e) {
            System.err.println("error: " + e.getMessage());
            System.exit(1);
        }
    }
}

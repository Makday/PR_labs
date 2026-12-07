package md.utm.broker;

import java.io.IOException;

import md.utm.core.Message;

public interface Subscriber {
    public String client();
    public void deliver(Message m) throws IOException;
    public void close();
}

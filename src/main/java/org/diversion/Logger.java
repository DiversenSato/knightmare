package org.diversion;

public class Logger {
    private final String tag;

    public Logger(String tag) {
        this.tag = tag;
    }

    public void log(Object message) {
        for (String line : message.toString().split("\n")) {
            System.out.println("[" + tag + "] " + line.stripTrailing());
        }
    }
}

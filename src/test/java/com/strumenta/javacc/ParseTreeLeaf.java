package com.strumenta.javacc;

/**
 * Simple parse tree leaf representation for testing purposes.
 */
public class ParseTreeLeaf {
    private final String type;
    private final String text;

    public ParseTreeLeaf(String type, String text) {
        this.type = type;
        this.text = text;
    }

    public String getType() {
        return type;
    }

    public String getText() {
        return text;
    }

    @Override
    public String toString() {
        return toString(0);
    }

    public String toString(int indent) {
        return "  ".repeat(indent) + "T:" + type + "[" + text + "]\n";
    }
}


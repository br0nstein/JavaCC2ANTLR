package com.strumenta.javacc;

import java.util.ArrayList;
import java.util.List;

/**
 * Simple parse tree node representation for testing purposes.
 * This is a minimal replacement for the Kolasu ParseTreeNode class.
 */
public class ParseTreeNode {
    private final String name;
    private final List<Object> children;

    public ParseTreeNode(String name) {
        this.name = name;
        this.children = new ArrayList<>();
    }

    public ParseTreeNode child(Object child) {
        this.children.add(child);
        return this;
    }

    public String getName() {
        return name;
    }

    public List<Object> getChildren() {
        return children;
    }

    @Override
    public String toString() {
        return toString(0);
    }

    public String multiLineString() {
        return toString(0);
    }

    private String toString(int indent) {
        StringBuilder sb = new StringBuilder();
        sb.append("  ".repeat(indent)).append(name).append("\n");
        for (Object child : children) {
            if (child instanceof ParseTreeNode) {
                sb.append(((ParseTreeNode) child).toString(indent + 1));
            } else if (child instanceof ParseTreeLeaf) {
                sb.append(((ParseTreeLeaf) child).toString(indent + 1));
            }
        }
        return sb.toString();
    }
}


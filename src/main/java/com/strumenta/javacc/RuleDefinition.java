package com.strumenta.javacc;

import java.util.Objects;

public class RuleDefinition {
    private final String name;
    private final String body;
    private final String commandStr;
    private final boolean fragment;

    public RuleDefinition(String name, String body, String commandStr, boolean fragment) {
        this.name = name;
        this.body = body;
        this.commandStr = commandStr;
        this.fragment = fragment;
    }

    public RuleDefinition(String name, String body, String commandStr) {
        this(name, body, commandStr, false);
    }

    public String getName() {
        return name;
    }

    public String getBody() {
        return body;
    }

    public String getCommandStr() {
        return commandStr;
    }

    public boolean isFragment() {
        return fragment;
    }

    public String generate() {
        String prefix = fragment ? "fragment " : "";
        String actionPostfix = commandStr.isEmpty() ? "" : "-> " + commandStr;
        return prefix + name + " : " + body + " " + actionPostfix + " ;";
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        RuleDefinition that = (RuleDefinition) o;
        return fragment == that.fragment &&
                Objects.equals(name, that.name) &&
                Objects.equals(body, that.body) &&
                Objects.equals(commandStr, that.commandStr);
    }

    @Override
    public int hashCode() {
        return Objects.hash(name, body, commandStr, fragment);
    }

    @Override
    public String toString() {
        return "RuleDefinition{" +
                "name='" + name + '\'' +
                ", body='" + body + '\'' +
                ", commandStr='" + commandStr + '\'' +
                ", fragment=" + fragment +
                '}';
    }
}


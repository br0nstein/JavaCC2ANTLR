package com.strumenta.javacc;

import java.util.Objects;

public class RuleDefinition {
    private final String name;
    private final String body;
    private final String commandStr;
    private final boolean fragment;

    public RuleDefinition(String name, String body, String commandStr) {
        this(name, body, commandStr, false);
    }

    public RuleDefinition(String name, String body, String commandStr, boolean fragment) {
        this.name = Objects.requireNonNull(name, "name");
        this.body = Objects.requireNonNull(body, "body");
        this.commandStr = Objects.requireNonNull(commandStr, "commandStr");
        this.fragment = fragment;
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

    public RuleDefinition withName(String newName) {
        return new RuleDefinition(newName, body, commandStr, fragment);
    }

    public RuleDefinition withBody(String newBody) {
        return new RuleDefinition(name, newBody, commandStr, fragment);
    }

    public RuleDefinition withCommandStr(String newCommandStr) {
        return new RuleDefinition(name, body, newCommandStr, fragment);
    }

    public RuleDefinition withFragment(boolean newFragment) {
        return new RuleDefinition(name, body, commandStr, newFragment);
    }
}

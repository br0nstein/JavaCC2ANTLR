package com.strumenta.javacc;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.util.LinkedList;
import java.util.List;

public class ParserDefinitions {
    private final String name;
    private final List<RuleDefinition> rules = new LinkedList<>();

    public ParserDefinitions(String name) {
        this.name = name;
    }

    public String getName() {
        return name;
    }

    public String generate(String lexerName) {
        StringWriter stringWriter = new StringWriter();
        PrintWriter printWriter = new PrintWriter(stringWriter);
        printWriter.println("parser grammar " + name + ";");
        if (lexerName != null) {
            printWriter.println();
            printWriter.println("options { tokenVocab=" + lexerName + "; }");
        }
        for (RuleDefinition rule : rules) {
            printWriter.println();
            printWriter.println(rule.generate());
        }
        return stringWriter.toString();
    }

    public String generate() {
        return generate(null);
    }

    public void addRuleDefinition(RuleDefinition ruleDefinition) {
        rules.add(ruleDefinition);
    }
}


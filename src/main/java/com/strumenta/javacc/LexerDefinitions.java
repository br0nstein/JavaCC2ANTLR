package com.strumenta.javacc;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;

import static com.strumenta.javacc.JavaCCToAntlrConverter.JAVACC_DEFAULT_MODE_NAME;

public class LexerDefinitions {
    private final String name;
    private final boolean generateLetterFragments;
    private final Map<String, List<RuleDefinition>> rulesByMode = new HashMap<>();
    private final List<RuleDefinition> letterFragments;

    public LexerDefinitions(String name, boolean generateLetterFragments) {
        this.name = name;
        this.generateLetterFragments = generateLetterFragments;
        this.letterFragments = new ArrayList<>(generateLetterFragments());
    }

    public String getName() {
        return name;
    }

    public RuleDefinition getRuleByBody(String ruleBody) {
        return rulesByMode.values().stream()
                .flatMap(List::stream)
                .filter(rule -> rule.getBody().equals(ruleBody))
                .findFirst()
                .orElse(null);
    }

    public void addRuleDefinition(String mode, RuleDefinition ruleDefinition) {
        if (!rulesByMode.containsKey(mode)) {
            rulesByMode.put(mode, new LinkedList<>());
        }
        RuleDefinition ruleDefinitionCorrected = ruleDefinition;
        if (ruleDefinition.getName().isEmpty()) {
            throw new UnsupportedOperationException(ruleDefinition.getBody());
        }
        if (ruleDefinitionCorrected.getName().startsWith("_")) {
            // Antlr lexer rule names must begin with a capital letter
            ruleDefinitionCorrected = new RuleDefinition(
                    "US" + ruleDefinitionCorrected.getName(),
                    ruleDefinitionCorrected.getBody(),
                    ruleDefinitionCorrected.getCommandStr(),
                    ruleDefinitionCorrected.isFragment()
            );
        }
        if (generateLetterFragments
                && ruleDefinitionCorrected.getName().length() == 1
                && ruleDefinitionCorrected.getName().charAt(0) >= 'A'
                && ruleDefinitionCorrected.getName().charAt(0) <= 'Z') {
            if (ruleDefinitionCorrected.getBody().toUpperCase().equals(ruleDefinitionCorrected.getName().toUpperCase())) {
                // If the user's letter rule can serve in place of the letter fragment we would generate, preserve the
                // rule and skip generating the redundant letter fragment later
                if (!ruleDefinitionCorrected.isFragment()) {
                    RuleDefinition letterFragment = null;
                    for (RuleDefinition frag : letterFragments) {
                        if (frag.getName().equals(ruleDefinitionCorrected.getName())) {
                            letterFragment = frag;
                            break;
                        }
                    }
                    if (letterFragment != null) {
                        ruleDefinitionCorrected = new RuleDefinition(
                                ruleDefinitionCorrected.getName(),
                                letterFragment.getBody(),
                                ruleDefinitionCorrected.getCommandStr(),
                                ruleDefinitionCorrected.isFragment()
                        );
                        letterFragments.remove(letterFragment);
                    }
                }
            } else {
                throw new UnsupportedOperationException("Rule conflicts with automatically generated case insensitive character fragment: '" 
                        + ruleDefinitionCorrected.getName() + "' -> " + ruleDefinitionCorrected.getBody());
            }
        }
        if (ruleDefinitionCorrected.getName().equals(ruleDefinitionCorrected.getBody())) {
            // Such a lexer rule would infinitely recurse
            return;
        }
        if (ruleDefinitionCorrected.getBody().contains("~[]")) {
            ruleDefinitionCorrected = new RuleDefinition(
                    ruleDefinitionCorrected.getName(),
                    ruleDefinitionCorrected.getBody().replace("~[]", "."),
                    ruleDefinitionCorrected.getCommandStr(),
                    ruleDefinitionCorrected.isFragment()
            );
        }
        rulesByMode.get(mode).add(ruleDefinitionCorrected);
    }

    private List<RuleDefinition> generateLetterFragments() {
        // Generate e.g. fragment A: [aA] rules that literals will be rewritten to use to support case insensitivity
        List<RuleDefinition> fragments = new ArrayList<>();
        for (int i = 0; i <= 25; i++) {
            char upper = (char) ('A' + i);
            char lower = (char) ('a' + i);
            String name = String.valueOf(upper);
            String body = "[" + lower + upper + "]";
            fragments.add(new RuleDefinition(name, body, "", true));
        }
        return fragments;
    }

    public String generate() {
        StringWriter stringWriter = new StringWriter();
        PrintWriter printWriter = new PrintWriter(stringWriter);
        printWriter.println("lexer grammar " + name + ";");
        if (generateLetterFragments) {
            for (RuleDefinition frag : letterFragments) {
                rulesByMode.get(JAVACC_DEFAULT_MODE_NAME).add(frag);
            }
        }
        printMode(JAVACC_DEFAULT_MODE_NAME, printWriter);
        for (String mode : rulesByMode.keySet()) {
            if (!mode.equals(JAVACC_DEFAULT_MODE_NAME)) {
                printMode(mode, printWriter);
            }
        }
        return stringWriter.toString();
    }

    private void printMode(String mode, PrintWriter printWriter) {
        printWriter.println();
        if (!mode.equals(JAVACC_DEFAULT_MODE_NAME)) {
            printWriter.println("mode " + mode + ";");
        }
        List<RuleDefinition> rules = rulesByMode.get(mode);
        if (rules != null) {
            for (RuleDefinition rule : rules) {
                printWriter.println(rule.generate());
            }
        }
    }
}


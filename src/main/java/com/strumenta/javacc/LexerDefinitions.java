package com.strumenta.javacc;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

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
        for (List<RuleDefinition> rules : rulesByMode.values()) {
            for (RuleDefinition rule : rules) {
                if (rule.getBody().equals(ruleBody)) {
                    return rule;
                }
            }
        }
        return null;
    }

    public void addRuleDefinition(String mode, RuleDefinition ruleDefinition) {
        rulesByMode.computeIfAbsent(mode, key -> new LinkedList<>());
        RuleDefinition ruleDefinitionCorrected = ruleDefinition;
        if (ruleDefinitionCorrected.getName().isEmpty()) {
            throw new UnsupportedOperationException(ruleDefinitionCorrected.getBody());
        }
        if (ruleDefinitionCorrected.getName().startsWith("_")) {
            // Antlr lexer rule names must begin with a capital letter
            ruleDefinitionCorrected = ruleDefinitionCorrected.withName("US" + ruleDefinitionCorrected.getName());
        }
        if (generateLetterFragments
                && ruleDefinitionCorrected.getName().length() == 1
                && isUppercaseLetter(ruleDefinitionCorrected.getName().charAt(0))) {
            if (ruleDefinitionCorrected.getBody().toUpperCase(Locale.ROOT)
                    .equals(ruleDefinitionCorrected.getName().toUpperCase(Locale.ROOT))) {
                // If the user's letter rule can serve in place of the letter fragment we would generate, preserve the
                // rule and skip generating the redundant letter fragment later
                if (!ruleDefinitionCorrected.isFragment()) {
                    RuleDefinition letterFragment = null;
                    for (RuleDefinition fragment : letterFragments) {
                        if (fragment.getName().equals(ruleDefinitionCorrected.getName())) {
                            letterFragment = fragment;
                            break;
                        }
                    }
                    if (letterFragment != null) {
                        ruleDefinitionCorrected = ruleDefinitionCorrected.withBody(letterFragment.getBody());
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
            ruleDefinitionCorrected = ruleDefinitionCorrected.withBody(
                    ruleDefinitionCorrected.getBody().replace("~[]", "."));
        }
        rulesByMode.get(mode).add(ruleDefinitionCorrected);
    }

    public String generate() {
        StringWriter stringWriter = new StringWriter();
        PrintWriter printWriter = new PrintWriter(stringWriter);
        printWriter.println("lexer grammar " + name + ";");
        if (generateLetterFragments) {
            rulesByMode.computeIfAbsent(JavaCCToAntlrConverter.JAVACC_DEFAULT_MODE_NAME, key -> new LinkedList<>());
            for (RuleDefinition fragment : letterFragments) {
                rulesByMode.get(JavaCCToAntlrConverter.JAVACC_DEFAULT_MODE_NAME).add(fragment);
            }
        }
        printMode(JavaCCToAntlrConverter.JAVACC_DEFAULT_MODE_NAME, printWriter);
        for (String mode : rulesByMode.keySet()) {
            if (!JavaCCToAntlrConverter.JAVACC_DEFAULT_MODE_NAME.equals(mode)) {
                printMode(mode, printWriter);
            }
        }
        return stringWriter.toString();
    }

    private void printMode(String mode, PrintWriter printWriter) {
        printWriter.println();
        if (!JavaCCToAntlrConverter.JAVACC_DEFAULT_MODE_NAME.equals(mode)) {
            printWriter.println("mode " + mode + ";");
        }
        List<RuleDefinition> rules = rulesByMode.get(mode);
        if (rules == null) {
            return;
        }
        for (RuleDefinition rule : rules) {
            printWriter.println(rule.generate());
        }
    }

    private static List<RuleDefinition> generateLetterFragments() {
        List<RuleDefinition> fragments = new ArrayList<>();
        for (int i = 0; i <= 25; i++) {
            char upper = (char) ('A' + i);
            char lower = (char) ('a' + i);
            fragments.add(new RuleDefinition(String.valueOf(upper), "[" + lower + upper + "]", "", true));
        }
        return fragments;
    }

    private static boolean isUppercaseLetter(char value) {
        return value >= 'A' && value <= 'Z';
    }
}

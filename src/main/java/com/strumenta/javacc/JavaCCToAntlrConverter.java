package com.strumenta.javacc;

import org.javacc.parser.*;

import java.io.File;
import java.io.IOException;
import java.util.*;

public class JavaCCToAntlrConverter {
    public static final String JAVACC_DEFAULT_MODE_NAME = "DEFAULT";
    public static final String ANTLR_DEFAULT_MODE_NAME = "DEFAULT_MODE";

    public static AntlrGrammar convertToAntlr(JavaCCGrammar javaCCGrammar, String name) {
        LexerDefinitions lexerDefinitions = generateLexerDefinitions(name + "Lexer", javaCCGrammar.getTokenRules(), javaCCGrammar.getChangeStateFunctions());
        ParserDefinitions parserDefinitions = generateParserDefinitions(name + "Parser", javaCCGrammar.getParserRules(), lexerDefinitions);
        return new AntlrGrammar(lexerDefinitions, parserDefinitions);
    }

    public static void main(String[] args) throws Exception {
        if (args.length != 1) {
            System.err.println("Specify the name of the JavaCC grammar to load");
            return;
        }
        File file = new File(args[0]);
        String grammarName = capitalizeFirst(getNameWithoutExtension(file));

        JavaCCGrammar javaCCGrammar = JavaCCLoader.loadJavaCCGrammar(file);
        AntlrGrammar antlrGrammar = convertToAntlr(javaCCGrammar, grammarName);

        antlrGrammar.saveLexer(new File(grammarName + "Lexer.g4"));
        antlrGrammar.saveParser(new File(grammarName + "Parser.g4"));
    }

    private static String getNameWithoutExtension(File file) {
        String name = file.getName();
        int lastDot = name.lastIndexOf('.');
        if (lastDot > 0) {
            return name.substring(0, lastDot);
        }
        return name;
    }

    private static String capitalizeFirst(String str) {
        if (str == null || str.isEmpty()) {
            return str;
        }
        return Character.toUpperCase(str.charAt(0)) + str.substring(1);
    }

    static String uncapitalize(String str) {
        if (str == null || str.isEmpty() || !Character.isUpperCase(str.charAt(0))) {
            return str;
        }
        return Character.toLowerCase(str.charAt(0)) + str.substring(1);
    }

    private static ParserDefinitions generateParserDefinitions(String name, List<NormalProduction> rulesDefinitions, LexerDefinitions lexerDefinitions) {
        ParserDefinitions parserDefinitions = new ParserDefinitions(name);
        List<BNFProduction> bnfProductions = new ArrayList<>();
        for (NormalProduction prod : rulesDefinitions) {
            if (prod instanceof BNFProduction) {
                bnfProductions.add((BNFProduction) prod);
            }
        }

        Set<String> parserRuleNames = new HashSet<>();
        for (BNFProduction prod : bnfProductions) {
            parserRuleNames.add(prod.getLhs());
        }

        for (BNFProduction prod : bnfProductions) {
            String antlrRuleBody = ExpansionProcessor.process(prod.getExpansion(), lexerDefinitions, parserRuleNames);
            if (antlrRuleBody == null) {
                antlrRuleBody = "";
            }
            parserDefinitions.addRuleDefinition(new RuleDefinition(uncapitalize(prod.getLhs()), antlrRuleBody, ""));
        }

        return parserDefinitions;
    }

    private static LexerDefinitions generateLexerDefinitions(String name, List<TokenProduction> tokenDefinitions, ChangeStateFunctions changeStateFunctions) {
        boolean ignoreCaseAll = Options.getIgnoreCase();
        // Generate letter fragments if some or all tokens should be generated as case-insensitive
        boolean generateLetterFragments = ignoreCaseAll;
        if (!generateLetterFragments) {
            for (TokenProduction prod : tokenDefinitions) {
                if (prod.ignoreCase) {
                    generateLetterFragments = true;
                    break;
                }
            }
        }

        LexerDefinitions lexerDefinitions = new LexerDefinitions(name, generateLetterFragments);
        Map<RuleType, Integer> typeCounter = new EnumMap<>(RuleType.class);
        for (RuleType type : RuleType.values()) {
            typeCounter.put(type, 0);
        }

        for (TokenProduction production : tokenDefinitions) {
            if (!production.isExplicit) {
                // Don't add lexer definitions for tokens encountered as part of processing parser rules
                continue;
            }
            String[] lexStates = production.lexStates;
            String kindImage = TokenProduction.kindImage[production.kind];

            for (RegExprSpec spec : production.respecs) {
                List<String> commands = new ArrayList<>();
                switch (kindImage) {
                    case "SPECIAL":
                        commands.add("channel(HIDDEN)"); // Lexer will create token not directly usable by parser
                        break;
                    case "MORE":
                        commands.add("more"); // Lexer will get another token while preserving the current text
                        break;
                    case "SKIP":
                        commands.add("skip"); // Lexer will throw out the text
                        break;
                    case "TOKEN":
                        // No commands
                        break;
                    default:
                        throw new UnsupportedOperationException(kindImage);
                }

                boolean pushState = hasIdentifierActionToken(spec, changeStateFunctions.getPushState());
                boolean popState = hasIdentifierActionToken(spec, changeStateFunctions.getPopState());

                String ruleName = getAntlrTokenName(spec.rexp);
                if (ruleName.isEmpty()) {
                    switch (kindImage) {
                        case "MORE":
                            ruleName = "MORE" + getAndUpdateTypeCount(typeCounter, RuleType.MORE);
                            break;
                        case "SKIP":
                            ruleName = "SKIP" + getAndUpdateTypeCount(typeCounter, RuleType.SKIP);
                            break;
                        default:
                            throw new UnsupportedOperationException(kindImage);
                    }
                }

                String canonicalState = getCanonicalLexicalState(Arrays.asList(lexStates));
                for (String ls : lexStates) {
                    if (spec.rexp.private_rexp && !ls.equals(canonicalState)) {
                        // Fragments are not used by parser therefore lexer rules across all states can share a single fragment rule
                        continue;
                    }

                    String stateRuleName = ls.equals(canonicalState) ? ruleName : ls + "_" + ruleName;
                    String stateRuleBody;
                    if (ls.equals(canonicalState)) {
                        stateRuleBody = RegularExpressionProcessor.tokenProcess(spec.rexp, production.ignoreCase || ignoreCaseAll);
                    } else {
                        stateRuleBody = ruleName;
                    }

                    List<String> stateRuleCommands = new ArrayList<>(commands);
                    if ("TOKEN".equals(kindImage) && !ls.equals(canonicalState)) {
                        stateRuleCommands.add("type(" + ruleName + ")");
                    }

                    // it.nextState may be null with a change mode command, if there is a pushState action without a next state
                    // defined (e.g. if rule stays in the same state but increases state stack depth e.g. to track balanced parentheses)
                    String nextMode = javaCCStateToAntlrMode(spec.nextState);
                    if (nextMode == null) {
                        nextMode = javaCCStateToAntlrMode(ls);
                    }

                    String changeModeCommand = null;
                    if (pushState) {
                        changeModeCommand = "pushMode(" + nextMode + ")";
                    } else if (popState) {
                        changeModeCommand = "popMode";
                    } else if (spec.nextState != null) {
                        changeModeCommand = "mode(" + nextMode + ")";
                    }

                    if (changeModeCommand != null) {
                        stateRuleCommands.add(changeModeCommand);
                    }

                    lexerDefinitions.addRuleDefinition(ls, toRuleDefinition(spec, stateRuleName, stateRuleBody, stateRuleCommands));
                }
            }
        }
        return lexerDefinitions;
    }

    private static RuleDefinition toRuleDefinition(RegExprSpec spec, String name, String body, List<String> commands) {
        RuleDefinitionOverride ruleDefOverride = getRuleDefinitionOverride(name);
        String ruleBody = (ruleDefOverride != null && ruleDefOverride.getBody() != null) ? ruleDefOverride.getBody() : body;
        List<String> ruleCommands = (ruleDefOverride != null && ruleDefOverride.getCommands() != null) ? ruleDefOverride.getCommands() : commands;
        return new RuleDefinition(name, ruleBody, String.join(", ", ruleCommands), spec.rexp.private_rexp);
    }

    private static RuleDefinitionOverride getRuleDefinitionOverride(String name) {
        // https://issues.apache.org/jira/browse/CALCITE-5378
        if (name.endsWith("SINGLE_LINE_COMMENT")) {
            return new RuleDefinitionOverride(null, Collections.singletonList("channel(HIDDEN)"));
        }
        return null;
    }

    private static String getCanonicalLexicalState(List<String> states) {
        if (states.contains(JAVACC_DEFAULT_MODE_NAME)) {
            return JAVACC_DEFAULT_MODE_NAME;
        } else {
            List<String> alphabeticalStates = new ArrayList<>(states);
            Collections.sort(alphabeticalStates);
            // Return alphabetically first but giving precedence to states named with DEFAULT in them (e.g. LUCENE_DEFAULT)
            for (String state : alphabeticalStates) {
                if (state.contains("DEFAULT")) {
                    return state;
                }
            }
            return alphabeticalStates.get(0);
        }
    }

    private static boolean hasIdentifierActionToken(RegExprSpec regExprSpec, String identifier) {
        if (identifier == null) {
            return false;
        }
        for (Token token : regExprSpec.act.getActionTokens()) {
            if (token.kind == JavaCCParserConstants.IDENTIFIER && token.image.equals(identifier)) {
                return true;
            }
        }
        return false;
    }

    private static String javaCCStateToAntlrMode(String state) {
        if (state == null) {
            return null;
        }
        if (state.equals(JAVACC_DEFAULT_MODE_NAME)) {
            return ANTLR_DEFAULT_MODE_NAME;
        } else {
            return state;
        }
    }

    private static int getAndUpdateTypeCount(Map<RuleType, Integer> typeCounter, RuleType ruleType) {
        int count = typeCounter.get(ruleType);
        typeCounter.put(ruleType, count + 1);
        return count;
    }

    private static String getAntlrTokenName(RegularExpression rexp) {
        if (rexp instanceof RJustName) {
            String label = ((RJustName) rexp).label;
            if (label.startsWith("_")) {
                return "US" + label;
            }
            return label;
        }
        return "";
    }

    enum RuleType {
        MORE, SKIP
    }

    static class RuleDefinitionOverride {
        private final String body;
        private final List<String> commands;

        public RuleDefinitionOverride(String body, List<String> commands) {
            this.body = body;
            this.commands = commands;
        }

        public String getBody() {
            return body;
        }

        public List<String> getCommands() {
            return commands;
        }
    }
}

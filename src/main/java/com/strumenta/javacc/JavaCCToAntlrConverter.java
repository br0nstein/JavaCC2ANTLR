package com.strumenta.javacc;

import org.javacc.parser.Action;
import org.javacc.parser.BNFProduction;
import org.javacc.parser.CharacterRange;
import org.javacc.parser.Choice;
import org.javacc.parser.Expansion;
import org.javacc.parser.JavaCCParserConstants;
import org.javacc.parser.Lookahead;
import org.javacc.parser.NonTerminal;
import org.javacc.parser.NormalProduction;
import org.javacc.parser.Options;
import org.javacc.parser.RCharacterList;
import org.javacc.parser.RChoice;
import org.javacc.parser.REndOfFile;
import org.javacc.parser.RJustName;
import org.javacc.parser.ROneOrMore;
import org.javacc.parser.RSequence;
import org.javacc.parser.RStringLiteral;
import org.javacc.parser.RZeroOrMore;
import org.javacc.parser.RZeroOrOne;
import org.javacc.parser.RegExprSpec;
import org.javacc.parser.RegularExpression;
import org.javacc.parser.Sequence;
import org.javacc.parser.SingleCharacter;
import org.javacc.parser.Token;
import org.javacc.parser.TokenProduction;
import org.javacc.parser.TryBlock;
import org.javacc.parser.ZeroOrMore;
import org.javacc.parser.ZeroOrOne;
import org.javacc.parser.OneOrMore;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public final class JavaCCToAntlrConverter {
    public static final String JAVACC_DEFAULT_MODE_NAME = "DEFAULT";
    public static final String ANTLR_DEFAULT_MODE_NAME = "DEFAULT_MODE";

    private JavaCCToAntlrConverter() {
    }

    static ParserDefinitions generateParserDefinitions(String name,
                                                       List<NormalProduction> rulesDefinitions,
                                                       LexerDefinitions lexerDefinitions) {
        ParserDefinitions parserDefinitions = new ParserDefinitions(name);
        List<BNFProduction> bnfProductions = new ArrayList<>();
        for (NormalProduction production : rulesDefinitions) {
            if (production instanceof BNFProduction) {
                bnfProductions.add((BNFProduction) production);
            }
        }
        Set<String> parserRuleNames = new HashSet<>();
        for (BNFProduction production : bnfProductions) {
            parserRuleNames.add(production.getLhs());
        }

        for (BNFProduction production : bnfProductions) {
            String antlrRuleBody = process(production.getExpansion(), lexerDefinitions, parserRuleNames);
            parserDefinitions.addRuleDefinition(new RuleDefinition(
                    uncapitalize(production.getLhs()),
                    antlrRuleBody == null ? "" : antlrRuleBody,
                    ""));
        }

        return parserDefinitions;
    }

    static LexerDefinitions generateLexerDefinitions(String name,
                                                     List<TokenProduction> tokenDefinitions,
                                                     ChangeStateFunctions changeStateFunctions) {
        boolean ignoreCaseAll = Options.getIgnoreCase();
        boolean generateLetterFragments = ignoreCaseAll;
        for (TokenProduction production : tokenDefinitions) {
            if (production.ignoreCase) {
                generateLetterFragments = true;
                break;
            }
        }

        LexerDefinitions lexerDefinitions = new LexerDefinitions(name, generateLetterFragments);
        EnumMap<RuleType, Integer> typeCounter = new EnumMap<>(RuleType.class);
        for (RuleType ruleType : RuleType.values()) {
            typeCounter.put(ruleType, 0);
        }

        for (TokenProduction production : tokenDefinitions) {
            if (!production.isExplicit) {
                // Don't add lexer definitions for tokens encountered as part of processing parser rules
                continue;
            }
            String[] lexStates = production.lexStates;
            String kindImage = TokenProduction.kindImage[production.kind];
            for (RegExprSpec spec : production.respecs) {
                List<String> commands;
                switch (kindImage) {
                    case "SPECIAL":
                        commands = List.of("channel(HIDDEN)");
                        break;
                    case "MORE":
                        commands = List.of("more");
                        break;
                    case "SKIP":
                        commands = List.of("skip");
                        break;
                    case "TOKEN":
                        commands = List.of();
                        break;
                    default:
                        throw new UnsupportedOperationException(kindImage);
                }
                boolean pushState = hasIdentifierActionToken(spec, changeStateFunctions.getPushState());
                boolean popState = hasIdentifierActionToken(spec, changeStateFunctions.getPopState());

                String ruleName = getAntlrTokenName(spec.rexp);
                if (ruleName == null || ruleName.isBlank()) {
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
                for (String lexState : lexStates) {
                    if (spec.rexp.private_rexp && !lexState.equals(canonicalState)) {
                        // Fragments are not used by parser therefore lexer rules across all states can share a single fragment rule
                        continue;
                    }
                    String stateRuleName = lexState.equals(canonicalState) ? ruleName : lexState + "_" + ruleName;
                    String stateRuleBody = lexState.equals(canonicalState)
                            ? tokenProcess(spec.rexp, production.ignoreCase || ignoreCaseAll)
                            : ruleName;
                    List<String> stateRuleCommands = new ArrayList<>(commands);
                    if ("TOKEN".equals(kindImage) && !lexState.equals(canonicalState)) {
                        stateRuleCommands.add("type(" + ruleName + ")");
                    }
                    String nextMode = javaCCStateToAntlrMode(spec.nextState);
                    if (nextMode == null) {
                        nextMode = javaCCStateToAntlrMode(lexState);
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
                    lexerDefinitions.addRuleDefinition(lexState,
                            toRuleDefinition(spec, stateRuleName, stateRuleBody, stateRuleCommands));
                }
            }
        }
        return lexerDefinitions;
    }

    private static AntlrRuleComponent processRule(Expansion expansion,
                                                  LexerDefinitions lexerDefinitions,
                                                  Set<String> parserRuleNames) {
        if (expansion instanceof Sequence) {
            Sequence sequence = (Sequence) expansion;
            List<?> units = sequence.units;
            if (units != null) {
                for (Object unit : units) {
                    if (!(unit instanceof Expansion)) {
                        throw new UnsupportedOperationException("Sequence element is not an Expansion");
                    }
                }
            }
            List<AntlrRuleComponent> processedRules = new ArrayList<>();
            if (units != null) {
                for (Object unit : units) {
                    AntlrRuleComponent processed = processRule((Expansion) unit, lexerDefinitions, parserRuleNames);
                    if (processed != null) {
                        processedRules.add(processed);
                    }
                }
            }
            if (processedRules.isEmpty()) {
                return null;
            }
            if (processedRules.size() == 1) {
                return processedRules.get(0);
            }
            return new AntlrSequence(processedRules);
        }
        if (expansion instanceof Lookahead) {
            return null;
        }
        if (expansion instanceof Choice) {
            Choice choice = (Choice) expansion;
            List<?> choices = choice.getChoices();
            if (choices != null) {
                for (Object element : choices) {
                    if (!(element instanceof Expansion)) {
                        throw new UnsupportedOperationException("Choice element is not an Expansion");
                    }
                }
            }
            List<AntlrRuleComponent> processedRules = new ArrayList<>();
            int choiceSize = choices == null ? 0 : choices.size();
            if (choices != null) {
                for (Object element : choices) {
                    AntlrRuleComponent processed = processRule((Expansion) element, lexerDefinitions, parserRuleNames);
                    if (processed != null) {
                        processedRules.add(processed);
                    }
                }
            }
            Character quantifier = processedRules.size() != choiceSize ? '?' : null;
            if (processedRules.isEmpty()) {
                return null;
            }
            if (processedRules.size() == 1) {
                if (quantifier == null) {
                    return processedRules.get(0);
                }
                return processedRules.get(0).quantify(quantifier);
            }
            return new AntlrChoice(processedRules, quantifier);
        }
        if (expansion instanceof RStringLiteral) {
            RStringLiteral literal = (RStringLiteral) expansion;
            String ruleBody = toLexerLiteralRuleElement(literal.image, Options.getIgnoreCase());
            RuleDefinition ruleDefinition = lexerDefinitions.getRuleByBody(ruleBody);
            if (ruleDefinition == null) {
                throw new UnsupportedOperationException("Cannot generate rule element for string literal '"
                        + literal.image + "' as ANTLR parser rules can only contain string literals that exactly match "
                        + "lexer rules and none was found");
            }
            return new AntlrSingleElement(ruleDefinition.getName());
        }
        if (expansion instanceof Action) {
            Action action = (Action) expansion;
            Token prevToken = new Token();
            List<Token> parserFunctionCalls = new ArrayList<>();
            List<Token> tokens = action.getActionTokens();
            if (tokens != null) {
                for (Token token : tokens) {
                    boolean isParserFuncCall = token.kind == JavaCCParserConstants.IDENTIFIER
                            && parserRuleNames.contains(token.image)
                            && prevToken.kind != JavaCCParserConstants.NEW
                            && token.next != null
                            && token.next.kind == JavaCCParserConstants.LPAREN;
                    prevToken = token;
                    if (isParserFuncCall) {
                        parserFunctionCalls.add(token);
                    }
                }
            }
            if (parserFunctionCalls.isEmpty()) {
                return null;
            }
            if (parserFunctionCalls.size() == 1) {
                return new AntlrSingleElement(uncapitalize(parserFunctionCalls.get(0).image));
            }
            List<AntlrRuleComponent> elements = new ArrayList<>();
            for (Token token : parserFunctionCalls) {
                elements.add(new AntlrSingleElement(uncapitalize(token.image)));
            }
            return new AntlrSequence(elements);
        }
        if (expansion instanceof NonTerminal) {
            NonTerminal nonTerminal = (NonTerminal) expansion;
            if (parserRuleNames.contains(nonTerminal.getName())) {
                return new AntlrSingleElement(uncapitalize(nonTerminal.getName()));
            }
            return null;
        }
        if (expansion instanceof ZeroOrOne) {
            AntlrRuleComponent component = processRule(((ZeroOrOne) expansion).expansion, lexerDefinitions, parserRuleNames);
            return component == null ? null : component.quantify('?');
        }
        if (expansion instanceof ZeroOrMore) {
            AntlrRuleComponent component = processRule(((ZeroOrMore) expansion).expansion, lexerDefinitions, parserRuleNames);
            return component == null ? null : component.quantify('*');
        }
        if (expansion instanceof OneOrMore) {
            AntlrRuleComponent component = processRule(((OneOrMore) expansion).expansion, lexerDefinitions, parserRuleNames);
            return component == null ? null : component.quantify('+');
        }
        if (expansion instanceof TryBlock) {
            return processRule(((TryBlock) expansion).exp, lexerDefinitions, parserRuleNames);
        }
        if (expansion instanceof RJustName) {
            return new AntlrSingleElement(((RJustName) expansion).label);
        }
        if (expansion instanceof REndOfFile) {
            return new AntlrSingleElement("EOF");
        }
        throw new UnsupportedOperationException("Not sure: " + expansion.getClass().getSimpleName());
    }

    private static String process(Expansion expansion, LexerDefinitions lexerDefinitions, Set<String> parserRuleNames) {
        AntlrRuleComponent component = processRule(expansion, lexerDefinitions, parserRuleNames);
        return component == null ? null : component.print(true);
    }

    private static String toLexerCharSetRuleElement(Object value) {
        if (value instanceof SingleCharacter) {
            return toLexerRuleElement(((SingleCharacter) value).ch, LexerElement.CharSet);
        }
        if (value instanceof CharacterRange) {
            CharacterRange range = (CharacterRange) value;
            return String.valueOf(range.getLeft()) + '-' + range.getRight();
        }
        throw new UnsupportedOperationException("Not sure: " + value.getClass().getSimpleName());
    }

    private static String toLexerRuleElement(char value, LexerElement elementType) {
        if (value == 12) {
            return "\\f";
        }

        String escapeCommon;
        switch (value) {
            case '\\':
                escapeCommon = "\\\\";
                break;
            case ' ':
                escapeCommon = " ";
                break;
            case '\r':
                escapeCommon = "\\r";
                break;
            case '\n':
                escapeCommon = "\\n";
                break;
            case '\t':
                escapeCommon = "\\t";
                break;
            case '\b':
                escapeCommon = "\\b";
                break;
            default:
                if (Character.isWhitespace(value)
                        || Character.isISOControl(value)
                        || Character.getType(value) == Character.FORMAT) {
                    escapeCommon = String.format(Locale.ROOT, "\\u%04X", (int) value);
                } else {
                    escapeCommon = String.valueOf(value);
                }
                break;
        }

        if (elementType == LexerElement.Literal) {
            return value == '\'' ? "\\'" : escapeCommon;
        }
        if (value == ']') {
            return "\\]";
        }
        if (value == '-') {
            return "\\-";
        }
        return escapeCommon;
    }

    private static List<DefinitionPart> convertDefinitionToCI(String ruleDefinitionBody) {
        List<DefinitionPart> definitionParts = new ArrayList<>();
        for (int i = 0; i < ruleDefinitionBody.length(); i++) {
            char ch = ruleDefinitionBody.charAt(i);
            if ((ch >= 'a' && ch <= 'z') || (ch >= 'A' && ch <= 'Z')) {
                String upper = String.valueOf(Character.toUpperCase(ch));
                if (definitionParts.isEmpty() || definitionParts.get(definitionParts.size() - 1).isLiteral()) {
                    definitionParts.add(new DefinitionPart(upper, false));
                } else {
                    DefinitionPart last = definitionParts.get(definitionParts.size() - 1);
                    last.setBody(last.getBody() + " " + upper);
                }
            } else {
                String literal = String.valueOf(ch);
                if (definitionParts.isEmpty() || !definitionParts.get(definitionParts.size() - 1).isLiteral()) {
                    definitionParts.add(new DefinitionPart(literal, true));
                } else {
                    DefinitionPart last = definitionParts.get(definitionParts.size() - 1);
                    last.setBody(last.getBody() + literal);
                }
            }
        }
        return definitionParts;
    }

    private static String toLexerLiteralRuleElement(String image, boolean ignoreCase) {
        List<DefinitionPart> definitionParts = ignoreCase
                ? convertDefinitionToCI(image)
                : List.of(new DefinitionPart(image, true));
        StringBuilder output = new StringBuilder();
        for (int i = 0; i < definitionParts.size(); i++) {
            if (i > 0) {
                output.append(' ');
            }
            DefinitionPart part = definitionParts.get(i);
            if (part.isLiteral()) {
                StringBuilder literal = new StringBuilder();
                for (char ch : part.getBody().toCharArray()) {
                    literal.append(toLexerRuleElement(ch, LexerElement.Literal));
                }
                output.append("'").append(literal).append("'");
            } else {
                output.append(part.getBody());
            }
        }
        return output.toString();
    }

    private static String tokenProcess(RegularExpression expression, boolean ignoreCase) {
        if (expression instanceof RCharacterList) {
            RCharacterList list = (RCharacterList) expression;
            StringBuilder body = new StringBuilder();
            for (Object descriptor : list.descriptors) {
                if (descriptor != null) {
                    body.append(toLexerCharSetRuleElement(descriptor));
                }
            }
            return (list.negated_list ? "~" : "") + "[" + body + "]";
        }
        if (expression instanceof RStringLiteral) {
            RStringLiteral literal = (RStringLiteral) expression;
            if ("'".equals(literal.image)) {
                return "'\\''";
            }
            return toLexerLiteralRuleElement(literal.image, ignoreCase);
        }
        if (expression instanceof RSequence) {
            RSequence sequence = (RSequence) expression;
            List<?> units = sequence.units;
            if (units != null) {
                for (Object unit : units) {
                    if (!(unit instanceof RegularExpression)) {
                        throw new UnsupportedOperationException("Sequence element is not an RegularExpression");
                    }
                }
            }
            StringBuilder output = new StringBuilder();
            if (units != null) {
                for (int i = 0; i < units.size(); i++) {
                    if (i > 0) {
                        output.append(' ');
                    }
                    output.append(tokenProcess((RegularExpression) units.get(i), ignoreCase));
                }
            }
            return output.toString();
        }
        if (expression instanceof RZeroOrMore) {
            return "(" + tokenProcess(((RZeroOrMore) expression).regexpr, ignoreCase) + ")*";
        }
        if (expression instanceof ROneOrMore) {
            return "(" + tokenProcess(((ROneOrMore) expression).regexpr, ignoreCase) + ")+";
        }
        if (expression instanceof RZeroOrOne) {
            return "(" + tokenProcess(((RZeroOrOne) expression).regexpr, ignoreCase) + ")?";
        }
        if (expression instanceof RJustName) {
            return getAntlrTokenName(expression);
        }
        if (expression instanceof RChoice) {
            RChoice choice = (RChoice) expression;
            List<?> choices = choice.getChoices();
            if (choices != null) {
                for (Object element : choices) {
                    if (!(element instanceof RegularExpression)) {
                        throw new UnsupportedOperationException("Sequence element is not an RegularExpression");
                    }
                }
            }
            StringBuilder output = new StringBuilder("(");
            if (choices != null) {
                for (int i = 0; i < choices.size(); i++) {
                    if (i > 0) {
                        output.append(" | ");
                    }
                    output.append(tokenProcess((RegularExpression) choices.get(i), ignoreCase));
                }
            }
            output.append(')');
            return output.toString();
        }
        throw new UnsupportedOperationException("Not sure: " + expression.getClass().getSimpleName());
    }

    private static String getAntlrTokenName(RegularExpression expression) {
        String label = expression.label;
        if (label == null) {
            return "";
        }
        return label.startsWith("_") ? "US" + label : label;
    }

    private static RuleDefinitionOverride getRuleDefinitionOverride(String name) {
        if (name.endsWith("SINGLE_LINE_COMMENT")) {
            return new RuleDefinitionOverride(null, List.of("channel(HIDDEN)"));
        }
        return null;
    }

    private static RuleDefinition toRuleDefinition(RegExprSpec spec,
                                                  String name,
                                                  String body,
                                                  List<String> commands) {
        RuleDefinitionOverride ruleDefOverride = getRuleDefinitionOverride(name);
        String ruleBody = ruleDefOverride != null && ruleDefOverride.body != null ? ruleDefOverride.body : body;
        List<String> ruleCommands = ruleDefOverride != null && ruleDefOverride.commands != null
                ? ruleDefOverride.commands
                : commands;
        return new RuleDefinition(name, ruleBody, String.join(", ", ruleCommands), spec.rexp.private_rexp);
    }

    private static String uncapitalize(String value) {
        if (value == null || value.isEmpty()) {
            return value;
        }
        char first = value.charAt(0);
        if (Character.isUpperCase(first)) {
            return Character.toLowerCase(first) + value.substring(1);
        }
        return value;
    }

    private static int getAndUpdateTypeCount(EnumMap<RuleType, Integer> typeCounter, RuleType ruleType) {
        int count = typeCounter.get(ruleType);
        typeCounter.put(ruleType, count + 1);
        return count;
    }

    private static String getCanonicalLexicalState(List<String> states) {
        if (states.contains(JAVACC_DEFAULT_MODE_NAME)) {
            return JAVACC_DEFAULT_MODE_NAME;
        }
        List<String> alphabeticalStates = new ArrayList<>(states);
        alphabeticalStates.sort(String::compareTo);
        for (String state : alphabeticalStates) {
            if (state.contains("DEFAULT")) {
                return state;
            }
        }
        return alphabeticalStates.get(0);
    }

    private static boolean hasIdentifierActionToken(RegExprSpec regExprSpec, String identifier) {
        if (identifier == null || regExprSpec.act == null) {
            return false;
        }
        List<Token> tokens = regExprSpec.act.getActionTokens();
        if (tokens == null) {
            return false;
        }
        for (Token token : tokens) {
            if (token.kind == JavaCCParserConstants.IDENTIFIER && identifier.equals(token.image)) {
                return true;
            }
        }
        return false;
    }

    private static String javaCCStateToAntlrMode(String state) {
        if (state == null) {
            return null;
        }
        return JAVACC_DEFAULT_MODE_NAME.equals(state) ? ANTLR_DEFAULT_MODE_NAME : state;
    }

    public static void main(String[] args) {
        if (args.length != 1) {
            System.err.println("Specify the name of the JavaCC grammar to load");
            return;
        }
        File file = new File(args[0]);
        String grammarName = capitalize(stripExtension(file.getName()));

        JavaCCGrammar javaCCGrammar = JavaCCLoader.loadJavaCCGrammar(file);
        AntlrGrammar antlrGrammar = javaCCGrammar.convertToAntlr(grammarName);

        antlrGrammar.saveLexer(new File(grammarName + "Lexer.g4"));
        antlrGrammar.saveParser(new File(grammarName + "Parser.g4"));
    }

    private static String stripExtension(String fileName) {
        int dot = fileName.lastIndexOf('.');
        return dot > 0 ? fileName.substring(0, dot) : fileName;
    }

    private static String capitalize(String value) {
        if (value == null || value.isEmpty()) {
            return value;
        }
        return Character.toUpperCase(value.charAt(0)) + value.substring(1);
    }

    private enum LexerElement {
        Literal,
        CharSet
    }

    private enum RuleType {
        MORE,
        SKIP
    }

    private static final class RuleDefinitionOverride {
        private final String body;
        private final List<String> commands;

        private RuleDefinitionOverride(String body, List<String> commands) {
            this.body = body;
            this.commands = commands;
        }
    }

    private static final class DefinitionPart {
        private String body;
        private final boolean literal;

        private DefinitionPart(String body, boolean literal) {
            this.body = body;
            this.literal = literal;
        }

        public String getBody() {
            return body;
        }

        public void setBody(String body) {
            this.body = body;
        }

        public boolean isLiteral() {
            return literal;
        }
    }
}

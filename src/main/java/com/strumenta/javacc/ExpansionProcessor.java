package com.strumenta.javacc;

import org.javacc.parser.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public class ExpansionProcessor {

    public static String process(Expansion expansion, LexerDefinitions lexerDefinitions, Set<String> parserRuleNames) {
        AntlrRuleComponent component = processRule(expansion, lexerDefinitions, parserRuleNames);
        return component != null ? component.print(true) : null;
    }

    public static AntlrRuleComponent processRule(Expansion expansion, LexerDefinitions lexerDefinitions, Set<String> parserRuleNames) {
        if (expansion instanceof Sequence) {
            Sequence seq = (Sequence) expansion;
            List<AntlrRuleComponent> processedRules = new ArrayList<>();
            for (Object unit : seq.units) {
                if (!(unit instanceof Expansion)) {
                    throw new UnsupportedOperationException("Sequence element is not an Expansion");
                }
                AntlrRuleComponent processed = processRule((Expansion) unit, lexerDefinitions, parserRuleNames);
                if (processed != null) {
                    processedRules.add(processed);
                }
            }
            if (processedRules.isEmpty()) {
                return null; // e.g. { .. java code ..} { .. java code .. }
            } else if (processedRules.size() == 1) {
                return processedRules.get(0); // If only one element (e.g. <TOKEN> { .. java code .. }), promote it
            } else {
                return new AntlrSequence(processedRules);
            }
        } else if (expansion instanceof Lookahead) {
            return null;
        } else if (expansion instanceof Choice) {
            Choice choice = (Choice) expansion;
            if (choice.getChoices().size() <= 1) {
                throw new IllegalStateException("Choice must have at least 2 choices");
            }
            List<AntlrRuleComponent> processedRules = new ArrayList<>();
            for (Object choiceObj : choice.getChoices()) {
                if (!(choiceObj instanceof Expansion)) {
                    throw new UnsupportedOperationException("Choice element is not an Expansion");
                }
                AntlrRuleComponent processed = processRule((Expansion) choiceObj, lexerDefinitions, parserRuleNames);
                if (processed != null) {
                    processedRules.add(processed);
                }
            }
            // If one of the choice options didn't map to a subrule or element (e.g. it was an action without parser function
            // terminals, it was a JAVA_CODE non-terminal reference, etc), then the entire choice must be considered optional
            // because the "null" option is effectively a fallback case
            Character quantifier = (processedRules.size() != choice.getChoices().size()) ? '?' : null;
            boolean isSequence = processedRules.size() == 1;
            if (processedRules.isEmpty()) {
                return null; // Epsilon() | Epsilon()
            } else if (isSequence) {
                return processedRules.get(0).quantify(quantifier); // e.g. <TOKEN> | { .. java code .. }
            } else {
                return new AntlrChoice(processedRules, quantifier);
            }
        } else if (expansion instanceof RStringLiteral) {
            RStringLiteral literal = (RStringLiteral) expansion;
            // Find the lexer rule that covers this literal (if it's case insensitive grammar it will be fragmentized)
            String ruleBody = RegularExpressionProcessor.toLexerLiteralRuleElement(literal.image, Options.getIgnoreCase());
            RuleDefinition element = lexerDefinitions.getRuleByBody(ruleBody);
            if (element == null) {
                throw new UnsupportedOperationException("Cannot generate rule element for string literal '" +
                        literal.image + "' as ANTLR parser rules can only contain string literals that exactly match " +
                        "lexer rules and none was found");
            }
            return new AntlrSingleElement(element.getName());
        } else if (expansion instanceof Action) {
            Action action = (Action) expansion;
            Token prevToken = new Token();
            // Some non terminals may appear inside actions, e.g. { refValue = PackageName(); } where PackageName is a
            // parser rule. We use a heuristic to find them and process them as a sequence of NonTerminal expansions.
            // WARNING: This will not properly handle the case where the action does not call a parser rule exactly once
            // due to it appearing inside if statements, for loops, etc.
            List<Token> parserFunctionCalls = new ArrayList<>();
            for (Token token : action.getActionTokens()) {
                boolean isParserFuncCall =
                        token.kind == JavaCCParserConstants.IDENTIFIER
                                && parserRuleNames.contains(token.image)
                                && prevToken.kind != JavaCCParserConstants.NEW // new Blah( is object construction
                                && token.next != null && token.next.kind == JavaCCParserConstants.LPAREN;
                prevToken = token;
                if (isParserFuncCall) {
                    parserFunctionCalls.add(token);
                }
            }
            if (parserFunctionCalls.isEmpty()) {
                return null; // e.g. { .. java code .. }
            } else if (parserFunctionCalls.size() == 1) {
                return new AntlrSingleElement(JavaCCToAntlrConverter.uncapitalize(parserFunctionCalls.get(0).image)); // e.g. { str = ParserRule(); }
            } else {
                List<AntlrRuleComponent> components = new ArrayList<>();
                for (Token token : parserFunctionCalls) {
                    components.add(new AntlrSingleElement(JavaCCToAntlrConverter.uncapitalize(token.image)));
                }
                return new AntlrSequence(components); // e.g. { str1 = ParserRule1(); str2 = ParserRule2(); }
            }
        } else if (expansion instanceof NonTerminal) {
            NonTerminal nonTerminal = (NonTerminal) expansion;
            // If the non terminal is not a known rule name it should be ignored (probably a JavaCodeProduction call)
            if (parserRuleNames.contains(nonTerminal.getName())) {
                return new AntlrSingleElement(JavaCCToAntlrConverter.uncapitalize(nonTerminal.getName()));
            } else {
                return null;
            }
        } else if (expansion instanceof ZeroOrOne) {
            ZeroOrOne zeroOrOne = (ZeroOrOne) expansion;
            AntlrRuleComponent processed = processRule(zeroOrOne.expansion, lexerDefinitions, parserRuleNames);
            return processed != null ? processed.quantify('?') : null;
        } else if (expansion instanceof ZeroOrMore) {
            ZeroOrMore zeroOrMore = (ZeroOrMore) expansion;
            AntlrRuleComponent processed = processRule(zeroOrMore.expansion, lexerDefinitions, parserRuleNames);
            return processed != null ? processed.quantify('*') : null;
        } else if (expansion instanceof OneOrMore) {
            OneOrMore oneOrMore = (OneOrMore) expansion;
            AntlrRuleComponent processed = processRule(oneOrMore.expansion, lexerDefinitions, parserRuleNames);
            return processed != null ? processed.quantify('+') : null;
        } else if (expansion instanceof TryBlock) {
            TryBlock tryBlock = (TryBlock) expansion;
            return processRule(tryBlock.exp, lexerDefinitions, parserRuleNames);
        } else if (expansion instanceof RJustName) {
            RJustName justName = (RJustName) expansion;
            return new AntlrSingleElement(justName.label);
        } else if (expansion instanceof REndOfFile) {
            return new AntlrSingleElement("EOF");
        } else {
            throw new UnsupportedOperationException("Not sure: " + expansion.getClass().getSimpleName());
        }
    }
}


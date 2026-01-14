package com.strumenta.javacc;

import org.javacc.parser.*;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

public class RegularExpressionProcessor {

    public static String tokenProcess(RegularExpression rexp, boolean ignoreCase) {
        if (rexp instanceof RCharacterList) {
            RCharacterList charList = (RCharacterList) rexp;
            String prefix = charList.negated_list ? "~" : "";
            StringBuilder sb = new StringBuilder();
            for (Object descriptor : charList.descriptors) {
                sb.append(toLexerCharSetRuleElement(descriptor));
            }
            return prefix + "[" + sb.toString() + "]";
        } else if (rexp instanceof RStringLiteral) {
            RStringLiteral literal = (RStringLiteral) rexp;
            if (literal.image.equals("'")) {
                return "'\\''";
            } else {
                return toLexerLiteralRuleElement(literal.image, ignoreCase);
            }
        } else if (rexp instanceof RSequence) {
            RSequence seq = (RSequence) rexp;
            List<String> parts = new ArrayList<>();
            for (Object unit : seq.units) {
                if (!(unit instanceof RegularExpression)) {
                    throw new UnsupportedOperationException("Sequence element is not a RegularExpression");
                }
                parts.add(tokenProcess((RegularExpression) unit, ignoreCase));
            }
            return String.join(" ", parts);
        } else if (rexp instanceof RZeroOrMore) {
            RZeroOrMore zeroOrMore = (RZeroOrMore) rexp;
            return "(" + tokenProcess(zeroOrMore.regexpr, ignoreCase) + ")*";
        } else if (rexp instanceof ROneOrMore) {
            ROneOrMore oneOrMore = (ROneOrMore) rexp;
            return "(" + tokenProcess(oneOrMore.regexpr, ignoreCase) + ")+";
        } else if (rexp instanceof RZeroOrOne) {
            RZeroOrOne zeroOrOne = (RZeroOrOne) rexp;
            return "(" + tokenProcess(zeroOrOne.regexpr, ignoreCase) + ")?";
        } else if (rexp instanceof RJustName) {
            RJustName justName = (RJustName) rexp;
            return getAntlrTokenName(justName);
        } else if (rexp instanceof RChoice) {
            RChoice choice = (RChoice) rexp;
            List<String> parts = new ArrayList<>();
            for (Object choiceObj : choice.getChoices()) {
                if (!(choiceObj instanceof RegularExpression)) {
                    throw new UnsupportedOperationException("Choice element is not a RegularExpression");
                }
                parts.add(tokenProcess((RegularExpression) choiceObj, ignoreCase));
            }
            return "(" + String.join(" | ", parts) + ")";
        } else {
            throw new UnsupportedOperationException("Not sure: " + rexp.getClass().getSimpleName());
        }
    }

    private static String getAntlrTokenName(RJustName rexp) {
        String label = rexp.label;
        if (label.startsWith("_")) {
            return "US" + label;
        }
        return label;
    }

    private static String toLexerCharSetRuleElement(Object descriptor) {
        if (descriptor instanceof SingleCharacter) {
            SingleCharacter singleChar = (SingleCharacter) descriptor;
            return toLexerRuleElement(singleChar.ch, LexerElement.CharSet);
        } else if (descriptor instanceof CharacterRange) {
            CharacterRange range = (CharacterRange) descriptor;
            return range.getLeft() + "-" + range.getRight();
        } else {
            throw new UnsupportedOperationException("Not sure: " + descriptor.getClass().getSimpleName());
        }
    }

    public static String toLexerLiteralRuleElement(String str, boolean ignoreCase) {
        List<DefinitionPart> definitionParts;
        if (ignoreCase) {
            definitionParts = convertDefinitionToCI(str);
        } else {
            definitionParts = new ArrayList<>();
            definitionParts.add(new DefinitionPart(str, true));
        }
        
        return definitionParts.stream()
                .map(part -> {
                    if (part.isLiteral()) {
                        StringBuilder sb = new StringBuilder("'");
                        for (char ch : part.getBody().toCharArray()) {
                            sb.append(toLexerRuleElement(ch, LexerElement.Literal));
                        }
                        sb.append("'");
                        return sb.toString();
                    } else {
                        return part.getBody();
                    }
                })
                .collect(Collectors.joining(" "));
    }

    private static List<DefinitionPart> convertDefinitionToCI(String ruleDefinitionBody) {
        List<DefinitionPart> definitionParts = new ArrayList<>();
        for (char ch : ruleDefinitionBody.toCharArray()) {
            String charStr = String.valueOf(ch);
            if ((ch >= 'a' && ch <= 'z') || (ch >= 'A' && ch <= 'Z')) {
                if (definitionParts.isEmpty() || definitionParts.get(definitionParts.size() - 1).isLiteral()) {
                    definitionParts.add(new DefinitionPart(charStr.toUpperCase(), false));
                } else {
                    DefinitionPart last = definitionParts.get(definitionParts.size() - 1);
                    last.setBody(last.getBody() + " " + charStr.toUpperCase());
                }
            } else {
                if (definitionParts.isEmpty() || !definitionParts.get(definitionParts.size() - 1).isLiteral()) {
                    definitionParts.add(new DefinitionPart(charStr, true));
                } else {
                    DefinitionPart last = definitionParts.get(definitionParts.size() - 1);
                    last.setBody(last.getBody() + charStr);
                }
            }
        }
        return definitionParts;
    }

    private enum LexerElement {
        Literal, CharSet
    }

    private static String toLexerRuleElement(char ch, LexerElement elementType) {
        if ((int) ch == 12) {
            return "\\f";
        }

        String escapedCommon = escapeLexerElementCommon(ch);
        
        if (elementType == LexerElement.Literal) {
            if (ch == '\'') {
                return "\\'";
            }
            return escapedCommon;
        } else {
            if (ch == ']') {
                return "\\]";
            } else if (ch == '-') {
                return "\\-";
            }
            return escapedCommon;
        }
    }

    private static String escapeLexerElementCommon(char ch) {
        switch (ch) {
            case '\\':
                return "\\\\";
            case ' ':
                return " ";
            case '\r':
                return "\\r";
            case '\n':
                return "\\n";
            case '\t':
                return "\\t";
            case '\b':
                return "\\b";
            default:
                if (Character.isWhitespace(ch) || Character.isISOControl(ch) || Character.getType(ch) == Character.FORMAT) {
                    return String.format("\\u%04X", (int) ch);
                } else {
                    return String.valueOf(ch);
                }
        }
    }
}

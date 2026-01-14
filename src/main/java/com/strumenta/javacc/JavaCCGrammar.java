package com.strumenta.javacc;

import org.javacc.parser.NormalProduction;
import org.javacc.parser.TokenProduction;

import java.util.List;

public class JavaCCGrammar {
    private final List<TokenProduction> tokenRules;
    private final List<NormalProduction> parserRules;
    private final ChangeStateFunctions changeStateFunctions;

    public JavaCCGrammar(List<TokenProduction> tokenRules,
                         List<NormalProduction> parserRules,
                         ChangeStateFunctions changeStateFunctions) {
        this.tokenRules = tokenRules;
        this.parserRules = parserRules;
        this.changeStateFunctions = changeStateFunctions;
    }

    public List<TokenProduction> getTokenRules() {
        return tokenRules;
    }

    public List<NormalProduction> getParserRules() {
        return parserRules;
    }

    public ChangeStateFunctions getChangeStateFunctions() {
        return changeStateFunctions;
    }

    public AntlrGrammar convertToAntlr(String name) {
        LexerDefinitions lexerDefinitions = JavaCCToAntlrConverter.generateLexerDefinitions(
                name + "Lexer", tokenRules, changeStateFunctions);
        ParserDefinitions parserDefinitions = JavaCCToAntlrConverter.generateParserDefinitions(
                name + "Parser", parserRules, lexerDefinitions);
        return new AntlrGrammar(lexerDefinitions, parserDefinitions);
    }
}

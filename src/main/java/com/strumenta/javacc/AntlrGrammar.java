package com.strumenta.javacc;

import org.snt.inmemantlr.GenericParser;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;

public class AntlrGrammar {
    private final LexerDefinitions lexerDefinitions;
    private final ParserDefinitions parserDefinitions;

    public AntlrGrammar(LexerDefinitions lexerDefinitions, ParserDefinitions parserDefinitions) {
        this.lexerDefinitions = lexerDefinitions;
        this.parserDefinitions = parserDefinitions;
    }

    public LexerDefinitions getLexerDefinitions() {
        return lexerDefinitions;
    }

    public ParserDefinitions getParserDefinitions() {
        return parserDefinitions;
    }

    private String lexerCode() {
        return lexerDefinitions.generate();
    }

    private String parserCode() {
        return parserDefinitions.generate(lexerDefinitions.getName());
    }

    public void saveLexer(File file) throws IOException {
        try (PrintWriter out = new PrintWriter(new FileWriter(file))) {
            out.print(lexerCode());
        }
    }

    public void saveParser(File file) throws IOException {
        try (PrintWriter out = new PrintWriter(new FileWriter(file))) {
            out.print(parserCode());
        }
    }

    public GenericParser genericParser() throws org.snt.inmemantlr.exceptions.CompilationException {
        GenericParser genericParser = new GenericParser(lexerCode(), parserCode());
        genericParser.compile();
        return genericParser;
    }
}


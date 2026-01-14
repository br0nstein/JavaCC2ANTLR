package com.strumenta.javacc;

import org.snt.inmemantlr.GenericParser;
import org.snt.inmemantlr.comp.CompilerOptionsProvider;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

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

        // Use Java 11 instead of the default Java 7
        CompilerOptionsProvider java11Provider = new CompilerOptionsProvider() {
            private final Collection<String> cp = new ArrayList<>();

            @Override
            public Collection<String> getClassPath() {
                return cp;
            }

            @Override
            public void setClassPath(Collection<String> cp) {
                this.cp.addAll(cp);
            }

            @Override
            public Collection<String> getOptions() {
                List<String> optionList = new ArrayList<>();
                optionList.add("-source");
                optionList.add("11");
                optionList.add("-target");
                optionList.add("11");
                return optionList;
            }
        };

        genericParser.setCompilerOptionsProvider(java11Provider);
        genericParser.compile();
        return genericParser;
    }
}


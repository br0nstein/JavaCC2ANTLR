package com.strumenta.javacc;

import org.snt.inmemantlr.GenericParser;
import org.snt.inmemantlr.comp.CompilerOptionsProvider;

import java.io.File;
import java.io.PrintWriter;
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

    public void saveLexer(File file) {
        try (PrintWriter out = new PrintWriter(file)) {
            out.print(lexerCode());
        } catch (Exception ex) {
            throw new RuntimeException("Unable to save lexer to " + file, ex);
        }
    }

    public void saveParser(File file) {
        try (PrintWriter out = new PrintWriter(file)) {
            out.print(parserCode());
        } catch (Exception ex) {
            throw new RuntimeException("Unable to save parser to " + file, ex);
        }
    }

    public GenericParser genericParser() {
        GenericParser genericParser = new GenericParser(lexerCode(), parserCode());
        genericParser.setCompilerOptionsProvider(new Java11CompilerOptionsProvider());
        try {
            genericParser.compile();
        } catch (Exception ex) {
            throw new RuntimeException("Unable to compile ANTLR grammar", ex);
        }
        return genericParser;
    }

    private static final class Java11CompilerOptionsProvider implements CompilerOptionsProvider {
        private Collection<String> classPath = List.of();

        @Override
        public Collection<String> getOptions() {
            return List.of("-source", "11", "-target", "11");
        }

        @Override
        public void setClassPath(Collection<String> classPath) {
            this.classPath = classPath;
        }

        @Override
        public Collection<String> getClassPath() {
            return classPath;
        }
    }
}

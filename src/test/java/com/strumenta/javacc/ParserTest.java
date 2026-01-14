package com.strumenta.javacc;

import org.junit.jupiter.api.Test;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ParserTest {
    private static void runTest(String fileBaseName) {
        File file = new File("src/test/resources/parser/" + fileBaseName + ".jj");
        String grammarName = capitalize(stripExtension(file.getName()));
        JavaCCGrammar javaCCGrammar = JavaCCLoader.loadJavaCCGrammar(file);
        AntlrGrammar antlrGrammar = javaCCGrammar.convertToAntlr(grammarName);
        String expectedLexerFilename = Character.toUpperCase(fileBaseName.charAt(0))
                + fileBaseName.substring(1) + "Parser.g4";
        File expectedFile = new File("src/test/resources/parser/" + expectedLexerFilename);
        try {
            String expectedLexer = Files.readString(expectedFile.toPath(), StandardCharsets.UTF_8);
            assertEquals(expectedLexer,
                    antlrGrammar.getParserDefinitions().generate(antlrGrammar.getLexerDefinitions().getName()));
        } catch (IOException ex) {
            throw new RuntimeException("Unable to read expected parser file", ex);
        }
    }

    @Test
    void basics() {
        runTest("basics");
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
}

package com.strumenta.javacc;

import org.junit.jupiter.api.Test;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class LexerTest {

    private static void runTest(String fileBaseName) throws Exception {
        File file = new File("src/test/resources/lexer/" + fileBaseName + ".jj");
        String grammarName = capitalizeFirst(getNameWithoutExtension(file));
        JavaCCGrammar javaCCGrammar = JavaCCLoader.loadJavaCCGrammar(file);
        AntlrGrammar antlrGrammar = JavaCCToAntlrConverter.convertToAntlr(javaCCGrammar, grammarName);
        String expectedLexerFilename = capitalizeFirst(fileBaseName) + "Lexer.g4";
        String expectedLexer = new String(Files.readAllBytes(
                new File("src/test/resources/lexer/" + expectedLexerFilename).toPath()));
        assertEquals(expectedLexer, antlrGrammar.getLexerDefinitions().generate());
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

    @Test
    public void pushPopStateFuncs() throws Exception {
        runTest("pushPopStateFuncs");
    }

    @Test
    public void unnamedTokens() throws Exception {
        runTest("unnamedTokens");
    }

    @Test
    public void multiStateTokens() throws Exception {
        runTest("multiStateTokens");
    }

    @Test
    public void caseInsensitive() throws Exception {
        // Note that unlike the other letters, rule A does not get generated as a fragment since there
        // is a real rule matching that literal (e.g. for parsing <a> HTML tags)
        runTest("caseInsensitive");
    }
}


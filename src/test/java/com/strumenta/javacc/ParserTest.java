package com.strumenta.javacc;

import org.junit.jupiter.api.Test;

import java.io.File;
import java.nio.file.Files;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class ParserTest {

    private static void runTest(String fileBaseName) throws Exception {
        File file = new File("src/test/resources/parser/" + fileBaseName + ".jj");
        String grammarName = capitalizeFirst(getNameWithoutExtension(file));
        JavaCCGrammar javaCCGrammar = JavaCCLoader.loadJavaCCGrammar(file);
        AntlrGrammar antlrGrammar = JavaCCToAntlrConverter.convertToAntlr(javaCCGrammar, grammarName);
        String expectedParserFilename = capitalizeFirst(fileBaseName) + "Parser.g4";
        String expectedParser = new String(Files.readAllBytes(
                new File("src/test/resources/parser/" + expectedParserFilename).toPath()));
        assertEquals(expectedParser, antlrGrammar.getParserDefinitions().generate(antlrGrammar.getLexerDefinitions().getName()));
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
    public void basics() throws Exception {
        runTest("basics");
    }
}


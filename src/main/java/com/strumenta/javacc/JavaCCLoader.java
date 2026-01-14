package com.strumenta.javacc;

import org.javacc.parser.JavaCCGlobals;
import org.javacc.parser.JavaCCParser;
import org.javacc.parser.JavaCCParserConstants;
import org.javacc.parser.Main;
import org.javacc.parser.Options;
import org.javacc.parser.Token;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.util.List;

public final class JavaCCLoader {
    public static final String PUSH_STATE_FUNC = "pushStateFunc";
    public static final String POP_STATE_FUNC = "popStateFunc";

    private JavaCCLoader() {
    }

    public static JavaCCGrammar loadJavaCCGrammar(File javaCCGrammarFile) {
        Main.reInitAll();
        try (FileInputStream inputStream = new FileInputStream(javaCCGrammarFile)) {
            JavaCCParser javaccParser = new JavaCCParser(inputStream);
            Options.init();
            javaccParser.javacc_input();
            return new JavaCCGrammar(JavaCCGlobals.rexprlist, JavaCCGlobals.bnfproductions, getChangeStateFunctions());
        } catch (Exception ex) {
            throw new RuntimeException("Unable to load JavaCC grammar from " + javaCCGrammarFile, ex);
        }
    }

    private static ChangeStateFunctions getChangeStateFunctions() {
        List<?> tokenMgrDecls = JavaCCGlobals.token_mgr_decls;
        String pushState = findStateChangeFunction(tokenMgrDecls, PUSH_STATE_FUNC);
        String popState = findStateChangeFunction(tokenMgrDecls, POP_STATE_FUNC);
        return new ChangeStateFunctions(pushState, popState);
    }

    private static String findStateChangeFunction(List<?> tokenMgrDecls, String func) {
        if (tokenMgrDecls == null) {
            return null;
        }
        for (Object obj : tokenMgrDecls) {
            if (!(obj instanceof Token)) {
                continue;
            }
            Token token = (Token) obj;
            if (token.kind == JavaCCParserConstants.IDENTIFIER
                    && func.equals(token.image)
                    && token.next != null
                    && token.next.kind == JavaCCParserConstants.ASSIGN
                    && token.next.next != null
                    && token.next.next.kind == JavaCCParserConstants.STRING_LITERAL) {
                String image = token.next.next.image;
                if (image == null) {
                    return null;
                }
                if (image.startsWith("\"")) {
                    image = image.substring(1);
                }
                if (image.endsWith("\"")) {
                    image = image.substring(0, image.length() - 1);
                }
                return image;
            }
        }
        return null;
    }
}

package com.strumenta.javacc;

import org.javacc.parser.*;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.util.List;

public class JavaCCLoader {
    public static final String PUSH_STATE_FUNC = "pushStateFunc";
    public static final String POP_STATE_FUNC = "popStateFunc";

    public static JavaCCGrammar loadJavaCCGrammar(File javaCCGrammarFile) throws FileNotFoundException, ParseException {
        Main.reInitAll();
        JavaCCParser javaccParser = new JavaCCParser(new FileInputStream(javaCCGrammarFile));
        Options.init();
        javaccParser.javacc_input();
        return new JavaCCGrammar(JavaCCGlobals.rexprlist, JavaCCGlobals.bnfproductions, getChangeStateFunctions());
    }

    /**
     * Support user-defined functions that when they appear in lexer rule actions, tell us that we need to generate either
     * "popMode" or "pushMode" commands, rather than "mode" commands. You must create variables pushStateFunc and popStateFunc
     * assigned to the name of the corresponding functions used by your actions, so those actions can be identified.
     * We support this because it is otherwise impossible to accurately identify when a rule necessitates a pushMode vs popMode.
     *
     * <p>Example:
     * <pre>{@code
     * TOKEN_MGR_DECLS : {
     *   List<Integer> stateStack = new ArrayList<Integer>();
     *
     *   void push() {
     *     stateStack.add(curLexState);
     *   }
     *
     *   void pop() {
     *     SwitchTo(stateStack.remove(stateStack.size() - 1));
     *   }
     *
     *   private String pushStateFunc = "push";   <----- Your javacc grammar must define this variable
     *   private String popStateFunc = "pop";     <----- Your javacc grammar must define this variable
     * }
     *
     * <JAVA> MORE :
     * {
     *   "/*" { push(); } : IN_JAVA_COMMENT
     * }
     * <IN_JAVA_COMMENT> MORE :
     * {
     *   < ~[] >
     * }
     * <IN_JAVA_COMMENT> SPECIAL_TOKEN :
     * {
     *   <JAVA_COMMENT: "*{@literal /}" > { pop(); }
     * }
     * }</pre>
     */
    private static ChangeStateFunctions getChangeStateFunctions() {
        List tokenMgrDecls = JavaCCGlobals.token_mgr_decls;
        String pushState = findStateChangeFunction(tokenMgrDecls, PUSH_STATE_FUNC);
        String popState = findStateChangeFunction(tokenMgrDecls, POP_STATE_FUNC);
        return new ChangeStateFunctions(pushState, popState);
    }

    private static String findStateChangeFunction(List tokenMgrDecls, String func) {
        if (tokenMgrDecls == null) {
            return null;
        }
        for (Object obj : tokenMgrDecls) {
            Token token = (Token) obj;
            if (token.kind == JavaCCParserConstants.IDENTIFIER && token.image.equals(func)
                    && token.next.kind == JavaCCParserConstants.ASSIGN
                    && token.next.next.kind == JavaCCParserConstants.STRING_LITERAL) {
                String image = token.next.next.image;
                if (image.startsWith("\"") && image.endsWith("\"")) {
                    return image.substring(1, image.length() - 1);
                }
                return image;
            }
        }
        return null;
    }
}


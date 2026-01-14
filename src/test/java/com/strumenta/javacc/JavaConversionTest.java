package com.strumenta.javacc;

import com.strumenta.kolasu.parsing.ParseTreeLeaf;
import com.strumenta.kolasu.parsing.ParseTreeNode;
import org.antlr.v4.runtime.ParserRuleContext;
import org.antlr.v4.runtime.Vocabulary;
import org.antlr.v4.runtime.tree.ParseTree;
import org.antlr.v4.runtime.tree.TerminalNode;
import org.javacc.parser.JavaCCGlobals;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.snt.inmemantlr.GenericParser;

import java.io.File;
import java.io.IOException;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SpecialClassLoader extends ClassLoader {
    private static final Logger LOGGER = LoggerFactory.getLogger(SpecialClassLoader.class);
    private final java.util.Map<String, byte[]> classMap = new java.util.HashMap<>();

    public SpecialClassLoader(ClassLoader parent) {
        super(parent);
    }

    @Override
    protected Class<?> findClass(String name) throws ClassNotFoundException {
        byte[] bytes = classMap.get(name);
        if (bytes == null) {
            bytes = classMap.get(name.replace(".", "/"));
            if (bytes == null) {
                LOGGER.error("Could not find {}", name);
                return super.findClass(name);
            }
        }
        return defineClass(name, bytes, 0, bytes.length);
    }

    public void addClass(String className, byte[] bytes) {
        classMap.put(className, bytes);
    }
}

public class JavaConversionTest {
    private static final Logger LOGGER = LoggerFactory.getLogger(JavaConversionTest.class);
    private static GenericParser genericParser;
    private static Vocabulary vocabulary;
    private static int succeeded = 0;
    private static final Set<String> quarantinedFiles = new HashSet<>();

    static {
        // Add quarantined files
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/base/Ascii.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/base/CaseFormat.java");
        quarantinedFiles.add("src/test/resources/guava-src/com/google/common/base/CharMatcher.java");
        // ... (add more as needed)
    }

    @BeforeAll
    public static void setup() throws Exception {
        File file = new File("src/test/resources/java.jj");
        String grammarName = capitalizeFirst(getNameWithoutExtension(file));

        JavaCCGlobals.reInit();
        JavaCCGrammar javaCCGrammar = JavaCCLoader.loadJavaCCGrammar(file);
        AntlrGrammar antlrGrammar = JavaCCToAntlrConverter.convertToAntlr(javaCCGrammar, grammarName);
        genericParser = antlrGrammar.genericParser();
        
        var element = genericParser.getAllCompiledObjects().stream()
                .filter(obj -> obj.isLexer())
                .findFirst()
                .orElseThrow();
        
        SpecialClassLoader specialClassLoader = new SpecialClassLoader(JavaConversionTest.class.getClassLoader());
        element.getByteCodeObjects().forEach(obj -> 
            specialClassLoader.addClass(obj.getClassName(), obj.getBytes()));
        
        Class<?> lexerClass = specialClassLoader.loadClass("JavaLexer");
        Field vocabField = lexerClass.getField("VOCABULARY");
        vocabulary = (Vocabulary) vocabField.get(null);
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

    private static ParseTreeNode toParseTree(ParserRuleContext node, Vocabulary vocabulary) {
        String nodeName = node.getClass().getSimpleName();
        if (nodeName.endsWith("Context")) {
            nodeName = nodeName.substring(0, nodeName.length() - "Context".length());
        }
        ParseTreeNode res = new ParseTreeNode(nodeName);
        
        if (node.children != null) {
            for (ParseTree child : node.children) {
                if (child instanceof ParserRuleContext) {
                    res.child(toParseTree((ParserRuleContext) child, vocabulary));
                } else if (child instanceof TerminalNode) {
                    TerminalNode termNode = (TerminalNode) child;
                    res.child(new ParseTreeLeaf(
                        vocabulary.getSymbolicName(termNode.getSymbol().getType()),
                        termNode.getText()));
                }
            }
        }
        return res;
    }

    @Test
    public void loadJavaParser() throws Exception {
        String code = "class A { }";
        ParserRuleContext ast = genericParser.parse(code);
        ParseTreeNode parseTree = toParseTree(ast, vocabulary);
        String expected = "CompilationUnit\n" +
                "  Modifiers\n" +
                "  ClassOrInterfaceDeclaration\n" +
                "    T:CLASS[class]\n" +
                "    SimpleName\n" +
                "      Identifier\n" +
                "        T:IDENTIFIER[A]\n" +
                "    ClassOrInterfaceBody\n" +
                "      T:LBRACE[{]\n" +
                "      T:RBRACE[}]\n" +
                "  T:EOF[<EOF>]\n";
        assertEquals(expected, parseTree.multiLineString());
    }

    @Test
    public void canParseAllGuava() {
        File guavaSrc = new File("src/test/resources/guava-src");
        parseDir(guavaSrc);
        LOGGER.warn("Skipped {} quarantined Java files ({} succeeded)", quarantinedFiles.size(), succeeded);
    }

    private void parseDir(File src) {
        File[] files = src.listFiles();
        if (files == null) return;

        for (File file : files) {
            if (file.isDirectory()) {
                parseDir(file);
            } else if (file.isFile() && file.getName().endsWith(".java")) {
                try {
                    parseJavaFile(file);
                    if (quarantinedFiles.contains(file.toString())) {
                        throw new RuntimeException("Quarantined file " + file + " succeeded, please update quarantined list");
                    }
                } catch (Exception e) {
                    if (!quarantinedFiles.contains(file.toString())) {
                        throw e;
                    }
                }
            }
        }
    }

    private void parseJavaFile(File javaFile) {
        System.out.println("Parsing " + javaFile);
        try {
            genericParser.parse(javaFile);
            succeeded++;
        } catch (Exception e) {
            throw new RuntimeException("Issue parsing " + javaFile, e);
        }
    }
}


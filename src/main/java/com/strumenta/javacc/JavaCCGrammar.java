package com.strumenta.javacc;

import org.javacc.parser.NormalProduction;
import org.javacc.parser.TokenProduction;

import java.util.List;
import java.util.Objects;

public class JavaCCGrammar {
    private final List<TokenProduction> tokenRules;
    private final List<NormalProduction> parserRules;
    private final ChangeStateFunctions changeStateFunctions;

    public JavaCCGrammar(List<TokenProduction> tokenRules, List<NormalProduction> parserRules, ChangeStateFunctions changeStateFunctions) {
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

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        JavaCCGrammar that = (JavaCCGrammar) o;
        return Objects.equals(tokenRules, that.tokenRules) &&
                Objects.equals(parserRules, that.parserRules) &&
                Objects.equals(changeStateFunctions, that.changeStateFunctions);
    }

    @Override
    public int hashCode() {
        return Objects.hash(tokenRules, parserRules, changeStateFunctions);
    }

    @Override
    public String toString() {
        return "JavaCCGrammar{" +
                "tokenRules=" + tokenRules +
                ", parserRules=" + parserRules +
                ", changeStateFunctions=" + changeStateFunctions +
                '}';
    }
}


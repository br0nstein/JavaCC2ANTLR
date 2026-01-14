package com.strumenta.javacc;

import org.snt.inmemantlr.comp.CompilerOptionsProvider;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/**
 * Custom compiler options provider that uses Java 11 instead of Java 7
 */
public class Java11CompilerOptionsProvider implements CompilerOptionsProvider {

    private final Collection<String> cp = new ArrayList<>();

    public Collection<String> getClassPath() {
        return cp;
    }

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
}


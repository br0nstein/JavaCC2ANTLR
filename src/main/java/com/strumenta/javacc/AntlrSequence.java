package com.strumenta.javacc;

import java.util.List;

public class AntlrSequence extends AntlrRuleComponent {
    private final List<AntlrRuleComponent> elements;

    public AntlrSequence(List<AntlrRuleComponent> elements) {
        this(elements, null);
    }

    public AntlrSequence(List<AntlrRuleComponent> elements, Character quantifier) {
        this.elements = elements;
        this.quantifier = quantifier;
        if (!(elements.size() > 1 || (elements.size() == 1
                && elements.get(0).getQuantifier() != null
                && quantifier != null))) {
            throw new IllegalArgumentException("Invalid sequence size");
        }
    }

    @Override
    public String print(boolean asRoot) {
        StringBuilder joined = new StringBuilder();
        for (int i = 0; i < elements.size(); i++) {
            if (i > 0) {
                joined.append(' ');
            }
            joined.append(elements.get(i));
        }
        return quantifier != null ? "(" + joined + ")" + quantifier : joined.toString();
    }
}

package com.strumenta.javacc;

import java.util.List;

public class AntlrChoice extends AntlrRuleComponent {
    private final List<AntlrRuleComponent> elements;

    public AntlrChoice(List<AntlrRuleComponent> elements) {
        this(elements, null);
    }

    public AntlrChoice(List<AntlrRuleComponent> elements, Character quantifier) {
        this.elements = elements;
        this.quantifier = quantifier;
        if (elements.size() <= 1) {
            throw new IllegalArgumentException("Choice must have multiple elements");
        }
    }

    @Override
    public String print(boolean asRoot) {
        boolean blockFormat = asRoot && quantifier == null;
        String separator = blockFormat ? "\n    | " : " | ";
        String prefix = blockFormat ? "\n    " : "";
        String postfix = blockFormat ? "\n    " : "";
        StringBuilder joined = new StringBuilder(prefix);
        for (int i = 0; i < elements.size(); i++) {
            if (i > 0) {
                joined.append(separator);
            }
            joined.append(elements.get(i));
        }
        joined.append(postfix);
        String joinedStr = joined.toString();
        if (blockFormat) {
            return joinedStr;
        }
        return quantifier != null ? "(" + joinedStr + ")" + quantifier : "(" + joinedStr + ")";
    }
}

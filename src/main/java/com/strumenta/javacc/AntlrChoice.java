package com.strumenta.javacc;

import java.util.List;
import java.util.stream.Collectors;

public class AntlrChoice extends AntlrRuleComponent {
    private final List<AntlrRuleComponent> elements;

    public AntlrChoice(List<AntlrRuleComponent> elements, Character quantifier) {
        super(quantifier);
        if (elements.size() <= 1) {
            throw new IllegalArgumentException("Choice must have at least 2 elements");
        }
        this.elements = elements;
    }

    public AntlrChoice(List<AntlrRuleComponent> elements) {
        this(elements, null);
    }

    public List<AntlrRuleComponent> getElements() {
        return elements;
    }

    @Override
    public String print(boolean asRoot) {
        boolean blockFormat = asRoot && quantifier == null;
        String separator = blockFormat ? "\n    | " : " | ";
        String prefix = blockFormat ? "\n    " : "";
        String postfix = blockFormat ? "\n    " : "";
        
        String joined = elements.stream()
                .map(e -> e.print(false))
                .collect(Collectors.joining(separator, prefix, postfix));
        
        if (blockFormat) {
            return joined;
        } else if (quantifier != null) {
            return "(" + joined + ")" + quantifier;
        } else {
            return "(" + joined + ")";
        }
    }
}


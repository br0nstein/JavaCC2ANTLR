package com.strumenta.javacc;

import java.util.List;
import java.util.stream.Collectors;

public class AntlrSequence extends AntlrRuleComponent {
    private final List<AntlrRuleComponent> elements;

    public AntlrSequence(List<AntlrRuleComponent> elements, Character quantifier) {
        super(quantifier);
        // Only allow single element sequence if the element is quantified and the sequence is quantified
        if (!(elements.size() > 1 || (elements.size() == 1 && elements.get(0).getQuantifier() != null && quantifier != null))) {
            throw new IllegalArgumentException("Invalid sequence: must have multiple elements or be a quantified single element");
        }
        this.elements = elements;
    }

    public AntlrSequence(List<AntlrRuleComponent> elements) {
        this(elements, null);
    }

    public List<AntlrRuleComponent> getElements() {
        return elements;
    }

    @Override
    public String print(boolean asRoot) {
        String joined = elements.stream()
                .map(e -> e.print(false))
                .collect(Collectors.joining(" "));
        if (quantifier != null) {
            return "(" + joined + ")" + quantifier;
        } else {
            return joined;
        }
    }
}


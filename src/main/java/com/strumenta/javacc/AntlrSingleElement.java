package com.strumenta.javacc;

public class AntlrSingleElement extends AntlrRuleComponent {
    private final String element;

    public AntlrSingleElement(String element) {
        this(element, null);
    }

    public AntlrSingleElement(String element, Character quantifier) {
        if (element == null || element.isBlank()) {
            throw new IllegalArgumentException("Element cannot be blank");
        }
        this.element = element;
        this.quantifier = quantifier;
    }

    @Override
    public String print(boolean asRoot) {
        return element + (quantifier == null ? "" : quantifier);
    }
}

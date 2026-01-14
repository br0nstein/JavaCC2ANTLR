package com.strumenta.javacc;

public class AntlrSingleElement extends AntlrRuleComponent {
    private final String element;

    public AntlrSingleElement(String element, Character quantifier) {
        super(quantifier);
        if (element == null || element.trim().isEmpty()) {
            throw new IllegalArgumentException("Element cannot be blank");
        }
        this.element = element;
    }

    public AntlrSingleElement(String element) {
        this(element, null);
    }

    public String getElement() {
        return element;
    }

    @Override
    public String print(boolean asRoot) {
        return element + (quantifier != null ? quantifier : "");
    }
}


package com.strumenta.javacc;

public abstract class AntlrRuleComponent {
    protected Character quantifier;

    public Character getQuantifier() {
        return quantifier;
    }

    public void setQuantifier(Character quantifier) {
        this.quantifier = quantifier;
    }

    @Override
    public String toString() {
        return print(false);
    }

    public abstract String print(boolean asRoot);

    public AntlrRuleComponent quantify(char newQuantifier) {
        if (quantifier == null) {
            quantifier = newQuantifier;
            return this;
        }
        return new AntlrSequence(java.util.Collections.singletonList(this), newQuantifier);
    }
}

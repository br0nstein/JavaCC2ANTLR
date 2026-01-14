package com.strumenta.javacc;

public abstract class AntlrRuleComponent {
    protected Character quantifier;

    public AntlrRuleComponent() {
        this.quantifier = null;
    }

    public AntlrRuleComponent(Character quantifier) {
        this.quantifier = quantifier;
    }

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
        // Note that we nest it within a sequence if it's already quantified, to prevent concatenating quantifiers as doing
        // so leads to unpredictable runtime behavior in ANTLR. Example: ( (<TOKEN>)+ )? needs to serialize to (TOKEN+)?
        // and not as TOKEN+? for ANTLR to logically process it as TOKEN* (same as javacc handles it) and not as TOKEN+
        if (this.quantifier == null) {
            this.quantifier = newQuantifier;
            return this;
        } else {
            return new AntlrSequence(java.util.Collections.singletonList(this), newQuantifier);
        }
    }
}


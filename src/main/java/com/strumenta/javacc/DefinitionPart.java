package com.strumenta.javacc;

public class DefinitionPart {
    private String body;
    private final boolean literal;

    public DefinitionPart(String body, boolean literal) {
        this.body = body;
        this.literal = literal;
    }

    public String getBody() {
        return body;
    }

    public void setBody(String body) {
        this.body = body;
    }

    public boolean isLiteral() {
        return literal;
    }
}


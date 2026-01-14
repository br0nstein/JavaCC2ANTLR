package com.strumenta.javacc;

public class ChangeStateFunctions {
    private final String pushState;
    private final String popState;

    public ChangeStateFunctions(String pushState, String popState) {
        this.pushState = pushState;
        this.popState = popState;
    }

    public String getPushState() {
        return pushState;
    }

    public String getPopState() {
        return popState;
    }
}

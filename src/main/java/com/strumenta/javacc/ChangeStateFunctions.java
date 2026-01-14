package com.strumenta.javacc;

import java.util.Objects;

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

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        ChangeStateFunctions that = (ChangeStateFunctions) o;
        return Objects.equals(pushState, that.pushState) &&
                Objects.equals(popState, that.popState);
    }

    @Override
    public int hashCode() {
        return Objects.hash(pushState, popState);
    }

    @Override
    public String toString() {
        return "ChangeStateFunctions{" +
                "pushState='" + pushState + '\'' +
                ", popState='" + popState + '\'' +
                '}';
    }
}


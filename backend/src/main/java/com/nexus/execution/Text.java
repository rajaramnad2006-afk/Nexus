package com.nexus.execution;

final class Text {
    private Text() { }

    static String limit(String s) {
        return s == null || s.length() <= 1000 ? s : s.substring(0, 1000);
    }
}

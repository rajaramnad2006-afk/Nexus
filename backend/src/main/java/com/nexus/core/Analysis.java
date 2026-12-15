package com.nexus.core;

/** Structured result of classifying one message. */
public record Analysis(Category category, Priority priority, Sentiment sentiment, Department department) {
    public boolean hasAllFields() {
        return category != null && priority != null && sentiment != null && department != null;
    }
}

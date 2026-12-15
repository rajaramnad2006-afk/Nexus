package com.nexus.core;

import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/** Keyword classifier used when no LLM key is configured, so the app always runs for free. */
public final class RuleBasedAnalyzer {

    public Analysis analyse(String message) {
        String text = message == null ? "" : message.toLowerCase(Locale.ROOT);

        Category category = Category.OTHER;
        if (has(text, "payment", "refund", "charge", "charged", "deducted", "money", "invoice")) category = Category.PAYMENT;
        else if (has(text, "delivery", "delivered", "shipping", "shipment", "courier", "parcel")) category = Category.DELIVERY;
        else if (has(text, "broken", "damaged", "defective", "product", "quality")) category = Category.PRODUCT;
        else if (has(text, "login", "password", "account", "otp")) category = Category.ACCOUNT;

        boolean negative = has(text, "not", "never", "bad", "worst", "angry", "broken", "damaged", "failed",
                "twice", "late", "missing", "cannot", "can't", "didn't", "defective", "complaint");
        boolean positive = !negative && has(text, "great", "good", "thanks", "thank", "love", "excellent", "happy");
        Sentiment sentiment = negative ? Sentiment.NEGATIVE : positive ? Sentiment.POSITIVE : Sentiment.NEUTRAL;

        Priority priority = Priority.LOW;
        if (has(text, "fraud", "hacked", "unauthorized")) priority = Priority.CRITICAL;
        else if (has(text, "urgent", "twice", "double", "deducted", "immediately")) priority = Priority.HIGH;
        else if (negative) priority = Priority.MEDIUM;

        Department department = switch (category) {
            case PAYMENT -> Department.PAYMENT_SUPPORT;
            case DELIVERY -> Department.LOGISTICS;
            case PRODUCT -> Department.PRODUCT_SUPPORT;
            case ACCOUNT -> Department.ACCOUNT_SUPPORT;
            case OTHER -> Department.GENERAL_SUPPORT;
        };
        return new Analysis(category, priority, sentiment, department);
    }

    /** Whole-word match, so "not" does not match "notification". */
    private static boolean has(String text, String... words) {
        return List.of(words).stream()
                .anyMatch(w -> Pattern.compile("(?<![a-z])" + Pattern.quote(w) + "(?![a-z])").matcher(text).find());
    }
}

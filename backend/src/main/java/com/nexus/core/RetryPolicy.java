package com.nexus.core;

import java.time.Duration;

/** Exponential backoff: initial, initial*multiplier, initial*multiplier^2 ... capped at max. */
public record RetryPolicy(int maxAttempts, Duration initialDelay, double multiplier, Duration maxDelay) {
    public RetryPolicy {
        if (maxAttempts < 1) throw new IllegalArgumentException("maxAttempts must be at least 1");
        if (multiplier < 1) throw new IllegalArgumentException("multiplier must be at least 1");
    }

    public Duration delayAfter(int failedAttempt) {
        double millis = initialDelay.toMillis() * Math.pow(multiplier, failedAttempt - 1);
        return Duration.ofMillis((long) Math.min(millis, maxDelay.toMillis()));
    }
}

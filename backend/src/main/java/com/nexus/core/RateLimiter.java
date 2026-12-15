package com.nexus.core;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.LongSupplier;

/** Fixed-window limiter, held in memory (one instance only). */
public final class RateLimiter {
    private record Window(long start, int count) { }

    private final int limit;
    private final long windowMillis;
    private final LongSupplier clock;
    private final Map<String, Window> windows = new ConcurrentHashMap<>();

    public RateLimiter(int limit, long windowMillis, LongSupplier clock) {
        this.limit = limit;
        this.windowMillis = windowMillis;
        this.clock = clock;
    }

    public boolean tryAcquire(String key) {
        long now = clock.getAsLong();
        if (windows.size() > 10_000) windows.values().removeIf(w -> now - w.start() >= windowMillis);
        Window window = windows.compute(key, (k, w) ->
                w == null || now - w.start() >= windowMillis ? new Window(now, 1) : new Window(w.start(), w.count() + 1));
        return window.count() <= limit;
    }
}

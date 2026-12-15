package com.nexus.core;

/** A failure that will not fix itself (bad input), so retrying is pointless. */
public class NonRetryableException extends RuntimeException {
    public NonRetryableException(String message) { super(message); }
}

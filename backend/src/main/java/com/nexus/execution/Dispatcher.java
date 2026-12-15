package com.nexus.execution;

/** Hands a PENDING execution to a background worker. */
public interface Dispatcher {
    void dispatch(Long executionId);
}

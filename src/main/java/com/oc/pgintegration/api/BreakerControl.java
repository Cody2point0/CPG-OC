package com.oc.pgintegration.api;

/**
 * Provides programmatic control of a Power Grid breaker.
 */
public interface BreakerControl {

    // Attempts to place the breaker in the requested state.
    boolean cpgoc$setClosed(boolean closed);
}
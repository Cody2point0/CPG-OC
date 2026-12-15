package com.oc.pgintegration.api;

public interface BreakerEvents {

    // Receives native breaker events.
    interface Listener {
        void onStateChanged(boolean closed);
        void onCharged();
        void onTrip();
    }

    // Registers and removes event listeners.
    void cpgoc$addListener(Listener listener);
    void cpgoc$removeListener(Listener listener);

    // Dispatches breaker events.
    void cpgoc$emitStateChanged(boolean closed);
    void cpgoc$emitCharged();
    void cpgoc$emitTrip();
}
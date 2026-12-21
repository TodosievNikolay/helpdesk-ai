package io.github.todosievnikolay.helpdesk.ticket;

/** Declared from lowest to highest, so {@code compareTo} can be used to compare urgency. */
public enum Priority {
    LOW,
    MEDIUM,
    HIGH,
    CRITICAL
}

package io.github.todosievnikolay.helpdesk.ticket;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

/** Ticket lifecycle. Allowed transitions are a small state machine kept next to the states themselves. */
public enum TicketStatus {
    OPEN,
    IN_PROGRESS,
    RESOLVED,
    CLOSED;

    private static final Map<TicketStatus, Set<TicketStatus>> ALLOWED = new EnumMap<>(TicketStatus.class);

    static {
        ALLOWED.put(OPEN, EnumSet.of(IN_PROGRESS, CLOSED));
        ALLOWED.put(IN_PROGRESS, EnumSet.of(RESOLVED, OPEN));
        ALLOWED.put(RESOLVED, EnumSet.of(CLOSED, IN_PROGRESS)); // reopen if the fix did not help
        ALLOWED.put(CLOSED, EnumSet.noneOf(TicketStatus.class));
    }

    public boolean canMoveTo(TicketStatus next) {
        return ALLOWED.get(this).contains(next);
    }
}

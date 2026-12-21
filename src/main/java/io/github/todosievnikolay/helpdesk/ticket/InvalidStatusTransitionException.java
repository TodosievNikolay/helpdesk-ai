package io.github.todosievnikolay.helpdesk.ticket;

public class InvalidStatusTransitionException extends RuntimeException {

    public InvalidStatusTransitionException(TicketStatus from, TicketStatus to) {
        super("A ticket cannot go from " + from + " to " + to);
    }
}

package io.github.todosievnikolay.helpdesk.ticket;

public class TicketNotFoundException extends RuntimeException {

    public TicketNotFoundException(Long id) {
        super("Ticket " + id + " does not exist");
    }
}

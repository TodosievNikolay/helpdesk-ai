package io.github.todosievnikolay.helpdesk.ticket;

public class InvalidAssigneeException extends RuntimeException {

    public InvalidAssigneeException(String username) {
        super("'" + username + "' is not an agent or admin and cannot be assigned tickets");
    }
}

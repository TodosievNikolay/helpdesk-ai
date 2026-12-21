package io.github.todosievnikolay.helpdesk.auth;

public class UsernameTakenException extends RuntimeException {

    public UsernameTakenException(String username) {
        super("Username " + username + " is already taken");
    }
}

package io.github.todosievnikolay.helpdesk.triage;

/** What the classifiers look at: the text a customer wrote. */
public record TicketContent(String subject, String description) {

    public String fullText() {
        return subject + "\n" + description;
    }
}

package io.github.todosievnikolay.helpdesk.auth;

public enum Role {
    /** Creates tickets and sees only their own. */
    CUSTOMER,
    /** Sees all tickets, changes status, corrects the AI classification. */
    AGENT,
    /** Everything an agent can do, plus the triage quality statistics. */
    ADMIN
}

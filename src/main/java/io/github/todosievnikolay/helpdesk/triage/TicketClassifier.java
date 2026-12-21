package io.github.todosievnikolay.helpdesk.triage;

/** Strategy: one way of guessing category and priority. Implementations: rules (always) and an LLM (optional). */
public interface TicketClassifier {

    /**
     * @throws TriageException when no trustworthy answer could be produced; the caller falls back to another strategy
     */
    TriageResult classify(TicketContent ticket);
}

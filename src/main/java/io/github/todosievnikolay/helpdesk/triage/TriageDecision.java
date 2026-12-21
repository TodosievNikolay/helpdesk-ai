package io.github.todosievnikolay.helpdesk.triage;

import io.github.todosievnikolay.helpdesk.ticket.Category;
import io.github.todosievnikolay.helpdesk.ticket.Priority;

/** The final classification that is stored with the ticket, after fallbacks and guardrails. */
public record TriageDecision(
        Category category,
        Priority priority,
        String summary,
        double confidence,
        TriageSource source,
        boolean needsReview) {
}

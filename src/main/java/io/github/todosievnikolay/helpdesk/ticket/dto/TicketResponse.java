package io.github.todosievnikolay.helpdesk.ticket.dto;

import io.github.todosievnikolay.helpdesk.ticket.Category;
import io.github.todosievnikolay.helpdesk.ticket.Priority;
import io.github.todosievnikolay.helpdesk.ticket.Ticket;
import io.github.todosievnikolay.helpdesk.ticket.TicketStatus;
import io.github.todosievnikolay.helpdesk.triage.TriageSource;

import java.time.Instant;

public record TicketResponse(
        Long id,
        String subject,
        String description,
        TicketStatus status,
        Category category,
        Priority priority,
        String summary,
        Triage triage,
        String createdBy,
        String assignee,
        Instant createdAt,
        Instant updatedAt) {

    /** How the classification was made, shown to agents so they know how far to trust it. */
    public record Triage(TriageSource source, double confidence, boolean needsReview, boolean humanOverride) {
    }

    public static TicketResponse from(Ticket ticket) {
        return new TicketResponse(ticket.getId(), ticket.getSubject(), ticket.getDescription(), ticket.getStatus(),
                ticket.getCategory(), ticket.getPriority(), ticket.getSummary(),
                new Triage(ticket.getTriageSource(), ticket.getTriageConfidence(), ticket.isNeedsReview(), ticket.isHumanOverride()),
                ticket.getCreatedBy(), ticket.getAssignee(), ticket.getCreatedAt(), ticket.getUpdatedAt());
    }
}

package io.github.todosievnikolay.helpdesk.ticket.dto;

import io.github.todosievnikolay.helpdesk.ticket.Category;
import io.github.todosievnikolay.helpdesk.ticket.Priority;
import io.github.todosievnikolay.helpdesk.ticket.TicketStatus;
import jakarta.validation.constraints.Size;

/** PATCH semantics: every field is optional, only the ones sent are changed. */
public record UpdateTicketRequest(
        TicketStatus status,
        Category category,
        Priority priority,
        @Size(max = 50) String assignee) {
}

package io.github.todosievnikolay.helpdesk.triage;

import com.fasterxml.jackson.annotation.JsonPropertyDescription;
import io.github.todosievnikolay.helpdesk.ticket.Category;
import io.github.todosievnikolay.helpdesk.ticket.Priority;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * The answer of one classifier. For the LLM this record is also the output schema: the SDK derives a JSON
 * schema from it (descriptions included), and structured outputs make the model answer in exactly that shape.
 * The schema guarantees the shape, not the content, so the Bean Validation constraints are checked again
 * after every LLM call.
 */
public record TriageResult(
        @NotNull
        @JsonPropertyDescription("""
                BILLING: invoices, payments, refunds, subscription and pricing. \
                TECHNICAL: errors, bugs, crashes, outages, slowness, integrations, lost data. \
                ACCOUNT: login, password, 2FA, locked account, profile, access rights. \
                FEATURE_REQUEST: ideas and requests for new functionality. \
                OTHER: anything that is not a support request for the categories above.""")
        Category category,

        @NotNull
        @JsonPropertyDescription("""
                LOW: question or cosmetic issue, no work is blocked. MEDIUM: one user is partly blocked, a workaround exists. \
                HIGH: one user is fully blocked, or money was charged incorrectly. CRITICAL: many users are affected, \
                a production outage, or a possible security incident or data breach.""")
        Priority priority,

        @NotBlank
        @Size(max = 300)
        @JsonPropertyDescription("One neutral sentence in English (max 200 characters) that tells an agent what the customer needs.")
        String summary,

        @DecimalMin("0.0")
        @DecimalMax("1.0")
        @JsonPropertyDescription("How sure you are about the category and priority, from 0.0 to 1.0. Use a value below 0.6 if the ticket is ambiguous.")
        double confidence) {
}

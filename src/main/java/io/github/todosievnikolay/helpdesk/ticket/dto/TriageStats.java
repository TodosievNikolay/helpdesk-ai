package io.github.todosievnikolay.helpdesk.ticket.dto;

import io.github.todosievnikolay.helpdesk.triage.TriageSource;

import java.util.List;

/**
 * @param llmOverrideRate share of LLM-classified tickets whose category or priority an agent corrected
 *                        (0.0 - 1.0). A production signal for "is the model still good enough?".
 */
public record TriageStats(long totalTickets, long pendingReview, double llmOverrideRate, List<SourceStats> bySource) {

    public record SourceStats(TriageSource source, long tickets, long humanOverrides) {
    }
}

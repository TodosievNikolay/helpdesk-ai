package io.github.todosievnikolay.helpdesk.ticket;

import io.github.todosievnikolay.helpdesk.triage.TriageDecision;
import io.github.todosievnikolay.helpdesk.triage.TriageSource;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TicketTest {

    private static Ticket newTicket() {
        return Ticket.open("Export broken", "CSV export is empty", "customer",
                new TriageDecision(Category.TECHNICAL, Priority.MEDIUM, "CSV export is empty", 0.9, TriageSource.LLM, false));
    }

    @Test
    void startsOpenWithTriageResult() {
        Ticket ticket = newTicket();
        assertThat(ticket.getStatus()).isEqualTo(TicketStatus.OPEN);
        assertThat(ticket.getCategory()).isEqualTo(Category.TECHNICAL);
        assertThat(ticket.getTriageSource()).isEqualTo(TriageSource.LLM);
        assertThat(ticket.isHumanOverride()).isFalse();
    }

    @Test
    void followsTheLifecycle() {
        Ticket ticket = newTicket();
        ticket.changeStatus(TicketStatus.IN_PROGRESS);
        ticket.changeStatus(TicketStatus.RESOLVED);
        ticket.changeStatus(TicketStatus.CLOSED);
        assertThat(ticket.getStatus()).isEqualTo(TicketStatus.CLOSED);
    }

    @Test
    void rejectsSkippingStates() {
        Ticket ticket = newTicket();
        assertThatThrownBy(() -> ticket.changeStatus(TicketStatus.RESOLVED))
                .isInstanceOf(InvalidStatusTransitionException.class)
                .hasMessageContaining("OPEN to RESOLVED");
    }

    @Test
    void closedTicketIsFinal() {
        Ticket ticket = newTicket();
        ticket.changeStatus(TicketStatus.CLOSED);
        assertThatThrownBy(() -> ticket.changeStatus(TicketStatus.OPEN)).isInstanceOf(InvalidStatusTransitionException.class);
    }

    @Test
    void agentCorrectionIsRecordedAsOverride() {
        Ticket ticket = newTicket();
        ticket.reclassify(Category.BILLING, null);
        assertThat(ticket.getCategory()).isEqualTo(Category.BILLING);
        assertThat(ticket.getPriority()).isEqualTo(Priority.MEDIUM);
        assertThat(ticket.isHumanOverride()).isTrue();
        assertThat(ticket.isNeedsReview()).isFalse();
    }

    @Test
    void confirmingTheSameValuesIsNotAnOverride() {
        Ticket ticket = newTicket();
        ticket.reclassify(Category.TECHNICAL, Priority.MEDIUM);
        assertThat(ticket.isHumanOverride()).isFalse();
    }
}

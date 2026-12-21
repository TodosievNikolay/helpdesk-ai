package io.github.todosievnikolay.helpdesk.triage;

import io.github.todosievnikolay.helpdesk.ticket.Priority;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class PriorityGuardrailTest {

    private final PriorityGuardrail guardrail = new PriorityGuardrail();

    @Test
    void raisesSecurityIncidentToHigh() {
        var check = guardrail.apply(new TicketContent("Strange email", "I think our account was hacked yesterday"), Priority.LOW);
        assertThat(check.priority()).isEqualTo(Priority.HIGH);
        assertThat(check.escalated()).isTrue();
        assertThat(check.escalationReason()).hasValueSatisfying(reason -> assertThat(reason).contains("hacked"));
    }

    @Test
    void raisesOutageToHigh() {
        var check = guardrail.apply(new TicketContent("Help", "The portal is down for everyone in our office"), Priority.MEDIUM);
        assertThat(check.priority()).isEqualTo(Priority.HIGH);
    }

    @Test
    void neverLowersPriority() {
        var check = guardrail.apply(new TicketContent("Data breach", "customer data leaked"), Priority.CRITICAL);
        assertThat(check.priority()).isEqualTo(Priority.CRITICAL);
        assertThat(check.escalated()).isFalse();
    }

    @Test
    void leavesNormalTicketsAlone() {
        var check = guardrail.apply(new TicketContent("Invoice", "Please send me the invoice for March"), Priority.LOW);
        assertThat(check.priority()).isEqualTo(Priority.LOW);
        assertThat(check.escalated()).isFalse();
    }
}

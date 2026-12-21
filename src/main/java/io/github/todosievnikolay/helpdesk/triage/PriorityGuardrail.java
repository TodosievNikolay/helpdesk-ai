package io.github.todosievnikolay.helpdesk.triage;

import io.github.todosievnikolay.helpdesk.ticket.Priority;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * A deterministic safety net on top of any classifier. Under-prioritising a security incident or an outage
 * is far more expensive than over-prioritising a normal ticket, so these signals always raise the priority
 * to at least HIGH, whatever the model said. The ticket is then flagged for human review.
 */
@Component
public class PriorityGuardrail {

    private static final List<Pattern> CRITICAL_SIGNALS = List.of(
            Pattern.compile("data (breach|leak)|leaked|hacked|compromised|unauthori[sz]ed (access|login|transaction)"
                    + "|ransomware|phishing|security (incident|issue|breach)", Pattern.CASE_INSENSITIVE),
            Pattern.compile("outage|(is|are|went) down|down for (everyone|all)|all (users|customers|employees)"
                    + "|nobody can|no one can|service unavailable|production (is )?(down|broken)", Pattern.CASE_INSENSITIVE));

    public record Check(Priority priority, Optional<String> escalationReason) {

        public boolean escalated() {
            return escalationReason.isPresent();
        }
    }

    public Check apply(TicketContent ticket, Priority proposed) {
        if (proposed.compareTo(Priority.HIGH) >= 0) {
            return new Check(proposed, Optional.empty());
        }
        String text = ticket.fullText();
        for (Pattern signal : CRITICAL_SIGNALS) {
            var matcher = signal.matcher(text);
            if (matcher.find()) {
                return new Check(Priority.HIGH, Optional.of("Text mentions \"" + matcher.group() + "\""));
            }
        }
        return new Check(proposed, Optional.empty());
    }
}

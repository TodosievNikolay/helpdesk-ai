package io.github.todosievnikolay.helpdesk.triage;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.stereotype.Service;

import java.util.Optional;

/**
 * Decides how a new ticket is classified:
 * <ol>
 *   <li>the LLM, if it is turned on; if it fails for any reason, the rules (graceful degradation);</li>
 *   <li>the priority guardrail on top of whichever answer won;</li>
 *   <li>a human review flag when the answer is uncertain, came from a fallback, or was changed by the guardrail.</li>
 * </ol>
 * Creating a ticket must never fail because an AI provider is slow or down.
 */
@Service
@EnableConfigurationProperties(TriageProperties.class)
public class TriageService {

    private static final Logger log = LoggerFactory.getLogger(TriageService.class);

    private final RuleBasedTicketClassifier rules;
    private final Optional<LlmTicketClassifier> llm;
    private final PriorityGuardrail guardrail;
    private final TriageProperties properties;

    public TriageService(RuleBasedTicketClassifier rules, Optional<LlmTicketClassifier> llm,
                         PriorityGuardrail guardrail, TriageProperties properties) {
        this.rules = rules;
        this.llm = llm;
        this.guardrail = guardrail;
        this.properties = properties;
    }

    public TriageDecision triage(String subject, String description) {
        TicketContent ticket = new TicketContent(subject, description);

        TriageResult result;
        TriageSource source;
        if (llm.isPresent()) {
            try {
                result = llm.get().classify(ticket);
                source = TriageSource.LLM;
            } catch (RuntimeException e) {
                log.warn("LLM triage failed, falling back to rules: {}", e.getMessage());
                result = rules.classify(ticket);
                source = TriageSource.RULES_FALLBACK;
            }
        } else {
            result = rules.classify(ticket);
            source = TriageSource.RULES;
        }

        PriorityGuardrail.Check check = guardrail.apply(ticket, result.priority());
        if (check.escalated()) {
            log.info("Guardrail raised priority from {} to {}: {}", result.priority(), check.priority(),
                    check.escalationReason().get());
        }

        boolean needsReview = result.confidence() < properties.reviewThreshold()
                || source == TriageSource.RULES_FALLBACK
                || check.escalated();

        return new TriageDecision(result.category(), check.priority(), result.summary(), result.confidence(), source, needsReview);
    }
}

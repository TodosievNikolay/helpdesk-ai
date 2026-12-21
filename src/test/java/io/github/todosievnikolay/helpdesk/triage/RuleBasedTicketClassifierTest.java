package io.github.todosievnikolay.helpdesk.triage;

import io.github.todosievnikolay.helpdesk.ticket.Category;
import io.github.todosievnikolay.helpdesk.ticket.Priority;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class RuleBasedTicketClassifierTest {

    private final RuleBasedTicketClassifier classifier = new RuleBasedTicketClassifier();

    @Test
    void recognisesBilling() {
        TriageResult result = classify("Refund please", "I was charged twice for my subscription, please refund one payment.");
        assertThat(result.category()).isEqualTo(Category.BILLING);
        assertThat(result.priority()).isEqualTo(Priority.HIGH); // "charged twice"
        assertThat(result.confidence()).isGreaterThanOrEqualTo(0.6);
    }

    @Test
    void recognisesAccount() {
        TriageResult result = classify("Cannot log in", "My password reset link has expired and now my account is locked.");
        assertThat(result.category()).isEqualTo(Category.ACCOUNT);
    }

    @Test
    void recognisesFeatureRequestWithLowPriority() {
        TriageResult result = classify("Idea", "It would be great to have dark mode. Just a suggestion.");
        assertThat(result.category()).isEqualTo(Category.FEATURE_REQUEST);
        assertThat(result.priority()).isEqualTo(Priority.LOW);
    }

    @Test
    void unknownTextIsOtherWithLowConfidence() {
        TriageResult result = classify("Hello", "Who should I talk to about a partnership?");
        assertThat(result.category()).isEqualTo(Category.OTHER);
        assertThat(result.confidence()).isLessThan(0.6);
    }

    @Test
    void matchesWholeWordsOnly() {
        // "capital" contains "api" but is not the keyword "api"
        TriageResult result = classify("Capital city", "What is the capital of Poland?");
        assertThat(result.category()).isEqualTo(Category.OTHER);
    }

    @Test
    void summaryIsTheSubject() {
        assertThat(classify("  App crashes on start  ", "error").summary()).isEqualTo("App crashes on start");
    }

    private TriageResult classify(String subject, String description) {
        return classifier.classify(new TicketContent(subject, description));
    }
}

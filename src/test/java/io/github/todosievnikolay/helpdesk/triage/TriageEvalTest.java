package io.github.todosievnikolay.helpdesk.triage;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Offline evaluation of the keyword baseline on the labelled dataset. Runs in every build, costs nothing.
 * The threshold is a regression guard: if a rule change makes the baseline worse, the build fails.
 * The same dataset is used by {@code LlmTriageEvalIT} to measure Claude against this baseline.
 */
class TriageEvalTest {

    @Test
    void ruleBaselineDoesNotRegress() {
        RuleBasedTicketClassifier rules = new RuleBasedTicketClassifier();

        EvalDataset.Report report = EvalDataset.evaluate(EvalDataset.load(), rules::classify);
        System.out.println(report.describe("Rule-based baseline"));

        assertThat(report.total()).isGreaterThanOrEqualTo(40);
        assertThat(report.categoryAccuracy()).isGreaterThanOrEqualTo(0.80);
    }
}

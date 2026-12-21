package io.github.todosievnikolay.helpdesk.triage;

import com.anthropic.client.AnthropicClient;
import com.anthropic.client.okhttp.AnthropicOkHttpClient;
import io.github.todosievnikolay.helpdesk.config.AiProperties;
import jakarta.validation.Validation;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

import java.time.Duration;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Measures Claude on the labelled dataset and compares it with the rule baseline.
 * Calls the real API (about 40 small requests), so it never runs by default:
 * set RUN_LLM_EVAL=true and authenticate first (ant auth login, or ANTHROPIC_API_KEY).
 */
@EnabledIfEnvironmentVariable(named = "RUN_LLM_EVAL", matches = "true")
class LlmTriageEvalIT {

    @Test
    void claudeBeatsTheBaseline() {
        AiProperties properties = new AiProperties(true, "claude-opus-5-5", Duration.ofSeconds(60), 2, 2048);
        AnthropicClient client = AnthropicOkHttpClient.builder().fromEnv().timeout(properties.timeout()).build();
        LlmTicketClassifier llm = new LlmTicketClassifier(client, properties, new PiiMasker(),
                Validation.buildDefaultValidatorFactory().getValidator());
        List<EvalDataset.Example> examples = EvalDataset.load();

        EvalDataset.Report baseline = EvalDataset.evaluate(examples, new RuleBasedTicketClassifier()::classify);
        EvalDataset.Report claude = EvalDataset.evaluate(examples, llm::classify);
        System.out.println(baseline.describe("Rule-based baseline"));
        System.out.println(claude.describe("Claude (" + properties.model() + ")"));

        assertThat(claude.categoryAccuracy()).isGreaterThanOrEqualTo(0.85);
        assertThat(claude.categoryAccuracy()).isGreaterThan(baseline.categoryAccuracy());
    }
}

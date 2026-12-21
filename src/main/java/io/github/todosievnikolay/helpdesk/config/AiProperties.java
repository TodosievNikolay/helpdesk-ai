package io.github.todosievnikolay.helpdesk.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

import java.time.Duration;

/**
 * @param enabled    use the LLM classifier; when false only the rule-based classifier runs (no API key needed)
 * @param model      Claude model id
 * @param timeout    HTTP timeout for one Claude API call
 * @param maxRetries how many times the SDK retries a failed call (kept low: a user is waiting for the response)
 * @param maxTokens  output token limit; thinking tokens count towards it too
 */
@ConfigurationProperties(prefix = "app.ai")
public record AiProperties(
        @DefaultValue("false") boolean enabled,
        @DefaultValue("claude-opus-5-5") String model,
        @DefaultValue("30s") Duration timeout,
        @DefaultValue("1") int maxRetries,
        @DefaultValue("2048") long maxTokens) {
}

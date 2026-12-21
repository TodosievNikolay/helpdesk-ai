package io.github.todosievnikolay.helpdesk.config;

import com.anthropic.client.AnthropicClient;
import com.anthropic.client.okhttp.AnthropicOkHttpClient;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@ConditionalOnProperty(prefix = "app.ai", name = "enabled", havingValue = "true")
public class AiConfig {

    /**
     * Credentials come from the environment ({@code ANTHROPIC_API_KEY}, or a profile created with
     * {@code ant auth login}); they are never stored in the code or in application.yml.
     */
    @Bean
    public AnthropicClient anthropicClient(AiProperties properties) {
        return AnthropicOkHttpClient.builder()
                .fromEnv()
                .timeout(properties.timeout())
                .maxRetries(properties.maxRetries())
                .build();
    }
}

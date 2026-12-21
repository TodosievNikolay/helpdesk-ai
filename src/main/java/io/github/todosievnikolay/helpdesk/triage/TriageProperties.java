package io.github.todosievnikolay.helpdesk.triage;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * @param reviewThreshold below this confidence a ticket is flagged for a human to check
 */
@ConfigurationProperties(prefix = "app.triage")
public record TriageProperties(@DefaultValue("0.6") double reviewThreshold) {
}

package io.github.todosievnikolay.helpdesk.config;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;

/**
 * @param secret HMAC key for signing tokens; HS256 needs at least 256 bits. Startup fails if it is shorter.
 * @param ttl    how long an access token is valid
 * @param issuer value of the {@code iss} claim, checked when a token is decoded
 */
@Validated
@ConfigurationProperties(prefix = "app.jwt")
public record JwtProperties(
        @NotBlank @Size(min = 32, message = "must be at least 32 characters (256 bits) for HS256") String secret,
        @DefaultValue("1h") Duration ttl,
        @DefaultValue("helpdesk-ai") String issuer) {
}

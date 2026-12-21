package io.github.todosievnikolay.helpdesk.auth;

import io.github.todosievnikolay.helpdesk.auth.dto.TokenResponse;
import io.github.todosievnikolay.helpdesk.config.JwtProperties;
import io.github.todosievnikolay.helpdesk.config.SecurityConfig;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;

import java.time.Duration;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Issue a token and read it back with the same encoder/decoder beans the application uses. */
class TokenServiceTest {

    private static final String SECRET = "test-secret-that-is-long-enough-0123456789";

    private final SecurityConfig config = new SecurityConfig();
    private final JwtProperties properties = new JwtProperties(SECRET, Duration.ofMinutes(15), "helpdesk-ai");
    private final TokenService tokenService = new TokenService(config.jwtEncoder(properties), properties);
    private final JwtDecoder decoder = config.jwtDecoder(properties);

    @Test
    void tokenRoundTrip() {
        TokenResponse response = tokenService.issueToken(UsernamePasswordAuthenticationToken.authenticated(
                "bob", null, List.of(new SimpleGrantedAuthority("ROLE_AGENT"))));

        Jwt jwt = decoder.decode(response.accessToken());

        assertThat(jwt.getSubject()).isEqualTo("bob");
        assertThat(jwt.getClaimAsStringList("roles")).containsExactly("AGENT");
        assertThat(response.expiresIn()).isEqualTo(900);
    }

    @Test
    void tamperedTokenIsRejected() {
        String token = tokenService.issueToken(UsernamePasswordAuthenticationToken.authenticated(
                "anna", null, List.of(new SimpleGrantedAuthority("ROLE_CUSTOMER")))).accessToken();
        String[] parts = token.split("\\.");
        // swap the payload for one claiming ADMIN; the signature no longer matches
        String forgedPayload = java.util.Base64.getUrlEncoder().withoutPadding()
                .encodeToString("{\"sub\":\"anna\",\"iss\":\"helpdesk-ai\",\"roles\":[\"ADMIN\"]}".getBytes());
        String forged = parts[0] + "." + forgedPayload + "." + parts[2];

        assertThatThrownBy(() -> decoder.decode(forged)).isInstanceOf(JwtException.class);
    }

    @Test
    void tokenSignedWithAnotherKeyIsRejected() {
        JwtProperties other = new JwtProperties("another-secret-that-is-long-enough-987654", Duration.ofMinutes(15), "helpdesk-ai");
        String token = new TokenService(config.jwtEncoder(other), other).issueToken(UsernamePasswordAuthenticationToken.authenticated(
                "anna", null, List.of(new SimpleGrantedAuthority("ROLE_ADMIN")))).accessToken();

        assertThatThrownBy(() -> decoder.decode(token)).isInstanceOf(JwtException.class);
    }
}

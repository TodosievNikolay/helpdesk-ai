package io.github.todosievnikolay.helpdesk.auth.dto;

public record TokenResponse(String accessToken, String tokenType, long expiresIn) {
}

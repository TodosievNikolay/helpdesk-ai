package io.github.todosievnikolay.helpdesk.auth.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record RegisterRequest(
        @NotBlank @Pattern(regexp = "[a-zA-Z0-9._-]{3,50}", message = "3-50 letters, digits, '.', '_' or '-'") String username,
        @NotBlank @Size(min = 8, max = 100) String password) {
}

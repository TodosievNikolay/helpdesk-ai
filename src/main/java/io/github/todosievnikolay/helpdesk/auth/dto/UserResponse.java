package io.github.todosievnikolay.helpdesk.auth.dto;

import io.github.todosievnikolay.helpdesk.auth.Role;

public record UserResponse(String username, Role role) {
}

package io.github.todosievnikolay.helpdesk.ticket;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;

import java.util.Set;

/** The caller, as far as ticket visibility is concerned. Staff (agents, admins) see every ticket. */
public record CurrentUser(String username, boolean staff) {

    private static final Set<String> STAFF_ROLES = Set.of("ROLE_AGENT", "ROLE_ADMIN");

    public static CurrentUser from(Authentication authentication) {
        boolean staff = authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .anyMatch(STAFF_ROLES::contains);
        return new CurrentUser(authentication.getName(), staff);
    }
}

package io.github.todosievnikolay.helpdesk.auth;

import io.github.todosievnikolay.helpdesk.auth.dto.UserResponse;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AccountService {

    private final AppUserRepository users;
    private final PasswordEncoder passwordEncoder;

    public AccountService(AppUserRepository users, PasswordEncoder passwordEncoder) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
    }

    /** Self-registration always creates a CUSTOMER; staff accounts are not created through the public API. */
    @Transactional
    public UserResponse registerCustomer(String username, String password) {
        if (users.existsByUsername(username)) {
            throw new UsernameTakenException(username);
        }
        AppUser user = users.save(new AppUser(username, passwordEncoder.encode(password), Role.CUSTOMER));
        return new UserResponse(user.getUsername(), user.getRole());
    }
}

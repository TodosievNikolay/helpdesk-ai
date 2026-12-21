package io.github.todosievnikolay.helpdesk.config;

import io.github.todosievnikolay.helpdesk.auth.AppUser;
import io.github.todosievnikolay.helpdesk.auth.AppUserRepository;
import io.github.todosievnikolay.helpdesk.auth.Role;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/** Creates one user per role for demos. Switched off with {@code app.demo-data.enabled=false}. */
@Component
@ConditionalOnProperty(prefix = "app.demo-data", name = "enabled", havingValue = "true")
public class DemoDataSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DemoDataSeeder.class);

    private final AppUserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final String password;

    public DemoDataSeeder(AppUserRepository users, PasswordEncoder passwordEncoder,
                          @Value("${app.demo-data.password}") String password) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.password = password;
    }

    @Override
    public void run(ApplicationArguments args) {
        createIfMissing("customer", Role.CUSTOMER);
        createIfMissing("agent", Role.AGENT);
        createIfMissing("admin", Role.ADMIN);
    }

    private void createIfMissing(String username, Role role) {
        if (!users.existsByUsername(username)) {
            users.save(new AppUser(username, passwordEncoder.encode(password), role));
            log.warn("Created demo user '{}' with role {} (demo data is for local use only)", username, role);
        }
    }
}

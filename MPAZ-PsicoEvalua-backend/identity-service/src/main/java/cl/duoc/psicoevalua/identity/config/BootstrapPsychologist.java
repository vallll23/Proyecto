package cl.duoc.psicoevalua.identity.config;

import cl.duoc.psicoevalua.identity.domain.UserAccount;
import cl.duoc.psicoevalua.identity.domain.UserRole;
import cl.duoc.psicoevalua.identity.repository.UserAccountRepository;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.Locale;

@Component
public class BootstrapPsychologist implements ApplicationRunner {

    private final BootstrapPsychologistProperties properties;
    private final UserAccountRepository users;
    private final PasswordEncoder passwordEncoder;

    public BootstrapPsychologist(
            BootstrapPsychologistProperties properties,
            UserAccountRepository users,
            PasswordEncoder passwordEncoder) {
        this.properties = properties;
        this.users = users;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (!properties.enabled()) {
            return;
        }
        String name = properties.name() == null ? "" : properties.name().trim();
        String email = properties.email() == null ? "" : properties.email().trim().toLowerCase(Locale.ROOT);
        String password = properties.password() == null ? "" : properties.password();
        if (name.isBlank() || email.isBlank() || password.length() < 6 || password.length() > 72) {
            throw new IllegalStateException(
                    "Enabled psychologist bootstrap requires a name, email, and password of 6 to 72 characters.");
        }
        if (users.existsByEmail(email)) {
            return;
        }
        users.save(new UserAccount(name, email, passwordEncoder.encode(password), UserRole.PSYCHOLOGIST));
    }
}

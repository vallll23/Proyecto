package cl.duoc.psicoevalua.identity.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.bootstrap.psychologist")
public record BootstrapPsychologistProperties(
        boolean enabled,
        String name,
        String email,
        String password
) {
}

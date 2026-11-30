package cl.duoc.psicoevalua.evaluation.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.SecurityFilterChain;

import java.util.List;

@Configuration
public class SecurityConfiguration {
    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        return http
                .csrf(csrf -> csrf.disable())
                .cors(Customizer.withDefaults())
                .headers(headers -> headers.frameOptions(frame -> frame.sameOrigin()))
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(authorize -> authorize
                        .requestMatchers("/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs/**").permitAll()
                        .requestMatchers("/actuator/health", "/actuator/health/**", "/actuator/info").permitAll()
                        .requestMatchers("/h2-console/**").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/v1/assignments/audit").hasRole("PSYCHOLOGIST")
                        .requestMatchers(HttpMethod.POST, "/api/v1/assignments/audit")
                            .hasAnyRole("PSYCHOLOGIST", "STUDENT")
                        .requestMatchers(HttpMethod.POST, "/api/v1/assignments").hasRole("PSYCHOLOGIST")
                        .requestMatchers(HttpMethod.GET, "/api/v1/assignments")
                            .hasAnyRole("PSYCHOLOGIST", "STUDENT")
                        .requestMatchers(HttpMethod.POST, "/api/v1/assignments/redeem")
                            .hasRole("STUDENT")
                        .requestMatchers(HttpMethod.POST, "/api/v1/assignments/*/responses")
                            .hasRole("STUDENT")
                        .requestMatchers(HttpMethod.POST, "/api/v1/assignments/*/observation")
                            .hasRole("PSYCHOLOGIST")
                        .requestMatchers(HttpMethod.GET, "/api/v1/assignments/*")
                            .hasAnyRole("PSYCHOLOGIST", "STUDENT")
                        .anyRequest().denyAll())
                .oauth2ResourceServer(resource -> resource
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(jwtAuthenticationConverter())))
                .build();
    }

    @Bean
    JwtAuthenticationConverter jwtAuthenticationConverter() {
        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(jwt -> {
            String role = jwt.getClaimAsString("role");
            return role == null || role.isBlank()
                    ? List.of()
                    : List.of(new SimpleGrantedAuthority("ROLE_" + role));
        });
        return converter;
    }
}

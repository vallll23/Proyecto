package cl.duoc.psicoevalua.evaluation.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientRequestException;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import reactor.core.publisher.Mono;

import java.time.Duration;

@Component
public class StudentDirectoryClient {
    private final WebClient webClient;

    public StudentDirectoryClient(@Value("${app.identity.base-url}") String baseUrl) {
        this.webClient = WebClient.builder().baseUrl(baseUrl).build();
    }

    public record StudentProfile(Long id, String name, String email, String role) {}

    public StudentProfile getStudent(Long id, String bearerToken) {
        try {
            return webClient.get()
                    .uri("/api/v1/users/students/{id}", id)
                    .header("Authorization", bearerToken)
                    .retrieve()
                    .bodyToMono(StudentProfile.class)
                    .switchIfEmpty(Mono.error(new EvaluationExceptions.IdentityServiceException()))
                    .block(Duration.ofSeconds(5));
        } catch (WebClientResponseException.NotFound exception) {
            throw new EvaluationExceptions.StudentNotFoundException();
        } catch (WebClientResponseException | WebClientRequestException exception) {
            throw new EvaluationExceptions.IdentityServiceException();
        }
    }
}

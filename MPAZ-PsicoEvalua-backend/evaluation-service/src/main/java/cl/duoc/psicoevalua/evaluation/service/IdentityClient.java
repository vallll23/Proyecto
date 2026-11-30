package cl.duoc.psicoevalua.evaluation.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientException;

import java.util.List;

@Component
public class IdentityClient {
    private final WebClient webClient;

    public IdentityClient(@Value("${app.identity.base-url}") String baseUrl) {
        this.webClient = WebClient.builder().baseUrl(baseUrl).build();
    }

    public record StudentSnapshot(Long id, String name, String email, String role) {}

    public StudentSnapshot getStudent(Long id, String bearerToken) {
        try {
            List<StudentSnapshot> students = webClient.get()
                    .uri("/api/v1/users/students")
                    .header("Authorization", bearerToken)
                    .retrieve()
                    .bodyToFlux(StudentSnapshot.class)
                    .collectList()
                    .block();
            if (students == null) {
                throw new EvaluationExceptions.IdentityServiceException();
            }
            return students.stream()
                    .filter(student -> id.equals(student.id()))
                    .findFirst()
                    .orElseThrow(EvaluationExceptions.StudentNotFoundException::new);
        } catch (EvaluationExceptions.StudentNotFoundException exception) {
            throw exception;
        } catch (WebClientException exception) {
            throw new EvaluationExceptions.IdentityServiceException();
        }
    }
}

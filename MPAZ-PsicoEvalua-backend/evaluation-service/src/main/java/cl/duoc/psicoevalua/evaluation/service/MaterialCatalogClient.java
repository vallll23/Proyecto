package cl.duoc.psicoevalua.evaluation.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import org.springframework.web.reactive.function.client.WebClientRequestException;

import java.util.List;

@Component
public class MaterialCatalogClient {
    private final WebClient webClient;

    public MaterialCatalogClient(@Value("${app.materials.base-url}") String baseUrl) {
        this.webClient = WebClient.builder().baseUrl(baseUrl).build();
    }

    public record MaterialSnapshot(
            Long id,
            String status,
            String name,
            String type,
            String description,
            String ageRange,
            Integer timeMinutes,
            String instructions,
            Boolean scoreable,
            List<String> scale,
            List<String> questions
    ) {}

    public MaterialSnapshot getMaterial(Long id, String bearerToken) {
        try {
            return webClient.get()
                    .uri("/api/v1/materials/{id}", id)
                    .header("Authorization", bearerToken)
                    .retrieve()
                    .bodyToMono(MaterialSnapshot.class)
                    .block();
        } catch (WebClientResponseException.NotFound exception) {
            throw new EvaluationExceptions.InvalidInstrumentException();
        } catch (WebClientResponseException | WebClientRequestException exception) {
            throw new EvaluationExceptions.InstrumentServiceException();
        }
    }
}

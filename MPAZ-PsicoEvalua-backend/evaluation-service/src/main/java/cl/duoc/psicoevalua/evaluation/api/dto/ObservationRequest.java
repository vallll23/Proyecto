package cl.duoc.psicoevalua.evaluation.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ObservationRequest(
        @NotBlank @Size(max = 4000) String observation,
        boolean markReviewed
) {
}

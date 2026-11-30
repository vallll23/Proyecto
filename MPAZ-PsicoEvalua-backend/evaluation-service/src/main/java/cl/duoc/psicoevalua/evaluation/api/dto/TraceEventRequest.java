package cl.duoc.psicoevalua.evaluation.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record TraceEventRequest(
        @NotBlank @Size(max = 4000) String action
) {
}

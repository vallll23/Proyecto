package cl.duoc.psicoevalua.evaluation.api.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public record SubmitResponsesRequest(
        @NotNull @Size(max = 500) List<Integer> responses
) {
}

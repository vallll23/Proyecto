package cl.duoc.psicoevalua.evaluation.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateAssignmentRequest(
        @NotNull Long studentId,
        @NotBlank @Size(max = 120) String studentName,
        @NotBlank @Size(max = 80) String course,
        @NotNull Long instrumentId
) {
}

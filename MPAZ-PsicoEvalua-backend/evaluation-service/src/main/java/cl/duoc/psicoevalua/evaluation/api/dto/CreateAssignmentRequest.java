package cl.duoc.psicoevalua.evaluation.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.Pattern;

public record CreateAssignmentRequest(
        @NotNull Long studentId,
        @NotBlank @Size(max = 120) String studentName,
        @NotBlank @Pattern(regexp = "^[1-8]\\.º básico$") String course,
        @NotNull Long instrumentId
) {
}

package cl.duoc.psicoevalua.materials.api.dto;

import cl.duoc.psicoevalua.materials.domain.InstrumentStatus;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public record InstrumentRequest(
        @NotBlank @Size(max = 160) String name,
        @NotBlank @Size(max = 160) String type,
        @NotBlank @Size(max = 2000) String description,
        @NotBlank @Size(max = 160) String ageRange,
        @Min(1) @Max(1440) int timeMinutes,
        @NotNull InstrumentStatus status,
        @NotBlank @Size(max = 4000) String instructions,
        @NotNull @Size(min = 2, max = 20) List<@NotBlank @Size(max = 160) String> scale,
        @NotNull @Size(max = 500) List<@NotBlank @Size(max = 500) String> questions,
        @NotNull Boolean scoreable
) {
}

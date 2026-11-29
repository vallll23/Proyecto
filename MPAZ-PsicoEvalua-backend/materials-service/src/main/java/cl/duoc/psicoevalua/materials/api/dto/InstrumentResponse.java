package cl.duoc.psicoevalua.materials.api.dto;

import cl.duoc.psicoevalua.materials.domain.InstrumentStatus;

import java.util.List;

public record InstrumentResponse(
        Long id,
        String name,
        String type,
        String description,
        String ageRange,
        int timeMinutes,
        InstrumentStatus status,
        String instructions,
        List<String> scale,
        List<String> questions,
        boolean scoreable
) {
}

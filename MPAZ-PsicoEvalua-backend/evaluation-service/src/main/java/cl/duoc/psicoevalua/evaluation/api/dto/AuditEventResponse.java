package cl.duoc.psicoevalua.evaluation.api.dto;

import java.time.Instant;

public record AuditEventResponse(
        Long id,
        Instant occurredAt,
        Long actorId,
        String action,
        Long assignmentId
) {
}

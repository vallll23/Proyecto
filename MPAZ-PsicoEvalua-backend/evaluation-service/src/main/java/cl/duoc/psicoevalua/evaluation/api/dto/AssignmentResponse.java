package cl.duoc.psicoevalua.evaluation.api.dto;

import cl.duoc.psicoevalua.evaluation.domain.AssignmentStatus;

import java.time.Instant;
import java.util.List;

public record AssignmentResponse(
        Long id,
        String code,
        Long studentId,
        String studentName,
        String course,
        Long instrumentId,
        Long psychologistId,
        String instrumentName,
        String instrumentType,
        String instrumentDescription,
        String instrumentAgeRange,
        Integer instrumentTimeMinutes,
        String instrumentInstructions,
        Boolean instrumentScoreable,
        List<String> instrumentQuestions,
        List<String> instrumentScale,
        List<Integer> responses,
        AssignmentStatus status,
        float progress,
        Instant startedAt,
        Instant finishedAt,
        String observation,
        boolean reviewed
) {
}

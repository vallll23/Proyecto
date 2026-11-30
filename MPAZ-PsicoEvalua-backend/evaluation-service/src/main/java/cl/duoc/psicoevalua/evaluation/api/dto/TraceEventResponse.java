package cl.duoc.psicoevalua.evaluation.api.dto;

public record TraceEventResponse(
        String eventTime,
        String username,
        String action
) {
}

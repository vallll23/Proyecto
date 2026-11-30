package cl.duoc.psicoevalua.evaluation.service;

import cl.duoc.psicoevalua.evaluation.api.dto.TraceEventRequest;
import cl.duoc.psicoevalua.evaluation.api.dto.TraceEventResponse;
import cl.duoc.psicoevalua.evaluation.domain.TraceEvent;
import cl.duoc.psicoevalua.evaluation.repository.TraceEventRepository;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

@Service
public class TraceabilityService {
    private static final DateTimeFormatter DISPLAY_TIME =
            DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm").withZone(ZoneId.systemDefault());

    private final TraceEventRepository events;
    private final JdbcTemplate jdbc;

    public TraceabilityService(TraceEventRepository events, JdbcTemplate jdbc) {
        this.events = events;
        this.jdbc = jdbc;
    }

    @Transactional
    public TraceEventResponse record(TraceEventRequest request, Jwt jwt) {
        String username = jwt.getClaimAsString("email");
        if (username == null || username.isBlank()) {
            username = "usuario:" + jwt.getSubject();
        }
        TraceEvent event = events.save(new TraceEvent(
                Instant.now(),
                username,
                request.action().trim()
        ));
        return response(event);
    }

    @Transactional(readOnly = true)
    public List<TraceEventResponse> list() {
        List<TraceEventResponse> result = new ArrayList<>();
        if (legacyArchiveExists()) {
            result.addAll(jdbc.query(
                    """
                    SELECT event_time_text, username, action
                    FROM legacy_traceability_archive
                    ORDER BY source_id DESC
                    """,
                    (rows, rowNumber) -> new TraceEventResponse(
                            rows.getString("event_time_text"),
                            rows.getString("username"),
                            rows.getString("action")
                    )
            ));
        }
        result.addAll(events.findAllByOrderByEventTimeDesc().stream().map(this::response).toList());
        return List.copyOf(result);
    }

    private boolean legacyArchiveExists() {
        Integer count = jdbc.queryForObject(
                """
                SELECT COUNT(*)
                FROM INFORMATION_SCHEMA.TABLES
                WHERE TABLE_NAME = 'LEGACY_TRACEABILITY_ARCHIVE'
                """,
                Integer.class
        );
        return count != null && count > 0;
    }

    private TraceEventResponse response(TraceEvent event) {
        return new TraceEventResponse(
                DISPLAY_TIME.format(event.getEventTime()),
                event.getUsername(),
                event.getAction()
        );
    }
}

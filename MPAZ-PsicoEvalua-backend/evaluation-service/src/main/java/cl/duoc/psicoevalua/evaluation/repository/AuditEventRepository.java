package cl.duoc.psicoevalua.evaluation.repository;

import cl.duoc.psicoevalua.evaluation.domain.AuditEvent;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface AuditEventRepository extends JpaRepository<AuditEvent, Long> {
    List<AuditEvent> findAllByOrderByOccurredAtDesc();

    @Query("select event from AuditEvent event, Assignment assignment " +
            "where event.assignmentId = assignment.id and assignment.psychologistId = :psychologistId " +
            "order by event.occurredAt desc")
    List<AuditEvent> findAllForPsychologist(@Param("psychologistId") Long psychologistId);
}
